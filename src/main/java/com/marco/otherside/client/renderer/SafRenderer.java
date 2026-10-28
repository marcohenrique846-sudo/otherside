package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.SafChat;
import com.marco.otherside.client.model.SafModel;
import com.marco.otherside.entity.SafDialogue;
import com.marco.otherside.entity.SafCoreEntity;
import com.marco.otherside.entity.SafEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/** Saf's monitor, its screen showing her face of the moment (and glowing, unless she is off). */
public class SafRenderer<T extends SafEntity> extends EntityRenderer<T> {

    /** How much bigger than the Blockbench model she is drawn (4.5 blocks wide). */
    public static final float SCALE = 1.5F;

    private final SafModel model;

    public SafRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SafModel(context.bakeLayer(SafModel.LAYER_LOCATION));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(T saf, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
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
        if (saf instanceof SafCoreEntity core) {
            renderLasers(core, partialTicks, pose, buffers);
        }
        super.render(saf, entityYaw, partialTicks, pose, buffers, light);
    }

    /**
     * Her core's lasers, from the ceiling down to the floor: a thin flickering red line while one is marked, then a
     * thick burning beam when it strikes.
     */
    private static void renderLasers(SafCoreEntity core, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        long gameTime = core.level().getGameTime();
        double ex = Mth.lerp(partialTicks, core.xo, core.getX());
        double ey = Mth.lerp(partialTicks, core.yo, core.getY());
        double ez = Mth.lerp(partialTicks, core.zo, core.getZ());
        int height = (int) (SafCoreEntity.HOVER + SafCoreEntity.CEILING);
        for (double[] laser : core.lasers()) {
            float age = gameTime - (long) laser[3] + partialTicks;
            if (age < 0.0F || age > SafCoreEntity.LASER_WARNING + SafCoreEntity.LASER_FIRE) {
                continue;
            }
            pose.pushPose();
            pose.translate(laser[0] - 0.5D - ex, laser[1] - ey, laser[2] - 0.5D - ez);
            if (age < SafCoreEntity.LASER_WARNING) {
                // the aim: brighter as it is about to strike
                int alpha = (int) (90 + 140 * age / SafCoreEntity.LASER_WARNING) & 255;
                if (((int) age / 2) % 2 == 0) {
                    BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTicks, 1.0F, gameTime, 0, height,
                            alpha << 24 | 0xFF3020, 0.04F, 0.12F);
                }
            } else {
                float fire = (age - SafCoreEntity.LASER_WARNING) / SafCoreEntity.LASER_FIRE;
                float radius = 0.45F * (1.0F - fire * 0.7F);
                BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTicks, 2.0F, gameTime, 0, height,
                        0xFFFF4A30, radius, radius + 0.35F);
            }
            pose.popPose();
        }
    }

    /** Her face now: off, booting (glitching), the mood of the line she is saying, talking, or at rest. */
    public static String face(SafEntity saf, int ticks) {
        int state = saf.getState();
        if (state == SafEntity.STATE_OFF || state == SafEntity.STATE_DEAD) {
            return "off";
        }
        if (state == SafEntity.STATE_BOOTING || state == SafEntity.STATE_STUNNED || state == SafEntity.STATE_DYING) {
            return ticks / 2 % 2 == 0 ? "glitch1" : "glitch2";
        }
        SafDialogue.Mood mood = SafChat.moodOf(saf);
        if (mood == null && saf.isCore()) {
            mood = SafDialogue.Mood.EVIL; // fighting, she wears her grin
        }
        boolean talking = SafChat.isTyping(saf) || saf.isTalking();
        if (mood == SafDialogue.Mood.EVIL) {
            return !talking ? "evil" : ticks / 4 % 2 == 0 ? "evil_talk1" : "evil_talk2";
        }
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
    public ResourceLocation getTextureLocation(T saf) {
        return texture("idle");
    }
}
