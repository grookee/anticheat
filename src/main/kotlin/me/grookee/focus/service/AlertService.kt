package me.grookee.focus.service

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import org.bukkit.ChatColor
import org.bukkit.entity.Player
import java.util.UUID

class AlertService(private val plugin: FocusPlugin) {

    private var alertsEnabled: Boolean = plugin.configuration.alertsEnabled
    private var alertsPermission: String = plugin.configuration.alertsPermission
    private var logToFile: Boolean = plugin.configuration.alertsLogToFile
    private val optOut: MutableSet<UUID> = mutableSetOf()
    private val logFile = plugin.dataFolder.resolve("alerts.log")

    init {
        if (!logFile.exists()) {
            runCatching { logFile.createNewFile() }
        }
    }

    fun handleAlert(player: Player, check: Check<*>, violations: Int, information: String) {
        if (!alertsEnabled) {
            return
        }
        val message = plugin.configuration.formatAlert(player, check, violations, information)
        plugin.server.onlinePlayers
            .filter { it.hasPermission(alertsPermission) && isReceivingAlerts(it) }
            .forEach { it.sendMessage(message) }
        plugin.logger.info(ChatColor.stripColor(message))
        if (logToFile) {
            appendLog(ChatColor.stripColor(message))
        }
    }

    fun reload() {
        alertsEnabled = plugin.configuration.alertsEnabled
        alertsPermission = plugin.configuration.alertsPermission
        logToFile = plugin.configuration.alertsLogToFile
    }

    fun toggleAlerts(player: Player): Boolean {
        val uuid = player.uniqueId
        if (optOut.remove(uuid)) {
            return true
        }
        optOut.add(uuid)
        return false
    }

    fun isReceivingAlerts(player: Player): Boolean = player.uniqueId !in optOut

    private fun appendLog(line: String?) {
        if (line.isNullOrBlank()) {
            return
        }
        runCatching {
            logFile.appendText(line + System.lineSeparator())
        }.onFailure { exception ->
            plugin.logger.fine("Failed to append alert log: ${exception.message}")
        }
    }
}
