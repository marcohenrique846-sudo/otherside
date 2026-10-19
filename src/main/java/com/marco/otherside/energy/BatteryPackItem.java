package com.marco.otherside.energy;

import com.marco.otherside.OtherSide;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * The Battery Pack: a backpack of battery cells, worn in the accessory panel's back slot. It holds up to
 * {@link #CAPACITY} charge (carried by the stack, shown as its bar), filled in a Solar Panel; worn and charged, the
 * back key (G) turns the wearer into the Energy Form, which spends it.
 */
public class BatteryPackItem extends Item {

    public static final int CAPACITY = 6000;
    /** Client: the back key's name, for the tooltip (set by the client setup). */
    public static Supplier<Component> keyName = () -> Component.literal("G");

    public BatteryPackItem(Properties properties) {
        super(properties);
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(OtherSide.CHARGE.get(), 0);
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.set(OtherSide.CHARGE.get(), Mth.clamp(charge, 0, CAPACITY));
    }

    /** A full Battery Pack (the creative tab's second one). */
    public static ItemStack full() {
        ItemStack stack = new ItemStack(OtherSide.BATTERY_PACK.get());
        setCharge(stack, CAPACITY);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * charge(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return charge(stack) >= CAPACITY ? 0x5FE8FF : 0xFFD83A;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int charge = charge(stack);
        tooltip.add(Component.translatable("item.otherside.battery_pack.charge", charge, CAPACITY, Math.round(100.0F * charge / CAPACITY))
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("item.otherside.battery_pack.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.otherside.battery_pack.form", keyName.get()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.otherside.battery_pack.charging").withStyle(ChatFormatting.DARK_GRAY));
    }
}
