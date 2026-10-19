package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Cataclysm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws Pentagram Cataclysm ({@link Cataclysm}) on the clients, glowing (added light): while it charges, a double
 * circle opens on the ground, the five-pointed star draws itself inside it and turns faster and faster, runes tick
 * round the rim and five pillars of light rise from the star's points; when it bursts, a flash, a shockwave racing out
 * along the ground and the pentagram burning away. The camera shakes for those near.
 */
public final class CataclysmRenderer {

    /** Ticks it lasts after the burst (the shockwave and the fading). */
    private static final int AFTER = 24;

    private record Shown(Vec3 at, float radius, long burstAt, int fuse) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();

    private CataclysmRenderer() {
    }

    public static void init() {
        Cataclysm.client = shown -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                SHOWN.add(new Shown(new Vec3(shown.x(), shown.y(), shown.z()), shown.radius(), mc.level.getGameTime() + shown.fuse(), shown.fuse()));
            }
        };
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        long now = mc.level.getGameTime();
        SHOWN.removeIf(s -> now > s.burstAt() + AFTER);
        if (mc.isPaused()) {
            return;
        }
        for (Shown s : SHOWN) {
            long left = s.burstAt() - now;
            if (left > 0) {
                // sparks drawn in along the star's lines
                for (int i = 0; i < 3; i++) {
                    double a = mc.level.random.nextDouble() * Math.PI * 2.0D;
                    double r = s.radius() * (0.3D + mc.level.random.nextDouble() * 0.7D);
                    mc.level.addParticle(ParticleTypes.END_ROD, s.at().x + Math.cos(a) * r, s.at().y + 0.1D, s.at().z + Math.sin(a) * r,
                            -Math.cos(a) * 0.08D, 0.05D, -Math.sin(a) * 0.08D);
                }
            } else if (left == 0) {
                // the burst: embers flung up and out
                for (int i = 0; i < 120; i++) {
                    double a = mc.level.random.nextDouble() * Math.PI * 2.0D;
                    double speed = 0.3D + mc.level.random.nextDouble() * 0.8D;
                    mc.level.addParticle(i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, s.at().x, s.at().y + 0.3D, s.at().z,
                            Math.cos(a) * speed, 0.2D + mc.level.random.nextDouble() * 0.6D, Math.sin(a) * speed);
                }
            }
        }
    }

    /** The camera shakes near a burst: hard at first, dying away. */
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || SHOWN.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + (float) event.getPartialTick();
        float shake = 0.0F;
        for (Shown s : SHOWN) {
            float since = time - s.burstAt();
            if (since >= 0.0F && since < 14.0F) {
                double d = mc.player.position().distanceTo(s.at());
                float near = (float) Mth.clamp(1.0D - d / (s.radius() * 4.0D), 0.0D, 1.0D);
                shake = Math.max(shake, near * (1.0F - since / 14.0F));
            }
        }
        if (shake > 0.0F) {
            event.setPitch(event.getPitch() + Mth.sin(time * 3.1F) * 2.5F * shake);
            event.setYaw(event.getYaw() + Mth.cos(time * 2.7F) * 2.0F * shake);
            event.setRoll(event.getRoll() + Mth.sin(time * 4.3F) * 3.0F * shake);
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || SHOWN.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        for (Shown s : SHOWN) {
            draw(pose, glow, camera, s, time);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(PoseStack pose, VertexConsumer glow, Vec3 camera, Shown s, float time) {
        float charge = Mth.clamp(1.0F - (s.burstAt() - time) / s.fuse(), 0.0F, 1.0F);
        float since = time - s.burstAt();
        float fade = since <= 0.0F ? 1.0F : Mth.clamp(1.0F - since / AFTER, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        pose.pushPose();
        pose.translate(s.at().x - camera.x, s.at().y - camera.y + 0.04D, s.at().z - camera.z);
        Matrix4f m = pose.last().pose();
        float r = s.radius() * ease(Mth.clamp(charge * 3.0F, 0.0F, 1.0F));
        // spinning faster as it charges
        float spin = (time - (s.burstAt() - s.fuse())) * (0.01F + 0.05F * charge * charge);
        float alpha = 0.85F * fade;
        float width = 0.08F + 0.06F * charge;
        // the double circle
        ring(m, glow, r, width, alpha, 1.0F, 0.25F, 0.3F, spin, 1.0F);
        ring(m, glow, r * 0.88F, width * 0.6F, alpha * 0.8F, 1.0F, 0.45F, 0.2F, -spin, 1.0F);
        // the star, drawn one line after another
        float star = Mth.clamp((charge - 0.2F) / 0.5F, 0.0F, 1.0F);
        float inner = r * 0.86F;
        for (int k = 0; k < 5; k++) {
            float drawn = Mth.clamp(star * 5.0F - k, 0.0F, 1.0F);
            if (drawn <= 0.0F) {
                break;
            }
            float a0 = spin + k * 2 * Mth.TWO_PI / 5.0F - Mth.HALF_PI;
            float a1 = spin + (k + 1) * 2 * Mth.TWO_PI / 5.0F - Mth.HALF_PI;
            float x0 = Mth.cos(a0) * inner;
            float z0 = Mth.sin(a0) * inner;
            float x1 = Mth.lerp(drawn, x0, Mth.cos(a1) * inner);
            float z1 = Mth.lerp(drawn, z0, Mth.sin(a1) * inner);
            flat(m, glow, x0, z0, x1, z1, width, alpha, 1.0F, 0.2F, 0.25F);
        }
        // runes ticking round the rim
        int runes = 20;
        for (int k = 0; k < runes; k++) {
            float a = -spin * 1.5F + k * Mth.TWO_PI / runes;
            float on = Mth.clamp(charge * runes * 1.2F - k, 0.0F, 1.0F);
            if (on <= 0.0F) {
                continue;
            }
            float rr = r * 0.94F;
            float x = Mth.cos(a) * rr;
            float z = Mth.sin(a) * rr;
            float tx = -Mth.sin(a) * 0.12F;
            float tz = Mth.cos(a) * 0.12F;
            flat(m, glow, x - tx, z - tz, x + tx, z + tz, 0.05F, alpha * on, 1.0F, 0.7F, 0.4F);
        }
        // the pillars from the star's points
        float rise = Mth.clamp((charge - 0.55F) / 0.45F, 0.0F, 1.0F);
        if (rise > 0.0F) {
            float height = rise * (3.0F + s.radius() * 0.5F) * (since > 0.0F ? 1.0F + since * 0.4F : 1.0F);
            for (int k = 0; k < 5; k++) {
                float a = spin + k * Mth.TWO_PI / 5.0F - Mth.HALF_PI;
                pillar(m, glow, Mth.cos(a) * inner, Mth.sin(a) * inner, 0.18F + 0.1F * rise, height, alpha * 0.7F, 1.0F, 0.3F, 0.35F);
            }
            // and the middle one, brightest at the end
            pillar(m, glow, 0.0F, 0.0F, 0.3F + 0.4F * charge * charge, height * 1.4F, alpha * rise * 0.8F, 1.0F, 0.6F, 0.6F);
        }
        if (since >= 0.0F) {
            // the flash and the shockwave
            float wave = s.radius() * (1.0F + since * 0.25F);
            ring(m, glow, wave, 0.4F * fade, fade, 1.0F, 0.85F, 0.7F, 0.0F, 1.0F);
            if (since < 4.0F) {
                disc(m, glow, s.radius() * 1.1F, (1.0F - since / 4.0F) * 0.9F);
            }
        }
        pose.popPose();
    }

    /** A quad seen from both sides (the glow is drawn one-sided). Corners in order, each x, y, z, then r, g, b, a. */
    private static void quad(Matrix4f m, VertexConsumer b, float[] p0, float[] p1, float[] p2, float[] p3) {
        float[][] corners = {p0, p1, p2, p3};
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 4; k++) {
                float[] c = corners[side == 0 ? k : 3 - k];
                b.addVertex(m, c[0], c[1], c[2]).setColor(c[3], c[4], c[5], c[6]);
            }
        }
    }

    private static float[] v(float x, float y, float z, float r, float g, float b, float a) {
        return new float[]{x, y, z, r, g, b, a};
    }

    private static float ease(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    /** A ring lying on the ground. */
    private static void ring(Matrix4f m, VertexConsumer b, float r, float width, float alpha, float red, float green, float blue, float spin, float part) {
        if (r <= 0.01F) {
            return;
        }
        int segments = Math.max(24, (int) (r * 10.0F));
        for (int k = 0; k < segments * part; k++) {
            float a0 = spin + k * Mth.TWO_PI / segments;
            float a1 = spin + (k + 1) * Mth.TWO_PI / segments;
            float in = r - width / 2.0F;
            float out = r + width / 2.0F;
            quad(m, b, v(Mth.cos(a0) * in, 0.0F, Mth.sin(a0) * in, red, green, blue, alpha),
                    v(Mth.cos(a0) * out, 0.0F, Mth.sin(a0) * out, red, green, blue, alpha),
                    v(Mth.cos(a1) * out, 0.0F, Mth.sin(a1) * out, red, green, blue, alpha),
                    v(Mth.cos(a1) * in, 0.0F, Mth.sin(a1) * in, red, green, blue, alpha));
        }
    }

    /** A line lying on the ground from (x0, z0) to (x1, z1). */
    private static void flat(Matrix4f m, VertexConsumer b, float x0, float z0, float x1, float z1, float width, float alpha, float red, float green, float blue) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4F) {
            return;
        }
        float nx = -dz / len * width / 2.0F;
        float nz = dx / len * width / 2.0F;
        quad(m, b, v(x0 - nx, 0.01F, z0 - nz, red, green, blue, alpha), v(x0 + nx, 0.01F, z0 + nz, red, green, blue, alpha),
                v(x1 + nx, 0.01F, z1 + nz, red, green, blue, alpha), v(x1 - nx, 0.01F, z1 - nz, red, green, blue, alpha));
    }

    /** A pillar of light: two crossed upright quads, fading toward the top. */
    private static void pillar(Matrix4f m, VertexConsumer b, float x, float z, float half, float height, float alpha, float red, float green, float blue) {
        for (int k = 0; k < 2; k++) {
            float ox = k == 0 ? half : 0.0F;
            float oz = k == 0 ? 0.0F : half;
            quad(m, b, v(x - ox, 0.0F, z - oz, red, green, blue, alpha), v(x - ox, height, z - oz, red, green, blue, 0.0F),
                    v(x + ox, height, z + oz, red, green, blue, 0.0F), v(x + ox, 0.0F, z + oz, red, green, blue, alpha));
        }
    }

    /** A bright disc on the ground (the flash). */
    private static void disc(Matrix4f m, VertexConsumer b, float r, float alpha) {
        int segments = 32;
        for (int k = 0; k < segments; k++) {
            float a0 = k * Mth.TWO_PI / segments;
            float a1 = (k + 1) * Mth.TWO_PI / segments;
            quad(m, b, v(0.0F, 0.02F, 0.0F, 1.0F, 0.9F, 0.8F, alpha), v(Mth.cos(a0) * r, 0.02F, Mth.sin(a0) * r, 1.0F, 0.4F, 0.3F, 0.0F),
                    v(Mth.cos(a1) * r, 0.02F, Mth.sin(a1) * r, 1.0F, 0.4F, 0.3F, 0.0F), v(0.0F, 0.02F, 0.0F, 1.0F, 0.9F, 0.8F, alpha));
        }
    }
}
