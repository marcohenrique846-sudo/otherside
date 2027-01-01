package com.marco.otherside.client.rift;

import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.rift.RiftBlockEntity;
import com.marco.otherside.rift.RiftShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The rift in the ground: its pool of light, the shaft that stands over it, and what the light carries up out of it. The game's round of
 * block entities only says which rifts are in sight; they are drawn after the particles ({@link #onRenderLevel}), as the one in the sky is:
 * a shader pack would light them as blocks, and leave out what only adds light.
 */
public class RiftRenderer implements BlockEntityRenderer<RiftBlockEntity> {

    /** A little wider than the hole at its bottom: the walls cut it off. */
    private static final float RADIUS = 6.1F;
    private static final float TALL = 72.0F;

    private static final java.util.List<RiftBlockEntity> SEEN = new java.util.ArrayList<>();

    public RiftRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RiftBlockEntity heart, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        if (heart.getLevel() != null && !CinematicShader.irisShadowPass() && !SEEN.contains(heart)) {
            SEEN.add(heart);
        }
    }

    static void onRenderLevel(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (SEEN.isEmpty() || event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_PARTICLES || CinematicShader.irisShadowPass()) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (RiftBlockEntity heart : SEEN) {
            if (heart.getLevel() == Minecraft.getInstance().level && !heart.isRemoved()) {
                pose.pushPose();
                pose.translate(heart.getBlockPos().getX() - cam.x, heart.getBlockPos().getY() - cam.y, heart.getBlockPos().getZ() - cam.z);
                draw(heart, heart.getLevel(), event.getPartialTick().getGameTimeDeltaPartialTick(false), pose, buffers);
                pose.popPose();
            }
        }
        SEEN.clear();
        buffers.endBatch();
    }

    private static void draw(RiftBlockEntity heart, Level level, float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers) {
        float time = level.getGameTime() % 72000L + partialTick;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = eye.x - heart.getBlockPos().getX() - 0.5D;
        double dy = eye.y - heart.getBlockPos().getY();
        double dz = eye.z - heart.getBlockPos().getZ() - 0.5D;
        double far = Math.sqrt(dx * dx + dz * dz);
        pose.pushPose();
        pose.translate(0.5F, 0.86F, 0.5F);
        // (from far off and from the side the pool cannot be seen: the shaft is)
        if (far < 64.0D || dy > far * 0.4D) {
            RiftGlow.pool(pose, buffers, RADIUS, time, 1.0F, false);
            VertexConsumer glow = buffers.getBuffer(RenderType.eyes(RiftGlow.GLOW));
            float beat = 0.5F + 0.5F * Mth.sin(time * 0.06F);
            RiftGlow.spot(glow, pose.last(), Minecraft.getInstance().gameRenderer.getMainCamera().rotation(), 0.0F, -2.0F, 0.0F, 3.2F + 0.4F * beat, 1.0F, 0.72F, 0.70F, 0.55F + 0.15F * beat);
            petals(heart, pose, buffers, time);
        }
        float day = Mth.clamp(1.0F - (Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI) * 2.0F + 0.5F), 0.0F, 1.0F); // 0 by day, 1 by night
        // it thins out where one stands over it, looking down through it
        float side = (float) Mth.clamp(far / Math.max(4.0D, Math.abs(dy) * 0.6D), 0.0D, 1.0D);
        RiftGlow.shaft(pose, buffers, RADIUS, TALL, time, (0.30F + 0.35F * day) * (1.0F + 1.9F * RiftGlow.smooth(((float) far - 14.0F) / 60.0F)) * side * side, dx, dz);
        pose.popPose();
    }

    /** Petals and motes that the light carries up in a slow turn, out over the rim, where they fade. */
    private static void petals(RiftBlockEntity heart, PoseStack pose, MultiBufferSource buffers, float time) {
        int many = 20 + Math.round(40.0F * Math.min(1.0F, ParticleSettings.amount()));
        float high = RiftShape.DEPTH + 7.0F;
        int salt = Math.floorMod(heart.getBlockPos().hashCode(), 977);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(RiftGlow.PETAL));
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) {
                out = buffers.getBuffer(RenderType.eyes(RiftGlow.GLOW));
            }
            for (int i = 0; i < many; i++) {
                float s = RiftGlow.seed(i + salt, 1);
                float t = Mth.frac(time * (0.0016F + 0.0014F * RiftGlow.seed(i, 2)) + s);
                float in = RiftGlow.smooth(t / 0.12F) * (1.0F - RiftGlow.smooth((t - 0.8F) / 0.2F));
                float y = high * (t * 0.75F + 0.25F * t * t);
                float a = s * 40.0F + time * 0.008F * (1.0F + RiftGlow.seed(i, 3)) + t * 3.0F;
                float r = 0.8F + 3.0F * RiftGlow.seed(i, 4) + 2.6F * RiftGlow.smooth((t - 0.6F) / 0.4F) + 0.3F * Mth.sin(time * 0.05F + i);
                float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
                if (pass == 0 && i % 3 != 0) {
                    RiftGlow.petal(out, pose, x, y, z, time * 0.045F + i * 2.4F, 0.10F + 0.05F * RiftGlow.seed(i, 5), i & 3, LightTexture.FULL_BRIGHT, in);
                } else if (pass == 1 && i % 3 == 0) {
                    RiftGlow.spot(out, pose.last(), Minecraft.getInstance().gameRenderer.getMainCamera().rotation(), x, y, z, 0.16F, 1.0F, 0.66F, 0.62F, in * 0.9F);
                }
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(RiftBlockEntity heart) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public AABB getRenderBoundingBox(RiftBlockEntity heart) {
        return new AABB(heart.getBlockPos()).inflate(8.0D, 6.0D, 8.0D).expandTowards(0.0D, TALL, 0.0D);
    }
}
