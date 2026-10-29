package com.marco.otherside.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;

/**
 * A Cable: a thin insulated copper line that joins up with the cables, Solar Panels and electric machines around it
 * (one arm toward each), and carries the panels' energy to the machines ({@link EnergyNetwork}). While energy flows
 * through it ({@link #POWERED}, set by the panel) a glow runs along it and it gives off small sparks.
 */
public class CableBlock extends PipeBlock {

    public static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty POWERED =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;

    public CableBlock(Properties properties) {
        this(0.125F, properties);
    }

    protected CableBlock(float apothem, Properties properties) {
        super(apothem, properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    /** Whether a cable joins the block in {@code state}: another cable, a panel or a machine (the Computer too). */
    public static boolean connects(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CableBlock || block instanceof SolarPanelBlock || block instanceof ElectricFurnaceBlock
                || block instanceof WireConnectorBlock || block instanceof com.marco.otherside.computer.ComputerBlock;
    }

    /** Whether this cable reaches out to the block in {@code state}. */
    protected boolean joins(BlockState state) {
        return connects(state);
    }

    public BlockState stateFor(BlockGetter level, BlockPos pos) {
        BlockState state = this.defaultBlockState();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), this.joins(level.getBlockState(pos.relative(direction))));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.stateFor(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), this.joins(neighbor));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, POWERED);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Powered: small electric sparks along it now and then. */
    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(4) == 0) {
            level.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.3D + random.nextDouble() * 0.4D,
                    pos.getY() + 0.3D + random.nextDouble() * 0.4D, pos.getZ() + 0.3D + random.nextDouble() * 0.4D,
                    (random.nextDouble() - 0.5D) * 0.1D, (random.nextDouble() - 0.5D) * 0.1D, (random.nextDouble() - 0.5D) * 0.1D);
        }
    }
}
