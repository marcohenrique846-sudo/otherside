package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.accessory.BatWingsClient;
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
 * Bat Wings worn on the back. Each wing is two hinged parts, built in the player body's space (pixels, y down, +z
 * behind the back; +x is the left wing):
 * <ul>
 *   <li>the arm: the arm bone with the inner membrane hanging from it (8x13) and the wrist knob at its end;</li>
 *   <li>the hand, hinged at the wrist: the leading finger bone, the thumb claw and the hand membrane (12x14) with the
 *       other fingers fanning to its scalloped edge (drawn in the texture).</li>
 * </ul>
 * The right wing is the same parts turned half round on a base, so it takes the very same angles as the left one.
 * <p>
 * Poses, blended by the smoothed {@link BatWingsClient.WingState}:
 * <ul>
 *   <li>folded on the back: fingers drawn in, the membranes down the back and the hands folded up over them, swaying
 *       with the walk and the breath;</li>
 *   <li>flapping, like a bat: a quick downstroke with the wing fully open and swept forward, then a slower upstroke with
 *       the hand folded back and the wing twisted edge-first; the hand lags behind the arm;</li>
 *   <li>gliding: held wide with a slow ripple, banking into turns.</li>
 * </ul>
 */
public class BatWingsModel {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bat_wings"), "main");

    /** Share of a wingbeat taken by the downstroke (the upstroke is slower). */
    private static final float DOWNSTROKE = 0.42F;

    private final ModelPart root;
    private final ModelPart leftWing;
    private final ModelPart leftHand;
    private final ModelPart rightWing; // under "right_base", turned half round
    private final ModelPart rightHand;

    public BatWingsModel(ModelPart root) {
        this.root = root;
        this.leftWing = root.getChild("left_wing");
        this.leftHand = this.leftWing.getChild("left_hand");
        this.rightWing = root.getChild("right_base").getChild("right_wing");
        this.rightHand = this.rightWing.getChild("right_hand");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        wing(root.addOrReplaceChild("left_wing", armCubes(), PartPose.offset(1.0F, 1.5F, 2.4F)), "left_hand");
        PartDefinition rightBase = root.addOrReplaceChild("right_base", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.0F, 1.5F, 2.4F, 0.0F, Mth.PI, 0.0F));
        wing(rightBase.addOrReplaceChild("right_wing", armCubes(), PartPose.ZERO), "right_hand");
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Arm bone along +x, the inner membrane hanging from it, the wrist knob at its end. */
    private static CubeListBuilder armCubes() {
        return CubeListBuilder.create()
                .texOffs(0, 0).addBox(0.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F)
                .texOffs(0, 4).addBox(0.0F, 0.0F, 0.0F, 8.0F, 13.0F, 0.0F)
                .texOffs(46, 0).addBox(7.25F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F);
    }

    /** The hand, hinged at the wrist: leading finger, thumb claw, hand membrane. */
    private static void wing(PartDefinition arm, String hand) {
        arm.addOrReplaceChild(hand, CubeListBuilder.create()
                        .texOffs(20, 0).addBox(0.0F, -0.4F, -0.4F, 12.0F, 0.8F, 0.8F)
                        .texOffs(54, 0).addBox(-0.3F, -1.9F, -0.3F, 0.6F, 1.6F, 0.6F)
                        .texOffs(16, 4).addBox(0.0F, 0.0F, 0.0F, 12.0F, 14.0F, 0.0F),
                PartPose.offset(8.0F, 0.0F, 0.0F));
    }

    public ModelPart root() {
        return this.root;
    }

    /** Height of the wings in a beat: 1 at the top, -1 at the bottom; a quick downstroke then a slower upstroke. */
    private static float elevation(float t) {
        return t < DOWNSTROKE ? Mth.cos(Mth.PI * t / DOWNSTROKE) : -Mth.cos(Mth.PI * (t - DOWNSTROKE) / (1.0F - DOWNSTROKE));
    }

    /**
     * Poses both wings. {@code limbSwing}/{@code limbSwingAmount} sway the folded wings with the walk, {@code ageInTicks}
     * drives the breath and the glide's ripple.
     */
    public void setupAnim(BatWingsClient.WingState state, float partialTick, float limbSwing, float limbSwingAmount, float ageInTicks) {
        float spread = state.spread(partialTick);
        float glide = state.glide(partialTick);
        float amp = state.amplitude(partialTick);
        float beat = state.phase(partialTick);
        float t = beat - Mth.floor(beat);
        float lagged = t - 0.08F;
        float e = elevation(t);
        float eHand = elevation(lagged - Mth.floor(lagged));
        float fold = t < DOWNSTROKE ? 0.0F : Mth.sin(Mth.PI * (t - DOWNSTROKE) / (1.0F - DOWNSTROKE));
        float sweep = t < DOWNSTROKE ? Mth.sin(Mth.PI * t / DOWNSTROKE) : 0.0F;

        // Flapping
        float flapZ = -0.2F - 0.85F * e * amp;
        float flapY = -0.3F + (0.3F * sweep - 0.3F * fold) * amp;
        float flapX = 0.35F * fold * amp;
        float flapHandZ = 0.1F - 0.35F * eHand * amp + 0.9F * fold * amp;
        float flapHandY = -0.6F * fold * amp;
        // Gliding: held wide, a slow ripple through the hands
        float glideZ = -0.1F + Mth.sin(ageInTicks * 0.3F) * 0.03F;
        float glideHandZ = 0.04F + Mth.sin(ageInTicks * 0.45F + 1.0F) * 0.04F;
        float openZ = Mth.lerp(glide, flapZ, glideZ);
        float openY = Mth.lerp(glide, flapY, -0.1F);
        float openX = Mth.lerp(glide, flapX, 0.0F);
        float openHandZ = Mth.lerp(glide, flapHandZ, glideHandZ);
        float openHandY = Mth.lerp(glide, flapHandY, 0.0F);

        // Folded: fingers drawn in (the span shrinks), the membranes down the back, the hands folded up over them;
        // a sway with every step and a slow breath
        float sway = Mth.sin(limbSwing * 0.6662F) * limbSwingAmount * 0.12F + Mth.sin(ageInTicks * 0.08F) * 0.02F;
        float z = Mth.lerp(spread, 0.15F + sway, openZ);
        float y = Mth.lerp(spread, -0.3F, openY);
        float x = Mth.lerp(spread, 0.0F, openX);
        float handZ = Mth.lerp(spread, -2.85F, openHandZ);
        float handY = Mth.lerp(spread, -0.2F, openHandY);
        float span = Mth.lerp(spread, 0.45F, 1.0F);
        float drop = Mth.lerp(spread, 0.8F, 1.0F);
        // Banking into a turn: the wing on the inside of the turn dips
        float bank = state.bank(partialTick) * glide;

        pose(this.leftWing, this.leftHand, z - bank, y, x, handZ, handY, span, drop);
        pose(this.rightWing, this.rightHand, z + bank, y, x, handZ, handY, span, drop);
    }

    private static void pose(ModelPart arm, ModelPart hand, float z, float y, float x, float handZ, float handY, float span, float drop) {
        arm.zRot = z;
        arm.yRot = y;
        arm.xRot = x;
        arm.xScale = span;
        arm.yScale = drop;
        hand.zRot = handZ;
        hand.yRot = handY;
    }
}
