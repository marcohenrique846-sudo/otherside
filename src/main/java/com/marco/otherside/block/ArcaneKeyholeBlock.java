package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.marco.otherside.worldgen.plaza.PlazaWizard;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 1.77.0: the keyhole set in the floor of the pavilion on the Fountain Island's lake. The Archmage's Key turned in it
 * opens the floor: the eight stones round it sink away one after another and then the keyhole itself, leaving a hole three
 * by three with the spiral stair that goes down to the mage's room ({@link PlazaWizard}). It cannot be broken.
 */
public class ArcaneKeyholeBlock extends Block {

    /** 0: locked; 1 and up: turned, opening ({@code TURN - 1} of the eight stones round it already gone). */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 9);
    /** Ticks between the key's turn and the first stone, and between one stone and the next. */
    public static final int FIRST = 20;
    public static final int EACH = 4;

    public ArcaneKeyholeBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(TURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TURN);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(OtherSide.ARCHMAGE_KEY.get()) || state.getValue(TURN) > 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            stack.consume(1, player);
            level.setBlock(pos, state.setValue(TURN, 1), 3);
            level.scheduleTick(pos, this, FIRST);
            level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 1.4F, 0.8F);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.6F);
            player.displayClientMessage(Component.translatable("message.otherside.keyhole_opens").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(TURN) > 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.otherside.keyhole_locked").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int turn = state.getValue(TURN);
        if (turn <= 0) {
            return;
        }
        if (turn <= PlazaWizard.RING.length) {
            int[] c = PlazaWizard.RING[turn - 1];
            sink(level, pos.offset(c[0], 0, c[1]), PlazaWizard.opened(c[0], c[1]));
            level.setBlock(pos, state.setValue(TURN, turn + 1), 3);
            level.scheduleTick(pos, this, EACH);
            return;
        }
        sink(level, pos, Blocks.AIR.defaultBlockState());
        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.4F, 0.7F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 40, 1.0D, 0.4D, 1.0D, 0.03D);
    }

    private static void sink(ServerLevel level, BlockPos at, BlockState left) {
        BlockState was = level.getBlockState(at);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, was), at.getX() + 0.5D,
                at.getY() + 0.9D, at.getZ() + 0.5D, 18, 0.3D, 0.1D, 0.3D, 0.05D);
        level.sendParticles(ParticleTypes.WITCH, at.getX() + 0.5D, at.getY() + 1.1D, at.getZ() + 0.5D, 6, 0.3D, 0.2D, 0.3D, 0.02D);
        level.setBlock(at, left, 3);
        level.playSound(null, at, SoundEvents.DEEPSLATE_BRICKS_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // motes of light rising from the lock
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + random.nextDouble(), pos.getY() + 1.8D, pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5D) * 0.4D, -0.8D, (random.nextDouble() - 0.5D) * 0.4D);
        }
    }
}
