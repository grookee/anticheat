package me.grookee.focus.service.violation

import me.grookee.focus.config.RedisSettings
import redis.clients.jedis.JedisPool
import redis.clients.jedis.JedisPoolConfig
import java.io.Closeable
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

interface ViolationStore : Closeable {
    fun increment(playerId: UUID, check: String, amount: Int = 1): Int
    fun get(playerId: UUID, check: String): Int
    fun reset(playerId: UUID)
    fun reset(playerId: UUID, check: String)
    fun snapshot(playerId: UUID): Map<String, Int>

    override fun close() {}
}

class InMemoryViolationStore : ViolationStore {

    private val store: MutableMap<UUID, MutableMap<String, AtomicInteger>> = ConcurrentHashMap()

    override fun increment(playerId: UUID, check: String, amount: Int): Int {
        val playerMap = store.computeIfAbsent(playerId) { ConcurrentHashMap() }
        val counter = playerMap.computeIfAbsent(check) { AtomicInteger(0) }
        return counter.addAndGet(amount)
    }

    override fun get(playerId: UUID, check: String): Int {
        return store[playerId]?.get(check)?.get() ?: 0
    }

    override fun reset(playerId: UUID) {
        store.remove(playerId)
    }

    override fun reset(playerId: UUID, check: String) {
        store[playerId]?.remove(check)
        if (store[playerId]?.isEmpty() == true) {
            store.remove(playerId)
        }
    }

    override fun snapshot(playerId: UUID): Map<String, Int> {
        return store[playerId]?.mapValues { it.value.get() } ?: emptyMap()
    }
}

class RedisViolationStore(settings: RedisSettings) : ViolationStore {

    private val pool: JedisPool
    private val expireSeconds: Int = settings.expireSeconds
    private val keyPrefix: String = settings.keyPrefix

    init {
        val poolConfig = JedisPoolConfig().apply {
            maxTotal = settings.maxPoolSize
        }
        pool = if (settings.password == null) {
            JedisPool(poolConfig, settings.host, settings.port, settings.timeoutMillis, null, settings.database)
        } else {
            JedisPool(poolConfig, settings.host, settings.port, settings.timeoutMillis, settings.password, settings.database)
        }
    }

    private fun key(playerId: UUID): String = "$keyPrefix:${playerId}".lowercase(Locale.ROOT)

    override fun increment(playerId: UUID, check: String, amount: Int): Int {
        pool.resource.use { jedis ->
            val result = jedis.hincrBy(key(playerId), check, amount.toLong())
            if (expireSeconds > 0) {
                jedis.expire(key(playerId), expireSeconds)
            }
            return result.toInt()
        }
    }

    override fun get(playerId: UUID, check: String): Int {
        pool.resource.use { jedis ->
            return jedis.hget(key(playerId), check)?.toIntOrNull() ?: 0
        }
    }

    override fun reset(playerId: UUID) {
        pool.resource.use { jedis ->
            jedis.del(key(playerId))
        }
    }

    override fun reset(playerId: UUID, check: String) {
        pool.resource.use { jedis ->
            jedis.hdel(key(playerId), check)
        }
    }

    override fun snapshot(playerId: UUID): Map<String, Int> {
        pool.resource.use { jedis ->
            return jedis.hgetAll(key(playerId)).mapValues { (_, value) -> value.toIntOrNull() ?: 0 }
        }
    }

    override fun close() {
        pool.close()
    }
}
