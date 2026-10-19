package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * The Bone Nightmare's two models (pixels, y down, the front toward -z):
 * <ul>
 *   <li>Skull: a horse skull, the cranium behind and the long snout ahead, cheek bones, brow ridges, a crest and a
 *       lower jaw hinged at the back (it opens to scream and bite). Pivot at its middle.</li>
 *   <li>Hand: a skeletal right hand, palm down and fingers forward: carpals, four metacarpals, four two-jointed fingers,
 *       a thumb and the two forearm bones trailing behind. Pivot at the middle of the palm. Mirrored for the left.</li>
 * </ul>
 */
public final class BoneNightmareModel {

    public static final ModelLayerLocation SKULL_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bone_nightmare"), "skull");
    public static final ModelLayerLocation HAND_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "bone_nightmare"), "hand");
    public static final float[] FINGER_X = {-2.75F, -0.95F, 0.85F, 2.65F};

    private BoneNightmareModel() {
    }

    public static LayerDefinition createSkullLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition skull = root.addOrReplaceChild("skull", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.0F, -1.0F, 9.0F, 8.0F, 9.0F)       // cranium
                        .texOffs(36, 0).addBox(-3.0F, -3.5F, -13.0F, 6.0F, 5.0F, 13.0F)    // snout
                        .texOffs(0, 18).addBox(-2.0F, -4.5F, -12.0F, 4.0F, 1.0F, 11.0F)    // nasal ridge
                        .texOffs(30, 18).addBox(-1.0F, -6.0F, 1.0F, 2.0F, 1.0F, 6.0F)      // crest
                        .texOffs(94, 18).addBox(-5.0F, -4.0F, -1.0F, 10.0F, 1.0F, 3.0F)    // brow ridges
                        .texOffs(46, 18).addBox(4.5F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F)      // left cheek bone
                        .texOffs(46, 18).mirror().addBox(-5.5F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F).mirror(false)
                        .texOffs(60, 18).addBox(-2.5F, 1.5F, -13.0F, 5.0F, 1.0F, 4.0F),    // upper teeth
                PartPose.ZERO);
        skull.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-2.5F, 0.0F, -17.0F, 5.0F, 2.0F, 16.0F)
                        .texOffs(78, 18).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 4.0F),   // lower teeth
                PartPose.offset(0.0F, 2.0F, 5.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition createHandLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hand = root.addOrReplaceChild("hand", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -1.0F, 1.0F, 7.0F, 2.0F, 3.0F)        // carpals
                        .texOffs(0, 12).addBox(-2.5F, -0.5F, 4.0F, 1.0F, 1.0F, 9.0F)       // ulna
                        .texOffs(0, 12).addBox(1.5F, -0.5F, 4.0F, 1.0F, 1.0F, 9.0F),       // radius
                PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            float x = FINGER_X[i];
            hand.addOrReplaceChild("metacarpal_" + i, CubeListBuilder.create()
                    .texOffs(0, 6).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(x, 0.0F, 0.5F));
            PartDefinition proximal = hand.addOrReplaceChild("finger_" + i, CubeListBuilder.create()
                    .texOffs(12, 6).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F), PartPose.offset(x, 0.0F, -3.5F));
            proximal.addOrReplaceChild("tip", CubeListBuilder.create()
                    .texOffs(22, 6).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        }
        PartDefinition thumb = hand.addOrReplaceChild("thumb", CubeListBuilder.create()
                .texOffs(12, 6).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(3.6F, 0.3F, 1.5F, 0.0F, -0.7F, 0.0F));
        thumb.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(22, 6).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }
}
