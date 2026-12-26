package com.marco.otherside.clockwork;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

/** 1.94.0: a drum: a spring in a case, to be wound, carried about and let run down in a machine, as a battery would. */
public class DrumItem extends Item {

    public final SpringTier tier;

    public DrumItem(SpringTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    /** The energy wound in it (0 for anything that is no drum). */
    public static float energy(ItemStack stack) {
        return stack.getItem() instanceof DrumItem drum ? Mth.clamp(stack.getOrDefault(Clockwork.WOUND.get(), 0.0F), 0.0F, drum.tier.energy()) : 0.0F;
    }

    public static float space(ItemStack stack) {
        return stack.getItem() instanceof DrumItem drum ? drum.tier.energy() - energy(stack) : 0.0F;
    }

    public static void set(ItemStack stack, float energy) {
        if (stack.getItem() instanceof DrumItem drum) {
            float to = Mth.clamp(energy, 0.0F, drum.tier.energy());
            if (to < 0.001F) {
                stack.remove(Clockwork.WOUND.get());
            } else {
                stack.set(Clockwork.WOUND.get(), to);
            }
        }
    }

    /** How much of it is wound (0..1). */
    public static float part(ItemStack stack) {
        return stack.getItem() instanceof DrumItem drum ? energy(stack) / drum.tier.energy() : 0.0F;
    }

    public static boolean full(ItemStack stack) {
        return stack.getItem() instanceof DrumItem && space(stack) < 0.01F;
    }

    public ItemStack wound() {
        ItemStack stack = new ItemStack(this);
        set(stack, this.tier.energy());
        return stack;
    }

    public static String number(float n) {
        return Math.abs(n - Math.round(n)) < 0.05F ? String.valueOf(Math.round(n)) : String.format(Locale.ROOT, "%.1f", n);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * part(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return this.tier.color & 0xFFFFFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        float energy = energy(stack);
        lines.add(Component.translatable("tooltip.otherside.drum.torque", number(this.tier.torque())).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.otherside.drum.turns", number(energy / this.tier.torque()), number(this.tier.turns())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.otherside.drum.energy", number(energy), number(this.tier.energy())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
