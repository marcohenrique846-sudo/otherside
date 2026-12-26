package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import com.marco.otherside.whale.WhalePose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 1.92.0: the humpback whale. The geometry comes from blockbench/humpback_whale.bbmodel (regenerate with: python
 * tools/bbmodel_to_java.py blockbench/humpback_whale.bbmodel HumpbackWhale humpback_whale); her stroke is worked out by
 * {@link WhalePose}, the same that bends what one stands on, and is the "nadar" of the Blockbench file.
 */
public class HumpbackWhaleModel extends HierarchicalModel<HumpbackWhaleEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "humpback_whale"), "main");

    private final ModelPart root;
    private final ModelPart[] pieces;
    private final ModelPart jaw;
    private final ModelPart left;
    private final ModelPart right;
    private float partial;

    public HumpbackWhaleModel(ModelPart root) {
        this.root = root;
        ModelPart trunk = root.getChild("baleia");
        ModelPart head = trunk.getChild("cabeca");
        ModelPart rear = trunk.getChild("traseiro");
        ModelPart tail = rear.getChild("cauda");
        ModelPart tip = tail.getChild("cauda_ponta");
        this.pieces = new ModelPart[]{head, trunk, rear, tail, tip, tip.getChild("leque")};
        this.jaw = head.getChild("mandibula");
        this.left = trunk.getChild("nadadeira_E");
        this.right = trunk.getChild("nadadeira_D");
    }

    public static LayerDefinition createBodyLayer() {
        return HumpbackWhaleGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(HumpbackWhaleEntity whale, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partial = partialTick;
    }

    @Override
    public void setupAnim(HumpbackWhaleEntity whale, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float phase = whale.getPhase(this.partial);
        float much = whale.getMuch(this.partial);
        float turn = whale.getTurn(this.partial);
        // (Blockbench's turns about x and y are the other way round here)
        for (int piece = 0; piece < WhalePose.PIECES; piece++) {
            if (piece != WhalePose.TRUNK) {
                this.pieces[piece].xRot -= (float) Math.toRadians(WhalePose.bend(piece, phase, much));
                this.pieces[piece].yRot -= (float) Math.toRadians(WhalePose.sway(piece, turn));
            }
        }
        this.pieces[WhalePose.TRUNK].y -= (float) WhalePose.bob(phase, much);
        // the flippers scull, a little behind the stroke, each its own way in a turn
        float flap = Mth.sin(phase) * 9.0F * much + Mth.sin(ageInTicks * 0.045F) * 2.5F;
        float sweep = Mth.sin(phase - 0.6F) * 5.0F * much;
        float bank = Mth.clamp(turn * 14.0F, -12.0F, 12.0F);
        this.left.yRot -= (sweep + bank) * Mth.DEG_TO_RAD;
        this.left.zRot += (flap + bank) * Mth.DEG_TO_RAD;
        this.right.yRot += (sweep - bank) * Mth.DEG_TO_RAD;
        this.right.zRot -= (flap * 0.9F - bank) * Mth.DEG_TO_RAD;
        // singing
        float song = whale.getSong(this.partial);
        this.jaw.xRot += (5.0F + 1.5F * Mth.sin(ageInTicks * 0.3F)) * song * Mth.DEG_TO_RAD;
    }

    /** Moves {@code pose} into the space of a piece (sixteenths, the piece's joint at the middle). */
    public void into(PoseStack pose, int piece) {
        this.root.translateAndRotate(pose);
        this.pieces[WhalePose.TRUNK].translateAndRotate(pose);
        if (piece == WhalePose.HEAD) {
            this.pieces[WhalePose.HEAD].translateAndRotate(pose);
        }
        for (int p = WhalePose.REAR; p <= piece; p++) {
            this.pieces[p].translateAndRotate(pose);
        }
    }
}
