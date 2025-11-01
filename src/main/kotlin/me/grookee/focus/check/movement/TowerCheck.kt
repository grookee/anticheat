package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class TowerCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Tower",
    category = CheckCategory.WORLD,
    description = "Detects automated tower building"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        val placements = data.recentPlacements(900L)
        if (placements.size < 3) {
            return CheckResult.Pass
        }
        val sorted = placements.sortedBy { it.timestamp }
        val verticalGain = sorted.last().location.y - sorted.first().location.y
        if (verticalGain < 2.6) {
            return CheckResult.Pass
        }
        val horizontalTravel = sorted.zipWithNext { a, b -> abs(a.horizontalDistanceTo(b)) }.sum()
        val duration = sorted.last().timestamp - sorted.first().timestamp
        if (horizontalTravel < 0.7 && duration < 800 && context.delta.horizontal < 0.12) {
            val pitchAverage = sorted.map { abs(it.pitch) }.average()
            if (pitchAverage > 80 && sorted.all { it.verticalSpeed >= 0.4 }) {
                return CheckResult.Fail("gain=${"%.1f".format(verticalGain)} h=${"%.2f".format(horizontalTravel)}")
            }
        }
        return CheckResult.Pass
    }
}
