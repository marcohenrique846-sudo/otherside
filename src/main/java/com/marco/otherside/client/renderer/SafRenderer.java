package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.SafChat;
import com.marco.otherside.client.model.SafModel;
import com.marco.otherside.entity.SafDialogue;
import com.marco.otherside.entity.SafEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/** Saf's monitor, its screen showing her face of the moment (and glowing, unless she is off). */
public class SafRenderer extends EntityRenderer<SafEntity> {

    /** How much bigger than the Blockbench model she is drawn (4.5 blocks wide). */
    public static final float SCALE = 1.5F;

    private final SafModel model;

    public SafRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SafModel(context.bakeLayer(SafModel.LAYER_LOCATION));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SafEntity saf, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        String face = face(saf, saf.tickCount);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - saf.getYRot()));
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0.0D, -1.501D, 0.0D);
        this.model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture(face))), light, OverlayTexture.NO_OVERLAY);
        ResourceLocation glow = glow(face);
        if (glow != null) {
            this.model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(saf, entityYaw, partialTicks, pose, buffers, light);
    }

    /** Her face now: off, booting (glitching), the mood of the line she is saying, talking, or at rest. */
    public static String face(SafEntity saf, int ticks) {
        if (saf.getState() == SafEntity.STATE_OFF) {
            return "off";
        }
        if (saf.getState() == SafEntity.STATE_BOOTING) {
            return ticks / 2 % 2 == 0 ? "glitch1" : "glitch2";
        }
        SafDialogue.Mood mood = SafChat.moodOf(saf);
        boolean talking = SafChat.isTyping(saf) || saf.isTalking();
        if (mood == SafDialogue.Mood.SCARY) {
            return ticks / 8 % 2 == 0 ? "scary1" : "scary2";
        }
        if (mood == SafDialogue.Mood.GLITCH) {
            return ticks / 3 % 2 == 0 ? "glitch1" : "glitch2";
        }
        if (talking) {
            return ticks / 4 % 2 == 0 ? "talk1" : "talk2";
        }
        if (mood == SafDialogue.Mood.HAPPY) {
            return "happy";
        }
        // now and then a flicker
        return (ticks + saf.getId() * 37) % 260 < 3 ? "glitch1" : "idle";
    }

    public static ResourceLocation texture(String face) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf/" + face + ".png");
    }

    @Nullable
    private static ResourceLocation glow(String face) {
        return face.equals("off") ? null : ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/saf/" + face + "_glow.png");
    }

    @Override
    public ResourceLocation getTextureLocation(SafEntity saf) {
        return texture("idle");
    }
}
