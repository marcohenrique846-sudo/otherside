package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.BatWingsClient;
import com.marco.otherside.client.model.BatWingsModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws the worn Bat Wings on the player's back, following the body (crouching, swimming, the elytra glide pose), and
 * the glow of their veins in the air (pulsing with the beats, brighter the faster the glide).
 */
public class BatWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/bat_wings.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/bat_wings_glow.png");

    private final BatWingsModel model;

    public BatWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.model = new BatWingsModel(models.bakeLayer(BatWingsModel.LAYER_LOCATION));
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new BatWingsLayer(playerRenderer, event.getEntityModels()));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !Accessories.hasBatWings(player)) {
            return;
        }
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        BatWingsClient.WingState state = BatWingsClient.state(player);
        this.model.setupAnim(state, partialTick, limbSwing, limbSwingAmount, ageInTicks);
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        this.model.root().render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, overlay);
        float glow = state.glow(partialTick);
        if (glow > 0.02F) {
            int c = (int) (Math.min(1.0F, glow) * 255.0F); // additive: darker is fainter
            this.model.root().render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, overlay, 0xFF000000 | c << 16 | c << 8 | c);
        }
        poseStack.popPose();
    }
}
