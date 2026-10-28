package com.marco.otherside.computer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * The Wi-Fi Router: a small black box with two antennas. Touching a Computer (or joined to it by wires or cables), it
 * puts the computer on the Wi-Fi: in Saf's system its users chat with every computer on it and send them coordinates
 * ({@link WifiNetwork}).
 */
public class WifiRouterBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<WifiRouterBlock> CODEC = simpleCodec(WifiRouterBlock::new);
    private static final VoxelShape SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 10.0D, 13.0D);
    private static final DustParticleOptions SIGNAL = new DustParticleOptions(new Vector3f(0.35F, 1.0F, 0.5F), 0.6F);

    public WifiRouterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Little green specks drifting up off the antennas: the signal. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            double side = random.nextBoolean() ? 0.28D : 0.72D;
            level.addParticle(SIGNAL, pos.getX() + side, pos.getY() + 0.7D, pos.getZ() + 0.6D, 0.0D, 0.02D, 0.0D);
        }
    }
}
