package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * One of the arms of Saf's core. Geometry from blockbench/saf_arm.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/saf_arm.bbmodel SafArm saf_arm). The model's own cable
 * chains are hidden: the renderer draws the cables bent to the ceiling wherever the arm is (only their sockets stay).
 * The fingers curl toward the palm (round their z axis) from open to a fist.
 */
public class SafArmModel extends Model {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "saf_arm"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf_arm.png");

    /** In the model (pixels): the middle of the hand, and the cable sockets at the back (the last one on top) with the way each faces. */
    public static final float[] HAND = {-3.5F, 20.0F, -23.0F};
    public static final float[][] SOCKETS = {
            {-4.0F, 17.0F, 27.0F}, {-7.5F, 17.5F, 27.0F}, {-5.5F, 24.0F, 27.0F}, {-5.5F, 12.5F, 20.5F}};
    public static final float[][] SOCKET_OUT = {{0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, -1.0F, 0.0F}};

    private final ModelPart root;
    private final ModelPart[] knuckles;
    private final ModelPart[] joints;
    private final ModelPart thumb;

    public SafArmModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        ModelPart fios = root.getChild("bone").getChild("fios");
        for (String chain : new String[]{"fio_a_0", "fio_b_0", "fio_c_0", "fio_d_0"}) {
            fios.getChild(chain).visible = false;
        }
        ModelPart hand = root.getChild("bone2").getChild("bone7").getChild("bone3");
        this.knuckles = new ModelPart[]{hand.getChild("bone8"), hand.getChild("bone11"), hand.getChild("bone14")};
        this.joints = new ModelPart[]{
                this.knuckles[0].getChild("bone9"), this.knuckles[0].getChild("bone9").getChild("bone10"),
                this.knuckles[1].getChild("bone12"), this.knuckles[1].getChild("bone12").getChild("bone13"),
                this.knuckles[2].getChild("bone15"), this.knuckles[2].getChild("bone15").getChild("bone16")};
        this.thumb = root.getChild("bone4");
    }

    public static LayerDefinition createBodyLayer() {
        return SafArmGeometry.create(CubeDeformation.NONE);
    }

    /**
     * Poses the hand: {@code curl} from 0 (open) to 1 (a fist). Each finger is a touch behind the one before
     * (overlapping action), the tip joints bend more than the knuckles, and the thumb folds in last.
     */
    public void setupAnim(float curl, float ageInTicks) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        for (int f = 0; f < 3; f++) {
            float c = Mth.clamp(curl * 1.15F - f * 0.075F, 0.0F, 1.0F);
            // a faint servo tremor: the metal hand is never quite still
            float tremor = Mth.sin(ageInTicks * 0.9F + f * 2.1F) * 0.015F;
            this.knuckles[f].zRot += (c * 45.0F) * Mth.DEG_TO_RAD + tremor;
            this.joints[f * 2].zRot += (c * 55.0F) * Mth.DEG_TO_RAD;
            this.joints[f * 2 + 1].zRot += (c * 60.0F) * Mth.DEG_TO_RAD;
        }
        this.thumb.zRot += Mth.clamp(curl * 1.3F - 0.3F, 0.0F, 1.0F) * 20.0F * Mth.DEG_TO_RAD;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        this.root.render(pose, buffer, light, overlay, colour);
    }
}
