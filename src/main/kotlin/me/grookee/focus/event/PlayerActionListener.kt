package me.grookee.focus.event

import me.grookee.focus.FocusPlugin
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityShootBowEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.event.player.PlayerToggleSneakEvent
import org.bukkit.event.player.PlayerToggleSprintEvent

class PlayerActionListener(private val plugin: FocusPlugin) : Listener {

    private val trackedUseMaterials = setOf(
        Material.BOW,
        Material.FISHING_ROD,
        Material.POTION,
        Material.MILK_BUCKET,
        Material.ENDER_PEARL,
        Material.SNOW_BALL,
        Material.EGG,
        Material.EXP_BOTTLE
    )

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        val player = event.player
        val data = plugin.playerDataManager.get(player)
        data.recordBlockPlacement(
            location = event.blockPlaced.location,
            yaw = player.location.yaw,
            pitch = player.location.pitch,
            sneaking = player.isSneaking,
            sprinting = player.isSprinting
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onInteract(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) {
            return
        }
        val player = event.player
        val data = plugin.playerDataManager.get(player)
        val material = event.item?.type ?: player.itemInHand?.type
        if (isSlowdownItem(material)) {
            data.startUsingItem()
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onItemConsume(event: PlayerItemConsumeEvent) {
        val player = event.player
        val data = plugin.playerDataManager.get(player)
        data.startUsingItem(20)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onItemHeld(event: PlayerItemHeldEvent) {
        val player = event.player
        val data = plugin.playerDataManager.get(player)
        data.stopUsingItem()
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBowShoot(event: EntityShootBowEvent) {
        val shooter = event.entity
        if (shooter !is Player) {
            return
        }
        val data = plugin.playerDataManager.get(shooter)
        data.startUsingItem(12)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onToggleSprint(event: PlayerToggleSprintEvent) {
        val data = plugin.playerDataManager.get(event.player)
        data.setSprinting(event.isSprinting)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onToggleSneak(event: PlayerToggleSneakEvent) {
        val data = plugin.playerDataManager.get(event.player)
        data.setSneaking(event.isSneaking)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onInventoryOpen(event: InventoryOpenEvent) {
        val player = event.player as? Player ?: return
        val data = plugin.playerDataManager.get(player)
        data.openInventory()
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onInventoryClose(event: InventoryCloseEvent) {
        val player = event.player as? Player ?: return
        val data = plugin.playerDataManager.get(player)
        data.closeInventory()
    }

    private fun isSlowdownItem(material: Material?): Boolean {
        if (material == null) {
            return false
        }
        if (material.name.contains("SWORD", ignoreCase = true)) {
            return true
        }
        return material in trackedUseMaterials
    }
}
