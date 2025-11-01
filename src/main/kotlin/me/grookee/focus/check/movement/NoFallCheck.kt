package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs
import kotlin.math.max

class NoFallCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "NoFall",
    category = CheckCategory.MOVEMENT,
    description = "Detects spoofed ground packets after extended falls"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (context.environment.inLiquid || context.environment.onLiquidSurface || context.to.inLiquid) {
            return CheckResult.Pass
        }
        if (context.environment.onSlime || context.environment.onSoulSand) {
            return CheckResult.Pass
        }
        if (data.hasPendingVelocity() || data.timeSinceVelocity() < 450) {
            return CheckResult.Pass
        }

        val lastFall = max(context.previousFallDistance, data.lastVelocityMagnitude * 0.3)
        if (lastFall < 3.4) {
            return CheckResult.Pass
        }

        if (context.to.onGround) {
            if (!context.environment.blockBelowSolid && !context.environment.onSlab && !context.environment.onStair) {
                return CheckResult.Fail("fall=${"%.2f".format(lastFall)} groundSpoof", weight = 1.4)
            }
            val deltaY = context.delta.deltaY
            if (abs(deltaY) < 0.12 && data.airTicks > 6) {
                return CheckResult.Fail("fall=${"%.2f".format(lastFall)} dy=${"%.3f".format(deltaY)}")
            }
        }

        return CheckResult.Pass
    }
}
