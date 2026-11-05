package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SafDialogue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * Saf off duty, as the Holographic Projector shows her: a slim figure with long wavy silver-white hair down her back,
 * green eyes, a big white T-shirt with short wide sleeves, baggy black trousers and white trainers (texture
 * {@code saf_holo.png}, 128x64, drawn by {@code tools/saf_holo_skin.py}). Her poses follow the mood of her line
 * ({@link #pose}), eased from one to the next.
 */
public class SafHoloModel {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_holo"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart hair;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    /** The pose shown now, as eased angles: right arm x/y/z, left arm x/y/z. */
    private final float[] arms = new float[6];

    public SafHoloModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.hair = this.head.getChild("hair");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
        // the long hair: down her back to the waist, and a lock along each cheek to the shoulders
        PartDefinition hair = head.addOrReplaceChild("hair", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4.5F, -8.3F, 3.4F, 9.0F, 17.0F, 2.0F), PartPose.ZERO);
        hair.addOrReplaceChild("right_lock", CubeListBuilder.create().texOffs(64, 20).addBox(-5.2F, -6.0F, -2.5F, 1.0F, 11.0F, 5.0F), PartPose.ZERO);
        hair.addOrReplaceChild("left_lock", CubeListBuilder.create().texOffs(76, 20).addBox(4.2F, -6.0F, -2.5F, 1.0F, 11.0F, 5.0F), PartPose.ZERO);
        // the big T-shirt
        parts.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 11.0F, 5.0F), PartPose.ZERO);
        // slim arms in short wide sleeves
        parts.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(44, 16).addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(0, 48).addBox(-2.6F, -2.5F, -2.5F, 4.0F, 5.0F, 5.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        parts.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(44, 32).addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(18, 48).addBox(-1.4F, -2.5F, -2.5F, 4.0F, 5.0F, 5.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        // baggy trousers down to the trainers
        parts.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(-2.0F, 12.0F, 0.0F));
        parts.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The arms of each mood: right x, y, z, left x, y, z. */
    private static float[] target(SafDialogue.Mood mood, float time) {
        float wave = Mth.sin(time * 0.35F) * 0.12F;
        return switch (mood) {
            // a peace sign by her face
            case HAPPY -> new float[]{-2.55F + wave * 0.4F, -0.25F, 0.2F + wave, 0.05F, 0.0F, -0.12F};
            // hands behind her head
            case GLITCH -> new float[]{-2.75F, 0.35F, -0.95F, -2.75F, -0.35F, 0.95F};
            // a hand on her chin, the other arm across her
            case SCARY -> new float[]{-1.75F, 0.55F, -0.15F, -0.85F, -0.75F, 0.1F};
            // arms crossed, smug
            case EVIL -> new float[]{-1.0F, 0.75F, -0.05F, -1.05F, -0.75F, 0.05F};
            // at ease: a hand on her hip
            default -> new float[]{-0.15F, 0.0F, 0.45F, 0.02F, 0.0F, -0.08F};
        };
    }

    /**
     * Poses her: easing toward the arms of {@code mood} by {@code ease} (0 to 1 this frame), breathing, her hair swaying,
     * her head turned {@code headYaw} / {@code headPitch} (degrees) toward the one looking.
     */
    public void pose(SafDialogue.Mood mood, float time, float ease, float headYaw, float headPitch) {
        float[] want = target(mood, time);
        for (int i = 0; i < 6; i++) {
            this.arms[i] += (want[i] - this.arms[i]) * ease;
        }
        float breathe = Mth.sin(time * 0.08F);
        this.head.yRot = headYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(time * 0.05F) * 0.04F;
        this.head.y = breathe * 0.15F;
        this.hair.xRot = -this.head.xRot * 0.6F + 0.04F + Mth.sin(time * 0.07F) * 0.03F;
        this.hair.zRot = Mth.sin(time * 0.06F + 1.0F) * 0.025F;
        this.body.y = breathe * 0.1F;
        this.rightArm.xRot = this.arms[0] + breathe * 0.02F;
        this.rightArm.yRot = this.arms[1];
        this.rightArm.zRot = this.arms[2] + 0.03F + breathe * 0.02F;
        this.leftArm.xRot = this.arms[3] - breathe * 0.02F;
        this.leftArm.yRot = this.arms[4];
        this.leftArm.zRot = this.arms[5] - 0.03F - breathe * 0.02F;
        // her weight on one leg
        this.rightLeg.zRot = 0.04F;
        this.leftLeg.zRot = -0.07F;
        this.leftLeg.xRot = -0.08F;
        this.rightLeg.xRot = 0.03F;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        this.root.render(poseStack, buffer, light, overlay, color);
    }
}
