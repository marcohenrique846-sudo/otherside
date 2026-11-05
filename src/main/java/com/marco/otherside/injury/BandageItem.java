package com.marco.otherside.injury;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Bandage (1.41.0): right-click opens a picture of the body showing each wound; clicking a wounded part wraps it
 * there and heals it (one bandage a part, a second's wait between two).
 */
public class BandageItem extends Item {

    public static final int COOLDOWN = 20;
    /** Client: opens the bandage screen (set by the client). */
    public static Runnable clientOpen = () -> {
    };

    public BandageItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            clientOpen.run();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.otherside.bandage.desc").withStyle(ChatFormatting.GRAY));
    }
}
