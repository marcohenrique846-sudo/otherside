package com.marco.otherside.eden;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.WeepingVinesPlantBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 1.104.0: the blocks of the Crimson Eden: the blushwood and all that is made of it, the veilcaps (giant mushrooms) with their hanging
 * veils, the dawnstone and its bricks, turf, sand and the plants. Textures, models, loot, tags and recipes: {@code tools/eden_1104_assets.py}.
 */
public final class EdenBlocks {

    private static final List<Supplier<ItemStack>> TAB = new ArrayList<>();

    private static final TreeGrower BLUSHWOOD = new TreeGrower("otherside:blushwood", 0.3F, Optional.of(feature("blushwood_great")), Optional.empty(),
            Optional.of(feature("blushwood")), Optional.of(feature("blushwood_young")), Optional.empty(), Optional.empty());
    private static final TreeGrower VEIL = new TreeGrower("otherside:veilcap", 0.35F, Optional.empty(), Optional.empty(),
            Optional.of(feature("veilcap_bell")), Optional.of(feature("veilcap_broad")), Optional.empty(), Optional.empty());

    // ------------------------------------------------------------------------------------------------------------------ the blushwood

    public static final DeferredBlock<Log> STRIPPED_LOG = block("stripped_blushwood_log", p -> new Log(null, p), copy(Blocks.STRIPPED_CHERRY_LOG, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<Log> STRIPPED_WOOD = block("stripped_blushwood_wood", p -> new Log(null, p), copy(Blocks.STRIPPED_CHERRY_WOOD, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<Log> LOG = block("blushwood_log", p -> new Log(STRIPPED_LOG, p), copy(Blocks.CHERRY_LOG, MapColor.TERRACOTTA_RED));
    public static final DeferredBlock<Log> WOOD = block("blushwood_wood", p -> new Log(STRIPPED_WOOD, p), copy(Blocks.CHERRY_WOOD, MapColor.TERRACOTTA_RED));
    public static final DeferredBlock<Block> PLANKS = block("blushwood_planks", Block::new, copy(Blocks.CHERRY_PLANKS, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<StairBlock> STAIRS = block("blushwood_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), copy(Blocks.CHERRY_STAIRS, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<SlabBlock> SLAB = block("blushwood_slab", SlabBlock::new, copy(Blocks.CHERRY_SLAB, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<FenceBlock> FENCE = block("blushwood_fence", FenceBlock::new, copy(Blocks.CHERRY_FENCE, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<FenceGateBlock> GATE = block("blushwood_fence_gate", p -> new FenceGateBlock(WoodType.CHERRY, p), copy(Blocks.CHERRY_FENCE_GATE, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<DoorBlock> DOOR = OtherSide.BLOCKS.registerBlock("blushwood_door", p -> new DoorBlock(BlockSetType.CHERRY, p), copy(Blocks.CHERRY_DOOR, MapColor.TERRACOTTA_PINK));
    public static final DeferredItem<DoubleHighBlockItem> DOOR_ITEM = item("blushwood_door", () -> new DoubleHighBlockItem(DOOR.get(), new Item.Properties()));
    public static final DeferredBlock<TrapDoorBlock> TRAPDOOR = block("blushwood_trapdoor", p -> new TrapDoorBlock(BlockSetType.CHERRY, p), copy(Blocks.CHERRY_TRAPDOOR, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<ButtonBlock> BUTTON = block("blushwood_button", p -> new ButtonBlock(BlockSetType.CHERRY, 30, p), BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_BUTTON));
    public static final DeferredBlock<PressurePlateBlock> PLATE = block("blushwood_pressure_plate", p -> new PressurePlateBlock(BlockSetType.CHERRY, p), copy(Blocks.CHERRY_PRESSURE_PLATE, MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<LeavesBlock> LEAVES = block("blushwood_leaves", LeavesBlock::new, copy(Blocks.AZALEA_LEAVES, MapColor.COLOR_RED));
    /** With cream blossoms among the leaves. */
    public static final DeferredBlock<LeavesBlock> FLOWERING_LEAVES = block("flowering_blushwood_leaves", LeavesBlock::new, copy(Blocks.FLOWERING_AZALEA_LEAVES, MapColor.COLOR_PINK));
    public static final DeferredBlock<SaplingBlock> SAPLING = block("blushwood_sapling", p -> new SaplingBlock(BLUSHWOOD, p), copy(Blocks.CHERRY_SAPLING, MapColor.COLOR_RED));

    // ------------------------------------------------------------------------------------------------------------------ the veilcaps

    public static final DeferredBlock<RotatedPillarBlock> STEM = block("veilcap_stem", RotatedPillarBlock::new, copy(Blocks.CRIMSON_STEM, MapColor.TERRACOTTA_WHITE));
    public static final DeferredBlock<Block> CAP = block("veilcap_block", Block::new, copy(Blocks.NETHER_WART_BLOCK, MapColor.COLOR_PINK));
    public static final DeferredBlock<Veil> VEIL_TIP = block("blush_veil", Veil::new, copy(Blocks.WEEPING_VINES, MapColor.TERRACOTTA_WHITE).sound(SoundType.CAVE_VINES));
    public static final DeferredBlock<VeilPlant> VEIL_PLANT = OtherSide.BLOCKS.registerBlock("blush_veil_plant", VeilPlant::new, copy(Blocks.WEEPING_VINES_PLANT, MapColor.TERRACOTTA_WHITE).sound(SoundType.CAVE_VINES));
    public static final DeferredBlock<SaplingBlock> VEILCAP = block("veilcap", p -> new SaplingBlock(VEIL, p), copy(Blocks.CRIMSON_FUNGUS, MapColor.COLOR_PINK).randomTicks());
    /** A fruit of light: hangs under leaves, caps and rock, or stands. */
    public static final DeferredBlock<Lume> LUME = block("lume", Lume::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F)
            .sound(SoundType.SHROOMLIGHT).lightLevel(s -> 14).noOcclusion().pushReaction(PushReaction.DESTROY));

    // ------------------------------------------------------------------------------------------------------------------ the ground

    public static final DeferredBlock<Block> STONE = block("dawnstone", Block::new, copy(Blocks.CALCITE, MapColor.TERRACOTTA_WHITE).strength(1.0F, 5.0F));
    public static final DeferredBlock<Block> BRICKS = block("dawnstone_bricks", Block::new, copy(Blocks.CALCITE, MapColor.TERRACOTTA_WHITE).strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<StairBlock> BRICK_STAIRS = block("dawnstone_brick_stairs", p -> new StairBlock(BRICKS.get().defaultBlockState(), p), copy(Blocks.CALCITE, MapColor.TERRACOTTA_WHITE).strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<SlabBlock> BRICK_SLAB = block("dawnstone_brick_slab", SlabBlock::new, copy(Blocks.CALCITE, MapColor.TERRACOTTA_WHITE).strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<WallBlock> BRICK_WALL = block("dawnstone_brick_wall", WallBlock::new, copy(Blocks.CALCITE, MapColor.TERRACOTTA_WHITE).strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS).forceSolidOn());
    public static final DeferredBlock<Turf> TURF = block("blush_turf", Turf::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.8F)
            .requiresCorrectToolForDrops().sound(SoundType.GRASS).randomTicks());
    public static final DeferredBlock<ColoredFallingBlock> SAND = block("blush_sand", p -> new ColoredFallingBlock(new ColorRGBA(0xF3DCCB), p), copy(Blocks.SAND, MapColor.TERRACOTTA_WHITE));

    // ------------------------------------------------------------------------------------------------------------------ the plants

    public static final DeferredBlock<TallGrassBlock> GRASS = block("blush_grass", ShortGrass::new, copy(Blocks.SHORT_GRASS, MapColor.COLOR_PINK));
    public static final DeferredBlock<DoublePlantBlock> TALL_GRASS = tall("tall_blush_grass", DoublePlantBlock::new, copy(Blocks.TALL_GRASS, MapColor.COLOR_PINK));
    public static final DeferredBlock<FlowerBlock> CORAL_STAR = block("coral_star", p -> new FlowerBlock(MobEffects.REGENERATION, 6.0F, p), copy(Blocks.OXEYE_DAISY, MapColor.COLOR_PINK));
    public static final DeferredBlock<FlowerBlock> DAWN_BELL = block("dawn_bell", p -> new FlowerBlock(MobEffects.SLOW_FALLING, 8.0F, p), copy(Blocks.LILY_OF_THE_VALLEY, MapColor.SNOW));
    public static final DeferredBlock<PinkPetalsBlock> PETALS = block("blushwood_petals", PinkPetalsBlock::new, copy(Blocks.PINK_PETALS, MapColor.COLOR_PINK));
    public static final DeferredBlock<Reed> REED = tall("blush_reed", Reed::new, copy(Blocks.TALL_GRASS, MapColor.TERRACOTTA_WHITE).sound(SoundType.WET_GRASS));
    public static final DeferredBlock<WaterlilyBlock> LILY = OtherSide.BLOCKS.registerBlock("blush_lily", WaterlilyBlock::new, copy(Blocks.LILY_PAD, MapColor.COLOR_PINK));
    public static final DeferredItem<PlaceOnWaterBlockItem> LILY_ITEM = item("blush_lily", () -> new PlaceOnWaterBlockItem(LILY.get(), new Item.Properties()));

    private EdenBlocks() {
    }

    /** Loads the class, so that all of it is registered. */
    static void register() {
        EmberBlocks.register();
        OceanBlocks.register();
        GardenBlocks.register();
    }

    static List<Supplier<ItemStack>> tab() {
        return new ArrayList<>(TAB);
    }

    static ResourceKey<ConfiguredFeature<?, ?>> feature(String path) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, CrimsonEden.id(path));
    }

    static BlockBehaviour.Properties copy(Block block, MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(block).mapColor(color);
    }

    static <T extends Block> DeferredBlock<T> block(String name, Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = OtherSide.BLOCKS.registerBlock(name, make, properties);
        DeferredItem<BlockItem> item = OtherSide.ITEMS.registerSimpleBlockItem(block);
        TAB.add(() -> new ItemStack(item.get()));
        return block;
    }

    static <T extends Block> DeferredBlock<T> tall(String name, Function<BlockBehaviour.Properties, T> make, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = OtherSide.BLOCKS.registerBlock(name, make, properties);
        item(name, () -> new DoubleHighBlockItem(block.get(), new Item.Properties()));
        return block;
    }

    static <T extends Item> DeferredItem<T> item(String name, Supplier<T> make) {
        DeferredItem<T> item = OtherSide.ITEMS.register(name, make);
        TAB.add(() -> new ItemStack(item.get()));
        return item;
    }

    /** What burns, as the game's own woods and plants do. */
    static void burn() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (var b : List.of(LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD)) {
            fire.setFlammable(b.get(), 5, 5);
        }
        for (var b : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE)) {
            fire.setFlammable(b.get(), 5, 20);
        }
        fire.setFlammable(LEAVES.get(), 30, 60);
        fire.setFlammable(FLOWERING_LEAVES.get(), 30, 60);
        EmberBlocks.burn(fire);
        GardenBlocks.burn(fire);
        for (var b : List.of(GRASS, TALL_GRASS, CORAL_STAR, DAWN_BELL, PETALS)) {
            fire.setFlammable(b.get(), 60, 100);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ their kinds

    /** An axe strips it of its bark. */
    public static class Log extends RotatedPillarBlock {
        @Nullable
        private final Supplier<? extends Block> stripped;

        public Log(@Nullable Supplier<? extends Block> stripped, Properties properties) {
            super(properties);
            this.stripped = stripped;
        }

        @Nullable
        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
            return ability == ItemAbilities.AXE_STRIP && this.stripped != null && context.getItemInHand().getItem() instanceof AxeItem
                    ? this.stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS)) : super.getToolModifiedState(state, context, ability, simulate);
        }
    }

    /** Coral turf on dawnstone: what is shut off from the light turns to bare stone; bone meal makes plants spring up round it. */
    public static class Turf extends Block implements BonemealableBlock {
        public Turf(Properties properties) {
            super(properties);
        }

        /** What it turns to in the dark, and creeps over. */
        protected Block bare() {
            return STONE.get();
        }

        /** What bone meal makes grow on it ({@code roll}: 0 to 19). */
        protected BlockState sprout(int roll) {
            return (roll == 0 ? CORAL_STAR : roll == 1 ? DAWN_BELL : GRASS).get().defaultBlockState();
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            BlockPos up = pos.above();
            BlockState over = level.getBlockState(up);
            if (over.getFluidState().is(FluidTags.WATER) || over.isSolidRender(level, up)) {
                level.setBlockAndUpdate(pos, this.bare().defaultBlockState());
            } else {
                // and it creeps over the bare stone beside it
                BlockPos to = pos.offset(random.nextInt(3) - 1, random.nextInt(4) - 2, random.nextInt(3) - 1);
                BlockState above = level.getBlockState(to.above());
                if (level.getBlockState(to).is(this.bare()) && above.getFluidState().isEmpty() && !above.isSolidRender(level, to.above())) {
                    level.setBlockAndUpdate(to, state);
                }
            }
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return level.getBlockState(pos.above()).isAir();
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            for (int i = 0; i < 40; i++) {
                BlockPos at = pos.above().offset(random.nextInt(5) - random.nextInt(5), random.nextInt(3) - 1, random.nextInt(5) - random.nextInt(5));
                if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).is(this)) {
                    BlockState plant = this.sprout(random.nextInt(20));
                    if (random.nextInt(3) > 0 && plant.canSurvive(level, at)) {
                        level.setBlock(at, plant, 3);
                    }
                }
            }
        }

        @Override
        public Type getType() {
            return Type.NEIGHBOR_SPREADER;
        }
    }

    /** Bone meal makes the tall kind of it. */
    public static class ShortGrass extends TallGrassBlock {
        public ShortGrass(Properties properties) {
            super(properties);
        }

        protected BlockState taller() {
            return TALL_GRASS.get().defaultBlockState();
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockState tall = this.taller();
            if (tall.canSurvive(level, pos) && level.isEmptyBlock(pos.above())) {
                DoublePlantBlock.placeAt(level, tall, pos, 2);
            }
        }
    }

    /** A hanging veil: grows down, and can be climbed, as the Nether's weeping vines. */
    public static class Veil extends WeepingVinesBlock {
        public Veil(Properties properties) {
            super(properties);
        }

        @Override
        protected Block getBodyBlock() {
            return VEIL_PLANT.get();
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return held(level, pos) || super.canSurvive(state, level, pos);
        }
    }

    public static class VeilPlant extends WeepingVinesPlantBlock {
        public VeilPlant(Properties properties) {
            super(properties);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return VEIL_TIP.get();
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return held(level, pos) || super.canSurvive(state, level, pos);
        }
    }

    /** Leaves hold what hangs from them, though they bear nothing else. */
    private static boolean held(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(BlockTags.LEAVES);
    }

    public static class Lume extends LanternBlock {
        public Lume(Properties properties) {
            super(properties);
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return state == null && held(context.getLevel(), context.getClickedPos()) ? this.defaultBlockState().setValue(HANGING, true)
                    .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER)) : state;
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return state.getValue(HANGING) && held(level, pos) || super.canSurvive(state, level, pos);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos at) {
            return state.getValue(HANGING) && direction == Direction.UP && neighbour.is(BlockTags.LEAVES) ? state : super.updateShape(state, direction, neighbour, level, pos, at);
        }
    }

    /** A reed of the shallows: its foot may stand in the water, its head is always out of it. */
    public static class Reed extends DoublePlantBlock implements SimpleWaterloggedBlock {
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

        public Reed(Properties properties) {
            super(properties);
            this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder.add(WATERLOGGED));
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.CLAY);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return super.canSurvive(state, level, pos) && (state.getValue(HALF) == DoubleBlockHalf.LOWER || level.getFluidState(pos).isEmpty());
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockPos pos = context.getClickedPos();
            BlockState state = super.getStateForPlacement(context);
            return state == null || !context.getLevel().isEmptyBlock(pos.above()) ? null : state.setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER));
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            level.setBlock(pos.above(), this.defaultBlockState().setValue(HALF, DoubleBlockHalf.UPPER), 3);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos at) {
            if (state.getValue(WATERLOGGED)) {
                level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            return super.updateShape(state, direction, neighbour, level, pos, at);
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }
    }
}
