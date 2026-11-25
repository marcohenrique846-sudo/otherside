package com.marco.otherside.client.renderer;

import com.marco.otherside.client.model.SeraphWingModel;
import com.marco.otherside.entity.SeraphWingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * The Seraph Wing: the Blockbench wings, twice life size, glowing in the dark (always at full light) with a fainter, larger
 * copy round them as a halo; it fades in as it unfurls and out when it goes.
 */
public class SeraphWingRenderer extends EntityRenderer<SeraphWingEntity> {

    public static final float SCALE = 2.0F;
    private final SeraphWingModel model;

    public SeraphWingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SeraphWingModel(context.bakeLayer(SeraphWingModel.LAYER_LOCATION));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SeraphWingEntity wing, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        float yaw = Mth.rotLerp(partialTicks, wing.yRotO, wing.getYRot());
        float age = wing.tickCount + partialTicks;
        int state = wing.getWingState();
        float t = wing.getStateTicks() + partialTicks;
        float alpha = Math.min(1.0F, age / 12.0F);
        if (state == SeraphWingEntity.STATE_GONE) {
            alpha = Math.max(0.0F, 1.0F - t / SeraphWingEntity.FADE);
        }
        if (alpha <= 0.01F) {
            return;
        }
        this.model.setupAnim(state, t, age);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(-SCALE, -SCALE, SCALE);
        // the model's core sits 8 px up from its origin: put it on the entity
        pose.translate(0.0D, -0.5D, 0.0D);
        RenderType type = this.model.renderType(SeraphWingModel.TEXTURE);
        int a = (int) (alpha * 235.0F);
        this.model.renderToBuffer(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(a, 255, 255, 255));
        // a soft halo: the same wings a little larger and faint
        float glow = 0.18F + 0.06F * Mth.sin(age * 0.2F);
        if (state == SeraphWingEntity.STATE_BEAT && t > SeraphWingEntity.BEAT_SLAM && t < SeraphWingEntity.BEAT_SLAM + 8) {
            glow = 0.6F; // the flash of the slam
        }
        pose.scale(1.06F, 1.06F, 1.6F);
        this.model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(SeraphWingModel.TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color((int) (alpha * glow * 255.0F), 200, 170, 255));
        pose.popPose();
        super.render(wing, entityYaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SeraphWingEntity wing) {
        return SeraphWingModel.TEXTURE;
    }
}
