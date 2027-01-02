package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.BatWingsClient;
import com.marco.otherside.client.model.BatWingsModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws the worn Bat Wings on the player's back, following the body (crouching, swimming, the elytra glide pose), and
 * the glow of their veins in the air (pulsing with the beats, brighter the faster the glide).
 */
public class BatWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/bat_wings.png");
    /** 1.106.0: once roused with Vesperite. */
    public static final ResourceLocation ROUSED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/bat_wings_roused.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/bat_wings_glow.png");

    private final BatWingsModel model = new BatWingsModel();

    public BatWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new BatWingsLayer(playerRenderer));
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
        this.model.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(Accessories.canFly(player) ? ROUSED : TEXTURE)), packedLight, overlay, -1);
        float glow = state.glow(partialTick);
        if (glow > 0.02F) {
            int c = (int) (Math.min(1.0F, glow) * 255.0F); // additive: darker is fainter
            this.model.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, overlay, Accessories.canFly(player) ? 0xFF000000 | c * 7 / 10 << 16 | c * 6 / 10 << 8 | Math.min(255, c * 5 / 2) : 0xFF000000 | c << 16 | c << 8 | c);
        }
        // where the tips are in the world, for the ribbons of light they leave (not from a picture of the player in a menu)
        // (nor from the sun's side, when a shader pack draws the shadows)
        if (player.isFallFlying() && packedLight != 0xF000F0 && !com.marco.otherside.client.CinematicShader.irisShadowPass()) {
            Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            for (int side = -1; side <= 1; side += 2) {
                Vector3f tip = new Vector3f(this.model.tip(side)).div(16.0F);
                poseStack.last().pose().transformPosition(tip);
                state.trail(side, new Vec3(tip.x + eye.x, tip.y + eye.y, tip.z + eye.z), player.level().getGameTime() + partialTick);
            }
        }
        poseStack.popPose();
    }
}
