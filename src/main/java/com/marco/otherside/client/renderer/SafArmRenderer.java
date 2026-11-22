package com.marco.otherside.client.renderer;

import com.marco.otherside.client.model.SafArmModel;
import com.marco.otherside.entity.SafArmEntity;
import com.marco.otherside.entity.SafCoreEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * One of Saf's arms: the Blockbench arm, scaled up like her monitor, pointing from its shoulder to its fist (the
 * left one mirrored), its fingers curling as the hand closes; and its cables, from the sockets at its back up to the
 * ceiling, swinging behind the arm as it moves and settling after it stops.
 */
public class SafArmRenderer extends EntityRenderer<SafArmEntity> {

    private final SafArmModel model;

    public SafArmRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SafArmModel(context.bakeLayer(SafArmModel.LAYER_LOCATION));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SafArmEntity arm, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        float yaw = Mth.rotLerp(partialTicks, arm.yRotO, arm.getYRot());
        float pitch = Mth.lerp(partialTicks, arm.xRotO, arm.getXRot());
        float t = arm.tickCount + partialTicks;
        float scale = SafRenderer.SCALE;
        Vector3f[] sockets = new Vector3f[SafArmModel.SOCKETS.length];
        Vector3f[] outs = new Vector3f[SafArmModel.SOCKETS.length];
        pose.pushPose();
        pose.translate(0.0D, arm.getBbHeight() / 2.0D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        if (arm.pose() == SafArmEntity.POSE_STUCK) {
            // stuck: it shudders as it tugs
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 2.6F) * 2.0F));
        }
        pose.scale(-scale * arm.side(), -scale, scale);
        pose.translate(-SafArmModel.HAND[0] / 16.0F, -SafArmModel.HAND[1] / 16.0F, -SafArmModel.HAND[2] / 16.0F);
        this.model.setupAnim(Mth.lerp(partialTicks, arm.curlO, arm.curl), t);
        this.model.renderToBuffer(pose, buffers.getBuffer(this.model.renderType(SafArmModel.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < sockets.length; i++) {
            float[] s = SafArmModel.SOCKETS[i], o = SafArmModel.SOCKET_OUT[i];
            sockets[i] = m.transformPosition(new Vector3f(s[0] / 16.0F, s[1] / 16.0F, s[2] / 16.0F));
            outs[i] = m.transformPosition(new Vector3f((s[0] + o[0]) / 16.0F, (s[1] + o[1]) / 16.0F, (s[2] + o[2]) / 16.0F)).sub(sockets[i]);
        }
        pose.popPose();
        this.renderCables(arm, partialTicks, t, pose, buffers, light, sockets, outs);
        super.render(arm, entityYaw, partialTicks, pose, buffers, light);
    }

    /** Its cables up to the ceiling, over its shoulder (where they hang from trails the arm, so they lean as it moves). */
    private void renderCables(SafArmEntity arm, float partialTicks, float t, PoseStack pose, MultiBufferSource buffers, int light,
                              Vector3f[] sockets, Vector3f[] outs) {
        if (arm.anchor == null || arm.anchorO == null) {
            return;
        }
        double ex = Mth.lerp(partialTicks, arm.xo, arm.getX());
        double ey = Mth.lerp(partialTicks, arm.yo, arm.getY());
        double ez = Mth.lerp(partialTicks, arm.zo, arm.getZ());
        SafCoreEntity core = arm.core();
        double roof = core != null ? core.getHome().y + SafCoreEntity.ROOF : ey + 12.0D;
        Vec3 anchor = arm.anchorO.lerp(arm.anchor, partialTicks);
        Vec3 drag = arm.dragO.lerp(arm.drag, partialTicks);
        VertexConsumer buffer = buffers.getBuffer(SafCables.renderType());
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < sockets.length; i++) {
            // the cables hang a little apart, each swaying on its own
            float spread = (i - 1.5F) * 0.45F;
            float a = arm.getYRot() * Mth.DEG_TO_RAD;
            Vector3f top = new Vector3f((float) (anchor.x - ex + Mth.cos(a) * spread), (float) (roof - ey), (float) (anchor.z - ez + Mth.sin(a) * spread));
            float sway = Mth.sin(t * 0.045F + i * 1.9F + arm.side()) * 0.35F;
            Vector3f pull = new Vector3f((float) drag.x * 6.0F + sway, (float) drag.y * 3.0F, (float) drag.z * 6.0F + Mth.cos(t * 0.04F + i * 1.3F) * 0.3F);
            SafCables.draw(last, buffer, sockets[i], outs[i], top, pull, 0.11F, light);
            SafCables.clamp(last, buffer, top, 0.22F, 0.35F, light);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SafArmEntity arm) {
        return SafArmModel.TEXTURE;
    }
}
