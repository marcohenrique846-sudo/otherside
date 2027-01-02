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
 * cream, hangs a vault of rock with crystals glowing in it ({@code tools/eden_1105_vault.py}) and, under the rock, a pale sun. Since 1.107.0
 * that sun goes on and goes out: the air turns to wine and violet, and the crystals of the vault are the stars of the Eden's night; clouds
 * drift between the land and the rock. A shader pack draws the air its own way from the same colours; vault and crystals are drawn over it.
 */
public class EdenSky extends DimensionSpecialEffects {

    private static final ResourceLocation SUN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_sun.png");
    private static final ResourceLocation CRYSTALS = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_crystals.png");
    private static final ResourceLocation VAULT = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/eden_vault.png");

    /** How high the clouds are: over the land, under the gardens that float ({@code eden/garden}). */
    public static final float CLOUDS = 146.0F;
    /** The air of the night, where the day's is the biome's. */
    private static final Vec3 NIGHT_LOW = new Vec3(0.205D, 0.100D, 0.190D);
    private static final Vec3 NIGHT_HIGH = new Vec3(0.085D, 0.045D, 0.125D);

    public EdenSky() {
        super(CLOUDS, true, SkyType.NORMAL, false, false);
    }

    /** 1 by day, 0 by night, in between while the sun goes out or is lit. */
    public static float day(ClientLevel level, float partialTick) {
        float t = Mth.clamp(Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** The clouds' colour (a mixin on the level asks for it): cream by day, rose at evening, dark wine by night. */
    public static Vec3 clouds(ClientLevel level, float partialTick) {
        float day = day(level, partialTick);
        Vec3 dusk = new Vec3(0.98D, 0.62D, 0.56D), night = new Vec3(0.23D, 0.14D, 0.25D), noon = new Vec3(1.0D, 0.925D, 0.90D);
        return day < 0.5F ? night.lerp(dusk, day * 2.0F) : dusk.lerp(noon, day * 2.0F - 1.0F);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        // (brightness: the sun's, 1 by day) at evening the far air burns a little before it goes dark
        float evening = 4.0F * brightness * (1.0F - brightness);
        return NIGHT_LOW.lerp(color, brightness).add(0.10D * evening, -0.03D * evening, -0.02D * evening);
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    /** The shade is rosy by day; by night the crystals overhead leave a violet light on everything. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors) {
        float day = day(level, partialTicks);
        colors.lerp(new Vector3f(1.0F, 0.90F, 0.86F), 0.07F * day);
        float open = pixelY / 15.0F * (1.0F - day);
        colors.add(0.085F * open, 0.055F * open, 0.125F * open);
        colors.set(Mth.clamp(colors.x, 0.0F, 1.0F), Mth.clamp(colors.y, 0.0F, 1.0F), Mth.clamp(colors.z, 0.0F, 1.0F));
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
        float day = day(level, partialTick);
        // (the game has darkened this colour by the hour already)
        Vec3 sky = level.getSkyColor(camera.getPosition(), partialTick).add(NIGHT_HIGH.scale(1.0F - day));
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
        RenderSystem.setShaderColor(Mth.lerp(day, 0.34F, 1.0F), Mth.lerp(day, 0.24F, 1.0F), Mth.lerp(day, 0.42F, 1.0F), Mth.lerp(day, 0.80F, 1.0F));
        vault(tesselator, m, VAULT);
        float time = level.getTimeOfDay(partialTick);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        if (day < 1.0F) { // they come out as the sun goes, and throb slowly
            float shine = (1.0F - day) * (0.88F + 0.12F * Mth.sin((ticks + partialTick) * 0.035F));
            RenderSystem.setShaderColor(shine, shine, shine, 1.0F);
            vault(tesselator, m, CRYSTALS);
        }
        if (!CinematicShader.irisShaders()) { // (a pack has a sun of its own, along a path of its own)
            float lit = Mth.clamp((Mth.cos(time * Mth.TWO_PI) + 0.06F) * 4.0F, 0.0F, 1.0F);
            if (lit > 0.0F) {
                // the rock about it is lit by it; it reddens as it goes out
                float low = 1.0F - Mth.clamp(Mth.cos(time * Mth.TWO_PI) * 2.2F, 0.0F, 1.0F);
                RenderSystem.setShaderColor(lit * 0.55F, lit * Mth.lerp(low, 0.46F, 0.26F), lit * Mth.lerp(low, 0.40F, 0.16F), 1.0F);
                sun(tesselator, pose, time, 130.0F);
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
                RenderSystem.setShaderColor(1.0F, Mth.lerp(low, 1.0F, 0.72F), Mth.lerp(low, 1.0F, 0.56F), lit);
                sun(tesselator, pose, time, 46.0F);
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        setupFog.run();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void sun(Tesselator tesselator, PoseStack pose, float time, float s) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(time * 360.0F));
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, SUN);
        BufferBuilder sun = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        sun.addVertex(m, -s, 100.0F, -s).setUv(0.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, -s).setUv(1.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, s).setUv(1.0F, 1.0F);
        sun.addVertex(m, -s, 100.0F, s).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(sun.buildOrThrow());
        pose.popPose();
    }

    /** The rock overhead: half a ball seen from its middle; its picture fades out by itself towards the horizon. */
    private static void vault(Tesselator tesselator, Matrix4f m, ResourceLocation picture) {
        int round = 48;
        int up = 12;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, picture);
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
        float a = Mth.TWO_PI * i / round;
        float e = Mth.HALF_PI * (1.0F - j / (float) up);
        rock.addVertex(m, 100.0F * Mth.cos(e) * Mth.cos(a), 100.0F * Mth.sin(e), 100.0F * Mth.cos(e) * Mth.sin(a)).setUv(i / (float) round, j / (float) up);
    }
}
