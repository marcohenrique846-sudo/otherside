package com.marco.otherside.client.accessory;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.item.BatWingsItem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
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
 *   <li>Effects (redone in 1.102.0): each downstroke throws a ring of air down from the wings, with embers off the tips; a glide
 *       draws two ribbons of light from the longest fingers, crimson turning violet, the longer the faster; opening it breaks
 *       a double ring round the player, and taking off raises dust round the feet.</li>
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
    /** What the Vesperite in them adds. */
    private static final DustColorTransitionOptions VIOLET = new DustColorTransitionOptions(
            new Vector3f(0.60F, 0.26F, 1.0F), new Vector3f(0.20F, 0.02F, 0.16F), 0.8F);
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
        /** Where each longest finger's tip has just been (the newest last), with the time. */
        final List<ArrayDeque<Point>> trails = List.of(new ArrayDeque<>(), new ArrayDeque<>());

        public void trail(int side, Vec3 at, float time) {
            ArrayDeque<Point> trail = this.trails.get(side > 0 ? 0 : 1);
            Point last = trail.peekLast();
            if (last == null || time - last.time >= 0.5F && at.distanceToSqr(last.at) > 0.003D) {
                if (last != null && (at.distanceToSqr(last.at) > 64.0D || time < last.time)) {
                    trail.clear();
                }
                trail.addLast(new Point(at, time));
                if (trail.size() > 60) {
                    trail.removeFirst();
                }
            }
        }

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

    private record Point(Vec3 at, float time) {
    }

    /** Ticks a point of the ribbons lasts. */
    private static final float RIBBON = 15.0F;

    public static void renderTrails(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || STATES.isEmpty() || mc.level == null) {
            return;
        }
        float now = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = null;
        for (WingState state : STATES.values()) {
            for (ArrayDeque<Point> trail : state.trails) {
                while (!trail.isEmpty() && (now - trail.peekFirst().time > RIBBON || now < trail.peekFirst().time - 5.0F)) {
                    trail.removeFirst();
                }
                Point last = null;
                Vec3 lastSide = null;
                for (Point point : trail) {
                    if (last != null) {
                        Vec3 along = point.at.subtract(last.at);
                        Vec3 side = along.cross(point.at.subtract(eye));
                        side = side.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : side.normalize();
                        if (lastSide == null) {
                            lastSide = side;
                        }
                        out = out == null ? buffers.getBuffer(RenderType.lightning()) : out;
                        ribbon(out, last, point, lastSide, side, now, eye, 0.065F, 0.2F);
                        ribbon(out, last, point, lastSide, side, now, eye, 0.018F, 0.6F);
                        lastSide = side;
                    }
                    last = point;
                }
            }
        }
        if (out != null) {
            buffers.endBatch(RenderType.lightning());
        }
    }

    /** A length of ribbon seen from either side: broad and dim, or narrow and bright; it thins, cools to violet and fades with age. */
    private static void ribbon(VertexConsumer out, Point a, Point b, Vec3 sideA, Vec3 sideB, float now, Vec3 eye, float width, float bright) {
        float ka = 1.0F - Mth.clamp((now - a.time) / RIBBON, 0.0F, 1.0F), kb = 1.0F - Mth.clamp((now - b.time) / RIBBON, 0.0F, 1.0F);
        Vec3 pa = a.at.subtract(eye), pb = b.at.subtract(eye);
        Vec3 wa = sideA.scale(width * (0.25F + 0.75F * ka)), wb = sideB.scale(width * (0.25F + 0.75F * kb));
        Vec3[] corners = {pa.subtract(wa), pa.add(wa), pb.add(wb), pb.subtract(wb)};
        for (int turn = 0; turn < 2; turn++) {
            for (int i = 0; i < 4; i++) {
                int n = turn == 0 ? i : 3 - i;
                float k = n < 2 ? ka : kb;
                Vec3 at = corners[n];
                out.addVertex((float) at.x, (float) at.y, (float) at.z).setColor(Mth.lerp(k, 0.45F, 1.0F), 0.12F + 0.10F * k, Mth.lerp(k, 0.95F, 0.26F), bright * k * k);
            }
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
        boolean own = player == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (gliding && !s.wasGliding) {
            // The glide opens: a ring of dust thrown off the wings and a puff of smoke behind
            Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
            for (int i = 0; i < 44; i++) {
                double a = Mth.TWO_PI * i / 22.0D;
                Vec3 out = left.scale(Math.cos(a)).add(0.0D, Math.sin(a), 0.0D);
                double far = i < 22 ? 0.8D : 1.5D;
                level.addParticle(i < 22 ? CRIMSON : VIOLET, center.x + out.x * far - forward.x * (far - 0.8D), center.y + out.y * far, center.z + out.z * far - forward.z * (far - 0.8D),
                        out.x * 0.25D, out.y * 0.25D, out.z * 0.25D);
            }
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, center.x - forward.x * 0.6D, center.y, center.z - forward.z * 0.6D,
                        (random.nextDouble() - 0.5D) * 0.1D, 0.02D, (random.nextDouble() - 0.5D) * 0.1D);
            }
        }
        if (flying && !s.wasFlying && airborne) {
            // Take-off: the first beat blows dust down
            for (int i = 0; i < 24; i++) {
                double a = Mth.TWO_PI * i / 24.0D;
                level.addParticle(i % 2 == 0 ? CRIMSON : VIOLET, player.getX() + Math.cos(a) * 0.7D, player.getY() + 0.15D, player.getZ() + Math.sin(a) * 0.7D, 0.0D, 0.0D, 0.0D);
                if (i % 3 == 0) {
                    level.addParticle(ParticleTypes.POOF, player.getX(), player.getY() + 0.05D, player.getZ(), Math.cos(a) * 0.14D, 0.01D, Math.sin(a) * 0.14D);
                }
            }
        }
        s.wasGliding = gliding;
        s.wasFlying = flying;

        if (gliding) {
            // A trail from both wing tips, denser the faster the glide
            if (own ? random.nextDouble() < 0.4D + speed * 0.4D : random.nextInt(4) == 0) { // (from within one does not see the ribbons)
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
                for (int i = 0; i < 9; i++) {
                    // a ring of air pressed down under each wing
                    double a = Mth.TWO_PI * i / 9.0D;
                    level.addParticle(i % 3 == 0 ? VIOLET : CRIMSON, under.x + Math.cos(a) * 0.45D, under.y - 0.25D, under.z + Math.sin(a) * 0.45D, 0.0D, -0.06D, 0.0D);
                }
                if (random.nextInt(2) == 0) {
                    Vec3 ember = under.add(left.scale(0.45D * side));
                    level.addParticle(ParticleTypes.SMALL_FLAME, ember.x, ember.y - 0.1D, ember.z, left.x * 0.03D * side, -0.03D, left.z * 0.03D * side);
                }
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.ASH, under.x, under.y, under.z, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }
}
