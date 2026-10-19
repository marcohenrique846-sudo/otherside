package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Meteor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Meteor spell ({@link Meteor}) on the clients: a tumbling rock of magma wrapped in a glowing fireball, a long
 * tail of fire behind it and a trail of flames and smoke, falling slanted from the sky onto a red ring on the ground
 * that tightens as it nears; when it hits, a burst of embers and the camera shakes for those near.
 */
public final class MeteorRenderer {

    /** Ticks the ring and the shaking last after the hit. */
    private static final int AFTER = 16;
    private static final BlockState ROCK = Blocks.MAGMA_BLOCK.defaultBlockState();

    private record Falling(Vec3 from, Vec3 to, float size, long hitAt, int fall, float spin) {
        /** How far down (0 to 1) at {@code time}: it speeds up as it falls. */
        float along(float time) {
            float t = Mth.clamp(1.0F - (this.hitAt - time) / this.fall, 0.0F, 1.0F);
            return t * (0.5F + 0.5F * t);
        }

        Vec3 at(float time) {
            return this.from.lerp(this.to, along(time));
        }
    }

    private static final List<Falling> FALLING = new ArrayList<>();

    private MeteorRenderer() {
    }

    public static void init() {
        Meteor.client = shown -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                FALLING.add(new Falling(shown.from(), shown.to(), shown.size(), mc.level.getGameTime() + shown.fall(), shown.fall(),
                        mc.level.random.nextFloat() * 360.0F));
            }
        };
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FALLING.clear();
            return;
        }
        long now = mc.level.getGameTime();
        FALLING.removeIf(f -> now > f.hitAt() + AFTER);
        if (mc.isPaused()) {
            return;
        }
        for (Falling f : FALLING) {
            long left = f.hitAt() - now;
            if (left > 0) {
                // flames and smoke streaming off it
                Vec3 p = f.at(now);
                double s = f.size() * 0.4D;
                for (int i = 0; i < 3 + (int) f.size(); i++) {
                    mc.level.addParticle(ParticleTypes.FLAME, p.x + (mc.level.random.nextDouble() - 0.5D) * s, p.y + (mc.level.random.nextDouble() - 0.5D) * s,
                            p.z + (mc.level.random.nextDouble() - 0.5D) * s, 0.0D, 0.02D, 0.0D);
                }
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 0.0D, 0.05D, 0.0D);
                if (f.size() > 2.0F) {
                    mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 0.0D, 0.02D, 0.0D);
                    mc.level.addParticle(ParticleTypes.LAVA, p.x, p.y, p.z, 0.0D, 0.0D, 0.0D);
                }
            } else if (left == 0) {
                // the hit: embers flung up and out
                int count = (int) (40 * f.size());
                for (int i = 0; i < count; i++) {
                    double a = mc.level.random.nextDouble() * Math.PI * 2.0D;
                    double speed = (0.2D + mc.level.random.nextDouble() * 0.6D) * f.size() * 0.5D;
                    mc.level.addParticle(i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, f.to().x, f.to().y + 0.4D, f.to().z,
                            Math.cos(a) * speed, 0.3D + mc.level.random.nextDouble() * 0.7D, Math.sin(a) * speed);
                }
            }
        }
    }

    /** The camera shakes near a hit: hard at first, dying away. */
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || FALLING.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + (float) event.getPartialTick();
        float shake = 0.0F;
        for (Falling f : FALLING) {
            float since = time - f.hitAt();
            if (since >= 0.0F && since < 12.0F) {
                double d = mc.player.position().distanceTo(f.to());
                float near = (float) Mth.clamp(1.0D - d / (f.size() * 14.0D), 0.0D, 1.0D);
                shake = Math.max(shake, near * (1.0F - since / 12.0F));
            }
        }
        if (shake > 0.0F) {
            event.setPitch(event.getPitch() + Mth.sin(time * 3.3F) * 2.0F * shake);
            event.setYaw(event.getYaw() + Mth.cos(time * 2.9F) * 1.6F * shake);
            event.setRoll(event.getRoll() + Mth.sin(time * 4.1F) * 2.4F * shake);
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || FALLING.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // the rocks themselves
        for (Falling f : FALLING) {
            if (time >= f.hitAt()) {
                continue;
            }
            Vec3 p = f.at(time);
            pose.pushPose();
            pose.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(f.spin() + time * 9.0F));
            pose.mulPose(Axis.XP.rotationDegrees(time * 13.0F));
            pose.scale(f.size() * 0.7F, f.size() * 0.7F, f.size() * 0.7F);
            pose.translate(-0.5D, -0.5D, -0.5D);
            mc.getBlockRenderer().renderSingleBlock(ROCK, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
        // the glow: the fireball, the tail, the ring on the ground
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        for (Falling f : FALLING) {
            draw(pose, glow, camera, f, time);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(PoseStack pose, VertexConsumer glow, Vec3 camera, Falling f, float time) {
        float since = time - f.hitAt();
        // the ring where it hits: tightening as it comes, then fading
        float charge = Mth.clamp(1.0F - (f.hitAt() - time) / f.fall(), 0.0F, 1.0F);
        float ringFade = since <= 0.0F ? Math.min(1.0F, charge * 4.0F) : Mth.clamp(1.0F - since / AFTER, 0.0F, 1.0F);
        if (ringFade > 0.0F) {
            pose.pushPose();
            pose.translate(f.to().x - camera.x, f.to().y - camera.y + 0.05D, f.to().z - camera.z);
            Matrix4f m = pose.last().pose();
            float r = f.size() * (1.0F + 2.5F * (1.0F - charge));
            CataclysmRenderer.ring(m, glow, r, 0.25F * f.size() * 0.5F, 0.6F * ringFade, 1.0F, 0.3F, 0.1F, time * 0.05F, 1.0F);
            if (since > 0.0F) {
                // the shockwave
                CataclysmRenderer.ring(m, glow, f.size() * (2.0F + since * 1.4F), f.size() * 0.6F, 0.5F * ringFade, 1.0F, 0.55F, 0.2F, 0.0F, 1.0F);
            }
            pose.popPose();
        }
        if (since >= 0.0F) {
            return;
        }
        Vec3 p = f.at(time);
        Vec3 dir = f.to().subtract(f.from()).normalize();
        pose.pushPose();
        pose.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
        Matrix4f m = pose.last().pose();
        // the fireball round the rock, facing the camera
        Vec3 toCamera = camera.subtract(p).normalize();
        Vector3f a = perpendicular(toCamera);
        Vector3f b = new Vector3f((float) toCamera.x, (float) toCamera.y, (float) toCamera.z).cross(a).normalize();
        float pulse = 1.0F + 0.08F * Mth.sin(time * 1.7F);
        for (int layer = 0; layer < 3; layer++) {
            float r = f.size() * (0.9F + 0.5F * layer) * pulse;
            float alpha = 0.6F - 0.16F * layer;
            float green = 0.6F - 0.2F * layer;
            disc(m, glow, a, b, r, 1.0F, green, 0.15F, alpha);
        }
        // the tail: crossed ribbons streaming back up the way it came
        float length = f.size() * 9.0F;
        Vector3f back = new Vector3f((float) -dir.x, (float) -dir.y, (float) -dir.z);
        Vector3f across = perpendicular(dir);
        Vector3f across2 = new Vector3f(back).cross(across).normalize();
        for (Vector3f side : new Vector3f[]{across, across2}) {
            float w = f.size() * 0.55F;
            CataclysmRenderer.quad(m, glow,
                    CataclysmRenderer.v(side.x * w, side.y * w, side.z * w, 1.0F, 0.55F, 0.15F, 0.65F),
                    CataclysmRenderer.v(back.x * length, back.y * length, back.z * length, 1.0F, 0.2F, 0.05F, 0.0F),
                    CataclysmRenderer.v(back.x * length, back.y * length, back.z * length, 1.0F, 0.2F, 0.05F, 0.0F),
                    CataclysmRenderer.v(-side.x * w, -side.y * w, -side.z * w, 1.0F, 0.55F, 0.15F, 0.65F));
        }
        pose.popPose();
    }

    /** A unit vector at right angles to {@code d}. */
    private static Vector3f perpendicular(Vec3 d) {
        Vector3f v = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        Vector3f up = Math.abs(d.y) > 0.9D ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
        return v.cross(up).normalize();
    }

    /** A glowing disc in the plane of {@code a} and {@code b}, bright in the middle and fading out. */
    private static void disc(Matrix4f m, VertexConsumer glow, Vector3f a, Vector3f b, float r, float red, float green, float blue, float alpha) {
        int segments = 20;
        for (int k = 0; k < segments; k++) {
            float a0 = k * Mth.TWO_PI / segments;
            float a1 = (k + 1) * Mth.TWO_PI / segments;
            float x0 = (a.x * Mth.cos(a0) + b.x * Mth.sin(a0)) * r;
            float y0 = (a.y * Mth.cos(a0) + b.y * Mth.sin(a0)) * r;
            float z0 = (a.z * Mth.cos(a0) + b.z * Mth.sin(a0)) * r;
            float x1 = (a.x * Mth.cos(a1) + b.x * Mth.sin(a1)) * r;
            float y1 = (a.y * Mth.cos(a1) + b.y * Mth.sin(a1)) * r;
            float z1 = (a.z * Mth.cos(a1) + b.z * Mth.sin(a1)) * r;
            CataclysmRenderer.quad(m, glow, CataclysmRenderer.v(0.0F, 0.0F, 0.0F, red, green, blue, alpha),
                    CataclysmRenderer.v(x0, y0, z0, red, green * 0.5F, blue, 0.0F),
                    CataclysmRenderer.v(x1, y1, z1, red, green * 0.5F, blue, 0.0F),
                    CataclysmRenderer.v(0.0F, 0.0F, 0.0F, red, green, blue, alpha));
        }
    }
}
