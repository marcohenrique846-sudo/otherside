package com.marco.otherside.client.renderer;

import com.marco.otherside.client.model.BladeFamiliarModel;
import com.marco.otherside.entity.BladeFamiliarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Pet blade: the boss's mesh, textures and ribbons of light at 0.4x scale. */
public class BladeFamiliarRenderer extends MobRenderer<BladeFamiliarEntity, BladeFamiliarModel> {

    private static final float SCALE = 0.4F;

    public BladeFamiliarRenderer(EntityRendererProvider.Context context) {
        super(context, new BladeFamiliarModel(context.bakeLayer(BladeFamiliarModel.LAYER_LOCATION)), 0.2F);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffer, int light, BladeFamiliarEntity entity, float limbSwing, float limbSwingAmount, float partialTick,
                               float ageInTicks, float netHeadYaw, float headPitch) {
                boolean resting = entity.isInSittingPose();
                float power = resting ? 0.0F : entity.isFighting() ? 0.8F : 0.24F;
                pose.pushPose();
                this.getParentModel().blade().translateAndRotate(pose);
                BladeLights.glass(pose, buffer, false, 0.0F, 0.4F + 0.08F * Mth.sin(ageInTicks * 0.12F) + 0.4F * power, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
                BladeLights.around(pose, buffer, ageInTicks, power, false, 0);
                pose.popPose();
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(BladeFamiliarEntity entity) {
        return BladeLights.TEXTURE;
    }

    @Override
    protected void scale(BladeFamiliarEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(BladeFamiliarEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        if (entity.isSpinning()) {
            // Ancestral Cyclone: two fast turns, easing out
            float t = entity.getCycloneProgress(partialTick);
            poseStack.mulPose(Axis.YP.rotationDegrees(720.0F * (1.0F - (1.0F - t) * (1.0F - t))));
        }
    }

    @Override
    protected float getFlipDegrees(BladeFamiliarEntity entity) {
        return 0.0F;
    }
}
