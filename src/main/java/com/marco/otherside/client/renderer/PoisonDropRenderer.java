package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.flora.PoisonDropEntity;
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

/** 1.102.0: the drop of poison: a small shining bead that swells on the berry and draws out as it falls, turned to the camera. */
public class PoisonDropRenderer extends EntityRenderer<PoisonDropEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/poison_drop.png");

    public PoisonDropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PoisonDropEntity drop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = drop.tickCount + partialTick;
        float swell = Mth.clamp(age / PoisonDropEntity.HANG, 0.0F, 1.0F);
        float fall = (float) Mth.clamp(-drop.getDeltaMovement().y * 1.6D, 0.0D, 0.7D);
        float w = 0.11F * swell * (1.0F - fall * 0.35F);
        float h = 0.15F * swell * (1.0F + fall);
        pose.pushPose();
        pose.translate(0.0F, 0.08F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - this.entityRenderDispatcher.camera.getYRot()));
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose at = pose.last();
        vertex(out, at, -w, -h, 0.0F, 1.0F);
        vertex(out, at, w, -h, 1.0F, 1.0F);
        vertex(out, at, w, h, 1.0F, 0.0F);
        vertex(out, at, -w, h, 0.0F, 0.0F);
        pose.popPose();
        super.render(drop, yaw, partialTick, pose, buffers, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v) {
        out.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(PoisonDropEntity drop) {
        return TEXTURE;
    }
}
