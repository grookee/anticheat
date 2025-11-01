package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext
import kotlin.math.abs

class BlinkCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "Blink",
    category = CheckCategory.PACKET,
    description = "Detects delayed packet bursts"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (context.wasRecentTeleport || data.hasPendingVelocity()) {
            return CheckResult.Pass
        }
        if (context.to.inLiquid || context.environment.onLiquidSurface) {
            return CheckResult.Pass
        }
        if (data.ping > 275) {
            return CheckResult.Pass
        }

        val interval = context.interval
        if (interval <= 120) {
            return CheckResult.Pass
        }

        val horizontal = context.delta.horizontal
        val vertical = abs(context.delta.deltaY)
        if (interval >= 240 && horizontal > 0.45) {
            return CheckResult.Fail("t=${interval}ms h=${"%.2f".format(horizontal)}")
        }
        if (interval >= 160 && (horizontal > 1.25 || vertical > 1.4)) {
            return CheckResult.Fail("t=${interval}ms d=${"%.2f".format(horizontal + vertical)}", weight = 1.35)
        }
        if (interval >= 200 && horizontal > 0.9 && data.airTicks < 2) {
            return CheckResult.Fail("burst t=${interval} h=${"%.2f".format(horizontal)}")
        }
        return CheckResult.Pass
    }
}
