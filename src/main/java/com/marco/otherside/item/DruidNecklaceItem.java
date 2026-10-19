package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The Druid Gem Necklace: dropped by the Bone Nightmare, worn in the accessory panel's head slot only. While it is worn
 * the Shapeshift spell can turn its wearer into the creatures they have defeated (see
 * {@link com.marco.otherside.magic.Morph}).
 */
public class DruidNecklaceItem extends Item {

    public DruidNecklaceItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.GREEN));
    }
}
