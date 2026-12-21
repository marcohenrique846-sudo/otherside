package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.HearthFolkModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** 1.87.0: the village guards and builders, villagers with free arms ({@link HearthFolkModel}), each with their skin. */
public class HearthFolkRenderer<T extends Mob> extends MobRenderer<T, HearthFolkModel<T>> {

    private final ResourceLocation texture;

    public HearthFolkRenderer(EntityRendererProvider.Context context, String skin) {
        super(context, new HearthFolkModel<>(context.bakeLayer(ModelLayers.VINDICATOR)), 0.5F);
        this.texture = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + skin + ".png");
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }
}
