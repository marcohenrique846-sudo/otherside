package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * Colossal sandstone pharaoh: nemes headdress, gold collar, heavy gauntlets and four orbiting rune stones.
 * Texture layout (128x128) is mirrored by the asset generator (AssetGenerator in the test sources).
 */
public class DuneGuardianModel extends HierarchicalModel<DuneGuardianEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "dune_guardian"),
            "main"
    );

    private static final float PI = (float) Math.PI;

    private final ModelPart root;
    private final ModelPart waist;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart runeRing;
    private final ModelPart[] runes = new ModelPart[4];

    public DuneGuardianModel(ModelPart root) {
        this.root = root;
        this.waist = root.getChild("waist");
        this.head = this.waist.getChild("head");
        this.rightArm = this.waist.getChild("right_arm");
        this.rightForearm = this.rightArm.getChild("right_forearm");
        this.leftArm = this.waist.getChild("left_arm");
        this.leftForearm = this.leftArm.getChild("left_forearm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.runeRing = root.getChild("rune_ring");
        for (int i = 0; i < 4; i++) {
            this.runes[i] = this.runeRing.getChild("rune_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition waist = root.addOrReplaceChild("waist", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -16.0F, -5.0F, 18.0F, 16.0F, 10.0F)
                        .texOffs(0, 26).addBox(-9.0F, -16.0F, -5.0F, 18.0F, 4.0F, 10.0F, new CubeDeformation(0.6F))
                        .texOffs(96, 0).addBox(-2.5F, -12.0F, -6.0F, 5.0F, 5.0F, 1.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        waist.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-5.0F, -11.0F, -5.0F, 10.0F, 11.0F, 10.0F)
                        .texOffs(56, 21).addBox(-6.0F, -12.0F, -6.0F, 12.0F, 5.0F, 12.0F)
                        .texOffs(104, 21).addBox(-7.0F, -7.0F, -3.0F, 2.0F, 12.0F, 5.0F)
                        .texOffs(104, 38).mirror().addBox(5.0F, -7.0F, -3.0F, 2.0F, 12.0F, 5.0F).mirror(false)
                        .texOffs(118, 21).addBox(-1.0F, 0.0F, -6.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(118, 28).addBox(-1.0F, -15.0F, -7.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, -16.0F, 0.0F));

        PartDefinition rightArm = waist.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-5.0F, -2.0F, -3.0F, 6.0F, 12.0F, 6.0F)
                        .texOffs(54, 40).addBox(-6.0F, -4.0F, -5.0F, 7.0F, 6.0F, 10.0F),
                PartPose.offset(-11.0F, -13.0F, 0.0F));
        rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(24, 40).addBox(-3.5F, 0.0F, -4.0F, 7.0F, 12.0F, 8.0F),
                PartPose.offset(-2.0F, 10.0F, 0.0F));

        PartDefinition leftArm = waist.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                        .texOffs(0, 60).addBox(-1.0F, -2.0F, -3.0F, 6.0F, 12.0F, 6.0F)
                        .texOffs(54, 56).addBox(-1.0F, -4.0F, -5.0F, 7.0F, 6.0F, 10.0F),
                PartPose.offset(11.0F, -13.0F, 0.0F));
        leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().mirror()
                        .texOffs(24, 60).addBox(-3.5F, 0.0F, -4.0F, 7.0F, 12.0F, 8.0F),
                PartPose.offset(2.0F, 10.0F, 0.0F));

        root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 80).addBox(-9.0F, -1.0F, -5.0F, 18.0F, 2.0F, 10.0F)
                        .texOffs(0, 92).addBox(-8.0F, 1.0F, -5.0F, 16.0F, 7.0F, 10.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(56, 80).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 18.0F, 7.0F),
                PartPose.offset(-4.5F, 6.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(84, 80).mirror().addBox(-3.5F, 0.0F, -3.5F, 7.0F, 18.0F, 7.0F),
                PartPose.offset(4.5F, 6.0F, 0.0F));

        PartDefinition ring = root.addOrReplaceChild("rune_ring", CubeListBuilder.create(), PartPose.offset(0.0F, -6.0F, 0.0F));
        for (int i = 0; i < 4; i++) {
            float angle = i * PI * 0.5F;
            ring.addOrReplaceChild("rune_" + i, CubeListBuilder.create()
                            .texOffs(88, 40).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                    PartPose.offset(Mth.cos(angle) * 18.0F, 0.0F, Mth.sin(angle) * 18.0F));
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(DuneGuardianEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);

        // Look
        this.head.yRot = netHeadYaw * (PI / 180.0F);
        this.head.xRot = headPitch * (PI / 180.0F);

        // Heavy walk
        float walk = Mth.cos(limbSwing * 0.5F);
        this.rightLeg.xRot = walk * 1.0F * limbSwingAmount;
        this.leftLeg.xRot = -walk * 1.0F * limbSwingAmount;
        this.rightArm.xRot = -walk * 0.6F * limbSwingAmount;
        this.leftArm.xRot = walk * 0.6F * limbSwingAmount;
        this.waist.zRot = walk * 0.05F * limbSwingAmount;

        // Idle breathing
        this.waist.xRot = Mth.sin(ageInTicks * 0.06F) * 0.03F;
        this.rightArm.zRot = 0.08F + Mth.sin(ageInTicks * 0.06F) * 0.03F;
        this.leftArm.zRot = -this.rightArm.zRot;
        this.rightForearm.xRot = -0.15F;
        this.leftForearm.xRot = -0.15F;

        // Orbiting rune stones
        float ringSpeed = entity.isEnraged() ? 0.12F : 0.05F;
        this.runeRing.yRot = ageInTicks * ringSpeed;
        for (int i = 0; i < 4; i++) {
            this.runes[i].y = Mth.sin(ageInTicks * 0.1F + i * 1.6F) * 2.0F;
            this.runes[i].xRot = ageInTicks * 0.08F;
            this.runes[i].zRot = ageInTicks * 0.05F;
        }

        // Melee swing (alternating fists feel through a full-body twist)
        if (this.attackTime > 0.0F) {
            float swing = Mth.sin(this.attackTime * PI);
            this.rightArm.xRot -= swing * 2.2F;
            this.rightForearm.xRot -= swing * 0.6F;
            this.waist.yRot = -swing * 0.4F;
        }

        animateState(entity, entity.getStateAge(ageInTicks), ageInTicks);

        // Death: kneel and sink into the sand
        if (entity.deathTime > 0) {
            float p = Math.min(1.0F, entity.deathTime / (float) DuneGuardianEntity.DEATH_DURATION);
            this.root.y += p * 14.0F;
            this.waist.xRot = 0.6F * p;
            this.head.xRot = 0.7F * p;
            this.rightArm.xRot = -0.3F * p;
            this.leftArm.xRot = -0.3F * p;
            this.rightLeg.xRot = -1.4F * p;
            this.leftLeg.xRot = -1.4F * p;
            this.runeRing.y += p * 24.0F;
        }
    }

    private void animateState(DuneGuardianEntity entity, float t, float ageInTicks) {
        switch (entity.getAttackState()) {
            case DuneGuardianEntity.STATE_SLAM -> {
                int windup = DuneGuardianEntity.SLAM_WINDUP;
                float raise;
                float bend;
                if (t < windup) {
                    raise = ease(t / windup);
                    bend = -0.25F * raise;
                } else {
                    float s = Math.min(1.0F, (t - windup) / 3.0F);
                    raise = 1.0F - s;
                    bend = -0.25F + 0.75F * s;
                }
                float arms = -2.9F * raise - 0.6F * (1.0F - raise);
                this.rightArm.xRot = arms;
                this.leftArm.xRot = arms;
                this.rightArm.zRot = 0.25F;
                this.leftArm.zRot = -0.25F;
                this.rightForearm.xRot = -0.3F;
                this.leftForearm.xRot = -0.3F;
                this.waist.xRot = bend;
            }
            case DuneGuardianEntity.STATE_CHARGE_WINDUP -> {
                float p = ease(Math.min(1.0F, t / 10.0F));
                this.waist.xRot = 0.5F * p;
                this.rightArm.xRot = 0.9F * p;
                this.leftArm.xRot = 0.9F * p;
                this.rightLeg.xRot = -0.4F * p + Mth.sin(ageInTicks * 0.8F) * 0.15F;
                this.leftLeg.xRot = 0.3F * p;
                this.head.xRot = -0.4F * p;
            }
            case DuneGuardianEntity.STATE_CHARGING -> {
                float run = Mth.cos(ageInTicks * 1.1F);
                this.waist.xRot = 0.6F;
                this.head.xRot = -0.5F;
                this.rightArm.xRot = 1.1F;
                this.leftArm.xRot = 1.1F;
                this.rightLeg.xRot = run * 1.2F;
                this.leftLeg.xRot = -run * 1.2F;
            }
            case DuneGuardianEntity.STATE_STUNNED -> {
                this.waist.xRot = 0.35F;
                this.head.xRot = 0.5F;
                this.head.zRot = Mth.sin(ageInTicks * 0.3F) * 0.25F;
                this.rightArm.xRot = 0.2F;
                this.leftArm.xRot = 0.2F;
                this.rightArm.zRot = 0.35F;
                this.leftArm.zRot = -0.35F;
                this.rightForearm.xRot = 0.0F;
                this.leftForearm.xRot = 0.0F;
            }
            case DuneGuardianEntity.STATE_SUMMON -> {
                float p = ease(Math.min(1.0F, t / 10.0F));
                this.head.xRot = -0.5F * p;
                this.rightArm.xRot = -2.4F * p;
                this.leftArm.xRot = -2.4F * p;
                this.rightArm.zRot = 0.7F * p;
                this.leftArm.zRot = -0.7F * p;
                this.waist.xRot = -0.15F * p;
            }
            case DuneGuardianEntity.STATE_VORTEX -> {
                this.waist.yRot = ageInTicks * 0.6F;
                this.rightArm.zRot = 1.4F;
                this.leftArm.zRot = -1.4F;
                this.rightArm.xRot = 0.0F;
                this.leftArm.xRot = 0.0F;
                this.rightForearm.xRot = 0.0F;
                this.leftForearm.xRot = 0.0F;
            }
            case DuneGuardianEntity.STATE_THROW -> {
                float arm;
                if (t < 14.0F) {
                    arm = -3.0F * ease(t / 14.0F);
                    this.waist.yRot = 0.4F * ease(t / 14.0F);
                } else {
                    float s = Math.min(1.0F, (t - 14.0F) / 3.0F);
                    arm = -3.0F + 2.4F * s;
                    this.waist.yRot = 0.4F - 0.8F * s;
                    this.waist.xRot = 0.3F * s;
                }
                this.rightArm.xRot = arm;
                this.rightForearm.xRot = -0.4F;
            }
            case DuneGuardianEntity.STATE_ROAR -> {
                float p = ease(Math.min(1.0F, t / 10.0F));
                float shake = Mth.sin(ageInTicks * 2.5F) * 0.05F * p;
                this.waist.xRot = -0.3F * p + shake;
                this.head.xRot = -0.6F * p;
                this.rightArm.zRot = 1.0F * p;
                this.leftArm.zRot = -1.0F * p;
                this.rightArm.xRot = -0.6F * p;
                this.leftArm.xRot = -0.6F * p;
                this.rightForearm.xRot = -1.0F * p;
                this.leftForearm.xRot = -1.0F * p;
            }
            case DuneGuardianEntity.STATE_ERUPTION -> {
                float p = t < 10.0F ? ease(t / 10.0F) : 1.0F;
                float down = t < 8.0F ? -1.8F * p : 0.3F;
                this.rightArm.xRot = down;
                this.leftArm.xRot = down;
                this.waist.xRot = t < 8.0F ? -0.2F * p : 0.55F;
            }
            default -> {
            }
        }
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }
}
