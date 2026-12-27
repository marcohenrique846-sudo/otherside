package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.animation.IceMonsterAnimations;
import com.marco.otherside.nether.IceMonsterEntity;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * 1.95.0: geometry and animations come from blockbench/ice_monster.bbmodel
 * (regenerate with: python tools/bbmodel_to_java.py blockbench/ice_monster.bbmodel IceMonster ice_monster).
 */
public class IceMonsterModel extends HierarchicalModel<IceMonsterEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ice_monster"), "main");
    private static final Vector3f CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;

    public IceMonsterModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("monstro").getChild("corpo").getChild("tronco").getChild("pescoco");
        this.head = this.neck.getChild("cabeca");
    }

    public static LayerDefinition createBodyLayer() {
        return IceMonsterGeometry.create(CubeDeformation.NONE);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(IceMonsterEntity monster, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float going = Math.min(1.0F, limbSwingAmount * 3.0F);
        if (going > 0.001F) {
            KeyframeAnimations.animate(this, IceMonsterAnimations.ANDAR, (long) (limbSwing * 175.0F), going, CACHE);
        }
        if (going < 0.999F) {
            KeyframeAnimations.animate(this, IceMonsterAnimations.PARADO, (long) (ageInTicks * 50.0F), 1.0F - going, CACHE);
        }
        this.animate(monster.throwState, IceMonsterAnimations.ARREMESSAR, ageInTicks);
        this.animate(monster.clawState, IceMonsterAnimations.GOLPEAR, ageInTicks);
        float yaw = Mth.clamp(netHeadYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(headPitch, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
        this.neck.yRot += yaw * 0.3F;
        this.head.yRot += yaw * 0.7F;
        this.head.xRot += pitch * 0.8F;
    }
}
