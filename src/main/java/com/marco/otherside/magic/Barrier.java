package com.marco.otherside.magic;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 1.83.0: the Arcane Barrier: a dome round the caster that takes every blow until its strength runs out (it breaks), while
 * it drinks mana every second. Cast again to lower it (free). The spell's cooldown starts when it is raised.
 */
public final class Barrier {

    /** Mana a second while it is up. */
    public static final int UPKEEP = 12;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.45F, 0.65F, 1.0F), 0.9F);

    private static final Map<UUID, float[]> UP = new HashMap<>();

    private Barrier() {
    }

    public static boolean up(ServerPlayer player) {
        return UP.containsKey(player.getUUID());
    }

    /** What is left of its strength (0: none up). */
    public static float strength(ServerPlayer player) {
        float[] left = UP.get(player.getUUID());
        return left == null ? 0.0F : left[0];
    }

    public static void raise(ServerPlayer player, int level) {
        float strength = Magic.power(player, Spell.BARRIER, level);
        UP.put(player.getUUID(), new float[]{strength, strength});
        sound(player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.7F);
        dome(player.serverLevel(), player, 90);
    }

    public static void lower(ServerPlayer player) {
        if (UP.remove(player.getUUID()) != null) {
            sound(player, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.7F);
        }
    }

    public static void forget(UUID id) {
        UP.remove(id);
    }

    /** Every tick of a player whose barrier is up. Returns whether it is up (it holds the mana back). */
    static boolean tick(ServerPlayer player) {
        float[] left = UP.get(player.getUUID());
        if (left == null) {
            return false;
        }
        MagicData data = Magic.of(player);
        if (!player.isAlive()) {
            UP.remove(player.getUUID());
            return false;
        }
        if (player.tickCount % 4 == 0) {
            dome(player.serverLevel(), player, 14);
        }
        if (player.tickCount % 20 == 0 && !player.getAbilities().instabuild) {
            if (data.getMana() < UPKEEP) {
                lower(player);
                return false;
            }
            data.spend(UPKEEP);
            Magic.sync(player);
            player.displayClientMessage(Component.translatable("message.otherside.barrier", (int) Math.ceil(left[0]), (int) left[1]), true);
        }
        return true;
    }

    static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float[] left = UP.get(player.getUUID());
        if (left == null) {
            return;
        }
        float amount = event.getAmount();
        if (amount < left[0]) {
            left[0] -= amount;
            event.setCanceled(true);
            dome(player.serverLevel(), player, 40);
            sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 1.2F, 1.4F);
        } else {
            // it breaks: what it could not take goes through
            event.setAmount(amount - left[0]);
            UP.remove(player.getUUID());
            if (event.getAmount() <= 0.0F) {
                event.setCanceled(true);
            }
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.6D, 0.8D, 0.6D, 0.2D);
            sound(player, SoundEvents.GLASS_BREAK, 1.2F, 0.8F);
            player.displayClientMessage(Component.translatable("message.otherside.barrier_broke"), true);
        }
    }

    private static void dome(ServerLevel level, ServerPlayer player, int points) {
        for (int i = 0; i < points; i++) {
            double y = player.getRandom().nextDouble() * 2.0D - 1.0D;
            double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
            double r = Math.sqrt(1.0D - y * y);
            level.sendParticles(DUST, player.getX() + Math.cos(a) * r * 1.5D, player.getY() + 0.9D + y * 1.5D,
                    player.getZ() + Math.sin(a) * r * 1.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
