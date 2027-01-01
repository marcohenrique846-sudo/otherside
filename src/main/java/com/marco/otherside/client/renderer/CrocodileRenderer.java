package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.beast.CrocodileEntity;
import com.marco.otherside.client.model.CrocodileModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** 1.105.0: the crocodiles; the red one's eyes and mouth glow. */
public class CrocodileRenderer extends MobRenderer<CrocodileEntity, CrocodileModel> {

    private static final ResourceLocation GREEN = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/crocodile.png");
    private static final ResourceLocation RED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/crimson_crocodile.png");
    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/crimson_crocodile_glow.png"));

    public CrocodileRenderer(EntityRendererProvider.Context context) {
        super(context, new CrocodileModel(context.bakeLayer(CrocodileModel.LAYER_LOCATION)), 0.9F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, CrocodileEntity crocodile, float limbSwing, float limbSwingAmount, float partial, float age, float yaw, float pitch) {
                if (crocodile.isCrimson() && !crocodile.isInvisible()) {
                    super.render(pose, buffers, light, crocodile, limbSwing, limbSwingAmount, partial, age, yaw, pitch);
                }
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(CrocodileEntity crocodile) {
        return crocodile.isCrimson() ? RED : GREEN;
    }

    @Override
    protected void scale(CrocodileEntity crocodile, PoseStack pose, float partial) {
        pose.scale(crocodile.reach(), crocodile.reach(), crocodile.reach());
    }
}
