package me.grookee.focus.event

import me.grookee.focus.FocusPlugin
import me.grookee.focus.check.MoveContext
import me.grookee.focus.check.MotionDelta
import me.grookee.focus.check.MovementEnvironment
import me.grookee.focus.check.PlayerMotion
import me.grookee.focus.util.BlockUtil
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerTeleportEvent
import kotlin.math.hypot

class PlayerMovementListener(private val plugin: FocusPlugin) : Listener {

    @EventHandler
    fun onMove(event: PlayerMoveEvent) {
        val to = event.to ?: return
        val from = event.from
        if (from.x == to.x && from.y == to.y && from.z == to.z) {
            return
        }

        val player = event.player
        val playerData = plugin.playerDataManager.get(player)
        val previous = playerData.lastMotion ?: createMotion(from)
        playerData.updateMotion(player, from, to)
        val current = playerData.lastMotion ?: return
        val delta = MotionDelta(
            deltaX = to.x - from.x,
            deltaY = to.y - from.y,
            deltaZ = to.z - from.z,
            horizontal = hypot(to.x - from.x, to.z - from.z)
        )
        val blockBelowType = BlockUtil.blockBelowType(to)
        val feetBlockType = to.block.type
        val environment = MovementEnvironment(
            hasCeiling = BlockUtil.hasSolidAbove(to),
            nearbySolid = BlockUtil.hasNearbySolid(to),
            onSlab = BlockUtil.isOnSlab(to),
            onStair = BlockUtil.isOnStair(to),
            inCobweb = BlockUtil.isInCobweb(to),
            onLiquidSurface = BlockUtil.isOnLiquidSurface(to),
            inLiquid = BlockUtil.isLiquid(to),
            blockBelowSolid = BlockUtil.isSolidBelow(to),
            blockBelowType = blockBelowType,
            feetBlockType = feetBlockType,
            onSoulSand = BlockUtil.isOnSoulSand(to),
            onSlime = BlockUtil.isOnSlime(to)
        )
        val context = MoveContext(
            from = previous,
            to = current,
            delta = delta,
            timeSinceLastVelocity = playerData.timeSinceVelocity(),
            interval = playerData.lastMoveInterval,
            rotation = playerData.lastRotationDelta,
            environment = environment,
            data = playerData
        )
        plugin.checkRegistry.handleMove(context)
    }

    @EventHandler
    fun onTeleport(event: PlayerTeleportEvent) {
        val playerData = plugin.playerDataManager.get(event.player)
        playerData.markTeleport()
    }

    private fun createMotion(location: org.bukkit.Location): PlayerMotion {
        return PlayerMotion(
            x = location.x,
            y = location.y,
            z = location.z,
            yaw = location.yaw,
            pitch = location.pitch,
            onGround = location.clone().subtract(0.0, 0.1, 0.0).block.type.isSolid,
            inLiquid = BlockUtil.isLiquid(location),
            onIce = BlockUtil.isIce(location),
            onClimbable = BlockUtil.isClimbable(location)
        )
    }
}
