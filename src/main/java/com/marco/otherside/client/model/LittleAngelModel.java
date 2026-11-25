package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Little Angel, remade in 1.62.0 in Blockbench ({@code blockbench/little_angel.bbmodel}, built by
 * {@code tools/little_angel_162_model.py}; geometry in {@link LittleAngelGeometry}): a towering knight in white and gold
 * plate, a gold helm with small wings under a white hood, a visor with a burning blue slit, a halo of blue light behind
 * the head, a long white cape ragged at the hem, a sword of blue light in the right hand and a kite shield on the left
 * arm, and great feathered wings (an arm rising from the shoulder blades, the flight feathers hanging from it and swept
 * out towards the tip, gold-edged coverts over them). Texture 256x256.
 */
public class LittleAngelModel extends HierarchicalModel<LittleAngelEntity> implements ArmedModel {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "little_angel"), "main");

    private static final int CAPE_STRIPS = 4;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart halo;
    private final ModelPart tabard;
    private final ModelPart cape;
    private final ModelPart[] capeStrips = new ModelPart[CAPE_STRIPS];
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightSword;
    private final ModelPart leftShield;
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
        this.cape = this.body.getChild("cape");
        for (int i = 0; i < CAPE_STRIPS; i++) {
            this.capeStrips[i] = this.cape.getChild("cape_" + i);
        }
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightSword = this.rightArm.getChild("right_sword");
        this.leftShield = this.leftArm.getChild("left_shield");
        this.rightWing = this.body.getChild("right_wing");
        this.leftWing = this.body.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        return LittleAngelGeometry.create(CubeDeformation.NONE);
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
        // the cape streams back as it moves and ripples strip by strip (out of step, faster in the sky's wind)
        float wind = entity.isSkyPhase() ? 0.16F : 0.09F;
        this.cape.xRot += 0.1F + limbSwingAmount * 0.7F + Mth.sin(ageInTicks * wind) * 0.05F;
        for (int i = 0; i < CAPE_STRIPS; i++) {
            this.capeStrips[i].xRot = Mth.sin(ageInTicks * wind * 1.3F + i * 1.1F) * 0.07F;
            this.capeStrips[i].zRot = Mth.sin(ageInTicks * wind * 0.9F + i * 2.3F) * 0.03F;
        }
        this.halo.zRot = Mth.sin(ageInTicks * 0.03F) * 0.06F;

        // Wings: spread wide, slow beats; faster in the sky
        float beat = entity.isSkyPhase() ? 0.2F : 0.12F;
        float flap = Mth.sin(ageInTicks * beat);
        this.rightWing.yRot = 0.15F + flap * 0.16F;
        this.leftWing.yRot = -0.15F - flap * 0.16F;
        this.rightWing.zRot = flap * 0.07F;
        this.leftWing.zRot = -flap * 0.07F;

        // Ready stance: the sword arm out from the side, its blade low and pointing down and forwards; the shield raised
        // before the body
        this.rightArm.xRot = -0.3F + bob * 0.03F;
        this.rightArm.zRot = 0.32F;
        this.rightSword.xRot = 0.95F;
        this.rightSword.yRot = -0.25F;
        this.leftArm.xRot = -0.55F - bob * 0.03F;
        this.leftArm.yRot = 0.9F;
        this.leftArm.zRot = -0.15F;

        switch (state) {
            case LittleAngelEntity.STATE_DESCENDING -> {
                // arms flung wide, sword and shield out to the sides, wings fully open
                this.leftArm.yRot = 0.0F;
                this.rightArm.zRot = 1.2F;
                this.leftArm.zRot = -1.2F;
                this.rightArm.xRot = -0.1F;
                this.leftArm.xRot = -0.1F;
                this.rightSword.xRot = 0.3F;
                this.rightWing.yRot = 0.0F;
                this.leftWing.yRot = 0.0F;
                this.body.xRot = -0.1F;
                this.head.xRot = -0.2F;
            }
            case LittleAngelEntity.STATE_SLASH, LittleAngelEntity.STATE_TELEPORT -> {
                // the sword brought down across, then (slash) the shield bashed forwards
                int hit = state == LittleAngelEntity.STATE_SLASH ? LittleAngelEntity.SLASH_HIT : LittleAngelEntity.TELEPORT_HIT;
                this.rightArm.xRot = cut(t, hit);
                this.rightArm.yRot = t >= hit && t <= hit + 8 ? 0.6F : 0.0F;
                this.rightSword.xRot = t >= hit - 8 && t <= hit + 8 ? 0.3F : 0.95F;
                if (state == LittleAngelEntity.STATE_SLASH) {
                    int hit2 = LittleAngelEntity.SLASH_HIT_2;
                    this.leftArm.xRot = cut(t, hit2);
                    this.leftArm.yRot = t >= hit2 && t <= hit2 + 8 ? 0.2F : 0.9F; // the shield bashed forwards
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
                arm.yRot = 0.0F;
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
                // sword and shield raised to the sky, wings spread flat
                this.leftArm.yRot = 0.0F;
                this.rightArm.xRot = -2.9F;
                this.leftArm.xRot = -2.9F;
                this.rightArm.zRot = 0.3F;
                this.leftArm.zRot = -0.3F;
                this.rightSword.xRot = 0.2F;
                this.rightWing.yRot = -0.05F;
                this.leftWing.yRot = 0.05F;
                this.body.xRot = -0.15F;
                this.head.xRot = -0.35F;
            }
            case LittleAngelEntity.STATE_HALO_BURST -> {
                // dives sword-first, then lands on one knee, the sword driven into the clouds, the shield planted
                boolean landed = t >= LittleAngelEntity.BURST_IMPACT;
                this.leftArm.yRot = landed ? 0.6F : 0.0F;
                this.rightArm.xRot = landed ? -0.5F : -2.8F;
                this.leftArm.xRot = landed ? -0.5F : -2.8F;
                this.rightArm.zRot = landed ? 0.2F : 0.32F;
                this.leftArm.zRot = landed ? -0.2F : -0.32F;
                this.rightSword.xRot = landed ? 1.9F : 0.3F;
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

        // The stolen Ancient Sword is drawn in the left hand, before the shield (by the renderer's hand layer)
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
