package com.marco.otherside.item;

import com.marco.otherside.accessory.AccessoryLeveling;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Power Bribe: a glowing coin. Right-click with it while an accessory is worn in the accessory panel: the worn
 * accessory rises one level at once (the back slot first, then the blade). Used up, except in creative.
 */
public class PowerBribeItem extends Item {

    public PowerBribeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack coin = player.getItemInHand(hand);
        AccessoryLeveling.BribeResult result = AccessoryLeveling.bribe(player);
        if (result.raised()) {
            if (!level.isClientSide && !player.getAbilities().instabuild) {
                coin.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(coin, level.isClientSide);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(result.anyWorn()
                    ? "message.otherside.power_bribe_max" : "message.otherside.power_bribe_nothing"), true);
        }
        return InteractionResultHolder.fail(coin);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
