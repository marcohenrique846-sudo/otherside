package com.marco.otherside.computer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** The Basic Processor: runs the Computer's plain system. */
public class BasicProcessorItem extends Item implements Processor {

    public BasicProcessorItem(Properties properties) {
        super(properties);
    }

    @Override
    public ComputerSystem system() {
        return ComputerSystem.BASIC;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
