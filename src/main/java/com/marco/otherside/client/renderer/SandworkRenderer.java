package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.entity.SandworkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 1.98.0: the Dune Guardian's {@link SandworkEntity}: seals of light on the ground (where a blow will land, filling as it
 * comes), the ring that runs out, the obelisks (stone, their signs shining), the crescents, the feathers and the burnt sand.
 */
public class SandworkRenderer extends EntityRenderer<SandworkEntity> {

    private static final ResourceLocation OBELISK = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_obelisk.png");
    private static final ResourceLocation OBELISK_GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/dune_obelisk_glow.png");
    private static final int GOLD = 0xFFD257;
    private static final int EMBER = 0xFF6420;

    public SandworkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SandworkEntity entity) {
        return OBELISK;
    }

    @Override
    public void render(SandworkEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        float t = entity.tickCount + partial;
        int c = entity.ember() ? EMBER : GOLD;
        boolean shadow = CinematicShader.irisShadowPass();
        stack.pushPose();
        if (entity.kind() == SandworkEntity.Kind.OBELISK) {
            this.obelisk(entity, t, c, stack, buffers, light, shadow);
        } else if (!shadow) {
            VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = stack.last().pose();
            switch (entity.kind()) {
                case MARK -> {
                    float warm = Mth.clamp(t / Math.max(1, entity.warm()), 0.0F, 1.0F);
                    // it turns red as it locks
                    boolean locked = t >= entity.warm();
                    seal(out, stack, entity.size() * Math.min(1.0F, 0.4F + t * 0.12F), t, locked ? 0xFF4414 : c, locked ? 0.75F + 0.25F * Mth.sin(t * 2.2F) : 0.85F, warm);
                    Light.wall(out, m, 0.05F, 3.0F, entity.size(), entity.size() * 0.98F, locked ? 0xFF4414 : c, 0.22F * warm, 0.0F);
                }
                case WAVE -> {
                    float r = t * SandworkEntity.WAVE_SPEED;
                    float fade = Mth.clamp((entity.size() - r) / 2.0F, 0.0F, 1.0F);
                    Light.ring(out, m, 0.06F, Math.max(0.0F, r - 1.6F), r, c, 0.0F, 0.85F * fade);
                    Light.wall(out, m, 0.03F, 0.75F, r, r + 0.12F, c, 0.8F * fade, 0.0F);
                    Light.wall(out, m, 0.03F, 0.3F, r - 0.05F, r, 0xFFF4D0, 0.8F * fade, 0.0F);
                }
                case CRESCENT -> crescent(entity, t, partial, c, stack, out);
                case FEATHER -> feather(entity, t, partial, c, stack, out);
                case SCORCH -> {
                    float left = Mth.clamp((entity.life() - t) / 25.0F, 0.0F, 1.0F);
                    Light.ring(out, m, 0.02F, 0.0F, entity.size(), 0xFF5A10, 0.55F * left * (0.8F + 0.2F * Mth.sin(t * 0.7F + entity.getId())), 0.0F);
                    Light.ring(out, m, 0.03F, 0.0F, entity.size() * 0.4F, 0xFFC860, 0.5F * left, 0.0F);
                }
                default -> {
                }
            }
        }
        stack.popPose();
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** A seal of the sun on the ground: two rings, the rays between, a disc within that fills ({@code full}, 0..1). */
    static void seal(VertexConsumer out, PoseStack stack, float r, float t, int c, float alpha, float full) {
        stack.pushPose();
        stack.translate(0.0F, 0.05F, 0.0F);
        Matrix4f still = stack.last().pose();
        Light.ring(out, still, 0.0F, r * 0.94F, r, c, 0.9F * alpha, 0.9F * alpha);
        Light.ring(out, still, 0.0F, r * 0.70F, r * 0.735F, c, 0.8F * alpha, 0.8F * alpha);
        // what has filled: from the middle out
        Light.ring(out, still, -0.01F, 0.0F, r * full, c, 0.10F * alpha, 0.34F * alpha);
        stack.pushPose();
        stack.mulPose(Axis.YP.rotation(t * 0.045F));
        Matrix4f m = stack.last().pose();
        for (int i = 0; i < 12; i++) {
            Light.kite(out, m, 0.005F, Mth.TWO_PI * i / 12.0F, r * 0.74F, r * 0.79F, r * 0.93F, r * 0.05F, c, 0.8F * alpha);
        }
        stack.popPose();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotation(-t * 0.03F));
        m = stack.last().pose();
        // the inner star
        for (int i = 0; i < 8; i++) {
            Light.kite(out, m, 0.01F, Mth.TWO_PI * i / 8.0F, r * 0.16F, r * 0.26F, r * (i % 2 == 0 ? 0.68F : 0.46F), r * 0.055F, c, 0.7F * alpha);
        }
        Light.ring(out, m, 0.01F, r * 0.10F, r * 0.15F, 0xFFF4D0, 0.9F * alpha, 0.9F * alpha);
        stack.popPose();
        stack.popPose();
    }

    private static void crescent(SandworkEntity e, float t, float partial, int c, PoseStack stack, VertexConsumer out) {
        float in = Mth.clamp(t / 3.0F, 0.0F, 1.0F) * Mth.clamp((e.life() - t) / 5.0F, 0.0F, 1.0F);
        stack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        stack.translate(0.0F, 0.85F, 0.0F);
        stack.mulPose(Axis.ZP.rotationDegrees(12.0F));
        float half = e.size() * (0.6F + 0.4F * in) * 1.25F;
        int n = 18;
        for (int layer = 0; layer < 3; layer++) {
            Matrix4f m = stack.last().pose();
            float thick = layer == 0 ? 1.15F : layer == 1 ? 0.6F : 0.22F;
            int color = layer == 2 ? 0xFFFCEC : layer == 1 ? 0xFFE9A0 : c;
            float alpha = (layer == 0 ? 0.45F : layer == 1 ? 0.7F : 1.0F) * in;
            float tilt = layer == 0 ? 0.28F : 0.0F;
            for (int i = 0; i < n; i++) {
                float a = Mth.PI * i / n;
                float b = Mth.PI * (i + 1) / n;
                float wa = Mth.sin(a) * thick;
                float wb = Mth.sin(b) * thick;
                // the front edge bows forward (+z here), the back one less
                float ax = -Mth.cos(a) * half;
                float bx = -Mth.cos(b) * half;
                float az = Mth.sin(a) * half * 0.75F;
                float bz = Mth.sin(b) * half * 0.75F;
                Light.quad(out, m, color, new float[]{ax, 0.0F, az, alpha}, new float[]{bx, 0.0F, bz, alpha},
                        new float[]{bx * 0.96F, tilt * wb, bz - wb, layer == 2 ? alpha : 0.0F}, new float[]{ax * 0.96F, tilt * wa, az - wa, layer == 2 ? alpha : 0.0F});
            }
        }
    }

    private static void feather(SandworkEntity e, float t, float partial, int c, PoseStack stack, VertexConsumer out) {
        boolean stuck = e.stuck() >= 0;
        float since = t - e.stuck();
        stack.translate(0.0F, 0.25F, 0.0F);
        stack.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        stack.mulPose(Axis.XP.rotationDegrees(e.getXRot() + (stuck ? 9.0F * Mth.sin(since * 1.9F) * (float) Math.exp(-since * 0.22F) : 0.0F)));
        stack.mulPose(Axis.ZP.rotationDegrees(stuck ? 45.0F : t * 24.0F));
        float hot = stuck && e.ember() ? Mth.clamp(since / 22.0F, 0.0F, 1.0F) : 0.0F;
        float fade = stuck && !e.ember() ? Mth.clamp((e.life() - t) / 8.0F, 0.0F, 1.0F) : 1.0F;
        for (int turn = 0; turn < 2; turn++) {
            Matrix4f m = stack.last().pose();
            int body = hot > 0.0F && (int) (t * (0.3F + hot)) % 2 == 0 ? 0xFFF0C0 : c;
            // the vane, a narrow leaf along +z (the way it flies), notched; then its quill, white
            Light.quad(out, m, body, new float[]{0.0F, 0.0F, 0.62F, fade}, new float[]{0.13F, 0.0F, 0.18F, fade}, new float[]{0.09F, 0.0F, -0.42F, fade}, new float[]{0.0F, 0.0F, -0.36F, fade});
            Light.quad(out, m, body, new float[]{0.0F, 0.0F, 0.62F, fade}, new float[]{-0.13F, 0.0F, 0.18F, fade}, new float[]{-0.09F, 0.0F, -0.42F, fade}, new float[]{0.0F, 0.0F, -0.36F, fade});
            Light.quad(out, m, 0x2FA79A, new float[]{0.09F, 0.001F, -0.42F, fade}, new float[]{0.0F, 0.001F, -0.36F, fade}, new float[]{0.0F, 0.001F, -0.56F, fade}, new float[]{0.05F, 0.001F, -0.60F, fade});
            Light.quad(out, m, 0xFFFCEC, new float[]{0.015F, 0.004F, 0.6F, fade}, new float[]{0.015F, 0.004F, -0.7F, fade}, new float[]{-0.015F, 0.004F, -0.7F, fade}, new float[]{-0.015F, 0.004F, 0.6F, fade});
            if (!stuck) {
                // the streak behind it
                Light.quad(out, m, c, new float[]{0.06F, 0.0F, -0.5F, 0.5F}, new float[]{-0.06F, 0.0F, -0.5F, 0.5F}, new float[]{0.0F, 0.0F, -2.4F, 0.0F}, new float[]{0.0F, 0.0F, -2.4F, 0.0F});
            }
            stack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }

    // --- The obelisk

    private void obelisk(SandworkEntity e, float t, int c, PoseStack stack, MultiBufferSource buffers, int light, boolean shadow) {
        float since = t - e.warm();
        if (since < 3.0F && !shadow) {
            float warm = Mth.clamp(t / Math.max(1, e.warm()), 0.0F, 1.0F);
            VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            seal(out, stack, e.size() * Math.min(1.0F, 0.4F + t * 0.12F), t + e.getId(), warm > 0.75F ? 0xFF4414 : c, 0.9F * Mth.clamp(1.0F - since / 3.0F, 0.0F, 1.0F), warm);
        }
        float up = e.raised(t);
        if (since < 0.0F || up <= 0.0F) {
            return;
        }
        // it shakes as it comes and as it goes
        float shake = since < 6.0F ? 1.0F - since / 6.0F : t > e.life() - SandworkEntity.SINK ? 0.6F : 0.0F;
        stack.translate(Mth.sin(t * 5.1F) * 0.05F * shake, (up - 1.0F) * (SandworkEntity.OBELISK_HEIGHT + 0.3F), Mth.cos(t * 4.3F) * 0.05F * shake);
        stack.mulPose(Axis.YP.rotationDegrees((e.getId() % 4) * 90.0F));
        prism(stack, buffers.getBuffer(RenderType.entityCutout(OBELISK)), light, 0xFFFFFFFF);
        if (!shadow) {
            float pulse = 0.55F + 0.25F * Mth.sin(t * 0.25F) + Math.max(0.0F, 1.0F - since / 10.0F);
            int v = (int) (255.0F * Mth.clamp(pulse, 0.0F, 1.0F));
            int color = e.ember() ? 0xFF000000 | v << 16 | v * 2 / 5 << 8 | v / 8 : 0xFF000000 | v * 9 / 10 << 16 | v << 8 | v * 4 / 5;
            prism(stack, buffers.getBuffer(RenderType.eyes(OBELISK_GLOW)), LightTexture.FULL_BRIGHT, color);
        }
    }

    /** The stone: four faces leaning in, and a golden point (texture 32 x 96: the shaft 0..80, the point 80..96). */
    private static void prism(PoseStack stack, VertexConsumer out, int light, int color) {
        float h = SandworkEntity.OBELISK_HEIGHT - 0.75F;
        float low = 0.74F;
        float high = 0.5F;
        for (int i = 0; i < 4; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(90.0F * i));
            var pose = stack.last();
            vertex(out, pose, -low, -0.3F, low, 0.0F, 80 / 96.0F, light, color, 0.06F, 1.0F);
            vertex(out, pose, low, -0.3F, low, 1.0F, 80 / 96.0F, light, color, 0.06F, 1.0F);
            vertex(out, pose, high, h, high, 1.0F, 0.0F, light, color, 0.06F, 1.0F);
            vertex(out, pose, -high, h, high, 0.0F, 0.0F, light, color, 0.06F, 1.0F);
            vertex(out, pose, -high, h, high, 0.0F, 1.0F, light, color, 0.6F, 0.8F);
            vertex(out, pose, high, h, high, 1.0F, 1.0F, light, color, 0.6F, 0.8F);
            vertex(out, pose, 0.0F, h + 0.75F, 0.0F, 0.5F, 80 / 96.0F, light, color, 0.6F, 0.8F);
            vertex(out, pose, 0.0F, h + 0.75F, 0.0F, 0.5F, 80 / 96.0F, light, color, 0.6F, 0.8F);
            stack.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, int color, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, ny, nz);
    }
}
