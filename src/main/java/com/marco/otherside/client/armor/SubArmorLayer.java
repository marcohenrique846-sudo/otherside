package com.marco.otherside.client.armor;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The sub-armor, drawn just under the armor: the vanilla armor layer itself with models a little closer to the body
 * (0.4 for the legs, 0.75 for the rest, where the armor is 0.5 and 1.0), reading the wardrobe's sub-armor slots instead
 * of the armor ones (see {@code HumanoidArmorLayerMixin}).
 */
public class SubArmorLayer extends HumanoidArmorLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>, HumanoidModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation INNER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sub_armor"), "inner");
    public static final ModelLayerLocation OUTER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sub_armor"), "outer");

    public SubArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, HumanoidModel<AbstractClientPlayer> inner,
                         HumanoidModel<AbstractClientPlayer> outer, ModelManager models) {
        super(parent, inner, outer, models);
    }

    public static LayerDefinition inner() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.4F), 0.0F), 64, 32);
    }

    public static LayerDefinition outer() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.75F), 0.0F), 64, 32);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new SubArmorLayer(playerRenderer,
                        new HumanoidModel<>(event.getEntityModels().bakeLayer(INNER)),
                        new HumanoidModel<>(event.getEntityModels().bakeLayer(OUTER)),
                        event.getContext().getModelManager()));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        WardrobeClient.drawingSub = true;
        try {
            super.render(pose, buffer, light, player, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        } finally {
            WardrobeClient.drawingSub = false;
        }
    }
}
