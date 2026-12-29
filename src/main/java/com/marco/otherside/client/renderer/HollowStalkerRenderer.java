package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.HollowStalkerEntity;
import com.marco.otherside.client.model.HollowStalkerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** 1.101.0: modelled at six pixels of its sheet to a unit, and drawn smaller; what glows on it glows in the dark. */
public class HollowStalkerRenderer extends MobRenderer<HollowStalkerEntity, HollowStalkerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/hollow_stalker.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/hollow_stalker_eyes.png"));
    public static final float SCALE = 0.8F;

    public HollowStalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new HollowStalkerModel(context.bakeLayer(HollowStalkerModel.LAYER_LOCATION)), 0.9F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(HollowStalkerEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(HollowStalkerEntity entity, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
