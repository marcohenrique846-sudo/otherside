package com.marco.otherside.item;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Celestial Feather: right-clicked under the open sky, it calls the Little Angel, who comes down from the sky a few
 * blocks in front of the player ({@link LittleAngelEntity#summon}). Used up; only one Little Angel at a time nearby.
 */
public class CelestialFeatherItem extends Item {

    public CelestialFeatherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        if (!server.canSeeSky(BlockPos.containing(player.getEyePosition()))) {
            player.displayClientMessage(Component.translatable("message.otherside.little_angel_needs_sky"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!server.getEntitiesOfClass(LittleAngelEntity.class, player.getBoundingBox().inflate(LittleAngelEntity.ONE_AT_A_TIME)).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.otherside.little_angel_already"), true);
            return InteractionResultHolder.fail(stack);
        }
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(7.0D));
        LittleAngelEntity.summon(server, ahead, player);
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.4F);
        stack.consume(1, player);
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc2").withStyle(ChatFormatting.GRAY));
    }
}
