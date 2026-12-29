package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.HollowDeerEntity;
import com.marco.otherside.client.model.HollowDeerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** 1.101.0: modelled at six pixels of its sheet to a unit, and drawn smaller; what glows on it glows in the dark. */
public class HollowDeerRenderer extends MobRenderer<HollowDeerEntity, HollowDeerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/hollow_deer.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/hollow_deer_eyes.png"));
    public static final float SCALE = 0.68F;

    public HollowDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new HollowDeerModel(context.bakeLayer(HollowDeerModel.LAYER_LOCATION)), 0.8F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(HollowDeerEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(HollowDeerEntity entity, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
