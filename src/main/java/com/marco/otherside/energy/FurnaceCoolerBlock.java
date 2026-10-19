package com.marco.otherside.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Furnace Cooler: a fan in a low frosted steel box, the shape of a slab. Set on top of an Electric Furnace or beside it, it draws off
 * {@link ElectricFurnaceBlockEntity#COOLING} heat a tick; while the furnace is working or still warm it is
 * {@link #ACTIVE}: its fan spins and it lets off steam.
 */
public class FurnaceCoolerBlock extends Block {

    public static final MapCodec<FurnaceCoolerBlock> CODEC = simpleCodec(FurnaceCoolerBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** The lower half of the block, like a slab. */
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public FurnaceCoolerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    /** Active: puffs of steam rising from its top and sides, a hiss now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.2D + random.nextDouble() * 0.6D;
            double z = pos.getZ() + 0.2D + random.nextDouble() * 0.6D;
            level.addParticle(ParticleTypes.CLOUD, x, pos.getY() + 0.52D, z, (random.nextDouble() - 0.5D) * 0.02D, 0.06D + random.nextDouble() * 0.04D,
                    (random.nextDouble() - 0.5D) * 0.02D);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 0.2D + random.nextDouble() * 0.4D,
                    pos.getZ() + random.nextDouble(), 0.0D, 0.03D, 0.0D);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25F,
                    1.6F + random.nextFloat() * 0.3F, false);
        }
    }
}
