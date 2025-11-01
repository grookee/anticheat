package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class VelocityCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Velocity",
    category = CheckCategory.MOVEMENT,
    description = "Ensures knockback is applied"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (!data.hasPendingVelocity()) {
            return CheckResult.Pass
        }
        if (data.velocityTicks < 3 || data.velocityTicks > 12) {
            return CheckResult.Pass
        }
        if (context.environment.nearbySolid || context.environment.restricted || context.to.inLiquid) {
            return CheckResult.Pass
        }

        val expected = (data.lastVelocityMagnitude * 0.42).coerceAtLeast(0.2)
        val horizontal = context.delta.horizontal
        val vertical = abs(context.delta.deltaY)
        val moved = horizontal > expected || vertical > expected
        if (moved) {
            data.markVelocityConsumed()
            return CheckResult.Pass
        }

        return CheckResult.Fail(
            "vel=${"%.2f".format(data.lastVelocityMagnitude)} move=${"%.3f".format(horizontal)}"
        )
    }
}
