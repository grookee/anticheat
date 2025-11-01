package me.grookee.focus.event

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.VelocityContext
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerVelocityEvent

class PlayerConnectionListener(private val plugin: FocusPlugin) : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val playerData = plugin.playerDataManager.get(event.player)
        plugin.checkRegistry.reset(playerData)
        playerData.reset()
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        plugin.playerDataManager.remove(event.player)?.let { data ->
            data.unbind()
            plugin.checkRegistry.reset(data)
            data.reset()
        }
    }

    @EventHandler
    fun onVelocity(event: PlayerVelocityEvent) {
        val playerData = plugin.playerDataManager.get(event.player)
        val magnitude = event.velocity.length()
        playerData.applyVelocity(magnitude)
        val context = VelocityContext(
            velocityTicks = 0,
            velocityMagnitude = magnitude,
            data = playerData
        )
        plugin.checkRegistry.handleVelocity(context)
    }
}
