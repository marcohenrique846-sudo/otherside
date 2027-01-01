package com.marco.otherside.flora;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.101.0: the parts of a banana plant, how one comes up, and the groves of them. Since 1.104.0 the stem narrows from its foot to its top, a shoot grows
 * through two young plants before it bears, and no part is ever left in the air. Models: {@code tools/grove_1104_assets.py}.
 */
public final class BananaPlant {

    private BananaPlant() {
    }

    /** Whether one of {@code height} stems could stand at {@code pos}. */
    private static boolean room(LevelReader level, BlockPos pos, int height) {
        if (!Flora.soil(level, pos.below())) {
            return false;
        }
        for (int y = 0; y <= height + 1; y++) {
            BlockState there = level.getBlockState(pos.above(y));
            if (!there.getFluidState().isEmpty() || !there.isAir() && !there.canBeReplaced() && !(y == 0 && there.getBlock() instanceof BushBlock)) {
                return false;
            }
        }
        return true;
    }

    /** Puts one up at {@code pos}, as high as there is room for; false: there is none. {@code ripe}: with grown fruit. */
    public static boolean grow(LevelAccessor level, BlockPos pos, RandomSource random, boolean ripe) {
        int height = 3 + random.nextInt(4);
        while (height > 2 && !room(level, pos, height)) {
            height--;
        }
        if (height < 3) {
            return false;
        }
        for (int y = 0; y < height; y++) {
            Part part = y == 0 ? Part.FOOT : y == height - 1 ? Part.TOP : y == height - 2 ? Part.UPPER : Part.MID;
            level.setBlock(pos.above(y), Flora.BANANA_STEM.get().defaultBlockState().setValue(Stem.PART, part), 3);
        }
        level.setBlock(pos.above(height), Flora.BANANA_CROWN.get().defaultBlockState(), 3);
        bear(level, pos.above(height), random, ripe ? 1 + random.nextInt(3) : 0);
        if (ripe && random.nextInt(3) == 0) {
            bear(level, pos.above(height), random, 3);
        }
        return true;
    }

    /** Hangs a bunch of {@code age} on a free side of the stem under the crown at {@code crown}. */
    static boolean bear(LevelAccessor level, BlockPos crown, RandomSource random, int age) {
        BlockPos top = crown.below();
        if (!level.getBlockState(top).is(Flora.BANANA_STEM.get())) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            if (level.isEmptyBlock(top.relative(side))) {
                level.setBlock(top.relative(side), Flora.BANANA_BUNCH.get().defaultBlockState().setValue(Bunch.STEM, side.getOpposite()).setValue(Bunch.AGE, age), 3);
                return true;
            }
        }
        return false;
    }

    /** Falls with what bears it: the block breaks, dropping what it drops, a tick after. */
    private static BlockState falling(Block block, BlockState state, LevelAccessor level, BlockPos pos) {
        if (!state.canSurvive(level, pos)) {
            level.scheduleTick(pos, block, 1);
        }
        return state;
    }

    /** A part that something took the support of without telling it (a builder, another mod) falls too, when its turn comes. */
    private static boolean fell(BlockState state, ServerLevel level, BlockPos pos) {
        if (state.canSurvive(level, pos)) {
            return false;
        }
        level.destroyBlock(pos, true);
        return true;
    }

    /** How far up the stem: it is widest at its foot. */
    public enum Part implements StringRepresentable {
        FOOT("foot", 2.5D), MID("mid", 3.5D), UPPER("upper", 4.0D), TOP("top", 4.5D);

        private final String id;
        private final VoxelShape shape;

        Part(String id, double in) {
            this.id = id;
            this.shape = Block.box(in, 0.0D, in, 16.0D - in, 16.0D, 16.0D - in);
        }

        @Override
        public String getSerializedName() {
            return this.id;
        }
    }

    /** The stem: leaf stalks one round another. It stands on soil or on more of itself. */
    public static class Stem extends Block {

        public static final MapCodec<Stem> CODEC = simpleCodec(Stem::new);
        /** (Stems of older worlds have none written: they are the middle one until they are next touched, or ticked.) */
        public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

        public Stem(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(PART, Part.MID));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PART);
        }

        private Part partAt(LevelReader level, BlockPos pos) {
            return !level.getBlockState(pos.below()).is(this) ? Part.FOOT : !level.getBlockState(pos.above()).is(this) ? Part.TOP
                    : !level.getBlockState(pos.above(2)).is(this) ? Part.UPPER : Part.MID;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(PART, this.partAt(context.getLevel(), context.getClickedPos()));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(PART).shape;
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).is(this) || Flora.soil(level, pos.below());
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return falling(this, state, level, pos).setValue(PART, this.partAt(level, pos));
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fell(state, level, pos);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!fell(state, level, pos) && state.getValue(PART) != this.partAt(level, pos)) {
                level.setBlock(pos, state.setValue(PART, this.partAt(level, pos)), 2);
            }
        }
    }

    /** The crown of leaves; it grows a new bunch when there is none under it. */
    public static class Crown extends Block {

        public static final MapCodec<Crown> CODEC = simpleCodec(Crown::new);
        private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 14.0D, 15.0D);

        public Crown(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).is(Flora.BANANA_STEM.get());
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return falling(this, state, level, pos);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fell(state, level, pos);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(Flora.BANANA_SAPLING_ITEM.get());
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (fell(state, level, pos) || random.nextInt(4) != 0) {
                return;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.below().relative(side)).is(Flora.BANANA_BUNCH.get())) {
                    return;
                }
            }
            bear(level, pos, random, 0);
        }
    }

    /** A bunch on the side of a stem: a purple flower, then small, green and ripe bananas, picked by hand; it flowers again. */
    public static class Bunch extends Block implements BonemealableBlock {

        public static final MapCodec<Bunch> CODEC = simpleCodec(Bunch::new);
        /** Which way the stem it hangs from is. */
        public static final DirectionProperty STEM = BlockStateProperties.HORIZONTAL_FACING;
        public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
        public static final int RIPE = 3;

        public Bunch(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(STEM, Direction.NORTH).setValue(AGE, 0));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(STEM, AGE);
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(STEM, rotation.rotate(state.getValue(STEM)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(STEM)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            Direction to = state.getValue(STEM);
            double x = to.getStepX() * 3.0D;
            double z = to.getStepZ() * 3.0D;
            return Block.box(3.5D + x, 0.0D, 3.5D + z, 12.5D + x, 15.0D, 12.5D + z);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.relative(state.getValue(STEM))).is(Flora.BANANA_STEM.get());
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return falling(this, state, level, pos);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fell(state, level, pos);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(Flora.BANANA.get());
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!fell(state, level, pos) && state.getValue(AGE) < RIPE && random.nextInt(5) == 0) {
                level.setBlock(pos, state.cycle(AGE), 2);
            }
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return state.getValue(AGE) < RIPE && stack.is(Items.BONE_MEAL) ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                    : super.useItemOn(stack, state, level, pos, player, hand, hit);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (state.getValue(AGE) < RIPE) {
                return super.useWithoutItem(state, level, pos, player, hit);
            }
            if (!level.isClientSide) {
                popResource(level, pos, new ItemStack(Flora.BANANA.get(), 3 + level.random.nextInt(3)));
                level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.3F);
                BlockState bare = state.setValue(AGE, 0);
                level.setBlock(pos, bare, 2);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, bare));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return state.getValue(AGE) < RIPE;
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return random.nextFloat() < 0.6F;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            level.setBlock(pos, state.cycle(AGE), 2);
        }
    }

    /** A shoot, from the crown of another: up, knee high, chest high, and then a plant that bears. */
    public static class Sapling extends BushBlock implements BonemealableBlock {

        public static final MapCodec<Sapling> CODEC = simpleCodec(Sapling::new);
        public static final int GROWN = 2;
        public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, GROWN);
        private static final VoxelShape[] SHAPES = {Block.box(4.0D, 0.0D, 4.0D, 12.0D, 12.0D, 12.0D), Block.box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D),
                Block.box(3.0D, 0.0D, 3.0D, 13.0D, 24.0D, 13.0D)};

        public Sapling(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(STAGE);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[state.getValue(STAGE)];
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return Flora.soil(state);
        }

        private static void advance(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            if (state.getValue(STAGE) < GROWN) {
                level.setBlock(pos, state.cycle(STAGE), 2);
            } else {
                grow(level, pos, random, false);
            }
        }

        // (three steps, each three times as quick as the one there was: it takes as long as it did)
        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(10) < 3 && level.getMaxLocalRawBrightness(pos.above()) >= 9) {
                advance(level, random, pos, state);
            }
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return random.nextFloat() < 0.8F;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            advance(level, random, pos, state);
        }
    }

    /** One to five of them close together, with a young one or two between. */
    public static class Grove extends Feature<NoneFeatureConfiguration> {

        public Grove() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            var level = context.level();
            RandomSource random = context.random();
            int want = 1 + random.nextInt(5);
            int up = 0;
            for (int i = 0; i < want * 4 && up < want; i++) {
                BlockPos at = ground(level, i == 0 ? context.origin() : context.origin().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
                if (Math.abs(at.getY() - context.origin().getY()) < 45 && !crowded(level, at) && grow(level, at, random, true)) {
                    up++;
                }
            }
            for (int i = up == 0 ? 0 : random.nextInt(3); i > 0; i--) {
                BlockPos at = ground(level, context.origin().offset(random.nextInt(11) - 5, 0, random.nextInt(11) - 5));
                BlockState shoot = Flora.BANANA_SAPLING.get().defaultBlockState().setValue(Sapling.STAGE, random.nextInt(Sapling.GROWN + 1));
                if (Math.abs(at.getY() - context.origin().getY()) < 45 && level.isEmptyBlock(at) && level.isEmptyBlock(at.above()) && !crowded(level, at) && shoot.canSurvive(level, at)) {
                    level.setBlock(at, shoot, 3);
                }
            }
            return up > 0;
        }

        private static BlockPos ground(WorldGenLevel level, BlockPos pos) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG, pos);
            // (a jungle's roof is over most of its ground: down through it)
            for (int down = 0; down < 40 && !Flora.soil(level, at.below()) && at.getY() > level.getMinBuildHeight() + 1; down++) {
                at = at.below();
            }
            return at;
        }

        /** Another stem right beside it. */
        private static boolean crowded(LevelReader level, BlockPos pos) {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
                if (level.getBlockState(p).is(Flora.BANANA_STEM.get())) {
                    return true;
                }
            }
            return false;
        }
    }
}
