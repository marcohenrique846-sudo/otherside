package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * The Seraph Wing (1.58.0): the Little Angel's wing of violet light, dropped when it is defeated and worn in the accessory
 * panel's back slot. Flight and a fast glide like the Bat Wings, and two powers on the back-accessory key (see
 * {@link com.marco.otherside.accessory.SeraphWing}).
 */
public class SeraphWingItem extends Item {

    /** Names of the keys (set by the client). */
    public static Supplier<Component> glideKeyName = () -> Component.literal("Ctrl");
    public static Supplier<Component> powerKeyName = () -> Component.literal("G");

    public SeraphWingItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = this.getDescriptionId();
        tooltip.add(Component.translatable(id + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(id + ".desc2", glideKeyName.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(id + ".flight").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(id + ".flight2").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(id + ".dash", powerKeyName.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(id + ".crown", powerKeyName.get()).withStyle(ChatFormatting.GOLD));
    }
}
