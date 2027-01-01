package com.marco.otherside.client.rift;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The light of a rift, drawn the same in the ground and in the sky: a funnel that sinks away from its rim to a bright heart, two veils of
 * light turning over it against each other, the shaft of light that stands on it, and petals. All of it is of
 * the game's own ways of drawing (Iris draws those), and cheap: some 400 quads.
 */
public final class RiftGlow {

    static final ResourceLocation CORE = texture("core");
    static final ResourceLocation SWIRL = texture("swirl");
    static final ResourceLocation VEIL = texture("veil");
    static final ResourceLocation BEAM = texture("beam");
    static final ResourceLocation GLOW = texture("glow");
    static final ResourceLocation CLOUD = texture("cloud");
    static final ResourceLocation PETAL = texture("petal");
    private static final int SIDES = 36;
    private static final float[] RINGS = {1.0F, 0.84F, 0.66F, 0.47F, 0.28F, 0.12F, 0.0F};

    private RiftGlow() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/rift/" + name + ".png");
    }

    /**
     * The pool of light round the pose's middle, {@code radius} wide; it sinks along -y, or rises ({@code up}: the hole in the sky, seen
     * from below). {@code strength}: how bright, 0 to 1.
     */
    static void pool(PoseStack pose, MultiBufferSource buffers, float radius, float time, float strength, boolean up) {
        float deep = radius * 0.62F * (up ? 1.0F : -1.0F);
        float beat = 0.5F + 0.5F * Mth.sin(time * 0.06F);
        // (the hole itself: what is behind it does not show; its edge melts away)
        funnel(buffers.getBuffer(RenderType.entityTranslucent(CORE)), pose.last(), radius, deep, 0.0F, time * 0.35F, 1.0F, up ? 1.0F : 0.88F, 1.0F, strength, false);
        funnel(buffers.getBuffer(RenderType.eyes(VEIL)), pose.last(), radius * 0.99F, deep * 0.8F, 0.06F, -time * 0.55F, 0.62F, 0.34F, 0.40F, strength * (0.55F + 0.15F * beat), true);
        funnel(buffers.getBuffer(RenderType.eyes(SWIRL)), pose.last(), radius * 0.97F, deep * 0.55F, 0.12F, time * 1.15F, 0.95F, 0.52F, 0.56F, strength * (0.50F + 0.18F * (1.0F - beat)), true);
        funnel(buffers.getBuffer(RenderType.eyes(SWIRL)), pose.last(), radius * 0.6F, deep * 0.72F, 0.10F, time * 2.3F + 70.0F, 1.0F, 0.78F, 0.76F, strength * 0.55F, true);
    }

    /** How far the funnel has sunk at {@code r} (0 its heart, 1 its rim). */
    private static float depth(float r, float deep) {
        return deep * (1.0F - r) * (1.0F - r) * (0.55F + 0.45F * (1.0F - r));
    }

    private static void funnel(VertexConsumer out, PoseStack.Pose at, float radius, float deep, float over, float turn, float r, float g, float b, float strength, boolean adds) {
        float cos = Mth.cos(turn * Mth.DEG_TO_RAD), sin = Mth.sin(turn * Mth.DEG_TO_RAD);
        float lift = deep < 0.0F ? over : -over;
        for (int k = 0; k < RINGS.length - 1; k++) {
            for (int i = 0; i < SIDES; i++) {
                float a0 = Mth.TWO_PI * i / SIDES, a1 = Mth.TWO_PI * (i + 1) / SIDES;
                for (int side = 0; side < (adds ? 2 : 1); side++) { // (from above and from below, split along the same line)
                    for (int c = 0; c < 4; c++) {
                        int n = side == 0 ? c : 4 - c & 3;
                        float ring = RINGS[n == 1 || n == 2 ? k + 1 : k];
                        float a = n < 2 ? a0 : a1;
                        float x = Mth.cos(a) * ring, z = Mth.sin(a) * ring;
                        float u = 0.5F + 0.5F * (x * cos - z * sin), v = 0.5F + 0.5F * (x * sin + z * cos);
                        int alpha = adds ? 255 : Math.round(255.0F * Mth.clamp(strength, 0.0F, 1.0F));
                        float much = adds ? strength : 1.0F;
                        out.addVertex(at, x * radius, depth(ring, deep) + lift, z * radius).setColor(r * much, g * much, b * much, alpha / 255.0F).setUv(u, v)
                                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
                    }
                }
            }
        }
    }

    /**
     * Light standing on the pool (or, {@code tall} below 0, pouring down out of it): soft sheets that turn to whoever looks, a wide faint one
     * and narrow ones that sway by themselves. {@code dx, dz}: from the pool to the eye.
     */
    static void shaft(PoseStack pose, MultiBufferSource buffers, float radius, float tall, float time, float strength, double dx, double dz) {
        float far = (float) Math.sqrt(dx * dx + dz * dz);
        if (far < 0.01F || strength < 0.01F) {
            return;
        }
        float rx = (float) (-dz / far), rz = (float) (dx / far);
        VertexConsumer out = buffers.getBuffer(RenderType.eyes(BEAM));
        PoseStack.Pose at = pose.last();
        float beat = 0.9F + 0.1F * Mth.sin(time * 0.05F);
        // (a shader pack adds light as light adds up, where faint is fainter than it looks without one)
        strength *= com.marco.otherside.client.CinematicShader.irisShaders() ? 1.7F : 0.6F;
        sheet(out, at, 0.0F, 0.0F, rx, rz, radius * 1.0F, radius * 1.25F, tall, 0.92F, 0.42F, 0.46F, strength * 0.75F * beat);
        sheet(out, at, 0.0F, 0.0F, rx, rz, radius * 0.5F, radius * 0.62F, tall * 0.8F, 1.0F, 0.62F, 0.62F, strength * 0.7F * beat);
        for (int i = 0; i < 4; i++) {
            float a = i * 1.571F + time * (0.006F + 0.002F * i);
            float o = radius * (0.35F + 0.25F * Mth.sin(time * 0.013F + i * 2.0F));
            sheet(out, at, Mth.cos(a) * o, Mth.sin(a) * o, rx, rz, radius * 0.13F, radius * 0.2F, tall * (0.55F + 0.12F * i), 1.0F, 0.74F, 0.70F,
                    strength * (0.34F + 0.2F * Mth.sin(time * 0.045F + i * 1.9F)));
        }
    }

    private static void sheet(VertexConsumer out, PoseStack.Pose at, float x, float z, float rx, float rz, float w0, float w1, float tall, float r, float g, float b, float much) {
        // (a colour holds no more than 1: what is over is laid on again)
        if (much > 1.0F) {
            sheet(out, at, x, z, rx, rz, w0, w1, tall, r, g, b, Math.min(1.0F, much - 1.0F));
            much = 1.0F;
        }
        for (int c = 0; c < 8; c++) {
            int n = c < 4 ? c : 7 - c;
            boolean top = n == 1 || n == 2;
            float s = (n < 2 ? -1.0F : 1.0F) * (top ? w1 : w0);
            out.addVertex(at, x + rx * s, top ? tall : 0.0F, z + rz * s).setColor(r * much, g * much, b * much, 1.0F).setUv(n < 2 ? 0.0F : 1.0F, top ? 0.0F : 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
        }
    }

    /** A flat ring that fades out on both sides. */
    static void ring(VertexConsumer out, Matrix4f m, float y, float radius, float width, float r, float g, float b, float a) {
        if (a < 0.004F) {
            return;
        }
        for (int i = 0; i < SIDES; i++) {
            float a0 = Mth.TWO_PI * i / SIDES, a1 = Mth.TWO_PI * (i + 1) / SIDES;
            for (int half = -1; half <= 1; half += 2) {
                for (int side = 0; side < 2; side++) {
                    for (int c = 0; c < 4; c++) {
                        int n = side == 0 ? c : 3 - c;
                        boolean edge = n == 1 || n == 2;
                        float rr = Math.max(0.0F, radius + (edge ? half * width : 0.0F)), an = n < 2 ? a0 : a1;
                        out.addVertex(m, Mth.cos(an) * rr, y, Mth.sin(an) * rr).setColor(r, g, b, edge ? 0.0F : a);
                    }
                }
            }
        }
    }

    /** A soft light that faces the eye. */
    static void spot(VertexConsumer out, PoseStack.Pose at, Quaternionf facing, float x, float y, float z, float size, float r, float g, float b, float much) {
        much = Math.min(1.0F, much);
        Vector3f right = new Vector3f(size, 0.0F, 0.0F).rotate(facing), up = new Vector3f(0.0F, size, 0.0F).rotate(facing);
        for (int n = 0; n < 4; n++) {
            float h = n == 0 || n == 3 ? -1.0F : 1.0F, v = n < 2 ? -1.0F : 1.0F;
            out.addVertex(at, x + right.x * h + up.x * v, y + right.y * h + up.y * v, z + right.z * h + up.z * v).setColor(r * much, g * much, b * much, 1.0F)
                    .setUv(h < 0.0F ? 0.0F : 1.0F, v < 0.0F ? 1.0F : 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
        }
    }

    /** A wisp of mist that faces the eye (not added to what is behind it, but laid over it). */
    static void mist(VertexConsumer out, PoseStack.Pose at, Quaternionf facing, float x, float y, float z, float size, float r, float g, float b, float alpha) {
        Vector3f right = new Vector3f(size, 0.0F, 0.0F).rotate(facing), up = new Vector3f(0.0F, size, 0.0F).rotate(facing);
        for (int n = 0; n < 4; n++) {
            float h = n == 0 || n == 3 ? -1.0F : 1.0F, v = n < 2 ? -1.0F : 1.0F;
            out.addVertex(at, x + right.x * h + up.x * v, y + right.y * h + up.y * v, z + right.z * h + up.z * v).setColor(r, g, b, alpha)
                    .setUv(h < 0.0F ? 0.0F : 1.0F, v < 0.0F ? 1.0F : 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
        }
    }

    /** A petal tumbling in the air: where it is, its turn, its size. */
    static void petal(VertexConsumer out, PoseStack pose, float x, float y, float z, float turn, float size, int which, int light, float alpha) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(new Quaternionf().rotationXYZ(turn * 1.3F, turn * 0.7F + which, turn * 0.9F));
        PoseStack.Pose at = pose.last();
        float u = (which & 1) * 0.5F, v = (which >> 1 & 1) * 0.5F;
        for (int n = 0; n < 4; n++) {
            float h = n == 0 || n == 3 ? -1.0F : 1.0F, k = n < 2 ? -1.0F : 1.0F;
            out.addVertex(at, h * size, k * size, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(u + (h < 0.0F ? 0.0F : 0.5F), v + (k < 0.0F ? 0.5F : 0.0F)).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);
        }
        pose.popPose();
    }

    /** A number in [0, 1) of two others, the same each time. */
    static float seed(int i, int salt) {
        return Mth.frac(Mth.sin(i * 12.9898F + salt * 78.233F) * 43758.547F);
    }

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
