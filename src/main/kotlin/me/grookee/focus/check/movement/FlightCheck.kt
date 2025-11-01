package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class FlightCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Flight",
    category = CheckCategory.MOVEMENT,
    description = "Detects hovering without velocity"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val motion = context.to
        if (motion.inLiquid || motion.onClimbable) {
            return CheckResult.Pass
        }
        if (context.timeSinceLastVelocity < 700L) {
            return CheckResult.Pass
        }
        if (context.environment.restricted) {
            return CheckResult.Pass
        }

        val airTicks = context.playerData.airTicks
        val deltaY = context.delta.deltaY
        if (!motion.onGround && airTicks > 12 && abs(deltaY) < 0.005) {
            return CheckResult.Fail("hover dy=${"%.4f".format(deltaY)}", weight = 1.5)
        }

        if (!motion.onGround && deltaY > 0.45 && airTicks > 3) {
            return CheckResult.Fail("ascend dy=${"%.3f".format(deltaY)}", weight = 1.0)
        }
        return CheckResult.Pass
    }
}
