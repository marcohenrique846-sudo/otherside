package com.marco.otherside.energy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A chip for the Electric Furnace's three chip slots. Each kind stacks with copies of itself:
 * <ul>
 *   <li>{@link Kind#SPEED}: smelts 50% faster, but spends 25% more energy;</li>
 *   <li>{@link Kind#THERMAL}: 30% less heat;</li>
 *   <li>{@link Kind#ECONOMY}: 25% less energy.</li>
 * </ul>
 * (The Creative Chip also goes there: it smelts at once, with no energy and no heat.)
 */
public class FurnaceChipItem extends Item {

    public enum Kind {
        SPEED, THERMAL, ECONOMY
    }

    public final Kind kind;

    public FurnaceChipItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.furnace_chip." + this.kind.name().toLowerCase(java.util.Locale.ROOT) + ".desc")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("item.otherside.furnace_chip.slot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
