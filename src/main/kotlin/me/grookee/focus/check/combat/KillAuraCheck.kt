package me.grookee.focus.check.combat

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.CombatContext

class KillAuraCheck(plugin: FocusPlugin) : Check<CombatContext>(
    plugin = plugin,
    name = "KillAura",
    category = CheckCategory.COMBAT,
    description = "Detects automated combat patterns"
) {

    override fun evaluate(context: CombatContext): CheckResult {
        if (context.distance > 4.5) {
            return CheckResult.Fail("reach=${String.format("%.2f", context.distance)}")
        }
        if (context.cps > 15.0) {
            return CheckResult.Fail("cps=${String.format("%.1f", context.cps)}", weight = 1.5)
        }

        val attackSample = context.attackSnapshot
        if (context.cps >= 12.0 && attackSample.deviation < 2.5 && attackSample.range < 8) {
            return CheckResult.Fail(
                "cps=${String.format("%.1f", context.cps)} dev=${String.format("%.2f", attackSample.deviation)}"
            )
        }
        if (context.attackedWithinTick && attackSample.lastInterval != null && attackSample.lastInterval < 45) {
            return CheckResult.Fail("interval=${attackSample.lastInterval}ms")
        }

        val rotation = context.rotationDelta
        if (rotation.pitch > 89f || rotation.pitch < -89f) {
            return CheckResult.Fail("pitch=${String.format("%.1f", rotation.pitch)}")
        }
        if (context.cps >= 9.0 && rotation.composite < 0.4f && attackSample.deviation < 1.8) {
            return CheckResult.Fail("static aim cps=${String.format("%.1f", context.cps)}")
        }
        return CheckResult.Pass
    }
}
