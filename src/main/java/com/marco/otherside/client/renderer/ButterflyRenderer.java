package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.ButterflyModel;
import com.marco.otherside.entity.ButterflyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ButterflyRenderer extends MobRenderer<ButterflyEntity, ButterflyModel> {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[ButterflyEntity.VARIANTS];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/butterfly_" + i + ".png");
        }
    }

    public ButterflyRenderer(EntityRendererProvider.Context context) {
        super(context, new ButterflyModel(context.bakeLayer(ButterflyModel.LAYER_LOCATION)), 0.1F);
    }

    @Override
    public ResourceLocation getTextureLocation(ButterflyEntity entity) {
        return TEXTURES[entity.getVariant()];
    }

    @Override
    protected void scale(ButterflyEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.6F, 0.6F, 0.6F);
    }
}
