package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Little Angel: a towering knight in gold and white plate (after Gabriel, from ULTRAKILL). Long legs in gold greaves
 * with spiked knees, a broad breastplate, huge pauldrons with spikes, a crested helmet with swept-back horns and a cross
 * on the faceplate behind which the eye slit burns, a long white tabard, two long swords held low and ready, and a halo
 * and wings of blue light (glow-only planes, see the renderer). Texture layout (128x256) is painted by
 * {@code LittleAngelAssets} in the test sources.
 */
public class LittleAngelModel extends HierarchicalModel<LittleAngelEntity> implements ArmedModel {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "little_angel"), "main");

    private static final int HALO_SEGMENTS = 13;
    private static final int HALO_SPIKES = 8;
    /** Wing feathers, longest first: texture u, length, fan angle (rad from straight up), backwards tilt. */
    private static final float[][] FEATHERS = {
            {36, 38, 0.45F, 0.18F},
            {43, 34, 0.75F, 0.14F},
            {50, 29, 1.05F, 0.10F},
            {57, 23, 1.35F, 0.06F},
            {64, 16, 1.65F, 0.02F},
    };

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart halo;
    private final ModelPart tabard;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightSword;
    private final ModelPart leftSword;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public LittleAngelModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.halo = this.head.getChild("halo");
        this.tabard = this.body.getChild("tabard");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightSword = this.rightArm.getChild("right_sword");
        this.leftSword = this.leftArm.getChild("left_sword");
        this.rightWing = this.body.getChild("right_wing");
        this.leftWing = this.body.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -18.0F, -3.5F, 12.0F, 10.0F, 7.0F)     // breastplate
                        .texOffs(39, 0).addBox(-4.0F, -9.0F, -2.5F, 8.0F, 6.0F, 5.0F)       // waist
                        .texOffs(66, 0).addBox(-5.0F, -3.0F, -3.0F, 10.0F, 2.0F, 6.0F)      // belt
                        .texOffs(0, 18).addBox(-5.5F, -1.5F, -3.5F, 11.0F, 8.0F, 7.0F)      // skirt
                        .texOffs(37, 18).addBox(-7.0F, -2.0F, -4.0F, 4.0F, 6.0F, 8.0F)      // tassets
                        .texOffs(37, 18).mirror().addBox(3.0F, -2.0F, -4.0F, 4.0F, 6.0F, 8.0F).mirror(false)
                        .texOffs(73, 18).addBox(-2.0F, -15.0F, -4.1F, 4.0F, 4.0F, 1.0F)     // bronze ring
                        .texOffs(84, 18).addBox(-4.0F, -20.0F, -3.5F, 8.0F, 3.0F, 7.0F),    // gorget
                PartPose.offset(0.0F, 4.0F, 0.0F));

        body.addOrReplaceChild("tabard", CubeListBuilder.create()
                        .texOffs(62, 18).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 20.0F, 1.0F),
                PartPose.offset(0.0F, -1.0F, -3.9F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0F, -8.0F, -3.5F, 6.0F, 8.0F, 7.0F)       // helmet
                        .texOffs(27, 40).addBox(-2.5F, -7.5F, -4.2F, 5.0F, 7.0F, 1.0F)      // faceplate
                        .texOffs(40, 40).addBox(-0.5F, -7.0F, -4.9F, 1.0F, 6.0F, 1.0F)      // cross
                        .texOffs(45, 40).addBox(-2.0F, -5.5F, -4.9F, 4.0F, 1.0F, 1.0F)
                        .texOffs(56, 40).addBox(-0.5F, -12.0F, -3.0F, 1.0F, 6.0F, 8.0F),    // crest
                PartPose.offset(0.0F, -20.0F, -0.5F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild((side < 0 ? "right" : "left") + "_horn", CubeListBuilder.create()
                            .texOffs(75, 40).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 3.2F, -6.5F, 0.5F, -0.45F, 0.0F, side * 0.4F));
        }

        // Halo behind the head: an arch of light round it, rays, and a tall spike on top
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, 5.4F));
        for (int i = 0; i < HALO_SEGMENTS; i++) {
            float a = -1.85F + 3.7F * i / (HALO_SEGMENTS - 1);
            halo.addOrReplaceChild("seg_" + i, CubeListBuilder.create().texOffs(25, 99).addBox(-1.0F, -1.5F, 0.0F, 2.0F, 3.0F, 0.0F),
                    PartPose.offsetAndRotation(Mth.sin(a) * 8.5F, -Mth.cos(a) * 8.5F, 0.0F, 0.0F, 0.0F, a + Mth.HALF_PI));
        }
        for (int i = 0; i < HALO_SPIKES; i++) {
            float a = (i < HALO_SPIKES / 2 ? -1.0F : 1.0F) * (0.34F + 0.36F * (i % (HALO_SPIKES / 2)));
            halo.addOrReplaceChild("spike_" + i, CubeListBuilder.create().texOffs(30, 99).addBox(-0.5F, -4.0F, 0.0F, 1.0F, 8.0F, 0.0F),
                    PartPose.offsetAndRotation(Mth.sin(a) * 13.5F, -Mth.cos(a) * 13.5F, 0.2F, 0.0F, 0.0F, a));
        }
        halo.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(33, 99).addBox(-0.5F, -8.0F, 0.0F, 1.0F, 16.0F, 0.0F),
                PartPose.offset(0.0F, -18.5F, 0.2F));

        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition wing = body.addOrReplaceChild(name + "_wing", CubeListBuilder.create(),
                    PartPose.offset(side * 3.0F, -15.0F, 3.6F));
            for (int i = 0; i < FEATHERS.length; i++) {
                float[] f = FEATHERS[i];
                wing.addOrReplaceChild("feather_" + i, CubeListBuilder.create().texOffs((int) f[0], 99)
                                .addBox(-1.5F, -f[1], 0.0F, 3.0F, f[1], 0.0F),
                        PartPose.offsetAndRotation(0.0F, 0.0F, i * 0.15F, -f[3], 0.0F, side * f[2]));
            }

            PartDefinition arm = body.addOrReplaceChild(name + "_arm", CubeListBuilder.create().mirror(side > 0)
                            .texOffs(80, 40).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 15.0F, 4.0F)                       // arm
                            .texOffs(97, 40).addBox(side < 0 ? -5.0F : -2.0F, -4.0F, -4.0F, 7.0F, 7.0F, 8.0F)     // pauldron
                            .texOffs(0, 60).addBox(side < 0 ? -4.5F : -1.5F, -5.5F, -3.5F, 6.0F, 2.0F, 7.0F)
                            .texOffs(36, 60).addBox(-2.5F, 10.0F, -2.5F, 5.0F, 5.0F, 5.0F),                       // gauntlet
                    PartPose.offset(side * 10.0F, -17.0F, 0.0F));
            // spikes on the pauldron, swept up and out
            arm.addOrReplaceChild(name + "_spike_front", CubeListBuilder.create().texOffs(27, 60).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 2.0F, -5.0F, -1.8F, -0.15F, 0.0F, side * 0.45F));
            arm.addOrReplaceChild(name + "_spike_back", CubeListBuilder.create().texOffs(27, 60).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 2.0F, -5.0F, 1.8F, 0.35F, 0.0F, side * 0.7F));
            // a long sword held from the fist
            arm.addOrReplaceChild(name + "_sword", CubeListBuilder.create()
                            .texOffs(57, 60).addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F)      // grip
                            .texOffs(70, 60).addBox(-3.0F, -1.0F, -3.5F, 6.0F, 2.0F, 1.0F)      // guard
                            .texOffs(85, 60).addBox(side < 0 ? 2.0F : -3.0F, -5.0F, -3.5F, 1.0F, 4.0F, 1.0F)  // hooked hilt
                            .texOffs(0, 71).addBox(-0.5F, -1.5F, -27.5F, 1.0F, 3.0F, 24.0F),    // blade
                    PartPose.offset(0.0F, 13.5F, 0.0F));

            root.addOrReplaceChild(name + "_leg", CubeListBuilder.create().mirror(side > 0)
                            .texOffs(51, 71).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F)       // thigh
                            .texOffs(68, 71).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 4.0F, 5.0F)       // knee
                            .texOffs(89, 71).addBox(-0.5F, 8.5F, -4.5F, 1.0F, 3.0F, 2.0F)       // knee spike
                            .texOffs(96, 71).addBox(-2.5F, 11.0F, -2.5F, 5.0F, 8.0F, 5.0F)      // greave
                            .texOffs(0, 99).addBox(-2.5F, 17.0F, -4.5F, 5.0F, 3.0F, 7.0F),      // sabaton
                    PartPose.offset(side * 3.0F, 4.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 256);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /** The right-hand sword alone (drawn where it flies when thrown). */
    public ModelPart thrownSword() {
        return this.rightSword;
    }

    @Override
    public void setupAnim(LittleAngelEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        int state = entity.getAttackState();
        float t = entity.getStateAge(ageInTicks);
        float bob = Mth.sin(ageInTicks * 0.07F);

        // Hovering: a slow, heavy bob; leaning in over its prey, head lowered towards it
        this.root.y += bob * 1.5F;
        this.body.xRot = 0.12F;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F + 0.1F;
        this.rightLeg.xRot = 0.25F + Mth.sin(ageInTicks * 0.05F) * 0.06F;
        this.leftLeg.xRot = -0.05F - Mth.sin(ageInTicks * 0.05F) * 0.06F;
        this.rightLeg.zRot = 0.08F;
        this.leftLeg.zRot = -0.08F;
        this.tabard.xRot = -0.12F - limbSwingAmount * 0.6F + Mth.sin(ageInTicks * 0.09F) * 0.06F;
        this.halo.zRot = Mth.sin(ageInTicks * 0.03F) * 0.06F;

        // Wings: spread wide, slow beats; faster in the sky
        float beat = entity.isSkyPhase() ? 0.2F : 0.12F;
        float flap = Mth.sin(ageInTicks * beat);
        this.rightWing.yRot = 0.15F + flap * 0.16F;
        this.leftWing.yRot = -0.15F - flap * 0.16F;
        this.rightWing.zRot = flap * 0.07F;
        this.leftWing.zRot = -flap * 0.07F;

        // Ready stance: arms out from the sides, swords low and pointing down and forwards
        this.rightArm.xRot = -0.3F + bob * 0.03F;
        this.leftArm.xRot = -0.3F - bob * 0.03F;
        this.rightArm.zRot = 0.32F;
        this.leftArm.zRot = -0.32F;
        this.rightSword.xRot = 0.95F;
        this.leftSword.xRot = 0.95F;
        this.rightSword.yRot = -0.25F;
        this.leftSword.yRot = 0.25F;

        switch (state) {
            case LittleAngelEntity.STATE_DESCENDING -> {
                // arms flung wide, swords out to the sides, wings fully open
                this.rightArm.zRot = 1.2F;
                this.leftArm.zRot = -1.2F;
                this.rightArm.xRot = -0.1F;
                this.leftArm.xRot = -0.1F;
                this.rightSword.xRot = 0.3F;
                this.leftSword.xRot = 0.3F;
                this.rightWing.yRot = 0.0F;
                this.leftWing.yRot = 0.0F;
                this.body.xRot = -0.1F;
                this.head.xRot = -0.2F;
            }
            case LittleAngelEntity.STATE_SLASH, LittleAngelEntity.STATE_TELEPORT -> {
                // the right sword brought down across, then (slash) the left one
                int hit = state == LittleAngelEntity.STATE_SLASH ? LittleAngelEntity.SLASH_HIT : LittleAngelEntity.TELEPORT_HIT;
                this.rightArm.xRot = cut(t, hit);
                this.rightArm.yRot = t >= hit && t <= hit + 8 ? 0.6F : 0.0F;
                this.rightSword.xRot = t >= hit - 8 && t <= hit + 8 ? 0.3F : 0.95F;
                if (state == LittleAngelEntity.STATE_SLASH) {
                    int hit2 = LittleAngelEntity.SLASH_HIT_2;
                    this.leftArm.xRot = cut(t, hit2);
                    this.leftArm.yRot = t >= hit2 && t <= hit2 + 8 ? -0.6F : 0.0F;
                    this.leftSword.xRot = t >= hit2 - 8 && t <= hit2 + 8 ? 0.3F : 0.95F;
                }
                this.body.xRot = 0.3F;
            }
            case LittleAngelEntity.STATE_SPEARS, LittleAngelEntity.STATE_FEATHERS -> {
                // right arm raised high, then thrown forwards; wings flare
                float throwAt = state == LittleAngelEntity.STATE_SPEARS ? LittleAngelEntity.SPEARS_LAUNCH : 10;
                float k = t < throwAt ? t / throwAt : Math.max(0.0F, 1.0F - (t - throwAt) / 6.0F);
                this.rightArm.xRot = -0.3F - k * 2.6F;
                this.rightArm.zRot = 0.32F - k * 0.1F;
                this.rightWing.yRot -= k * 0.15F;
                this.leftWing.yRot += k * 0.15F;
                this.rightWing.zRot -= k * 0.25F;
                this.leftWing.zRot += k * 0.25F;
            }
            case LittleAngelEntity.STATE_SWORD_THROW -> {
                // the stolen sword is thrown from the left hand
                boolean left = entity.hasStolenSword();
                ModelPart arm = left ? this.leftArm : this.rightArm;
                float k = t < LittleAngelEntity.THROW_RELEASE ? t / LittleAngelEntity.THROW_RELEASE : 0.0F;
                arm.xRot = -0.3F - k * 2.7F + (t >= LittleAngelEntity.THROW_RELEASE ? -0.6F : 0.0F);
                this.body.yRot = (left ? k : -k) * 0.4F;
            }
            case LittleAngelEntity.STATE_STEAL -> {
                // left hand clawing forwards
                this.leftArm.xRot = -1.6F;
                this.leftArm.zRot = -0.1F;
                this.leftArm.yRot = 0.2F;
                this.body.xRot = 0.45F;
                this.rightWing.yRot = 0.5F;
                this.leftWing.yRot = -0.5F;
            }
            case LittleAngelEntity.STATE_ASCEND -> {
                // both arms forwards (holding the player), wings beating hard
                this.rightArm.xRot = -1.3F;
                this.leftArm.xRot = -1.3F;
                this.rightArm.zRot = 0.0F;
                this.leftArm.zRot = 0.0F;
                this.rightArm.yRot = 0.35F;
                this.leftArm.yRot = -0.35F;
                float hard = Mth.sin(ageInTicks * 0.45F);
                this.rightWing.yRot = 0.25F + hard * 0.4F;
                this.leftWing.yRot = -0.25F - hard * 0.4F;
            }
            case LittleAngelEntity.STATE_SPEAR_RAIN, LittleAngelEntity.STATE_JUDGMENT -> {
                // both swords raised to the sky, wings spread flat
                this.rightArm.xRot = -2.9F;
                this.leftArm.xRot = -2.9F;
                this.rightArm.zRot = 0.3F;
                this.leftArm.zRot = -0.3F;
                this.rightSword.xRot = 0.2F;
                this.leftSword.xRot = 0.2F;
                this.rightWing.yRot = -0.05F;
                this.leftWing.yRot = 0.05F;
                this.body.xRot = -0.15F;
                this.head.xRot = -0.35F;
            }
            case LittleAngelEntity.STATE_HALO_BURST -> {
                // dives swords-first, then lands on one knee, swords driven into the clouds
                boolean landed = t >= LittleAngelEntity.BURST_IMPACT;
                this.rightArm.xRot = landed ? -0.5F : -2.8F;
                this.leftArm.xRot = landed ? -0.5F : -2.8F;
                this.rightArm.zRot = landed ? 0.2F : 0.32F;
                this.leftArm.zRot = landed ? -0.2F : -0.32F;
                this.rightSword.xRot = landed ? 1.9F : 0.3F;
                this.leftSword.xRot = landed ? 1.9F : 0.3F;
                if (landed) {
                    this.rightLeg.xRot = -1.3F;
                    this.leftLeg.xRot = 1.0F;
                    this.body.xRot = 0.4F;
                    this.rightWing.yRot = 0.6F;
                    this.leftWing.yRot = -0.6F;
                }
            }
            default -> {
            }
        }

        // The stolen Ancient Sword takes the left sword's place (the renderer draws it in that hand)
        this.leftSword.visible = !entity.hasStolenSword();
        this.rightSword.visible = !entity.isSwordThrown() || entity.hasStolenSword();
    }

    /** Arm pitch for a cut landing on tick {@code hit}: raised over 8 ticks, brought down in 3, back to rest after. */
    private static float cut(float t, int hit) {
        if (t < hit - 8 || t > hit + 8) {
            return -0.3F;
        }
        if (t < hit) {
            return Mth.lerp((t - (hit - 8)) / 8.0F, -0.3F, -2.9F);
        }
        return Mth.lerp(Math.min(1.0F, (t - hit) / 3.0F), -2.9F, -0.1F);
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        this.root.translateAndRotate(poseStack);
        this.body.translateAndRotate(poseStack);
        (side == HumanoidArm.RIGHT ? this.rightArm : this.leftArm).translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.2F, 0.0F);
    }
}
