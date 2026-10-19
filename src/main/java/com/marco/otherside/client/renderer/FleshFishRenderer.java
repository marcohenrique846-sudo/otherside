package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.FleshFishModel;
import com.marco.otherside.entity.FleshFishEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FleshFishRenderer extends MobRenderer<FleshFishEntity, FleshFishModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            OtherSide.MODID,
            "textures/entity/flesh_fish.png"
    );

    public FleshFishRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshFishModel(context.bakeLayer(FleshFishModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(FleshFishEntity entity) {
        return TEXTURE;
    }

    /** Mutating: the body swells and throbs faster and faster. */
    @Override
    protected void scale(FleshFishEntity entity, PoseStack poseStack, float partialTick) {
        float p = entity.getMutationProgress(partialTick);
        if (p > 0.0F) {
            float t = entity.tickCount + partialTick;
            float throb = Mth.sin(t * (0.6F + p * 1.8F)) * (0.06F + p * 0.12F);
            float swell = 1.0F + p * 0.45F;
            poseStack.scale(swell + throb, swell - throb * 0.5F, swell + throb);
        }
    }

    /** Mutating: violent convulsions. */
    @Override
    protected void setupRotations(FleshFishEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        float p = entity.getMutationProgress(partialTick);
        if (p > 0.0F) {
            float t = entity.tickCount + partialTick;
            float strength = 6.0F + p * 18.0F;
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 2.3F) * strength));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.cos(t * 3.1F) * strength * 0.6F));
            poseStack.translate(Mth.sin(t * 5.7F) * 0.03F * (1.0F + p), 0.0F, Mth.cos(t * 4.9F) * 0.03F * (1.0F + p));
        }
    }

    /** Mutating: flashes white like a creeper about to blow, quicker towards the end. */
    @Override
    protected float getWhiteOverlayProgress(FleshFishEntity entity, float partialTick) {
        float p = entity.getMutationProgress(partialTick);
        if (p <= 0.0F) {
            return 0.0F;
        }
        int period = p < 0.5F ? 8 : p < 0.8F ? 4 : 2;
        return (entity.tickCount / period) % 2 == 0 ? 0.0F : Mth.clamp(p, 0.3F, 0.9F);
    }
}
