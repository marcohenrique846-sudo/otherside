package com.marco.otherside.item;

import com.marco.otherside.accessory.AccessoryLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * X-Ray Vision: half a pair of glasses (one purple lens over the right eye), worn in the accessory panel's head slot
 * (equipped in the inventory only).
 * Sneak + R reveals the creatures around (see {@link com.marco.otherside.accessory.XRayVision}); at level 2 (trained by
 * revealing) it also inspects the creature looked at.
 */
public class XRayMonocleItem extends Item {

    /** Name of the key that reveals (set by the client: the X-Ray key, R by default). */
    public static Supplier<Component> keyName = () -> Component.literal("R");

    public XRayMonocleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2", keyName.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
        boolean two = AccessoryLevel.of(stack).level() >= 2;
        tooltip.add(Component.translatable(this.getDescriptionId() + (two ? ".level2" : ".level2_locked"), AccessoryLevel.XRAY_REVEALS_TO_LEVEL_2)
                .withStyle(two ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
    }

    /** Level 2 shines. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return AccessoryLevel.of(stack).level() >= 2 || super.isFoil(stack);
    }
}
