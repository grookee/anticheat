package me.grookee.focus.util

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.BlockFace

object BlockUtil {

    private val liquidMaterials = setOf(
        Material.WATER,
        Material.STATIONARY_WATER,
        Material.LAVA,
        Material.STATIONARY_LAVA
    )

    private val iceMaterials = setOf(
        Material.ICE,
        Material.PACKED_ICE
    )

    private val climbableMaterials = setOf(
        Material.LADDER,
        Material.VINE
    )

    private val slabKeywords = setOf("SLAB", "STEP")
    private val stairKeyword = "STAIRS"

    fun isLiquid(location: Location): Boolean {
        val block = location.block
        if (block.type in liquidMaterials) {
            return true
        }
        return block.getRelative(BlockFace.DOWN).type in liquidMaterials
    }

    fun isIce(location: Location): Boolean {
        val block = location.block
        if (block.type in iceMaterials) {
            return true
        }
        return block.getRelative(BlockFace.DOWN).type in iceMaterials
    }

    fun isClimbable(location: Location): Boolean {
        val block = location.block
        if (block.type in climbableMaterials) {
            return true
        }
        return block.getRelative(BlockFace.NORTH).type in climbableMaterials ||
            block.getRelative(BlockFace.SOUTH).type in climbableMaterials ||
            block.getRelative(BlockFace.EAST).type in climbableMaterials ||
            block.getRelative(BlockFace.WEST).type in climbableMaterials
    }

    fun hasSolidAbove(location: Location): Boolean {
        val checkHeights = listOf(1.0, 1.5, 2.0)
        return checkHeights.any { height ->
            location.clone().add(0.0, height, 0.0).block.type.isSolid
        }
    }

    fun hasNearbySolid(location: Location): Boolean {
        val block = location.block
        return listOf(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)
            .map(block::getRelative)
            .any { it.type.isSolid }
    }

    fun isOnSlab(location: Location): Boolean {
        val below = location.clone().subtract(0.0, 0.5, 0.0).block
        val name = below.type.name
        return slabKeywords.any { keyword -> name.contains(keyword, ignoreCase = true) }
    }

    fun isOnStair(location: Location): Boolean {
        val below = location.clone().subtract(0.0, 0.5, 0.0).block
        return below.type.name.contains(stairKeyword, ignoreCase = true)
    }

    fun isInCobweb(location: Location): Boolean {
        return location.block.type == Material.WEB
    }

    fun blockBelowType(location: Location): Material {
        return location.clone().subtract(0.0, 1.0, 0.0).block.type
    }

    fun feetBlockType(location: Location): Material {
        return location.block.type
    }

    fun isSolidBelow(location: Location): Boolean {
        return blockBelowType(location).isSolid
    }

    fun isOnLiquidSurface(location: Location): Boolean {
        val feet = location.block
        if (feet.type.isSolid) {
            return false
        }
        val below = location.clone().subtract(0.0, 1.0, 0.0).block
        return below.type in liquidMaterials
    }

    fun isOnSoulSand(location: Location): Boolean {
        return blockBelowType(location) == Material.SOUL_SAND
    }

    fun isOnSlime(location: Location): Boolean {
        return blockBelowType(location) == Material.SLIME_BLOCK
    }
}
