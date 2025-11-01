package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import org.bukkit.Material
import kotlin.math.abs

class JesusCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Jesus",
    category = CheckCategory.MOVEMENT,
    description = "Detects walking on liquid surfaces"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        if (!context.environment.onLiquidSurface) {
            return CheckResult.Pass
        }
        if (context.environment.feetBlockType == Material.WATER_LILY) {
            return CheckResult.Pass
        }
        val data = context.playerData
        if (data.hasPendingVelocity() || data.airTicks < 6) {
            return CheckResult.Pass
        }
        val horizontal = context.delta.horizontal
        if (horizontal < 0.12) {
            return CheckResult.Pass
        }
        val deltaY = context.delta.deltaY
        if (abs(deltaY) < 0.08) {
            return CheckResult.Fail("h=${"%.2f".format(horizontal)} dy=${"%.3f".format(deltaY)}")
        }
        if (deltaY > 0.12) {
            return CheckResult.Fail("rise dy=${"%.3f".format(deltaY)}")
        }
        return CheckResult.Pass
    }
}
