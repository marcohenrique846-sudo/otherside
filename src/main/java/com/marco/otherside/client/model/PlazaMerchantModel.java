package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.VillagerHeadModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 1.76.0: a villager's shape (so the game's coats fit it) with arms that can uncross: everything above the hips turns on
 * them, the crossed arms stand for waiting, and two arms of their own (the same texture) for greeting ({@link MerchantPose}).
 */
public class PlazaMerchantModel extends HierarchicalModel<PlazaMerchantEntity> implements HeadedModel, VillagerHeadModel {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "plaza_merchant"), "main");

    private final ModelPart root;
    private final ModelPart upper;
    private final ModelPart head;
    private final ModelPart hat;
    private final ModelPart hatRim;
    private final ModelPart crossed;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public PlazaMerchantModel(ModelPart root) {
        this.root = root;
        this.upper = root.getChild("upper");
        this.head = this.upper.getChild("head");
        this.hat = this.head.getChild("hat");
        this.hatRim = this.hat.getChild("hat_rim");
        this.crossed = this.upper.getChild("arms");
        this.rightArm = this.upper.getChild("right_arm");
        this.leftArm = this.upper.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // (the hips: 12 pixels down from the neck)
        PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = upper.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.51F)), PartPose.ZERO);
        hat.addOrReplaceChild("hat_rim", CubeListBuilder.create().texOffs(30, 47).addBox(-8.0F, -8.0F, -6.0F, 16.0F, 16.0F, 1.0F),
                PartPose.rotation(-Mth.HALF_PI, 0.0F, 0.0F));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, -2.0F, 0.0F));
        PartDefinition body = upper.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        body.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(0, 38)
                .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 20.0F, 6.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
        upper.addOrReplaceChild("arms", CubeListBuilder.create()
                        .texOffs(44, 22).addBox(-8.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                        .texOffs(44, 22).addBox(4.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, true)
                        .texOffs(40, 38).addBox(-4.0F, 2.0F, -2.0F, 8.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -9.0F, -1.0F, -0.75F, 0.0F, 0.0F));
        upper.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                        .texOffs(40, 38).addBox(-3.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offset(-5.0F, -10.0F, 0.0F));
        upper.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(44, 22).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, true)
                        .texOffs(40, 38).addBox(-1.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F, true),
                PartPose.offset(5.0F, -10.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(PlazaMerchantEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        float partial = ageInTicks - entity.tickCount;
        MerchantPose.Pose p = MerchantPose.of(entity.shop(), entity.greeting(partial), entity.farewell(partial), ageInTicks);
        this.upper.y = 12.0F - p.hop;
        this.upper.xRot = p.lean;
        this.root.getChild("right_leg").y = 12.0F - Math.max(0.0F, p.hop);
        this.root.getChild("left_leg").y = 12.0F - Math.max(0.0F, p.hop);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD + p.turn;
        // (the head keeps level as the body leans)
        this.head.xRot = headPitch * Mth.DEG_TO_RAD + p.nod - p.lean * 0.7F;
        this.head.zRot = p.tilt;
        if (entity.getUnhappyCounter() > 0) {
            this.head.zRot = 0.3F * Mth.sin(0.45F * ageInTicks);
            this.head.xRot = 0.4F;
        }
        this.crossed.visible = !p.open;
        this.crossed.xRot = p.crossed;
        this.rightArm.visible = p.open;
        this.leftArm.visible = p.open;
        this.rightArm.xRot = p.rightX;
        this.rightArm.zRot = p.rightZ;
        this.leftArm.xRot = p.leftX;
        this.leftArm.zRot = p.leftZ;
    }

    @Override
    public ModelPart getHead() {
        return this.head;
    }

    @Override
    public void hatVisible(boolean visible) {
        this.head.visible = visible;
        this.hat.visible = visible;
        this.hatRim.visible = visible;
    }
}
