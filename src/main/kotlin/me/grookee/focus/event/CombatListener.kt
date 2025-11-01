package me.grookee.focus.event

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.CombatContext
import me.grookee.focus.util.BlockUtil
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import kotlin.math.hypot

class CombatListener(private val plugin: FocusPlugin) : Listener {

    @EventHandler
    fun onAttack(event: EntityDamageByEntityEvent) {
        val attacker = extractAttacker(event.damager) ?: return
        val playerData = plugin.playerDataManager.get(attacker)
        val timeSinceLastAttack = playerData.timeSinceLastAttack()
        playerData.recordAttack()

        val victim = event.entity as? LivingEntity ?: return
        val attackerEye = attacker.eyeLocation
        val victimEye = victim.eyeLocation
        val toVictim = victimEye.toVector().subtract(attackerEye.toVector())
        val horizontalDistance = hypot(toVictim.x, toVictim.z)
        val victimEyeDistance = toVictim.length()
        val facing = attackerEye.direction.normalize()
        val normalizedVector = toVictim.clone()
        val facingAccuracy = if (normalizedVector.lengthSquared() > 0.0001) {
            normalizedVector.normalize().dot(facing)
        } else {
            1.0
        }
        val distance = attackerEye.distance(victimEye)
        val attackerInLiquid = BlockUtil.isLiquid(attacker.location)
        val victimLocation = victim.location
        val victimInLiquid = BlockUtil.isLiquid(victimLocation)
        val victimOnLiquidSurface = BlockUtil.isOnLiquidSurface(victimLocation)
        val victimOnClimbable = BlockUtil.isClimbable(victimLocation)
        val victimInCobweb = BlockUtil.isInCobweb(victimLocation)
        val victimOnSlab = BlockUtil.isOnSlab(victimLocation)
        val victimOnStair = BlockUtil.isOnStair(victimLocation)
        val victimOnSoulSand = BlockUtil.isOnSoulSand(victimLocation)
        val victimHorizontalVelocity = kotlin.math.hypot(victim.velocity.x, victim.velocity.z)
        val victimGroundState = victim.isOnGround
        val context = CombatContext(
            victimHealth = victim.health,
            distance = distance,
            cps = playerData.currentCps(),
            attackedWithinTick = System.currentTimeMillis() - playerData.lastMoveTimestamp < 50,
            rotationDelta = playerData.lastRotationDelta,
            attackSnapshot = playerData.attackSnapshot(),
            rotationSnapshot = playerData.rotationSnapshot(),
            data = playerData,
            horizontalDistance = horizontalDistance,
            facingAccuracy = facingAccuracy,
            victimEyeDistance = victimEyeDistance,
            victimVerticalDifference = victimEye.y - attackerEye.y,
            ping = playerData.ping,
            timeSinceLastAttack = timeSinceLastAttack,
            sprinting = attacker.isSprinting,
            attackerInLiquid = attackerInLiquid,
            victimInLiquid = victimInLiquid,
            victimOnLiquidSurface = victimOnLiquidSurface,
            victimOnClimbable = victimOnClimbable,
            victimInCobweb = victimInCobweb,
            victimOnSlab = victimOnSlab,
            victimOnStair = victimOnStair,
            victimOnSoulSand = victimOnSoulSand,
            victimHorizontalVelocity = victimHorizontalVelocity,
            attackerHasPendingVelocity = playerData.hasPendingVelocity(),
            attackerGroundTicks = playerData.groundTicks,
            victimGroundState = victimGroundState
        )
        plugin.checkRegistry.handleCombat(context)
    }

    private fun extractAttacker(damager: org.bukkit.entity.Entity): Player? {
        return when (damager) {
            is Player -> damager
            is org.bukkit.entity.Projectile -> damager.shooter as? Player
            else -> null
        }
    }
}
