package com.marco.otherside.computer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import com.mojang.serialization.MapCodec;
import org.joml.Vector3f;

/**
 * The Data Server: a rack of drives that holds Saf's data outside her castle. Joined to a Computer running her system
 * and to a Holographic Projector (touching, or along wires and cables), it lets her appear in the projector.
 */
public class DataServerBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<DataServerBlock> CODEC = simpleCodec(DataServerBlock::new);

    public DataServerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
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

    /** Its drive lights blink green on its front. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) {
            return;
        }
        Direction front = state.getValue(FACING);
        double x = pos.getX() + 0.5D + front.getStepX() * 0.52D;
        double z = pos.getZ() + 0.5D + front.getStepZ() * 0.52D;
        double side = (random.nextDouble() - 0.5D) * 0.7D;
        x += front.getStepZ() * side;
        z += front.getStepX() * side;
        level.addParticle(new DustParticleOptions(new Vector3f(0.3F, 1.0F, 0.45F), 0.4F), x, pos.getY() + 0.2D + random.nextDouble() * 0.6D, z, 0.0D, 0.0D, 0.0D);
    }
}
