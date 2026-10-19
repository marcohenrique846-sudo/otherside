package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.FairyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Fairy as a spirit orb, drawn without a model:
 * <ul>
 *   <li>a bright swirling core inside a translucent shell, each spinning on its own tilted axis;</li>
 *   <li>two thin rings orbiting it on crossed axes;</li>
 *   <li>a soft halo that always faces the camera and pulses;</li>
 *   <li>sparkle motes circling it.</li>
 * </ul>
 * Everything spins faster and glows harder while its owner is flying. The halo, shell, rings and motes are additive
 * (they only add light), the core is translucent so it reads in daylight too. Always full-bright.
 * <p>
 * The Dark Fairy (level 2) is drawn in a darker tone: a dusky core wrapped in a translucent shadow sphere, violet
 * light instead of pink and blue.
 */
public class FairyRenderer extends EntityRenderer<FairyEntity> {

    private static final ResourceLocation ORB = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/fairy_orb.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/fairy_glow.png");
    private static final RenderType CORE = RenderType.entityTranslucent(ORB);
    private static final RenderType SHELL = RenderType.eyes(ORB);
    private static final RenderType LIGHT = RenderType.eyes(GLOW);
    private static final int FULL_BRIGHT = 0xF000F0;
    /** Centre of the orb above the entity's feet. */
    private static final float CENTER = 0.3F;
    private static final int[] MOTE_COLORS = {0xFFFFA8F0, 0xFF8FF0FF, 0xFFFFF6A8, 0xFFC9A8FF};
    private static final int[] DARK_MOTE_COLORS = {0xFF9A3CFF, 0xFF5A1E9A, 0xFFC04080, 0xFF6A40C0};

    public FairyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.15F;
        this.shadowStrength = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(FairyEntity entity) {
        return ORB;
    }

    @Override
    public void render(FairyEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = entity.tickCount + partialTick;
        boolean blessing = entity.isGrantingFlight();
        boolean dark = entity.isDark();
        boolean resting = entity.isInSittingPose();
        float spin = blessing ? 2.4F : 1.0F;
        float pulse = 1.0F + Mth.sin(time * (blessing ? 0.45F : 0.2F)) * 0.08F;
        float hurt = entity.hurtTime > 0 ? 0.6F : 1.0F;

        poseStack.pushPose();
        float bob = resting ? 0.0F : Mth.sin(time * 0.15F) * 0.06F;
        poseStack.translate(0.0F, CENTER + bob, 0.0F);

        // Halo: camera-facing soft glow, bigger and brighter during the blessing
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        float halo = (blessing ? 0.75F : 0.55F) * pulse;
        int haloColor = dark ? (blessing ? 0xFF8A3CE0 : 0xFF5A2A9A) : (blessing ? 0xFFFFC8F8 : 0xFFB8A8FF);
        billboard(poseStack, buffer.getBuffer(LIGHT), halo, tint(haloColor, 0.75F * hurt), 0.0F, 0.0F, 1.0F, 1.0F);

        // White-hot heart, pulsing with the orb: drawn just outside the core on both sides of the view axis
        // (the core writes depth, so whichever copy is on the camera's side shows through)
        for (float side : new float[]{0.16F, -0.16F}) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, side * pulse);
            billboard(poseStack, buffer.getBuffer(LIGHT), 0.15F * pulse, tint(dark ? 0xFFD8A0FF : 0xFFFFFFFF, (dark ? 0.6F : 0.8F) * hurt), 0.0F, 0.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        poseStack.popPose();

        // Core and shell, spinning on different tilted axes
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(20.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 6.0F * spin));
        sphere(poseStack, buffer.getBuffer(CORE), 0.13F * pulse, dark ? tint(0xFF3A1A58, 0.95F * hurt) : tint(0xFFFFFFFF, 0.92F * hurt), 0.0F);
        if (dark) {
            // A smoky shadow around the core (translucent, so it darkens instead of adding light): reads dark in daylight
            sphere(poseStack, buffer.getBuffer(CORE), 0.19F * pulse, tint(0xA0100618, 0.9F * hurt), 0.0F);
        }
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(-25.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 3.5F * spin));
        sphere(poseStack, buffer.getBuffer(SHELL), 0.2F * pulse, tint(dark ? 0xFF7A3AC0 : 0xFFC8E8FF, (dark ? 0.6F : 0.8F) * hurt), time * 0.004F * spin);
        poseStack.popPose();

        // Two rings on crossed axes
        VertexConsumer light = buffer.getBuffer(LIGHT);
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(70.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * 5.0F * spin));
        ring(poseStack, light, 0.3F, 0.012F, tint(dark ? 0xFF9A3CFF : 0xFFFFA8F0, 0.9F * hurt));
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(60.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-time * 4.0F * spin));
        ring(poseStack, light, 0.36F, 0.01F, tint(dark ? 0xFFC04080 : 0xFF8FF0FF, 0.8F * hurt));
        poseStack.popPose();

        // Sparkle motes circling at different heights and speeds
        int motes = blessing ? 8 : 5;
        for (int i = 0; i < motes; i++) {
            float a = time * (0.08F + i * 0.013F) * spin + i * Mth.TWO_PI / motes;
            float r = 0.34F + 0.08F * Mth.sin(time * 0.1F + i);
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * r, Mth.sin(time * 0.12F + i * 1.7F) * 0.18F, Mth.sin(a) * r);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            float twinkle = 0.5F + 0.5F * Mth.sin(time * 0.6F + i * 2.1F);
            int[] colors = dark ? DARK_MOTE_COLORS : MOTE_COLORS;
            billboard(poseStack, light, 0.05F + 0.03F * twinkle, tint(colors[i % colors.length], (0.5F + 0.5F * twinkle) * hurt),
                    0.0F, 0.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(FairyEntity entity, net.minecraft.core.BlockPos pos) {
        return 15;
    }

    /** ARGB colour with alpha scaled by {@code alpha}; for additive layers the RGB is scaled too (alpha is ignored there). */
    private static int tint(int argb, float alpha) {
        int a = (int) ((argb >>> 24) * Mth.clamp(alpha, 0.0F, 1.0F));
        int r = (int) ((argb >> 16 & 255) * alpha);
        int g = (int) ((argb >> 8 & 255) * alpha);
        int b = (int) ((argb & 255) * alpha);
        return a << 24 | Mth.clamp(r, 0, 255) << 16 | Mth.clamp(g, 0, 255) << 8 | Mth.clamp(b, 0, 255);
    }

    /** UV sphere of {@code radius}; the texture wraps around it once, scrolled sideways by {@code scroll}. */
    private static void sphere(PoseStack poseStack, VertexConsumer consumer, float radius, int color, float scroll) {
        int stacks = 8;
        int slices = 12;
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < stacks; i++) {
            float t0 = Mth.PI * i / stacks;
            float t1 = Mth.PI * (i + 1) / stacks;
            for (int j = 0; j < slices; j++) {
                float p0 = Mth.TWO_PI * j / slices;
                float p1 = Mth.TWO_PI * (j + 1) / slices;
                float u0 = j / (float) slices + scroll;
                float u1 = (j + 1) / (float) slices + scroll;
                float v0 = i / (float) stacks;
                float v1 = (i + 1) / (float) stacks;
                quad(consumer, pose, color,
                        spherePoint(radius, t0, p0, u0, v0), spherePoint(radius, t1, p0, u0, v1),
                        spherePoint(radius, t1, p1, u1, v1), spherePoint(radius, t0, p1, u1, v0));
            }
        }
    }

    /** x, y, z, u, v of a point on the sphere (the normal is the position divided by the radius). */
    private static float[] spherePoint(float radius, float theta, float phi, float u, float v) {
        return new float[]{Mth.sin(theta) * Mth.cos(phi) * radius, Mth.cos(theta) * radius, Mth.sin(theta) * Mth.sin(phi) * radius, u, v};
    }

    /** Flat ring (a thin band in the XY plane) of the given radius and half width; samples the glow's bright centre. */
    private static void ring(PoseStack poseStack, VertexConsumer consumer, float radius, float halfWidth, int color) {
        int segments = 32;
        PoseStack.Pose pose = poseStack.last();
        float in = radius - halfWidth;
        float out = radius + halfWidth;
        for (int i = 0; i < segments; i++) {
            float a0 = Mth.TWO_PI * i / segments;
            float a1 = Mth.TWO_PI * (i + 1) / segments;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(consumer, pose, color,
                    new float[]{c0 * in, s0 * in, 0.0F, 0.5F, 0.5F}, new float[]{c0 * out, s0 * out, 0.0F, 0.5F, 0.5F},
                    new float[]{c1 * out, s1 * out, 0.0F, 0.5F, 0.5F}, new float[]{c1 * in, s1 * in, 0.0F, 0.5F, 0.5F});
        }
    }

    /** Square in the XY plane of half size {@code size} (callers rotate it toward the camera). */
    private static void billboard(PoseStack poseStack, VertexConsumer consumer, float size, int color, float u0, float v0, float u1, float v1) {
        quad(consumer, poseStack.last(), color,
                new float[]{-size, -size, 0.0F, u0, v1}, new float[]{size, -size, 0.0F, u1, v1},
                new float[]{size, size, 0.0F, u1, v0}, new float[]{-size, size, 0.0F, u0, v0});
    }

    /** One quad, emitted with both windings so it shows from either side (the glow layer culls back faces). */
    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int color, float[] a, float[] b, float[] c, float[] d) {
        float[][] order = {a, b, c, d, d, c, b, a};
        for (float[] p : order) {
            float len = Mth.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            float nx = len > 1.0E-4F ? p[0] / len : 0.0F;
            float ny = len > 1.0E-4F ? p[1] / len : 1.0F;
            float nz = len > 1.0E-4F ? p[2] / len : 0.0F;
            vertex(consumer, pose, p[0], p[1], p[2], p[3], p[4], color, nx, ny, nz);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color,
                               float nx, float ny, float nz) {
        consumer.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
