package com.marco.otherside.client.eden;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 1.104.0: the sky of the Crimson Eden: an unending soft morning in rose and cream, a great pale sun, and a ring like a planet's that spans
 * it from one edge to the other. A shader pack draws the air its own way from the same colours; the sun and the ring are drawn over it.
 */
public class EdenSky extends DimensionSpecialEffects {

    private static final ResourceLocation SUN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_sun.png");
    private static final ResourceLocation RING = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_ring.png");
    private static final int PARTS = 72;

    /** (The last one: the undersides of things are nearly as bright as their tops, as in the Nether.) */
    public EdenSky() {
        super(200.0F, true, SkyType.NORMAL, false, true);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    /** The fog stays as light as the biome has it: here it is never evening. */
    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    /** No corner of it is dark: the shade is lifted, and a little rosy. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors) {
        colors.lerp(new Vector3f(1.0F, 0.93F, 0.89F), 0.20F);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f view, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        setupFog.run();
        FogType fluid = camera.getFluidInCamera();
        if (foggy || fluid == FogType.POWDER_SNOW || fluid == FogType.LAVA) {
            return true;
        }
        PoseStack pose = new PoseStack();
        pose.mulPose(view);
        Matrix4f m = pose.last().pose();
        Vec3 sky = level.getSkyColor(camera.getPosition(), partialTick);
        FogRenderer.levelFogColor();
        Tesselator tesselator = Tesselator.getInstance();
        RenderSystem.depthMask(false);
        // the dome; the fog melts its rim into the horizon
        RenderSystem.setShader(GameRenderer::getPositionShader);
        RenderSystem.setShaderColor((float) sky.x, (float) sky.y, (float) sky.z, 1.0F);
        BufferBuilder dome = tesselator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        dome.addVertex(m, 0.0F, 16.0F, 0.0F);
        for (int i = -180; i <= 180; i += 45) {
            dome.addVertex(m, 512.0F * Mth.cos(i * Mth.DEG_TO_RAD), 16.0F, 512.0F * Mth.sin(i * Mth.DEG_TO_RAD));
        }
        BufferUploader.drawWithShader(dome.buildOrThrow());

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        FogRenderer.setupNoFog();
        // (light added to the sky's own)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        ring(tesselator, m);
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

        if (!CinematicShader.irisShaders()) { // (a pack has a sun of its own, along a path of its own)
            sun(tesselator, pose, level.getTimeOfDay(partialTick));
        }

        setupFog.run();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void sun(Tesselator tesselator, PoseStack pose, float time) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(time * 360.0F));
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, SUN);
        float s = 46.0F;
        BufferBuilder sun = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        sun.addVertex(m, -s, 100.0F, -s).setUv(0.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, -s).setUv(1.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, s).setUv(1.0F, 1.0F);
        sun.addVertex(m, -s, 100.0F, s).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(sun.buildOrThrow());
        pose.popPose();
    }

    /** A band over the whole sky, leaning to the north, fading into the haze at both its feet. */
    private static void ring(Tesselator tesselator, Matrix4f m) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, RING);
        BufferBuilder band = tesselator.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX_COLOR);
        // from one point of the horizon, over the north of the sky, to the one across from it
        Vector3f foot = new Vector3f(0.82F, 0.0F, 0.57F).normalize();
        Vector3f over = new Vector3f(-0.44F, 0.64F, -0.63F).normalize();
        over.sub(new Vector3f(foot).mul(over.dot(foot))).normalize();
        Vector3f side = new Vector3f(foot).cross(over).normalize();
        float strong = CinematicShader.irisShaders() ? 0.60F : 0.24F;
        for (int i = 0; i <= PARTS; i++) {
            float a = Mth.lerp(i / (float) PARTS, -0.12F, Mth.PI + 0.12F);
            Vector3f way = new Vector3f(foot).mul(Mth.cos(a)).add(new Vector3f(over).mul(Mth.sin(a)));
            // (nearer overhead, and so wider)
            float wide = 0.055F + 0.085F * Math.max(0.0F, Mth.sin(a));
            for (int e = -1; e <= 1; e += 2) {
                Vector3f at = new Vector3f(way).add(new Vector3f(side).mul(e * wide)).normalize();
                float fade = Mth.clamp((at.y - 0.02F) / 0.30F, 0.0F, 1.0F);
                fade = fade * fade * (3.0F - 2.0F * fade) * strong;
                at.mul(100.0F);
                band.addVertex(m, at.x, at.y, at.z).setUv(e < 0 ? 0.0F : 1.0F, 0.5F).setColor(1.0F, 1.0F, 1.0F, fade);
            }
        }
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(band.buildOrThrow());
        RenderSystem.enableCull();
    }
}
