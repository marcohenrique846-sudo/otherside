package com.marco.otherside.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Pose;

/** Draws a player where the scene has them, in {@link RiftPose}'s attitude: their own model, skin, armour and cape. */
final class RiftBody {

    /** A body is being drawn by the scene (the game's own drawing of the same player is left out meanwhile). */
    static boolean drawing;

    private RiftBody() {
    }

    /** Feet at the pose's origin, upright, facing its +z. */
    static void draw(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffers, float partial, int light, float spread, float upright, float crouch, float time) {
        float body = player.yBodyRot, bodyO = player.yBodyRotO, head = player.yHeadRot, headO = player.yHeadRotO, x = player.getXRot(), xO = player.xRotO;
        Pose stance = player.getPose();
        boolean shift = player.isShiftKeyDown();
        player.yBodyRot = player.yBodyRotO = player.yHeadRot = player.yHeadRotO = 0.0F;
        player.setXRot(0.0F);
        player.xRotO = 0.0F;
        if (stance != Pose.STANDING) {
            player.setPose(Pose.STANDING);
        }
        if (shift) {
            player.setShiftKeyDown(false);
        }
        drawing = true;
        RiftPose.on = true;
        RiftPose.spread = spread;
        RiftPose.upright = upright;
        RiftPose.crouch = crouch;
        RiftPose.time = time;
        try {
            EntityRenderer<? super AbstractClientPlayer> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
            renderer.render(player, 0.0F, partial, pose, buffers, light);
        } finally {
            drawing = false;
            RiftPose.on = false;
            player.yBodyRot = body;
            player.yBodyRotO = bodyO;
            player.yHeadRot = head;
            player.yHeadRotO = headO;
            player.setXRot(x);
            player.xRotO = xO;
            if (stance != Pose.STANDING) {
                player.setPose(stance);
            }
            if (shift) {
                player.setShiftKeyDown(true);
            }
        }
    }
}
