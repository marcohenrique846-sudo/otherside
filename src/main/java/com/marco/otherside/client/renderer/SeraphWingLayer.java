package com.marco.otherside.client.renderer;

import com.marco.otherside.accessory.SeraphWing;
import com.marco.otherside.client.accessory.SeraphWingClient;
import com.marco.otherside.client.model.SeraphWingModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 1.58.0: the worn Seraph Wing on a player's back (the Blockbench model, smaller), drawn solid (1.60.0) at
 * full light, with a fainter, larger copy round it as a halo in a power. It follows the body (crouching, the glide pose) and takes its
 * pose from {@link SeraphWingClient.WingState}; for the crown it grows huge for a moment.
 */
public class SeraphWingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Life size on a player (the angel's is 2). */
    public static final float SCALE = 0.55F;
    private final SeraphWingModel model;

    public SeraphWingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.model = new SeraphWingModel(models.bakeLayer(SeraphWingModel.LAYER_LOCATION));
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new SeraphWingLayer(playerRenderer, event.getEntityModels()));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !SeraphWing.worn(player)) {
            return;
        }
        float[] p = SeraphWingClient.state(player).pose(partialTick);
        this.model.setupWorn(p[0], p[1], p[2], ageInTicks);
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        // between the shoulder blades, a little off the back
        pose.translate(0.0D, 0.3D, 0.2D);
        float s = SCALE * p[3];
        pose.scale(s, s, s);
        pose.translate(0.0D, -0.5D, 0.0D); // (the model's core sits 8 px below its origin)
        // 1.62.0: where the feather tips really are this frame, so the trails leave from them
        SeraphWingClient.recordMarks(player, this.model.marks(pose), partialTick);
        // 1.60.0: drawn solid (cut out, the texture's alpha is only 0 or 255) so the far wing and the inner feathers no longer
        // show through the near ones, with or without a shader pack; the faint halo copy only appears in a power
        this.model.renderToBuffer(pose, buffer.getBuffer(this.model.renderType(SeraphWingModel.TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, -1);
        float halo = Mth.clamp((p[4] - 0.45F) / 0.45F, 0.0F, 1.0F);
        if (halo > 0.02F) {
            pose.scale(1.06F, 1.06F, 1.3F);
            this.model.renderToBuffer(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(SeraphWingModel.TEXTURE)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color((int) (halo * 0.6F * 255.0F), 200, 170, 255));
        }
        pose.popPose();
    }
}
