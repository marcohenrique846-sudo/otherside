package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.BoneNightmareModel;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the Bone Nightmare: the skull at the entity (turned with its yaw and pitch, jaw animated by state) and each
 * hand where it flies, posed by what the boss is doing: claws at rest, a fist for the slam, palms facing for the
 * clap, palms up conducting the barrage, lying flat while it sleeps. Eye sockets glow (cyan, red in fury).
 */
public class BoneNightmareRenderer extends EntityRenderer<BoneNightmareEntity> {

    public static final float SKULL_SCALE = 1.6F;
    public static final float HAND_SCALE = 1.7F;
    private static final ResourceLocation SKULL = rl("textures/entity/bone_nightmare_skull.png");
    private static final ResourceLocation SKULL_GLOW = rl("textures/entity/bone_nightmare_skull_glow.png");
    private static final ResourceLocation SKULL_GLOW_FURY = rl("textures/entity/bone_nightmare_skull_glow_fury.png");
    private static final ResourceLocation HAND = rl("textures/entity/bone_nightmare_hand.png");

    private final ModelPart skullRoot;
    private final ModelPart skull;
    private final ModelPart jaw;
    private final ModelPart handRoot;
    private final ModelPart hand;
    private final ModelPart[] fingers = new ModelPart[4];
    private final ModelPart[] tips = new ModelPart[4];
    private final ModelPart thumb;
    private final ModelPart thumbTip;

    public BoneNightmareRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.skullRoot = context.bakeLayer(BoneNightmareModel.SKULL_LAYER);
        this.skull = this.skullRoot.getChild("skull");
        this.jaw = this.skull.getChild("jaw");
        this.handRoot = context.bakeLayer(BoneNightmareModel.HAND_LAYER);
        this.hand = this.handRoot.getChild("hand");
        for (int i = 0; i < 4; i++) {
            this.fingers[i] = this.hand.getChild("finger_" + i);
            this.tips[i] = this.fingers[i].getChild("tip");
        }
        this.thumb = this.hand.getChild("thumb");
        this.thumbTip = this.thumb.getChild("tip");
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    @Override
    public ResourceLocation getTextureLocation(BoneNightmareEntity entity) {
        return SKULL;
    }

    @Override
    public void render(BoneNightmareEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int state = entity.getAttackState();
        float time = entity.tickCount + partialTick;
        float stateTime = entity.getStateTime(partialTick);
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        boolean dying = state == BoneNightmareEntity.STATE_DYING;
        float deathTime = dying ? entity.deathTime + partialTick : 0.0F;

        // --- Skull
        poseStack.pushPose();
        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        if (dying) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(Math.min(deathTime * 2.5F, 80.0F)));
        }
        poseStack.scale(-SKULL_SCALE, -SKULL_SCALE, SKULL_SCALE);
        this.skull.xRot = pitch * Mth.DEG_TO_RAD;
        this.skull.yRot = 0.0F;
        this.skull.zRot = state == BoneNightmareEntity.STATE_HOVER ? Mth.sin(time * 0.04F) * 0.06F : 0.0F;
        this.jaw.xRot = jawOpen(entity, state, stateTime, time);
        this.skullRoot.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(SKULL)), packedLight, overlay);
        if (!dying || deathTime < 40.0F) {
            this.skullRoot.render(poseStack, buffer.getBuffer(RenderType.eyes(entity.isEnraged() ? SKULL_GLOW_FURY : SKULL_GLOW)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        poseStack.popPose();

        // --- Hands
        Vec3 origin = entity.getPosition(partialTick);
        for (int h = 0; h < 2; h++) {
            Vec3 at = entity.getHandPos(h, partialTick);
            Vec3 other = entity.getHandPos(1 - h, partialTick);
            poseStack.pushPose();
            poseStack.translate(at.x - origin.x, at.y - origin.y, at.z - origin.z);
            float handYaw = yaw + (h == BoneNightmareEntity.LEFT ? -12.0F : 12.0F);
            if (state == BoneNightmareEntity.STATE_CLAP) {
                Vec3 d = other.subtract(at);
                handYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F; // palm toward the other hand
            } else if (state == BoneNightmareEntity.STATE_DORMANT) {
                handYaw = yaw + (h == BoneNightmareEntity.LEFT ? -25.0F : 25.0F);
            }
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - handYaw));
            poseStack.scale(-HAND_SCALE, -HAND_SCALE, HAND_SCALE);
            if (h == BoneNightmareEntity.LEFT) {
                poseStack.scale(-1.0F, 1.0F, 1.0F); // the left hand is the right one mirrored
            }
            poseHand(entity, h, state, time, stateTime, deathTime);
            int light = LevelRenderer.getLightColor(entity.level(), BlockPos.containing(at));
            this.handRoot.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(HAND)), light, overlay);
            poseStack.popPose();
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static float jawOpen(BoneNightmareEntity entity, int state, float stateTime, float time) {
        return switch (state) {
            case BoneNightmareEntity.STATE_DORMANT -> 0.03F;
            case BoneNightmareEntity.STATE_WAKING -> stateTime > 30.0F && stateTime < 50.0F ? 0.55F : 0.15F;
            case BoneNightmareEntity.STATE_CHARGE -> stateTime < BoneNightmareEntity.CHARGE_WINDUP
                    ? Math.min(0.7F, stateTime * 0.05F) + Mth.sin(time * 1.5F) * 0.05F : 0.75F;
            case BoneNightmareEntity.STATE_BARRAGE -> 0.25F + Math.abs(Mth.sin(time * 0.35F)) * 0.25F;
            case BoneNightmareEntity.STATE_DYING -> 0.6F;
            default -> 0.08F + Math.max(0.0F, Mth.sin(time * 0.09F)) * 0.12F; // a slow, silent chatter
        };
    }

    /** Pose of one hand: overall tilt and roll, how curled and spread the fingers are. */
    private void poseHand(BoneNightmareEntity entity, int h, int state, float time, float stateTime, float deathTime) {
        float pitch;
        float roll;
        float curl;
        float spread;
        float wave = Mth.sin(time * 0.12F + h * 1.7F);
        if (entity.isFist(h)) {
            pitch = 0.1F;
            roll = 0.0F;
            curl = 1.65F;
            spread = 0.0F;
        } else {
            switch (state) {
                case BoneNightmareEntity.STATE_DORMANT -> {
                    pitch = 0.0F;
                    roll = 0.0F;
                    curl = 0.12F;
                    spread = 0.6F;
                }
                case BoneNightmareEntity.STATE_CLAP -> {
                    pitch = -Mth.HALF_PI; // fingers up, palm facing the other hand
                    roll = 0.0F;
                    curl = 0.12F;
                    spread = 0.4F;
                }
                case BoneNightmareEntity.STATE_BARRAGE -> {
                    pitch = -0.3F;
                    roll = Mth.PI; // palm up, holding the stones aloft
                    curl = 0.8F + wave * 0.2F;
                    spread = 1.2F;
                }
                case BoneNightmareEntity.STATE_CHARGE -> {
                    pitch = -0.2F;
                    roll = 0.0F;
                    curl = 0.9F;
                    spread = 1.3F;
                }
                case BoneNightmareEntity.STATE_DYING -> {
                    pitch = 0.0F;
                    roll = Math.min(deathTime * 0.03F, 1.2F);
                    curl = Math.max(0.1F, 0.8F - deathTime * 0.02F);
                    spread = 0.8F;
                }
                default -> {
                    // Claws held ready, palm down, fingers flexing
                    pitch = 0.1F;
                    roll = 0.25F;
                    curl = 0.85F + wave * 0.2F;
                    spread = 0.8F;
                }
            }
        }
        this.hand.xRot = pitch;
        this.hand.zRot = roll;
        this.hand.yRot = 0.0F;
        for (int i = 0; i < 4; i++) {
            float lag = Mth.sin(time * 0.2F - i * 0.5F + h) * 0.08F * (entity.isFist(h) ? 0.0F : 1.0F);
            this.fingers[i].xRot = curl * 0.65F + lag;
            this.fingers[i].yRot = (i - 1.5F) * spread * 0.12F;
            this.tips[i].xRot = curl * 0.85F + lag;
        }
        this.thumb.xRot = curl * 0.4F;
        this.thumb.yRot = -0.7F + curl * 0.35F;
        this.thumbTip.xRot = curl * 0.6F;
    }

    @Override
    protected int getBlockLightLevel(BoneNightmareEntity entity, BlockPos pos) {
        return Math.max(super.getBlockLightLevel(entity, pos), 7); // its soul fire lights it a little
    }
}
