package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.SafChat;
import com.marco.otherside.client.model.SafModel;
import com.marco.otherside.entity.SafDialogue;
import com.marco.otherside.entity.SafCoreEntity;
import com.marco.otherside.entity.SafEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Saf's monitor, its screen showing her face of the moment (and glowing, unless she is off). */
public class SafRenderer<T extends SafEntity> extends EntityRenderer<T> {

    /** How much bigger than the Blockbench model she is drawn (4.5 blocks wide). */
    public static final float SCALE = 1.5F;

    private final SafModel model;

    public SafRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SafModel(context.bakeLayer(SafModel.LAYER_LOCATION));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(T saf, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        String face = face(saf, saf.tickCount);
        float yaw = Mth.rotLerp(partialTicks, saf.yRotO, saf.getYRot());
        float pitch = Mth.lerp(partialTicks, saf.xRotO, saf.getXRot());
        float t = saf.tickCount + partialTicks;
        pose.pushPose();
        if (saf instanceof SafCoreEntity core) {
            int state = core.getState();
            if (state == SafEntity.STATE_FIGHT || state == SafEntity.STATE_BOOTING) {
                // hovering: a slow bob and sway
                pose.translate(0.0D, Mth.sin(t * 0.08F) * 0.15F, 0.0D);
                yaw += Mth.sin(t * 0.05F) * 3.0F;
            } else if (state == SafEntity.STATE_STUNNED || state == SafEntity.STATE_DYING) {
                // dazed: shaking, her screen hanging askew
                float shake = state == SafEntity.STATE_DYING ? 0.08F : 0.04F;
                pose.translate(Mth.sin(t * 2.3F) * shake, Mth.sin(t * 1.7F) * shake, Mth.cos(t * 2.9F) * shake);
                pose.mulPose(Axis.ZP.rotationDegrees(8.0F + Mth.sin(t * 0.4F) * 4.0F));
            }
        }
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        // the screen tilts round its middle toward who she looks at
        pose.translate(0.0D, SafEntity.SCREEN_HEIGHT, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(0.0D, -SafEntity.SCREEN_HEIGHT, 0.0D);
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0.0D, -1.501D, 0.0D);
        this.model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture(face))), light, OverlayTexture.NO_OVERLAY);
        ResourceLocation glow = glow(face);
        if (glow != null) {
            this.model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        Vector3f[] sockets = null;
        Vector3f[] outs = null;
        if (saf instanceof SafCoreEntity) {
            Matrix4f m = pose.last().pose();
            sockets = new Vector3f[CABLE_SOCKETS.length];
            outs = new Vector3f[CABLE_SOCKETS.length];
            for (int i = 0; i < sockets.length; i++) {
                float[] c = CABLE_SOCKETS[i];
                sockets[i] = m.transformPosition(new Vector3f(c[0] / 16.0F, c[1] / 16.0F, c[2] / 16.0F));
                // out of the back, a little up
                outs[i] = m.transformPosition(new Vector3f(c[0] / 16.0F, (c[1] - 0.6F) / 16.0F, (c[2] + 1.0F) / 16.0F)).sub(sockets[i]);
            }
        }
        pose.popPose();
        if (saf instanceof SafCoreEntity core) {
            renderMonitorCables(core, partialTicks, t, pose, buffers, light, sockets, outs);
            renderLasers(core, partialTicks, pose, buffers);
            if (core.isFighting()) {
                renderShields(core, partialTicks, pose, buffers);
                renderAttack(core, partialTicks, pose, buffers);
            }
        }
        super.render(saf, entityYaw, partialTicks, pose, buffers, light);
    }

    /** Where her monitor's cables come out of its back (model pixels; the back is at z 8, the top at y -7). */
    private static final float[][] CABLE_SOCKETS = {
            {-15.0F, -2.0F, 8.2F}, {-6.0F, -4.5F, 8.2F}, {3.0F, -3.0F, 8.2F}, {12.0F, -4.0F, 8.2F}, {17.0F, 6.0F, 8.2F}, {-19.0F, 9.0F, 8.2F}};

    /**
     * The thick cables from the back of her monitor up into the ceiling, where they are clamped in a ring over her:
     * they sway slowly (out of step with each other) and stretch when she drops, dazed.
     */
    private static void renderMonitorCables(SafCoreEntity core, float partialTicks, float t, PoseStack pose, MultiBufferSource buffers, int light,
                                            Vector3f[] sockets, Vector3f[] outs) {
        if (sockets == null) {
            return;
        }
        double ex = Mth.lerp(partialTicks, core.xo, core.getX());
        double ey = Mth.lerp(partialTicks, core.yo, core.getY());
        double ez = Mth.lerp(partialTicks, core.zo, core.getZ());
        Vec3 h = core.getHome();
        float roof = (float) (h.y + SafCoreEntity.ROOF - ey);
        VertexConsumer buffer = buffers.getBuffer(SafCables.renderType());
        PoseStack.Pose last = pose.last();
        boolean shaking = core.getState() == SafEntity.STATE_STUNNED || core.getState() == SafEntity.STATE_DYING;
        for (int i = 0; i < sockets.length; i++) {
            // clamped in a ring over her home, each cable to its own spot (fixed: they wind a little as she turns)
            double a = i * Math.PI * 2.0D / sockets.length + 0.4D;
            double r = 2.2D + (i % 2) * 1.1D;
            Vector3f top = new Vector3f((float) (h.x + Math.cos(a) * r - ex), roof, (float) (h.z + Math.sin(a) * r - ez));
            float sway = Mth.sin(t * 0.035F + i * 2.3F) * 0.4F + (shaking ? Mth.sin(t * 1.3F + i) * 0.25F : 0.0F);
            Vector3f pull = new Vector3f(sway, 0.0F, Mth.cos(t * 0.03F + i * 1.7F) * 0.4F);
            SafCables.draw(last, buffer, sockets[i], outs[i], top, pull, i % 2 == 0 ? 0.16F : 0.12F, light);
            SafCables.clamp(last, buffer, top, 0.3F, 0.45F, light);
        }
    }

    /**
     * Her core's lasers, from the ceiling down to the floor: a thin flickering red line while one is marked, then a
     * thick burning beam when it strikes.
     */
    private static void renderLasers(SafCoreEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        long gameTime = core.level().getGameTime();
        double ex = Mth.lerp(partialTicks, core.xo, core.getX());
        double ey = Mth.lerp(partialTicks, core.yo, core.getY());
        double ez = Mth.lerp(partialTicks, core.zo, core.getZ());
        int height = (int) (SafCoreEntity.HOVER + SafCoreEntity.CEILING);
        for (double[] laser : core.lasers()) {
            float age = gameTime - (long) laser[3] + partialTicks;
            if (age < 0.0F || age > SafCoreEntity.LASER_WARNING + SafCoreEntity.LASER_FIRE) {
                continue;
            }
            pose.pushPose();
            pose.translate(laser[0] - 0.5D - ex, laser[1] - ey, laser[2] - 0.5D - ez);
            if (age < SafCoreEntity.LASER_WARNING) {
                // the aim: brighter as it is about to strike
                int alpha = (int) (90 + 140 * age / SafCoreEntity.LASER_WARNING) & 255;
                if (((int) age / 2) % 2 == 0) {
                    BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTicks, 1.0F, gameTime, 0, height,
                            alpha << 24 | 0xFF3020, 0.04F, 0.12F);
                }
            } else {
                float fire = (age - SafCoreEntity.LASER_WARNING) / SafCoreEntity.LASER_FIRE;
                float radius = 0.45F * (1.0F - fire * 0.7F);
                BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTicks, 2.0F, gameTime, 0, height,
                        0xFFFF4A30, radius, radius + 0.35F);
            }
            pose.popPose();
        }
    }

    /** The shields round her racks: see-through cyan boxes, flickering, with a band of light running up them. */
    private static void renderShields(SafCoreEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        if (!core.shieldsUp() || core.getState() == SafEntity.STATE_BOOTING) {
            return;
        }
        double ex = Mth.lerp(partialTicks, core.xo, core.getX());
        double ey = Mth.lerp(partialTicks, core.yo, core.getY());
        double ez = Mth.lerp(partialTicks, core.zo, core.getZ());
        float t = core.tickCount + partialTicks;
        // a column of rack blocks gets one box
        Map<Long, int[]> columns = new HashMap<>();
        for (BlockPos rack : core.racks()) {
            columns.merge(((long) rack.getX() << 32) ^ (rack.getZ() & 0xFFFFFFFFL), new int[]{rack.getX(), rack.getZ(), rack.getY(), rack.getY()},
                    (a, b) -> new int[]{a[0], a[1], Math.min(a[2], b[2]), Math.max(a[3], b[3])});
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (int[] c : columns.values()) {
            float pulse = 0.18F + 0.08F * Mth.sin(t * 0.25F + c[0] * 0.7F);
            float x0 = (float) (c[0] - 0.2D - ex), x1 = (float) (c[0] + 1.2D - ex);
            float y0 = (float) (c[2] - 0.05D - ey), y1 = (float) (c[3] + 1.2D - ey);
            float z0 = (float) (c[1] - 0.2D - ez), z1 = (float) (c[1] + 1.2D - ez);
            box(buffer, m, x0, y0, z0, x1, y1, z1, 0.3F, 0.85F, 1.0F, pulse);
            // the band running up
            float band = y0 + ((t * 0.06F + c[1] * 0.3F) % 1.0F) * (y1 - y0);
            box(buffer, m, x0 - 0.01F, band, z0 - 0.01F, x1 + 0.01F, Math.min(y1, band + 0.12F), z1 + 0.01F, 0.6F, 1.0F, 1.0F, 0.35F);
        }
    }

    /** The beam sweeping along the floor (thin while it is only shown), or the ring of fire spreading out. */
    private static void renderAttack(SafCoreEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        CompoundTag attack = core.attack();
        if (attack.isEmpty()) {
            return;
        }
        long gameTime = core.level().getGameTime();
        float age = gameTime - attack.getLong("t") + partialTicks;
        double ex = Mth.lerp(partialTicks, core.xo, core.getX());
        double ey = Mth.lerp(partialTicks, core.yo, core.getY());
        double ez = Mth.lerp(partialTicks, core.zo, core.getZ());
        Vec3 h = core.getHome();
        double floor = core.floorY();
        int n = Math.max(1, attack.getInt("n"));
        if (attack.getInt("k") == SafCoreEntity.ATTACK_SWEEP) {
            VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = pose.last().pose();
            boolean shown = age < SafCoreEntity.SWEEP_WARNING;
            double base = SafCoreEntity.sweepAngle(attack, age);
            float cx = (float) (h.x - ex), cz = (float) (h.z - ez), cy = (float) (floor + 0.45D - ey);
            float length = (float) SafCoreEntity.PLATFORM_RADIUS + 0.5F;
            for (int arm = 0; arm < n; arm++) {
                float a = (float) (base + arm * Math.PI * 2.0D / n);
                if (shown) {
                    // where it will start: a thin flickering line
                    if (((int) age / 2) % 2 == 0) {
                        beam(buffer, m, cx, cy, cz, a, length, 0.04F, 1.0F, 0.2F, 0.12F, 0.8F);
                    }
                } else {
                    float flicker = 0.85F + 0.15F * Mth.sin(age * 1.7F);
                    beam(buffer, m, cx, cy, cz, a, length, 0.12F, 1.0F, 0.85F, 0.6F, 0.95F * flicker);
                    beam(buffer, m, cx, cy, cz, a, length, 0.3F, 1.0F, 0.3F, 0.1F, 0.45F * flicker);
                    // its trail, fading behind it
                    for (int k = 1; k <= 4; k++) {
                        float back = (float) (attack.getInt("s") * k * 0.06D);
                        beam(buffer, m, cx, cy - 0.1F, cz, a - back, length, 0.22F, 1.0F, 0.25F, 0.05F, 0.2F / k);
                    }
                }
            }
            return;
        }
        if (attack.getInt("k") != SafCoreEntity.ATTACK_PULSE) {
            return; // her arms' attacks are drawn by the arms
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        float cx = (float) (h.x - ex), cz = (float) (h.z - ez), y0 = (float) (floor + 0.02D - ey);
        if (age < SafCoreEntity.PULSE_WARNING) {
            // charging: a glowing ring under her, growing
            float r = 0.5F + 2.5F * age / SafCoreEntity.PULSE_WARNING;
            ring(buffer, m, cx, y0, cz, r, 0.15F, 1.0F, 0.5F, 0.1F, 0.25F + 0.25F * age / SafCoreEntity.PULSE_WARNING);
            return;
        }
        for (int i = 0; i < n; i++) {
            float r = (float) SafCoreEntity.pulseRadius(age, i);
            if (r < 1.0F || r > SafCoreEntity.PLATFORM_RADIUS + 1.0F) {
                continue;
            }
            float fade = Mth.clamp((float) (SafCoreEntity.PLATFORM_RADIUS + 1.0D - r) / 2.0F, 0.0F, 1.0F);
            ring(buffer, m, cx, y0, cz, r, 0.9F, 1.0F, 0.45F, 0.08F, 0.75F * fade);
            ring(buffer, m, cx, y0, cz, r - 0.25F, 0.5F, 1.0F, 0.85F, 0.3F, 0.5F * fade);
        }
    }

    /** A bar of light along the floor from ({@code cx}, {@code cz}) at angle {@code a}, {@code half} thick each way. */
    private static void beam(VertexConsumer b, Matrix4f m, float cx, float cy, float cz, float a, float length, float half,
                             float red, float green, float blue, float alpha) {
        float dx = Mth.cos(a), dz = Mth.sin(a);
        float px = -dz * half, pz = dx * half;
        float x1 = cx + dx * length, z1 = cz + dz * length;
        // flat on top and bottom, and the two sides
        quad(b, m, cx + px, cy + half, cz + pz, x1 + px, cy + half, z1 + pz, x1 - px, cy + half, z1 - pz, cx - px, cy + half, cz - pz, red, green, blue, alpha);
        quad(b, m, cx + px, cy - half, cz + pz, x1 + px, cy - half, z1 + pz, x1 - px, cy - half, z1 - pz, cx - px, cy - half, cz - pz, red, green, blue, alpha);
        quad(b, m, cx + px, cy - half, cz + pz, x1 + px, cy - half, z1 + pz, x1 + px, cy + half, z1 + pz, cx + px, cy + half, cz + pz, red, green, blue, alpha);
        quad(b, m, cx - px, cy - half, cz - pz, x1 - px, cy - half, z1 - pz, x1 - px, cy + half, z1 - pz, cx - px, cy + half, cz - pz, red, green, blue, alpha);
    }

    /** A band round ({@code cx}, {@code cz}) at radius {@code r}, {@code height} tall, seen from both sides. */
    private static void ring(VertexConsumer b, Matrix4f m, float cx, float y, float cz, float r, float height, float red, float green, float blue, float alpha) {
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0D / segments), a1 = (float) ((i + 1) * Math.PI * 2.0D / segments);
            float x0 = cx + Mth.cos(a0) * r, z0 = cz + Mth.sin(a0) * r, x1 = cx + Mth.cos(a1) * r, z1 = cz + Mth.sin(a1) * r;
            quad(b, m, x0, y, z0, x1, y, z1, x1, y + height, z1, x0, y + height, z0, red, green, blue, alpha);
        }
    }

    private static void box(VertexConsumer b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float bl, float a) {
        quad(b, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, bl, a);
        quad(b, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, bl, a);
        quad(b, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, bl, a);
        quad(b, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r, g, bl, a);
        quad(b, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, bl, a * 0.6F);
    }

    /** A quad drawn on both sides. */
    private static void quad(VertexConsumer b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, float r, float g, float bl, float a) {
        b.addVertex(m, x0, y0, z0).setColor(r, g, bl, a);
        b.addVertex(m, x1, y1, z1).setColor(r, g, bl, a);
        b.addVertex(m, x2, y2, z2).setColor(r, g, bl, a);
        b.addVertex(m, x3, y3, z3).setColor(r, g, bl, a);
        b.addVertex(m, x3, y3, z3).setColor(r, g, bl, a);
        b.addVertex(m, x2, y2, z2).setColor(r, g, bl, a);
        b.addVertex(m, x1, y1, z1).setColor(r, g, bl, a);
        b.addVertex(m, x0, y0, z0).setColor(r, g, bl, a);
    }

    /** Her face now: off, booting (glitching), the mood of the line she is saying, talking, or at rest. */
    public static String face(SafEntity saf, int ticks) {
        int state = saf.getState();
        if (state == SafEntity.STATE_OFF || state == SafEntity.STATE_DEAD) {
            return "off";
        }
        if (state == SafEntity.STATE_BOOTING || state == SafEntity.STATE_STUNNED || state == SafEntity.STATE_DYING) {
            return ticks / 2 % 2 == 0 ? "glitch1" : "glitch2";
        }
        SafDialogue.Mood mood = SafChat.moodOf(saf);
        if (mood == null && saf.isCore()) {
            mood = SafDialogue.Mood.EVIL; // fighting, she wears her grin
        }
        boolean talking = SafChat.isTyping(saf) || saf.isTalking();
        if (mood == SafDialogue.Mood.EVIL) {
            return !talking ? "evil" : ticks / 4 % 2 == 0 ? "evil_talk1" : "evil_talk2";
        }
        if (mood == SafDialogue.Mood.SCARY) {
            return ticks / 8 % 2 == 0 ? "scary1" : "scary2";
        }
        if (mood == SafDialogue.Mood.GLITCH) {
            return ticks / 3 % 2 == 0 ? "glitch1" : "glitch2";
        }
        if (talking) {
            return ticks / 4 % 2 == 0 ? "talk1" : "talk2";
        }
        if (mood == SafDialogue.Mood.HAPPY) {
            return "happy";
        }
        // now and then a flicker
        return (ticks + saf.getId() * 37) % 260 < 3 ? "glitch1" : "idle";
    }

    public static ResourceLocation texture(String face) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf/" + face + ".png");
    }

    @Nullable
    private static ResourceLocation glow(String face) {
        return face.equals("off") ? null : ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf/" + face + "_glow.png");
    }

    @Override
    public ResourceLocation getTextureLocation(T saf) {
        return texture("idle");
    }
}
