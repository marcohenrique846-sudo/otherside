package com.marco.otherside.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * Bat Wings (Red Bat Wings + Fairy Crystal), worn in the accessory panel's back slot (equipped in the inventory only): pressing sprint in
 * the air, a glide like the elytra's. Since 1.106.0 they fly (double-tap jump, no time limit) and speed up in the glide only once roused
 * with twelve Vesperite at the Soul Bench ({@link Curios#ROUSED}).
 */
public class BatWingsItem extends Item {

    /** Name of the key that starts the glide (set by the client: the sprint key). */
    public static Supplier<Component> glideKeyName = () -> Component.literal("Ctrl");

    public BatWingsItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return com.marco.otherside.accessory.Accessories.roused(stack) ? Component.translatable(this.getDescriptionId() + ".name_roused") : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean roused = com.marco.otherside.accessory.Accessories.roused(stack);
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + (roused ? ".desc2_roused" : ".desc2"), glideKeyName.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + (roused ? ".roused" : ".asleep")).withStyle(roused ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc3").withStyle(ChatFormatting.DARK_RED));
    }
}
