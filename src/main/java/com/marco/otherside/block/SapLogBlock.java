package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Log of a fallen tree with a glowing vein of Mystic Sap. Use a glass bottle on it to collect the sap;
 * the vein slowly fills up again (random ticks).
 */
public class SapLogBlock extends RotatedPillarBlock {

    public static final BooleanProperty SAP = BooleanProperty.create("sap");
    /** Chance per random tick for a dry log to fill up again (~4 minutes on average at default tick speed). */
    public static final int REFILL_CHANCE = 4;

    public SapLogBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(AXIS, net.minecraft.core.Direction.Axis.Y).setValue(SAP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SAP);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.GLASS_BOTTLE)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!state.getValue(SAP)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.otherside.sap_dry"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(OtherSide.MYSTIC_SAP.get())));
            level.setBlock(pos, state.setValue(SAP, false), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.4F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, 8, 0.3D, 0.2D, 0.3D, 0.0D);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(SAP);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SAP) && random.nextInt(REFILL_CHANCE) == 0) {
            level.setBlock(pos, state.setValue(SAP, true), Block.UPDATE_ALL);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SAP) && random.nextInt(4) == 0) {
            double x = pos.getX() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.DRIPPING_OBSIDIAN_TEAR,
                    x, pos.getY() + (random.nextBoolean() ? 1.02D : -0.02D), z, 0.0D, random.nextInt(3) == 0 ? 0.01D : 0.0D, 0.0D);
        }
    }

    /** Sap logs are not stripped like normal logs. */
    @Override
    public BlockState getToolModifiedState(BlockState state, net.minecraft.world.item.context.UseOnContext context,
                                           net.neoforged.neoforge.common.ItemAbility itemAbility, boolean simulate) {
        return null;
    }

    public static BlockState lying(BlockState base, net.minecraft.core.Direction.Axis axis, boolean sap) {
        return base.setValue(AXIS, axis).setValue(SAP, sap);
    }

    public static boolean hasSap(BlockState state) {
        return state.getBlock() instanceof SapLogBlock && state.getValue(SAP);
    }

    /** Fills the dry log with sap (used by tests). */
    public static void refill(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SapLogBlock) {
            level.setBlock(pos, state.setValue(SAP, true), Block.UPDATE_ALL);
        }
    }
}
