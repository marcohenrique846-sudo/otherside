package com.marco.otherside.energy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A heating element for the Electric Furnace's heater slot: without one the furnace does not work. Three of them, each
 * a step up: faster, but hungrier for energy and hotter (see {@link ElectricFurnaceBlockEntity#SPEED},
 * {@link ElectricFurnaceBlockEntity#ENERGY}, {@link ElectricFurnaceBlockEntity#HEAT}).
 */
public class HeaterItem extends Item {

    /** 1, 2 or 3. */
    public final int tier;

    public HeaterItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.heater.stats", ElectricFurnaceBlockEntity.SPEED[this.tier],
                ElectricFurnaceBlockEntity.ENERGY[this.tier] * 20, ElectricFurnaceBlockEntity.HEAT[this.tier] * 20).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.otherside.heater.slot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
