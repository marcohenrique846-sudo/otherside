package com.marco.otherside.client.model;

import com.marco.otherside.hearth.entity.HearthBuilderEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;

/**
 * 1.87.0: a villager with free arms, worn by the village guards (in armour) and the builder (with the hammer). 1.88.0:
 * the vanilla villager's own geometry and skin ({@link #createBodyLayer}: head, nose, hat, robe, legs) with the crossed
 * arms parted into two, each the crossed arms' sleeve and a hand of the villager's hands; the guard's and the builder's
 * clothes are drawn over it.
 */
public class HearthFolkModel<T extends Mob> extends HierarchicalModel<T> implements ArmedModel, HeadedModel {

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public HearthFolkModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER = new net.minecraft.client.model.geom.ModelLayerLocation(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.marco.otherside.OtherSide.MODID, "hearth_folk"), "main");

    /** The villager's mesh (as {@code VillagerModel.createBodyModel}) with two free arms in place of the crossed ones. */
    public static net.minecraft.client.model.geom.builders.LayerDefinition createBodyLayer() {
        var mesh = net.minecraft.client.model.VillagerModel.createBodyModel();
        var root = mesh.getRoot();
        root.addOrReplaceChild("arms", net.minecraft.client.model.geom.builders.CubeListBuilder.create(),
                net.minecraft.client.model.geom.PartPose.ZERO);
        var right = root.addOrReplaceChild("right_arm", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                .texOffs(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(-5.0F, 2.0F, 0.0F));
        right.addOrReplaceChild("hand", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                .texOffs(44, 38).addBox(-3.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F), net.minecraft.client.model.geom.PartPose.ZERO);
        var left = root.addOrReplaceChild("left_arm", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                .texOffs(44, 22).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(5.0F, 2.0F, 0.0F));
        left.addOrReplaceChild("hand", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                .texOffs(44, 38).mirror().addBox(-1.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F), net.minecraft.client.model.geom.PartPose.ZERO);
        return net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public ModelPart getHead() {
        return head;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float walk = limbSwing * 0.6662F;
        rightArm.xRot = Mth.cos(walk + Mth.PI) * limbSwingAmount;
        leftArm.xRot = Mth.cos(walk) * limbSwingAmount;
        rightLeg.xRot = Mth.cos(walk) * 1.4F * limbSwingAmount * 0.5F;
        leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.4F * limbSwingAmount * 0.5F;
        if (!entity.getOffhandItem().isEmpty()) {
            // a shield carried before the body
            leftArm.xRot = leftArm.xRot * 0.5F - 0.55F;
            leftArm.yRot = 0.35F;
        }
        if (entity instanceof HearthBuilderEntity builder && builder.hammering()) {
            hammer(ageInTicks);
        } else if (attackTime > 0.0F) {
            AnimationUtils.swingWeaponDown(rightArm, leftArm, entity, attackTime, ageInTicks);
        } else if (!entity.getMainHandItem().isEmpty()) {
            rightArm.xRot = rightArm.xRot * 0.5F - 0.31F;
        }
    }

    /**
     * One stroke of the hammer, {@link HearthBuilderEntity#STROKE} ticks: a slow lift over the shoulder (ease out, the
     * anticipation), a hold, a fast fall with no slowing at the end (the impact) on {@link HearthBuilderEntity#STRIKE},
     * a small rebound that settles. The body leans into the blow and the head follows the hammer down.
     */
    private void hammer(float age) {
        float t = (age % HearthBuilderEntity.STROKE) / HearthBuilderEntity.STROKE;
        float up = -2.75F;
        float down = -0.45F;
        float strikeAt = (float) HearthBuilderEntity.STRIKE / HearthBuilderEntity.STROKE;
        float lift = strikeAt - 0.18F;
        float arm;
        float lean;
        if (t < lift) {
            float k = t / lift;
            k = 1.0F - (1.0F - k) * (1.0F - k);
            arm = Mth.lerp(k, down, up);
            lean = Mth.lerp(k, 0.12F, -0.05F);
        } else if (t < strikeAt) {
            float k = (t - lift) / (strikeAt - lift);
            k = k * k * k;
            arm = Mth.lerp(k, up, down);
            lean = Mth.lerp(k, -0.05F, 0.18F);
        } else {
            float k = (t - strikeAt) / (1.0F - strikeAt);
            arm = down - Mth.sin(k * Mth.PI) * 0.3F;
            lean = Mth.lerp(k, 0.18F, 0.12F);
        }
        rightArm.xRot = arm;
        rightArm.zRot = 0.08F;
        leftArm.xRot = -0.7F;
        leftArm.yRot = 0.3F;
        body.xRot = lean;
        head.xRot = Math.max(head.xRot, 0.35F) + lean * 0.6F;
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        (side == HumanoidArm.LEFT ? leftArm : rightArm).translateAndRotate(poseStack);
    }
}
