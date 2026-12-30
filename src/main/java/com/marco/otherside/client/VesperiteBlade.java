package com.marco.otherside.client;

import com.marco.otherside.bench.SoulBench;
import com.marco.otherside.item.VesperiteSwordItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 1.102.0: how the Vesperite Sword lies in the hand (held across to parry, driven forward into a wall that slows a fall) and the crescent of
 * violet and cyan light each swing of it leaves in the air.
 */
public final class VesperiteBlade implements IClientItemExtensions {

    private static final int TRAIL = 7;
    /** Swings by the swinger's id: the tick each began. */
    private static final Map<Integer, Long> SWINGS = new HashMap<>();
    private static final Map<Integer, Integer> LAST = new HashMap<>();

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (entity.isUsingItem() && entity.getUsedItemHand() == hand && VesperiteSwordItem.wallAhead(entity) != null) {
            return HumanoidModel.ArmPose.ITEM; // the arm forward, the blade level: in the wall
        }
        return null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        HumanoidArm using = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (!player.isUsingItem() || using != arm) {
            return false;
        }
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float t = Mth.clamp((player.getTicksUsingItem() + partialTick) / 3.5F, 0.0F, 1.0F);
        t = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        if (VesperiteSwordItem.wallAhead(player) != null) {
            float speed = (float) Mth.clamp(-player.getDeltaMovement().y, 0.0D, 1.0D);
            float time = player.tickCount + partialTick;
            float shake = 0.004F + 0.02F * speed;
            pose.translate(side * Mth.lerp(t, 0.56F, 0.40F) + Mth.sin(time * 2.9F) * shake, Mth.lerp(t, -0.52F, -0.20F) + Mth.sin(time * 3.7F) * shake + 0.10F * speed, Mth.lerp(t, -0.72F, -0.86F));
            pose.mulPose(Axis.YP.rotationDegrees(side * 6.0F * t));
            pose.mulPose(Axis.XP.rotationDegrees(-74.0F * t + 8.0F * speed));
            return true;
        }
        // up and across, a little past its place, and settled
        float over = Mth.sin(t * Mth.PI) * 6.0F;
        pose.translate(side * Mth.lerp(t, 0.56F, 0.42F), -0.52F + equip * -0.6F + 0.10F * t, -0.72F);
        pose.mulPose(Axis.XP.rotationDegrees(-102.25F * t));
        pose.mulPose(Axis.YP.rotationDegrees(side * 13.365F * t));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (78.05F * t + over)));
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------------ the trail

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SWINGS.clear();
            LAST.clear();
            return;
        }
        long now = mc.level.getGameTime();
        for (AbstractClientPlayer player : mc.level.players()) {
            int swing = player.swinging ? player.swingTime : -1;
            int last = LAST.getOrDefault(player.getId(), -1);
            if (swing >= 0 && (last < 0 || swing < last) && player.getItemInHand(player.swingingArm == null ? InteractionHand.MAIN_HAND : player.swingingArm).getItem() instanceof VesperiteSwordItem) {
                SWINGS.put(player.getId(), now);
            }
            LAST.put(player.getId(), swing);
        }
        SWINGS.values().removeIf(began -> now - began > TRAIL || now < began);
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SWINGS.isEmpty() || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Vec3 eye = event.getCamera().getPosition();
        for (Iterator<Map.Entry<Integer, Long>> it = SWINGS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Long> swing = it.next();
            if (!(mc.level.getEntity(swing.getKey()) instanceof AbstractClientPlayer player)) {
                it.remove();
                continue;
            }
            float age = mc.level.getGameTime() - swing.getValue() + partial;
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 at = player.getEyePosition(partial).add(0.0D, own ? -0.22D : -0.35D, 0.0D).subtract(eye);
            int side = (player.swingingArm == InteractionHand.OFF_HAND) == (player.getMainArm() == HumanoidArm.RIGHT) ? -1 : 1;
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-player.getViewYRot(partial)));
            pose.mulPose(Axis.XP.rotationDegrees(player.getViewXRot(partial)));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 24.0F));
            crescent(out, pose.last().pose(), age, side, own ? 1.35F : 1.75F);
        }
        buffers.endBatch(RenderType.lightning());
    }

    /** From the sword's side across to the other: its head runs ahead and slows, its tail follows and thins away. */
    private static void crescent(VertexConsumer out, Matrix4f m, float age, int side, float radius) {
        float k = Mth.clamp(age / TRAIL, 0.0F, 1.0F);
        float head = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, k * 1.7F), 3.0F);
        float tail = k * k;
        float fade = (1.0F - k) * (1.0F - k);
        int parts = 18;
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < parts; i++) {
                float t0 = Mth.lerp(i / (float) parts, tail, head), t1 = Mth.lerp((i + 1) / (float) parts, tail, head);
                float a0 = side * Mth.lerp(t0, -1.15F, 1.05F), a1 = side * Mth.lerp(t1, -1.15F, 1.05F);
                float s0 = i / (float) parts, s1 = (i + 1) / (float) parts;
                float w0 = width(s0, layer), w1 = width(s1, layer);
                float on = radius + (layer == 0 ? 0.0F : 0.02F);
                float b0 = fade * s0 * (layer == 0 ? 0.55F : 0.9F), b1 = fade * s1 * (layer == 0 ? 0.55F : 0.9F);
                // violet within and at the tail, cyan at the edge and the head
                vertex(out, m, a0, on - w0, layer == 0 ? 0.0F : s0, b0 * 0.25F);
                vertex(out, m, a1, on - w1, layer == 0 ? 0.0F : s1, b1 * 0.25F);
                vertex(out, m, a1, on, layer == 0 ? s1 * 0.6F : 1.0F, b1);
                vertex(out, m, a0, on, layer == 0 ? s0 * 0.6F : 1.0F, b0);
                // (and its other side)
                vertex(out, m, a0, on, layer == 0 ? s0 * 0.6F : 1.0F, b0);
                vertex(out, m, a1, on, layer == 0 ? s1 * 0.6F : 1.0F, b1);
                vertex(out, m, a1, on - w1, layer == 0 ? 0.0F : s1, b1 * 0.25F);
                vertex(out, m, a0, on - w0, layer == 0 ? 0.0F : s0, b0 * 0.25F);
            }
        }
    }

    private static float width(float s, int layer) {
        return (layer == 0 ? 0.46F : 0.07F) * Mth.sin(Mth.clamp(s, 0.0F, 1.0F) * Mth.PI * 0.86F + 0.1F);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float angle, float radius, float cyan, float alpha) {
        // (the frame looks along +z: the player's own way)
        out.addVertex(m, Mth.sin(angle) * radius, 0.0F, Mth.cos(angle) * radius)
                .setColor(Mth.lerp(cyan, 0.68F, 0.36F), Mth.lerp(cyan, 0.34F, 0.96F), 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
    }

    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new VesperiteBlade(), SoulBench.SWORD.get());
    }
}
