package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.item.BatWingsItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Bat Wings on the client:
 * <ul>
 *   <li>Glide: pressing sprint in the air (flying or falling) opens the wings into an elytra glide; pressing it again
 *       folds them out of it. The server confirms it and keeps the elytra flag on.</li>
 *   <li>Glide speed: the beat that opens the glide throws the player forward and the wings keep beating, so the glide
 *       speeds up along the look ({@link Accessories#glideBoost}, {@link Accessories#glideThrust}).</li>
 *   <li>Animation of every player wearing them: folded on the ground, flapping while flying or falling, spread wide
 *       while gliding; the veins glow with each beat and brighter the faster the glide.</li>
 *   <li>Effects: crimson dust fading to black shaken off at each beat, a trail from both wing tips while gliding, a
 *       burst when the glide opens and when the player takes off.</li>
 * </ul>
 */
public final class BatWingsClient {

    private static final Map<Integer, WingState> STATES = new HashMap<>();
    private static boolean sprintWasDown;

    private BatWingsClient() {
    }

    /** Dark crimson fading to black: the dust of the wings. */
    private static final DustColorTransitionOptions CRIMSON = new DustColorTransitionOptions(
            new Vector3f(0.62F, 0.04F, 0.09F), new Vector3f(0.08F, 0.0F, 0.02F), 1.0F);
    /** The same dust, finer, for the trail of a glide (it is left hanging where the camera flies past). */
    private static final DustColorTransitionOptions CRIMSON_TRAIL = new DustColorTransitionOptions(
            new Vector3f(0.62F, 0.04F, 0.09F), new Vector3f(0.08F, 0.0F, 0.02F), 0.55F);

    /**
     * Smoothed pose of one player's wings: spread (0 folded .. 1 open), glide (0 flapping .. 1 held wide), wingbeat
     * phase (in beats: the fraction is the point in the beat), flap amplitude, bank into turns (radians, + turning
     * right) and the glow of the veins (0 .. 1).
     */
    public static final class WingState {
        float spread, spreadO, glide, glideO, phase, phaseO, glow, glowO, amp, ampO, bank, bankO;
        float lastYaw;
        boolean wasGliding, wasFlying;

        public float spread(float partialTick) {
            return Mth.lerp(partialTick, this.spreadO, this.spread);
        }

        public float glide(float partialTick) {
            return Mth.lerp(partialTick, this.glideO, this.glide);
        }

        public float phase(float partialTick) {
            return Mth.lerp(partialTick, this.phaseO, this.phase);
        }

        public float glow(float partialTick) {
            return Mth.lerp(partialTick, this.glowO, this.glow);
        }

        public float amplitude(float partialTick) {
            return Mth.lerp(partialTick, this.ampO, this.amp);
        }

        public float bank(float partialTick) {
            return Mth.lerp(partialTick, this.bankO, this.bank);
        }
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        BatWingsItem.glideKeyName = () -> Minecraft.getInstance().options.keySprint.getTranslatedKeyMessage();
    }

    public static WingState state(Player player) {
        return STATES.computeIfAbsent(player.getId(), id -> new WingState());
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            STATES.clear();
            return;
        }
        boolean wings = Accessories.hasWings(player) && !player.isSpectator(); // (the Seraph Wing glides the same way)
        boolean sprint = mc.options.keySprint.isDown();
        if (wings && sprint && !sprintWasDown && mc.screen == null) {
            toggleGlide(player);
        }
        sprintWasDown = sprint;
        if (Accessories.isGliding(player) && (!wings || player.onGround() || player.isInWater())) {
            Accessories.setGliding(player, false); // landed: the server ends it too
        }
        if (Accessories.isGliding(player) && player.isFallFlying() && !com.marco.otherside.accessory.SeraphWing.worn(player)) {
            Accessories.glideThrust(player); // (1.77.0: the Seraph Wing's speed is set by the flyer, SeraphFlight)
        }

        // Animate the wings of everyone in view
        STATES.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof Player p) || !Accessories.hasBatWings(p));
        for (Player other : mc.level.players()) {
            if (Accessories.hasBatWings(other)) {
                animate(other, state(other));
            }
        }
    }

    /** The glide key: opens the wings into a glide (with the beat that throws the player forward) or folds them out of it. */
    public static void toggleGlide(LocalPlayer player) {
        if (Accessories.isGliding(player)) {
            Accessories.setGliding(player, false);
            PacketDistributor.sendToServer(new AccessoryPayloads.Glide(false));
        } else if (!player.onGround() && !player.isInWater() && !player.isPassenger()) {
            Accessories.setGliding(player, true); // predicted here, confirmed by the server
            PacketDistributor.sendToServer(new AccessoryPayloads.Glide(true));
            if (Accessories.isGliding(player)) {
                Accessories.glideBoost(player);
            }
        }
    }

    private static void animate(Player player, WingState s) {
        s.spreadO = s.spread;
        s.glideO = s.glide;
        s.phaseO = s.phase;
        s.glowO = s.glow;
        s.ampO = s.amp;
        s.bankO = s.bank;
        boolean airborne = !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.onClimbable();
        boolean gliding = player.isFallFlying();
        // Movement from the position itself (also right for other players, whose motion is not sent every tick)
        double vx = player.getX() - player.xo;
        double vy = player.getY() - player.yo;
        double vz = player.getZ() - player.zo;
        double horizontal = Math.sqrt(vx * vx + vz * vz);
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        // Only the local player's abilities are known: anyone else airborne and not dropping fast is taken as flying
        boolean flying = player.getAbilities().flying || player != Minecraft.getInstance().player && airborne && vy > -0.3D;
        s.spread += ((airborne || gliding ? 1.0F : 0.0F) - s.spread) * 0.3F;
        s.glide += ((gliding ? 1.0F : 0.0F) - s.glide) * 0.25F;
        int beat = Mth.floor(s.phase);
        float glow = 0.0F;
        float amp = 0.0F;
        if (airborne && !gliding) {
            if (flying) {
                // Hovering: big, steady beats; climbing beats faster, fast flight beats quicker and shallower
                float climb = (float) Mth.clamp(vy * 2.0D, -0.3D, 0.4D);
                s.phase += 0.085F + climb * 0.06F + (float) Math.min(horizontal, 0.6D) * 0.05F;
                amp = horizontal > 0.25D ? 0.75F : 1.0F;
            } else {
                s.phase += 0.06F; // falling: half open, fluttering
                amp = 0.55F;
            }
            float t = s.phase - Mth.floor(s.phase);
            glow = 0.3F + (t < 0.42F ? 0.4F * Mth.sin(Mth.PI * t / 0.42F) : 0.0F); // each downstroke lights the veins
        } else if (gliding) {
            s.phase += 0.02F + (float) speed * 0.015F;
            glow = 0.45F + 0.55F * (float) Math.min(1.0D, speed / Accessories.GLIDE_TOP_SPEED);
        }
        s.amp += (amp - s.amp) * 0.2F;
        s.glow += (glow - s.glow) * 0.25F;
        // Banking: how fast the body turns, while gliding (turning right dips the right wing)
        float turn = Mth.wrapDegrees(player.yBodyRot - s.lastYaw);
        s.lastYaw = player.yBodyRot;
        float bank = gliding ? Mth.clamp(turn * 0.04F, -0.45F, 0.45F) : 0.0F;
        s.bank += (bank - s.bank) * 0.2F;

        Level level = player.level();
        RandomSource random = level.getRandom();
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.yBodyRot);
        Vec3 left = new Vec3(forward.z, 0.0D, -forward.x);
        if (gliding && !s.wasGliding) {
            // The glide opens: a ring of dust thrown off the wings and a puff of smoke behind
            Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
            for (int i = 0; i < 20; i++) {
                double a = Mth.TWO_PI * i / 20.0D;
                Vec3 out = left.scale(Math.cos(a)).add(0.0D, Math.sin(a), 0.0D);
                level.addParticle(CRIMSON, center.x + out.x * 0.8D, center.y + out.y * 0.8D, center.z + out.z * 0.8D,
                        out.x * 0.25D, out.y * 0.25D, out.z * 0.25D);
            }
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, center.x - forward.x * 0.6D, center.y, center.z - forward.z * 0.6D,
                        (random.nextDouble() - 0.5D) * 0.1D, 0.02D, (random.nextDouble() - 0.5D) * 0.1D);
            }
        }
        if (flying && !s.wasFlying && airborne) {
            // Take-off: the first beat blows dust down
            for (int i = 0; i < 14; i++) {
                level.addParticle(CRIMSON, player.getX() + (random.nextDouble() - 0.5D) * 1.6D, player.getY() + 0.2D,
                        player.getZ() + (random.nextDouble() - 0.5D) * 1.6D, 0.0D, -0.05D, 0.0D);
            }
            level.addParticle(ParticleTypes.POOF, player.getX(), player.getY(), player.getZ(), 0.0D, 0.0D, 0.0D);
        }
        s.wasGliding = gliding;
        s.wasFlying = flying;

        if (gliding) {
            // A trail from both wing tips, denser the faster the glide
            if (random.nextDouble() < 0.4D + speed * 0.4D) {
                Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 tip = center.add(left.scale(1.35D * side));
                    level.addParticle(CRIMSON_TRAIL, tip.x + (random.nextDouble() - 0.5D) * 0.2D, tip.y + (random.nextDouble() - 0.5D) * 0.2D,
                            tip.z + (random.nextDouble() - 0.5D) * 0.2D, 0.0D, 0.0D, 0.0D);
                }
            }
        } else if (airborne && Mth.floor(s.phase) != beat) {
            // A beat: dust shaken off below each wing, now and then a flake of ash
            double y = player.getY() + player.getBbHeight() * 0.65D;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 under = new Vec3(player.getX(), y, player.getZ()).add(left.scale(0.9D * side)).subtract(forward.scale(0.3D));
                for (int i = 0; i < 3; i++) {
                    level.addParticle(CRIMSON, under.x + (random.nextDouble() - 0.5D) * 0.5D, under.y + (random.nextDouble() - 0.5D) * 0.3D,
                            under.z + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, -0.06D, 0.0D);
                }
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.ASH, under.x, under.y, under.z, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }
}
