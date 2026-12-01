package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 1.77.0: the Archmage's Key, from the chest in the old well of the Fountain Island: turned in the keyhole of the lake
 * pavilion's floor it opens the way to the mage's room ({@link com.marco.otherside.block.ArcaneKeyholeBlock}).
 */
public class MageKeyItem extends Item {

    public MageKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
