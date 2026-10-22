package com.marco.otherside.block;

import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

/**
 * Heavenly Cloud: the floor of the Little Angel's arena in the sky, put up by the angel and taken away when the fight
 * ends. Unbreakable and drops nothing; a cloud left with no angel near (the fight cut short somehow) fades away by
 * itself, a little at a time. {@link #RIM}: the gold edge of the arena.
 */
public class HeavenlyCloudBlock extends Block {

    public static final BooleanProperty RIM = BooleanProperty.create("rim");
    /** A cloud with no Little Angel this close (blocks) fades away. */
    public static final double ANGEL_RANGE = 48.0D;

    public HeavenlyCloudBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(RIM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RIM);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // (one in four, so the few ticks before the angel's entity loads back in do not eat its floor)
        if (random.nextInt(4) == 0 && level.getEntitiesOfClass(LittleAngelEntity.class, new AABB(pos).inflate(ANGEL_RANGE)).isEmpty()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 4, 0.3D, 0.2D, 0.3D, 0.01D);
        }
    }
}
