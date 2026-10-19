package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryInventory;
import com.marco.otherside.client.accessory.TentacleClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * The Tentacle Pack on a player's back: a metal case with four tentacles that hang and sway while walking, stand on
 * the ground like legs when the player is raised, and reach up the wall while (the local player is) climbing.
 * Drawn after the player model, in world axes around the player's feet.
 */
public final class TentaclePackRenderer {

    private TentaclePackRenderer() {
    }

    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        AccessoryInventory inv = Accessories.of(player);
        if (player.isInvisible() || !inv.getStackInSlot(Accessories.BACK).is(OtherSide.TENTACLE_PACK.get())) {
            return;
        }
        float pt = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(TentacleRenderer.RENDER_TYPE);
        int light = event.getPackedLight();

        float yaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        boolean crouching = player.isCrouching();
        float scale = player.getScale();
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);

        Vec3 center = forward.scale(crouching ? -0.42D : -0.3D).add(0.0D, crouching ? 0.98D : 1.16D, 0.0D);
        TentacleRenderer.box(poseStack, consumer, center, left, up, forward, 0.22F, 0.26F, 0.12F, 0.5F, 1.0F, light);

        float time = player.tickCount + pt;
        float walk = player.walkAnimation.position(pt);
        float walkAmount = Math.min(1.0F, player.walkAnimation.speed(pt) * 1.5F);
        double ground = inv.isLifted() ? groundBelow(player, pt) / scale : -1.0D;
        boolean climbing = player == Minecraft.getInstance().player && player.horizontalCollision && !player.onGround();
        for (int k = 0; k < 4; k++) {
            double side = k % 2 == 0 ? 1.0D : -1.0D;
            boolean upper = k < 2;
            Vec3 root = center.add(left.scale(0.15D * side)).add(0.0D, upper ? 0.12D : -0.14D, 0.0D).subtract(forward.scale(0.1D));
            Vec3 tip;
            Vec3 control;
            float wiggle;
            float radius = 0.07F;
            if (ground >= 0.0D) {
                // Raised, Doctor Octopus style: four legs arch up and out from the pack and plant on the ground
                // in a wide stance (front pair ahead, back pair behind), stepping in turn as the player walks
                Vec3 out = left.scale(side).add(forward.scale(upper ? 0.8D : -0.8D)).normalize();
                double spread = 1.0D + ground * 0.3D;
                double step = Math.sin(walk * 0.5D + (k == 0 || k == 3 ? 0.0D : Math.PI)) * 0.45D * walkAmount;
                double lift = Math.max(0.0D, Math.cos(walk * 0.5D + (k == 0 || k == 3 ? 0.0D : Math.PI))) * 0.3D * walkAmount;
                tip = out.scale(spread).add(forward.scale(step)).add(0.0D, -ground + 0.02D + lift, 0.0D);
                control = root.add(out.scale(spread * 0.75D)).add(0.0D, 0.5D + ground * 0.25D, 0.0D);
                wiggle = 0.03F;
                radius = 0.09F;
            } else if (climbing && upper) {
                // Climbing: the upper pair grips the wall above the head
                tip = forward.scale(0.65D).add(left.scale(0.35D * side)).add(0.0D, 1.75D + Math.sin(time * 0.5F + k) * 0.2D, 0.0D);
                control = root.add(0.0D, 0.6D, 0.0D).subtract(forward.scale(0.15D));
                wiggle = 0.05F;
            } else {
                // Hanging behind, swinging with the stride
                double swing = Math.sin(walk * 0.6662D + k * 1.3D) * 0.35D * walkAmount;
                Vec3 out = forward.scale(-0.55D + swing).add(left.scale(0.35D * side)).add(0.0D, upper ? 0.05D : -0.55D, 0.0D);
                tip = root.add(out);
                control = root.subtract(forward.scale(0.4D)).add(0.0D, upper ? 0.25D : -0.1D, 0.0D);
                wiggle = 0.12F;
            }
            TentacleRenderer.draw(poseStack, consumer, root, control, tip, radius, 0.035F, time + k * 7.0F, wiggle, light);
        }
        poseStack.popPose();
    }

    /** Distance from the player's (interpolated) feet down to the ground, within reach of the tentacles; -1 if none. */
    private static double groundBelow(Player player, float partialTick) {
        Vec3 feet = player.getPosition(partialTick);
        HitResult hit = player.level().clip(new ClipContext(feet.add(0.0D, 0.05D, 0.0D), feet.subtract(0.0D, TentacleClient.REACH + 0.5D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? -1.0D : feet.y - hit.getLocation().y;
    }
}
