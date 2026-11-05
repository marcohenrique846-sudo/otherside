package com.marco.otherside.client.computer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.combat.CombatFx;
import com.marco.otherside.client.model.SafHoloModel;
import com.marco.otherside.computer.HologramBlock;
import com.marco.otherside.computer.HologramBlockEntity;
import com.marco.otherside.entity.SafDialogue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Saf in a lit Holographic Projector: a cone of light rising from the lens, and in it Saf in her everyday clothes,
 * see-through and glowing, materialising from her feet up when the projector lights. She turns to whoever looks at her
 * (her body slowly, her head first), breathes, and takes the pose of what she is saying ({@link HoloChatScreen#moodAt});
 * idle, she now and then flashes a peace sign. A ring of light scans up and down her, and every few seconds she glitches.
 */
public class HologramRenderer implements BlockEntityRenderer<HologramBlockEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf_holo.png");
    /** Her size (the model is 2 blocks tall at 1) and where she stands (the top of the lens). */
    private static final float SCALE = 0.72F;
    private static final float FLOOR = 5.0F / 16.0F;

    private final SafHoloModel model;

    public HologramRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new SafHoloModel(context.bakeLayer(SafHoloModel.LAYER_LOCATION));
    }

    @Override
    public void render(HologramBlockEntity projector, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        boolean on = projector.getBlockState().getValue(HologramBlock.ACTIVE);
        long now = Util.getMillis();
        float dt = projector.lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - projector.lastFrame) / 1000.0F);
        projector.lastFrame = now;
        projector.appear = Mth.clamp(projector.appear + (on ? dt * 0.9F : -dt * 1.6F), 0.0F, 1.0F);
        if (projector.appear <= 0.0F) {
            return;
        }
        float appear = projector.appear;
        float grow = appear * appear * (3.0F - 2.0F * appear);
        float time = mc.level.getGameTime() + partialTick;
        BlockPos pos = projector.getBlockPos();

        // facing whoever looks: the body turns slowly, the head takes the rest
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double dx = eye.x - (pos.getX() + 0.5D);
        double dz = eye.z - (pos.getZ() + 0.5D);
        float want = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        if (Float.isNaN(projector.bodyYaw)) {
            projector.bodyYaw = want;
        }
        float diff = Mth.wrapDegrees(want - projector.bodyYaw);
        projector.bodyYaw += diff * Math.min(1.0F, dt * 1.5F);
        float headYaw = Mth.clamp(Mth.wrapDegrees(want - projector.bodyYaw), -50.0F, 50.0F);
        double headY = pos.getY() + FLOOR + 1.6D * SCALE;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float headPitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(eye.y - headY, Math.max(0.3D, flat))), -30.0F, 30.0F);

        SafDialogue.Mood mood = HoloChatScreen.moodAt(pos);
        if (mood == null) {
            // idle: now and then a peace sign at whoever is near
            boolean near = flat < 6.0D;
            mood = near && (time % 240.0F) < 50.0F ? SafDialogue.Mood.HAPPY : SafDialogue.Mood.NORMAL;
        }
        this.model.pose(mood, time, Math.min(1.0F, dt * 6.0F), headYaw, headPitch);

        boolean glitch = (time % 97.0F) < 2.5F || !on;
        float flicker = (glitch ? 0.55F : 1.0F) * (0.9F + 0.1F * Mth.sin(time * 0.9F));
        float speaking = HoloChatScreen.speakingAt(pos) ? 1.0F : 0.0F;

        // the cone of light from the lens
        VertexConsumer glow = buffers.getBuffer(CombatFx.GLOW);
        pose.pushPose();
        pose.translate(0.5F, FLOOR, 0.5F);
        cone(glow, pose.last().pose(), 0.18F, 0.5F, 1.45F * grow, (int) (60 * appear * flicker));
        // the scan ring running up and down her
        float scan = (Mth.sin(time * 0.06F) * 0.5F + 0.5F) * 1.4F * grow;
        ring(glow, pose.last().pose(), scan, 0.36F, (int) ((90 + 60 * speaking) * appear * flicker));
        ring(glow, pose.last().pose(), 0.02F, 0.42F, (int) (120 * appear));
        pose.popPose();

        // Saf herself
        pose.pushPose();
        pose.translate(0.5F + (glitch && on ? Mth.sin(time * 37.0F) * 0.04F : 0.0F), FLOOR, 0.5F);
        pose.scale(SCALE, SCALE * grow, SCALE);
        pose.translate(0.0F, Mth.sin(time * 0.05F) * 0.02F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - projector.bodyYaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        int alpha = (int) (205 * appear * flicker);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        this.model.render(pose, body, 0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(alpha, 225, 250, 255));
        // a faint cyan glow around her, brighter while she speaks
        pose.pushPose();
        pose.translate(0.0F, 0.75F, 0.0F);
        pose.scale(1.05F, 1.03F, 1.05F);
        pose.translate(0.0F, -0.75F, 0.0F);
        int aura = (int) ((40 + 30 * speaking) * appear * flicker);
        this.model.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(aura, 90, 230, 255));
        pose.popPose();
        pose.popPose();
    }

    /** A cone of light from radius {@code r0} on the lens to {@code r1} at height {@code h}, fading upward. */
    private static void cone(VertexConsumer vc, Matrix4f m, float r0, float r1, float h, int alpha) {
        int sides = 12;
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides;
            float a1 = (i + 1) * Mth.TWO_PI / sides;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.addVertex(m, c0 * r0, 0.0F, s0 * r0).setColor(90, 230, 255, alpha);
            vc.addVertex(m, c1 * r0, 0.0F, s1 * r0).setColor(90, 230, 255, alpha);
            vc.addVertex(m, c1 * r1, h, s1 * r1).setColor(90, 230, 255, 0);
            vc.addVertex(m, c0 * r1, h, s0 * r1).setColor(90, 230, 255, 0);
        }
    }

    /** A thin glowing ring at height {@code y}. */
    private static void ring(VertexConsumer vc, Matrix4f m, float y, float r, int alpha) {
        int sides = 20;
        float w = 0.03F;
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides;
            float a1 = (i + 1) * Mth.TWO_PI / sides;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.addVertex(m, c0 * r, y - w, s0 * r).setColor(140, 245, 255, alpha);
            vc.addVertex(m, c1 * r, y - w, s1 * r).setColor(140, 245, 255, alpha);
            vc.addVertex(m, c1 * r, y + w, s1 * r).setColor(140, 245, 255, alpha);
            vc.addVertex(m, c0 * r, y + w, s0 * r).setColor(140, 245, 255, alpha);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(HologramBlockEntity projector) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(HologramBlockEntity projector) {
        BlockPos p = projector.getBlockPos();
        return new AABB(p.getX() - 0.5D, p.getY(), p.getZ() - 0.5D, p.getX() + 1.5D, p.getY() + 2.5D, p.getZ() + 1.5D);
    }
}
