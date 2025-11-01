package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class StepCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Step",
    category = CheckCategory.MOVEMENT,
    description = "Detects unnatural vertical stepping"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        if (!context.to.onGround || !context.from.onGround) {
            return CheckResult.Pass
        }
        if (context.environment.onStair || context.environment.onSlab || context.environment.hasCeiling) {
            return CheckResult.Pass
        }
        if (context.environment.inLiquid || context.to.onClimbable) {
            return CheckResult.Pass
        }
        if (context.playerData.hasPendingVelocity()) {
            return CheckResult.Pass
        }

        val deltaY = context.delta.deltaY
        if (deltaY <= 0.5) {
            return CheckResult.Pass
        }
        if (deltaY > 0.95 && deltaY < 1.5) {
            return CheckResult.Fail("dy=${"%.3f".format(deltaY)}", weight = 1.25)
        }
        if (deltaY > 0.6 && !context.environment.blockBelowSolid) {
            return CheckResult.Fail("airStep dy=${"%.3f".format(deltaY)}")
        }
        if (deltaY > 0.6 && abs(context.delta.horizontal) < 0.08 && context.playerData.airTicks < 2) {
            return CheckResult.Fail("step dy=${"%.3f".format(deltaY)}")
        }
        return CheckResult.Pass
    }
}
