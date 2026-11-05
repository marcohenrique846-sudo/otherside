package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.StoneMimicEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Stone Mimic: a stone block cut in two halves (the lower one its body, the upper one a lid of a mouth hinged at the
 * back, with teeth and two eyes), on four stubby legs. Hidden, the legs are pulled in and the lid shut: a stone block.
 */
public class StoneMimicModel extends EntityModel<StoneMimicEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "stone_mimic"), "main");

    private final ModelPart root;
    private final ModelPart lid;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart teeth;

    public StoneMimicModel(ModelPart root) {
        this.root = root.getChild("root");
        this.lid = this.root.getChild("lid");
        this.teeth = this.root.getChild("teeth");
        for (int i = 0; i < 4; i++) {
            this.legs[i] = this.root.getChild("leg" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition root = parts.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 16.0F, -8.0F, 16.0F, 8.0F, 16.0F), PartPose.ZERO);
        PartDefinition lid = root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 24).addBox(-8.0F, -8.0F, -16.0F, 16.0F, 8.0F, 16.0F),
                PartPose.offset(0.0F, 16.0F, 8.0F));
        // the upper teeth hang from the lid's front rim
        lid.addOrReplaceChild("fangs", CubeListBuilder.create()
                .texOffs(48, 48).addBox(-6.5F, 0.0F, -15.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 48).addBox(-2.5F, 0.0F, -15.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 48).addBox(0.5F, 0.0F, -15.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 48).addBox(4.5F, 0.0F, -15.5F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        // the lower teeth stand on the body's front rim
        root.addOrReplaceChild("teeth", CubeListBuilder.create()
                .texOffs(48, 48).addBox(-4.5F, 14.0F, -7.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 48).addBox(2.5F, 14.0F, -7.5F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        float[][] corners = {{-5.0F, -5.0F}, {5.0F, -5.0F}, {-5.0F, 5.0F}, {5.0F, 5.0F}};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                    PartPose.offset(corners[i][0], 19.5F, corners[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(StoneMimicEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float unfold = Mth.lerp(pt, entity.unfoldO, entity.unfold);
        float ease = unfold * unfold * (3.0F - 2.0F * unfold);
        // standing up on its legs
        this.root.y = -4.0F * ease + Mth.sin(ageInTicks * 0.25F) * 0.3F * ease;
        for (int i = 0; i < 4; i++) {
            ModelPart leg = this.legs[i];
            leg.y = 19.5F + 4.5F * ease;
            float phase = i == 0 || i == 3 ? 0.0F : Mth.PI;
            leg.xRot = Mth.cos(limbSwing * 1.3F + phase) * 1.0F * limbSwingAmount * ease;
        }
        this.teeth.visible = ease > 0.05F;
        // the mouth: shut while hidden, breathing a little open when awake, snapping wide on a bite
        float bite = entity.bite > 0 ? Mth.sin((8 - entity.bite + pt) / 8.0F * Mth.PI) : 0.0F;
        float breathe = (0.12F + 0.06F * Mth.sin(ageInTicks * 0.18F)) * ease;
        this.lid.xRot = -(breathe + bite * 0.85F);
        this.root.xRot = bite * 0.12F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
