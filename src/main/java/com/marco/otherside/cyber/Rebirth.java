package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.race.Race;
import com.marco.otherside.race.Races;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 1.83.0: the Rebirth Core, an implant in the chest. Instead of dying, the cyber-human becomes a small robot, a
 * mechanical heart on two legs (1.85.0) (their own self, shrunk and fragile, unable to strike or use anything). If the robot lasts {@link #TICKS}, the
 * body grows back round it and they live; if it is destroyed, they die for good. Either way the core then recharges for
 * {@link #WAIT} (1.102.0), and a death meanwhile is a death.
 */
public final class Rebirth {

    public static final int TICKS = 600;
    /** 1.102.0: the core recharges for five minutes after the body is back (or the robot lost) before it works again. */
    public static final int WAIT = 6000;
    /** 1.85.0: how long the body takes to grow back round the robot, unable to move and unharmed meanwhile. */
    public static final int REGROW_TICKS = 100;
    /** Server: the players whose bodies are growing back, and the ticks left. */
    private static final java.util.Map<java.util.UUID, Integer> GROWING = new java.util.HashMap<>();

    private Rebirth() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                regrow(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Rebirth::onDeath);
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent e) -> {
            if (robot(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            if (robot(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (robot(e.getEntity())) {
                e.setUseItem(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> {
            if (robot(e.getEntity())) {
                e.setCanceled(true);
            }
        });
    }

    /** Whether {@code player} is the little robot now (both sides). */
    public static boolean robot(Player player) {
        return player.level().isClientSide ? (Cyber.clientImplants.applyAsInt(player) & Cyber.Sync.ROBOT) != 0 : Cyber.of(player).robot > 0;
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CyberData data = Cyber.of(player);
        if (data.robot > 0) {
            // the robot destroyed: death for good
            data.robot = 0;
            data.dirty = true;
            Cyber.apply(player, data);
            return;
        }
        if (!data.has(Implant.REBIRTH_CORE) || Races.of(player).race() != Race.CYBER || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (data.rebirthWait > 0) {
            player.displayClientMessage(Component.translatable("message.otherside.rebirth_recharging", time(data.rebirthWait)), false);
            return;
        }
        event.setCanceled(true);
        data.robot = TICKS;
        data.rebirthWait = TICKS + WAIT;
        Cyber.apply(player, data);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.removeAllEffects();
        player.fallDistance = 0.0F;
        player.invulnerableTime = 40;
        player.stopUsingItem();
        burst(player);
        player.displayClientMessage(Component.translatable("message.otherside.rebirth_start"), false);
        Cyber.syncNow(player);
    }

    /** Every tick of the core's recharge; it says when it is ready again. */
    static void recharge(ServerPlayer player, CyberData data) {
        if (--data.rebirthWait == 0 && data.has(Implant.REBIRTH_CORE)) {
            player.displayClientMessage(Component.translatable("message.otherside.rebirth_ready"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.8F);
        }
    }

    private static String time(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** Every tick of the robot: the count down, and the body grown back at its end. */
    static void tick(ServerPlayer player, CyberData data) {
        data.robot--;
        if (data.robot > 0 && data.robot % 20 == 0) {
            player.displayClientMessage(Component.translatable("message.otherside.rebirth_time", data.robot / 20), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5F,
                    data.robot <= 100 ? 2.0F : 1.2F);
        }
        if (data.robot % 5 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.3D, player.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.02D);
        }
        if (data.robot == 0) {
            data.dirty = true;
            Cyber.apply(player, data);
            player.setHealth(player.getMaxHealth());
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, REGROW_TICKS, 9, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, REGROW_TICKS, 4, false, false, false));
            GROWING.put(player.getUUID(), REGROW_TICKS);
            gore(player);
            player.displayClientMessage(Component.translatable("message.otherside.rebirth_done"), false);
        }
    }

    /** The sounds of it: flesh slapping, bones clicking into place, the heart quickening, a last wet blow. */
    private static void regrow(ServerPlayer player) {
        Integer left = GROWING.get(player.getUUID());
        if (left == null) {
            return;
        }
        if (left <= 1 || !player.isAlive()) {
            GROWING.remove(player.getUUID());
        } else {
            GROWING.put(player.getUUID(), left - 1);
        }
        int t = REGROW_TICKS - left;
        ServerLevel level = player.serverLevel();
        var random = player.getRandom();
        if (t % (t < 70 ? 14 - t / 10 : 12) == 0) {
            level.playSound(null, player.blockPosition(), OtherSide.REBIRTH_HEART.get(), SoundSource.PLAYERS, 1.3F, 0.9F + t * 0.003F);
        }
        if (t > 14 && t < 82 && t % 5 == 0) {
            level.playSound(null, player.blockPosition(), OtherSide.REBIRTH_FLESH.get(), SoundSource.PLAYERS, 1.0F, 0.75F + random.nextFloat() * 0.5F);
        }
        if (t > 14 && t < 60 && t % 11 == 3) {
            level.playSound(null, player.blockPosition(), OtherSide.REBIRTH_SNAP.get(), SoundSource.PLAYERS, 0.8F, 0.8F + random.nextFloat() * 0.5F);
        }
        if (t == 80) {
            gore(player);
        }
    }

    /** 1.84.0: blood sprayed and flesh slapping together as the body comes back (the pieces themselves: client side). */
    private static void gore(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var blood = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.5F, 0.02F, 0.03F), 1.6F);
        level.sendParticles(blood, player.getX(), player.getY() + 0.9D, player.getZ(), 90, 0.5D, 0.8D, 0.5D, 0.0D);
        level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF)), player.getX(), player.getY() + 1.0D,
                player.getZ(), 50, 0.4D, 0.7D, 0.4D, 0.12D);
        level.playSound(null, player.blockPosition(), OtherSide.REBIRTH_FLESH.get(), SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    private static void burst(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0D, player.getZ(), 80, 0.4D, 0.9D, 0.4D, 0.3D);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.2D, 0.7D, 0.2D, 0.1D);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.8F);
        level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.7F);
    }
}
