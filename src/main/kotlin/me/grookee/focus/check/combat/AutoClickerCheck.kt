package me.grookee.focus.check.combat

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.CombatContext

class AutoClickerCheck(plugin: FocusPlugin) : Check<CombatContext>(
    plugin = plugin,
    name = "AutoClicker",
    category = CheckCategory.COMBAT,
    description = "Detects automated clicking patterns"
) {

    override fun evaluate(context: CombatContext): CheckResult {
        val snapshot = context.attackSnapshot
        if (snapshot.size < 8 || context.cps < 8.0) {
            return CheckResult.Pass
        }

        if (context.cps > 16.0) {
            return CheckResult.Fail("cps=${"%.1f".format(context.cps)}", weight = 1.5)
        }

        if (snapshot.deviation < 2.0 && snapshot.range < 6) {
            return CheckResult.Fail(
                "dev=${"%.2f".format(snapshot.deviation)} range=${snapshot.range}"
            )
        }

        val lastInterval = snapshot.lastInterval
        if (context.attackedWithinTick && lastInterval != null && lastInterval < 45) {
            return CheckResult.Fail("interval=${lastInterval}ms")
        }

        return CheckResult.Pass
    }
}
