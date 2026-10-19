package com.marco.otherside.item;

import com.marco.otherside.magic.Magic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A grimoire, worn in the accessory panel's book slot. While it is equipped every spell is stronger
 * ({@link #power}), magic is trained faster ({@link Magic#GRIMOIRE_TRAINING}), the grimoire spells can be cast, and the
 * book floats open beside its owner, the spells leaving from it (client/GrimoireRenderer).
 */
public class GrimoireItem extends Item {

    /** Spell power is multiplied by this. */
    public final float power;

    public GrimoireItem(Properties properties, float power) {
        super(properties);
        this.power = power;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.grimoire.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.otherside.grimoire.power", Math.round((this.power - 1.0F) * 100.0F)).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.otherside.grimoire.training", Magic.GRIMOIRE_TRAINING).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.otherside.grimoire.spells").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.otherside.grimoire.slot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
