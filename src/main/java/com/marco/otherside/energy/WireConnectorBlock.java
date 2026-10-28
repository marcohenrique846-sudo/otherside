package com.marco.otherside.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * A Wire Connector: a little orange-and-white insulator on a metal foot, stuck to the side, top or bottom of any block
 * (a fence post makes a fine pole). A Low-Voltage Wire is strung from one connector to another, hanging between them
 * ({@link LowVoltageWireItem}, {@link WireConnectorBlockEntity}). It is part of the low-voltage line: it joins the
 * cables, panels and machines touching it, and passes the energy along its wires ({@link EnergyNetwork}).
 */
public class WireConnectorBlock extends DirectionalBlock implements EntityBlock {

    public static final MapCodec<WireConnectorBlock> CODEC = simpleCodec(WireConnectorBlock::new);
    public static final BooleanProperty POWERED = CableBlock.POWERED;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.UP, Block.box(5.0D, 0.0D, 5.0D, 11.0D, 9.0D, 11.0D));
        SHAPES.put(Direction.DOWN, Block.box(5.0D, 7.0D, 5.0D, 11.0D, 16.0D, 11.0D));
        SHAPES.put(Direction.NORTH, Block.box(5.0D, 5.0D, 7.0D, 11.0D, 11.0D, 16.0D));
        SHAPES.put(Direction.SOUTH, Block.box(5.0D, 5.0D, 0.0D, 11.0D, 11.0D, 9.0D));
        SHAPES.put(Direction.WEST, Block.box(7.0D, 5.0D, 5.0D, 16.0D, 11.0D, 11.0D));
        SHAPES.put(Direction.EAST, Block.box(0.0D, 5.0D, 5.0D, 9.0D, 11.0D, 11.0D));
    }

    public WireConnectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    /** Where its wires are tied: the top of the insulator. */
    public static Vec3 tip(BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.UP;
        return Vec3.atCenterOf(pos).add(facing.getStepX() * 0.03D, facing.getStepY() * 0.03D, facing.getStepZ() * 0.03D);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Stuck to whatever block is behind it (anything but air or liquid). */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState behind = level.getBlockState(pos.relative(state.getValue(FACING).getOpposite()));
        return !behind.isAir() && !(behind.getBlock() instanceof LiquidBlock);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireConnectorBlockEntity(pos, state);
    }

    /** Broken, its wires come down (and drop as wire). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(this) && level.getBlockEntity(pos) instanceof WireConnectorBlockEntity connector) {
            connector.dropLinks();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Powered: a spark at the insulator now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(6) == 0) {
            Vec3 tip = tip(pos, state);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, (random.nextDouble() - 0.5D) * 0.08D, 0.03D,
                    (random.nextDouble() - 0.5D) * 0.08D);
        }
    }
}
