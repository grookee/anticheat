package me.grookee.focus.check.combat

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.CombatContext
import kotlin.math.abs
import kotlin.math.max

class ReachCheck(plugin: FocusPlugin) : Check<CombatContext>(
    plugin = plugin,
    name = "Reach",
    category = CheckCategory.COMBAT,
    description = "Detects excessive attack reach"
) {

    override fun evaluate(context: CombatContext): CheckResult {
        val data = context.playerData
        val base = 3.05
        val pingAllowance = (context.ping.coerceAtMost(300) / 230.0)
        val sprintAllowance = if (context.sprinting) 0.25 else 0.0
        val velocityAllowance = if (context.attackerHasPendingVelocity) {
            0.4
        } else {
            data.lastVelocityMagnitude * 0.18
        }
        var limit = base + pingAllowance + sprintAllowance + velocityAllowance
        if (context.attackerInLiquid || context.victimInLiquid) {
            return CheckResult.Pass
        }
        if (context.victimOnClimbable || context.victimInCobweb) {
            return CheckResult.Pass
        }
        if (context.victimOnLiquidSurface) {
            limit += 0.32
        }
        if (context.victimOnSlab || context.victimOnStair) {
            limit += 0.1
        }
        if (context.victimOnSoulSand) {
            limit += 0.18
        }
        if (!context.victimGroundState) {
            limit += 0.12
        }
        if (context.victimHorizontalVelocity > 0.35) {
            limit += context.victimHorizontalVelocity * 0.35
        }
        if (abs(context.victimVerticalDifference) > 1.75) {
            limit += 0.22
        }
        if (context.attackerGroundTicks < 6) {
            limit += 0.18
        }
        val horizontal = context.horizontalDistance
        if (horizontal > limit && horizontal > 3.0) {
            return CheckResult.Fail(
                "reach=${"%.2f".format(horizontal)} lim=${"%.2f".format(limit)}",
                weight = max(1.0, (horizontal - limit) * 4)
            )
        }
        if (context.victimEyeDistance > limit + 0.35 && context.facingAccuracy > 0.2) {
            return CheckResult.Fail("eye=${"%.2f".format(context.victimEyeDistance)}")
        }
        return CheckResult.Pass
    }
}
