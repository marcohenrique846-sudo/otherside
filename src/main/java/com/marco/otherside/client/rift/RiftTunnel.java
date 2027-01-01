package com.marco.otherside.client.rift;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * Inside the light: a tunnel of rose that winds away to a white end, its walls streaming past, and the one who falls a little ahead of the
 * eye, spread on the wind, turning slowly. It is a picture of its own laid over the screen, with its own depth, not a place in the world:
 * so there is no land to wait for, and the change of worlds goes on behind it ({@link RiftScreen} draws the same).
 */
final class RiftTunnel {

    private static final ResourceLocation WALL = ResourceLocation.fromNamespaceAndPath(com.marco.otherside.OtherSide.MODID, "textures/entity/rift/tunnel.png");
    private static final int SIDES = 28;
    private static final int RINGS = 34;
    private static final float LONG = 150.0F;
    /** The pale rose everything ends in, and its violet sister on the way home. */
    static final int WHITE = 0xFFEDE8;
    static final int WHITE_HOME = 0xF6ECFF;

    private RiftTunnel() {
    }

    /**
     * @param t     ticks since it was entered
     * @param along how far through it, 0 to 1 (its end grows)
     * @param white how much of the screen has gone white
     */
    static void draw(GuiGraphics g, float t, float along, float white, boolean toEden, @Nullable AbstractClientPlayer player, float partial) {
        int paper = toEden ? WHITE : WHITE_HOME;
        if (white < 0.995F) {
            g.flush();
            Minecraft mc = Minecraft.getInstance();
            RenderSystem.backupProjectionMatrix();
            float fov = Mth.lerp(RiftGlow.smooth(along), 68.0F, 96.0F) * Mth.DEG_TO_RAD;
            RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective(fov, mc.getWindow().getWidth() / (float) Math.max(1, mc.getWindow().getHeight()), 0.05F, 400.0F),
                    VertexSorting.DISTANCE_TO_ORIGIN);
            Matrix4fStack view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            view.identity();
            view.rotateZ((t * 0.28F + 5.0F * Mth.sin(t * 0.05F)) * Mth.DEG_TO_RAD);
            view.translate(0.12F * Mth.sin(t * 0.9F) * along, 0.10F * Mth.sin(t * 1.3F) * along, 0.0F);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            walls(t, along, toEden);
            if (player != null) {
                body(mc, player, t, along, partial);
            }
            near(t, along, toEden);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            Lighting.setupFor3DItems();
        }
        if (white > 0.0F) {
            paper(g, t, white, paper, toEden);
        }
    }

    /** The white it ends in: not a flat one, a slow light moves in it. */
    static void paper(GuiGraphics g, float t, float white, int paper, boolean toEden) {
        int a = Math.round(255.0F * Mth.clamp(white, 0.0F, 1.0F));
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, a << 24 | paper);
        int warm = toEden ? 0xFFC4BC : 0xDCC4FF;
        int edge = Math.round(a * (0.34F + 0.08F * Mth.sin(t * 0.07F)));
        g.fillGradient(0, 0, w, h * 2 / 5, edge << 24 | warm, warm);
        g.fillGradient(0, h * 3 / 5, w, h, warm, edge << 24 | warm);
    }

    private static long petalsSince;
    private static long petalsSeen;

    /**
     * Petals borne up past the one who still falls, over the white while the other world is made ready: they keep a clock of their own, so
     * that the screen that waits and the scene after it show the same ones.
     */
    static void petals(GuiGraphics g, float much, boolean toEden) {
        if (much < 0.01F) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - petalsSeen > 500L) {
            petalsSince = now;
        }
        petalsSeen = now;
        much *= Math.min(1.0F, (now - petalsSince) / 900.0F);
        float t = (now % 3600000L) / 1000.0F;
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 34; i++) {
            float near = 0.35F + 0.65F * RiftGlow.seed(i, 11);
            float up = Mth.frac(RiftGlow.seed(i, 23) + t * (0.10F + 0.30F * near * near));
            float y = (1.12F - 1.24F * up) * h;
            float x = RiftGlow.seed(i, 37) * w + Mth.sin(t * (0.7F + RiftGlow.seed(i, 41)) + i) * 14.0F * near;
            float size = 1.5F + 4.5F * near;
            // (they turn over as they go: now broad, now a line)
            float turn = Math.max(0.18F, Math.abs(Mth.sin(t * (1.1F + RiftGlow.seed(i, 53)) + i * 1.7F)));
            int a = Math.round(much * (0.25F + 0.5F * near) * 255.0F * Mth.clamp(Math.min(up, 1.0F - up) * 9.0F, 0.0F, 1.0F));
            if (a < 6) {
                continue;
            }
            int body = toEden ? 0xF59C96 : 0xBE96EE, light = toEden ? 0xFFC9BC : 0xDCC6FF;
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(i + t * (0.5F + 0.6F * RiftGlow.seed(i, 61)) * (i % 2 == 0 ? 1.0F : -1.0F)));
            g.pose().scale(size / 4.0F, size * turn / 4.0F, 1.0F);
            g.fill(-4, -2, 4, 2, a << 24 | body);
            g.fill(-3, -3, 3, 3, a << 24 | body);
            g.fill(-3, -2, 1, 0, a << 24 | light);
            g.pose().popPose();
        }
    }

    /** Where the tunnel's middle lies {@code z} ahead: it winds, the more the farther. */
    private static float bendX(float z, float t) {
        float k = z / LONG;
        return (Mth.sin(k * 4.0F + t * 0.035F) * 9.0F + Mth.sin(k * 9.0F - t * 0.05F) * 2.0F) * k * k;
    }

    private static float bendY(float z, float t) {
        float k = z / LONG;
        return (Mth.cos(k * 3.3F + t * 0.028F) * 8.0F) * k * k;
    }

    private static float wide(float z, float a, float t) {
        return 6.4F + 0.55F * Mth.sin(a * 3.0F + z * 0.09F + t * 0.05F) + 0.35F * Mth.sin(a * 5.0F - z * 0.14F);
    }

    /** How far the walls have streamed past by {@code t}: faster and faster. */
    private static float gone(float t) {
        return t * 0.9F + t * t * 0.021F;
    }

    private static void walls(float t, float along, boolean toEden) {
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        float[] deep = toEden ? new float[]{0.66F, 0.20F, 0.29F} : new float[]{0.58F, 0.24F, 0.52F};
        float[] pale = toEden ? new float[]{1.0F, 0.80F, 0.76F} : new float[]{0.93F, 0.80F, 1.0F};
        // the walls themselves, dark by the eye, lost in the light far off
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = RINGS - 1; k >= 0; k--) {
            for (int i = 0; i < SIDES; i++) {
                for (int c = 0; c < 4; c++) {
                    float z = at(c == 1 || c == 2 ? k + 1 : k);
                    float a = Mth.TWO_PI * (c < 2 ? i : i + 1) / SIDES;
                    // (rings of light run up it from its end, and clouds of a deeper rose turn in it)
                    float ring = 0.5F + 0.5F * Mth.sin(z * 0.13F + gone(t) * 0.16F);
                    float cloud = 0.5F + 0.28F * Mth.sin(a * 2.0F + z * 0.05F + t * 0.03F) + 0.22F * Mth.sin(a * 3.0F - z * 0.08F - t * 0.045F);
                    float f = Mth.clamp(light(z, along) + 0.20F * ring * ring * ring + 0.16F * cloud, 0.0F, 1.0F);
                    float shade = 0.72F + 0.36F * cloud;
                    buf.addVertex(x(z, a, t), y(z, a, t), -z).setColor(Mth.lerp(f, deep[0] * shade, pale[0]), Mth.lerp(f, deep[1] * shade, pale[1]), Mth.lerp(f, deep[2] * shade, pale[2]), 1.0F);
                }
            }
        }
        draw(buf);
        // two skins of light over them, streaming at their own speeds and twisting against each other
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, WALL);
        for (int skin = 0; skin < 2; skin++) {
            buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float speed = gone(t) * (skin == 0 ? 0.030F : 0.052F);
            float twist = (skin == 0 ? 0.0016F : -0.0026F);
            for (int k = RINGS - 1; k >= 0; k--) {
                for (int i = 0; i < SIDES; i++) {
                    for (int c = 0; c < 4; c++) {
                        float z = at(c == 1 || c == 2 ? k + 1 : k);
                        int n = c < 2 ? i : i + 1;
                        float a = Mth.TWO_PI * n / SIDES;
                        float f = light(z, along);
                        float much = (skin == 0 ? 0.75F : 0.6F) * (1.0F - f * 0.55F) * RiftGlow.smooth((z + 3.0F) / 9.0F);
                        buf.addVertex(x(z, a, t), y(z, a, t), -z).setUv(n * 2.0F / SIDES + z * twist + skin * 0.37F, z / (skin == 0 ? 46.0F : 64.0F) + speed)
                                .setColor(pale[0], pale[1] * 0.82F, pale[2] * 0.86F, much);
                    }
                }
            }
            draw(buf);
        }
        // the end: a light that grows
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float far = LONG * 0.97F;
        float cx = bendX(far, t), cy = bendY(far, t);
        for (int n = 0; n < 3; n++) {
            float size = (n == 0 ? 60.0F : n == 1 ? 26.0F : 11.0F) * (0.55F + 2.3F * along * along) * (1.0F + 0.05F * Mth.sin(t * 0.21F + n));
            float much = n == 0 ? 0.42F : 0.66F;
            buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < 40; i++) {
                float a0 = Mth.TWO_PI * i / 40.0F, a1 = Mth.TWO_PI * (i + 1) / 40.0F;
                buf.addVertex(cx, cy, -far).setColor(1.0F, 0.95F, 0.93F, much);
                buf.addVertex(cx + Mth.cos(a0) * size, cy + Mth.sin(a0) * size, -far).setColor(pale[0], pale[1], pale[2], 0.0F);
                buf.addVertex(cx + Mth.cos(a1) * size, cy + Mth.sin(a1) * size, -far).setColor(pale[0], pale[1], pale[2], 0.0F);
            }
            draw(buf);
        }
        RenderSystem.defaultBlendFunc();
    }

    /** What rushes past between the walls and the eye: threads of light, and petals. */
    private static void near(float t, float along, boolean toEden) {
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int threads = 70;
        float length = 3.0F + 16.0F * along;
        for (int i = 0; i < threads; i++) {
            float z = LONG * 0.8F * (1.0F - Mth.frac(RiftGlow.seed(i, 1) + gone(t) * 0.011F * (1.0F + 0.7F * RiftGlow.seed(i, 2)))) - 6.0F;
            float a = RiftGlow.seed(i, 3) * Mth.TWO_PI + t * 0.004F;
            float r = 2.1F + 3.6F * RiftGlow.seed(i, 4);
            float w = 0.012F + 0.022F * RiftGlow.seed(i, 5);
            float much = (0.25F + 0.55F * along) * RiftGlow.smooth((LONG * 0.8F - z) / 40.0F);
            float tx = -Mth.sin(a) * w, ty = Mth.cos(a) * w;
            for (int c = 0; c < 4; c++) {
                float zz = c == 1 || c == 2 ? z + length : z;
                float s = c < 2 ? -1.0F : 1.0F;
                buf.addVertex(bendX(zz, t) + Mth.cos(a) * r + tx * s, bendY(zz, t) + Mth.sin(a) * r + ty * s, -zz).setColor(1.0F, 0.88F, 0.88F, c == 1 || c == 2 ? 0.0F : much);
            }
        }
        draw(buf);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, RiftGlow.PETAL);
        buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < 46; i++) {
            float z = 90.0F * (1.0F - Mth.frac(RiftGlow.seed(i, 11) + gone(t) * 0.009F * (0.6F + 0.8F * RiftGlow.seed(i, 12)))) - 1.0F;
            float a = RiftGlow.seed(i, 13) * Mth.TWO_PI + t * 0.02F * (RiftGlow.seed(i, 14) - 0.3F);
            float r = 1.5F + 3.4F * RiftGlow.seed(i, 15);
            float turn = t * (0.1F + 0.2F * RiftGlow.seed(i, 16)) + i;
            float size = 0.10F + 0.07F * RiftGlow.seed(i, 17);
            float ux = Mth.cos(turn) * size, uy = Mth.sin(turn) * size, flat = 0.35F + 0.65F * Math.abs(Mth.sin(turn * 0.7F + i));
            float cx = bendX(z, t) + Mth.cos(a) * r, cy = bendY(z, t) + Mth.sin(a) * r;
            float u = (i & 1) * 0.5F, v = (i >> 1 & 1) * 0.5F;
            for (int c = 0; c < 4; c++) {
                float h = c == 0 || c == 3 ? -1.0F : 1.0F, k = (c < 2 ? -1.0F : 1.0F) * flat;
                buf.addVertex(cx + ux * h - uy * k, cy + uy * h + ux * k, -z).setUv(u + (h < 0.0F ? 0.0F : 0.5F), v + (c < 2 ? 0.5F : 0.0F))
                        .setColor(1.0F, 1.0F, 1.0F, RiftGlow.smooth((90.0F - z) / 30.0F) * RiftGlow.smooth((z + 1.0F) / 3.0F));
            }
        }
        draw(buf);
        RenderSystem.depthMask(true);
    }

    private static void body(Minecraft mc, AbstractClientPlayer player, float t, float along, float partial) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = new PoseStack();
        // it drifts away from the eye, and the eye catches up towards the end
        float z = 4.6F + 1.3F * RiftGlow.smooth(t / 30.0F) - 1.5F * RiftGlow.smooth((along - 0.55F) / 0.45F);
        pose.translate(0.45F * Mth.sin(t * 0.061F), -0.25F + 0.3F * Mth.sin(t * 0.083F + 1.0F), -z);
        pose.mulPose(Axis.ZP.rotationDegrees(-t * 1.15F - 14.0F * Mth.sin(t * 0.06F)));
        pose.mulPose(Axis.XP.rotationDegrees(-14.0F + 11.0F * Mth.sin(t * 0.071F + 0.6F)));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F + 13.0F * Mth.sin(t * 0.053F)));
        pose.translate(0.0F, -0.95F, 0.0F);
        // lit from ahead by where it falls to, and softly from behind
        RenderSystem.setShaderLights(new Vector3f(0.15F, 0.35F, -0.92F).normalize(), new Vector3f(-0.35F, 0.55F, 0.75F).normalize());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RiftBody.draw(player, pose, buffers, partial, LightTexture.FULL_BRIGHT, 1.0F, 0.0F, 0.0F, t * (1.0F + 0.35F * along));
        buffers.endBatch();
    }

    private static float at(int ring) {
        // (rings closer together by the eye)
        float k = ring / (float) RINGS;
        return -5.0F + (LONG + 5.0F) * k * (0.25F + 0.75F * k);
    }

    private static float light(float z, float along) {
        float near = Mth.lerp(along, 115.0F, 42.0F);
        return Mth.clamp((float) Math.pow(Math.max(0.0F, z) / near, 1.35D), 0.0F, 1.0F);
    }

    private static float x(float z, float a, float t) {
        return bendX(z, t) + Mth.cos(a) * wide(z, a, t);
    }

    private static float y(float z, float a, float t) {
        return bendY(z, t) + Mth.sin(a) * wide(z, a, t);
    }

    private static void draw(BufferBuilder buf) {
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }
}
