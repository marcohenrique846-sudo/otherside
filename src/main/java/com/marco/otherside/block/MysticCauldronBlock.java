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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Mystic Cauldron: pour in a bottle of Mystic Sap, drop in a diamond, and after a few seconds of bubbling a
 * purple-blue Fairy Crystal pops out.
 */
public class MysticCauldronBlock extends Block {

    public static final int EMPTY = 0;
    public static final int SAP = 1;
    public static final int BREWING = 2;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    public static final int BREW_TICKS = 100;

    // (1.106.0) a round pot on four claws (tools/cauldron_1106_model.py), near enough
    private static final VoxelShape INSIDE = box(3.0D, 4.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape SHAPE = Shapes.join(Shapes.or(box(1.0D, 4.6D, 3.5D, 15.0D, 15.0D, 12.5D), box(3.5D, 4.6D, 1.0D, 12.5D, 15.0D, 15.0D), box(2.0D, 2.4D, 2.0D, 14.0D, 15.0D, 14.0D),
            box(2.5D, 0.0D, 2.5D, 4.5D, 2.4D, 4.5D), box(11.5D, 0.0D, 2.5D, 13.5D, 2.4D, 4.5D), box(2.5D, 0.0D, 11.5D, 4.5D, 2.4D, 13.5D), box(11.5D, 0.0D, 11.5D, 13.5D, 2.4D, 13.5D)),
            INSIDE, BooleanOp.ONLY_FIRST);

    public MysticCauldronBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, EMPTY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INSIDE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        if (stage == EMPTY && stack.is(OtherSide.MYSTIC_SAP.get())) {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                level.setBlock(pos, state.setValue(STAGE, SAP), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stage == SAP && stack.is(Items.DIAMOND)) {
            if (!level.isClientSide) {
                stack.consume(1, player);
                startBrewing(level, pos, state);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stage == SAP && stack.is(Items.GLASS_BOTTLE)) {
            // Changed your mind: scoop the sap back out
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(OtherSide.MYSTIC_SAP.get())));
                level.setBlock(pos, state.setValue(STAGE, EMPTY), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && hand == InteractionHand.MAIN_HAND) {
            String hint = stage == EMPTY ? "message.otherside.cauldron_needs_sap"
                    : stage == SAP ? "message.otherside.cauldron_needs_diamond" : "message.otherside.cauldron_brewing";
            player.displayClientMessage(Component.translatable(hint), true);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Diamond in the sap: bubbles for {@link #BREW_TICKS} ticks, then the crystal pops out. */
    public static void startBrewing(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(STAGE, BREWING), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), BREW_TICKS);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != BREWING) {
            return;
        }
        level.setBlock(pos, state.setValue(STAGE, EMPTY), Block.UPDATE_ALL);
        ItemEntity crystal = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                new ItemStack(OtherSide.FAIRY_CRYSTAL.get()), 0.0D, 0.3D, 0.0D);
        crystal.setDefaultPickUpDelay();
        level.addFreshEntity(crystal);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 25, 0.25D, 0.3D, 0.25D, 0.08D);
        level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 20, 0.3D, 0.2D, 0.3D, 0.05D);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1.2F, 1.2F);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.6F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage == EMPTY) {
            return;
        }
        double x = pos.getX() + 0.25D + random.nextDouble() * 0.5D;
        double z = pos.getZ() + 0.25D + random.nextDouble() * 0.5D;
        double y = pos.getY() + 0.95D;
        if (stage == BREWING) {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0.0D, 0.05D, 0.0D);
            level.addParticle(ParticleTypes.WITCH, x, y + 0.1D, z, 0.0D, 0.05D, 0.0D);
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, x, y + 0.6D, z, 0.0D, -0.4D, 0.0D);
            }
            if (random.nextInt(8) == 0) {
                level.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.6F, 1.2F, false);
            }
        } else if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.01D, 0.0D);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(STAGE) * 7;
    }
}
