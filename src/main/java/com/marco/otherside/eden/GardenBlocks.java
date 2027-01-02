package com.marco.otherside.eden;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.Optional;

import static com.marco.otherside.eden.EdenBlocks.block;
import static com.marco.otherside.eden.EdenBlocks.copy;
import static com.marco.otherside.eden.EdenBlocks.feature;
import static com.marco.otherside.eden.EdenBlocks.item;
import static com.marco.otherside.eden.EdenBlocks.tall;

/**
 * 1.107.0: the yellow plants of the Secret Garden, which floats over the Crimson Eden's ocean: the goldwillow and all that is made of it, golden
 * turf and grass, hedges, hanging vines and ivy, and its flowers. Textures, models, loot, tags and recipes: {@code tools/garden_1107_assets.py}.
 */
public final class GardenBlocks {

    private static final TreeGrower GOLDWILLOW = new TreeGrower("otherside:goldwillow", 0.3F, Optional.empty(), Optional.empty(),
            Optional.of(feature("goldwillow")), Optional.of(feature("goldwillow_young")), Optional.empty(), Optional.empty());

    public static final DeferredBlock<EdenBlocks.Log> STRIPPED_LOG = block("stripped_goldwillow_log", p -> new EdenBlocks.Log(null, p), copy(Blocks.STRIPPED_BIRCH_LOG, MapColor.SAND));
    public static final DeferredBlock<EdenBlocks.Log> STRIPPED_WOOD = block("stripped_goldwillow_wood", p -> new EdenBlocks.Log(null, p), copy(Blocks.STRIPPED_BIRCH_WOOD, MapColor.SAND));
    public static final DeferredBlock<EdenBlocks.Log> LOG = block("goldwillow_log", p -> new EdenBlocks.Log(STRIPPED_LOG, p), copy(Blocks.BIRCH_LOG, MapColor.WOOD));
    public static final DeferredBlock<EdenBlocks.Log> WOOD = block("goldwillow_wood", p -> new EdenBlocks.Log(STRIPPED_WOOD, p), copy(Blocks.BIRCH_WOOD, MapColor.WOOD));
    public static final DeferredBlock<Block> PLANKS = block("goldwillow_planks", Block::new, copy(Blocks.BIRCH_PLANKS, MapColor.SAND));
    public static final DeferredBlock<StairBlock> STAIRS = block("goldwillow_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), copy(Blocks.BIRCH_STAIRS, MapColor.SAND));
    public static final DeferredBlock<SlabBlock> SLAB = block("goldwillow_slab", SlabBlock::new, copy(Blocks.BIRCH_SLAB, MapColor.SAND));
    public static final DeferredBlock<FenceBlock> FENCE = block("goldwillow_fence", FenceBlock::new, copy(Blocks.BIRCH_FENCE, MapColor.SAND));
    public static final DeferredBlock<FenceGateBlock> GATE = block("goldwillow_fence_gate", p -> new FenceGateBlock(WoodType.BIRCH, p), copy(Blocks.BIRCH_FENCE_GATE, MapColor.SAND));
    public static final DeferredBlock<DoorBlock> DOOR = OtherSide.BLOCKS.registerBlock("goldwillow_door", p -> new DoorBlock(BlockSetType.BIRCH, p), copy(Blocks.BIRCH_DOOR, MapColor.SAND));
    public static final DeferredItem<DoubleHighBlockItem> DOOR_ITEM = item("goldwillow_door", () -> new DoubleHighBlockItem(DOOR.get(), new Item.Properties()));
    public static final DeferredBlock<TrapDoorBlock> TRAPDOOR = block("goldwillow_trapdoor", p -> new TrapDoorBlock(BlockSetType.BIRCH, p), copy(Blocks.BIRCH_TRAPDOOR, MapColor.SAND));
    public static final DeferredBlock<ButtonBlock> BUTTON = block("goldwillow_button", p -> new ButtonBlock(BlockSetType.BIRCH, 30, p), BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> PLATE = block("goldwillow_pressure_plate", p -> new PressurePlateBlock(BlockSetType.BIRCH, p), copy(Blocks.BIRCH_PRESSURE_PLATE, MapColor.SAND));
    public static final DeferredBlock<LeavesBlock> LEAVES = block("goldwillow_leaves", LeavesBlock::new, copy(Blocks.AZALEA_LEAVES, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<SaplingBlock> SAPLING = block("goldwillow_sapling", p -> new SaplingBlock(GOLDWILLOW, p), copy(Blocks.CHERRY_SAPLING, MapColor.COLOR_YELLOW));

    public static final DeferredBlock<Turf> TURF = block("golden_turf", Turf::new, copy(Blocks.GRASS_BLOCK, MapColor.COLOR_YELLOW).sound(SoundType.GRASS).randomTicks());
    /** Clipped close, so thick that nothing is seen through it: what the mazes are made of. */
    public static final DeferredBlock<Block> HEDGE = block("golden_hedge", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.4F).sound(SoundType.AZALEA_LEAVES));
    public static final DeferredBlock<TallGrassBlock> GRASS = block("golden_grass", ShortGrass::new, copy(Blocks.SHORT_GRASS, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<DoublePlantBlock> TALL_GRASS = tall("tall_golden_grass", DoublePlantBlock::new, copy(Blocks.TALL_GRASS, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<FlowerBlock> SUNPETAL = block("sunpetal", p -> new FlowerBlock(MobEffects.ABSORPTION, 8.0F, p), copy(Blocks.OXEYE_DAISY, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<FlowerBlock> HONEYBELL = block("honeybell", p -> new FlowerBlock(MobEffects.SATURATION, 0.4F, p), copy(Blocks.LILY_OF_THE_VALLEY, MapColor.SNOW));
    /** What the willows let fall. */
    public static final DeferredBlock<PinkPetalsBlock> PETALS = block("golden_petals", PinkPetalsBlock::new, copy(Blocks.PINK_PETALS, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Vine> VINE = block("golden_vine", Vine::new, copy(Blocks.WEEPING_VINES, MapColor.COLOR_YELLOW).sound(SoundType.CAVE_VINES));
    public static final DeferredBlock<VinePlant> VINE_PLANT = OtherSide.BLOCKS.registerBlock("golden_vine_plant", VinePlant::new, copy(Blocks.WEEPING_VINES_PLANT, MapColor.COLOR_YELLOW).sound(SoundType.CAVE_VINES));
    public static final DeferredBlock<Ivy> IVY = block("golden_ivy", Ivy::new, copy(Blocks.VINE, MapColor.COLOR_YELLOW));
    public static final DeferredBlock<WaterlilyBlock> LILY = OtherSide.BLOCKS.registerBlock("golden_lily", WaterlilyBlock::new, copy(Blocks.LILY_PAD, MapColor.COLOR_YELLOW));
    public static final DeferredItem<PlaceOnWaterBlockItem> LILY_ITEM = item("golden_lily", () -> new PlaceOnWaterBlockItem(LILY.get(), new Item.Properties()));

    private GardenBlocks() {
    }

    static void register() {
    }

    static void burn(FireBlock fire) {
        for (var b : List.of(LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD)) {
            fire.setFlammable(b.get(), 5, 5);
        }
        for (var b : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE)) {
            fire.setFlammable(b.get(), 5, 20);
        }
        for (var b : List.of(LEAVES, HEDGE, IVY, VINE, VINE_PLANT)) {
            fire.setFlammable(b.get(), 30, 60);
        }
        for (var b : List.of(GRASS, TALL_GRASS, SUNPETAL, HONEYBELL, PETALS)) {
            fire.setFlammable(b.get(), 60, 100);
        }
    }

    /** Golden turf over common earth, over which it creeps as grass does. */
    public static class Turf extends EdenBlocks.Turf {
        public Turf(Properties properties) {
            super(properties);
        }

        @Override
        protected Block bare() {
            return Blocks.DIRT;
        }

        @Override
        protected BlockState sprout(int roll) {
            return (roll == 0 ? SUNPETAL : roll == 1 ? HONEYBELL : GRASS).get().defaultBlockState();
        }
    }

    public static class ShortGrass extends EdenBlocks.ShortGrass {
        public ShortGrass(Properties properties) {
            super(properties);
        }

        @Override
        protected BlockState taller() {
            return TALL_GRASS.get().defaultBlockState();
        }
    }

    /** Hangs from leaves, wood and rock, grows down, and can be climbed. */
    public static class Vine extends EdenBlocks.Veil {
        public Vine(Properties properties) {
            super(properties);
        }

        @Override
        protected Block getBodyBlock() {
            return VINE_PLANT.get();
        }
    }

    public static class VinePlant extends EdenBlocks.VeilPlant {
        public VinePlant(Properties properties) {
            super(properties);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return VINE.get();
        }
    }

    /** Clings to walls; it does not creep on over them by itself, as the jungle's vines do. */
    public static class Ivy extends VineBlock {
        public Ivy(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return false;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        }
    }
}
