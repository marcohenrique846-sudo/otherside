package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.FountainPlaza;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The Fountain Island's aurora (1.71.0): at night, curtains of green light high over the island, cyan and violet at their tops,
 * waving slowly, rays running along them and their glow breathing. It fades in at dusk and out at dawn.
 * <p>
 * Shader packs: the curtains are drawn as emissive geometry ({@link RenderType#entityTranslucentEmissive}), which Iris draws
 * with a pack's "eyes" program (gbuffers_spidereyes: unlit, glowing, the way packs draw spiders' eyes and the End's portal),
 * not as sky or clouds, which packs often draw themselves and throw away. They are not drawn in a pack's shadow pass.
 */
public final class FountainAurora {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/environment/fountain_aurora.png");

    private static final int SEGMENTS = 56;

    private FountainAurora() {
    }

    /** How much of the aurora shows (0 by day, 1 at night): from the sky's darkness, so it fades in at dusk. */
    public static float night(ClientLevel level, float partial) {
        return AuroraShape.night(level.getSkyDarken(partial), level.getRainLevel(partial));
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || mc.level == null
                || !FountainPlaza.inPlaza(mc.level) || CinematicShader.irisShadowPass()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float show = night(mc.level, partial);
        if (show <= 0.01F) {
            return;
        }
        float time = mc.level.getGameTime() + partial;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucentEmissive(TEXTURE);
        VertexConsumer vc = buffers.getBuffer(type);
        for (AuroraShape.Curtain c : AuroraShape.CURTAINS) {
            curtain(m, vc, c, time, show);
        }
        pose.popPose();
        // far away and high up: no fog on it (the sky behind it has none either)
        float fogStart = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        buffers.endBatch(type);
        RenderSystem.setShaderFogStart(fogStart);
    }

    private static void curtain(Matrix4f m, VertexConsumer vc, AuroraShape.Curtain c, float time, float show) {
        float[] prev = AuroraShape.point(c, 0.0F, time);
        float prevGlow = AuroraShape.glow(c, 0.0F, time);
        float length = Math.abs(c.to() - c.from()) * c.radius();
        for (int i = 1; i <= SEGMENTS; i++) {
            float s = (float) i / SEGMENTS;
            float[] p = AuroraShape.point(c, s, time);
            float g = AuroraShape.glow(c, s, time);
            // u runs along the curtain (one texture every 40 blocks), sliding slowly: the rays move along it
            float u0 = (float) (i - 1) / SEGMENTS * length / 40.0F + time * 0.0012F * c.speed();
            float u1 = s * length / 40.0F + time * 0.0012F * c.speed();
            float a0 = show * prevGlow * ends((float) (i - 1) / SEGMENTS);
            float a1 = show * g * ends(s);
            quad(m, vc, prev, p, c.height(), u0, u1, a0, a1, c.phase());
            prev = p;
            prevGlow = g;
        }
    }

    /** Its ends fade out. */
    private static float ends(float s) {
        return Mth.clamp(Math.min(s, 1.0F - s) / 0.15F, 0.0F, 1.0F);
    }

    private static void quad(Matrix4f m, VertexConsumer vc, float[] a, float[] b, float height, float u0, float u1, float a0,
                             float a1, float phase) {
        // bottom green, top cyan to violet (the colour shifts slowly along the island's sky)
        float hue = 0.5F + 0.5F * Mth.sin(phase);
        float tr = Mth.lerp(hue, 0.25F, 0.75F);
        float tg = Mth.lerp(hue, 0.85F, 0.35F);
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        vertex(m, vc, a[0], a[1], a[2], 0.3F, 1.0F, 0.55F, a0, u0, 1.0F, light, overlay);
        vertex(m, vc, b[0], b[1], b[2], 0.3F, 1.0F, 0.55F, a1, u1, 1.0F, light, overlay);
        vertex(m, vc, b[0], b[1] + height, b[2], tr, tg, 1.0F, a1, u1, 0.0F, light, overlay);
        vertex(m, vc, a[0], a[1] + height, a[2], tr, tg, 1.0F, a0, u0, 0.0F, light, overlay);
    }

    private static void vertex(Matrix4f m, VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a,
                               float u, float v, int light, int overlay) {
        vc.addVertex(m, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
    }
}
