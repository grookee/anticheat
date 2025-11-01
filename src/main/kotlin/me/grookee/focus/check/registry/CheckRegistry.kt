package me.grookee.focus.check.registry

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.Check
import me.grookee.focus.check.CheckCategory
import me.grookee.focus.check.CombatContext
import me.grookee.focus.check.MoveContext
import me.grookee.focus.check.VelocityContext
import me.grookee.focus.check.combat.AimConsistencyCheck
import me.grookee.focus.check.combat.AutoClickerCheck
import me.grookee.focus.check.combat.HitboxCheck
import me.grookee.focus.check.combat.KillAuraCheck
import me.grookee.focus.check.combat.ReachCheck
import me.grookee.focus.check.movement.BlinkCheck
import me.grookee.focus.check.movement.FlightCheck
import me.grookee.focus.check.movement.InventoryMoveCheck
import me.grookee.focus.check.movement.JesusCheck
import me.grookee.focus.check.movement.NoFallCheck
import me.grookee.focus.check.movement.NoSlowCheck
import me.grookee.focus.check.movement.OmniSprintCheck
import me.grookee.focus.check.movement.ScaffoldCheck
import me.grookee.focus.check.movement.SpeedCheck
import me.grookee.focus.check.movement.StepCheck
import me.grookee.focus.check.movement.TimerCheck
import me.grookee.focus.check.movement.TowerCheck
import me.grookee.focus.check.movement.VelocityCheck
import me.grookee.focus.check.packet.BadPacketsCheck
import me.grookee.focus.data.PlayerData

class CheckRegistry(private val plugin: FocusPlugin) {

    private val movementChecks: MutableList<Check<MoveContext>> = mutableListOf()
    private val combatChecks: MutableList<Check<CombatContext>> = mutableListOf()
    private val velocityChecks: MutableList<Check<VelocityContext>> = mutableListOf()
    private val allChecks: MutableList<Check<*>> = mutableListOf()

    val size: Int
        get() = allChecks.size

    fun registerDefaults() {
        registerMovement(BadPacketsCheck(plugin))
        registerMovement(BlinkCheck(plugin))
        registerMovement(SpeedCheck(plugin))
        registerMovement(FlightCheck(plugin))
        registerMovement(TimerCheck(plugin))
        registerMovement(VelocityCheck(plugin))
        registerMovement(NoFallCheck(plugin))
        registerMovement(JesusCheck(plugin))
        registerMovement(StepCheck(plugin))
        registerMovement(NoSlowCheck(plugin))
        registerMovement(InventoryMoveCheck(plugin))
        registerMovement(OmniSprintCheck(plugin))
        registerMovement(ScaffoldCheck(plugin))
        registerMovement(TowerCheck(plugin))
        registerCombat(KillAuraCheck(plugin))
        registerCombat(AutoClickerCheck(plugin))
        registerCombat(AimConsistencyCheck(plugin))
        registerCombat(ReachCheck(plugin))
        registerCombat(HitboxCheck(plugin))
    }

    fun registerMovement(check: Check<MoveContext>) {
        movementChecks += check
        allChecks += check
    }

    fun registerCombat(check: Check<CombatContext>) {
        combatChecks += check
        allChecks += check
    }

    fun registerVelocity(check: Check<VelocityContext>) {
        velocityChecks += check
        allChecks += check
    }

    fun handleMove(context: MoveContext) {
        for (check in movementChecks) {
            check.handle(context)
        }
    }

    fun handleCombat(context: CombatContext) {
        for (check in combatChecks) {
            check.handle(context)
        }
    }

    fun handleVelocity(context: VelocityContext) {
        for (check in velocityChecks) {
            check.handle(context)
        }
    }

    fun reset(playerData: PlayerData) {
        allChecks.forEach { it.reset(playerData) }
    }

    fun all(): List<Check<*>> = allChecks.toList()

    fun countsByCategory(): Map<CheckCategory, Int> {
        return allChecks.groupingBy { it.category }.eachCount()
    }
}
