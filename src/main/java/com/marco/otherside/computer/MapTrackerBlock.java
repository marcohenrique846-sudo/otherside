package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Map Tracker: a satellite dish on a box with a little map screen. Touching a Computer (or joined to it by wires or
 * cables), it gives Saf's system its GPS: points saved and followed up to {@link ComputerBlockEntity#GPS_RANGE} blocks
 * away from it ({@link Gps}). With an Efficiency Chip put in it ({@link #CHIP}: a click with the chip; sneaking with an
 * empty hand takes it back) it reaches {@link ComputerBlockEntity#GPS_CHIP_RANGE} blocks.
 */
public class MapTrackerBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<MapTrackerBlock> CODEC = simpleCodec(MapTrackerBlock::new);
    public static final BooleanProperty CHIP = BooleanProperty.create("chip");
    private static final VoxelShape SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 14.0D, 13.0D);

    public MapTrackerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CHIP, false));
    }

    /** How far from it the GPS works: farther with a chip in it. */
    public static int range(BlockState state) {
        return state.hasProperty(CHIP) && state.getValue(CHIP) ? ComputerBlockEntity.GPS_CHIP_RANGE : ComputerBlockEntity.GPS_RANGE;
    }

    /** A click with an Efficiency Chip puts it in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        if (!stack.is(OtherSide.EFFICIENCY_CHIP.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (state.getValue(CHIP)) {
                player.displayClientMessage(Component.translatable("block.otherside.map_tracker.has_chip"), true);
            } else {
                level.setBlock(pos, state.setValue(CHIP, true), 3);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.6F);
                player.displayClientMessage(Component.translatable("block.otherside.map_tracker.chip_in", ComputerBlockEntity.GPS_CHIP_RANGE), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** With an empty hand: its reach; sneaking, the chip comes out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && state.getValue(CHIP)) {
            takeChip(level, pos, player);
        }
        player.displayClientMessage(Component.translatable("block.otherside.map_tracker.range", range(level.getBlockState(pos))), true);
        return InteractionResult.CONSUME;
    }

    /** Takes the chip out of the tracker at {@code pos}, into {@code player}'s inventory. */
    public static void takeChip(Level level, BlockPos pos, Player player) {
        level.setBlock(pos, level.getBlockState(pos).setValue(CHIP, false), 3);
        player.getInventory().placeItemBackInInventory(new ItemStack(OtherSide.EFFICIENCY_CHIP.get()));
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.6F);
    }

    /** Broken (or replaced), its chip drops. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (state.getValue(CHIP) && !newState.is(this)) {
            Block.popResource(level, pos, new ItemStack(OtherSide.EFFICIENCY_CHIP.get()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHIP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Now and then a glint at the dish's receiver. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.85D, pos.getZ() + 0.5D, 0.0D, 0.03D, 0.0D);
        }
    }
}
