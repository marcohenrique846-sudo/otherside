package com.marco.otherside.eden;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.common.enums.BubbleColumnDirection;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.Optional;

import static com.marco.otherside.eden.EdenBlocks.block;
import static com.marco.otherside.eden.EdenBlocks.copy;
import static com.marco.otherside.eden.EdenBlocks.feature;
import static com.marco.otherside.eden.EdenBlocks.item;

/**
 * 1.105.0: the blocks of the Ember Fen (emberwood, its dark turf, mud and rock, whose glowing veins make the water over them bubble) and of the
 * Eden's caves (rose crystals, and the ores of the dawnstone). Textures, models, loot, tags and recipes: {@code tools/ember_1105_assets.py}.
 */
public final class EmberBlocks {

    private static final TreeGrower EMBERWOOD = new TreeGrower("otherside:emberwood", 0.3F, Optional.of(feature("emberwood_pyre")), Optional.empty(),
            Optional.of(feature("emberwood")), Optional.of(feature("emberwood_young")), Optional.empty(), Optional.empty());

    /** The cracks of its bark glow. */
    private static BlockBehaviour.Properties ember(Block like) {
        return copy(like, MapColor.COLOR_BLACK).lightLevel(s -> 4);
    }

    public static final DeferredBlock<EdenBlocks.Log> STRIPPED_LOG = block("stripped_emberwood_log", p -> new EdenBlocks.Log(null, p), copy(Blocks.STRIPPED_MANGROVE_LOG, MapColor.COLOR_RED));
    public static final DeferredBlock<EdenBlocks.Log> STRIPPED_WOOD = block("stripped_emberwood_wood", p -> new EdenBlocks.Log(null, p), copy(Blocks.STRIPPED_MANGROVE_WOOD, MapColor.COLOR_RED));
    public static final DeferredBlock<EdenBlocks.Log> LOG = block("emberwood_log", p -> new EdenBlocks.Log(STRIPPED_LOG, p), ember(Blocks.MANGROVE_LOG));
    public static final DeferredBlock<EdenBlocks.Log> WOOD = block("emberwood_wood", p -> new EdenBlocks.Log(STRIPPED_WOOD, p), ember(Blocks.MANGROVE_WOOD));
    public static final DeferredBlock<Block> PLANKS = block("emberwood_planks", Block::new, copy(Blocks.MANGROVE_PLANKS, MapColor.COLOR_RED));
    public static final DeferredBlock<StairBlock> STAIRS = block("emberwood_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), copy(Blocks.MANGROVE_STAIRS, MapColor.COLOR_RED));
    public static final DeferredBlock<SlabBlock> SLAB = block("emberwood_slab", SlabBlock::new, copy(Blocks.MANGROVE_SLAB, MapColor.COLOR_RED));
    public static final DeferredBlock<FenceBlock> FENCE = block("emberwood_fence", FenceBlock::new, copy(Blocks.MANGROVE_FENCE, MapColor.COLOR_RED));
    public static final DeferredBlock<FenceGateBlock> GATE = block("emberwood_fence_gate", p -> new FenceGateBlock(WoodType.MANGROVE, p), copy(Blocks.MANGROVE_FENCE_GATE, MapColor.COLOR_RED));
    public static final DeferredBlock<DoorBlock> DOOR = OtherSide.BLOCKS.registerBlock("emberwood_door", p -> new DoorBlock(BlockSetType.MANGROVE, p), copy(Blocks.MANGROVE_DOOR, MapColor.COLOR_RED));
    public static final DeferredItem<DoubleHighBlockItem> DOOR_ITEM = item("emberwood_door", () -> new DoubleHighBlockItem(DOOR.get(), new Item.Properties()));
    public static final DeferredBlock<TrapDoorBlock> TRAPDOOR = block("emberwood_trapdoor", p -> new TrapDoorBlock(BlockSetType.MANGROVE, p), copy(Blocks.MANGROVE_TRAPDOOR, MapColor.COLOR_RED));
    public static final DeferredBlock<ButtonBlock> BUTTON = block("emberwood_button", p -> new ButtonBlock(BlockSetType.MANGROVE, 30, p), BlockBehaviour.Properties.ofFullCopy(Blocks.MANGROVE_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> PLATE = block("emberwood_pressure_plate", p -> new PressurePlateBlock(BlockSetType.MANGROVE, p), copy(Blocks.MANGROVE_PRESSURE_PLATE, MapColor.COLOR_RED));
    public static final DeferredBlock<LeavesBlock> LEAVES = block("emberwood_leaves", LeavesBlock::new, copy(Blocks.MANGROVE_LEAVES, MapColor.COLOR_RED));
    public static final DeferredBlock<SaplingBlock> SAPLING = block("emberwood_sapling", p -> new SaplingBlock(EMBERWOOD, p), copy(Blocks.CHERRY_SAPLING, MapColor.COLOR_RED));

    public static final DeferredBlock<Block> STONE = block("emberstone", Block::new, copy(Blocks.BLACKSTONE, MapColor.NETHER).strength(1.5F, 6.0F));
    public static final DeferredBlock<Vein> VEINED_STONE = block("veined_emberstone", Vein::new, copy(Blocks.BLACKSTONE, MapColor.NETHER).strength(1.5F, 6.0F).lightLevel(s -> 9));
    public static final DeferredBlock<Turf> TURF = block("ember_turf", Turf::new, BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).strength(0.8F)
            .requiresCorrectToolForDrops().sound(SoundType.NYLIUM).randomTicks());
    public static final DeferredBlock<Block> MUD = block("ember_mud", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(0.5F).sound(SoundType.PACKED_MUD));
    public static final DeferredBlock<TallGrassBlock> GRASS = block("ember_grass", Grass::new, copy(Blocks.SHORT_GRASS, MapColor.COLOR_RED).sound(SoundType.NETHER_SPROUTS));
    public static final DeferredBlock<FlowerBlock> BLOOM = block("ember_bloom", p -> new FlowerBlock(MobEffects.FIRE_RESISTANCE, 6.0F, p), copy(Blocks.TORCHFLOWER, MapColor.COLOR_ORANGE).lightLevel(s -> 7));

    public static final DeferredBlock<Block> CRYSTAL = block("rose_crystal_block", Block::new, copy(Blocks.AMETHYST_BLOCK, MapColor.COLOR_PINK).lightLevel(s -> 10));
    public static final DeferredBlock<AmethystClusterBlock> CLUSTER = block("rose_crystal_cluster", p -> new AmethystClusterBlock(7.0F, 3.0F, p), copy(Blocks.AMETHYST_CLUSTER, MapColor.COLOR_PINK).lightLevel(s -> 9));

    public static final DeferredBlock<DropExperienceBlock> COAL = ore("coal", Blocks.COAL_ORE, 0, 2);
    public static final DeferredBlock<DropExperienceBlock> IRON = ore("iron", Blocks.IRON_ORE, 0, 0);
    public static final DeferredBlock<DropExperienceBlock> GOLD = ore("gold", Blocks.GOLD_ORE, 0, 0);
    public static final DeferredBlock<DropExperienceBlock> DIAMOND = ore("diamond", Blocks.DIAMOND_ORE, 3, 7);

    private EmberBlocks() {
    }

    static void register() {
    }

    private static DeferredBlock<DropExperienceBlock> ore(String what, Block like, int least, int most) {
        return block("dawnstone_" + what + "_ore", p -> new DropExperienceBlock(most == 0 ? ConstantInt.of(0) : UniformInt.of(least, most), p),
                copy(like, MapColor.TERRACOTTA_WHITE).strength(2.0F, 3.0F).sound(SoundType.CALCITE));
    }

    static void burn(FireBlock fire) {
        for (var b : List.of(LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD)) {
            fire.setFlammable(b.get(), 5, 5);
        }
        for (var b : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE)) {
            fire.setFlammable(b.get(), 5, 20);
        }
        // (the leaves of the fen and what grows in it have fire enough in them already: they do not burn)
    }

    /** Water over it boils up in bubbles, and lifts whoever swims in it. */
    public static class Vein extends Block {
        public Vein(Properties properties) {
            super(properties);
        }

        @Override
        public BubbleColumnDirection getBubbleColumnDirection(BlockState state) {
            return BubbleColumnDirection.UPWARD;
        }

        @Override
        protected BlockState updateShape(BlockState state, net.minecraft.core.Direction from, BlockState beside, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos at) {
            if (from == net.minecraft.core.Direction.UP && beside.is(Blocks.WATER)) {
                level.scheduleTick(pos, this, 20);
            }
            return super.updateShape(state, from, beside, level, pos, at);
        }

        @Override
        protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState was, boolean moved) {
            level.scheduleTick(pos, this, 20);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            net.minecraft.world.level.block.BubbleColumnBlock.updateColumn(level, pos.above(), state);
        }
    }

    /** Turns to emberstone where it is shut off from the light, and lets the fen's plants stand on it. */
    public static class Turf extends Block {
        public Turf(Properties properties) {
            super(properties);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            BlockState over = level.getBlockState(pos.above());
            if (over.getFluidState().is(FluidTags.WATER) || over.isSolidRender(level, pos.above())) {
                level.setBlockAndUpdate(pos, STONE.get().defaultBlockState());
            }
        }
    }

    /** Bone meal does nothing to it: there is no taller kind. */
    public static class Grass extends TallGrassBlock {
        public Grass(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(BlockTags.DIRT) || state.is(MUD);
        }

        @Override
        public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
            return false;
        }
    }
}
