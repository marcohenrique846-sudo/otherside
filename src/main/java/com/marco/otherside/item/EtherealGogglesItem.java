package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Ethereal Goggles: a pair of goggles with pale blue glass, worn in the accessory panel's head slot (equipped in the
 * inventory only). Through them the Spirit Dimension's animals, invisible to the naked eye, show as pale blue ghosts.
 */
public class EtherealGogglesItem extends Item {

    public EtherealGogglesItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.AQUA));
    }
}
