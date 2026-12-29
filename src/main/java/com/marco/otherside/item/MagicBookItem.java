package com.marco.otherside.item;

import com.marco.otherside.magic.Magic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Magic Book, found in the abandoned taiga house. Right-click: reading it unlocks magic for good (the magic
 * chapter of the Adventure Book, the mana and Magic XP bars, the first spell). The book is kept.
 */
public class MagicBookItem extends Item {

    public MagicBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (Magic.unlock(serverPlayer)) {
                player.displayClientMessage(Component.translatable("message.otherside.magic_unlocked").withStyle(ChatFormatting.AQUA), false);
            } else {
                player.displayClientMessage(Component.translatable("message.otherside.magic_known").withStyle(ChatFormatting.GRAY), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.AQUA));
    }
}
