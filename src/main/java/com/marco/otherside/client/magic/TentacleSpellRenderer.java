package com.marco.otherside.client.magic;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Tentacles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Arcane Tentacles seen ({@link Tentacles.Shown}): round tubes of violet skin with glowing suckers and runes, rising out
 * of a glowing tear in the ground.
 * <ul>
 *   <li>Hold: three tentacles burst up round the creature, curl over and coil round its body (slow in, a small overshoot
 *       as they tighten), writhing; they stay rooted while a slam lifts it, and sink back into the ground when it is let
 *       go.</li>
 *   <li>Lash: one great tentacle rises beside the spot, leans back (the wind-up), then whips down onto it and sinks
 *       away.</li>
 * </ul>
 */
public final class TentacleSpellRenderer {

    public static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/arcane_tentacle.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/arcane_tentacle_glow.png");
    private static final int SIDES = 6;
    /** Ticks the tentacles take to come out, and to sink back. */
    private static final float GROW = 7.0F;
    private static final float SINK = 9.0F;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.62F, 0.3F, 0.95F), 0.9F);

    private static final class Effect {
        final int kind;
        final int target;
        final Vec3 at;
        final long start;
        final int ticks;
        final float seed;
        long slamAt = -1L;
        long releaseAt = -1L;
        /** Where the creature was last seen (so the tentacles can sink away after it is gone). */
        Vec3 last;
        float height = 1.8F;
        float width = 0.6F;

        Effect(int kind, int target, Vec3 at, long start, int ticks) {
            this.kind = kind;
            this.target = target;
            this.at = at;
            this.start = start;
            this.ticks = ticks;
            this.seed = (target * 0.61803F + start * 0.137F) % 1.0F * Mth.TWO_PI;
            this.last = at;
        }
    }

    private static final List<Effect> EFFECTS = new ArrayList<>();

    private TentacleSpellRenderer() {
    }

    public static void init() {
        Tentacles.client = TentacleSpellRenderer::shown;
    }

    private static void shown(Tentacles.Shown shown) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        Vec3 at = new Vec3(shown.at().x(), shown.at().y(), shown.at().z());
        switch (shown.kind()) {
            case Tentacles.GRAB, Tentacles.LASH -> EFFECTS.add(new Effect(shown.kind(), shown.target(), at, now, shown.ticks()));
            case Tentacles.SLAM -> {
                for (Effect e : EFFECTS) {
                    if (e.kind == Tentacles.GRAB && e.target == shown.target() && e.releaseAt < 0L) {
                        e.slamAt = now;
                    }
                }
            }
            case Tentacles.RELEASE -> {
                for (Effect e : EFFECTS) {
                    if (e.kind == Tentacles.GRAB && e.target == shown.target() && e.releaseAt < 0L) {
                        e.releaseAt = now;
                    }
                }
            }
            default -> {
            }
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            return;
        }
        long now = mc.level.getGameTime();
        Iterator<Effect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            Effect e = it.next();
            Entity target = e.target >= 0 ? mc.level.getEntity(e.target) : null;
            if (target != null) {
                e.last = target.position();
                e.height = target.getBbHeight();
                e.width = target.getBbWidth();
            }
            long end = e.kind == Tentacles.LASH ? e.start + e.ticks + 4 + (long) SINK
                    : e.releaseAt >= 0L ? e.releaseAt + (long) SINK : e.start + e.ticks + 40L;
            if (now > end) {
                it.remove();
                continue;
            }
            // the tear in the ground smokes
            if (mc.level.random.nextInt(3) == 0) {
                for (Vec3 root : roots(e)) {
                    mc.level.addParticle(VIOLET, root.x + (mc.level.random.nextDouble() - 0.5D) * 0.6D, root.y + 0.1D,
                            root.z + (mc.level.random.nextDouble() - 0.5D) * 0.6D, 0.0D, 0.02D, 0.0D);
                }
            }
            if (now == e.start + 1 && e.kind == Tentacles.LASH) {
                for (int i = 0; i < 6; i++) {
                    mc.level.addParticle(ParticleTypes.REVERSE_PORTAL, e.at.x, e.at.y + 0.2D, e.at.z, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    /** Where the tentacles of {@code e} come out of the ground. */
    private static List<Vec3> roots(Effect e) {
        List<Vec3> roots = new ArrayList<>(3);
        if (e.kind == Tentacles.LASH) {
            roots.add(e.at.add(Math.cos(e.seed) * 1.9D, 0.0D, Math.sin(e.seed) * 1.9D));
        } else {
            double r = e.width * 0.5D + 0.95D;
            for (int i = 0; i < 3; i++) {
                double a = e.seed + i * Mth.TWO_PI / 3.0D;
                roots.add(e.at.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r));
            }
        }
        return roots;
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || EFFECTS.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = mc.level.getGameTime() + partial;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        List<Tube> tubes = new ArrayList<>();
        List<Vec3> tears = new ArrayList<>();
        List<Float> tearSizes = new ArrayList<>();
        for (Effect e : EFFECTS) {
            Entity target = e.target >= 0 ? mc.level.getEntity(e.target) : null;
            Vec3 body = target != null ? target.getPosition(partial) : e.last;
            float shown = shown(e, now);
            if (shown <= 0.0F) {
                continue;
            }
            List<Vec3> roots = roots(e);
            for (int i = 0; i < roots.size(); i++) {
                Vec3 root = roots.get(i);
                List<Vec3> path = e.kind == Tentacles.LASH ? lashPath(e, root, body, now) : coilPath(e, root, body, i, now);
                float thick = e.kind == Tentacles.LASH ? 0.48F : 0.2F + 0.04F * Math.min(2.0F, e.width);
                tubes.add(new Tube(cut(path, shown), thick, thick * 0.18F, LevelRenderer.getLightColor(mc.level, BlockPos.containing(root.add(0.0D, 0.5D, 0.0D)))));
                tears.add(root);
                tearSizes.add((e.kind == Tentacles.LASH ? 0.75F : 0.5F) * Math.min(1.0F, shown * 1.6F));
            }
        }
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        for (Tube t : tubes) {
            tube(pose.last(), skin, t, t.light);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(SKIN));
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        for (Tube t : tubes) {
            tube(pose.last(), glow, t, FULL_BRIGHT);
        }
        buffers.endBatch(RenderType.eyes(GLOW));
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < tears.size(); i++) {
            tear(m, light, tears.get(i), tearSizes.get(i), now);
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    private static final int FULL_BRIGHT = 0xF000F0;

    /** How much of the tentacles of {@code e} is out of the ground at {@code now} (0 to 1). */
    private static float shown(Effect e, float now) {
        float age = now - e.start;
        float out = Mth.clamp(age / GROW, 0.0F, 1.0F);
        out = 1.0F - (1.0F - out) * (1.0F - out); // slow out: bursts up, then eases into the coil
        float sink;
        if (e.kind == Tentacles.LASH) {
            sink = Mth.clamp((age - e.ticks - 4.0F) / SINK, 0.0F, 1.0F);
        } else {
            sink = e.releaseAt >= 0L ? Mth.clamp((now - e.releaseAt) / SINK, 0.0F, 1.0F) : 0.0F;
        }
        return out * (1.0F - sink * sink);
    }

    /**
     * A holding tentacle: up out of the ground, curling over towards the creature and coiling round its body from the
     * hips to the chest, writhing a little.
     */
    private static List<Vec3> coilPath(Effect e, Vec3 root, Vec3 body, int index, float now) {
        List<Vec3> path = new ArrayList<>(28);
        double h = e.height;
        double r = e.width * 0.5D + 0.12D;
        Vec3 out = new Vec3(root.x - body.x, 0.0D, root.z - body.z);
        double a0 = Math.atan2(out.z, out.x);
        double turn = index % 2 == 0 ? 1.0D : -1.0D;
        // the tighten: the coil closes in, a little too far, and settles
        float age = now - e.start;
        double squeeze = 1.0D + 0.35D * Math.exp(-Math.max(0.0F, age - GROW) * 0.35D) * Math.cos(Math.max(0.0F, age - GROW) * 0.9D);
        double low = 0.18D + 0.08D * index;
        Vec3 start = body.add(Math.cos(a0) * r * squeeze, h * low, Math.sin(a0) * r * squeeze);
        Vec3 top = root.add(0.0D, Math.max(0.9D, h * 0.75D), 0.0D).add(out.normalize().scale(0.25D));
        for (int i = 0; i <= 10; i++) {
            float t = i / 10.0F;
            Vec3 p = bezier(root.subtract(0.0D, 0.25D, 0.0D), top, start, t);
            path.add(wriggle(p, t, now, index, 0.12D));
        }
        int coil = 18;
        double turns = 1.35D;
        for (int i = 1; i <= coil; i++) {
            float t = i / (float) coil;
            double a = a0 + turn * t * turns * Mth.TWO_PI;
            double y = h * (low + (0.72D - low) * t);
            double rr = r * squeeze * (1.0D - 0.1D * t);
            path.add(body.add(Math.cos(a) * rr, y, Math.sin(a) * rr));
        }
        return path;
    }

    /** The lash: rises and leans back for the wind-up, then whips over and down onto the spot (fast in, no ease). */
    private static List<Vec3> lashPath(Effect e, Vec3 root, Vec3 body, float now) {
        float age = now - e.start;
        Vec3 spot = e.target >= 0 ? body.add(0.0D, e.height * 0.5D, 0.0D) : e.at.add(0.0D, 0.2D, 0.0D);
        Vec3 toSpot = new Vec3(spot.x - root.x, 0.0D, spot.z - root.z);
        Vec3 dir = toSpot.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : toSpot.normalize();
        // wind-up: the tip high and leaning away from the spot
        Vec3 raised = root.add(0.0D, 4.2D, 0.0D).subtract(dir.scale(1.4D));
        float whip = Mth.clamp((age - (e.ticks - 3.5F)) / 2.0F, 0.0F, 1.0F); // lands a tick early: the packet comes a little late
        whip = whip * whip; // ease in to the impact, no slow-down
        Vec3 tip = raised.lerp(spot, whip);
        Vec3 control = root.add(0.0D, 2.4D - whip * 0.6D, 0.0D).add(dir.scale(-0.3D + whip * 0.9D));
        List<Vec3> path = new ArrayList<>(20);
        for (int i = 0; i <= 18; i++) {
            float t = i / 18.0F;
            path.add(wriggle(bezier(root.subtract(0.0D, 0.3D, 0.0D), control, tip, t), t, now, 0, 0.18D * (1.0F - whip)));
        }
        return path;
    }

    private static Vec3 wriggle(Vec3 p, float t, float now, int index, double amount) {
        double s = Math.sin(now * 0.3D + t * 6.0D + index * 2.1D) * amount * Math.sin(t * Math.PI);
        double c = Math.cos(now * 0.23D + t * 5.0D + index * 1.3D) * amount * Math.sin(t * Math.PI);
        return p.add(s, 0.0D, c);
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, float t) {
        float u = 1.0F - t;
        return a.scale(u * u).add(b.scale(2.0F * u * t)).add(c.scale(t * t));
    }

    /** The first {@code part} (0 to 1) of {@code path}, by length: the tentacle as far as it is out. */
    private static List<Vec3> cut(List<Vec3> path, float part) {
        if (part >= 1.0F) {
            return path;
        }
        double total = 0.0D;
        for (int i = 1; i < path.size(); i++) {
            total += path.get(i).distanceTo(path.get(i - 1));
        }
        double want = total * part;
        List<Vec3> out = new ArrayList<>();
        out.add(path.get(0));
        double run = 0.0D;
        for (int i = 1; i < path.size(); i++) {
            double step = path.get(i).distanceTo(path.get(i - 1));
            if (run + step >= want) {
                out.add(path.get(i - 1).lerp(path.get(i), step <= 0.0D ? 0.0D : (want - run) / step));
                break;
            }
            run += step;
            out.add(path.get(i));
        }
        return out;
    }

    private record Tube(List<Vec3> points, float root, float tip, int light) {
    }

    /** A round tube along the points, tapering from the root to the tip; its skin wrapped round it ({@link #SIDES} faces). */
    private static void tube(PoseStack.Pose pose, VertexConsumer b, Tube tube, int light) {
        List<Vec3> p = tube.points();
        int n = p.size();
        if (n < 2) {
            return;
        }
        Vec3[][] rings = new Vec3[n][SIDES + 1];
        Vec3[][] normals = new Vec3[n][SIDES + 1];
        Vec3 ref = new Vec3(0.0D, 0.0D, 1.0D);
        for (int i = 0; i < n; i++) {
            Vec3 along = (i + 1 < n ? p.get(i + 1) : p.get(i)).subtract(i > 0 ? p.get(i - 1) : p.get(i));
            if (along.lengthSqr() < 1.0E-8D) {
                along = new Vec3(0.0D, 1.0D, 0.0D);
            }
            along = along.normalize();
            // carried along from the last ring so the skin does not twist
            Vec3 u = ref.subtract(along.scale(ref.dot(along)));
            if (u.lengthSqr() < 1.0E-6D) {
                u = Math.abs(along.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
                u = u.subtract(along.scale(u.dot(along)));
            }
            u = u.normalize();
            ref = u;
            Vec3 w = along.cross(u);
            float r = Mth.lerp(i / (float) (n - 1), tube.root(), tube.tip());
            for (int k = 0; k <= SIDES; k++) {
                double a = k * Mth.TWO_PI / SIDES;
                Vec3 dir = u.scale(Math.cos(a)).add(w.scale(Math.sin(a)));
                normals[i][k] = dir;
                rings[i][k] = p.get(i).add(dir.scale(r));
            }
        }
        for (int i = 0; i < n - 1; i++) {
            float v0 = i / (float) (n - 1);
            float v1 = (i + 1) / (float) (n - 1);
            for (int k = 0; k < SIDES; k++) {
                float u0 = k / (float) SIDES;
                float u1 = (k + 1) / (float) SIDES;
                vertex(b, pose, rings[i][k], u0, v0, normals[i][k], light);
                vertex(b, pose, rings[i + 1][k], u0, v1, normals[i + 1][k], light);
                vertex(b, pose, rings[i + 1][k + 1], u1, v1, normals[i + 1][k + 1], light);
                vertex(b, pose, rings[i][k + 1], u1, v0, normals[i][k + 1], light);
            }
        }
    }

    private static void vertex(VertexConsumer b, PoseStack.Pose pose, Vec3 p, float u, float v, Vec3 n, int light) {
        b.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    /** The glowing tear in the ground a tentacle comes out of: a ring of violet light, slowly turning, flickering. */
    private static void tear(Matrix4f m, VertexConsumer b, Vec3 at, float size, float now) {
        if (size <= 0.01F) {
            return;
        }
        int segments = 20;
        double y = at.y + 0.03D;
        for (int ring = 0; ring < 2; ring++) {
            double inner = size * (ring == 0 ? 0.55D : 0.15D);
            double outer = size * (ring == 0 ? 1.0D : 0.6D);
            float alpha = ring == 0 ? 0.75F : 0.45F;
            for (int i = 0; i < segments; i++) {
                double a0 = now * 0.05D + i * Mth.TWO_PI / segments;
                double a1 = now * 0.05D + (i + 1) * Mth.TWO_PI / segments;
                float flicker = 0.75F + 0.25F * Mth.sin(now * 0.7F + i * 1.7F);
                float a = alpha * flicker;
                quadXZ(m, b, at.x, y, at.z, a0, a1, inner, outer, a, ring == 0);
            }
        }
    }

    private static void quadXZ(Matrix4f m, VertexConsumer b, double x, double y, double z, double a0, double a1, double inner, double outer,
                               float alpha, boolean rim) {
        float r = rim ? 0.75F : 0.95F;
        float g = rim ? 0.35F : 0.7F;
        float bl = 1.0F;
        b.addVertex(m, (float) (x + Math.cos(a0) * inner), (float) y, (float) (z + Math.sin(a0) * inner)).setColor(r, g, bl, alpha * 0.2F);
        b.addVertex(m, (float) (x + Math.cos(a0) * outer), (float) y, (float) (z + Math.sin(a0) * outer)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (x + Math.cos(a1) * outer), (float) y, (float) (z + Math.sin(a1) * outer)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (x + Math.cos(a1) * inner), (float) y, (float) (z + Math.sin(a1) * inner)).setColor(r, g, bl, alpha * 0.2F);
        // both sides
        b.addVertex(m, (float) (x + Math.cos(a1) * inner), (float) y, (float) (z + Math.sin(a1) * inner)).setColor(r, g, bl, alpha * 0.2F);
        b.addVertex(m, (float) (x + Math.cos(a1) * outer), (float) y, (float) (z + Math.sin(a1) * outer)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (x + Math.cos(a0) * outer), (float) y, (float) (z + Math.sin(a0) * outer)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (x + Math.cos(a0) * inner), (float) y, (float) (z + Math.sin(a0) * inner)).setColor(r, g, bl, alpha * 0.2F);
    }
}
