package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Consumer;

/**
 * X-Ray Vision (worn in the head slot): sneak + R makes every creature within {@link #RADIUS} blocks blink with a
 * purple outline, seen through walls, for {@link #REVEAL_TICKS}; then it recharges for {@link #COOLDOWN_TICKS}.
 * Only the wearer sees the outlines (their client lights them, see the client's XRayClient); the server picks the
 * creatures and keeps the recharge as an item cooldown, which the accessory panel draws over the worn item.
 */
public final class XRayVision {

    public static final int REVEAL_TICKS = 2 * 20;
    public static final int COOLDOWN_TICKS = 15 * 20;
    public static final double RADIUS = 24.0D;

    /** Client hook (set by the client): shows the outlines of a reveal sent to this player. */
    public static Consumer<AccessoryPayloads.XRayReveal> clientReveal = payload -> {
    };

    private XRayVision() {
    }

    /**
     * The wearer pressed sneak + R: reveals the creatures around them and starts the recharge (2 s of reveal, then
     * 15 s). Returns the creatures revealed, or an empty list when it is not worn or still recharging.
     */
    public static List<LivingEntity> pulse(ServerPlayer player) {
        if (!Accessories.hasXRayMonocle(player) || player.isSpectator()) {
            return List.of();
        }
        Item item = OtherSide.XRAY_MONOCLE.get();
        ItemCooldowns cooldowns = player.getCooldowns();
        if (cooldowns.isOnCooldown(item)) {
            int seconds = Mth.ceil(cooldowns.getCooldownPercent(item, 0.0F) * (REVEAL_TICKS + COOLDOWN_TICKS) / 20.0F);
            player.displayClientMessage(Component.translatable("message.otherside.xray_recharging", seconds), true);
            return List.of();
        }
        ServerLevel level = player.serverLevel();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && !e.isInvisible() && e.distanceToSqr(player) <= RADIUS * RADIUS);
        cooldowns.addCooldown(item, REVEAL_TICKS + COOLDOWN_TICKS);
        if (player.connection != null && player.connection.hasChannel(AccessoryPayloads.XRayReveal.TYPE)) {
            PacketDistributor.sendToPlayer(player, new AccessoryPayloads.XRayReveal(found.stream().map(LivingEntity::getId).toList(), REVEAL_TICKS));
        }
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.9F);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
        player.displayClientMessage(Component.translatable("message.otherside.xray_reveal", found.size()), true);
        return found;
    }
}
