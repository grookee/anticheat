package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext

class TimerCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Timer",
    category = CheckCategory.MOVEMENT,
    description = "Detects abnormal movement intervals"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        if (context.environment.restricted || context.to.inLiquid || context.to.onClimbable) {
            return CheckResult.Pass
        }

        val interval = context.interval
        if (interval >= 45) {
            return CheckResult.Pass
        }

        val horizontal = context.delta.horizontal
        if (interval < 25 && horizontal > 0.08) {
            return CheckResult.Fail("t=${interval}ms h=${"%.3f".format(horizontal)}", weight = 1.25)
        }

        if (interval < 35 && horizontal > 0.15) {
            return CheckResult.Fail("t=${interval}ms h=${"%.3f".format(horizontal)}")
        }

        return CheckResult.Pass
    }
}
