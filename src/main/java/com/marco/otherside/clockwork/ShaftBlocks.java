package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 1.94.0: what turning goes along: the shaft, the clutch, the gearbox (round corners) and the reduction gear (force for turns). */
public final class ShaftBlocks {

    private static final VoxelShape FULL = Block.box(1.0D, 1.0D, 1.0D, 15.0D, 15.0D, 15.0D);

    private ShaftBlocks() {
    }

    public static class Shaft extends KineticBlock {

        public static final EnumProperty<Direction.Axis> AXIS = RotatedPillarBlock.AXIS;
        private static final VoxelShape X = Block.box(0.0D, 5.0D, 5.0D, 16.0D, 11.0D, 11.0D);
        private static final VoxelShape Y = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 16.0D, 11.0D);
        private static final VoxelShape Z = Block.box(5.0D, 5.0D, 0.0D, 11.0D, 11.0D, 16.0D);

        public Shaft(Properties properties) {
            super(properties, Shapes.block(), KineticBlockEntity::new);
            this.registerDefaultState(this.defaultBlockState().setValue(AXIS, Direction.Axis.Z));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return RotatedPillarBlock.rotatePillar(state, rotation);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(AXIS)) {
                case X -> X;
                case Y -> Y;
                case Z -> Z;
            };
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(AXIS);
        }

        @Override
        public boolean carries(BlockState state) {
            return true;
        }
    }

    /** A shaft that lets go while it has a redstone signal. */
    public static class Clutch extends Shaft {

        public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

        public Clutch(Properties properties) {
            super(properties);
            this.registerDefaultState(this.defaultBlockState().setValue(POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS, POWERED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return super.getStateForPlacement(context).setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return FULL;
        }

        @Override
        public boolean carries(BlockState state) {
            return !state.getValue(POWERED);
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
            super.neighborChanged(state, level, pos, block, from, moved);
            boolean now = level.hasNeighborSignal(pos);
            if (!level.isClientSide && now != state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, now), Block.UPDATE_ALL);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.4F, now ? 0.8F : 1.2F);
            }
        }
    }

    /** Takes the turning round any corner, as it is. */
    public static class Gearbox extends KineticBlock {

        public Gearbox(Properties properties) {
            super(properties, FULL, KineticBlockEntity::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState();
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return true;
        }

        @Override
        public boolean carries(BlockState state) {
            return true;
        }
    }

    /** Two to one: what comes in at its back goes out at its front with twice the torque and half the turns (the other way round, the reverse). */
    public static class Reduction extends KineticBlock {

        public static final DirectionProperty FACING = BlockStateProperties.FACING;

        public Reduction(Properties properties) {
            super(properties, FULL, KineticBlockEntity::new);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side.getAxis() == state.getValue(FACING).getAxis();
        }

        @Override
        public boolean carries(BlockState state) {
            return true;
        }

        @Override
        public double gear(BlockState state, Direction from, Direction to) {
            double ratio = ClockConfig.of(ClockConfig.GEAR_RATIO);
            return to == state.getValue(FACING) ? ratio : 1.0D / ratio;
        }
    }
}
