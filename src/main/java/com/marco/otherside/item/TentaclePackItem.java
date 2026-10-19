package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * Agent B-75's Tentacle Pack, dropped when it dies. Worn in the accessory panel's back slot (instead of a Fairy):
 * faster walking, full-block steps, wall climbing and a raised stance on the tentacles (key, see the client).
 */
public class TentaclePackItem extends Item {

    /** Name of the key that raises the tentacles (set by the client). */
    public static Supplier<Component> liftKeyName = () -> Component.literal("G");

    public TentaclePackItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2", liftKeyName.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc3").withStyle(ChatFormatting.DARK_AQUA));
    }
}
