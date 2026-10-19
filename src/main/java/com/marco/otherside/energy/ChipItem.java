package com.marco.otherside.energy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A chip for the Solar Panel's chip slots. An Efficiency Chip adds {@link #boost} times the panel's charging speed;
 * the Creative Chip (creative only) charges the Battery Pack in the panel at once, by day or night.
 */
public class ChipItem extends Item {

    /** Extra charging speed, as a multiple of the panel's own (1: +100%). */
    public final int boost;
    public final boolean creative;

    public ChipItem(Properties properties, int boost, boolean creative) {
        super(properties);
        this.boost = boost;
        this.creative = creative;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (this.creative) {
            tooltip.add(Component.translatable("item.otherside.creative_chip.desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tooltip.add(Component.translatable("item.otherside.efficiency_chip.desc", 100 * this.boost).withStyle(ChatFormatting.GREEN));
        }
        tooltip.add(Component.translatable("item.otherside.chip.slot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
