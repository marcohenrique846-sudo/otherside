package com.marco.otherside.client;

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import javax.annotation.Nullable;

/**
 * In the Spirit Dimension every biome is grey: the grass, the plants and the leaves lose their colour. The vanilla
 * tints of those blocks are registered again here, the same as vanilla's outside the Spirit Dimension and turned to a
 * cool grey inside it. 1.89.0: in the Hearthlands the greens turn a yellower, warmer green ({@code Hearthlands.warm}). Block tints are baked into the chunk meshes, which are all built anew on changing dimension.
 */
public final class SpiritColors {

    private SpiritColors() {
    }

    /** 1.101.0: the low grass in the hand, in the green the game gives its own there. */
    public static void registerItems(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> 0xFF000000 | net.minecraft.world.level.GrassColor.get(0.5D, 1.0D), com.marco.otherside.flora.Flora.LOW_GRASS.get());
    }

    public static void register(RegisterColorHandlersEvent.Block event) {
        event.register(spirit((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageGrassColor(level, state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos)
                : GrassColor.getDefaultColor()), Blocks.LARGE_FERN, Blocks.TALL_GRASS);
        event.register(spirit((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor()),
                Blocks.GRASS_BLOCK, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.POTTED_FERN, com.marco.otherside.flora.Flora.LOW_GRASS.get());
        event.register(spirit((state, level, pos, tint) -> tint == 0 ? -1
                : level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor()), Blocks.PINK_PETALS);
        event.register(spirit((state, level, pos, tint) -> FoliageColor.getEvergreenColor()), Blocks.SPRUCE_LEAVES);
        event.register(spirit((state, level, pos, tint) -> FoliageColor.getBirchColor()), Blocks.BIRCH_LEAVES);
        event.register(spirit((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor()),
                Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.VINE, Blocks.MANGROVE_LEAVES);
        event.register(spirit((state, level, pos, tint) -> level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : -1),
                Blocks.SUGAR_CANE);
        event.register(spirit((state, level, pos, tint) -> level != null && pos != null ? -14647248 : -9321636), Blocks.LILY_PAD);
    }

    /** {@code vanilla}'s colour, turned grey while the player is in the Spirit Dimension (world blocks only, not items). */
    private static BlockColor spirit(BlockColor vanilla) {
        return (BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tint) -> {
            int color = vanilla.getColor(state, level, pos, tint);
            if (color == -1 || level == null) {
                return color;
            }
            if (SpiritClient.inSpirit()) {
                return grey(color);
            }
            return inHearthlands() ? com.marco.otherside.hearth.Hearthlands.warm(color) : color;
        };
    }

    private static boolean inHearthlands() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        return level != null && com.marco.otherside.hearth.Hearthlands.in(level);
    }

    /** The colour's brightness as a cool grey. */
    public static int grey(int color) {
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        float l = (0.3F * r + 0.59F * g + 0.11F * b) * 1.1F;
        return color & 0xFF000000 | clamp(l * 0.94F) << 16 | clamp(l) << 8 | clamp(l * 1.08F);
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
