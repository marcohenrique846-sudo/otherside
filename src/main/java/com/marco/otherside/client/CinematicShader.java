package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.lang.reflect.Method;

/**
 * 1.53.0: the cinematic look, a post-processing pass laid over the world after it is drawn (before the hand and the HUD),
 * chosen in the mod's effects settings ({@link ParticleSettings#cinematic()}):
 * <ul>
 * <li>Simple ({@code shaders/post/cinematic_simple.json}): film colours (cool shadows, warm lights, a gentle S-curve,
 * a little more saturation), a soft vignette and a faint grain.</li>
 * <li>High ({@code cinematic_high.json}): also the glow of the lights (bloom), sun rays from the sun on the screen
 * through whatever stands against the sky, contact shadows in the creases (ambient occlusion from the depth) and a bluish
 * haze far off.</li>
 * </ul>
 * Everything the mod draws in the world (its particles, water, rain, glowing models) is in the picture by then, so it is
 * graded and glows with the rest. While an Iris shader pack is in use the pass is left out: the pack has its own look.
 */
public final class CinematicShader {

    public static final ResourceLocation SIMPLE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "shaders/post/cinematic_simple.json");
    public static final ResourceLocation HIGH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "shaders/post/cinematic_high.json");
    private static final float NEAR = 0.05F;

    private static PostChain chain;
    private static ParticleSettings.Cinematic loaded;
    private static int width;
    private static int height;
    /** A chain that failed to load is not tried again until the resources reload. */
    private static boolean broken;
    /** Iris's "is a shader pack in use" (null without Iris). */
    private static Method irisPackInUse;
    private static Method irisShadowPass;
    private static Object iris;
    private static boolean irisLooked;
    /** What was drawn last frame (for the demo's log). */
    public static ParticleSettings.Cinematic lastDrawn = ParticleSettings.Cinematic.OFF;
    public static float lastSunVis;

    private CinematicShader() {
    }

    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> close());
    }

    private static void close() {
        if (chain != null) {
            chain.close();
        }
        chain = null;
        loaded = null;
        broken = false;
    }

    /** Whether an Iris shader pack is drawing the world now. */
    public static boolean irisShaders() {
        if (!irisLooked) {
            irisLooked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance").invoke(null);
                irisPackInUse = api.getMethod("isShaderPackInUse");
                irisShadowPass = api.getMethod("isRenderingShadowPass");
            } catch (ReflectiveOperationException | LinkageError e) {
                irisPackInUse = null;
                irisShadowPass = null;
            }
        }
        if (irisPackInUse == null) {
            return false;
        }
        try {
            return (Boolean) irisPackInUse.invoke(iris);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** Whether an Iris shader pack is drawing its shadow map now (1.69.0: what should cast no shadow skips it). */
    public static boolean irisShadowPass() {
        if (!irisShaders() || irisShadowPass == null) {
            return false;
        }
        try {
            return (Boolean) irisShadowPass.invoke(iris);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ParticleSettings.Cinematic mode = ParticleSettings.cinematic();
        lastDrawn = ParticleSettings.Cinematic.OFF;
        if (mode == ParticleSettings.Cinematic.OFF || mc.level == null || irisShaders()) {
            return;
        }
        PostChain post = chain(mc, mode);
        if (post == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (mode == ParticleSettings.Cinematic.HIGH) {
            uniforms(mc, post, event, partialTick);
        }
        RenderSystem.disableBlend();
        RenderSystem.resetTextureMatrix();
        post.process(event.getPartialTick().getGameTimeDeltaTicks());
        mc.getMainRenderTarget().bindWrite(false);
        lastDrawn = mode;
    }

    private static PostChain chain(Minecraft mc, ParticleSettings.Cinematic mode) {
        RenderTarget main = mc.getMainRenderTarget();
        if (loaded != mode) {
            close();
            try {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, mode == ParticleSettings.Cinematic.HIGH ? HIGH : SIMPLE);
                chain.resize(main.width, main.height);
                width = main.width;
                height = main.height;
                loaded = mode;
            } catch (Exception e) {
                OtherSide.LOGGER.warn("The cinematic look ({}) could not be loaded", mode, e);
                chain = null;
                loaded = mode;
                broken = true;
            }
        }
        if (broken || chain == null) {
            return null;
        }
        if (main.width != width || main.height != height) {
            width = main.width;
            height = main.height;
            chain.resize(width, height);
        }
        return chain;
    }

    /** The depth's range, the fog colour, and where the sun is on the screen and how much of it shows. */
    private static void uniforms(Minecraft mc, PostChain post, RenderLevelStageEvent event, float partialTick) {
        ClientLevel level = mc.level;
        Camera camera = event.getCamera();
        boolean inFluid = camera.getFluidInCamera() != FogType.NONE;
        Matrix4f projection = event.getProjectionMatrix();
        post.setUniform("Near", NEAR);
        post.setUniform("Far", mc.gameRenderer.getDepthFar());
        post.setUniform("View", mc.gameRenderer.getRenderDistance());
        post.setUniform("ProjScale", projection.m11() * height * 0.5F);
        float[] fog = RenderSystem.getShaderFogColor();
        post.setUniform("FogR", fog[0]);
        post.setUniform("FogG", fog[1]);
        post.setUniform("FogB", fog[2]);
        post.setUniform("Haze", inFluid ? 0.0F : 1.0F);

        float vis = 0.0F;
        float sx = 0.5F;
        float sy = 0.5F;
        if (!inFluid && level.effects().skyType() == DimensionSpecialEffects.SkyType.NORMAL && level.dimensionType().hasSkyLight()) {
            // the sun as the sky draws it: turned -90 degrees round Y, then by the sun's angle round X, 100 blocks up
            float a = level.getSunAngle(partialTick);
            float up = Mth.cos(a);
            Vector4f sun = new Vector4f(-Mth.sin(a), up, 0.0F, 0.0F);
            event.getModelViewMatrix().transform(sun);
            projection.transform(sun);
            if (sun.w > 0.0F) {
                float nx = sun.x / sun.w;
                float ny = sun.y / sun.w;
                sx = nx * 0.5F + 0.5F;
                sy = ny * 0.5F + 0.5F;
                float edge = Math.max(Math.abs(nx), Math.abs(ny));
                vis = Mth.clamp((up + 0.05F) / 0.3F, 0.0F, 1.0F) * (1.0F - level.getRainLevel(partialTick) * 0.9F)
                        * (1.0F - Mth.clamp((edge - 0.8F) / 0.9F, 0.0F, 1.0F));
            }
        }
        post.setUniform("SunX", sx);
        post.setUniform("SunY", sy);
        post.setUniform("SunVis", vis);
        lastSunVis = vis;
    }
}
