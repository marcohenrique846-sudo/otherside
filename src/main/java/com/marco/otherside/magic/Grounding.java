package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * The bosses ({@link Bestiary#BOSSES}) bring flyers down: now and then (about once in {@link #ONE_IN} seconds for each
 * boss that sees them within {@link #RANGE} blocks) a boss cuts the flight of a player flying near it, whatever flies
 * them: the Flight spell, the fairy's blessing, the Bat Wings (hovering or gliding), the Energy Form, an elytra. For
 * {@link #TICKS} ticks they cannot fly at all (a {@code CREATIVE_FLIGHT} modifier that takes it to 0, so Minecraft
 * stops the flight itself) and fall slowly; the Flight spell ends. Creative players are left alone.
 */
public final class Grounding {

    /** About once in this many seconds, for each boss that sees a flyer near it. */
    public static final int ONE_IN = 8;
    public static final double RANGE = 32.0D;
    /** How long the flight stays cut (ticks). */
    public static final int TICKS = 100;
    public static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "grounded");
    /** Until when (game time) a player is held down (their persistent data). */
    private static final String UNTIL = "OtherSideGroundedUntil";
    private static final DustParticleOptions CHAIN = new DustParticleOptions(new Vector3f(0.55F, 0.1F, 0.15F), 1.2F);

    private Grounding() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Grounding::onPlayerTick);
    }

    public static boolean isGrounded(Player player) {
        return player.getPersistentData().getLong(UNTIL) > player.level().getGameTime() || noFlight(player);
    }

    /**
     * 1.72.0: nobody flies on the Fountain Island, whatever would fly them (wings, an elytra, the Flight spell, a flying shape,
     * the Energy Form), but in creative (or as a spectator).
     */
    public static boolean noFlight(Player player) {
        return com.marco.otherside.world.FountainPlaza.inPlaza(player.level()) && !player.getAbilities().instabuild && !player.isSpectator();
    }

    /** Whether {@code player} is flying now, by anything. */
    public static boolean inFlight(Player player) {
        return !player.getAbilities().instabuild && !player.isSpectator() && (player.getAbilities().flying || player.isFallFlying());
    }

    /** {@code boss} cuts {@code player}'s flight: they cannot fly for {@link #TICKS} ticks. */
    public static void ground(ServerPlayer player, LivingEntity boss) {
        ServerLevel world = player.serverLevel();
        player.getPersistentData().putLong(UNTIL, world.getGameTime() + TICKS);
        hold(player, true);
        UtilitySpells.stopFlight(player, "message.otherside.flight.grounded");
        Accessories.setGliding(player, false);
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, TICKS, 0, false, true));
        // a dark chain from the boss to the flyer
        Vec3 from = boss.getEyePosition();
        Vec3 to = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        double length = from.distanceTo(to);
        Vec3 dir = to.subtract(from).normalize();
        for (double d = 0.0D; d < length; d += 0.4D) {
            Vec3 p = from.add(dir.scale(d));
            world.sendParticles(CHAIN, p.x, p.y, p.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
        }
        world.sendParticles(ParticleTypes.SMOKE, to.x, to.y, to.z, 20, 0.4D, 0.5D, 0.4D, 0.02D);
        world.playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.0F, 0.6F);
        world.playSound(null, boss.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.7F);
        player.displayClientMessage(Component.translatable("message.otherside.grounded", boss.getDisplayName()).withStyle(ChatFormatting.RED), true);
    }

    /** Puts on (or takes off) what keeps the player from flying. */
    private static void hold(Player player, boolean on) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return;
        }
        boolean has = flight.hasModifier(MODIFIER);
        if (on && !has) {
            flight.addTransientModifier(new AttributeModifier(MODIFIER, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!on && has) {
            flight.removeModifier(MODIFIER);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** Every tick: the hold kept on (or let go once its time is up) and, once a second, the bosses near a flyer may cut its flight. */
    public static void tick(ServerPlayer player) {
        boolean grounded = isGrounded(player);
        hold(player, grounded); // again after a respawn or a login: the modifier does not survive them
        if (grounded) {
            if (player.isFallFlying()) {
                player.stopFallFlying();
            }
            if (noFlight(player)) {
                // on the Fountain Island: the Flight spell ends, the wings' glide stops, a flying shape cannot fly
                if (Magic.of(player).spellFlight()) {
                    UtilitySpells.stopFlight(player, "message.otherside.flight.no_flight_here");
                }
                Accessories.setGliding(player, false);
                if (player.getAbilities().mayfly || player.getAbilities().flying) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
            return;
        }
        if (player.tickCount % 20 != 0 || !inFlight(player)) {
            return;
        }
        for (LivingEntity boss : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                e -> e.isAlive() && MagicPower.isBoss(e) && e.distanceToSqr(player) <= RANGE * RANGE && e.hasLineOfSight(player))) {
            if (boss.getRandom().nextInt(ONE_IN) == 0) {
                ground(player, boss);
                return;
            }
        }
    }
}
