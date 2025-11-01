package me.grookee.focus.data

import me.grookee.focus.FocusPlugin
import org.bukkit.entity.Player
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PlayerDataManager(private val plugin: FocusPlugin) {

    private val data: MutableMap<UUID, PlayerData> = ConcurrentHashMap()

    fun get(player: Player): PlayerData = data.computeIfAbsent(player.uniqueId) {
        PlayerData(plugin, it)
    }.apply {
        bind(player)
    }

    fun get(uuid: UUID): PlayerData? = data[uuid]

    fun remove(player: Player): PlayerData? = data.remove(player.uniqueId)

    fun clear() {
        data.values.forEach(PlayerData::unbind)
        data.clear()
    }

    fun online(): Collection<PlayerData> = data.values
}
