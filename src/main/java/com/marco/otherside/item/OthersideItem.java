package com.marco.otherside.item;

import com.marco.otherside.entity.SpiritRiftEntity;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Otherside: glowing scissors that cut the fabric of the world. Right-click opens a rift in front of the player into
 * the Spirit Dimension (or, from there, back to the Overworld); see {@link SpiritRiftEntity}. A short recharge between
 * cuts; nothing to cut in the Nether or the End.
 */
public class OthersideItem extends Item {

    public static final int COOLDOWN_TICKS = 40;

    public OthersideItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (SpiritDimension.otherSide(level.dimension()) == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.otherside.otherside_cannot"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            SpiritRiftEntity.open(server, player);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.GRAY));
    }
}
