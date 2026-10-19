package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.ElectricForm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The player's electric look. In the Energy Form: a shell of crackling lightning over the whole body (the charged
 * creeper's swirl, with the mod's own lightning streaks, flickering), drawn just outside the skin. And the worn Battery
 * Pack on the back (its 3D item model), whatever the form.
 */
public class ElectricAuraLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/electric_aura.png");

    private final HumanoidModel<AbstractClientPlayer> shell;

    public ElectricAuraLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.shell = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new ElectricAuraLayer(playerRenderer, event.getEntityModels()));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        ItemStack pack = ElectricForm.pack(player);
        if (!pack.isEmpty()) {
            // the pack on the back: straps against it, cells outward
            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            poseStack.translate(0.0F, 0.3F, 0.27F);
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.scale(0.75F, 0.75F, 0.75F);
            Minecraft.getInstance().getItemRenderer().renderStatic(player, pack, ItemDisplayContext.FIXED, false, poseStack, buffer, player.level(),
                    packedLight, OverlayTexture.NO_OVERLAY, player.getId());
            poseStack.popPose();
        }
        if (!ElectricForm.isElectric(player)) {
            return;
        }
        this.getParentModel().copyPropertiesTo(this.shell);
        this.shell.prepareMobModel(player, limbSwing, limbSwingAmount, partialTick);
        this.shell.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float t = ageInTicks;
        float flicker = 0.75F + 0.25F * Mth.sin(t * 1.9F) * Mth.sin(t * 0.43F);
        int c = (int) (255.0F * flicker);
        int color = 0xFF000000 | (c * 140 / 255) << 16 | (c * 220 / 255) << 8 | c;
        this.shell.renderToBuffer(poseStack, buffer.getBuffer(RenderType.energySwirl(TEXTURE, (t * 0.031F) % 1.0F, (t * 0.047F) % 1.0F)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
    }
}
