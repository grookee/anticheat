package me.grookee.focus.check

import me.grookee.focus.FocusPlugin
import me.grookee.focus.config.CheckSettings
import me.grookee.focus.config.FocusConfiguration
import me.grookee.focus.data.AttackSnapshot
import me.grookee.focus.data.PlayerData
import me.grookee.focus.data.RotationSnapshot
import org.bukkit.Material
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max

abstract class Check<C : CheckContext>(
    protected val plugin: FocusPlugin,
    val name: String,
    val category: CheckCategory,
    val description: String
) {

    private val buffers = ConcurrentHashMap<UUID, Double>()
    private val settingsReference = AtomicReference<Pair<FocusConfiguration, CheckSettings>?>(null)

    private fun resolveSettings(): CheckSettings {
        val configuration = plugin.configuration
        val cached = settingsReference.get()
        if (cached == null || cached.first !== configuration) {
            val fresh = configuration.settingsFor(this)
            settingsReference.set(configuration to fresh)
            return fresh
        }
        return cached.second
    }

    fun handle(context: C) {
        val playerData = context.playerData
        val player = playerData.player ?: return
        val settings = resolveSettings()
        if (!settings.enabled) {
            reset(playerData)
            return
        }
        val buffer = buffers.getOrDefault(player.uniqueId, 0.0)
        when (val result = evaluate(context)) {
            CheckResult.Pass -> buffers[player.uniqueId] = max(0.0, buffer - settings.decay)
            is CheckResult.Fail -> {
                val newBuffer = (buffer + result.weight).coerceAtMost(settings.maxBuffer)
                buffers[player.uniqueId] = newBuffer
                if (newBuffer >= settings.maxBuffer) {
                    val violations = playerData.violations.recordViolation(name)
                    plugin.alertService.handleAlert(player, this, violations, result.evidence)
                    if (plugin.configuration.shouldAutoban(this, playerData, violations)) {
                        playerData.flagAutoban()
                        plugin.server.scheduler.runTask(plugin) {
                            player.kickPlayer("Focus detected suspicious activity.")
                        }
                    }
                    buffers[player.uniqueId] = 0.0
                }
            }
        }
    }

    fun reset(playerData: PlayerData) {
        buffers.remove(playerData.uuid)
    }

    protected abstract fun evaluate(context: C): CheckResult
}

sealed class CheckContext(val playerData: PlayerData)

data class MoveContext(
    val from: PlayerMotion,
    val to: PlayerMotion,
    val delta: MotionDelta,
    val timeSinceLastVelocity: Long,
    val interval: Long,
    val rotation: RotationDelta,
    val environment: MovementEnvironment,
    private val data: PlayerData,
    val fallDistance: Double = data.fallDistance,
    val previousFallDistance: Double = data.lastFallDistance,
    val wasRecentTeleport: Boolean = System.currentTimeMillis() - data.lastTeleportTimestamp < 750,
    val inventoryOpenTicks: Int = data.inventoryOpenTicks,
    val usingItem: Boolean = data.isUsingItem,
    val sprinting: Boolean = data.isSprinting,
    val sneaking: Boolean = data.isSneaking
) : CheckContext(data)

data class CombatContext(
    val victimHealth: Double,
    val distance: Double,
    val cps: Double,
    val attackedWithinTick: Boolean,
    val rotationDelta: RotationDelta,
    val attackSnapshot: AttackSnapshot,
    val rotationSnapshot: RotationSnapshot,
    private val data: PlayerData,
    val horizontalDistance: Double = distance,
    val facingAccuracy: Double = 1.0,
    val victimEyeDistance: Double = distance,
    val victimVerticalDifference: Double = 0.0,
    val ping: Int = data.ping,
    val timeSinceLastAttack: Long = data.timeSinceLastAttack(),
    val sprinting: Boolean = data.isSprinting,
    val attackerInLiquid: Boolean = false,
    val victimInLiquid: Boolean = false,
    val victimOnLiquidSurface: Boolean = false,
    val victimOnClimbable: Boolean = false,
    val victimInCobweb: Boolean = false,
    val victimOnSlab: Boolean = false,
    val victimOnStair: Boolean = false,
    val victimOnSoulSand: Boolean = false,
    val victimHorizontalVelocity: Double = 0.0,
    val attackerHasPendingVelocity: Boolean = data.hasPendingVelocity(),
    val attackerGroundTicks: Int = data.groundTicks,
    val victimGroundState: Boolean = true
) : CheckContext(data)

data class VelocityContext(
    val velocityTicks: Int,
    val velocityMagnitude: Double,
    private val data: PlayerData
) : CheckContext(data)

data class PlayerMotion(
    val x: Double,
    val y: Double,
    val z: Double,
    val yaw: Float,
    val pitch: Float,
    val onGround: Boolean,
    val inLiquid: Boolean,
    val onIce: Boolean,
    val onClimbable: Boolean
)

data class MotionDelta(
    val deltaX: Double,
    val deltaY: Double,
    val deltaZ: Double,
    val horizontal: Double
)

data class RotationDelta(
    val yaw: Float,
    val pitch: Float
) {
    val yawAbs: Float = kotlin.math.abs(yaw)
    val pitchAbs: Float = kotlin.math.abs(pitch)
    val composite: Float = kotlin.math.sqrt(yaw * yaw + pitch * pitch)
}

data class MovementEnvironment(
    val hasCeiling: Boolean,
    val nearbySolid: Boolean,
    val onSlab: Boolean,
    val onStair: Boolean,
    val inCobweb: Boolean,
    val onLiquidSurface: Boolean,
    val inLiquid: Boolean,
    val blockBelowSolid: Boolean,
    val blockBelowType: Material,
    val feetBlockType: Material,
    val onSoulSand: Boolean,
    val onSlime: Boolean
) {
    val restricted: Boolean
        get() = hasCeiling || inCobweb
}

sealed interface CheckResult {
    data object Pass : CheckResult
    data class Fail(val evidence: String, val weight: Double = 1.0) : CheckResult
}
