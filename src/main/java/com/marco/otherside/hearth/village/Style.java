package com.marco.otherside.hearth.village;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 1.86.0: the materials of a Hearthlands village, picked by the biome it stands in. Posts and beams of logs, a ground floor
 * of {@link #lower}, an overhanging upper floor of {@link #upper}, a base course of {@link #base} flecked with {@link #baseAlt}
 * (one block in nine at most, so the texture reads as stone and not as noise).
 */
public enum Style {
    OAK(Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.WHITE_TERRACOTTA, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_DOOR,
            Blocks.SPRUCE_TRAPDOOR, Blocks.OAK_FENCE, Blocks.OAK_FENCE_GATE, Blocks.RED_WOOL, Blocks.RED_CARPET),
    TAIGA(Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_DOOR,
            Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_FENCE_GATE, Blocks.GREEN_WOOL, Blocks.GREEN_CARPET),
    DESERT(Blocks.STRIPPED_JUNGLE_LOG, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.CHISELED_SANDSTONE,
            Blocks.RED_SANDSTONE_STAIRS, Blocks.RED_SANDSTONE_SLAB, Blocks.RED_SANDSTONE, Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_DOOR,
            Blocks.JUNGLE_TRAPDOOR, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_FENCE_GATE, Blocks.CYAN_WOOL, Blocks.CYAN_CARPET),
    SAVANNA(Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.TERRACOTTA, Blocks.MUD_BRICKS, Blocks.PACKED_MUD,
            Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.ACACIA_DOOR,
            Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_FENCE, Blocks.ACACIA_FENCE_GATE, Blocks.YELLOW_WOOL, Blocks.YELLOW_CARPET),
    SNOWY(Blocks.SPRUCE_LOG, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.STONE,
            Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_DOOR,
            Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_FENCE_GATE, Blocks.BLUE_WOOL, Blocks.BLUE_CARPET),
    VIOLET(Blocks.BIRCH_LOG, Blocks.BIRCH_PLANKS, Blocks.CALCITE, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, Blocks.PURPUR_BLOCK, Blocks.DARK_OAK_PLANKS, Blocks.BIRCH_DOOR,
            Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE, Blocks.PURPLE_WOOL, Blocks.PURPLE_CARPET);

    public final Block post;
    public final Block lower;
    public final Block upper;
    public final Block base;
    public final Block baseAlt;
    public final Block roofStairs;
    public final Block roofSlab;
    public final Block roofFull;
    public final Block floor;
    public final Block door;
    public final Block trapdoor;
    public final Block fence;
    public final Block gate;
    public final Block wool;
    public final Block carpet;

    Style(Block post, Block lower, Block upper, Block base, Block baseAlt, Block roofStairs, Block roofSlab, Block roofFull,
          Block floor, Block door, Block trapdoor, Block fence, Block gate, Block wool, Block carpet) {
        this.post = post;
        this.lower = lower;
        this.upper = upper;
        this.base = base;
        this.baseAlt = baseAlt;
        this.roofStairs = roofStairs;
        this.roofSlab = roofSlab;
        this.roofFull = roofFull;
        this.floor = floor;
        this.door = door;
        this.trapdoor = trapdoor;
        this.fence = fence;
        this.gate = gate;
        this.wool = wool;
        this.carpet = carpet;
    }

    /** The villager skin of the style (vanilla {@code textures/entity/villager/type/<name>.png}). */
    public String villagerType() {
        return switch (this) {
            case TAIGA -> "taiga";
            case DESERT -> "desert";
            case SAVANNA -> "savanna";
            case SNOWY -> "snow";
            case VIOLET -> "swamp";
            default -> "plains";
        };
    }

    public static Style of(Holder<Biome> biome) {
        if (biome.is(com.marco.otherside.hearth.Hearthlands.VIOLET_BIRCH_FOREST)) {
            return VIOLET;
        }
        if (biome.is(Biomes.DESERT) || biome.is(Biomes.BADLANDS) || biome.is(Biomes.WOODED_BADLANDS) || biome.is(Biomes.ERODED_BADLANDS)) {
            return DESERT;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return SAVANNA;
        }
        if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.SNOWY_TAIGA) || biome.is(Biomes.ICE_SPIKES) || biome.is(Biomes.GROVE)
                || biome.is(Biomes.SNOWY_SLOPES)) {
            return SNOWY;
        }
        if (biome.is(BiomeTags.IS_TAIGA)) {
            return TAIGA;
        }
        return OAK;
    }
}
