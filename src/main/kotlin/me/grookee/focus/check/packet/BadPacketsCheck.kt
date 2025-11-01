package me.grookee.focus.check.packet

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext

class BadPacketsCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "BadPackets",
    category = CheckCategory.PACKET,
    description = "Detects invalid movement packet combinations"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val delta = context.delta
        if (!delta.deltaX.isFinite() || !delta.deltaY.isFinite() || !delta.deltaZ.isFinite()) {
            return CheckResult.Fail("non-finite delta", weight = 1.5)
        }
        val data = context.playerData
        if (context.to.inLiquid || context.environment.inLiquid) {
            return CheckResult.Pass
        }
        if (context.environment.onSlime || context.environment.onSoulSand) {
            return CheckResult.Pass
        }
        if (data.hasPendingVelocity()) {
            return CheckResult.Pass
        }

        if (context.to.onGround && !context.environment.blockBelowSolid && !context.environment.onSlab && !context.environment.onStair) {
            if (!context.environment.onLiquidSurface && data.airTicks > 4) {
                return CheckResult.Fail("spoof ground")
            }
        }

        if (context.from.onGround && context.to.onGround && delta.deltaY > 0.6 && !context.environment.onStair && !context.environment.onSlab) {
            return CheckResult.Fail("dy=${"%.3f".format(delta.deltaY)}")
        }

        if (delta.horizontal > 5.0) {
            return CheckResult.Fail("h=${"%.2f".format(delta.horizontal)}")
        }

        if (context.interval < 40 && delta.horizontal > 0.4 && data.ping < 150) {
            return CheckResult.Fail("fast packets")
        }

        return CheckResult.Pass
    }
}
