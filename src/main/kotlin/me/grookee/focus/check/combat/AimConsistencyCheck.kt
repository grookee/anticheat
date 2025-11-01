package me.grookee.focus.check.combat

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.CombatContext
import kotlin.math.abs

class AimConsistencyCheck(plugin: FocusPlugin) : Check<CombatContext>(
    plugin = plugin,
    name = "AimConsistency",
    category = CheckCategory.COMBAT,
    description = "Monitors rotation stability during combat"
) {

    override fun evaluate(context: CombatContext): CheckResult {
        if (context.cps < 6.0) {
            return CheckResult.Pass
        }
        val rotationSnapshot = context.rotationSnapshot
        if (rotationSnapshot.size < 12) {
            return CheckResult.Pass
        }

        val rotation = context.rotationDelta
        if (abs(rotation.pitch) > 90f) {
            return CheckResult.Fail("pitch=${"%.1f".format(rotation.pitch)}")
        }

        if (context.cps >= 10.0 && rotationSnapshot.yawDeviation < 0.6 && rotationSnapshot.averageYaw < 1.5) {
            return CheckResult.Fail(
                "yawDev=${"%.2f".format(rotationSnapshot.yawDeviation)} avg=${"%.2f".format(rotationSnapshot.averageYaw)}"
            )
        }

        if (context.cps >= 9.0 && rotation.composite < 0.3f && rotationSnapshot.pitchDeviation < 0.4) {
            return CheckResult.Fail(
                "rot=${"%.2f".format(rotation.composite)} pitchDev=${"%.2f".format(rotationSnapshot.pitchDeviation)}"
            )
        }

        return CheckResult.Pass
    }
}
