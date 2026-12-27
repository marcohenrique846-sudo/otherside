package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.IceMonsterModel;
import com.marco.otherside.nether.IceMonsterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** 1.95.0: the ice monster; modelled at a texel of the reference sheet to a unit, and so drawn at half. Its eyes glow. */
public class IceMonsterRenderer extends MobRenderer<IceMonsterEntity, IceMonsterModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ice_monster.png");
    private static final RenderType EYES = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ice_monster_eyes.png"));
    public static final float SCALE = 0.52F;

    public IceMonsterRenderer(EntityRendererProvider.Context context) {
        super(context, new IceMonsterModel(context.bakeLayer(IceMonsterModel.LAYER_LOCATION)), 0.6F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(IceMonsterEntity monster) {
        return TEXTURE;
    }

    /** The ice holds some light of its own: it does not go black in the gloom of the Nether. */
    @Override
    protected int getBlockLightLevel(IceMonsterEntity monster, BlockPos pos) {
        return Math.max(9, super.getBlockLightLevel(monster, pos));
    }

    @Override
    protected void scale(IceMonsterEntity monster, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
