package com.marco.otherside.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.CompanionEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * The fairy's flight blessing, kept on the player so that putting a fairy away and back (or swapping fairies)
 * never skips the recharge:
 * <ol>
 *   <li>READY: the player may fly; the 30 s start on take-off (double-tap jump).</li>
 *   <li>FLYING: counting down; when it runs out flight is taken away (with slow falling).</li>
 *   <li>LANDING: waiting for the player to touch the ground.</li>
 *   <li>RECHARGING: 15 s after landing, then READY again.</li>
 * </ol>
 * Driven each tick by the owner's fairy. Bat Wings give flight of their own, with no time limit: while they are worn
 * the blessing waits. Every flight that runs out is experience for the fairy ({@link AccessoryLeveling#flightSpent});
 * the Dark Fairy (level 2) gives flight with no time limit, so it never runs out nor recharges.
 * Flight is a transient {@code CREATIVE_FLIGHT} modifier, so it never survives
 * a logout; NeoForge stops a player flying as soon as it is removed.
 */
public class FairyFlight implements INBTSerializable<CompoundTag> {

    public enum Phase { READY, FLYING, LANDING, RECHARGING }

    public static final int FLIGHT_TICKS = 30 * 20;
    public static final int RECHARGE_TICKS = 15 * 20;
    public static final ResourceLocation FLIGHT_MODIFIER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "fairy_flight");
    private static final DustParticleOptions PINK_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.6F, 0.95F), 0.8F);
    private static final DustParticleOptions BLUE_DUST = new DustParticleOptions(new Vector3f(0.45F, 0.85F, 1.0F), 0.8F);
    private static final DustParticleOptions VIOLET_DUST = new DustParticleOptions(new Vector3f(0.42F, 0.12F, 0.62F), 0.9F);
    private static final DustParticleOptions SHADOW_DUST = new DustParticleOptions(new Vector3f(0.12F, 0.04F, 0.2F), 1.0F);

    /** Client hook (set by the client): the owner's fairy status, for the loading circle on the HUD. */
    public static Consumer<AccessoryPayloads.FairyStatus> clientStatus = status -> {
    };

    private Phase phase = Phase.READY;
    private int ticks;
    /** What the owner's client was last told (runtime only): it is told again only when this changes. */
    @Nullable
    private Phase sentPhase;
    private boolean sentDark;
    /** Game time of the last update: several fairies of one owner advance it only once per tick. */
    private long lastTick = Long.MIN_VALUE;

    public static FairyFlight of(Player player) {
        return player.getData(Accessories.FAIRY_FLIGHT);
    }

    public Phase phase() {
        return this.phase;
    }

    /** Ticks left of the current phase (flight left while FLYING, recharge left while RECHARGING). */
    public int ticks() {
        return this.ticks;
    }

    /** One tick of the blessing for {@code player}, driven by one of their fairies ({@code source}). */
    public void tick(ServerPlayer player, Entity source) {
        long now = player.level().getGameTime();
        if (now == this.lastTick) {
            return;
        }
        this.lastTick = now;
        if (player.getAbilities().instabuild || player.isSpectator() || Accessories.hasBatWings(player)) {
            return; // they fly anyway
        }
        ServerLevel level = player.serverLevel();
        if (source instanceof CompanionEntity companion && companion.getAccessoryLevel() >= 2) {
            tickDark(player, level, now);
            sync(player, true);
            return;
        }
        switch (this.phase) {
            case READY -> {
                applyModifier(player);
                if (player.getAbilities().flying) {
                    this.phase = Phase.FLYING;
                    this.ticks = FLIGHT_TICKS;
                    player.displayClientMessage(Component.translatable("message.otherside.fairy_blessing", FLIGHT_TICKS / 20), true);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.6F);
                    level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.4D, 0.8D, 0.4D, 0.05D);
                    level.sendParticles(PINK_DUST, source.getX(), source.getY() + 0.3D, source.getZ(), 15, 0.3D, 0.3D, 0.3D, 0.0D);
                }
            }
            case FLYING -> {
                applyModifier(player); // re-applies after respawn / attribute resets
                this.ticks--;
                if (player.getAbilities().flying && now % 2 == 0) {
                    level.sendParticles(now % 4 == 0 ? PINK_DUST : BLUE_DUST, player.getX(), player.getY() + 0.1D, player.getZ(), 2, 0.25D, 0.05D, 0.25D, 0.0D);
                }
                if (this.ticks > 0 && this.ticks % 20 == 0) {
                    int seconds = this.ticks / 20;
                    player.displayClientMessage(Component.translatable(seconds <= 5 ? "message.otherside.fairy_flying_low" : "message.otherside.fairy_flying", seconds), true);
                    if (seconds <= 5) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6F, 0.8F + seconds * 0.1F);
                    }
                }
                if (this.ticks <= 0) {
                    endFlight(player, source);
                    AccessoryLeveling.flightSpent(player, source); // the whole cooldown spent: experience
                }
            }
            case LANDING -> {
                if (isGrounded(player)) {
                    this.phase = Phase.RECHARGING;
                    this.ticks = RECHARGE_TICKS;
                    player.displayClientMessage(Component.translatable("message.otherside.fairy_recharging", RECHARGE_TICKS / 20), true);
                }
            }
            case RECHARGING -> {
                this.ticks--;
                if (this.ticks <= 0) {
                    this.phase = Phase.READY;
                    applyModifier(player);
                    player.displayClientMessage(Component.translatable("message.otherside.fairy_ready"), true);
                    level.playSound(null, source.getX(), source.getY(), source.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.8F);
                    level.sendParticles(ParticleTypes.END_ROD, source.getX(), source.getY() + 0.3D, source.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.03D);
                } else if (this.ticks % 20 == 0) {
                    player.displayClientMessage(Component.translatable("message.otherside.fairy_recharging", this.ticks / 20), true);
                }
            }
        }
        sync(player, false);
    }

    /**
     * Tells the owner's client the phase, its ticks left and its length, only when the phase changes (the client
     * counts the ticks down itself, so nothing is sent while a flight or a recharge runs).
     */
    private void sync(ServerPlayer player, boolean dark) {
        if (this.phase == this.sentPhase && dark == this.sentDark) {
            return;
        }
        this.sentPhase = this.phase;
        this.sentDark = dark;
        int total = this.phase == Phase.FLYING ? FLIGHT_TICKS : this.phase == Phase.RECHARGING ? RECHARGE_TICKS : 0;
        if (player.connection != null && player.connection.hasChannel(AccessoryPayloads.FairyStatus.TYPE)) {
            PacketDistributor.sendToPlayer(player, new AccessoryPayloads.FairyStatus(this.phase.ordinal(), this.ticks, total, dark));
        }
    }

    /**
     * The Dark Fairy: flight with no time limit. A countdown, landing or recharge left over from before it evolved
     * ends at once; while its owner flies it sheds shadowy dust.
     */
    private void tickDark(ServerPlayer player, ServerLevel level, long now) {
        if (this.phase != Phase.READY) {
            this.phase = Phase.READY;
            this.ticks = 0;
        }
        applyModifier(player);
        if (player.getAbilities().flying && now % 2 == 0) {
            level.sendParticles(now % 4 == 0 ? VIOLET_DUST : SHADOW_DUST, player.getX(), player.getY() + 0.1D, player.getZ(), 2, 0.25D, 0.05D, 0.25D, 0.0D);
        }
    }

    /** The 30 s are over: flight is taken away and the recharge waits for the player to land. */
    private void endFlight(ServerPlayer player, @Nullable Entity source) {
        this.phase = Phase.LANDING;
        this.ticks = 0;
        removeModifier(player);
        if (!player.onGround()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, true), source);
        }
        player.displayClientMessage(Component.translatable("message.otherside.fairy_flight_over"), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** The owner's last fairy is gone (put away, unequipped, destroyed): no flight. */
    public void onFairyGone(ServerPlayer player, @Nullable Entity source) {
        removeModifier(player);
        if (this.phase == Phase.FLYING) {
            endFlight(player, source);
        }
        sync(player, false);
    }

    /** GameTests and the development demos only: jumps to {@code phase} with {@code ticks} left. */
    public void setForTesting(Phase phase, int ticks) {
        this.phase = phase;
        this.ticks = ticks;
    }

    /** Logged back in: a flight cut short by the logout ends here (the modifier did not survive it). */
    public void onLogin(ServerPlayer player) {
        if (this.phase == Phase.FLYING) {
            endFlight(player, null);
        }
        this.sentPhase = null; // a new connection: tell it afresh
        sync(player, false);
    }

    private static boolean isGrounded(Player player) {
        return player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger();
    }

    /** Lets {@code player} fly right away (development showcase). */
    public static void allowFlight(Player player) {
        applyModifier(player);
    }

    private static void applyModifier(Player player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null && !flight.hasModifier(FLIGHT_MODIFIER)) {
            flight.addTransientModifier(new AttributeModifier(FLIGHT_MODIFIER, 1.0D, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeModifier(Player player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null) {
            flight.removeModifier(FLIGHT_MODIFIER);
        }
    }

    /** True while {@code player} may fly thanks to a fairy. */
    public static boolean hasFlight(Player player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return flight != null && flight.hasModifier(FLIGHT_MODIFIER);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Phase", this.phase.name());
        tag.putInt("Ticks", this.ticks);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        try {
            this.phase = Phase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException e) {
            this.phase = Phase.READY;
        }
        this.ticks = Mth.clamp(tag.getInt("Ticks"), 0, Math.max(FLIGHT_TICKS, RECHARGE_TICKS));
    }
}
