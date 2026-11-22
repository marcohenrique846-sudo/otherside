package com.marco.otherside.item;

import com.marco.otherside.world.VoidCastle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Void Key (1.44.0): used, it takes its holder to the Void Castle, and inside it, back to where they left from.
 * It is kept, and rests a little between journeys.
 */
public class VoidKeyItem extends Item {

    public static final int COOLDOWN = 100;

    public VoidKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(stack);
        }
        if (player.isPassenger() || player.isVehicle()) {
            return InteractionResultHolder.fail(stack);
        }
        boolean back = VoidCastle.inCastle(level);
        if (!VoidCastle.travel(server)) {
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        server.displayClientMessage(Component.translatable(back ? "message.otherside.void_key.back" : "message.otherside.void_key.arrive")
                .withStyle(ChatFormatting.DARK_AQUA), true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
