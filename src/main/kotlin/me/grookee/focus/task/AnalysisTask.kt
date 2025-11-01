package me.grookee.focus.task

import me.grookee.focus.FocusPlugin
import org.bukkit.scheduler.BukkitRunnable
import kotlin.math.min

class AnalysisTask(
    private val plugin: FocusPlugin,
    private val playersPerRun: Int,
) : BukkitRunnable() {

    private var cursor = 0

    override fun run() {
        val players = plugin.playerDataManager.online().toList()
        if (players.isEmpty()) {
            cursor = 0
            return
        }
        val batchSize = min(playersPerRun, players.size)
        if (batchSize <= 0) {
            return
        }
        var processed = 0
        while (processed < batchSize) {
            val index = (cursor + processed) % players.size
            players[index].tick()
            processed++
        }
        cursor = (cursor + processed) % players.size
    }
}
