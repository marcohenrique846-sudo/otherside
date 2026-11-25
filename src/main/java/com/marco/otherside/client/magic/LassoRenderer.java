package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Lasso;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Magic Lasso seen ({@link Lasso.Shown}): a rope of golden light from the caster's hand. The open loop flies out in an
 * arc, spinning, closes round the creature's middle (a little overshoot as it tightens), and the rope runs taut while it
 * pulls and sags once the creature is close. Let go, the loop opens and fades.
 */
public final class LassoRenderer {

    /** Ticks the loop takes to fade once let go. */
    private static final float FADE = 8.0F;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.35F), 0.7F);

    private static final class Rope {
        final int caster;
        final int target;
        final long start;
        final int fly;
        long releaseAt = -1L;
        Vec3 lastHand;
        Vec3 lastBody;
        float height = 1.0F;
        float width = 0.6F;

        Rope(int caster, int target, long start, int fly) {
            this.caster = caster;
            this.target = target;
            this.start = start;
            this.fly = fly;
        }
    }

    private static final List<Rope> ROPES = new ArrayList<>();

    private LassoRenderer() {
    }

    public static void init() {
        Lasso.client = LassoRenderer::shown;
    }

    private static void shown(Lasso.Shown shown) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        for (Rope r : ROPES) {
            if (r.target == shown.target() && r.releaseAt < 0L) {
                r.releaseAt = now;
            }
        }
        if (shown.kind() == Lasso.THROW) {
            ROPES.add(new Rope(shown.caster(), shown.target(), now, shown.ticks()));
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ROPES.clear();
            return;
        }
        long now = mc.level.getGameTime();
        Iterator<Rope> it = ROPES.iterator();
        while (it.hasNext()) {
            Rope r = it.next();
            if (r.releaseAt >= 0L && now > r.releaseAt + FADE || now > r.start + 20L * 40L) {
                it.remove();
                continue;
            }
            Entity target = mc.level.getEntity(r.target);
            if (target != null && r.releaseAt < 0L && now > r.start + r.fly && mc.level.random.nextInt(4) == 0) {
                // sparks run along the rope
                Entity caster = mc.level.getEntity(r.caster);
                if (caster != null) {
                    Vec3 a = hand(mc, caster, 1.0F);
                    Vec3 b = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
                    Vec3 p = a.lerp(b, mc.level.random.nextDouble());
                    mc.level.addParticle(GOLD, p.x, p.y, p.z, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    /** Where the rope leaves {@code caster}: the right hand (seen from one's own eyes, low and right of the view). */
    static Vec3 hand(Minecraft mc, Entity caster, float partial) {
        if (caster == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            var camera = mc.gameRenderer.getMainCamera();
            Vec3 look = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
            Vector3f left = camera.getLeftVector();
            Vector3f up = camera.getUpVector();
            return camera.getPosition().add(look.scale(0.9D)).subtract(left.x() * 0.32D, left.y() * 0.32D, left.z() * 0.32D)
                    .subtract(up.x() * 0.28D, up.y() * 0.28D, up.z() * 0.28D);
        }
        float yaw = caster instanceof LivingEntity living ? Mth.lerp(partial, living.yBodyRotO, living.yBodyRot) : caster.getViewYRot(partial);
        double rad = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad));
        Vec3 right = new Vec3(-Math.cos(rad), 0.0D, -Math.sin(rad));
        return caster.getPosition(partial).add(right.scale(0.38D)).add(forward.scale(0.25D)).add(0.0D, caster.getBbHeight() * 0.7D, 0.0D);
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || ROPES.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = mc.level.getGameTime() + partial;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer b = buffers.getBuffer(RenderType.lightning());
        for (Rope r : ROPES) {
            Entity caster = mc.level.getEntity(r.caster);
            Entity target = mc.level.getEntity(r.target);
            if (caster != null) {
                r.lastHand = hand(mc, caster, partial);
            }
            if (target != null) {
                r.lastBody = target.getPosition(partial);
                r.height = target.getBbHeight();
                r.width = target.getBbWidth();
            }
            if (r.lastHand == null || r.lastBody == null) {
                continue;
            }
            draw(m, b, camera, r, now);
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    private static void draw(Matrix4f m, VertexConsumer b, Vec3 camera, Rope r, float now) {
        Vec3 hand = r.lastHand;
        Vec3 middle = r.lastBody.add(0.0D, r.height * 0.55D, 0.0D);
        float age = now - r.start;
        float fade = r.releaseAt >= 0L ? 1.0F - Mth.clamp((now - r.releaseAt) / FADE, 0.0F, 1.0F) : 1.0F;
        if (fade <= 0.0F) {
            return;
        }
        float t = Mth.clamp(age / Math.max(1, r.fly), 0.0F, 1.0F);
        Vec3 loop;
        double radius;
        double tilt;
        double spin = now * 0.6D;
        if (t < 1.0F) {
            // flying: the open loop spins along an arc
            double arc = hand.distanceTo(middle) * 0.12D + 0.4D;
            loop = hand.lerp(middle, t).add(0.0D, Math.sin(t * Math.PI) * arc, 0.0D);
            radius = 0.55D;
            tilt = 0.25D;
        } else {
            // caught: closes round the middle, a little too tight, and settles
            float since = age - r.fly;
            double fit = r.width * 0.5D + 0.12D;
            radius = fit + (0.55D - fit) * Math.exp(-since * 0.6D) * Math.cos(since * 1.4D);
            loop = middle;
            tilt = 0.0D;
            spin = 0.0D;
        }
        if (r.releaseAt >= 0L) {
            radius += (1.0D - fade) * 0.7D; // let go: it opens up as it fades
        }
        // the loop
        List<Vec3> ring = new ArrayList<>(25);
        for (int i = 0; i <= 24; i++) {
            double a = spin + i * Mth.TWO_PI / 24.0D;
            ring.add(loop.add(Math.cos(a) * radius, Math.sin(a * 2.0D) * 0.03D + Math.sin(a) * tilt * radius, Math.sin(a) * radius));
        }
        strand(m, b, camera, ring, 0.05F, fade);
        // the rope: from the hand to the side of the loop facing the caster
        Vec3 toHand = new Vec3(hand.x - loop.x, 0.0D, hand.z - loop.z);
        Vec3 knot = toHand.lengthSqr() < 1.0E-4D ? loop : loop.add(toHand.normalize().scale(radius));
        double length = hand.distanceTo(knot);
        float taut = t < 1.0F ? 1.0F : Mth.clamp((float) (length - Lasso.CLOSE - 0.5D) / 1.5F, 0.0F, 1.0F);
        double sag = (1.0F - taut) * Math.min(1.2D, 0.25D * length) + 0.03D * length;
        List<Vec3> rope = new ArrayList<>(21);
        for (int i = 0; i <= 20; i++) {
            float s = i / 20.0F;
            // a slack rope hangs; a taut one hums (a small fast wave)
            double hum = taut * Math.sin(now * 2.2D + s * 14.0D) * 0.025D * Math.sin(s * Math.PI);
            rope.add(hand.lerp(knot, s).add(0.0D, -sag * 4.0D * s * (1.0F - s) + hum, 0.0D));
        }
        strand(m, b, camera, rope, 0.04F, fade);
    }

    /** A strand of golden light along the points, facing the camera: a wide soft glow and a bright core. */
    private static void strand(Matrix4f m, VertexConsumer b, Vec3 camera, List<Vec3> p, float width, float fade) {
        for (int pass = 0; pass < 2; pass++) {
            float w = pass == 0 ? width * 2.6F : width;
            float alphaBase = (pass == 0 ? 0.35F : 0.95F) * fade;
            float red = 1.0F;
            float green = pass == 0 ? 0.72F : 0.95F;
            float blue = pass == 0 ? 0.25F : 0.7F;
            for (int i = 0; i < p.size() - 1; i++) {
                Vec3 a = p.get(i);
                Vec3 c = p.get(i + 1);
                Vec3 along = c.subtract(a);
                if (along.lengthSqr() < 1.0E-8D) {
                    continue;
                }
                Vec3 side = along.cross(a.subtract(camera));
                if (side.lengthSqr() < 1.0E-10D) {
                    continue;
                }
                side = side.normalize().scale(w);
                // faded where it runs close to the camera (from one's own hand it would fill the view)
                float near = Mth.clamp((float) (a.distanceTo(camera) - 1.0D) / 2.5F, 0.0F, 1.0F);
                float alpha = alphaBase * near;
                if (alpha <= 0.01F) {
                    continue;
                }
                b.addVertex(m, (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (c.x + side.x), (float) (c.y + side.y), (float) (c.z + side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (c.x - side.x), (float) (c.y - side.y), (float) (c.z - side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z)).setColor(red, green, blue, alpha);
                // and the back (the faces are culled)
                b.addVertex(m, (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (c.x - side.x), (float) (c.y - side.y), (float) (c.z - side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (c.x + side.x), (float) (c.y + side.y), (float) (c.z + side.z)).setColor(red, green, blue, alpha);
                b.addVertex(m, (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z)).setColor(red, green, blue, alpha);
            }
        }
    }
}
