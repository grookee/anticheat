package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import org.bukkit.util.Vector
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class OmniSprintCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "OmniSprint",
    category = CheckCategory.MOVEMENT,
    description = "Detects sprinting in invalid directions"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (!data.isSprinting) {
            return CheckResult.Pass
        }
        if (context.environment.inLiquid || context.to.onClimbable) {
            return CheckResult.Pass
        }
        val horizontal = context.delta.horizontal
        if (horizontal < 0.18) {
            return CheckResult.Pass
        }
        val yawRadians = Math.toRadians(context.to.yaw.toDouble())
        val forward = Vector(-sin(yawRadians), 0.0, cos(yawRadians))
        val movement = Vector(context.delta.deltaX, 0.0, context.delta.deltaZ)
        if (movement.lengthSquared() < 1E-4) {
            return CheckResult.Pass
        }
        val dot = forward.normalize().dot(movement.normalize())
        if (dot < -0.3 && horizontal > 0.19) {
            return CheckResult.Fail("dot=${"%.2f".format(dot)} h=${"%.2f".format(horizontal)}")
        }
        if (abs(dot) < 0.15 && horizontal > 0.28) {
            return CheckResult.Fail("strafe dot=${"%.2f".format(dot)}")
        }
        return CheckResult.Pass
    }
}
