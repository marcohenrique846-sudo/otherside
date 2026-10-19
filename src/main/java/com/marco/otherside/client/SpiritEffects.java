package com.marco.otherside.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How the Spirit Dimension looks: the Overworld's double, all darker.
 * <ul>
 *   <li>light: every light level dimmed and tinted toward violet (the lightmap);</li>
 *   <li>sky: the Overworld's sky colour darkened to a dusky violet, a pale violet sun and moon, stars that never fade
 *       even by day, no sunrise glow and no clouds;</li>
 *   <li>fog: dark violet.</li>
 * </ul>
 * The sky dome and the stars are built once into vertex buffers and only drawn after that.
 */
public class SpiritEffects extends DimensionSpecialEffects {

    private static final ResourceLocation SUN = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    private static final ResourceLocation MOON = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");

    private VertexBuffer skyDome;
    private VertexBuffer stars;

    public SpiritEffects() {
        super(192.0F, true, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F)
                .multiply(0.3D, 0.25D, 0.42D);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight,
                                     int pixelX, int pixelY, Vector3f colors) {
        colors.mul(0.6F, 0.55F, 0.78F);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY, double camZ,
                                Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        return true; // no clouds
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera, Matrix4f projectionMatrix,
                             boolean isFoggy, Runnable setupFog) {
        setupFog.run();
        if (isFoggy) {
            return true;
        }
        FogType fog = camera.getFluidInCamera();
        if (fog == FogType.POWDER_SNOW || fog == FogType.LAVA) {
            return true;
        }
        if (this.skyDome == null) {
            build();
        }
        PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        Vec3 sky = level.getSkyColor(camera.getPosition(), partialTick);
        FogRenderer.levelFogColor();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor((float) sky.x * 0.28F, (float) sky.y * 0.22F, (float) sky.z * 0.42F + 0.02F, 1.0F);
        this.skyDome.bind();
        this.skyDome.drawWithShader(pose.last().pose(), projectionMatrix, GameRenderer.getPositionShader());
        VertexBuffer.unbind();

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        float clear = 1.0F - level.getRainLevel(partialTick);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360.0F));
        Matrix4f m = pose.last().pose();
        // Sun and moon, pale violet
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(0.6F, 0.5F, 0.85F, clear);
        RenderSystem.setShaderTexture(0, SUN);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder sun = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float s = 26.0F;
        sun.addVertex(m, -s, 100.0F, -s).setUv(0.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, -s).setUv(1.0F, 0.0F);
        sun.addVertex(m, s, 100.0F, s).setUv(1.0F, 1.0F);
        sun.addVertex(m, -s, 100.0F, s).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(sun.buildOrThrow());
        RenderSystem.setShaderColor(0.75F, 0.65F, 1.0F, clear);
        RenderSystem.setShaderTexture(0, MOON);
        int phase = level.getMoonPhase();
        float u0 = (phase % 4) / 4.0F;
        float v0 = (phase / 4 % 2) / 2.0F;
        float u1 = u0 + 0.25F;
        float v1 = v0 + 0.5F;
        BufferBuilder moon = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        s = 20.0F;
        moon.addVertex(m, -s, -100.0F, s).setUv(u1, v1);
        moon.addVertex(m, s, -100.0F, s).setUv(u0, v1);
        moon.addVertex(m, s, -100.0F, -s).setUv(u0, v0);
        moon.addVertex(m, -s, -100.0F, -s).setUv(u1, v0);
        BufferUploader.drawWithShader(moon.buildOrThrow());
        // Stars, never quite fading: the spirit sky is always half night
        float bright = Math.max(0.45F, level.getStarBrightness(partialTick)) * clear;
        RenderSystem.setShaderColor(bright * 0.85F, bright * 0.75F, bright, bright);
        FogRenderer.setupNoFog();
        this.stars.bind();
        this.stars.drawWithShader(m, projectionMatrix, GameRenderer.getPositionShader());
        VertexBuffer.unbind();
        setupFog.run();
        pose.popPose();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        return true;
    }

    /** The sky dome (like the Overworld's) and 1800 stars, once. */
    private void build() {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder dome = tesselator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        dome.addVertex(0.0F, 16.0F, 0.0F);
        for (int i = -180; i <= 180; i += 45) {
            dome.addVertex(512.0F * Mth.cos(i * Mth.DEG_TO_RAD), 16.0F, 512.0F * Mth.sin(i * Mth.DEG_TO_RAD));
        }
        this.skyDome = new VertexBuffer(VertexBuffer.Usage.STATIC);
        this.skyDome.bind();
        this.skyDome.upload(dome.buildOrThrow());
        VertexBuffer.unbind();

        RandomSource random = RandomSource.create(77311L);
        BufferBuilder points = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 1800; i++) {
            float x = random.nextFloat() * 2.0F - 1.0F;
            float y = random.nextFloat() * 2.0F - 1.0F;
            float z = random.nextFloat() * 2.0F - 1.0F;
            float size = 0.12F + random.nextFloat() * 0.14F;
            float len = Mth.lengthSquared(x, y, z);
            if (len <= 0.01F || len >= 1.0F) {
                continue;
            }
            Vector3f dir = new Vector3f(x, y, z).normalize(100.0F);
            Quaternionf q = new Quaternionf().rotateTo(new Vector3f(0.0F, 0.0F, -1.0F), dir).rotateZ((float) (random.nextDouble() * Math.PI * 2.0D));
            points.addVertex(new Vector3f(dir).add(new Vector3f(size, -size, 0.0F).rotate(q)));
            points.addVertex(new Vector3f(dir).add(new Vector3f(size, size, 0.0F).rotate(q)));
            points.addVertex(new Vector3f(dir).add(new Vector3f(-size, size, 0.0F).rotate(q)));
            points.addVertex(new Vector3f(dir).add(new Vector3f(-size, -size, 0.0F).rotate(q)));
        }
        this.stars = new VertexBuffer(VertexBuffer.Usage.STATIC);
        this.stars.bind();
        this.stars.upload(points.buildOrThrow());
        VertexBuffer.unbind();
    }
}
