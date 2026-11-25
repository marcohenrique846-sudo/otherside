package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.LittleAngelModel;
import com.marco.otherside.entity.LittleAngelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Little Angel: the armour, then its glowing parts (visor slit, gems, the halo and the sword of light, brighter in the sky),
 * the stolen Ancient Sword in its left hand, and its sword spinning through the air when thrown.
 */
public class LittleAngelRenderer extends MobRenderer<LittleAngelEntity, LittleAngelModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/little_angel.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/little_angel_glow.png");
    public static final float SCALE = 1.6F;

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public LittleAngelRenderer(EntityRendererProvider.Context context) {
        super(context, new LittleAngelModel(context.bakeLayer(LittleAngelModel.LAYER_LOCATION)), 1.6F);
        this.itemRenderer = context.getItemRenderer();
        this.addLayer(new GlowLayer(this));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(LittleAngelEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(LittleAngelEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected float getFlipDegrees(LittleAngelEntity entity) {
        return 0.0F; // it rises in light instead of tipping over
    }

    @Override
    public void render(LittleAngelEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (entity.isSwordThrown()) {
            renderThrownSword(entity, partialTick, poseStack, buffer);
        }
    }

    /** The sword flying, spinning flat: the stolen Ancient Sword if it has one, else its own. */
    private void renderThrownSword(LittleAngelEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 at = entity.getThrownPos();
        Vec3 origin = entity.getPosition(partialTick);
        float spin = (entity.tickCount + partialTick) * 40.0F;
        poseStack.pushPose();
        poseStack.translate(at.x - origin.x, at.y - origin.y, at.z - origin.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        ItemStack stolen = entity.getStolenSwordForRender();
        if (!stolen.isEmpty()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(2.0F, 2.0F, 2.0F);
            this.itemRenderer.renderStatic(stolen, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        } else {
            ModelPart sword = this.getModel().thrownSword();
            boolean visible = sword.visible;
            float x = sword.x, y = sword.y, z = sword.z, xr = sword.xRot, yr = sword.yRot, zr = sword.zRot;
            sword.visible = true;
            sword.setPos(0.0F, 0.0F, 0.6F);
            sword.setRotation(0.0F, 0.0F, 0.0F);
            poseStack.scale(SCALE, SCALE, SCALE);
            sword.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            sword.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            sword.visible = visible;
            sword.setPos(x, y, z);
            sword.setRotation(xr, yr, zr);
        }
        poseStack.popPose();
    }

    /** Visor slit, gems, halo and the sword of light; brighter and whiter while fighting in the sky. */
    private static class GlowLayer extends RenderLayer<LittleAngelEntity, LittleAngelModel> {
        GlowLayer(RenderLayerParent<LittleAngelEntity, LittleAngelModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LittleAngelEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            float pulse = 0.85F + 0.15F * Mth.sin(ageInTicks * 0.15F);
            float fade = entity.deathTime > 0 ? Math.max(0.0F, 1.0F - entity.deathTime / (float) LittleAngelEntity.DEATH_DURATION) : 1.0F;
            int level = (int) (255 * pulse * fade);
            int color = entity.isSkyPhase()
                    ? FastColor.ARGB32.color(255, level, level, level)
                    : FastColor.ARGB32.color(255, (int) (level * 0.8F), (int) (level * 0.9F), level);
            this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, color);
        }
    }
}
