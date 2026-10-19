package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * Bat Wings (Red Bat Wings + Fairy Crystal), worn in the accessory panel's back slot (equipped in the inventory only):
 * flight with no time limit (double-tap jump) and, pressing sprint in the air, a glide like the elytra that keeps
 * speeding up.
 */
public class BatWingsItem extends Item {

    /** Name of the key that starts the glide (set by the client: the sprint key). */
    public static Supplier<Component> glideKeyName = () -> Component.literal("Ctrl");

    public BatWingsItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2", glideKeyName.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc3").withStyle(ChatFormatting.DARK_RED));
    }
}
