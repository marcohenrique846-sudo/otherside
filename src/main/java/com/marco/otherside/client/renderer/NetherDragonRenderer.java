package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.NetherDragonModel;
import com.marco.otherside.nether.NetherDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 1.95.0: the dragons of the Nether, the red one and the one of snow. */
public class NetherDragonRenderer extends MobRenderer<NetherDragonEntity, NetherDragonModel> {

    private static final ResourceLocation RED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/red_dragon.png");
    private static final ResourceLocation SNOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/snow_dragon.png");

    public NetherDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new NetherDragonModel(context.bakeLayer(NetherDragonModel.LAYER_LOCATION)), 0.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(NetherDragonEntity dragon) {
        return dragon.isSnow() ? SNOW : RED;
    }

    @Override
    protected void scale(NetherDragonEntity dragon, PoseStack pose, float partial) {
        if (dragon.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }
}
