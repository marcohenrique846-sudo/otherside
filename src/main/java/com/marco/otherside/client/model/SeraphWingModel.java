package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/**
 * The Seraph Wing (1.57.0; worn on the back since 1.58.0, and only worn since 1.59.0, when the Little Angel's fighting wing
 * was removed). Geometry from blockbench/seraph_wing.bbmodel (regenerate with:
 * python tools/bbmodel_to_java.py blockbench/seraph_wing.bbmodel SeraphWing seraph_wing).
 * <p>Posed by {@link com.marco.otherside.client.accessory.SeraphWingClient}: the outer half of each wing (the "fore" bone)
 * trails the inner half, and the two sides are a touch out of step so they never move as twins.
 */
public class SeraphWingModel extends Model {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "seraph_wing"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/seraph_wing.png");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart[] wing = new ModelPart[2];
    private final ModelPart[] fore = new ModelPart[2];
    /** Per side: the longest outer feather, a middle outer feather and the last inner feather (1.62.0, for the trails). */
    private final ModelPart[][] feathers = new ModelPart[2][3];
    /** Their lengths in px (the box runs from y 0 down to this). */
    private static final float[] FEATHER_LENGTH = {32.6F, 25.6F, 20.5F};

    public SeraphWingModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
        this.core = this.body.getChild("core");
        this.wing[0] = this.body.getChild("wing_left");
        this.wing[1] = this.body.getChild("wing_right");
        this.fore[0] = this.wing[0].getChild("arm_left").getChild("fore_left");
        this.fore[1] = this.wing[1].getChild("arm_right").getChild("fore_right");
        String[] side = {"left", "right"};
        for (int i = 0; i < 2; i++) {
            this.feathers[i][0] = this.fore[i].getChild("fore_" + side[i] + "_r10");
            this.feathers[i][1] = this.fore[i].getChild("fore_" + side[i] + "_r5");
            this.feathers[i][2] = this.wing[i].getChild("arm_" + side[i]).getChild("arm_" + side[i] + "_r11");
        }
    }

    /**
     * 1.62.0: where the wing is right now, in the space of {@code pose} (posed by {@link #setupWorn} and placed by the
     * caller, as it is drawn): for each side (left then right) the tips of the three marked feathers, then the core.
     * The trails start exactly there instead of at a guess beside the body.
     */
    public Vec3[] marks(PoseStack pose) {
        Vec3[] out = new Vec3[7];
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            this.root.translateAndRotate(pose);
            this.body.translateAndRotate(pose);
            this.wing[i].translateAndRotate(pose);
            ModelPart arm = this.wing[i].getChild(i == 0 ? "arm_left" : "arm_right");
            arm.translateAndRotate(pose);
            out[i * 3 + 2] = tip(pose, this.feathers[i][2], FEATHER_LENGTH[2]);
            this.fore[i].translateAndRotate(pose);
            out[i * 3] = tip(pose, this.feathers[i][0], FEATHER_LENGTH[0]);
            out[i * 3 + 1] = tip(pose, this.feathers[i][1], FEATHER_LENGTH[1]);
            pose.popPose();
        }
        pose.pushPose();
        this.root.translateAndRotate(pose);
        this.body.translateAndRotate(pose);
        out[6] = point(pose, 0.0F, 0.0F, 0.0F);
        pose.popPose();
        return out;
    }

    private static Vec3 tip(PoseStack pose, ModelPart feather, float length) {
        pose.pushPose();
        feather.translateAndRotate(pose);
        Vec3 p = point(pose, 0.0F, length / 16.0F, 0.0F);
        pose.popPose();
        return p;
    }

    private static Vec3 point(PoseStack pose, float x, float y, float z) {
        Vector4f v = new Vector4f(x, y, z, 1.0F).mul(pose.last().pose());
        return new Vec3(v.x, v.y, v.z);
    }

    public static LayerDefinition createBodyLayer() {
        return SeraphWingGeometry.create(CubeDeformation.NONE);
    }

    /**
     * 1.58.0: worn on a player's back (see {@link com.marco.otherside.client.accessory.SeraphWingClient.WingState#pose}):
     * {@code up} raises both wings (left mirrored by right), {@code sweep} turns them back, {@code foreBend} folds the outer
     * halves; the right side runs a touch behind the left, and the core turns slowly.
     */
    public void setupWorn(float up, float sweep, float foreBend, float age) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float lag = Mth.sin(age * 0.13F - 0.5F) * 0.03F;
        this.wing[0].zRot = up;
        this.wing[1].zRot = -(up + lag);
        this.wing[0].yRot = sweep;
        this.wing[1].yRot = -sweep * 0.96F;
        this.fore[0].zRot += foreBend;
        this.fore[1].zRot -= foreBend * 0.94F;
        this.core.xRot += Mth.sin(age * 0.07F) * 0.2F;
        this.core.zRot += age * 0.05F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        this.root.render(pose, buffer, light, overlay, colour);
    }
}
