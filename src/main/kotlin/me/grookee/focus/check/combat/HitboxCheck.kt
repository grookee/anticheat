package me.grookee.focus.check.combat

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.CombatContext
import kotlin.math.abs

class HitboxCheck(plugin: FocusPlugin) : Check<CombatContext>(
    plugin = plugin,
    name = "Hitbox",
    category = CheckCategory.COMBAT,
    description = "Detects attacks that ignore player hitboxes"
) {

    override fun evaluate(context: CombatContext): CheckResult {
        if (context.distance < 1.0) {
            return CheckResult.Pass
        }
        val facing = context.facingAccuracy
        if (facing < 0.1 && context.horizontalDistance > 2.5 && context.timeSinceLastAttack < 120) {
            return CheckResult.Fail("facing=${"%.2f".format(facing)}")
        }
        val vertical = abs(context.victimVerticalDifference)
        if (vertical > 1.8 && context.distance < 3.2) {
            return CheckResult.Fail("vertical=${"%.2f".format(vertical)}")
        }
        val rotation = context.rotationDelta
        if (context.attackSnapshot.deviation < 1.0 && rotation.yawAbs < 0.2f && facing < 0.25) {
            return CheckResult.Fail("static aim facing=${"%.2f".format(facing)}")
        }
        return CheckResult.Pass
    }
}
