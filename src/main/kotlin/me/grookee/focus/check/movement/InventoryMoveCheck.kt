package me.grookee.focus.check.movement

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CheckResult
import me.grookee.focus.check.MoveContext

class InventoryMoveCheck(plugin: FocusPlugin) : Check<MoveContext>(
    plugin = plugin,
    name = "InventoryMove",
    category = CheckCategory.MOVEMENT,
    description = "Detects movement while a container is open"
) {

    override fun evaluate(context: MoveContext): CheckResult {
        val data = context.playerData
        if (!data.isInventoryOpen || data.inventoryOpenTicks < 4) {
            return CheckResult.Pass
        }
        if (context.environment.inLiquid || context.to.onClimbable) {
            return CheckResult.Pass
        }
        val horizontal = context.delta.horizontal
        if (horizontal > 0.11 && context.interval < 120) {
            return CheckResult.Fail(
                "inv=${data.inventoryOpenTicks} h=${"%.3f".format(horizontal)}"
            )
        }
        return CheckResult.Pass
    }
}
