package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.ColossalDragonModel;
import com.marco.otherside.nether.ColossalDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** 1.96.0: the colossal dragons, of ice and red: the body, then the skin of the wings, seen through, then the light of the eyes. */
public class ColossalDragonRenderer extends MobRenderer<ColossalDragonEntity, ColossalDragonModel> {

    /** The model has a texel to a unit, sixteen units to a block; the dragon six texels to a block. */
    private static final float SCALE = 16.0F / ColossalDragonEntity.TEXELS;

    public ColossalDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new ColossalDragonModel(context.bakeLayer(ColossalDragonModel.LAYER_LOCATION)), 3.0F);
        this.addLayer(new Wings(this));
        this.addLayer(new Eyes(this));
    }

    static ResourceLocation texture(ColossalDragonEntity dragon, String part) {
        return dragon.isSnow() ? ICE[index(part)] : RED[index(part)];
    }

    private static int index(String part) {
        return part.equals("body") ? 0 : part.equals("wings") ? 1 : 2;
    }

    private static final ResourceLocation[] ICE = all("ice");
    private static final ResourceLocation[] RED = all("red");

    private static ResourceLocation[] all(String kind) {
        ResourceLocation[] out = new ResourceLocation[3];
        for (String part : new String[]{"body", "wings", "glow"}) {
            out[index(part)] = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/colossal_" + kind + "_dragon_" + part + ".png");
        }
        return out;
    }

    @Override
    public ResourceLocation getTextureLocation(ColossalDragonEntity dragon) {
        return texture(dragon, "body");
    }

    @Override
    protected void scale(ColossalDragonEntity dragon, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** Where the opening between its jaws is drawn now (the breath leaves there: {@link DragonOrbRenderer}). */
    public Vec3 mouth(ColossalDragonEntity dragon, float partial) {
        float body = Mth.rotLerp(partial, dragon.yBodyRotO, dragon.yBodyRot);
        float head = Mth.rotLerp(partial, dragon.yHeadRotO, dragon.yHeadRot);
        this.model.prepareMobModel(dragon, 0.0F, 0.0F, partial);
        this.model.setupAnim(dragon, dragon.walkAnimation.position(partial), Math.min(1.0F, dragon.walkAnimation.speed(partial)), dragon.tickCount + partial,
                Mth.wrapDegrees(head - body), Mth.lerp(partial, dragon.xRotO, dragon.getXRot()));
        return dragon.getPosition(partial).add(this.model.mouth(dragon.isPassenger() ? 0.0F : body));
    }

    private static final class Wings extends RenderLayer<ColossalDragonEntity, ColossalDragonModel> {

        Wings(RenderLayerParent<ColossalDragonEntity, ColossalDragonModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ColossalDragonEntity dragon, float limbSwing, float limbSwingAmount, float partial, float age, float yaw, float pitch) {
            if (!dragon.isInvisible()) {
                this.getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(texture(dragon, "wings"))), light, LivingEntityRenderer.getOverlayCoords(dragon, 0.0F));
            }
        }
    }

    private static final class Eyes extends RenderLayer<ColossalDragonEntity, ColossalDragonModel> {

        Eyes(RenderLayerParent<ColossalDragonEntity, ColossalDragonModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ColossalDragonEntity dragon, float limbSwing, float limbSwingAmount, float partial, float age, float yaw, float pitch) {
            this.getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture(dragon, "glow"))), 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }
}
