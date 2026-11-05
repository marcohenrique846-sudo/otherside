package com.marco.otherside.client.injury;

import com.marco.otherside.OtherSide;
import com.marco.otherside.injury.BodyPart;
import com.marco.otherside.injury.Injuries;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The wounds on a player's body: blood over each wounded part (more of it the worse the wound) and a white bandage
 * wrapped round a part just healed. Drawn as the body itself again with a texture in the skin's layout that only has
 * marks on that part (as the wolf's collar is drawn), so they follow every pose.
 */
public class InjuryLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation[][] BLOOD = new ResourceLocation[BodyPart.ALL.length][3];
    private static final ResourceLocation[] BANDAGE = new ResourceLocation[BodyPart.ALL.length];

    static {
        for (BodyPart part : BodyPart.ALL) {
            for (int level = 1; level <= 3; level++) {
                BLOOD[part.ordinal()][level - 1] = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID,
                        "textures/entity/injury/blood_" + part.key + "_" + level + ".png");
            }
            BANDAGE[part.ordinal()] = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/injury/bandage_" + part.key + ".png");
        }
    }

    public InjuryLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new InjuryLayer(playerRenderer));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Injuries.Sync s = InjuryClient.of(player);
        if (s == null || player.isInvisible() || s.levels() == 0 && s.bandaged() == 0) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        for (BodyPart part : BodyPart.ALL) {
            int level = s.level(part);
            if (s.bandaged(part)) {
                this.getParentModel().renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(BANDAGE[part.ordinal()])), light, overlay);
            }
            if (level > 0) {
                this.getParentModel().renderToBuffer(pose, buffer.getBuffer(RenderType.entityTranslucent(BLOOD[part.ordinal()][level - 1])),
                        light, OverlayTexture.NO_OVERLAY, 0xF0FFFFFF);
            }
        }
    }
}
