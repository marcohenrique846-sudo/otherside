package com.marco.otherside.item;

import com.marco.otherside.world.StarAtlas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Star Atlas (1.49.0): used, it opens a galaxy in 3D on its holder's screen; the worlds one can go to shine in it as planets,
 * and picking one takes them there ({@link StarAtlas}). It rests a little after each journey.
 */
public class StarAtlasItem extends Item {

    public StarAtlasItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            StarAtlas.clientOpen.run();
        } else {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                StarAtlas.sync(sp, -1);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, player.getSoundSource(), 1.0F, 0.8F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** 1.76.0: on an island it cannot be thrown away. */
    @Override
    public boolean onDroppedByPlayer(ItemStack stack, Player player) {
        if (!com.marco.otherside.world.AtlasKeeper.bound(player)) {
            return true;
        }
        com.marco.otherside.world.AtlasKeeper.refusedDrop(player);
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.DARK_AQUA));
    }
}
