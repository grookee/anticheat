package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class ScaffoldCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Scaffold",
    category = CheckCategory.WORLD,
    description = "Detects automated bridging patterns"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        val placements = data.recentPlacements(800L)
        if (placements.size < 4) {
            return CheckResult.Pass
        }

        val sorted = placements.sortedBy { it.timestamp }
        val yawRange = sorted.maxOf { it.yaw } - sorted.minOf { it.yaw }
        val averagePitch = sorted.map { abs(it.pitch) }.average()
        val fastPlacements = sorted.count { it.horizontalSpeed > 0.18 }
        val sneakingRatio = sorted.count { it.sneaking }.toDouble() / sorted.size
        val sprintPlacements = sorted.count { it.sprinting }
        val totalTime = (sorted.last().timestamp - sorted.first().timestamp).coerceAtLeast(1)

        if (averagePitch > 78 && yawRange < 12 && fastPlacements >= sorted.size - 1 && sneakingRatio < 0.35) {
            return CheckResult.Fail(
                "count=${sorted.size} pitch=${"%.1f".format(averagePitch)} yaw=${"%.1f".format(yawRange)}"
            )
        }

        if (totalTime < 600 && sprintPlacements >= sorted.size - 1 && averagePitch > 70 && sneakingRatio < 0.2) {
            return CheckResult.Fail("sprintBridge n=${sorted.size}")
        }

        return CheckResult.Pass
    }
}
