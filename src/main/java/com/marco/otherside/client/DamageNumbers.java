package com.marco.otherside.client;

import com.marco.otherside.entity.TrainingDummyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The damage numbers of the Training Dummy ({@link TrainingDummyEntity.Hit}): each hit pops a number over the dummy's
 * head that jumps up and to a side, shrinks and fades, always facing the camera. The harder the hit, the bigger the
 * number and the warmer its colour (white, yellow, orange, red).
 */
public final class DamageNumbers {

    /** Milliseconds a number stays. */
    private static final float LIFE = 1100.0F;
    private static final int MAX = 40;

    private record Number(Vec3 from, float amount, long born, double side, double out) {
    }

    private static final List<Number> NUMBERS = new ArrayList<>();

    private DamageNumbers() {
    }

    public static void init() {
        TrainingDummyEntity.client = DamageNumbers::hit;
    }

    private static void hit(TrainingDummyEntity.Hit hit) {
        Minecraft mc = Minecraft.getInstance();
        Entity dummy = mc.level != null ? mc.level.getEntity(hit.entity()) : null;
        if (dummy == null) {
            return;
        }
        if (NUMBERS.size() >= MAX) {
            NUMBERS.remove(0);
        }
        double side = (mc.level.random.nextDouble() - 0.5D) * 0.9D;
        NUMBERS.add(new Number(dummy.position().add(0.0D, dummy.getBbHeight() + 0.25D, 0.0D), hit.amount(), Util.getMillis(), side,
                mc.level.random.nextDouble() * 0.3D));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        NUMBERS.removeIf(n -> now - n.born() > LIFE || Minecraft.getInstance().level == null);
    }

    /** The colour of a number: white for a light hit, yellow, orange, then red for a heavy one. */
    public static int color(float amount) {
        return amount >= 20.0F ? 0xFF4040 : amount >= 10.0F ? 0xFF9A30 : amount >= 5.0F ? 0xFFE040 : 0xFFFFFF;
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || NUMBERS.isEmpty() || mc.level == null) {
            return;
        }
        long now = Util.getMillis();
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        // the camera's right, to throw the numbers to the side
        float yaw = camera.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
        for (Number n : NUMBERS) {
            float t = Mth.clamp((now - n.born()) / LIFE, 0.0F, 1.0F);
            // a jump: up fast, then falling back a little
            double up = 0.9D * t - 0.5D * t * t;
            Vec3 at = n.from().add(right.scale(n.side() * t)).add(0.0D, up, 0.0D);
            float pop = t < 0.12F ? 0.6F + t / 0.12F * 0.6F : 1.2F - Math.min(0.4F, (t - 0.12F) * 0.5F);
            float size = 0.028F * pop * (1.0F + Math.min(1.0F, n.amount() / 20.0F) * 0.6F);
            int alpha = (int) (255 * Mth.clamp((1.0F - t) / 0.35F, 0.0F, 1.0F));
            if (alpha < 8) {
                continue;
            }
            String text = TrainingDummyEntity.number(n.amount());
            pose.pushPose();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            // facing the camera, like a name tag
            pose.mulPose(camera.rotation());
            pose.scale(size, -size, size);
            float x = -font.width(text) / 2.0F;
            font.drawInBatch(text, x, 0.0F, alpha << 24 | color(n.amount()), true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0,
                    LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
