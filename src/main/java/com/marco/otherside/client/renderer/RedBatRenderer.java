package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.RedBatEntity;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ambient.Bat;

/** The vanilla bat (model and animations) with the red skin. */
public class RedBatRenderer extends BatRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/red_bat.png");

    public RedBatRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static EntityRenderer<RedBatEntity> create(EntityRendererProvider.Context context) {
        return (EntityRenderer) new RedBatRenderer(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Bat entity) {
        return TEXTURE;
    }
}
