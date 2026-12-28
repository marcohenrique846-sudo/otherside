package com.marco.otherside.client.hearth;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.HearthGate;
import com.marco.otherside.hearth.Hearthlands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.89.0, 1.96.0 made anew: a player born again in the Hearthlands is put together out of light ({@link HearthGate#rise}).
 * <ol>
 *   <li>the screen opens out of white; a circle of light kindles on the ground, its runes turning, and motes gather to it
 *       from all round (0–15%);</li>
 *   <li>the body is built: shards of it, each with its bit of the player's own skin ({@link SkinShards}), come in along
 *       spirals and settle where they belong, each with a spark, from the feet up to the head (8–74%);</li>
 *   <li>a flash, and there stands the player, coming down with a little give; a ring of sparks runs out and the light goes
 *       down into the ground (76–100%).</li>
 * </ol>
 * The player who rises sees it from in front of themselves (third person) with the hotbar hidden; the others near see
 * it too.
 */
public final class LightRebirth {

    public static final ResourceLocation FLASH_LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "rebirth_flash");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/misc/rebirth_glow.png");
    private static final ResourceLocation BEAM = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/misc/rebirth_beam.png");

    private static final ResourceLocation SPARK = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/misc/rebirth_spark.png");
    /** When the body is whole: from here on the player themselves is drawn. */
    static final float WHOLE = 0.76F;

    /** Who is rising: entity id → client game time it began. */
    private static final Map<Integer, Long> RISING = new HashMap<>();
    private static CameraType before;
    private static boolean mine;

    private LightRebirth() {
    }

    /** The player's pitch while rising (looking up, so the camera in front is above and looks down on them). */
    static final float CAMERA_PITCH = HearthGate.RISE_PITCH;

    /** The camera stands further off at first, to see the circle and what flies in whole, and draws nearer as the body is built. */
    public static void onCameraDistance(net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent event) {
        if (mine) {
            Player player = Minecraft.getInstance().player;
            float t = player == null ? 0.0F : Math.max(0.0F, progress(player, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
            event.setDistance(Math.max(event.getDistance(), 6.2F - 2.4F * smooth(t / WHOLE)));
        }
    }

    /** Where the local player is held while rising. */
    private static Vec3 anchor;

    /**
     * The way to face so that the camera in front, above and away, has the clearest view (eight ways tried; the camera
     * would otherwise come up against a tree's crown or a wall and end up in one's face).
     */
    static float clearest(Player player) {
        Vec3 eye = player.getEyePosition();
        float best = player.getYRot();
        double far = -1.0D;
        for (int i = 0; i < 8; i++) {
            float yaw = player.getYRot() + i * 45.0F;
            Vec3 look = Vec3.directionFromRotation(HearthGate.RISE_PITCH, yaw);
            var hit = player.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(look.scale(7.5D)),
                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            double d = hit.getLocation().distanceTo(eye);
            if (d > far + 0.5D) {
                far = d;
                best = yaw;
            }
        }
        return best;
    }

    /** Aimed a little lower than the eyes, at the body coming up out of the ground. */
    public static void onAngles(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mine && mc.player != null && !mc.options.getCameraType().isFirstPerson()) {
            float t = progress(mc.player, (float) event.getPartialTick());
            if (t >= 0.0F) {
                event.setPitch(event.getPitch() + 12.0F * (float) (1.0D - t * 0.5D));
            }
        }
    }

    public static void start(HearthGate.Rise rise) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        RISING.put(rise.entityId(), mc.level.getGameTime());
        if (mc.player != null && rise.entityId() == mc.player.getId() && !mine) {
            mine = true;
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            anchor = mc.player.position();
            mc.player.setYRot(clearest(mc.player));
            mc.player.yRotO = mc.player.getYRot();
        }
    }

    /** How far through its rising {@code entity} is (0–1), or -1 if it is not rising. */
    static float progress(Entity entity, float partialTick) {
        Long since = RISING.get(entity.getId());
        if (since == null || entity.level() == null) {
            return -1.0F;
        }
        return Mth.clamp((entity.level().getGameTime() - since + partialTick) / HearthGate.RISE_TICKS, 0.0F, 1.0F);
    }

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** How tall the body stands as it comes to itself (1: as ever): it gives a little and comes up again, twice, less each time. */
    static float give(float t) {
        float k = (t - WHOLE) / (1.0F - WHOLE);
        return k <= 0.0F ? 1.0F : 1.0F - 0.13F * Mth.sin(k * Mth.PI * 3.0F) * (1.0F - k) * (1.0F - k);
    }

    /** How bright the light is (0–1): kindles, holds, and sinks back into the ground. */
    static float light(float t) {
        return smooth(t / 0.2F) * (1.0F - smooth((t - 0.78F) / 0.22F));
    }

    // ------------------------------------------------------------------ the body

    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        float t = progress(event.getEntity(), event.getPartialTick());
        if (t < 0.0F) {
            return;
        }
        if (t < WHOLE && event.getEntity() instanceof AbstractClientPlayer player) {
            event.setCanceled(true);
            SkinShards.draw(player, t, Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            return;
        }
        float tall = give(t);
        float wide = 1.0F / Mth.sqrt(tall);
        event.getPoseStack().scale(wide, tall, wide);
    }

    // ------------------------------------------------------------------ the light on the ground

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || RISING.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (var e : RISING.entrySet()) {
            Entity who = mc.level.getEntity(e.getKey());
            if (who == null) {
                continue;
            }
            float t = progress(who, pt);
            float l = light(t);
            if (l <= 0.0F) {
                continue;
            }
            float age = mc.level.getGameTime() - e.getValue() + pt;
            Vec3 at = who.getPosition(pt);
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y + 0.03D, at.z - cam.z);
            // the circle: two layers turning against each other, breathing
            float r = 0.6F + 1.9F * smooth(t / 0.18F) + 0.08F * Mth.sin(age * 0.2F);
            disc(pose, buffers.getBuffer(RenderType.eyes(GLOW)), r, age * 1.4F, l * 0.7F, 0.62F, 0.9F, 1.0F);
            disc(pose, buffers.getBuffer(RenderType.eyes(GLOW)), r * 0.72F, -age * 2.3F, l * 0.5F, 0.85F, 0.7F, 1.0F);
            // the pillar
            float hgt = 4.5F * smooth(t / 0.22F);
            float width = 0.42F + 0.06F * Mth.sin(age * 0.33F);
            VertexConsumer beam = buffers.getBuffer(RenderType.eyes(BEAM));
            for (int i = 0; i < 2; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(age * 2.0F + i * 90.0F));
                pillar(pose, beam, width, hgt, l * 0.16F);
                pose.popPose();
            }
            if (who instanceof AbstractClientPlayer player && t < WHOLE + 0.04F) {
                sparks(player, t, pt, pose, buffers.getBuffer(RenderType.eyes(SPARK)), event.getCamera().rotation());
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.eyes(SPARK));
        buffers.endBatch(RenderType.eyes(GLOW));
        buffers.endBatch(RenderType.eyes(BEAM));
    }

    /** A soft light on every shard in flight, and a flare as it settles. */
    private static void sparks(AbstractClientPlayer player, float t, float pt, PoseStack pose, VertexConsumer vc, Quaternionf facing) {
        float yaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        Matrix4f m = pose.last().pose();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(facing);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(facing);
        for (SkinShards.Shard s : SkinShards.of(player)) {
            float k = SkinShards.along(s, t);
            if (s.outer() || k <= 0.0F || k > 1.45F) {
                continue;
            }
            float flare = Math.max(0.0F, 1.0F - Math.abs(k - 1.0F) / 0.45F);
            float size = 0.05F + 0.13F * flare;
            float much = 0.3F * smooth(k * 4.0F) * (k < 1.0F ? 1.0F : 0.0F) + 0.5F * flare * flare;
            Vector3f p = SkinShards.place(s, t, yaw);
            int a = Math.round(Mth.clamp(much, 0.0F, 1.0F) * 255.0F);
            // cyan and violet by turns
            boolean violet = s.turn() > 2.7F;
            int r = violet ? 200 : 150;
            int g = violet ? 165 : 230;
            for (int i = 0; i < 4; i++) {
                float x = i == 0 || i == 3 ? -size : size;
                float y = i < 2 ? -size : size;
                vertex(vc, m, p.x + right.x * x + up.x * y, p.y + right.y * x + up.y * y, p.z + right.z * x + up.z * y, x < 0 ? 0.0F : 1.0F, y < 0 ? 1.0F : 0.0F, r, g, 255, a);
            }
        }
    }

    private static void disc(PoseStack pose, VertexConsumer vc, float r, float spin, float alpha, float red, float green, float blue) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        Matrix4f m = pose.last().pose();
        int a = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        int cr = Math.round(red * 255.0F);
        int cg = Math.round(green * 255.0F);
        int cb = Math.round(blue * 255.0F);
        vertex(vc, m, -r, 0.0F, -r, 0.0F, 0.0F, cr, cg, cb, a);
        vertex(vc, m, -r, 0.0F, r, 0.0F, 1.0F, cr, cg, cb, a);
        vertex(vc, m, r, 0.0F, r, 1.0F, 1.0F, cr, cg, cb, a);
        vertex(vc, m, r, 0.0F, -r, 1.0F, 0.0F, cr, cg, cb, a);
        pose.popPose();
    }

    private static void pillar(PoseStack pose, VertexConsumer vc, float w, float h, float alpha) {
        Matrix4f m = pose.last().pose();
        int a = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        // both faces, so it shows from either side
        vertex(vc, m, -w, 0.0F, 0.0F, 0.0F, 1.0F, 190, 235, 255, a);
        vertex(vc, m, w, 0.0F, 0.0F, 1.0F, 1.0F, 190, 235, 255, a);
        vertex(vc, m, w, h, 0.0F, 1.0F, 0.0F, 190, 235, 255, a);
        vertex(vc, m, -w, h, 0.0F, 0.0F, 0.0F, 190, 235, 255, a);
        vertex(vc, m, -w, h, 0.0F, 0.0F, 0.0F, 190, 235, 255, a);
        vertex(vc, m, w, h, 0.0F, 1.0F, 0.0F, 190, 235, 255, a);
        vertex(vc, m, w, 0.0F, 0.0F, 1.0F, 1.0F, 190, 235, 255, a);
        vertex(vc, m, -w, 0.0F, 0.0F, 0.0F, 1.0F, 190, 235, 255, a);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int r, int g, int b, int a) {
        // additive (ONE, ONE) blending takes no notice of alpha: the strength goes into the colour itself
        vc.addVertex(m, x, y, z).setColor(r * a / 255, g * a / 255, b * a / 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
    }

    // ------------------------------------------------------------------ the motes, and the end

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            RISING.clear();
            restore(mc);
            return;
        }
        if (mine && mc.player != null) {
            // the front camera takes the player's pitch the other way round: looking up puts it above, looking down
            mc.player.setXRot(CAMERA_PITCH);
            mc.player.xRotO = CAMERA_PITCH;
            if (anchor != null) {
                mc.player.setDeltaMovement(Vec3.ZERO);
                mc.player.setPos(anchor);
            }
        }
        var it = RISING.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Entity who = mc.level.getEntity(e.getKey());
            long age = mc.level.getGameTime() - e.getValue();
            if (who == null || age > HearthGate.RISE_TICKS + 2 || age < 0) {
                if (mc.player != null && e.getKey() == mc.player.getId()) {
                    restore(mc);
                }
                it.remove();
                continue;
            }
            float t = age / (float) HearthGate.RISE_TICKS;
            var rand = mc.level.random;
            double x = who.getX();
            double y = who.getY();
            double z = who.getZ();
            float l = light(t);
            // a ring of light on the ground (few of them: what is to be seen is the body being built)
            for (int i = age % 3 == 0 ? 0 : 1; i < 1 && l > 0.1F; i++) {
                double ang = rand.nextDouble() * Math.PI * 2.0D;
                double rr = 1.9D + rand.nextDouble() * 0.7D * smooth(t / 0.18F);
                mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(ang) * rr, y + 0.05D, z + Math.sin(ang) * rr,
                        0.0D, 0.02D + rand.nextDouble() * 0.04D, 0.0D);
            }
            // motes gathering from all round to where the body is being built
            if (t < 0.66F) {
                double at = y + 0.1D + 1.7D * smooth((t - 0.1F) / 0.55F);
                for (int i = 0; i < 4; i++) {
                    double ang = rand.nextDouble() * Math.PI * 2.0D;
                    double rr = 2.4D + rand.nextDouble() * 1.4D;
                    double dx = Math.cos(ang) * rr;
                    double dz = Math.sin(ang) * rr;
                    double dy = rand.nextDouble() * 2.6D;
                    // (inwards, and a little round it)
                    mc.level.addParticle(i > 0 || age % 4 > 0 ? Hearthlands.VIOLET_MOTE.get() : ParticleTypes.END_ROD, x + dx, y + dy, z + dz,
                            -dx * 0.07D - dz * 0.03D, (at - y - dy) * 0.05D, -dz * 0.07D + dx * 0.03D);
                }
            }
            if (who instanceof AbstractClientPlayer player && t < WHOLE) {
                // a trail behind some of the shards, a spark where one settles
                var shards = SkinShards.of(player);
                for (int i = 0; i < 26; i++) {
                    SkinShards.Shard s = shards.get(rand.nextInt(shards.size()));
                    float k = SkinShards.along(s, t);
                    if (k > 0.05F && k < 1.15F) {
                        Vector3f p = SkinShards.place(s, t, player.yBodyRot);
                        mc.level.addParticle(k > 0.9F ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.GLOW, x + p.x, y + p.y, z + p.z, 0.0D, 0.01D, 0.0D);
                    }
                }
                // a chime climbing with the body
                if (age % 7 == 0 && t > SkinShards.FROM) {
                    mc.level.playLocalSound(x, y + 1.0D, z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.7F, 0.6F + 1.2F * t, false);
                }
            }
            if (age == Math.round(HearthGate.RISE_TICKS * WHOLE)) {
                // whole: a ring of sparks running out over the ground, and light off the body
                for (int i = 0; i < 32; i++) {
                    double ang = Math.PI * 2.0D * i / 32.0D;
                    mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(ang) * 0.5D, y + 0.1D, z + Math.sin(ang) * 0.5D,
                            Math.cos(ang) * 0.28D, 0.01D, Math.sin(ang) * 0.28D);
                }
                for (int i = 0; i < 40; i++) {
                    double ang = rand.nextDouble() * Math.PI * 2.0D;
                    double sp = 0.05D + rand.nextDouble() * 0.12D;
                    mc.level.addParticle(i % 3 == 0 ? ParticleTypes.FIREWORK : Hearthlands.VIOLET_MOTE.get(), x + Math.cos(ang) * 0.35D,
                            y + rand.nextDouble() * 1.9D, z + Math.sin(ang) * 0.35D, Math.cos(ang) * sp, 0.03D + rand.nextDouble() * 0.08D, Math.sin(ang) * sp);
                }
            }
        }
    }

    private static void restore(Minecraft mc) {
        if (mine) {
            mine = false;
            anchor = null;
            if (before != null) {
                mc.options.setCameraType(before);
            }
            before = null;
        }
    }

    // ------------------------------------------------------------------ the screen

    /** While one rises, the hotbar and the rest of the HUD are hidden (the flash is not). */
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mine && mc.player != null && RISING.containsKey(mc.player.getId()) && !event.getName().equals(FLASH_LAYER)) {
            event.setCanceled(true);
        }
    }

    /** White over the screen: opening out of it at the start, and a flash as one stands. */
    public static void renderFlash(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float t = progress(mc.player, delta.getGameTimeDeltaPartialTick(false));
        if (t < 0.0F) {
            return;
        }
        float white = Math.max(1.0F - smooth(t / 0.12F), 0.6F * Math.max(0.0F, 1.0F - Math.abs(t - WHOLE) / 0.05F));
        if (white > 0.0F) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), Math.round(white * 255.0F) << 24 | 0xF4F8FF);
        }
        // a soft vignette of light at the edges while the light is up
        float l = light(t) * 0.2F;
        if (l > 0.0F) {
            int c = Math.round(l * 255.0F) << 24 | 0xBFE9FF;
            int h = g.guiHeight() / 5;
            g.fillGradient(0, 0, g.guiWidth(), h, c, 0x00BFE9FF);
            g.fillGradient(0, g.guiHeight() - h, g.guiWidth(), g.guiHeight(), 0x00BFE9FF, c);
        }
    }

    /** Whether {@code player} is rising on this client (for tests of the client state). */
    public static boolean isRising(Player player) {
        return RISING.containsKey(player.getId());
    }
}
