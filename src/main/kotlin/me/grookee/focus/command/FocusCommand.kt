package me.grookee.focus.command

import me.grookee.focus.FocusPlugin
import me.grookee.focus.config.displayName
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class FocusCommand(private val plugin: FocusPlugin) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("focus.command")) {
            sender.sendMessage("${ChatColor.RED}You do not have permission to use this command.")
            return true
        }

        if (args.isEmpty()) {
            sender.sendMessage("${ChatColor.AQUA}Focus ${plugin.description.version}${ChatColor.GRAY} by ${ChatColor.WHITE}${plugin.description.authors.joinToString()}")
            sender.sendMessage("${ChatColor.GRAY}Use /$label reload, /$label status [player], /$label alerts, /$label clear [player], /$label checks")
            return true
        }

        return when (args[0].lowercase()) {
            "reload" -> handleReload(sender)
            "status" -> handleStatus(sender, args.getOrNull(1))
            "alerts" -> handleAlerts(sender)
            "clear" -> handleClear(sender, args.getOrNull(1))
            "checks" -> handleChecks(sender)
            else -> {
                sender.sendMessage("${ChatColor.RED}Unknown sub-command. Use /$label reload or /$label status [player]")
                true
            }
        }
    }

    private fun handleReload(sender: CommandSender): Boolean {
        plugin.reloadFocusConfiguration()
        sender.sendMessage("${ChatColor.GREEN}Focus configuration reloaded.")
        return true
    }

    private fun handleStatus(sender: CommandSender, targetName: String?): Boolean {
        val target = if (targetName != null) Bukkit.getPlayerExact(targetName) else (sender as? Player)
        if (target == null) {
            sender.sendMessage("${ChatColor.RED}Player not found.")
            return true
        }

        val data = plugin.playerDataManager.get(target)
        val snapshot = data.violations.snapshot()
        if (snapshot.isEmpty()) {
            sender.sendMessage("${ChatColor.GRAY}${target.name} has no recorded violations.")
            return true
        }

        sender.sendMessage("${ChatColor.AQUA}${target.name}${ChatColor.GRAY}'s violations (${ChatColor.WHITE}${snapshot.values.sum()} total${ChatColor.GRAY})")
        val autobanSuffix = if (data.isFlaggedForAutoban) "${ChatColor.RED} (autoban pending)" else ""
        sender.sendMessage("${ChatColor.DARK_GRAY}Ping: ${ChatColor.WHITE}${data.ping}ms${ChatColor.DARK_GRAY}, Pending velocity: ${ChatColor.WHITE}${data.hasPendingVelocity()}$autobanSuffix")
        snapshot.entries.sortedByDescending { it.value }.forEach { (check, count) ->
            sender.sendMessage("${ChatColor.GRAY}- ${ChatColor.WHITE}$check${ChatColor.GRAY}: ${ChatColor.RED}$count")
        }
        return true
    }

    private fun handleAlerts(sender: CommandSender): Boolean {
        val player = sender as? Player ?: run {
            sender.sendMessage("${ChatColor.RED}Only players can toggle alerts.")
            return true
        }
        val enabled = plugin.alertService.toggleAlerts(player)
        val colour = if (enabled) ChatColor.GREEN else ChatColor.RED
        sender.sendMessage("${colour}Alerts ${if (enabled) "enabled" else "disabled"}.")
        return true
    }

    private fun handleClear(sender: CommandSender, targetName: String?): Boolean {
        val target = when {
            targetName != null -> Bukkit.getPlayerExact(targetName)
            sender is Player -> sender
            else -> null
        }
        if (target == null) {
            sender.sendMessage("${ChatColor.RED}Player not found.")
            return true
        }
        val data = plugin.playerDataManager.get(target)
        plugin.checkRegistry.reset(data)
        data.violations.clear()
        data.reset()
        sender.sendMessage("${ChatColor.GREEN}Cleared Focus data for ${target.name}.")
        return true
    }

    private fun handleChecks(sender: CommandSender): Boolean {
        val checks = plugin.checkRegistry.all()
        if (checks.isEmpty()) {
            sender.sendMessage("${ChatColor.RED}No checks are registered.")
            return true
        }
        sender.sendMessage("${ChatColor.AQUA}Focus checks:")
        val configuration = plugin.configuration
        checks.groupBy { it.category }
            .toSortedMap(compareBy { it.name })
            .forEach { (category, groupedChecks) ->
                val formatted = groupedChecks.sortedBy { it.name }
                    .joinToString("${ChatColor.DARK_GRAY}, ${ChatColor.GRAY}") { check ->
                        val enabled = configuration.settingsFor(check).enabled
                        val colour = if (enabled) ChatColor.GREEN else ChatColor.RED
                        "$colour${check.name}${ChatColor.GRAY}"
                    }
                sender.sendMessage("${ChatColor.GRAY}${category.displayName}: $formatted")
            }
        return true
    }

    override fun onTabComplete(
        sender: CommandSender,
        command: Command,
        alias: String,
        args: Array<out String>
    ): MutableList<String>? {
        if (args.size == 1) {
            return listOf("reload", "status", "alerts", "clear", "checks")
                .filter { it.startsWith(args[0], ignoreCase = true) }
                .toMutableList()
        }

        if (args.size == 2 && args[0].equals("status", ignoreCase = true)) {
            return Bukkit.getOnlinePlayers()
                .map(Player::getName)
                .filter { it.startsWith(args[1], ignoreCase = true) }
                .toMutableList()
        }

        if (args.size == 2 && args[0].equals("clear", ignoreCase = true)) {
            return Bukkit.getOnlinePlayers()
                .map(Player::getName)
                .filter { it.startsWith(args[1], ignoreCase = true) }
                .toMutableList()
        }

        return mutableListOf()
    }
}
