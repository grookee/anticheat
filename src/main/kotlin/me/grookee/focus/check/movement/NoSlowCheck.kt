package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext

class NoSlowCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "NoSlow",
    category = CheckCategory.MOVEMENT,
    description = "Detects moving too fast while using items"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (!data.isUsingItem) {
            return CheckResult.Pass
        }
        if (context.environment.inLiquid || context.to.onClimbable) {
            return CheckResult.Pass
        }
        val base = if (context.to.onGround) 0.18 else 0.24
        val allowance = (data.ping.coerceAtMost(250) / 1300.0) + (data.lastVelocityMagnitude * 0.25)
        val limit = base + allowance
        val horizontal = context.delta.horizontal
        if (horizontal > limit && horizontal > 0.11) {
            return CheckResult.Fail("h=${"%.3f".format(horizontal)} lim=${"%.3f".format(limit)}")
        }
        return CheckResult.Pass
    }
}
