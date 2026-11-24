package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.PortalGuardianModel;
import com.marco.otherside.entity.StoneSentinelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Stone Sentinel drawn as the Portal Guardian ({@link PortalGuardianModel}): its glowing crystals and runes light
 * up once awake (red in fury), flare whenever the shield blocks and gutter out while it crumbles; the Guardian Shield
 * (the item's own model) is strapped to its forearm.
 */
public class StoneSentinelRenderer extends MobRenderer<StoneSentinelEntity, PortalGuardianModel> {

    private static final ResourceLocation TEXTURE = tex("portal_guardian");
    private static final RenderType GLOW = RenderType.eyes(tex("portal_guardian_glow"));
    private static final RenderType GLOW_FURY = RenderType.eyes(tex("portal_guardian_glow_fury"));

    public StoneSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new PortalGuardianModel(context.bakeLayer(PortalGuardianModel.LAYER_LOCATION)), 1.2F);
        this.addLayer(new GlowLayer(this));
        this.addLayer(new ShieldLayer(this, context.getItemRenderer()));
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(StoneSentinelEntity entity) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(StoneSentinelEntity entity) {
        return 0.0F; // it kneels and crumbles instead of toppling over
    }

    private static class GlowLayer extends RenderLayer<StoneSentinelEntity, PortalGuardianModel> {
        GlowLayer(RenderLayerParent<StoneSentinelEntity, PortalGuardianModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, StoneSentinelEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            int state = entity.getAttackState();
            float intensity;
            if (state == StoneSentinelEntity.STATE_DORMANT) {
                return;
            } else if (state == StoneSentinelEntity.STATE_WAKING) {
                intensity = Mth.clamp(entity.getStateTime(partialTick) / StoneSentinelEntity.WAKE_DURATION, 0.0F, 1.0F);
            } else if (state == StoneSentinelEntity.STATE_DYING || entity.deathTime > 0) {
                intensity = Math.max(0.0F, 1.0F - entity.getStateTime(partialTick) / 20.0F);
            } else if (state == StoneSentinelEntity.STATE_TIRED) {
                intensity = 0.35F + 0.15F * Mth.sin(ageInTicks * 0.35F); // dimmed, flickering with each breath
            } else {
                intensity = 0.75F + 0.1F * Mth.sin(ageInTicks * 0.12F);
            }
            intensity = Math.min(1.0F, intensity + entity.getBlockFlash(partialTick) * 0.8F);
            if (intensity <= 0.01F) {
                return;
            }
            int c = (int) (255 * intensity);
            int color = 0xFF000000 | c << 16 | c << 8 | c;
            var consumer = buffer.getBuffer(entity.isEnraged() ? GLOW_FURY : GLOW);
            this.getParentModel().renderToBuffer(poseStack, consumer, 15728640, OverlayTexture.NO_OVERLAY, color);
        }
    }

    /**
     * The Guardian Shield on the forearm: the shield item's model, strapped by its back to the outer side of the
     * forearm, its top toward the forearm's front, so that in the guard pose (forearm across the chest) it stands up
     * in front of the body.
     */
    private static class ShieldLayer extends RenderLayer<StoneSentinelEntity, PortalGuardianModel> {
        /** Item axes in the forearm's space: x along the forearm, y (the shield's top) to its front, z (its back) into it. */
        private static final Quaternionf STRAP = new Quaternionf().setFromNormalized(new Matrix3f(
                0.0F, 0.972F, -0.233F,
                0.0F, -0.233F, -0.972F,
                -1.0F, 0.0F, 0.0F));
        /** The item is 30 px tall (crown included); on the 58 px Guardian it is drawn this many times bigger. */
        private static final float SIZE = 1.9F;
        private final ItemRenderer items;
        private ItemStack shield = ItemStack.EMPTY;

        ShieldLayer(RenderLayerParent<StoneSentinelEntity, PortalGuardianModel> parent, ItemRenderer items) {
            super(parent);
            this.items = items;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, StoneSentinelEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (this.shield.isEmpty()) {
                this.shield = new ItemStack(OtherSide.SENTINEL_SHIELD.get());
            }
            poseStack.pushPose();
            this.getParentModel().transformToForearm(poseStack);
            poseStack.translate(3.1F / 16.0F, 4.5F / 16.0F, 0.0F);     // outer side of the forearm (past its stone plate), halfway along
            poseStack.mulPose(STRAP);
            poseStack.scale(SIZE, SIZE, SIZE);                          // a tower shield almost as tall as the Guardian
            poseStack.translate(0.0F, -8.0F / 16.0F, -1.0F / 16.0F);   // the middle of the shield's back on that spot
            this.items.renderStatic(this.shield, ItemDisplayContext.NONE, packedLight,
                    LivingEntityRenderer.getOverlayCoords(entity, 0.0F), poseStack, buffer, entity.level(), entity.getId());
            poseStack.popPose();
        }
    }
}
