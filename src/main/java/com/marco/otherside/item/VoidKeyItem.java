package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The Void Key (1.44.0): opens the lock of the Void Seal, at the end of the Void Castle's great hall. Since 1.49.0 it no longer
 * takes anyone to the castle (the Star Atlas does) and is found only in the castle's chests.
 */
public class VoidKeyItem extends Item {

    public VoidKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
