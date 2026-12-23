package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.IslandTravel;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.world.VoidCastle;
import com.marco.otherside.worldgen.castle.CastlePlan;
import com.marco.otherside.worldgen.sanctuary.SanctuaryPlan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * Arriving on an island of the Star Atlas (1.48.0 at the Void Castle, since 1.73.0 on every island): seen from a little way
 * off, with the castle (or the temple, or the fountain) behind, a ring of light
 * marks the ground and the sky gathers (anticipation); then a beam of blue light falls from the sky, faster and faster, and
 * strikes the ring without slowing (a white flash, a jolt, a burst of sparks and soul fire, a shock ring along the ground); the
 * traveller stands in it as it swells past its width, settles and thins away, and the camera eases back to their eyes.
 *
 * <p>Key poses (t): ring and gathering (0.05–0.2) → the beam's tip falling (0.2–0.4, ease in) → impact (0.4) → swelling past
 * its width and settling (0.4–0.55) → thinning out (0.55–0.8) → back to the eyes (0.8–1).</p>
 */
public final class ArrivalCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_arrival_cutscene");
    public static final float IMPACT = 0.4F;

    @Nullable
    private static Vec3 at;
    private static int duration;
    private static int age;
    private static boolean struck;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private ArrivalCutscene() {
    }

    public static void start(VoidCastle.ArrivalScene scene) {
        Minecraft.getInstance().execute(() -> {
            at = Vec3.atBottomCenterOf(scene.pos());
            duration = Math.max(30, scene.ticks());
            age = 0;
            struck = false;
        });
    }

    public static boolean isActive() {
        return at != null;
    }

    /** How far through it is (0..1), 0 when none is playing. */
    public static float progress() {
        return at == null ? 0.0F : progress(0.0F);
    }

    private static float progress(float partial) {
        return Mth.clamp((age + partial) / duration, 0.0F, 1.0F);
    }

    /** Whether it has begun: only once the world is drawn (not while the loading screen is up). */
    private static boolean running() {
        Minecraft mc = Minecraft.getInstance();
        return at != null && mc.level != null && mc.player != null && mc.screen == null
                && IslandTravel.isIsland(StarAtlas.Place.of(mc.level.dimension()));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (at == null) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            at = null;
            return;
        }
        if (!running() || mc.isPaused()) {
            return;
        }
        age++;
        float t = progress(0.0F);
        RandomSource r = mc.level.random;
        if (t > 0.05F && t < IMPACT) {
            // the ring drawn on the ground, sparks gathering into it
            for (int n = 0; n < 3; n++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double d = 1.6D + r.nextDouble() * 0.4D;
                mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, at.x + Math.cos(a) * d, at.y + 0.05D, at.z + Math.sin(a) * d,
                        -Math.cos(a) * 0.02D, 0.01D, -Math.sin(a) * 0.02D);
            }
        }
        if (t > 0.2F && t < IMPACT) {
            // sparks shed by the falling beam
            double tip = tipHeight(t);
            for (int n = 0; n < 4; n++) {
                mc.level.addParticle(ParticleTypes.END_ROD, at.x + (r.nextDouble() - 0.5D) * 0.8D, at.y + tip + r.nextDouble() * 6.0D,
                        at.z + (r.nextDouble() - 0.5D) * 0.8D, (r.nextDouble() - 0.5D) * 0.1D, 0.05D, (r.nextDouble() - 0.5D) * 0.1D);
            }
        }
        if (!struck && t >= IMPACT) {
            struck = true;
            impact(mc, r);
        }
        if (t > IMPACT && t < 0.8F) {
            for (int n = 0; n < 4; n++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double d = r.nextDouble() * 1.2D;
                mc.level.addParticle(n % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(a) * d,
                        at.y + r.nextDouble() * 3.0D, at.z + Math.sin(a) * d, 0.0D, 0.08D + r.nextDouble() * 0.12D, 0.0D);
            }
        }
        if (age >= duration) {
            at = null;
        }
    }

    private static void impact(Minecraft mc, RandomSource r) {
        mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.2F, 1.3F, false);
        mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4F, 1.4F, false);
        mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.5F, false);
        for (int n = 0; n < 60; n++) {
            double a = Math.PI * 2.0D * n / 60.0D;
            mc.level.addParticle(ParticleTypes.END_ROD, at.x, at.y + 0.2D, at.z, Math.cos(a) * 0.45D, 0.02D, Math.sin(a) * 0.45D);
            mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 0.1D, at.z, Math.cos(a) * 0.25D, 0.01D, Math.sin(a) * 0.25D);
        }
        for (int n = 0; n < 50; n++) {
            mc.level.addParticle(n % 3 == 0 ? ParticleTypes.FIREWORK : ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5D + r.nextDouble(), at.z,
                    (r.nextDouble() - 0.5D) * 0.7D, r.nextDouble() * 0.6D, (r.nextDouble() - 0.5D) * 0.7D);
            mc.level.addParticle(ParticleTypes.CLOUD, at.x, at.y + 0.2D, at.z, (r.nextDouble() - 0.5D) * 0.5D, 0.02D, (r.nextDouble() - 0.5D) * 0.5D);
        }
        mc.level.addParticle(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 0.0D, 0.0D, 0.0D);
    }

    /** How high over the ground the beam's tip is: from far up, falling faster and faster (no slowing at the strike). */
    private static double tipHeight(float t) {
        if (t < 0.2F) {
            return 220.0D;
        }
        float k = Mth.clamp((t - 0.2F) / (IMPACT - 0.2F), 0.0F, 1.0F);
        return 220.0D * (1.0D - k * k * k);
    }

    /** The beam's width: none until it falls, a thin bolt as it falls, swelling past its width at the strike, settling, thinning away. */
    private static float beamWidth(float t) {
        if (t < 0.2F) {
            return 0.0F;
        }
        if (t < IMPACT) {
            return 0.35F;
        }
        if (t < 0.46F) {
            return Mth.lerp(BossCutscene.ease((t - IMPACT) / 0.06F), 0.35F, 1.6F);
        }
        if (t < 0.55F) {
            return Mth.lerp(BossCutscene.ease((t - 0.46F) / 0.09F), 1.6F, 1.1F);
        }
        return Mth.lerp(BossCutscene.ease((t - 0.55F) / 0.25F), 1.1F, 0.0F);
    }

    /** Whether the traveller is still hidden (they appear in the strike). */
    public static boolean hidesPlayer() {
        return at != null && progress(0.0F) < IMPACT + 0.01F;
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    /** The heart of the island one is on: the castle's mountain, the temple's middle, the fountain (x, z). */
    private static double[] heart() {
        Minecraft mc = Minecraft.getInstance();
        StarAtlas.Place place = mc.level == null ? null : StarAtlas.Place.of(mc.level.dimension());
        if (place == StarAtlas.Place.SKY_SANCTUARY) {
            return new double[]{SanctuaryPlan.ARENA.getX() + 0.5D, SanctuaryPlan.ARENA.getZ() + 0.5D};
        }
        return place == StarAtlas.Place.FOUNTAIN_PLAZA || place == StarAtlas.Place.COLOSSUS_ISLE || place != null && place.radiant ? new double[]{0.5D, 0.5D}
                : new double[]{CastlePlan.MOUNT_X, CastlePlan.MOUNT_Z};
    }

    /** Where the camera stands: out from the island's heart, which stands behind the traveller; it drifts slowly round. */
    private static Vec3 shot(float t) {
        double[] heart = heart();
        double ox = at.x - heart[0];
        double oz = at.z - heart[1];
        double base = Math.atan2(oz, ox);
        double a = base + Math.toRadians(Mth.lerp(BossCutscene.ease(t), -18.0F, 14.0F));
        double d = Mth.lerp(BossCutscene.ease(t), 10.0F, 7.5F);
        return new Vec3(at.x + Math.cos(a) * d, at.y + Mth.lerp(BossCutscene.ease(t), 3.5F, 2.2F), at.z + Math.sin(a) * d);
    }

    private static float blend(float t) {
        if (t > 0.8F) {
            return 1.0F - BossCutscene.ease((t - 0.8F) / 0.2F);
        }
        return 1.0F;
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!running()) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float t = progress(partial);
        Vec3 shot = shot(t);
        // the eye rides up the beam as it falls, then settles on the traveller
        double lookUp = t < IMPACT ? Mth.lerp(BossCutscene.ease(t / IMPACT), 6.0F, 1.0F) : 1.2D;
        Vec3 look = at.add(0.0D, lookUp, 0.0D).subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float blend = blend(t);
        float now = age + partial;
        float shake = shakeAt(now, duration * IMPACT, 10.0F, 2.2F);
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend + Mth.sin(now * 3.3F) * shake * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch) + Mth.cos(now * 4.1F) * shake * blend);
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            camera.setPosition(camera.getPosition().lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true;
            }
            pendingShot = null;
        }
    }

    private static float shakeAt(float now, float when, float length, float strength) {
        float d = now - when;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length);
    }

    // ---------------------------------------------------------------------
    // The beam
    // ---------------------------------------------------------------------

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!running() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = progress(partial);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        Matrix4f m = pose.last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer v = buffers.getBuffer(RenderType.lightning());
        float now = age + partial;
        // the ring marking the ground, and the shock ring at the strike
        if (t > 0.05F && t < 0.6F) {
            float grow = BossCutscene.ease((t - 0.05F) / 0.15F);
            float fade = t < IMPACT ? 1.0F : 1.0F - (t - IMPACT) / 0.2F;
            float pulse = 0.85F + 0.15F * Mth.sin(now * 0.9F);
            ring(v, m, 0.03F, 1.4F * grow, 1.9F * grow, 0.35F, 0.7F, 1.0F, 0.6F * fade * pulse);
        }
        if (t > IMPACT && t < IMPACT + 0.18F) {
            float k = (t - IMPACT) / 0.18F;
            float rad = 1.0F + k * 9.0F;
            ring(v, m, 0.06F, rad, rad + 0.8F + k, 0.6F, 0.85F, 1.0F, 0.8F * (1.0F - k));
        }
        float w = beamWidth(t);
        if (w > 0.01F) {
            float bottom = (float) Math.max(0.0D, tipHeight(t));
            float top = 260.0F;
            float flicker = 0.9F + 0.1F * Mth.sin(now * 2.3F);
            column(v, m, bottom, top, w * 1.6F * flicker, 0.15F, 0.35F, 1.0F, 0.18F);
            column(v, m, bottom, top, w * 0.9F, 0.3F, 0.65F, 1.0F, 0.4F);
            column(v, m, bottom, top, w * 0.35F, 0.85F, 0.95F, 1.0F, 0.9F);
        } else if (t > 0.08F && t < 0.22F) {
            // the sky gathering over the ring before it falls
            float k = (t - 0.08F) / 0.14F;
            column(v, m, 200.0F, 260.0F, 0.6F + k * 1.6F, 0.25F, 0.5F, 1.0F, 0.25F * k);
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /** A flat ring on the ground, from radius {@code r0} to {@code r1}, at height {@code y}. */
    private static void ring(VertexConsumer v, Matrix4f m, float y, float r0, float r1, float r, float g, float b, float a) {
        int seg = 40;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg;
            float a1 = Mth.TWO_PI * (i + 1) / seg;
            quad(v, m, Mth.cos(a0) * r0, y, Mth.sin(a0) * r0, Mth.cos(a0) * r1, y, Mth.sin(a0) * r1,
                    Mth.cos(a1) * r1, y, Mth.sin(a1) * r1, Mth.cos(a1) * r0, y, Mth.sin(a1) * r0, r, g, b, a);
        }
    }

    /** An upright tube of light from {@code y0} to {@code y1}. */
    private static void column(VertexConsumer v, Matrix4f m, float y0, float y1, float rad, float r, float g, float b, float a) {
        int seg = 16;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg;
            float a1 = Mth.TWO_PI * (i + 1) / seg;
            float x0 = Mth.cos(a0) * rad;
            float z0 = Mth.sin(a0) * rad;
            float x1 = Mth.cos(a1) * rad;
            float z1 = Mth.sin(a1) * rad;
            quad(v, m, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, r, g, b, a);
        }
    }

    /** Both faces of a quad (the beam is seen from inside and out). */
    private static void quad(VertexConsumer v, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float r, float g, float b, float a) {
        v.addVertex(m, ax, ay, az).setColor(r, g, b, a);
        v.addVertex(m, bx, by, bz).setColor(r, g, b, a);
        v.addVertex(m, cx, cy, cz).setColor(r, g, b, a);
        v.addVertex(m, dx, dy, dz).setColor(r, g, b, a);
        v.addVertex(m, dx, dy, dz).setColor(r, g, b, a);
        v.addVertex(m, cx, cy, cz).setColor(r, g, b, a);
        v.addVertex(m, bx, by, bz).setColor(r, g, b, a);
        v.addVertex(m, ax, ay, az).setColor(r, g, b, a);
    }

    // ---------------------------------------------------------------------
    // The screen: black at first, letterbox bars, the white flash of the strike
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        if (!running()) {
            return;
        }
        float t = progress(delta.getGameTimeDeltaPartialTick(false));
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int bar = (int) (h * 0.1F * blend(t));
        graphics.fill(0, 0, w, bar, 0xFF000000);
        graphics.fill(0, h - bar, w, h, 0xFF000000);
        float black = t < 0.08F ? 1.0F - t / 0.08F : 0.0F;
        float flash = t < IMPACT ? 0.0F : t < IMPACT + 0.02F ? (t - IMPACT) / 0.02F : Math.max(0.0F, 1.0F - (t - IMPACT - 0.02F) / 0.1F);
        if (black > 0.0F) {
            graphics.fill(0, 0, w, h, (int) (black * 255.0F) << 24);
        }
        if (flash > 0.0F) {
            graphics.fill(0, 0, w, h, (int) (flash * 0.85F * 255.0F) << 24 | 0xE8F4FF);
        }
    }

    // ---------------------------------------------------------------------
    // Locked controls, hidden HUD, the traveller hidden until the strike
    // ---------------------------------------------------------------------

    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (hidesPlayer() && event.getEntity() == Minecraft.getInstance().player) {
            event.setCanceled(true);
        }
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (at != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (at != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (at != null) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (at != null) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (running() && !LAYER.equals(event.getName()) && !IslandIntro.LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
