package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.max

class SpeedCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Speed",
    category = CheckCategory.MOVEMENT,
    description = "Detects abnormal horizontal acceleration"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val motion = context.to
        if (motion.inLiquid || motion.onIce || motion.onClimbable) {
            return CheckResult.Pass
        }
        if (context.timeSinceLastVelocity < 450L) {
            return CheckResult.Pass
        }

        if (context.environment.onSlab || context.environment.onStair || context.environment.nearbySolid) {
            return CheckResult.Pass
        }

        val horizontal = context.delta.horizontal
        val tickModifier = (50.0 / context.interval.coerceAtLeast(1)).coerceIn(0.6, 1.6)
        val baseSpeed = baseGroundSpeed(context) * tickModifier
        if (horizontal > baseSpeed) {
            val formatted = String.format("%.3f", horizontal)
            val formattedLimit = String.format("%.3f", baseSpeed)
            return CheckResult.Fail("h=$formatted lim=$formattedLimit", weight = max(1.0, (horizontal - baseSpeed) * 20))
        }
        return CheckResult.Pass
    }

    private fun baseGroundSpeed(context: MoveContext): Double {
        val motion = context.to
        val friction = if (motion.onGround) 0.286 else 0.36
        val compensation = context.playerData.ping.coerceAtMost(300) / 1000.0
        val velocityBoost = context.playerData.lastVelocityMagnitude * 0.1
        return friction + compensation + velocityBoost
    }
}
