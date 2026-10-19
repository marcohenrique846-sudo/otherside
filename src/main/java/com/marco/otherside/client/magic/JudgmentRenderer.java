package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Judgment;
import com.marco.otherside.magic.Spell;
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

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static com.marco.otherside.client.magic.CataclysmRenderer.flat;
import static com.marco.otherside.client.magic.CataclysmRenderer.quad;
import static com.marco.otherside.client.magic.CataclysmRenderer.ring;
import static com.marco.otherside.client.magic.CataclysmRenderer.v;

/**
 * Draws Celestial Judgment ({@link Judgment}) on the clients, glowing yellow: while it is held, three pentagrams open
 * one after another high in the sky over the target, stacked and turning (each the other way), with a thin line of
 * light down to the ground; when it fires, the laser falls from the highest one to the ground, swells and burns on a
 * moment, a flash covers the crater and a shockwave rings out to its rim, and the pentagrams fade. Let go early, it all
 * fades. The caster holds both arms up meanwhile ({@link CastAnimation#channel}); the camera shakes near the blast.
 */
public final class JudgmentRenderer {

    /** Ticks it lasts after the hit, and after a let-go. */
    private static final int AFTER = 50;
    private static final int FADE = 12;
    /** The pentagrams' heights over the lowest one, and their sizes (for the full crater). */
    private static final float[] LIFT = {0.0F, 14.0F, 28.0F};
    private static final float[] SIZE = {10.0F, 14.0F, 18.0F};

    private static final class Shown {
        final Vec3 at;
        final int radius;
        final long startAt;
        long fireAt = -1L;
        long impactAt = -1L;
        long cancelAt = -1L;

        Shown(Vec3 at, int radius, long startAt) {
            this.at = at;
            this.radius = radius;
            this.startAt = startAt;
        }
    }

    private static final Map<Integer, Shown> SHOWN = new HashMap<>();

    private JudgmentRenderer() {
    }

    public static void init() {
        Judgment.client = JudgmentRenderer::told;
    }

    private static void told(Judgment.Shown told) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        Shown shown = SHOWN.get(told.entity());
        switch (told.phase()) {
            case Judgment.START -> {
                SHOWN.put(told.entity(), new Shown(new Vec3(told.x(), told.y(), told.z()), told.radius(), now));
                CastAnimation.channel(told.entity(), Spell.JUDGMENT, true);
            }
            case Judgment.CANCEL -> {
                if (shown != null && shown.cancelAt < 0L) {
                    shown.cancelAt = now;
                }
                CastAnimation.channel(told.entity(), Spell.JUDGMENT, false);
            }
            case Judgment.FIRE -> {
                if (shown == null) {
                    shown = new Shown(new Vec3(told.x(), told.y(), told.z()), told.radius(), now - Judgment.CHARGE);
                    SHOWN.put(told.entity(), shown);
                }
                shown.fireAt = now;
                shown.impactAt = now + told.ticks();
                CastAnimation.channel(told.entity(), Spell.JUDGMENT, false);
            }
            default -> {
            }
        }
    }

    /** How big it is next to the full 100-block crater. */
    private static float scale(Shown s) {
        return Mth.clamp(s.radius / (float) Judgment.RADIUS, 0.15F, 1.0F);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        long now = mc.level.getGameTime();
        for (Iterator<Shown> it = SHOWN.values().iterator(); it.hasNext(); ) {
            Shown s = it.next();
            if (s.cancelAt >= 0L && now > s.cancelAt + FADE || s.impactAt >= 0L && now > s.impactAt + AFTER
                    || s.fireAt < 0L && s.cancelAt < 0L && now > s.startAt + Judgment.CHARGE + 100) {
                it.remove();
            }
        }
        if (mc.isPaused()) {
            return;
        }
        for (Shown s : SHOWN.values()) {
            if (s.fireAt >= 0L || s.cancelAt >= 0L) {
                continue;
            }
            // motes of light drifting down from the pentagrams
            float k = scale(s);
            for (int i = 0; i < 4; i++) {
                double a = mc.level.random.nextDouble() * Math.PI * 2.0D;
                double r = SIZE[2] * k * mc.level.random.nextDouble();
                mc.level.addParticle(ParticleTypes.END_ROD, s.at.x + Math.cos(a) * r, s.at.y + Judgment.SKY * k + mc.level.random.nextDouble() * 28.0D * k,
                        s.at.z + Math.sin(a) * r, 0.0D, -0.25D, 0.0D);
            }
        }
    }

    /** The camera shakes near the blast: hard at first, dying away. */
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || SHOWN.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + (float) event.getPartialTick();
        float shake = 0.0F;
        for (Shown s : SHOWN.values()) {
            if (s.impactAt < 0L) {
                continue;
            }
            float since = time - s.impactAt;
            if (since >= -4.0F && since < 30.0F) {
                double d = mc.player.position().distanceTo(s.at);
                float near = (float) Mth.clamp(1.0D - d / (s.radius * 4.0D), 0.0D, 1.0D);
                float strength = since < 0.0F ? 0.25F : 1.0F - since / 30.0F;
                shake = Math.max(shake, near * strength);
            }
        }
        if (shake > 0.0F) {
            event.setPitch(event.getPitch() + Mth.sin(time * 3.3F) * 4.0F * shake);
            event.setYaw(event.getYaw() + Mth.cos(time * 2.9F) * 3.0F * shake);
            event.setRoll(event.getRoll() + Mth.sin(time * 4.1F) * 4.0F * shake);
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
        for (Shown s : SHOWN.values()) {
            draw(pose, glow, camera, s, time);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(PoseStack pose, VertexConsumer glow, Vec3 camera, Shown s, float time) {
        float k = scale(s);
        float charge = Mth.clamp((time - s.startAt) / Judgment.CHARGE, 0.0F, 1.0F);
        float fade = 1.0F;
        if (s.cancelAt >= 0L) {
            fade = Mth.clamp(1.0F - (time - s.cancelAt) / FADE, 0.0F, 1.0F);
        } else if (s.impactAt >= 0L && time > s.impactAt) {
            fade = Mth.clamp(1.0F - (time - s.impactAt) / AFTER, 0.0F, 1.0F);
        }
        if (fade <= 0.0F) {
            return;
        }
        pose.pushPose();
        pose.translate(s.at.x - camera.x, s.at.y - camera.y, s.at.z - camera.z);
        Matrix4f m = pose.last().pose();
        float sky = Judgment.SKY * k;
        float top = sky + LIFT[2] * k;
        // the pentagrams, one after another
        for (int p = 0; p < 3; p++) {
            float open = Mth.clamp((charge - p * 0.22F) / 0.35F, 0.0F, 1.0F);
            if (open <= 0.0F) {
                continue;
            }
            float spin = (time - s.startAt) * (0.02F + 0.06F * charge * charge) * (p % 2 == 0 ? 1.0F : -1.0F) + p;
            pentagram(m, glow, sky + LIFT[p] * k, SIZE[p] * k * ease(open), spin, open, 0.9F * fade, 0.2F + 0.55F * k);
        }
        // a thin line of light down to the target, brighter as it charges
        if (s.fireAt < 0L) {
            column(m, glow, 0.0F, top, 0.08F + 0.25F * charge, 0.15F + 0.5F * charge * fade, 1.0F, 0.95F, 0.6F);
        } else {
            // the laser falls from the highest pentagram, then swells and burns
            float fall = Mth.clamp((time - s.fireAt) / Math.max(1.0F, s.impactAt - s.fireAt), 0.0F, 1.0F);
            float head = Mth.lerp(fall * fall, top, 0.0F);
            float since = time - s.impactAt;
            float width = since < 0.0F ? 1.6F * k + 0.4F : (1.6F * k + 0.4F) + Math.min(1.0F, since / 6.0F) * 4.5F * k * Mth.clamp(1.0F - since / AFTER, 0.0F, 1.0F);
            column(m, glow, head, top, width, 0.55F * fade, 1.0F, 0.85F, 0.2F);
            column(m, glow, head, top, width * 0.45F, 0.9F * fade, 1.0F, 1.0F, 0.85F);
            if (since >= 0.0F) {
                float r = s.radius;
                // the flash over the whole crater, then the shockwave out to its rim
                if (since < 10.0F) {
                    disc(m, glow, r * 1.05F, (1.0F - since / 10.0F) * 0.85F);
                }
                float wave = r * Mth.clamp(since / Judgment.CARVE_TICKS, 0.0F, 1.0F) + Math.max(0.0F, since - Judgment.CARVE_TICKS) * 0.4F;
                if (wave > 0.5F) {
                    pose.pushPose();
                    pose.translate(0.0F, 0.3F, 0.0F);
                    ring(pose.last().pose(), glow, wave, 1.2F * k + 0.3F, 0.8F * fade, 1.0F, 0.9F, 0.45F, 0.0F, 1.0F);
                    pose.popPose();
                }
            }
        }
        pose.popPose();
    }

    /** A pentagram lying flat at {@code height}: a double ring, the star, runes round the rim. */
    private static void pentagram(Matrix4f base, VertexConsumer glow, float height, float r, float spin, float open, float alpha, float width) {
        if (r <= 0.05F) {
            return;
        }
        Matrix4f m = new Matrix4f(base).translate(0.0F, height, 0.0F);
        ring(m, glow, r, width, alpha, 1.0F, 0.88F, 0.25F, spin, 1.0F);
        ring(m, glow, r * 0.86F, width * 0.6F, alpha * 0.8F, 1.0F, 0.95F, 0.5F, -spin, 1.0F);
        float inner = r * 0.84F;
        float star = Mth.clamp((open - 0.3F) / 0.7F, 0.0F, 1.0F);
        for (int k = 0; k < 5; k++) {
            float drawn = Mth.clamp(star * 5.0F - k, 0.0F, 1.0F);
            if (drawn <= 0.0F) {
                break;
            }
            float a0 = spin + k * 2 * Mth.TWO_PI / 5.0F - Mth.HALF_PI;
            float a1 = spin + (k + 1) * 2 * Mth.TWO_PI / 5.0F - Mth.HALF_PI;
            float x0 = Mth.cos(a0) * inner;
            float z0 = Mth.sin(a0) * inner;
            flat(m, glow, x0, z0, Mth.lerp(drawn, x0, Mth.cos(a1) * inner), Mth.lerp(drawn, z0, Mth.sin(a1) * inner), width, alpha, 1.0F, 0.92F, 0.3F);
        }
        int runes = 24;
        for (int k = 0; k < runes; k++) {
            float on = Mth.clamp(open * runes * 1.2F - k, 0.0F, 1.0F);
            if (on <= 0.0F) {
                continue;
            }
            float a = -spin * 1.5F + k * Mth.TWO_PI / runes;
            float rr = r * 0.93F;
            float tx = -Mth.sin(a) * width;
            float tz = Mth.cos(a) * width;
            flat(m, glow, Mth.cos(a) * rr - tx, Mth.sin(a) * rr - tz, Mth.cos(a) * rr + tx, Mth.sin(a) * rr + tz, width * 0.5F, alpha * on, 1.0F, 1.0F, 0.6F);
        }
    }

    /** An upright column of light from {@code bottom} to {@code top}: eight faces round, seen from both sides. */
    private static void column(Matrix4f m, VertexConsumer glow, float bottom, float top, float half, float alpha, float red, float green, float blue) {
        if (top - bottom <= 0.01F || alpha <= 0.0F) {
            return;
        }
        int sides = 8;
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides;
            float a1 = (i + 1) * Mth.TWO_PI / sides;
            float x0 = Mth.cos(a0) * half;
            float z0 = Mth.sin(a0) * half;
            float x1 = Mth.cos(a1) * half;
            float z1 = Mth.sin(a1) * half;
            quad(m, glow, v(x0, bottom, z0, red, green, blue, alpha), v(x0, top, z0, red, green, blue, alpha * 0.6F),
                    v(x1, top, z1, red, green, blue, alpha * 0.6F), v(x1, bottom, z1, red, green, blue, alpha));
        }
    }

    /** A bright disc on the ground (the flash), white in the middle, gold toward the rim. */
    private static void disc(Matrix4f m, VertexConsumer b, float r, float alpha) {
        int segments = 48;
        for (int k = 0; k < segments; k++) {
            float a0 = k * Mth.TWO_PI / segments;
            float a1 = (k + 1) * Mth.TWO_PI / segments;
            quad(m, b, v(0.0F, 0.3F, 0.0F, 1.0F, 1.0F, 0.9F, alpha), v(Mth.cos(a0) * r, 0.3F, Mth.sin(a0) * r, 1.0F, 0.8F, 0.2F, 0.0F),
                    v(Mth.cos(a1) * r, 0.3F, Mth.sin(a1) * r, 1.0F, 0.8F, 0.2F, 0.0F), v(0.0F, 0.3F, 0.0F, 1.0F, 1.0F, 0.9F, alpha));
        }
    }

    private static float ease(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t);
    }
}
