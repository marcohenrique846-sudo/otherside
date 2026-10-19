package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public class DuneAltarBlock extends Block {

    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");

    public DuneAltarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AWAKENED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKENED);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Rematch: offering a Dune Core to a spent altar summons the Guardian again
        if (!stack.is(OtherSide.DUNE_CORE.get()) || !state.getValue(AWAKENED)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (isGuardianAlive(serverLevel, pos)) {
                player.displayClientMessage(Component.translatable("message.otherside.altar_busy"), true);
                return ItemInteractionResult.CONSUME;
            }
            stack.consume(1, player);
            awaken(serverLevel, pos, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (state.getValue(AWAKENED)) {
            player.displayClientMessage(Component.translatable("message.otherside.altar_dormant"), true);
            return InteractionResult.CONSUME;
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.setBlock(pos, state.setValue(AWAKENED, true), 3);
            awaken(serverLevel, pos, player);
        }

        return InteractionResult.SUCCESS;
    }

    private static boolean isGuardianAlive(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(DuneGuardianEntity.class, new AABB(pos).inflate(48.0D), DuneGuardianEntity::isAlive).isEmpty();
    }

    private static void awaken(ServerLevel serverLevel, BlockPos pos, Player player) {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.2D;
        double cz = pos.getZ() + 0.5D;

        serverLevel.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.75F);
        serverLevel.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.5F);

        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy, cz, 50, 0.6D, 0.5D, 0.6D, 0.05D);
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 30, 0.5D, 0.5D, 0.5D, 0.04D);
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), cx, cy + 1.0D, cz, 120, 1.5D, 1.5D, 1.5D, 0.2D);

        DuneGuardianEntity boss = OtherSide.DUNE_GUARDIAN.get().create(serverLevel);
        if (boss != null) {
            boss.moveTo(cx, pos.getY() + 1.0D, cz, serverLevel.random.nextFloat() * 360.0F, 0.0F);
            boss.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
            boss.setHomePos(pos);
            serverLevel.addFreshEntity(boss);
        }

        player.displayClientMessage(Component.translatable("message.otherside.altar_awakened"), false);
    }
}
