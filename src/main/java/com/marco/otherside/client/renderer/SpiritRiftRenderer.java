package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SpiritRiftEntity;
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
 * The rift: an upright tear in the air, a lens pointed at both ends, drawn without a model:
 * <ul>
 *   <li>a soft glow around it (additive);</li>
 *   <li>the other side seen through it: a dark swirl of the void texture turning slowly (translucent), with a fainter
 *       swirl turning the other way over it (additive);</li>
 *   <li>a bright crackling edge.</li>
 * </ul>
 * It opens like a cut: first a bright line drawn to its full height, then it widens; it closes the same way back.
 * Violet into the Spirit Dimension, pale gold back to the Overworld. Always full-bright; both faces drawn.
 */
public class SpiritRiftRenderer extends EntityRenderer<SpiritRiftEntity> {

    private static final ResourceLocation VOID = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/spirit_rift_void.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/spirit_rift_glow.png");
    private static final int SEGMENTS = 24; // per side of the lens
    private static final float HEIGHT = 1.2F;
    private static final float WIDTH = 0.62F;
    private static final int FULL_BRIGHT = 0xF000F0;

    public SpiritRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritRiftEntity entity) {
        return VOID;
    }

    @Override
    public void render(SpiritRiftEntity rift, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float open = rift.openness(partialTick);
        if (open <= 0.0F) {
            return;
        }
        float time = rift.tickCount + partialTick;
        boolean spirit = rift.leadsToSpirit();
        float cut = Mth.clamp(open / 0.4F, 0.0F, 1.0F);       // the line drawn to full height
        float widen = Mth.clamp((open - 0.4F) / 0.6F, 0.0F, 1.0F);
        float h = HEIGHT * cut;
        float w = Math.max(0.02F, WIDTH * widen * (1.0F + Mth.sin(time * 0.2F) * 0.04F));

        pose.pushPose();
        pose.translate(0.0F, HEIGHT, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-rift.getYRot()));
        PoseStack.Pose p = pose.last();

        int glow = spirit ? 0xFF6A26D0 : 0xFFD8A030;
        int edge = spirit ? 0xFFC8A0F8 : 0xFFF0D898;
        int voidTint = spirit ? 0xF0402060 : 0xF0604828;
        int swirl = spirit ? 0xFF7040C0 : 0xFFB08040;

        // Glow around the tear, growing with it (a faint haze while it is only a cut)
        float gw = w * 2.6F + 0.12F;
        float gh = h * 1.35F + 0.1F;
        VertexConsumer additive = buffer.getBuffer(RenderType.eyes(GLOW));
        quad(additive, p, -gw, -gh, gw, gh, 0.0F, 0.0F, 1.0F, 1.0F, scale(glow, (0.2F + 0.4F * widen) * (1.0F + 0.15F * Mth.sin(time * 0.3F))));

        if (widen > 0.0F) {
            // The other side: a dark swirl turning one way, a faint one the other way
            lens(buffer.getBuffer(RenderType.entityTranslucent(VOID)), p, w, h, time * 0.6F, voidTint, 1.0F);
            lens(buffer.getBuffer(RenderType.eyes(VOID)), p, w, h, -time * 1.1F, scale(swirl, 0.6F), 0.75F);
        }
        // The crackling edge (the whole cut while it is only a line)
        rim(buffer.getBuffer(RenderType.eyes(GLOW)), p, w, h, time, scale(edge, 0.55F + 0.45F * widen));
        pose.popPose();
        super.render(rift, entityYaw, partialTick, pose, buffer, packedLight);
    }

    /** x of the lens's edge at angle t (0 at the top, PI at the bottom): pointed at both ends. */
    private static float lensX(float t, float w) {
        float s = Mth.sin(t);
        return w * (float) Math.pow(Math.max(0.0F, s), 1.25D);
    }

    /** The lens filled with the texture, its UVs turned by {@code turn} degrees around the middle (a swirl). */
    private static void lens(VertexConsumer vc, PoseStack.Pose p, float w, float h, float turn, int color, float uvScale) {
        float cos = Mth.cos(turn * Mth.DEG_TO_RAD);
        float sin = Mth.sin(turn * Mth.DEG_TO_RAD);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < SEGMENTS; i++) {
                float t0 = Mth.PI * i / SEGMENTS;
                float t1 = Mth.PI * (i + 1) / SEGMENTS;
                float x0 = side * lensX(t0, w), y0 = Mth.cos(t0) * h;
                float x1 = side * lensX(t1, w), y1 = Mth.cos(t1) * h;
                float[] c = uv(0.0F, 0.0F, w, h, cos, sin, uvScale);
                float[] a = uv(x0, y0, w, h, cos, sin, uvScale);
                float[] b = uv(x1, y1, w, h, cos, sin, uvScale);
                vertexQuad(vc, p, color, new float[]{0.0F, 0.0F, c[0], c[1]}, new float[]{0.0F, 0.0F, c[0], c[1]},
                        new float[]{x1, y1, b[0], b[1]}, new float[]{x0, y0, a[0], a[1]});
            }
        }
    }

    /** The whole texture stretched over the lens (so the spiral fills it), turned around the middle. */
    private static float[] uv(float x, float y, float w, float h, float cos, float sin, float scale) {
        float u = x / (Math.max(w, 0.3F) * 2.0F) * scale;
        float v = y / (h * 2.0F) * scale;
        return new float[]{0.5F + u * cos - v * sin, 0.5F + u * sin + v * cos};
    }

    /** The edge: a thin bright band round the lens, its width crackling segment by segment. */
    private static void rim(VertexConsumer vc, PoseStack.Pose p, float w, float h, float time, int color) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < SEGMENTS; i++) {
                float t0 = Mth.PI * i / SEGMENTS;
                float t1 = Mth.PI * (i + 1) / SEGMENTS;
                float j0 = 0.035F + 0.03F * Mth.abs(Mth.sin(time * 0.9F + i * 1.7F + side));
                float j1 = 0.035F + 0.03F * Mth.abs(Mth.sin(time * 0.9F + (i + 1) * 1.7F + side));
                float x0 = side * lensX(t0, w), y0 = Mth.cos(t0) * h;
                float x1 = side * lensX(t1, w), y1 = Mth.cos(t1) * h;
                vertexQuad(vc, p, color, new float[]{x0 - side * j0, y0, 0.5F, 0.5F}, new float[]{x0 + side * j0, y0, 0.5F, 0.5F},
                        new float[]{x1 + side * j1, y1, 0.5F, 0.5F}, new float[]{x1 - side * j1, y1, 0.5F, 0.5F});
            }
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        vertexQuad(vc, p, color, new float[]{x0, y0, u0, v1}, new float[]{x1, y0, u1, v1}, new float[]{x1, y1, u1, v0}, new float[]{x0, y1, u0, v0});
    }

    /** One quad in the rift's plane (x across, y up), both windings so it shows from either side. */
    private static void vertexQuad(VertexConsumer vc, PoseStack.Pose p, int color, float[] a, float[] b, float[] c, float[] d) {
        float[][] order = {a, b, c, d, d, c, b, a};
        for (float[] v : order) {
            vc.addVertex(p, v[0], v[1], 0.0F).setColor(color).setUv(v[2], v[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(FULL_BRIGHT).setNormal(p, 0.0F, 0.0F, 1.0F);
        }
    }

    /** Colour with its RGB scaled (additive layers have no alpha). */
    private static int scale(int argb, float f) {
        int r = (int) ((argb >> 16 & 255) * f);
        int g = (int) ((argb >> 8 & 255) * f);
        int b = (int) ((argb & 255) * f);
        return argb & 0xFF000000 | Mth.clamp(r, 0, 255) << 16 | Mth.clamp(g, 0, 255) << 8 | Mth.clamp(b, 0, 255);
    }
}
