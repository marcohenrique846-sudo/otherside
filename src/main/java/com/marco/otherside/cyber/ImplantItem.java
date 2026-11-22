package com.marco.otherside.cyber;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** An implant, to be put in at the Surgery Table. */
public class ImplantItem extends Item {

    public final Implant implant;

    public ImplantItem(Implant implant, Properties properties) {
        super(properties);
        this.implant = implant;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("cyber.otherside.part." + this.implant.part.key()).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("cyber.otherside.implant." + this.implant.key() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("cyber.otherside.needs_table").withStyle(ChatFormatting.DARK_AQUA));
    }
}
