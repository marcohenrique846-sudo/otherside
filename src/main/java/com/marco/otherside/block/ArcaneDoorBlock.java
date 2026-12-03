package com.marco.otherside.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 1.83.0: the Arcane Door. The Lock spell seals it ({@link #LOCK}: the level of the seal, 0 open to all): sealed, neither
 * hands nor redstone open it, it barely breaks and explosions leave it. A mage whose Lock is at least as strong unseals it.
 */
public class ArcaneDoorBlock extends DoorBlock {

    public static final IntegerProperty LOCK = IntegerProperty.create("lock", 0, 3);

    public ArcaneDoorBlock(Properties properties) {
        super(BlockSetType.OAK, properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LOCK, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOCK);
    }

    /** Seals (level above 0) or unseals both halves of the door at {@code pos}, shutting it. */
    public static void seal(Level level, BlockPos pos, int lock) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ArcaneDoorBlock)) {
            return;
        }
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        for (BlockPos p : new BlockPos[]{lower, lower.above()}) {
            BlockState here = level.getBlockState(p);
            if (here.getBlock() instanceof ArcaneDoorBlock) {
                BlockState next = here.setValue(LOCK, lock);
                level.setBlock(p, lock > 0 ? next.setValue(OPEN, false) : next, 2 | 16);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LOCK) > 0) {
            if (!level.isClientSide) {
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.2F);
                ((ServerLevel) level).sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 8, 0.4D, 0.4D, 0.4D, 0.0D);
                player.displayClientMessage(Component.translatable("message.otherside.door_locked"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (state.getValue(LOCK) == 0) {
            super.neighborChanged(state, level, pos, block, from, moving);
        }
    }

    @Override
    public void setOpen(@javax.annotation.Nullable net.minecraft.world.entity.Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {
        if (state.is(this) && state.getValue(LOCK) > 0) {
            return;
        }
        super.setOpen(entity, level, state, pos, open);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        float progress = super.getDestroyProgress(state, player, level, pos);
        return state.getValue(LOCK) > 0 ? progress / 60.0F : progress;
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(LOCK) > 0 ? 3600000.0F : super.getExplosionResistance(state, level, pos, explosion);
    }
}
