package com.marco.otherside.item;

import com.marco.otherside.computer.ComputerSystem;
import com.marco.otherside.computer.Processor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Saf's processor, dropped when she is shut down in her arena: still warm, and in a Computer it runs her own system. */
public class SafProcessorItem extends Item implements Processor {

    public SafProcessorItem(Properties properties) {
        super(properties);
    }

    @Override
    public ComputerSystem system() {
        return ComputerSystem.SAF;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc3").withStyle(ChatFormatting.DARK_GREEN));
    }
}
