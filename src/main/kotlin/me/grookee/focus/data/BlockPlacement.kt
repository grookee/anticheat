package me.grookee.focus.data

import org.bukkit.util.Vector
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Represents a recent block placement captured for scaffold and tower analysis.
 */
data class BlockPlacement(
    val timestamp: Long,
    val yaw: Float,
    val pitch: Float,
    val horizontalSpeed: Double,
    val verticalSpeed: Double,
    val sneaking: Boolean,
    val sprinting: Boolean,
    val location: Vector
) {

    val pitchAbs: Float = abs(pitch)

    fun yawDifference(other: BlockPlacement): Float {
        var diff = yaw - other.yaw
        while (diff <= -180f) diff += 360f
        while (diff > 180f) diff -= 360f
        return abs(diff)
    }

    fun horizontalDistanceTo(other: BlockPlacement): Double {
        val dx = location.x - other.location.x
        val dz = location.z - other.location.z
        return sqrt(dx * dx + dz * dz)
    }

    fun verticalDistanceTo(other: BlockPlacement): Double {
        return location.y - other.location.y
    }
}
