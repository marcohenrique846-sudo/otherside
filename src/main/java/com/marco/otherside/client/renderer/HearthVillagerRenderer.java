package com.marco.otherside.client.renderer;

import com.marco.otherside.hearth.entity.HearthVillagerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.86.0: the Hearthlands villagers, in the vanilla villager's model and skins: the base, the robe of their village's
 * biome, and the clothes of their job.
 */
public class HearthVillagerRenderer extends MobRenderer<HearthVillagerEntity, VillagerModel<HearthVillagerEntity>> {

    private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");

    public HearthVillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new Clothes(this));
        this.addLayer(new CrossedArmsItemLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(HearthVillagerEntity entity) {
        return BASE;
    }

    @Override
    protected void scale(HearthVillagerEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** The robe of the biome and the clothes of the job, over the base skin. */
    private static final class Clothes extends RenderLayer<HearthVillagerEntity, VillagerModel<HearthVillagerEntity>> {

        Clothes(RenderLayerParent<HearthVillagerEntity, VillagerModel<HearthVillagerEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, HearthVillagerEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            ResourceLocation type = ResourceLocation.withDefaultNamespace("textures/entity/villager/type/" + entity.style().villagerType() + ".png");
            ResourceLocation job = ResourceLocation.withDefaultNamespace("textures/entity/villager/profession/" + entity.job().skin + ".png");
            renderColoredCutoutModel(getParentModel(), type, poseStack, buffer, light, entity, -1);
            renderColoredCutoutModel(getParentModel(), job, poseStack, buffer, light, entity, -1);
        }
    }
}
