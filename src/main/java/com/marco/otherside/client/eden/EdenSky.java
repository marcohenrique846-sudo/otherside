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
 * 1.104.0: the sky of the Crimson Eden. Since 1.105.0 there is none: the Eden lies inside the earth, and far over it, in an air of rose and
 * cream that never darkens, hangs a vault of rock with crystals glowing in it ({@code tools/eden_1105_vault.py}) and, under the rock, a pale
 * sun that never goes on. A shader pack draws the air its own way from the same colours; the vault and the sun are drawn over it.
 */
public class EdenSky extends DimensionSpecialEffects {

    private static final ResourceLocation SUN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_sun.png");
    private static final ResourceLocation VAULT = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_vault.png");

    /** (No clouds: there is no weather under the rock. The last one: the undersides of things are nearly as bright as their tops, as in the Nether.) */
    public EdenSky() {
        super(Float.NaN, true, SkyType.NORMAL, false, true);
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
        vault(tesselator, m);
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

    /** A shader pack's sun goes its own way, to the side (ours: 25 degrees): the light on the rock goes with it. */
    private static final float PACK_TURN = 0.466F;

    /** The rock overhead: half a ball seen from its middle; its picture fades out by itself towards the horizon. */
    private static void vault(Tesselator tesselator, Matrix4f m) {
        int round = 48;
        int up = 12;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, VAULT);
        BufferBuilder rock = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < round; i++) {
            for (int j = 0; j < up; j++) {
                corner(rock, m, i, j, round, up);
                corner(rock, m, i + 1, j, round, up);
                corner(rock, m, i + 1, j + 1, round, up);
                corner(rock, m, i, j + 1, round, up);
            }
        }
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(rock.buildOrThrow());
        RenderSystem.enableCull();
    }

    private static void corner(BufferBuilder rock, Matrix4f m, int i, int j, int round, int up) {
        float a = Mth.TWO_PI * i / round + (CinematicShader.irisShaders() ? PACK_TURN : 0.0F);
        float e = Mth.HALF_PI * (1.0F - j / (float) up);
        rock.addVertex(m, 100.0F * Mth.cos(e) * Mth.cos(a), 100.0F * Mth.sin(e), 100.0F * Mth.cos(e) * Mth.sin(a)).setUv(i / (float) round, j / (float) up);
    }
}
