package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws mechanical tentacles as a chain of tapered square segments along a quadratic curve, in the space of the
 * given pose (callers use the entity origin with world axes). Shared by Agent B-75 and the Tentacle Pack.
 */
public final class TentacleRenderer {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/tentacle.png");
    public static final RenderType RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final int SEGMENTS = 12;

    private TentacleRenderer() {
    }

    /**
     * One tentacle from {@code root} to {@code tip}, bulging through {@code control}; it wriggles sideways by
     * {@code wiggle} (blocks) as {@code time} passes. Thickness tapers from {@code rootRadius} to {@code tipRadius}.
     */
    public static void draw(PoseStack poseStack, VertexConsumer consumer, Vec3 root, Vec3 control, Vec3 tip,
                            float rootRadius, float tipRadius, float time, float wiggle, int light) {
        Vec3 axis = tip.subtract(root);
        Vec3 side = axis.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 prev = root;
        for (int i = 1; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            Vec3 point = bezier(root, control, tip, t);
            // Wriggle, fading out at both ends so the root stays attached and the tip stays on its mark
            double sway = Math.sin(time * 0.35F + t * 7.0F) * wiggle * Math.sin(t * Math.PI);
            point = point.add(side.scale(sway));
            float r0 = Mth.lerp((i - 1) / (float) SEGMENTS, rootRadius, tipRadius);
            float r1 = Mth.lerp(t, rootRadius, tipRadius);
            segment(poseStack, consumer, prev, point, r0, r1, (i - 1) / (float) SEGMENTS, t, light);
            prev = point;
        }
    }

    public static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, float t) {
        float u = 1.0F - t;
        return a.scale(u * u).add(b.scale(2.0F * u * t)).add(c.scale(t * t));
    }

    /** A square-section frustum from {@code a} (half-size {@code ra}) to {@code b} (half-size {@code rb}). */
    private static void segment(PoseStack poseStack, VertexConsumer consumer, Vec3 a, Vec3 b, float ra, float rb,
                                float v0, float v1, int light) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-8D) {
            return;
        }
        dir = dir.normalize();
        Vec3 ref = Math.abs(dir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 w = dir.cross(u).normalize();
        Vec3[] corners = {u.add(w), u.subtract(w), u.scale(-1.0D).subtract(w), w.subtract(u)};
        PoseStack.Pose pose = poseStack.last();
        for (int f = 0; f < 4; f++) {
            Vec3 c0 = corners[f];
            Vec3 c1 = corners[(f + 1) % 4];
            Vec3 normal = c0.add(c1).normalize();
            float u0 = f * 0.125F; // tentacle skin: left half of the texture
            float u1 = u0 + 0.125F;
            vertex(consumer, pose, a.add(c0.scale(ra)), u0, v0, normal, light);
            vertex(consumer, pose, b.add(c0.scale(rb)), u0, v1, normal, light);
            vertex(consumer, pose, b.add(c1.scale(rb)), u1, v1, normal, light);
            vertex(consumer, pose, a.add(c1.scale(ra)), u1, v0, normal, light);
        }
    }

    /** An oriented box: {@code center}, axes {@code x}/{@code y}/{@code z} (unit) with half sizes; texture u in [u0,u1]. */
    public static void box(PoseStack poseStack, VertexConsumer consumer, Vec3 center, Vec3 x, Vec3 y, Vec3 z,
                           float hx, float hy, float hz, float u0, float u1, int light) {
        PoseStack.Pose pose = poseStack.last();
        Vec3 ax = x.scale(hx);
        Vec3 ay = y.scale(hy);
        Vec3 az = z.scale(hz);
        Vec3[][] faces = {
                {az, ax, ay}, {az.scale(-1.0D), ax.scale(-1.0D), ay},
                {ax, az.scale(-1.0D), ay}, {ax.scale(-1.0D), az, ay},
                {ay, ax, az.scale(-1.0D)}, {ay.scale(-1.0D), ax, az}
        };
        for (Vec3[] face : faces) {
            Vec3 n = face[0];
            Vec3 c = center.add(n);
            Vec3 normal = n.normalize();
            vertex(consumer, pose, c.subtract(face[1]).subtract(face[2]), u0, 1.0F, normal, light);
            vertex(consumer, pose, c.add(face[1]).subtract(face[2]), u1, 1.0F, normal, light);
            vertex(consumer, pose, c.add(face[1]).add(face[2]), u1, 0.0F, normal, light);
            vertex(consumer, pose, c.subtract(face[1]).add(face[2]), u0, 0.0F, normal, light);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, float u, float v, Vec3 n, int light) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
