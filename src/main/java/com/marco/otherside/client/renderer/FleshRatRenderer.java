package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.FleshRatModel;
import com.marco.otherside.entity.FleshRatEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FleshRatRenderer extends MobRenderer<FleshRatEntity, FleshRatModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            OtherSide.MODID,
            "textures/entity/flesh_rat.png"
    );

    public FleshRatRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshRatModel(context.bakeLayer(FleshRatModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(FleshRatEntity entity) {
        return TEXTURE;
    }

    /** Freshly mutated: the rat unfolds from the fish's size with a small overshoot. */
    @Override
    protected void scale(FleshRatEntity entity, PoseStack poseStack, float partialTick) {
        float p = entity.getEmergeProgress(partialTick);
        if (p < 1.0F) {
            float c = 1.70158F * 1.6F;
            float q = p - 1.0F;
            float easeOutBack = 1.0F + (c + 1.0F) * q * q * q + c * q * q;
            float s = 0.45F + 0.55F * easeOutBack;
            poseStack.scale(s, s, s);
        }
    }

    /** Freshly mutated: glows white for an instant. */
    @Override
    protected float getWhiteOverlayProgress(FleshRatEntity entity, float partialTick) {
        float p = entity.getEmergeProgress(partialTick);
        return p < 1.0F ? (1.0F - p) * 0.8F : 0.0F;
    }
}
