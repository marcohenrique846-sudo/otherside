package com.marco.otherside.client.renderer;

import com.marco.otherside.block.SoulAltarBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 1.75.0: the Soul Altar's picture over its model: the glowing circle turning on its top, six little souls going round it
 * with tails of light, the candle flames at the corners and the piece of armor floating over the middle. In a rite the
 * souls speed up and spiral in and up into the piece, a column of light rises and a ring bursts out at the end.
 */
public class SoulAltarRenderer implements BlockEntityRenderer<SoulAltarBlockEntity> {

    private static final float TOP = 12.0F / 16.0F;
    public static final int SOULS = 6;

    public SoulAltarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulAltarBlockEntity altar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (altar.getLevel() == null) {
            return;
        }
        float time = (altar.getLevel().getGameTime() % 24000L) + partialTick + (altar.getBlockPos().asLong() & 127L);
        float rite = altar.riteAge(partialTick);
        float k = rite < 0.0F ? 0.0F : Mth.clamp(rite / SoulAltarBlockEntity.RITE_TICKS, 0.0F, 1.0F);
        ItemStack armor = altar.getArmor();

        if (!armor.isEmpty()) {
            pose.pushPose();
            float rise = ease(k) * 0.45F;
            pose.translate(0.5D, TOP + 0.45D + Mth.sin(time * 0.08F) * 0.04D + rise, 0.5D);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F + k * k * 900.0F));
            pose.scale(0.62F, 0.62F, 0.62F);
            Minecraft.getInstance().getItemRenderer().renderStatic(armor, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, altar.getLevel(), 0);
            pose.popPose();
        }

        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        float bright = 0.55F + 0.15F * Mth.sin(time * 0.11F) + 0.45F * k;
        // the circle on the top: two rings, a six-pointed star and ticks round it, turning
        float spin = time * 0.012F + k * k * 5.0F;
        float y = TOP + 0.004F;
        ring(out, m, y, 0.36F, 0.014F, spin, 0.4F, 0.92F, 1.0F, bright);
        ring(out, m, y + 0.001F, 0.27F, 0.008F, -spin, 0.75F, 0.97F, 1.0F, bright * 0.8F);
        for (int i = 0; i < 6; i++) {
            float a0 = spin + i * Mth.TWO_PI / 6.0F;
            float a1 = spin + (i + 2) * Mth.TWO_PI / 6.0F;
            line(out, m, 0.5F + Mth.cos(a0) * 0.27F, y + 0.002F, 0.5F + Mth.sin(a0) * 0.27F,
                    0.5F + Mth.cos(a1) * 0.27F, y + 0.002F, 0.5F + Mth.sin(a1) * 0.27F, 0.006F, 0.5F, 0.9F, 1.0F, bright * 0.75F);
        }
        for (int i = 0; i < 18; i++) {
            float a = -spin * 1.6F + i * Mth.TWO_PI / 18.0F;
            float r1 = i % 3 == 0 ? 0.43F : 0.4F;
            line(out, m, 0.5F + Mth.cos(a) * 0.375F, y, 0.5F + Mth.sin(a) * 0.375F, 0.5F + Mth.cos(a) * r1, y,
                    0.5F + Mth.sin(a) * r1, 0.006F, 0.8F, 1.0F, 1.0F, bright * 0.7F);
        }
        if (rite >= 0.0F) {
            // a column of light rising through the piece, and a ring thrown out as the rite ends
            float height = 0.2F + 1.5F * ease(k);
            for (int i = 0; i < 16; i++) {
                float a0 = spin + i * Mth.TWO_PI / 16.0F;
                float a1 = a0 + Mth.TWO_PI / 16.0F;
                float r = 0.3F - 0.12F * k;
                quad(out, m, 0.5F + Mth.cos(a0) * r, y, 0.5F + Mth.sin(a0) * r, 0.28F * k, 0.5F + Mth.cos(a1) * r, y,
                        0.5F + Mth.sin(a1) * r, 0.28F * k, 0.5F + Mth.cos(a1) * r * 0.6F, y + height, 0.5F + Mth.sin(a1) * r * 0.6F, 0.0F,
                        0.5F + Mth.cos(a0) * r * 0.6F, y + height, 0.5F + Mth.sin(a0) * r * 0.6F, 0.0F, 0.6F, 0.95F, 1.0F);
            }
            if (k > 0.82F) {
                float burst = (k - 0.82F) / 0.18F;
                ring(out, m, TOP + 0.5F, 0.2F + burst * 1.1F, 0.05F * (1.0F - burst) + 0.005F, spin, 1.0F, 0.95F, 0.7F, 1.0F - burst);
            }
        }
        // the candle flames on the four corner posts
        Quaternionf face = Minecraft.getInstance().getBlockEntityRenderDispatcher().camera.rotation();
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 1.75F / 16.0F : 14.25F / 16.0F;
            float z = i < 2 ? 1.75F / 16.0F : 14.25F / 16.0F;
            float flick = 0.85F + 0.15F * Mth.sin(time * 0.9F + i * 2.1F);
            glow(out, pose, face, x, 15.9F / 16.0F, z, 0.045F * flick, 0.8F, 1.0F, 1.0F, 0.35F, 0.85F, 1.0F, 0.9F);
        }
        // the souls going round the circle: head and a tail of where they were; in the rite faster, inward and up
        for (int i = 0; i < SOULS; i++) {
            float[] head = soul(i, time, k);
            float[] prev = head;
            for (int t = 1; t <= 8; t++) {
                float back = t * (1.1F - 0.5F * k);
                float[] p = soul(i, time - back, rite < 0.0F ? 0.0F : Mth.clamp((rite - back) / SoulAltarBlockEntity.RITE_TICKS, 0.0F, 1.0F));
                float a0 = 0.75F * (1.0F - (t - 1) / 8.0F);
                float a1 = 0.75F * (1.0F - t / 8.0F);
                float w = 0.022F * (1.0F - t / 10.0F);
                quad(out, m, prev[0], prev[1] - w, prev[2], a0, prev[0], prev[1] + w, prev[2], a0, p[0], p[1] + w * 0.7F, p[2], a1,
                        p[0], p[1] - w * 0.7F, p[2], a1, 0.35F, 0.88F, 1.0F);
                prev = p;
            }
            glow(out, pose, face, head[0], head[1], head[2], 0.062F + 0.012F * Mth.sin(time * 0.3F + i), 0.9F, 1.0F, 1.0F,
                    0.3F, 0.85F, 1.0F, 0.95F);
        }
    }

    /** Where soul {@code i} is at {@code time}, {@code k} of the way through a rite: {x, y, z} in the block. */
    public static float[] soul(int i, float time, float k) {
        // each at its own pace and height, so they never move as one
        float a = time * (0.07F + 0.006F * (i % 3)) + i * Mth.TWO_PI / SOULS + k * k * 14.0F;
        float r = Mth.lerp(ease(k), 0.33F + 0.03F * Mth.sin(time * 0.05F + i * 1.7F), 0.04F);
        float y = TOP + 0.13F + 0.07F * Mth.sin(time * 0.11F + i * 2.3F) + ease(k) * 0.75F;
        return new float[]{0.5F + Mth.cos(a) * r, y, 0.5F + Mth.sin(a) * r};
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** A soft round light facing the camera: a bright heart fading to the edge. */
    private static void glow(VertexConsumer out, PoseStack pose, Quaternionf face, float x, float y, float z, float r, float cr,
                             float cg, float cb, float er, float eg, float eb, float alpha) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(face);
        Matrix4f m = pose.last().pose();
        int sides = 10;
        for (int i = 0; i < sides; i++) {
            float a0 = Mth.TWO_PI * i / sides;
            float a1 = Mth.TWO_PI * (i + 1) / sides;
            // the heart
            vertex(out, m, 0.0F, 0.0F, 0.0F, cr, cg, cb, alpha);
            vertex(out, m, Mth.cos(a0) * r * 0.45F, Mth.sin(a0) * r * 0.45F, 0.0F, er, eg, eb, alpha * 0.8F);
            vertex(out, m, Mth.cos(a1) * r * 0.45F, Mth.sin(a1) * r * 0.45F, 0.0F, er, eg, eb, alpha * 0.8F);
            vertex(out, m, 0.0F, 0.0F, 0.0F, cr, cg, cb, alpha);
            // the halo
            vertex(out, m, Mth.cos(a0) * r * 0.45F, Mth.sin(a0) * r * 0.45F, 0.0F, er, eg, eb, alpha * 0.8F);
            vertex(out, m, Mth.cos(a0) * r, Mth.sin(a0) * r, 0.0F, er, eg, eb, 0.0F);
            vertex(out, m, Mth.cos(a1) * r, Mth.sin(a1) * r, 0.0F, er, eg, eb, 0.0F);
            vertex(out, m, Mth.cos(a1) * r * 0.45F, Mth.sin(a1) * r * 0.45F, 0.0F, er, eg, eb, alpha * 0.8F);
        }
        pose.popPose();
    }

    private static void ring(VertexConsumer out, Matrix4f m, float y, float radius, float width, float spin, float r, float g, float b, float a) {
        int sides = 32;
        for (int i = 0; i < sides; i++) {
            float a0 = spin + Mth.TWO_PI * i / sides;
            float a1 = spin + Mth.TWO_PI * (i + 1) / sides;
            quad(out, m, 0.5F + Mth.cos(a0) * (radius - width), y, 0.5F + Mth.sin(a0) * (radius - width), a,
                    0.5F + Mth.cos(a0) * (radius + width), y, 0.5F + Mth.sin(a0) * (radius + width), a,
                    0.5F + Mth.cos(a1) * (radius + width), y, 0.5F + Mth.sin(a1) * (radius + width), a,
                    0.5F + Mth.cos(a1) * (radius - width), y, 0.5F + Mth.sin(a1) * (radius - width), a, r, g, b);
        }
    }

    /** A thin flat strip on a level plane from one point to another. */
    private static void line(VertexConsumer out, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float width,
                             float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4F) {
            return;
        }
        float sx = -dz / len * width;
        float sz = dx / len * width;
        quad(out, m, x0 + sx, y0, z0 + sz, a, x1 + sx, y1, z1 + sz, a, x1 - sx, y1, z1 - sz, a, x0 - sx, y0, z0 - sz, a, r, g, b);
    }

    /** A quad with an alpha per corner, seen from both sides. */
    private static void quad(VertexConsumer out, Matrix4f m, float ax, float ay, float az, float aa, float bx, float by, float bz,
                             float ba, float cx, float cy, float cz, float ca, float dx, float dy, float dz, float da,
                             float r, float g, float b) {
        vertex(out, m, ax, ay, az, r, g, b, aa);
        vertex(out, m, bx, by, bz, r, g, b, ba);
        vertex(out, m, cx, cy, cz, r, g, b, ca);
        vertex(out, m, dx, dy, dz, r, g, b, da);
        vertex(out, m, dx, dy, dz, r, g, b, da);
        vertex(out, m, cx, cy, cz, r, g, b, ca);
        vertex(out, m, bx, by, bz, r, g, b, ba);
        vertex(out, m, ax, ay, az, r, g, b, aa);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        out.addVertex(m, x, y, z).setColor(r, g, b, Mth.clamp(a, 0.0F, 1.0F));
    }

    @Override
    public AABB getRenderBoundingBox(SoulAltarBlockEntity altar) {
        return new AABB(altar.getBlockPos()).inflate(1.0D, 2.0D, 1.0D);
    }
}
