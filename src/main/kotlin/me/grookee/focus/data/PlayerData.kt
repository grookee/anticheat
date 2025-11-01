package me.grookee.focus.data

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.MotionDelta
import me.grookee.focus.check.PlayerMotion
import me.grookee.focus.check.RotationDelta
import me.grookee.focus.util.BlockUtil
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.util.Vector
import java.util.UUID
import java.util.ArrayDeque
import java.lang.ref.WeakReference
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

class PlayerData(
    private val plugin: FocusPlugin,
    val uuid: UUID
) {

    val violations: ViolationTracker = ViolationTracker(uuid) { plugin.violationStore }

    var lastMotion: PlayerMotion? = null
        private set

    var lastDelta: MotionDelta = MotionDelta(0.0, 0.0, 0.0, 0.0)
        private set

    var lastRotationDelta: RotationDelta = RotationDelta(0f, 0f)
        private set

    var lastMoveTimestamp: Long = System.currentTimeMillis()
        private set

    var lastMoveInterval: Long = 50
        private set

    var lastVelocityTimestamp: Long = 0
        private set

    var lastVelocityMagnitude: Double = 0.0
        private set

    var velocityConsumed: Boolean = true
        private set

    private val attackTimestamps: ArrayDeque<Long> = ArrayDeque()
    private val attackIntervals: ArrayDeque<Long> = ArrayDeque()
    private var lastAttackTimestamp: Long = 0

    var fallDistance: Double = 0.0
        private set

    var lastFallDistance: Double = 0.0
        private set

    var lastTeleportTimestamp: Long = 0
        private set

    var isSprinting: Boolean = false
        private set

    var isSneaking: Boolean = false
        private set

    private var usingItemTicks: Int = 0

    private var inventoryOpen: Boolean = false
    var inventoryOpenTicks: Int = 0
        private set

    private val blockPlacements: ArrayDeque<BlockPlacement> = ArrayDeque()
    var lastPlacement: BlockPlacement? = null
        private set

    val isUsingItem: Boolean
        get() = usingItemTicks > 0

    val isInventoryOpen: Boolean
        get() = inventoryOpen

    private val yawDeltas: ArrayDeque<Float> = ArrayDeque()
    private val pitchDeltas: ArrayDeque<Float> = ArrayDeque()

    var isFlaggedForAutoban: Boolean = false
        private set

    var airTicks: Int = 0
        private set

    var groundTicks: Int = 0
        private set

    var velocityTicks: Int = 0
        private set

    private var playerReference: WeakReference<Player>? = null

    val player: Player?
        get() {
            val cached = playerReference?.get()
            if (cached != null) {
                return cached
            }
            val resolved = plugin.server.getPlayer(uuid)
            if (resolved != null) {
                playerReference = WeakReference(resolved)
            }
            return resolved
        }

    fun bind(player: Player) {
        playerReference = WeakReference(player)
    }

    fun unbind() {
        playerReference?.clear()
        playerReference = null
    }

    val ping: Int
        get() = player?.spigot()?.ping ?: 0

    fun updateMotion(player: Player, from: Location, to: Location) {
        val now = System.currentTimeMillis()
        val previous = lastMotion
        val current = PlayerMotion(
            x = to.x,
            y = to.y,
            z = to.z,
            yaw = to.yaw,
            pitch = to.pitch,
            onGround = to.clone().subtract(0.0, 0.1, 0.0).block.type.isSolid,
            inLiquid = BlockUtil.isLiquid(to),
            onIce = BlockUtil.isIce(to),
            onClimbable = BlockUtil.isClimbable(to)
        )
        lastMoveInterval = max(1, (now - lastMoveTimestamp).toInt()).toLong()
        lastMotion = current
        lastDelta = MotionDelta(
            deltaX = to.x - from.x,
            deltaY = to.y - from.y,
            deltaZ = to.z - from.z,
            horizontal = hypot(to.x - from.x, to.z - from.z)
        )
        lastRotationDelta = if (previous != null) {
            val yawDelta = normalizeYawDelta(current.yaw - previous.yaw)
            val pitchDelta = current.pitch - previous.pitch
            pushRotationDelta(abs(yawDelta), abs(pitchDelta))
            RotationDelta(yawDelta, pitchDelta)
        } else {
            pushRotationDelta(0f, 0f)
            RotationDelta(0f, 0f)
        }
        isSprinting = player.isSprinting
        isSneaking = player.isSneaking
        val deltaY = lastDelta.deltaY
        if (!current.onGround) {
            if (deltaY < 0.0) {
                fallDistance += -deltaY
            }
        } else {
            if (previous?.onGround == false) {
                lastFallDistance = fallDistance
            }
            fallDistance = 0.0
        }
        if (current.inLiquid || current.onClimbable) {
            fallDistance = 0.0
            lastFallDistance = 0.0
        }
        if (current.onGround) {
            groundTicks++
            airTicks = 0
        } else {
            airTicks++
            groundTicks = 0
        }
        if (!velocityConsumed && shouldConsumeVelocity(lastDelta)) {
            velocityConsumed = true
        }
        lastMoveTimestamp = now
    }

    fun applyVelocity(magnitude: Double) {
        lastVelocityTimestamp = System.currentTimeMillis()
        lastVelocityMagnitude = magnitude
        velocityTicks = 0
        velocityConsumed = false
    }

    fun markTeleport() {
        lastTeleportTimestamp = System.currentTimeMillis()
    }

    fun setSprinting(value: Boolean) {
        isSprinting = value
    }

    fun setSneaking(value: Boolean) {
        isSneaking = value
    }

    fun startUsingItem(durationTicks: Int = 8) {
        usingItemTicks = durationTicks.coerceAtLeast(2)
    }

    fun stopUsingItem() {
        usingItemTicks = 0
    }

    fun openInventory() {
        inventoryOpen = true
    }

    fun closeInventory() {
        inventoryOpen = false
        inventoryOpenTicks = 0
    }

    fun recordBlockPlacement(location: Location, yaw: Float, pitch: Float, sneaking: Boolean, sprinting: Boolean) {
        val now = System.currentTimeMillis()
        val placement = BlockPlacement(
            timestamp = now,
            yaw = yaw,
            pitch = pitch,
            horizontalSpeed = lastDelta.horizontal,
            verticalSpeed = lastDelta.deltaY,
            sneaking = sneaking,
            sprinting = sprinting,
            location = Vector(location.x + 0.5, location.y + 0.5, location.z + 0.5)
        )
        blockPlacements.addLast(placement)
        lastPlacement = placement
        prunePlacements(now)
    }

    fun recentPlacements(window: Long = 600L): List<BlockPlacement> {
        val now = System.currentTimeMillis()
        prunePlacements(now)
        return blockPlacements.filter { now - it.timestamp <= window }
    }

    fun placementRate(window: Long = 600L): Int = recentPlacements(window).size

    fun timeSinceVelocity(): Long = System.currentTimeMillis() - lastVelocityTimestamp

    fun tick() {
        val now = System.currentTimeMillis()
        if (now - lastVelocityTimestamp > 1_000) {
            lastVelocityMagnitude = 0.0
            velocityConsumed = true
        }
        if (velocityTicks < Int.MAX_VALUE) {
            velocityTicks++
        }
        if (velocityTicks > 12) {
            velocityConsumed = true
        }
        if (usingItemTicks > 0) {
            usingItemTicks--
        }
        if (inventoryOpen) {
            if (inventoryOpenTicks < Int.MAX_VALUE) {
                inventoryOpenTicks++
            }
        } else if (inventoryOpenTicks != 0) {
            inventoryOpenTicks = 0
        }
        prunePlacements(now)
        if (lastFallDistance > 0.0) {
            lastFallDistance *= 0.98
            if (lastFallDistance < 0.2) {
                lastFallDistance = 0.0
            }
        }
    }

    fun recordAttack() {
        val now = System.currentTimeMillis()
        attackTimestamps.addLast(now)
        while (attackTimestamps.isNotEmpty() && now - attackTimestamps.first() > 1_000) {
            attackTimestamps.removeFirst()
        }
        if (lastAttackTimestamp != 0L) {
            val interval = now - lastAttackTimestamp
            attackIntervals.addLast(interval)
            while (attackIntervals.size > 40) {
                attackIntervals.removeFirst()
            }
        }
        lastAttackTimestamp = now
    }

    fun timeSinceLastAttack(): Long {
        if (lastAttackTimestamp == 0L) {
            return Long.MAX_VALUE
        }
        return System.currentTimeMillis() - lastAttackTimestamp
    }

    fun currentCps(): Double = attackTimestamps.size.toDouble()

    fun hasPendingVelocity(): Boolean = !velocityConsumed && lastVelocityMagnitude > 0.05

    fun markVelocityConsumed() {
        velocityConsumed = true
    }

    fun attackSnapshot(): AttackSnapshot {
        if (attackIntervals.isEmpty()) {
            return AttackSnapshot(average = 0.0, deviation = 0.0, range = 0, size = 0, lastInterval = null)
        }
        val intervals = attackIntervals.toList()
        val average = intervals.map(Long::toDouble).average()
        val variance = intervals.map { interval ->
            val diff = interval.toDouble() - average
            diff * diff
        }.average()
        val deviation = sqrt(variance)
        val maxInterval = intervals.maxOrNull() ?: 0L
        val minInterval = intervals.minOrNull() ?: 0L
        val range = maxInterval - minInterval
        return AttackSnapshot(
            average = average,
            deviation = deviation,
            range = range,
            size = intervals.size,
            lastInterval = intervals.lastOrNull()
        )
    }

    fun rotationSnapshot(): RotationSnapshot {
        if (yawDeltas.isEmpty()) {
            return RotationSnapshot(0.0, 0.0, 0.0, 0.0, 0)
        }
        val yawValues = yawDeltas.map(Float::toDouble)
        val pitchValues = pitchDeltas.map(Float::toDouble)
        val yawAverage = yawValues.average()
        val yawVariance = yawValues.map { value ->
            val diff = value - yawAverage
            diff * diff
        }.average()
        val pitchAverage = pitchValues.average()
        val pitchVariance = pitchValues.map { value ->
            val diff = value - pitchAverage
            diff * diff
        }.average()
        return RotationSnapshot(
            averageYaw = yawAverage,
            yawDeviation = sqrt(yawVariance),
            averagePitch = pitchAverage,
            pitchDeviation = sqrt(pitchVariance),
            size = yawValues.size
        )
    }

    fun reset() {
        violations.clear()
        lastMotion = null
        lastDelta = MotionDelta(0.0, 0.0, 0.0, 0.0)
        lastRotationDelta = RotationDelta(0f, 0f)
        attackTimestamps.clear()
        attackIntervals.clear()
        lastAttackTimestamp = 0
        isFlaggedForAutoban = false
        airTicks = 0
        groundTicks = 0
        velocityTicks = 0
        lastVelocityMagnitude = 0.0
        lastVelocityTimestamp = 0
        velocityConsumed = true
        fallDistance = 0.0
        lastTeleportTimestamp = 0
        isSprinting = false
        isSneaking = false
        usingItemTicks = 0
        inventoryOpen = false
        inventoryOpenTicks = 0
        blockPlacements.clear()
        lastPlacement = null
        lastFallDistance = 0.0
        yawDeltas.clear()
        pitchDeltas.clear()
        lastMoveTimestamp = System.currentTimeMillis()
        lastMoveInterval = 50
    }

    fun flagAutoban() {
        isFlaggedForAutoban = true
    }

    private fun prunePlacements(now: Long = System.currentTimeMillis()) {
        while (blockPlacements.isNotEmpty() && now - blockPlacements.first().timestamp > 1_500) {
            blockPlacements.removeFirst()
        }
        if (blockPlacements.isEmpty()) {
            lastPlacement = null
        }
    }

    private fun normalizeYawDelta(delta: Float): Float {
        var value = delta % 360f
        if (value >= 180f) value -= 360f
        if (value < -180f) value += 360f
        return value
    }

    private fun pushRotationDelta(yawDelta: Float, pitchDelta: Float) {
        yawDeltas.addLast(yawDelta)
        pitchDeltas.addLast(abs(pitchDelta))
        while (yawDeltas.size > 40) {
            yawDeltas.removeFirst()
        }
        while (pitchDeltas.size > 40) {
            pitchDeltas.removeFirst()
        }
    }

    private fun shouldConsumeVelocity(delta: MotionDelta): Boolean {
        if (lastVelocityMagnitude <= 0.02) {
            return true
        }
        val horizontalThreshold = (lastVelocityMagnitude * 0.35).coerceAtLeast(0.12)
        val verticalThreshold = (lastVelocityMagnitude * 0.6).coerceAtLeast(0.1)
        return delta.horizontal > horizontalThreshold || abs(delta.deltaY) > verticalThreshold
    }
}

data class AttackSnapshot(
    val average: Double,
    val deviation: Double,
    val range: Long,
    val size: Int,
    val lastInterval: Long?
)

data class RotationSnapshot(
    val averageYaw: Double,
    val yawDeviation: Double,
    val averagePitch: Double,
    val pitchDeviation: Double,
    val size: Int
)
