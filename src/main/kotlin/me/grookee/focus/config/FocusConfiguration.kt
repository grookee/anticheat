package me.grookee.focus.config

import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.data.PlayerData
import org.bukkit.ChatColor
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.entity.Player
import java.util.concurrent.ConcurrentHashMap

class FocusConfiguration(
    private val configuration: FileConfiguration
) {

    val alertsEnabled: Boolean = configuration.getBoolean("alerts.enabled", true)
    val alertsPermission: String = configuration.getString("alerts.permission") ?: "focus.alerts"
    val alertFormat: String = configuration.getString("alerts.format")
        ?: "&7[&bFocus&7] &f%player% &7failed &f%check% &7x%vl% &8(%info%)"
    val alertsLogToFile: Boolean = configuration.getBoolean("alerts.log-to-file", true)

    val performance: PerformanceSettings = PerformanceSettings(
        analysisIntervalTicks = configuration.getLong("performance.analysis.interval-ticks", 1L).coerceAtLeast(1L),
        analysisPlayersPerTick = configuration.getInt("performance.analysis.players-per-tick", 80).coerceAtLeast(1)
    )

    val redisSettings: RedisSettings = RedisSettings(
        enabled = configuration.getBoolean("redis.enabled", false),
        host = configuration.getString("redis.host") ?: "localhost",
        port = configuration.getInt("redis.port", 6379),
        password = configuration.getString("redis.password").takeUnless { it.isNullOrBlank() },
        database = configuration.getInt("redis.database", 0).coerceAtLeast(0),
        timeoutMillis = configuration.getInt("redis.timeout-millis", 2_000).coerceAtLeast(500),
        expireSeconds = configuration.getInt("redis.expire-seconds", 1_800).coerceAtLeast(0),
        keyPrefix = configuration.getString("redis.key-prefix") ?: "focus:violations",
        maxPoolSize = configuration.getInt("redis.max-pool-size", 8).coerceAtLeast(1)
    )

    private val defaultSettings = CheckSettings(
        enabled = configuration.getBoolean("checks.defaults.enabled", true),
        maxBuffer = configuration.getDouble("checks.defaults.max-buffer", 5.0),
        decay = configuration.getDouble("checks.defaults.decay", 0.05),
        autobanThreshold = configuration.getInt("checks.defaults.autoban-threshold", 15)
    )

    private val checkSettingsCache = ConcurrentHashMap<String, CheckSettings>()

    fun settingsFor(check: Check<*>): CheckSettings {
        val cacheKey = "${check.category.name}:${check.name.lowercase()}"
        return checkSettingsCache.computeIfAbsent(cacheKey) {
            val path = "checks.${check.category.configPath}.${check.name.lowercase()}"
            val section = configuration.getConfigurationSection(path)
            CheckSettings(
                enabled = section?.getBoolean("enabled", true) ?: defaultSettings.enabled,
                maxBuffer = section?.getDouble("max-buffer") ?: defaultSettings.maxBuffer,
                decay = section?.getDouble("decay") ?: defaultSettings.decay,
                autobanThreshold = section?.getInt("autoban-threshold") ?: defaultSettings.autobanThreshold
            )
        }
    }

    fun shouldAutoban(check: Check<*>, playerData: PlayerData, violations: Int): Boolean {
        if (!configuration.getBoolean("checks.autoban.enabled", false)) {
            return false
        }
        val threshold = settingsFor(check).autobanThreshold
        return violations >= threshold && !playerData.isFlaggedForAutoban
    }

    fun formatAlert(player: Player, check: Check<*>, violations: Int, information: String): String {
        return ChatColor.translateAlternateColorCodes('&',
            alertFormat
                .replace("%player%", player.name)
                .replace("%check%", "${check.category.displayName} ${check.name}")
                .replace("%vl%", violations.toString())
                .replace("%info%", information)
        )
    }

}

data class CheckSettings(
    val enabled: Boolean,
    val maxBuffer: Double,
    val decay: Double,
    val autobanThreshold: Int
)

data class PerformanceSettings(
    val analysisIntervalTicks: Long,
    val analysisPlayersPerTick: Int,
)

data class RedisSettings(
    val enabled: Boolean,
    val host: String,
    val port: Int,
    val password: String?,
    val database: Int,
    val timeoutMillis: Int,
    val expireSeconds: Int,
    val keyPrefix: String,
    val maxPoolSize: Int,
)

val CheckCategory.configPath: String
    get() = name.lowercase()

val CheckCategory.displayName: String
    get() = name.lowercase().replaceFirstChar { it.titlecase() }
