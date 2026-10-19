package com.marco.otherside.item;

import com.marco.otherside.world.GuardianTemple;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * The Portal Key, dropped by the Portal Guardian. Used on the arch at the north edge of its temple it opens the
 * portal to the Spirit Dimension (see {@link GuardianTemple#openPortal}). It works only in that temple and is kept.
 */
public class PortalKeyItem extends Item {

    public PortalKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (!GuardianTemple.inTemple(level, pos)) {
            message(player, "message.otherside.portal_key.not_temple", ChatFormatting.GRAY);
            return InteractionResult.FAIL;
        }
        if (GuardianTemple.openPortal(level, pos) == 0) {
            message(player, "message.otherside.portal_key.no_frame", ChatFormatting.GRAY);
            return InteractionResult.FAIL;
        }
        level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8F, 1.4F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2F, 0.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 60, 1.5D, 1.5D, 1.5D, 0.1D);
        message(player, "message.otherside.portal_key.opened", ChatFormatting.AQUA);
        return InteractionResult.CONSUME;
    }

    private static void message(Player player, String key, ChatFormatting color) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key).withStyle(color), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
