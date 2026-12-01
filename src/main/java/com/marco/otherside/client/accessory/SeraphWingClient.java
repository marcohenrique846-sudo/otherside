package com.marco.otherside.client.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.SeraphWing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Seraph Wing on the client (1.58.0), after the reference video's "overpowered elytra":
 * <ul>
 *   <li>The worn wings' pose ({@link WingState}, drawn by {@link com.marco.otherside.client.renderer.SeraphWingLayer}):
 *       folded along the back on the ground, beating in the air, held wide in a glide; swept back like a dart in the dash;
 *       rising for the crown, then thrown wide and huge.</li>
 *   <li>Ribbons of light trailing from both wing tips while gliding or flying fast (white at the tip, cyan, then violet as
 *       they fade), and violet sparks shaken off.</li>
 *   <li>Magic circles: one opening behind the player as they dash, one on the ground under them as the crown gathers.</li>
 *   <li>The crown: a ring of violet crystals bursting out along the ground, gold lightning running between their tips, a
 *       shockwave ring and a golden halo over the player.</li>
 *   <li>For the one dashing: speed lines rushing in from the edges of the screen.</li>
 *   <li>A small HUD under the crosshair with both powers recharging.</li>
 * </ul>
 * 1.62.0, more of the video: the trails now leave from the feather tips themselves (the layer reports where they are each
 * frame), three from each wing; two spirals of light wind round the flight path; glowing feathers are shed and drift down;
 * stars twinkle on the feathers; the glide opens with a sonic ring and a burst of feathers, a landing puffs feathers out,
 * and blue lightning crackles between the wing tips in the dash. 1.75.0, with the new armoured wing: its light is the
 * angel's, white and gold where it was violet and cyan.
 */
public final class SeraphWingClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing");
    private static final int TRAIL = 16;
    /** Trails per wing: the outermost tip, a middle outer feather, the last inner feather; their widths. */
    private static final int MARKS = 3;
    private static final float[] TRAIL_WIDTH = {1.0F, 0.6F, 0.45F};
    private static final int HELIX = 24;
    private static final int MAX_SHARDS = 400;
    private static final int CIRCLE_LIFE = 22;
    private static final int CROWN_LIFE = 46;
    private static final int SHARDS = 44;
    private static final DustColorTransitionOptions SPARK = new DustColorTransitionOptions(
            new Vector3f(1.0F, 0.76F, 0.26F), new Vector3f(1.0F, 0.97F, 0.85F), 0.7F);

    private static final Map<Integer, WingState> STATES = new HashMap<>();
    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static final List<Crown> CROWNS = new ArrayList<>();
    private static final List<Shard> FEATHERS = new ArrayList<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final List<Twinkle> TWINKLES = new ArrayList<>();
    /** Counts drawn frames, so a mark taken this frame is known to be live. */
    private static int frame;
    /** The local player's own recharges (game time when ready) and speed lines left (ticks). */
    private static long dashReady;
    private static long crownReady;
    private static int speedLines;
    private static int ticks;

    private SeraphWingClient() {
    }

    /**
     * Smoothed pose of one player's worn wing: spread (0 folded .. 1 open), glide (0 .. 1 held wide), wingbeat phase,
     * ticks into a dash and into the crown (-1: none), and the trails of both wing tips (newest first).
     */
    public static final class WingState {
        float spread, spreadO, glide, glideO, phase, phaseO;
        int dashT = -1;
        int crownT = -1;
        boolean wasGliding;
        /** Ticks spent in the air (for the landing puff). */
        int airTicks;
        /** Trail {@code side * MARKS + k} (newest first), and the flight path for the spirals. */
        final ArrayDeque<Vec3>[] trail = newTrails();
        final ArrayDeque<Vec3> path = new ArrayDeque<>();
        /** The feather tips and the core as last drawn (world), the frame and tick they were taken, and the player then. */
        Vec3[] marks;
        int markFrame = -1;
        int markTick = -1000;
        Vec3 markPos;

        @SuppressWarnings("unchecked")
        private static ArrayDeque<Vec3>[] newTrails() {
            ArrayDeque<Vec3>[] t = new ArrayDeque[2 * MARKS];
            for (int i = 0; i < t.length; i++) {
                t[i] = new ArrayDeque<>();
            }
            return t;
        }

        /** The marks carried along with the player since they were taken (null if not drawn lately). */
        Vec3[] marksNow(Player player) {
            if (this.marks == null || ticks - this.markTick > 3) {
                return null;
            }
            Vec3 shift = player.position().subtract(this.markPos);
            Vec3[] out = new Vec3[this.marks.length];
            for (int i = 0; i < out.length; i++) {
                out[i] = this.marks[i].add(shift);
            }
            return out;
        }

        /** The pose at {@code partialTick}: {up, sweep, foreBend, scale, glow, fold, beat (radians), beat's strength, glide}. */
        public float[] pose(float partialTick) {
            float spread = Mth.lerp(partialTick, this.spreadO, this.spread);
            float glide = Mth.lerp(partialTick, this.glideO, this.glide);
            float phase = Mth.lerp(partialTick, this.phaseO, this.phase) * Mth.TWO_PI;
            // folded (hanging low behind the shoulders, the tips tucked in), beating open, held wide in the glide; the tips
            // trail the arms
            float up = Mth.lerp(spread, -0.55F + 0.04F * Mth.sin(phase), 0.3F + 0.42F * Mth.sin(phase));
            float sweep = Mth.lerp(spread, 0.3F, 0.2F);
            float fore = Mth.lerp(spread, 0.55F, 0.25F * Mth.sin(phase - 0.9F));
            up = Mth.lerp(glide, up, 0.1F + 0.05F * Mth.sin(phase));
            sweep = Mth.lerp(glide, sweep, 0.45F);
            fore = Mth.lerp(glide, fore, -0.05F + 0.06F * Mth.sin(phase - 0.6F));
            float scale = 1.0F;
            float glow = 0.18F + 0.06F * Mth.sin(phase * 0.5F) + 0.2F * glide;
            if (this.dashT >= 0) {
                // the dash: swept back hard at once (no easing into it), easing back out
                float t = this.dashT + partialTick;
                float k = t < 2.0F ? (t / 2.0F) * (t / 2.0F) : (float) Math.exp(-(t - 2.0F) / 5.0F);
                sweep += 0.75F * k;
                up -= 0.2F * k;
                fore += 0.45F * k;
                glow += 0.5F * k;
            }
            if (this.crownT >= 0) {
                float t = this.crownT + partialTick;
                float w = SeraphWing.CROWN_WINDUP;
                if (t < w) {
                    // anticipation: the wings rise and gather back
                    float k = ease(t / w);
                    up = Mth.lerp(k, up, 1.25F);
                    sweep = Mth.lerp(k, sweep, 0.55F);
                    fore = Mth.lerp(k, fore, 0.7F);
                    glow += 0.3F * k;
                } else {
                    // thrown wide and huge, overshooting, then settling back to life size
                    float d = t - w;
                    float hit = Math.min(1.0F, d / 2.5F);
                    float settle = (float) Math.exp(-d / 12.0F);
                    up = Mth.lerp(settle, up, -0.25F + 0.15F * Mth.cos(d * 0.4F) * settle);
                    sweep = Mth.lerp(settle, sweep, -0.3F);
                    fore = Mth.lerp(settle, fore, -0.35F);
                    scale = 1.0F + 1.1F * hit * hit * settle;
                    glow += 0.7F * settle;
                }
            }
            // furled on the ground; any power flings it open
            float fold = 1.0F - ease(Math.max(spread, glide));
            if (this.dashT >= 0 || this.crownT >= 0) {
                fold = 0.0F;
            }
            float beating = spread * (1.0F - 0.75F * glide) * (this.dashT >= 0 || this.crownT >= 0 ? 0.2F : 1.0F);
            return new float[]{up, sweep, fore, scale, Math.min(0.9F, glow), fold, phase, beating, glide};
        }
    }

    private record Circle(Vec3 at, Vec3 normal, float radius, int start, int life, boolean gold) {
    }

    private record Crown(Vec3 at, int start, long seed) {
    }

    /** A glowing feather shed from the wing: drifts, slows, sways down and fades. */
    private static final class Shard {
        Vec3 p;
        Vec3 v;
        final int born;
        final int life;
        final float size;
        final float sway;

        Shard(Vec3 p, Vec3 v, int life, float size, float sway) {
            this.p = p;
            this.v = v;
            this.born = ticks;
            this.life = life;
            this.size = size;
            this.sway = sway;
        }
    }

    /** A ring of air thrown out (the glide opening, a landing): grows from {@code from} to {@code to} and fades. */
    private record Wave(Vec3 at, Vec3 normal, int start, int life, float from, float to, float[] color) {
    }

    /** A four-pointed star on a feather, a flash that shrinks away. */
    private record Twinkle(Vec3 at, int start, float size) {
    }

    public static void init() {
        SeraphWing.client = fx -> Minecraft.getInstance().execute(() -> onFx(fx));
    }

    public static WingState state(Player player) {
        return STATES.computeIfAbsent(player.getId(), id -> new WingState());
    }

    /**
     * 1.62.0: the layer drew the wing; {@code marks} are its feather tips and core relative to the camera. Kept only if
     * they really sit on this player (not the inventory preview, nor a shader pack's shadow pass).
     */
    public static void recordMarks(Player player, Vec3[] marks, float partialTick) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 here = player.getPosition(partialTick);
        Vec3 core = marks[6].add(camera);
        if (core.distanceToSqr(here.add(0.0D, player.getBbHeight() * 0.5D, 0.0D)) > 4.0D) {
            return;
        }
        WingState s = state(player);
        Vec3[] world = new Vec3[marks.length];
        for (int i = 0; i < marks.length; i++) {
            world[i] = marks[i].add(camera);
        }
        s.marks = world;
        s.markFrame = frame;
        s.markTick = ticks;
        s.markPos = here;
    }

    /** The back-accessory key with the wing worn: a dash while gliding, the crown otherwise (the server confirms). */
    public static void onBackKey(LocalPlayer player) {
        long now = player.level().getGameTime();
        boolean creative = player.getAbilities().instabuild;
        if (player.isFallFlying()) {
            if (now < dashReady && !creative) {
                return;
            }
            dashReady = now + SeraphWing.DASH_COOLDOWN;
            player.setDeltaMovement(player.getLookAngle().scale(SeraphWing.DASH_SPEED)); // the owner moves the player
            speedLines = 14;
        } else {
            if (now < crownReady && !creative) {
                return;
            }
            crownReady = now + SeraphWing.CROWN_COOLDOWN;
        }
        PacketDistributor.sendToServer(new SeraphWing.Use());
    }

    /** Development aid (the demo): shows a power as the server would tell it. */
    public static void demoFx(SeraphWing.Fx fx) {
        onFx(fx);
    }

    private static void onFx(SeraphWing.Fx fx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(fx.entity());
        Vec3 at = new Vec3(fx.x(), fx.y(), fx.z());
        Vec3 dir = new Vec3(fx.dx(), fx.dy(), fx.dz());
        Level level = mc.level;
        RandomSource random = level.getRandom();
        switch (fx.kind()) {
            case SeraphWing.DASH -> {
                if (entity instanceof Player p) {
                    state(p).dashT = 0;
                }
                CIRCLES.add(new Circle(at.subtract(dir.scale(1.4D)), dir, 1.9F, ticks, CIRCLE_LIFE, false));
                WAVES.add(new Wave(at.subtract(dir.scale(0.8D)), dir, ticks, 10, 0.6F, 3.4F, new float[]{1.0F, 0.92F, 0.65F}));
                for (int i = 0; i < 26; i++) {
                    Vec3 v = dir.scale(-0.25D - random.nextDouble() * 0.35D).add(spread(random, 0.35D));
                    shed(at.add(spread(random, 0.8D)), v, 26 + random.nextInt(16), 0.16F + random.nextFloat() * 0.1F);
                }
                level.addParticle(ParticleTypes.FLASH, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
                for (int i = 0; i < 24; i++) {
                    Vec3 v = dir.scale(-0.4D - random.nextDouble() * 0.6D).add((random.nextDouble() - 0.5D) * 0.6D,
                            (random.nextDouble() - 0.5D) * 0.6D, (random.nextDouble() - 0.5D) * 0.6D);
                    level.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, v.x, v.y, v.z);
                }
            }
            case SeraphWing.CROWN -> {
                if (entity instanceof Player p) {
                    state(p).crownT = 0;
                }
                CIRCLES.add(new Circle(at.add(0.0D, 0.06D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), 4.0F, ticks,
                        SeraphWing.CROWN_WINDUP + 24, true));
            }
            case SeraphWing.CROWN_BURST -> {
                CROWNS.add(new Crown(at, ticks, random.nextLong()));
                for (int i = 0; i < 46; i++) {
                    double a = random.nextDouble() * Mth.TWO_PI;
                    double sp = 0.2D + random.nextDouble() * 0.45D;
                    shed(at.add(0.0D, 1.2D, 0.0D), new Vec3(Math.cos(a) * sp, 0.25D + random.nextDouble() * 0.4D, Math.sin(a) * sp),
                            40 + random.nextInt(25), 0.2F + random.nextFloat() * 0.14F);
                }
                level.addParticle(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 0.0D, 0.0D, 0.0D);
                for (int i = 0; i < 60; i++) {
                    double a = random.nextDouble() * Mth.TWO_PI;
                    double s = 0.3D + random.nextDouble() * 0.5D;
                    level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : SPARK, at.x, at.y + 0.5D + random.nextDouble(), at.z,
                            Math.cos(a) * s, 0.05D + random.nextDouble() * 0.3D, Math.sin(a) * s);
                }
            }
            default -> {
            }
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            STATES.clear();
            CIRCLES.clear();
            CROWNS.clear();
            FEATHERS.clear();
            WAVES.clear();
            TWINKLES.clear();
            return;
        }
        ticks++;
        if (speedLines > 0) {
            speedLines--;
        }
        CIRCLES.removeIf(c -> ticks - c.start > c.life);
        CROWNS.removeIf(c -> ticks - c.start > CROWN_LIFE);
        WAVES.removeIf(w -> ticks - w.start > w.life);
        TWINKLES.removeIf(t -> ticks - t.start > 8);
        FEATHERS.removeIf(f -> ticks - f.born > f.life);
        for (Shard f : FEATHERS) {
            // slowing quickly, then sinking and swaying like a real feather
            int age = ticks - f.born;
            f.p = f.p.add(f.v).add(Math.sin(age * 0.25D + f.sway) * 0.02D, 0.0D, Math.cos(age * 0.21D + f.sway) * 0.02D);
            f.v = f.v.scale(0.88D).add(0.0D, -0.004D, 0.0D);
        }
        STATES.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof Player p) || !SeraphWing.worn(p));
        for (Player other : mc.level.players()) {
            if (SeraphWing.worn(other) && !other.isInvisible()) {
                animate(other, state(other));
            }
        }
    }

    private static void animate(Player player, WingState s) {
        s.spreadO = s.spread;
        s.glideO = s.glide;
        s.phaseO = s.phase;
        boolean airborne = !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.onClimbable();
        boolean gliding = player.isFallFlying();
        double vx = player.getX() - player.xo;
        double vy = player.getY() - player.yo;
        double vz = player.getZ() - player.zo;
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        s.spread += ((airborne || gliding || s.crownT >= 0 ? 1.0F : 0.0F) - s.spread) * 0.25F;
        s.glide += ((gliding ? 1.0F : 0.0F) - s.glide) * 0.25F;
        s.phase += gliding ? 0.03F : airborne ? 0.1F : 0.015F;
        if (s.dashT >= 0 && ++s.dashT > 16) {
            s.dashT = -1;
        }
        if (s.crownT >= 0 && ++s.crownT > SeraphWing.CROWN_WINDUP + 40) {
            s.crownT = -1;
        }
        Level level = player.level();
        RandomSource random = level.getRandom();
        Vec3 forward = gliding ? player.getLookAngle() : Vec3.directionFromRotation(0.0F, player.yBodyRot);
        Vec3 left = new Vec3(forward.z, 0.0D, -forward.x).normalize();
        Vec3 center = player.position().add(0.0D, player.getBbHeight() * (gliding ? 0.3D : 0.65D), 0.0D).subtract(forward.scale(0.3D));
        // the trails: while gliding or flying fast, from the feather tips as last drawn (not drawn lately, e.g. one's own
        // wing in first person: they shrink away)
        boolean trailing = gliding || airborne && speed > 0.45D || s.dashT >= 0;
        Vec3[] marks = s.marksNow(player);
        for (int i = 0; i < s.trail.length; i++) {
            ArrayDeque<Vec3> trail = s.trail[i];
            if (trailing && marks != null) {
                Vec3 tip = marks[i];
                if (!trail.isEmpty() && trail.peekFirst().distanceToSqr(tip) > 16.0D) {
                    trail.clear(); // a teleport: no streak across the world
                }
                trail.addFirst(tip);
                while (trail.size() > TRAIL) {
                    trail.removeLast();
                }
            } else if (!trail.isEmpty()) {
                trail.removeLast();
            }
        }
        // the flight path, for the spirals round it (gliding only)
        if (gliding && marks != null) {
            Vec3 core = marks[6];
            if (!s.path.isEmpty() && s.path.peekFirst().distanceToSqr(core) > 36.0D) {
                s.path.clear();
            }
            s.path.addFirst(core);
            while (s.path.size() > HELIX) {
                s.path.removeLast();
            }
        } else if (!s.path.isEmpty()) {
            s.path.removeLast();
            if (!s.path.isEmpty()) {
                s.path.removeLast();
            }
        }
        if (gliding && !s.wasGliding) {
            // the glide opens: a ring of golden sparks thrown off the wings, a sonic ring behind and a burst of feathers
            for (int i = 0; i < 24; i++) {
                double a = Mth.TWO_PI * i / 24.0D;
                Vec3 out = left.scale(Math.cos(a)).add(0.0D, Math.sin(a), 0.0D);
                level.addParticle(SPARK, center.x + out.x, center.y + out.y, center.z + out.z, out.x * 0.3D, out.y * 0.3D, out.z * 0.3D);
            }
            WAVES.add(new Wave(center.subtract(forward.scale(0.6D)), forward, ticks, 12, 0.8F, 4.2F, new float[]{1.0F, 0.85F, 0.5F}));
            for (int i = 0; i < 30; i++) {
                Vec3 from = marks != null ? marks[random.nextInt(6)] : center;
                Vec3 out = from.subtract(center).normalize().scale(0.15D + random.nextDouble() * 0.2D).add(spread(random, 0.08D));
                shed(from, out, 30 + random.nextInt(20), 0.15F + random.nextFloat() * 0.12F);
            }
        }
        s.wasGliding = gliding;
        if (airborne || gliding) {
            s.airTicks++;
        } else {
            if (s.airTicks > 20 && player.onGround()) {
                // a landing after a flight: feathers puffed out round the feet and a ring of air along the ground
                Vec3 feet = player.position().add(0.0D, 0.1D, 0.0D);
                WAVES.add(new Wave(feet, new Vec3(0.0D, 1.0D, 0.0D), ticks, 10, 0.4F, 2.6F, new float[]{1.0F, 0.9F, 0.65F}));
                for (int i = 0; i < 16; i++) {
                    double a = Mth.TWO_PI * i / 16.0D + random.nextDouble() * 0.3D;
                    shed(feet.add(0.0D, 0.3D, 0.0D), new Vec3(Math.cos(a) * 0.22D, 0.12D + random.nextDouble() * 0.1D, Math.sin(a) * 0.22D),
                            24 + random.nextInt(14), 0.13F + random.nextFloat() * 0.08F);
                }
            }
            s.airTicks = 0;
        }
        if ((airborne || gliding) && random.nextFloat() < 0.35F) {
            Vec3 tip = center.add(left.scale((random.nextBoolean() ? 1.0D : -1.0D) * (0.4D + random.nextDouble())));
            level.addParticle(SPARK, tip.x, tip.y - 0.2D, tip.z, 0.0D, -0.02D, 0.0D);
        }
        if (marks != null && (airborne || gliding)) {
            // feathers shed now and then, more in the glide; stars twinkling on the feathers
            if (random.nextFloat() < (gliding ? 0.7F : 0.25F)) {
                Vec3 from = marks[random.nextInt(6)];
                shed(from, forward.scale(-0.08D).add(spread(random, 0.05D)), 34 + random.nextInt(20), 0.12F + random.nextFloat() * 0.08F);
            }
            if (random.nextFloat() < 0.5F) {
                Vec3 a = marks[random.nextInt(6)];
                Vec3 b = marks[6];
                TWINKLES.add(new Twinkle(b.add(a.subtract(b).scale(0.35D + random.nextDouble() * 0.65D)), ticks, 0.18F + random.nextFloat() * 0.18F));
            }
        }
    }

    private static Vec3 spread(RandomSource random, double r) {
        return new Vec3((random.nextDouble() - 0.5D) * 2.0D * r, (random.nextDouble() - 0.5D) * 2.0D * r, (random.nextDouble() - 0.5D) * 2.0D * r);
    }

    private static void shed(Vec3 at, Vec3 v, int life, float size) {
        if (FEATHERS.size() < MAX_SHARDS) {
            FEATHERS.add(new Shard(at, v, life, size, (float) (Math.random() * Mth.TWO_PI)));
        }
    }

    // ---------------------------------------------------------------------
    // The world: trails, circles, the crown
    // ---------------------------------------------------------------------

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        try {
            if (mc.level != null && !(STATES.isEmpty() && CIRCLES.isEmpty() && CROWNS.isEmpty() && FEATHERS.isEmpty()
                    && WAVES.isEmpty() && TWINKLES.isEmpty())) {
                renderWorld(mc, event);
            }
        } finally {
            frame++;
        }
    }

    private static void renderWorld(Minecraft mc, RenderLevelStageEvent event) {
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = ticks + partial;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        Vector3f left = event.getCamera().getLeftVector();
        Vector3f up = event.getCamera().getUpVector();
        for (Map.Entry<Integer, WingState> e : STATES.entrySet()) {
            WingState s = e.getValue();
            // a mark taken this frame joins the trail to the feather exactly where it is drawn
            boolean live = s.markFrame == frame && s.marks != null;
            for (int i = 0; i < s.trail.length; i++) {
                ribbon(m, glow, camera, s.trail[i], live ? s.marks[i] : null, TRAIL_WIDTH[i % MARKS]);
            }
            helix(m, glow, camera, s, now);
            if (s.dashT >= 0 && live) {
                arcs(m, glow, s, e.getKey());
            }
        }
        for (Shard f : FEATHERS) {
            feather(m, glow, camera, f, now);
        }
        for (Twinkle t : TWINKLES) {
            twinkle(m, glow, t, now, left, up);
        }
        for (Wave w : WAVES) {
            wave(m, glow, w, now);
        }
        for (Circle c : CIRCLES) {
            circle(m, glow, c, now);
        }
        for (Crown c : CROWNS) {
            crown(m, glow, c, now);
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /**
     * A ribbon of light along {@code trail} (from {@code head}, the feather where it is drawn this frame, if given),
     * facing the camera: thin and white at the tip, wide and violet as it fades; {@code scale} its width.
     */
    private static void ribbon(Matrix4f m, VertexConsumer b, Vec3 camera, ArrayDeque<Vec3> trail, Vec3 head, float scale) {
        if (trail.size() < 2) {
            return;
        }
        List<Vec3> points = new ArrayList<>(trail.size() + 1);
        if (head != null) {
            points.add(head);
        }
        points.addAll(trail);
        Vec3[] p = points.toArray(new Vec3[0]);
        int n = p.length;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n - 1; i++) {
                float f0 = i / (float) (TRAIL - 1);
                float f1 = (i + 1) / (float) (TRAIL - 1);
                float w0 = (pass == 0 ? 0.15F : 0.045F) * scale * (1.0F - Math.min(1.0F, f0) * 0.7F);
                float w1 = (pass == 0 ? 0.15F : 0.045F) * scale * (1.0F - Math.min(1.0F, f1) * 0.7F);
                Vec3 along = p[i + 1].subtract(p[i]);
                if (along.lengthSqr() < 1.0E-6D) {
                    continue;
                }
                Vec3 side = along.cross(p[i].subtract(camera));
                if (side.lengthSqr() < 1.0E-8D) {
                    continue;
                }
                side = side.normalize();
                // faded out where it passes close to the camera (behind a fast glide it rushes past the lens)
                float a0 = Math.max(0.0F, 1.0F - f0) * (pass == 0 ? 0.45F : 0.9F) * near(p[i], camera);
                float a1 = Math.max(0.0F, 1.0F - f1) * (pass == 0 ? 0.45F : 0.9F) * near(p[i + 1], camera);
                float[] c0 = pass == 0 ? trailColor(Math.min(1.0F, f0)) : new float[]{1.0F, 1.0F, 1.0F};
                float[] c1 = pass == 0 ? trailColor(Math.min(1.0F, f1)) : new float[]{1.0F, 1.0F, 1.0F};
                quad(m, b, p[i].add(side.scale(w0)), p[i + 1].add(side.scale(w1)), p[i + 1].subtract(side.scale(w1)), p[i].subtract(side.scale(w0)),
                        c0, a0, c1, a1);
            }
        }
    }

    /** Two spirals of light winding round the flight path while gliding, turning as they go and widening behind. */
    private static void helix(Matrix4f m, VertexConsumer b, Vec3 camera, WingState s, float now) {
        if (s.path.size() < 3) {
            return;
        }
        Vec3[] p = s.path.toArray(new Vec3[0]);
        for (int k = 0; k < 2; k++) {
            ArrayDeque<Vec3> strand = new ArrayDeque<>();
            for (int i = 0; i < p.length; i++) {
                Vec3 along = i + 1 < p.length ? p[i].subtract(p[i + 1]) : p[i - 1].subtract(p[i]);
                if (along.lengthSqr() < 1.0E-6D) {
                    along = new Vec3(0.0D, 0.0D, 1.0D);
                }
                along = along.normalize();
                Vec3 n1 = Math.abs(along.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : along.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
                Vec3 n2 = along.cross(n1).normalize();
                double ang = now * 0.45D - i * 0.6D + k * Math.PI;
                double r = 0.7D + i * 0.045D;
                strand.addLast(p[i].add(n1.scale(Math.cos(ang) * r)).add(n2.scale(Math.sin(ang) * r)));
            }
            ribbon(m, b, camera, strand, null, 0.35F);
        }
    }

    /** Blue lightning crackling between the two wing tips and the core during the dash, redrawn every other tick. */
    private static void arcs(Matrix4f m, VertexConsumer b, WingState s, int id) {
        RandomSource random = RandomSource.create(ticks / 2 * 31L + id);
        float a = 0.9F * Mth.clamp(1.0F - s.dashT / 16.0F, 0.0F, 1.0F);
        Vec3 core = s.marks[6];
        for (Vec3[] pair : new Vec3[][]{{s.marks[0], core}, {core, s.marks[3]}, {s.marks[1], s.marks[2]}, {s.marks[4], s.marks[5]}}) {
            Vec3 prev = pair[0];
            for (int k = 1; k <= 5; k++) {
                Vec3 next = k == 5 ? pair[1] : pair[0].add(pair[1].subtract(pair[0]).scale(k / 5.0D)).add(spread(random, 0.18D));
                line(m, b, prev, next, new Vec3(0.0D, 1.0D, 0.0D), 0.035F, new float[]{0.55F, 0.85F, 1.0F}, a);
                line(m, b, prev, next, new Vec3(1.0D, 0.0D, 0.0D), 0.015F, new float[]{1.0F, 1.0F, 1.0F}, a);
                prev = next;
            }
        }
    }

    /** A shed feather: a long glowing diamond along its drift, white at the heart and violet at the edge. */
    private static void feather(Matrix4f m, VertexConsumer b, Vec3 camera, Shard f, float now) {
        float age = now - f.born;
        float fade = Mth.clamp((f.life - age) / 10.0F, 0.0F, 1.0F) * Mth.clamp(age / 2.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        Vec3 dir = f.v.lengthSqr() > 1.0E-4D ? f.v.normalize()
                : new Vec3(Math.sin(age * 0.2D + f.sway), -0.4D, Math.cos(age * 0.2D + f.sway)).normalize();
        Vec3 side = dir.cross(f.p.subtract(camera));
        if (side.lengthSqr() < 1.0E-8D) {
            return;
        }
        side = side.normalize().scale(f.size * 0.32F);
        Vec3 head = f.p.add(dir.scale(f.size));
        Vec3 tail = f.p.subtract(dir.scale(f.size * 1.4F));
        float[] edge = {1.0F, 0.72F, 0.24F};
        float[] heart = {1.0F, 0.98F, 0.9F};
        tri(m, b, head, f.p.add(side), f.p.subtract(side), heart, 0.9F * fade, edge, 0.5F * fade, edge, 0.5F * fade);
        tri(m, b, tail, f.p.subtract(side), f.p.add(side), edge, 0.2F * fade, edge, 0.5F * fade, edge, 0.5F * fade);
    }

    /** A four-pointed star facing the camera, flashing and shrinking. */
    private static void twinkle(Matrix4f m, VertexConsumer b, Twinkle t, float now, Vector3f left, Vector3f up) {
        float age = now - t.start;
        float k = age < 2.0F ? age / 2.0F : Math.max(0.0F, 1.0F - (age - 2.0F) / 6.0F);
        if (k <= 0.0F) {
            return;
        }
        float r = t.size * k;
        Vec3 l = new Vec3(left.x(), left.y(), left.z());
        Vec3 u = new Vec3(up.x(), up.y(), up.z());
        float[] white = {1.0F, 0.98F, 0.92F};
        float[] tint = {1.0F, 0.8F, 0.38F};
        for (Vec3[] axis : new Vec3[][]{{l, u}, {u, l}}) {
            Vec3 a = axis[0].scale(r);
            Vec3 w = axis[1].scale(r * 0.12F);
            tri(m, b, t.at.add(a), t.at.add(w), t.at.subtract(w), white, 0.95F * k, tint, 0.6F * k, tint, 0.6F * k);
            tri(m, b, t.at.subtract(a), t.at.subtract(w), t.at.add(w), white, 0.95F * k, tint, 0.6F * k, tint, 0.6F * k);
        }
    }

    /** A ring of air flung out: wide and faint as it grows. */
    private static void wave(Matrix4f m, VertexConsumer b, Wave w, float now) {
        float t = Mth.clamp((now - w.start) / w.life, 0.0F, 1.0F);
        float k = 1.0F - (1.0F - t) * (1.0F - t);
        float r = Mth.lerp(k, w.from, w.to);
        Vec3 n = w.normal.normalize();
        Vec3 u = Math.abs(n.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : n.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        Vec3 v = n.cross(u).normalize();
        ring(m, b, w.at, u, v, r, 0.08F + 0.12F * k, w.color, 0.75F * (1.0F - t), 0.0F);
        ring(m, b, w.at, u, v, r * 0.86F, 0.03F, new float[]{1.0F, 1.0F, 1.0F}, 0.6F * (1.0F - t), 0.0F);
    }

    /** 0 at the camera, 1 from 6 blocks away. */
    private static float near(Vec3 p, Vec3 camera) {
        return Mth.clamp(((float) p.distanceTo(camera) - 2.0F) / 4.0F, 0.0F, 1.0F);
    }

    /** Pale gold near the wing, deep amber further back. */
    private static float[] trailColor(float f) {
        return new float[]{1.0F, Mth.lerp(f, 0.9F, 0.45F), Mth.lerp(f, 0.55F, 0.08F)};
    }

    /** A magic circle: two rings, a six-pointed star and runes round the rim, turning; it opens out and fades. */
    private static void circle(Matrix4f m, VertexConsumer b, Circle c, float now) {
        float t = now - c.start;
        float open = backOut(Mth.clamp(t / 6.0F, 0.0F, 1.0F));
        float fade = Mth.clamp((c.life - t) / 8.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        float r = c.radius * open * (c.gold ? 1.0F + 0.6F * Mth.clamp(t / SeraphWing.CROWN_WINDUP, 0.0F, 1.0F) : 1.0F);
        Vec3 n = c.normal.normalize();
        Vec3 u = Math.abs(n.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : n.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        Vec3 v = n.cross(u).normalize();
        float spin = t * 0.08F;
        float[] main = c.gold ? new float[]{1.0F, 0.85F, 0.4F} : new float[]{1.0F, 0.8F, 0.32F};
        float[] second = c.gold ? new float[]{1.0F, 0.6F, 0.2F} : new float[]{1.0F, 0.95F, 0.75F};
        float a = 0.85F * fade;
        ring(m, b, c.at, u, v, r, 0.09F * c.radius / 2.0F + 0.04F, main, a, spin);
        ring(m, b, c.at, u, v, r * 0.82F, 0.05F + 0.02F * c.radius / 2.0F, second, a * 0.8F, -spin);
        ring(m, b, c.at, u, v, r * 0.3F, 0.05F, main, a * 0.7F, spin * 2.0F);
        float inner = r * 0.8F;
        for (int k = 0; k < 6; k++) {
            float a0 = spin + k * Mth.TWO_PI / 6.0F;
            float a1 = spin + (k + 2) * Mth.TWO_PI / 6.0F;
            line(m, b, at(c.at, u, v, Mth.cos(a0) * inner, Mth.sin(a0) * inner), at(c.at, u, v, Mth.cos(a1) * inner, Mth.sin(a1) * inner),
                    n, 0.04F + 0.015F * c.radius, main, a);
        }
        int runes = 20;
        for (int k = 0; k < runes; k++) {
            float ang = -spin * 1.5F + k * Mth.TWO_PI / runes;
            float r0 = r * 0.86F;
            float r1 = r * (k % 2 == 0 ? 0.96F : 0.92F);
            line(m, b, at(c.at, u, v, Mth.cos(ang) * r0, Mth.sin(ang) * r0), at(c.at, u, v, Mth.cos(ang) * r1, Mth.sin(ang) * r1), n, 0.035F,
                    new float[]{1.0F, 1.0F, 1.0F}, a * 0.9F);
        }
    }

    /** The crown: crystals bursting out along the ground, gold lightning between them, a shockwave, a halo above. */
    private static void crown(Matrix4f m, VertexConsumer b, Crown c, float now) {
        float t = now - c.start;
        float grow = backOut(Mth.clamp(t / 5.0F, 0.0F, 1.0F));
        float fade = Mth.clamp((CROWN_LIFE - t) / 14.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        RandomSource random = RandomSource.create(c.seed);
        Vec3[] tips = new Vec3[SHARDS];
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < SHARDS; i++) {
            float ang = i * Mth.TWO_PI / SHARDS + (random.nextFloat() - 0.5F) * 0.12F;
            float len = (3.5F + random.nextFloat() * 4.5F) * grow;
            float lift = 0.2F + random.nextFloat() * 0.35F;
            float r0 = 0.7F + random.nextFloat() * 0.6F;
            Vec3 out = new Vec3(Mth.cos(ang), 0.0D, Mth.sin(ang));
            Vec3 side = new Vec3(-out.z, 0.0D, out.x);
            Vec3 base = c.at.add(out.scale(r0)).add(0.0D, 0.05D, 0.0D);
            Vec3 tip = base.add(out.scale(len)).add(0.0D, len * lift, 0.0D);
            Vec3 mid = base.add(out.scale(len * 0.45F)).add(0.0D, len * lift * 0.45F, 0.0D);
            float width = 0.22F + 0.12F * random.nextFloat();
            Vec3 l = mid.add(side.scale(width));
            Vec3 rr = mid.subtract(side.scale(width));
            Vec3 ridge = mid.add(up.scale(width * 0.9F));
            float[] edge = {1.0F, 0.55F, 0.12F};
            float[] light = {1.0F, 0.94F, 0.68F};
            float a = 0.75F * fade;
            // four faces: two up (bright ridge), two down (darker edge)
            tri(m, b, base, l, ridge, edge, a, edge, a, light, a);
            tri(m, b, base, ridge, rr, edge, a, light, a, edge, a);
            tri(m, b, l, tip, ridge, edge, a, light, a * 0.9F, light, a);
            tri(m, b, ridge, tip, rr, light, a, light, a * 0.9F, edge, a);
            tips[i] = tip;
        }
        // gold lightning from tip to tip, flickering
        int flicker = (int) (t * 0.7F);
        for (int i = 0; i < SHARDS; i += 2) {
            Vec3 from = tips[i];
            Vec3 to = tips[(i + 3 + (flicker + i) % 3) % SHARDS];
            if (from.distanceToSqr(c.at) < 4.0D) {
                continue;
            }
            Vec3 jag = from.add(to).scale(0.5D).add(0.0D, (((flicker * 31 + i * 17) % 7) - 3) * 0.15D, 0.0D);
            float a = 0.9F * fade * (((flicker + i) % 4 == 0) ? 0.4F : 1.0F);
            line(m, b, from, jag, up, 0.06F, new float[]{1.0F, 0.9F, 0.35F}, a);
            line(m, b, jag, to, up, 0.06F, new float[]{1.0F, 0.9F, 0.35F}, a);
        }
        // the shockwave along the ground
        float wave = (float) (SeraphWing.CROWN_RADIUS * Mth.clamp(t / 9.0F, 0.0F, 1.0F));
        if (t < 16.0F && wave > 0.5F) {
            ring(m, b, c.at.add(0.0D, 0.15D, 0.0D), new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D), wave, 0.35F + wave * 0.04F,
                    new float[]{1.0F, 0.9F, 0.6F}, 0.8F * (1.0F - t / 16.0F), 0.0F);
        }
        // the halo over the player
        Vec3 halo = c.at.add(0.0D, 2.4D + 0.1D * Mth.sin(t * 0.3F), 0.0D);
        ring(m, b, halo, new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D), 0.9F + 0.6F * grow * fade, 0.12F,
                new float[]{1.0F, 0.88F, 0.45F}, 0.9F * fade, t * 0.05F);
    }

    // ---------------------------------------------------------------------
    // The HUD: recharges, speed lines
    // ---------------------------------------------------------------------

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        if (speedLines > 0) {
            speedLines(g, w, h, (speedLines - delta.getGameTimeDeltaPartialTick(false)) / 14.0F);
        }
        if (!SeraphWing.worn(mc.player)) {
            return;
        }
        long now = mc.player.level().getGameTime();
        int dash = (int) Math.max(0L, dashReady - now);
        int crown = (int) Math.max(0L, crownReady - now);
        if (dash <= 0 && crown <= 0 && !mc.player.isFallFlying()) {
            return;
        }
        int y = h / 2 + 12;
        pip(g, w / 2 - 19, y, new ItemStack(Items.FEATHER), dash, SeraphWing.DASH_COOLDOWN, mc.player.isFallFlying());
        pip(g, w / 2 + 3, y, new ItemStack(Items.AMETHYST_SHARD), crown, SeraphWing.CROWN_COOLDOWN, !mc.player.isFallFlying());
        if (SeraphFlight.active()) {
            // 1.77.0: the speed set, a thin gauge beside the powers
            int full = Math.round(Mth.clamp(SeraphFlight.speedShare(), 0.0F, 1.0F) * 16.0F);
            g.renderOutline(w / 2 + 23, y - 1, 5, 18, 0xE0FFCF5C);
            g.fill(w / 2 + 24, y, w / 2 + 27, y + 16, 0x901A1206);
            g.fillGradient(w / 2 + 24, y + 16 - full, w / 2 + 27, y + 16, 0xFFFFF4C8, 0xFFE09028);
        }
    }

    private static void pip(GuiGraphics g, int x, int y, ItemStack icon, int left, int total, boolean active) {
        g.fill(x, y, x + 16, y + 16, 0x901A1206);
        g.renderOutline(x - 1, y - 1, 18, 18, active ? 0xE0FFCF5C : 0x60FFCF5C);
        g.pose().pushPose();
        g.pose().translate(x + 1.5F, y + 1.5F, 0.0F);
        g.pose().scale(0.8F, 0.8F, 1.0F);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();
        if (left > 0) {
            int cover = Math.min(16, Math.round(16.0F * left / Math.max(1, total)));
            g.fill(x, y + 16 - cover, x + 16, y + 16, 0xA0000000);
        }
    }

    /** Anime speed lines rushing in from the edges, fading with {@code k}. */
    private static void speedLines(GuiGraphics g, int w, int h, float k) {
        RandomSource random = RandomSource.create(ticks / 2);
        float cx = w / 2.0F;
        float cy = h / 2.0F;
        float far = (float) Math.sqrt(cx * cx + cy * cy);
        for (int i = 0; i < 48; i++) {
            float ang = random.nextFloat() * Mth.TWO_PI;
            float start = far * (0.45F + random.nextFloat() * 0.35F);
            float len = far * (0.3F + random.nextFloat() * 0.4F);
            int alpha = (int) (Mth.clamp(k, 0.0F, 1.0F) * (90 + random.nextInt(120)));
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0.0F);
            g.pose().mulPose(Axis.ZP.rotation(ang));
            g.fill((int) start, 0, (int) (start + len), 1 + random.nextInt(2), alpha << 24 | 0xF0F4FF);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------------
    // Drawing helpers (additive light, both sides)
    // ---------------------------------------------------------------------

    private static Vec3 at(Vec3 center, Vec3 u, Vec3 v, float x, float y) {
        return center.add(u.scale(x)).add(v.scale(y));
    }

    private static void ring(Matrix4f m, VertexConsumer b, Vec3 center, Vec3 u, Vec3 v, float r, float width, float[] c, float a, float spin) {
        int segments = Math.max(24, (int) (r * 14.0F));
        for (int k = 0; k < segments; k++) {
            float a0 = spin + k * Mth.TWO_PI / segments;
            float a1 = spin + (k + 1) * Mth.TWO_PI / segments;
            Vec3 o0 = at(center, u, v, Mth.cos(a0) * (r + width), Mth.sin(a0) * (r + width));
            Vec3 o1 = at(center, u, v, Mth.cos(a1) * (r + width), Mth.sin(a1) * (r + width));
            Vec3 i1 = at(center, u, v, Mth.cos(a1) * (r - width), Mth.sin(a1) * (r - width));
            Vec3 i0 = at(center, u, v, Mth.cos(a0) * (r - width), Mth.sin(a0) * (r - width));
            quad(m, b, o0, o1, i1, i0, c, a, c, a);
        }
    }

    /** A flat strip from {@code p} to {@code q} lying across {@code normal}'s plane. */
    private static void line(Matrix4f m, VertexConsumer b, Vec3 p, Vec3 q, Vec3 normal, float width, float[] c, float a) {
        Vec3 along = q.subtract(p);
        if (along.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 side = along.cross(normal);
        if (side.lengthSqr() < 1.0E-6D) {
            side = along.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize().scale(width);
        quad(m, b, p.add(side), q.add(side), q.subtract(side), p.subtract(side), c, a, c, a);
    }

    private static void quad(Matrix4f m, VertexConsumer b, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float[] c0, float a0, float[] c1, float a1) {
        vertex(m, b, p0, c0, a0);
        vertex(m, b, p1, c1, a1);
        vertex(m, b, p2, c1, a1);
        vertex(m, b, p3, c0, a0);
        // and the back
        vertex(m, b, p3, c0, a0);
        vertex(m, b, p2, c1, a1);
        vertex(m, b, p1, c1, a1);
        vertex(m, b, p0, c0, a0);
    }

    private static void tri(Matrix4f m, VertexConsumer b, Vec3 p0, Vec3 p1, Vec3 p2, float[] c0, float a0, float[] c1, float a1, float[] c2, float a2) {
        vertex(m, b, p0, c0, a0);
        vertex(m, b, p1, c1, a1);
        vertex(m, b, p2, c2, a2);
        vertex(m, b, p2, c2, a2);
        vertex(m, b, p2, c2, a2);
        vertex(m, b, p1, c1, a1);
        vertex(m, b, p0, c0, a0);
        vertex(m, b, p0, c0, a0);
    }

    private static void vertex(Matrix4f m, VertexConsumer b, Vec3 p, float[] c, float a) {
        b.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(c[0], c[1], c[2], Mth.clamp(a, 0.0F, 1.0F));
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** Over its target and back: 0 → 1 → a little past → 1. */
    private static float backOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        float s = 1.7F;
        return x * x * ((s + 1.0F) * x + s) + 1.0F;
    }

    /** Ticks until the local player's powers are ready again (dash, crown), for tests and the HUD. */
    public static int[] cooldowns() {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.player == null ? 0L : mc.player.level().getGameTime();
        return new int[]{(int) Math.max(0L, dashReady - now), (int) Math.max(0L, crownReady - now)};
    }

    /** Clears the local recharges (the demo). */
    public static void resetCooldowns() {
        dashReady = 0L;
        crownReady = 0L;
    }
}
