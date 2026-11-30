package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.DivineWard;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 1.75.0: the Soul Altar, an altar of dark wood with a circle on top that little souls turn round. A piece of armor laid
 * on it floats over the circle; an Anti-Divine Seal given to it starts a short rite ({@link SoulAltarBlockEntity}) that
 * puts one level of {@link DivineWard} on the piece. An empty hand takes the piece back.
 */
public class SoulAltarBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(box(1.0D, 0.0D, 1.0D, 15.0D, 3.0D, 15.0D), box(4.0D, 3.0D, 4.0D, 12.0D, 9.0D, 12.0D),
            box(1.0D, 9.0D, 1.0D, 15.0D, 12.0D, 15.0D), box(0.5D, 2.0D, 0.5D, 3.0D, 13.0D, 3.0D), box(13.0D, 2.0D, 0.5D, 15.5D, 13.0D, 3.0D),
            box(0.5D, 2.0D, 13.0D, 3.0D, 13.0D, 15.5D), box(13.0D, 2.0D, 13.0D, 15.5D, 13.0D, 15.5D));

    public SoulAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulAltarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == OtherSide.SOUL_ALTAR_ENTITY.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SoulAltarBlockEntity>) SoulAltarBlockEntity::tick : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SoulAltarBlockEntity altar)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (altar.inRite()) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(OtherSide.DIVINE_SEAL.get())) {
            if (!level.isClientSide) {
                if (altar.getArmor().isEmpty()) {
                    say(player, "empty");
                } else if (DivineWard.level(level.registryAccess(), altar.getArmor()) >= DivineWard.MAX_LEVEL) {
                    say(player, "full");
                } else if (altar.startRite()) {
                    stack.consume(1, player);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (altar.getArmor().isEmpty() && stack.is(ItemTags.ARMOR_ENCHANTABLE)) {
            if (!level.isClientSide) {
                altar.setArmor(stack.copyWithCount(1));
                stack.shrink(1);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.BLOCKS, 1.0F, 0.8F);
                level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.2F, 0.9F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (altar.getArmor().isEmpty() && !stack.isEmpty()) {
            if (!level.isClientSide) {
                say(player, "only_armor");
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SoulAltarBlockEntity altar)) {
            return InteractionResult.PASS;
        }
        if (altar.inRite()) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (altar.getArmor().isEmpty()) {
            if (!level.isClientSide) {
                say(player, "empty");
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            ItemStack armor = altar.getArmor().copy();
            altar.setArmor(ItemStack.EMPTY);
            if (!player.getInventory().add(armor)) {
                player.drop(armor, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 0.9F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void say(Player player, String message) {
        player.displayClientMessage(Component.translatable("message.otherside.soul_altar." + message), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SoulAltarBlockEntity altar) {
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 0.8D, pos.getZ(), altar.getArmor());
            if (altar.inRite()) {
                // broken in the middle of a rite: the seal comes back
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 0.8D, pos.getZ(), new ItemStack(OtherSide.DIVINE_SEAL.get()));
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
