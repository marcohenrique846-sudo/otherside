package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.HearthFolkModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * 1.87.0: the village guards and builders ({@link HearthFolkModel}). 1.88.0: villagers in the vanilla villager's skin
 * and plains robe, with their clothes over it (the guard's armour and tabard, the builder's cap and apron).
 */
public class HearthFolkRenderer<T extends Mob> extends MobRenderer<T, HearthFolkModel<T>> {

    private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");
    private static final ResourceLocation ROBE = ResourceLocation.withDefaultNamespace("textures/entity/villager/type/plains.png");

    public HearthFolkRenderer(EntityRendererProvider.Context context, String skin) {
        super(context, new HearthFolkModel<>(context.bakeLayer(HearthFolkModel.LAYER)), 0.5F);
        ResourceLocation clothes = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + skin + ".png");
        this.addLayer(new Clothes<>(this, clothes));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return BASE;
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** The robe, then the clothes, over the villager's skin. */
    private static final class Clothes<T extends Mob> extends RenderLayer<T, HearthFolkModel<T>> {
        private final ResourceLocation clothes;

        Clothes(RenderLayerParent<T, HearthFolkModel<T>> parent, ResourceLocation clothes) {
            super(parent);
            this.clothes = clothes;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            renderColoredCutoutModel(getParentModel(), ROBE, poseStack, buffer, light, entity, -1);
            renderColoredCutoutModel(getParentModel(), clothes, poseStack, buffer, light, entity, -1);
        }
    }
}
