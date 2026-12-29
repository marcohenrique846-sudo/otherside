package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.FleshBruteEntity;
import com.marco.otherside.client.model.FleshBruteModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 1.101.0: the Flesh Brute; fresh out of a rat it swells from that one's size, pale for an instant. */
public class FleshBruteRenderer extends MobRenderer<FleshBruteEntity, FleshBruteModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/flesh_brute.png");

    public FleshBruteRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshBruteModel(context.bakeLayer(FleshBruteModel.LAYER_LOCATION)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(FleshBruteEntity brute) {
        return TEXTURE;
    }

    @Override
    protected void scale(FleshBruteEntity brute, PoseStack pose, float partial) {
        float p = brute.grown(partial);
        if (p < 1.0F) {
            float q = p - 1.0F;
            float s = 0.4F + 0.6F * (1.0F + 3.7F * q * q * q + 2.7F * q * q);
            pose.scale(s, s, s);
        }
    }

    @Override
    protected float getWhiteOverlayProgress(FleshBruteEntity brute, float partial) {
        return (1.0F - brute.grown(partial)) * 0.6F;
    }
}
