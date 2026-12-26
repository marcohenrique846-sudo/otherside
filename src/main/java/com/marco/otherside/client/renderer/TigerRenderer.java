package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.TigerModel;
import com.marco.otherside.entity.TigerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 1.93.0: the tiger; modelled at a texel of the reference sheet to a unit, and so drawn smaller. */
public class TigerRenderer extends MobRenderer<TigerEntity, TigerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/tiger.png");
    public static final float SCALE = 0.72F;

    public TigerRenderer(EntityRendererProvider.Context context) {
        super(context, new TigerModel(context.bakeLayer(TigerModel.LAYER_LOCATION)), 0.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(TigerEntity tiger) {
        return TEXTURE;
    }

    @Override
    protected void scale(TigerEntity tiger, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
