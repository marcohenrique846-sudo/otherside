package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.VoidKnightEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

/**
 * The Void Knight (1.48.0): a man's shape in black plate (a humanoid model), his visor's slit lit cyan at full brightness, a
 * sword in his right hand and a shield on his left arm, raised to guard. Posed by what he does: the crouch before a lunge
 * (leaning in, sword arm drawn back, shield forward), the lunge (sword straight out, a long stride), and the stagger when his
 * guard is knocked aside (thrown back, arms flung wide, swaying).
 */
public class VoidKnightRenderer extends HumanoidMobRenderer<VoidKnightEntity, VoidKnightRenderer.Model> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/void_knight.png");
    private static final ResourceLocation VISOR = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/void_knight_visor.png");

    public VoidKnightRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
        this.addLayer(new VisorLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(VoidKnightEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(VoidKnightEntity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Model m = this.getModel();
        boolean guarding = entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.OFF_HAND;
        m.rightArmPose = entity.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        m.leftArmPose = guarding ? HumanoidModel.ArmPose.BLOCK : entity.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    /** The slit of his visor, lit. */
    private static final class VisorLayer extends RenderLayer<VoidKnightEntity, Model> {
        VisorLayer(RenderLayerParent<VoidKnightEntity, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, VoidKnightEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            int a = entity.getKnightState() == VoidKnightEntity.STATE_STAGGER ? 120 : 255;
            this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(VISOR)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(a, 255, 255, 255));
        }
    }

    public static final class Model extends HumanoidModel<VoidKnightEntity> {

        public Model(ModelPart root) {
            super(root);
        }

        private static float ease(float x) {
            x = Mth.clamp(x, 0.0F, 1.0F);
            return x * x * (3.0F - 2.0F * x);
        }

        @Override
        public void setupAnim(VoidKnightEntity e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            float t = e.stateAge(ageInTicks);
            switch (e.getKnightState()) {
                case VoidKnightEntity.STATE_WINDUP -> {
                    // anticipation: he sinks and leans in, the sword arm drawn back past his hip, the shield thrust forward
                    float k = ease(t / VoidKnightEntity.WINDUP_TICKS);
                    float tremble = Mth.sin(ageInTicks * 2.6F) * 0.03F * k;
                    this.body.xRot = 0.35F * k;
                    this.head.xRot = Mth.lerp(k, this.head.xRot, -0.15F);
                    this.rightArm.xRot = Mth.lerp(k, this.rightArm.xRot, 0.9F) + tremble;
                    this.rightArm.zRot = 0.25F * k;
                    this.leftArm.xRot = Mth.lerp(k, this.leftArm.xRot, -1.2F);
                    this.leftArm.yRot = 0.4F * k;
                    this.rightLeg.xRot = -0.45F * k;
                    this.leftLeg.xRot = 0.35F * k;
                    this.body.y = 2.0F * k;
                    this.head.y = 2.0F * k;
                    this.rightArm.y = 2.0F + 2.0F * k;
                    this.leftArm.y = 2.0F + 2.0F * k;
                }
                case VoidKnightEntity.STATE_LUNGE -> {
                    // the strike: no easing into it; the sword straight out, a long stride, the shield swung back
                    float k = Mth.clamp(t / 2.0F, 0.0F, 1.0F);
                    this.body.xRot = 0.4F;
                    this.rightArm.xRot = Mth.lerp(k, 0.9F, -1.65F);
                    this.rightArm.yRot = -0.1F;
                    this.leftArm.xRot = 0.5F;
                    this.leftArm.zRot = -0.3F;
                    this.rightLeg.xRot = -0.8F;
                    this.leftLeg.xRot = 0.7F;
                }
                case VoidKnightEntity.STATE_STAGGER -> {
                    // thrown back, arms flung wide; the sway dies down
                    float k = 1.0F - ease(t / VoidKnightEntity.STAGGER_TICKS);
                    float sway = Mth.sin(ageInTicks * 0.6F) * 0.12F * k;
                    this.body.xRot = -0.22F * k;
                    this.head.xRot = -0.35F * k + sway;
                    this.head.zRot = sway;
                    this.leftArm.zRot = -1.0F * k;
                    this.leftArm.xRot = 0.3F * k;
                    this.rightArm.zRot = 0.6F * k;
                    this.rightArm.xRot = Mth.lerp(k, this.rightArm.xRot, 0.2F);
                }
                default -> {
                }
            }
        }
    }
}
