package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SilhouetteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * The Silhouette: a man's shape (a player's model) all of shadow, with two white eyes that glow in the dark. His arms tell
 * what he is about to do: raised to the sky for the storm, wound round for the tornado, a hand held out to drink, a finger
 * pointed to jumble, both drawn in before the gust.
 */
public class SilhouetteRenderer extends MobRenderer<SilhouetteEntity, SilhouetteRenderer.Model> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/silhouette.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/silhouette_eyes.png");

    public SilhouetteRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.0F);
        this.addLayer(new EyesLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(SilhouetteEntity entity) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(SilhouetteEntity entity) {
        return 0.0F; // he does not fall over: he comes apart
    }

    @Override
    protected void scale(SilhouetteEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F); // like a player
    }

    @Override
    public void render(SilhouetteEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isInvisible()) {
            return; // nothing at all, eyes included, while he walks in the shadows
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** The eyes, at full brightness, a little brighter when he is about to strike. */
    private static final class EyesLayer extends RenderLayer<SilhouetteEntity, Model> {
        EyesLayer(RenderLayerParent<SilhouetteEntity, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, SilhouetteEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            int a = entity.getAttackState() == SilhouetteEntity.STATE_IDLE ? 230 : 255;
            this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(EYES)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(a, 255, 255, 255));
        }
    }

    /** A player's model posed by what he is doing. */
    public static final class Model extends PlayerModel<SilhouetteEntity> {

        public Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(SilhouetteEntity e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            float t = e.getStateAge(ageInTicks);
            // always a slow sway, like smoke standing still
            float breathe = Mth.sin(ageInTicks * 0.08F);
            this.body.xRot += 0.04F + breathe * 0.02F;
            this.head.xRot += 0.08F;
            switch (e.getAttackState()) {
                case SilhouetteEntity.STATE_ARRIVING -> {
                    // he lands crouched out of the bolt, arms thrown back, and rises
                    float k = ease(Mth.clamp((t - SilhouetteEntity.ARRIVE_STRIKE) / 14.0F, 0.0F, 1.0F));
                    this.rightArm.xRot = Mth.lerp(k, 0.9F, 0.0F);
                    this.leftArm.xRot = Mth.lerp(k, 0.9F, 0.0F);
                    this.rightArm.zRot = Mth.lerp(k, 0.9F, 0.1F);
                    this.leftArm.zRot = Mth.lerp(k, -0.9F, -0.1F);
                    this.body.xRot = Mth.lerp(k, 0.5F, 0.04F);
                    this.head.xRot = Mth.lerp(k, -0.3F, 0.08F);
                }
                case SilhouetteEntity.STATE_SHADOW_STEP -> {
                    // a step back (anticipation) as he melts, then out of the shadow already swinging
                    float hit = SilhouetteEntity.STEP_HIT;
                    if (t < hit) {
                        float k = ease(Mth.clamp((t - SilhouetteEntity.STEP_APPEAR) / (hit - SilhouetteEntity.STEP_APPEAR), 0.0F, 1.0F));
                        this.rightArm.xRot = Mth.lerp(k, -0.6F, -2.7F);
                        this.rightArm.zRot = Mth.lerp(k, 0.0F, -0.4F);
                        this.body.yRot = Mth.lerp(k, 0.0F, 0.5F);
                    } else {
                        // the strike does not slow into the blow; it settles after
                        float k = Mth.clamp((t - hit) / 3.0F, 0.0F, 1.0F);
                        float back = ease(Mth.clamp((t - hit - 3.0F) / 6.0F, 0.0F, 1.0F));
                        this.rightArm.xRot = Mth.lerp(back, Mth.lerp(k, -2.7F, -0.3F), 0.0F);
                        this.body.yRot = Mth.lerp(back, Mth.lerp(k, 0.5F, -0.5F), 0.0F);
                    }
                }
                case SilhouetteEntity.STATE_COMBO -> {
                    // three blows, right, left, right, each wound back before
                    float phase = (t % 6.0F) / 6.0F;
                    boolean right = ((int) (t / 6.0F)) % 2 == 0;
                    float swing = phase < 0.5F ? Mth.lerp(ease(phase * 2.0F), -0.4F, -2.2F) : Mth.lerp(phase * 2.0F - 1.0F, -2.2F, -0.2F);
                    ModelPart arm = right ? this.rightArm : this.leftArm;
                    arm.xRot = swing;
                    this.body.yRot = (right ? -1.0F : 1.0F) * (phase < 0.5F ? 0.35F : -0.35F);
                    this.body.xRot = 0.25F;
                }
                case SilhouetteEntity.STATE_STORM -> {
                    // both arms up to the sky, the left a beat behind the right
                    float kr = ease(Mth.clamp(t / 10.0F, 0.0F, 1.0F));
                    float kl = ease(Mth.clamp((t - 3.0F) / 10.0F, 0.0F, 1.0F));
                    float shake = t > SilhouetteEntity.STORM_WARN - 4 ? Mth.sin(ageInTicks * 2.3F) * 0.06F : 0.0F;
                    this.rightArm.xRot = Mth.lerp(kr, 0.0F, -2.9F) + shake;
                    this.leftArm.xRot = Mth.lerp(kl, 0.0F, -2.7F) - shake;
                    this.rightArm.zRot = Mth.lerp(kr, 0.0F, 0.35F);
                    this.leftArm.zRot = Mth.lerp(kl, 0.0F, -0.45F);
                    this.head.xRot = Mth.lerp(kr, 0.08F, -0.7F);
                    this.body.xRot = Mth.lerp(kr, 0.04F, -0.12F);
                }
                case SilhouetteEntity.STATE_TORNADO -> {
                    // arms wound round and round, faster as the wind gathers, thrown out at the cast
                    float speed = Math.min(1.0F, t / SilhouetteEntity.TORNADO_CAST);
                    float a = t * (0.3F + speed * 0.6F);
                    if (t < SilhouetteEntity.TORNADO_CAST) {
                        this.rightArm.xRot = -1.4F + Mth.sin(a) * 0.6F;
                        this.leftArm.xRot = -1.4F + Mth.sin(a + Mth.PI) * 0.6F;
                        this.rightArm.zRot = Mth.cos(a) * 0.5F;
                        this.leftArm.zRot = Mth.cos(a + Mth.PI) * 0.5F;
                        this.body.yRot = Mth.sin(a) * 0.2F;
                    } else {
                        float k = ease(Mth.clamp((t - SilhouetteEntity.TORNADO_CAST) / 8.0F, 0.0F, 1.0F));
                        this.rightArm.xRot = Mth.lerp(k, -1.6F, -0.2F);
                        this.leftArm.xRot = Mth.lerp(k, -1.6F, -0.2F);
                        this.rightArm.zRot = Mth.lerp(k, 1.2F, 0.1F);
                        this.leftArm.zRot = Mth.lerp(k, -1.2F, -0.1F);
                    }
                }
                case SilhouetteEntity.STATE_DRAIN -> {
                    // a hand held out, clawing, trembling as it drinks; the other hand drawn to his chest
                    float k = ease(Mth.clamp(t / 8.0F, 0.0F, 1.0F));
                    this.rightArm.xRot = Mth.lerp(k, 0.0F, -1.5F) + Mth.sin(ageInTicks * 1.7F) * 0.04F;
                    this.rightArm.yRot = Mth.lerp(k, 0.0F, -0.1F);
                    this.leftArm.xRot = Mth.lerp(k, 0.0F, -0.8F);
                    this.leftArm.yRot = Mth.lerp(k, 0.0F, 0.7F);
                    this.body.xRot = Mth.lerp(k, 0.04F, -0.1F);
                    this.head.xRot = Mth.lerp(k, 0.08F, -0.15F);
                }
                case SilhouetteEntity.STATE_SCRAMBLE -> {
                    // he draws back, then points, and twists his hand at the moment it happens
                    float hit = SilhouetteEntity.SCRAMBLE_HIT;
                    float k = t < hit - 4 ? ease(t / (hit - 4.0F)) : 1.0F;
                    this.leftArm.xRot = t < hit - 4 ? Mth.lerp(k, 0.0F, 0.5F) : -1.55F;
                    this.leftArm.yRot = t < hit - 4 ? 0.0F : 0.15F;
                    this.leftArm.zRot = t >= hit ? Mth.sin((t - hit) * 1.5F) * 0.15F * Math.max(0.0F, 1.0F - (t - hit) / 8.0F) : 0.0F;
                    this.body.yRot = t < hit - 4 ? Mth.lerp(k, 0.0F, -0.3F) : 0.2F;
                }
                case SilhouetteEntity.STATE_GUST -> {
                    // arms drawn in, crouching, then thrown wide as the wind goes out
                    float blast = SilhouetteEntity.GUST_BLAST;
                    if (t < blast) {
                        float k = ease(t / blast);
                        this.rightArm.xRot = Mth.lerp(k, 0.0F, -1.2F);
                        this.leftArm.xRot = Mth.lerp(k, 0.0F, -1.2F);
                        this.rightArm.yRot = Mth.lerp(k, 0.0F, 0.6F);
                        this.leftArm.yRot = Mth.lerp(k, 0.0F, -0.6F);
                        this.body.xRot = Mth.lerp(k, 0.04F, 0.45F);
                    } else {
                        float k = Mth.clamp((t - blast) / 2.0F, 0.0F, 1.0F);
                        float back = ease(Mth.clamp((t - blast - 4.0F) / 8.0F, 0.0F, 1.0F));
                        this.rightArm.xRot = Mth.lerp(back, -0.2F, 0.0F);
                        this.leftArm.xRot = Mth.lerp(back, -0.2F, 0.0F);
                        this.rightArm.zRot = Mth.lerp(back, Mth.lerp(k, 0.0F, 1.6F), 0.1F);
                        this.leftArm.zRot = Mth.lerp(back, Mth.lerp(k, 0.0F, -1.6F), -0.1F);
                        this.body.xRot = Mth.lerp(back, Mth.lerp(k, 0.45F, -0.2F), 0.04F);
                    }
                }
                default -> {
                    // standing: his arms hang a little out from him, hands slightly forward, not quite still
                    this.rightArm.zRot += 0.12F + breathe * 0.03F;
                    this.leftArm.zRot -= 0.1F + Mth.sin(ageInTicks * 0.08F + 1.2F) * 0.03F;
                }
            }
            this.hat.copyFrom(this.head);
            this.jacket.copyFrom(this.body);
            this.rightSleeve.copyFrom(this.rightArm);
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightPants.copyFrom(this.rightLeg);
            this.leftPants.copyFrom(this.leftLeg);
        }

        private static float ease(float x) {
            x = Mth.clamp(x, 0.0F, 1.0F);
            return x * x * (3.0F - 2.0F * x);
        }
    }
}
