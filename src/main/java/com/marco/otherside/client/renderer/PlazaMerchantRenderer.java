package com.marco.otherside.client.renderer;

import com.marco.otherside.client.model.PlazaMerchantModel;
import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The Fountain Plaza's shopkeepers (1.68.0): villagers in the coat of their trade, with a master's badge; since 1.76.0 with
 * arms that uncross to greet whoever comes near ({@link PlazaMerchantModel}).
 */
public class PlazaMerchantRenderer extends MobRenderer<PlazaMerchantEntity, PlazaMerchantModel> {

    private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");

    public PlazaMerchantRenderer(EntityRendererProvider.Context context) {
        super(context, new PlazaMerchantModel(context.bakeLayer(PlazaMerchantModel.LAYER)), 0.5F);
        this.addLayer(new VillagerProfessionLayer<>(this, context.getResourceManager(), "villager"));
    }

    @Override
    public ResourceLocation getTextureLocation(PlazaMerchantEntity entity) {
        return BASE;
    }
}
