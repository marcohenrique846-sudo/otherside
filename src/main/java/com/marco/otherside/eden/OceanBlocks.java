package com.marco.otherside.eden;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

import static com.marco.otherside.eden.EdenBlocks.block;
import static com.marco.otherside.eden.EdenBlocks.copy;

/**
 * 1.107.0: what grows in the Crimson Eden's ocean and nowhere else: rose kelp in forests up to the light, blush seagrass, sea fans, anemones,
 * the sea lumes that light the deep, and corals that do not die out of the water. Textures, models, loot, tags: {@code tools/garden_1107_assets.py}.
 */
public final class OceanBlocks {

    private static BlockBehaviour.Properties plant(MapColor color) {
        return copy(Blocks.SEAGRASS, color);
    }

    public static final DeferredBlock<Kelp> KELP = block("rose_kelp", Kelp::new, copy(Blocks.KELP, MapColor.COLOR_PINK));
    public static final DeferredBlock<KelpStalk> KELP_PLANT = OtherSide.BLOCKS.registerBlock("rose_kelp_plant", KelpStalk::new, copy(Blocks.KELP_PLANT, MapColor.COLOR_PINK));
    public static final DeferredBlock<Weed> SEAGRASS = block("blush_seagrass", Weed::new, plant(MapColor.COLOR_PINK));
    public static final DeferredBlock<TallWeed> TALL_SEAGRASS = OtherSide.BLOCKS.registerBlock("tall_blush_seagrass", TallWeed::new, copy(Blocks.TALL_SEAGRASS, MapColor.COLOR_PINK));
    public static final DeferredBlock<SeaPlant> FAN = block("sea_fan", SeaPlant::new, plant(MapColor.COLOR_MAGENTA).sound(SoundType.CORAL_BLOCK));
    public static final DeferredBlock<SeaPlant> ANEMONE = block("sea_anemone", SeaPlant::new, plant(MapColor.COLOR_ORANGE).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 5));
    /** A bulb of light on a stalk. */
    public static final DeferredBlock<SeaPlant> LUME = block("sea_lume", SeaPlant::new, plant(MapColor.COLOR_YELLOW).sound(SoundType.SHROOMLIGHT).lightLevel(s -> 13));
    public static final DeferredBlock<Block> ROSE_CORAL_BLOCK = block("rose_coral_block", Block::new, copy(Blocks.BRAIN_CORAL_BLOCK, MapColor.COLOR_PINK));
    public static final DeferredBlock<Block> AMBER_CORAL_BLOCK = block("amber_coral_block", Block::new, copy(Blocks.HORN_CORAL_BLOCK, MapColor.COLOR_ORANGE));
    public static final DeferredBlock<SeaPlant> ROSE_CORAL = block("rose_coral", SeaPlant::new, plant(MapColor.COLOR_PINK).sound(SoundType.CORAL_BLOCK));
    public static final DeferredBlock<SeaPlant> AMBER_CORAL = block("amber_coral", SeaPlant::new, plant(MapColor.COLOR_ORANGE).sound(SoundType.CORAL_BLOCK));

    private OceanBlocks() {
    }

    static void register() {
    }

    public static class Kelp extends KelpBlock {
        public Kelp(Properties properties) {
            super(properties);
        }

        @Override
        protected Block getBodyBlock() {
            return KELP_PLANT.get();
        }
    }

    public static class KelpStalk extends KelpPlantBlock {
        public KelpStalk(Properties properties) {
            super(properties);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return KELP.get();
        }
    }

    /** Bone meal makes the tall kind of it. */
    public static class Weed extends SeagrassBlock {
        public Weed(Properties properties) {
            super(properties);
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            if (level.getBlockState(pos.above()).is(Blocks.WATER)) {
                level.setBlock(pos, TALL_SEAGRASS.get().defaultBlockState(), 2);
                level.setBlock(pos.above(), TALL_SEAGRASS.get().defaultBlockState().setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER), 2);
            }
        }
    }

    public static class TallWeed extends TallSeagrassBlock {
        public TallWeed(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(SEAGRASS.get());
        }
    }

    /** Stands on any firm ground under water, and stays as it is. */
    public static class SeaPlant extends SeagrassBlock {
        public SeaPlant(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return false;
        }
    }
}
