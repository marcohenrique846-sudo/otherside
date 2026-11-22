package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The thick cables of Saf's arena (from her monitor and from her arms up to the ceiling): square rubber tubes along a
 * curve, banded and with a cyan stripe ({@code textures/entity/saf_cable.png}, painted by {@code tools/saf_arm_assets.py}).
 */
public final class SafCables {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf_cable.png");
    /** How long (blocks) one band of the texture is along a cable. */
    private static final float TILE = 0.7F;

    private SafCables() {
    }

    public static RenderType renderType() {
        return RenderType.entityCutoutNoCull(TEXTURE);
    }

    /**
     * A cable from {@code from} (leaving it along {@code out}) up to {@code to} (where it hangs straight down from), bent
     * by {@code pull} in its middle (sway and drag), {@code radius} thick each way. Points are in {@code pose}'s space.
     */
    public static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vector3f from, Vector3f out, Vector3f to, Vector3f pull,
                            float radius, int light) {
        float distance = from.distance(to);
        Vector3f c1 = new Vector3f(out).normalize().mul(Math.min(1.6F, distance * 0.3F)).add(from);
        Vector3f c2 = new Vector3f(to).add(0.0F, -distance * 0.4F, 0.0F).add(pull);
        c1.add(new Vector3f(pull).mul(0.5F));
        int segments = Math.max(8, Math.min(40, (int) (distance * 2.0F)));
        Vector3f[] points = new Vector3f[segments + 1];
        for (int i = 0; i <= segments; i++) {
            points[i] = bezier(from, c1, c2, to, i / (float) segments);
        }
        Matrix4f m = pose.pose();
        Vector3f[] ring = null;
        float v = 0.0F;
        for (int i = 0; i <= segments; i++) {
            Vector3f tangent = new Vector3f(points[Math.min(segments, i + 1)]).sub(points[Math.max(0, i - 1)]);
            if (tangent.lengthSquared() < 1.0E-6F) {
                tangent.set(0.0F, 1.0F, 0.0F);
            }
            tangent.normalize();
            Vector3f side = new Vector3f(tangent).cross(0.0F, 1.0F, 0.0F);
            if (side.lengthSquared() < 1.0E-4F) {
                side.set(1.0F, 0.0F, 0.0F);
            }
            side.normalize().mul(radius);
            Vector3f up = new Vector3f(side).cross(tangent).normalize().mul(radius);
            Vector3f p = points[i];
            Vector3f[] next = {
                    new Vector3f(p).add(side).add(up), new Vector3f(p).sub(side).add(up),
                    new Vector3f(p).sub(side).sub(up), new Vector3f(p).add(side).sub(up)};
            float nv = i == 0 ? 0.0F : v + points[i].distance(points[i - 1]) / TILE;
            if (ring != null) {
                for (int k = 0; k < 4; k++) {
                    Vector3f a0 = ring[k], a1 = ring[(k + 1) % 4], b0 = next[k], b1 = next[(k + 1) % 4];
                    Vector3f normal = new Vector3f(a0).add(a1).mul(0.5F).sub(points[i - 1]).normalize();
                    float u0 = k / 4.0F, u1 = (k + 1) / 4.0F;
                    vertex(buffer, m, pose, a0, u0, v, light, normal);
                    vertex(buffer, m, pose, a1, u1, v, light, normal);
                    vertex(buffer, m, pose, b1, u1, nv, light, normal);
                    vertex(buffer, m, pose, b0, u0, nv, light, normal);
                }
            }
            ring = next;
            v = nv;
        }
    }

    /** A clamp: a short thick block of metal (the cable's end on the ceiling), centred on {@code at}. */
    public static void clamp(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, float half, float height, int light) {
        Matrix4f m = pose.pose();
        float x0 = at.x - half, x1 = at.x + half, y0 = at.y - height, y1 = at.y, z0 = at.z - half, z1 = at.z + half;
        // the texture's band (the metal ring at the top of each tile)
        float v0 = 0.0F, v1 = 0.12F;
        face(buffer, m, pose, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, v0, v1, light, 0.0F, 0.0F, -1.0F);
        face(buffer, m, pose, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, v0, v1, light, 0.0F, 0.0F, 1.0F);
        face(buffer, m, pose, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, v0, v1, light, -1.0F, 0.0F, 0.0F);
        face(buffer, m, pose, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, v0, v1, light, 1.0F, 0.0F, 0.0F);
        face(buffer, m, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, v0, v1, light, 0.0F, -1.0F, 0.0F);
    }

    private static void face(VertexConsumer b, Matrix4f m, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, float v0, float v1, int light, float nx, float ny, float nz) {
        Vector3f n = new Vector3f(nx, ny, nz);
        vertex(b, m, pose, new Vector3f(x0, y0, z0), 0.0F, v1, light, n);
        vertex(b, m, pose, new Vector3f(x1, y1, z1), 0.25F, v1, light, n);
        vertex(b, m, pose, new Vector3f(x2, y2, z2), 0.25F, v0, light, n);
        vertex(b, m, pose, new Vector3f(x3, y3, z3), 0.0F, v0, light, n);
    }

    private static void vertex(VertexConsumer b, Matrix4f m, PoseStack.Pose pose, Vector3f p, float u, float v, int light, Vector3f n) {
        b.addVertex(m, p.x, p.y, p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    private static Vector3f bezier(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float t) {
        float u = 1.0F - t;
        float a = u * u * u, b = 3.0F * u * u * t, c = 3.0F * u * t * t, d = t * t * t;
        return new Vector3f(p0.x * a + p1.x * b + p2.x * c + p3.x * d,
                p0.y * a + p1.y * b + p2.y * c + p3.y * d,
                p0.z * a + p1.z * b + p2.z * c + p3.z * d);
    }
}
