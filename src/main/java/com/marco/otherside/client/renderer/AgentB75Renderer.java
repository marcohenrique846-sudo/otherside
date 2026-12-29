package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.AgentB75Model;
import com.marco.otherside.entity.AgentB75Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class AgentB75Renderer extends MobRenderer<AgentB75Entity, AgentB75Model> {

    /** Its model is 64 pixels tall. */
    static final float SCALE = 0.95F;

    private static final ResourceLocation TEXTURE = tex("agent_b75");
    private static final ResourceLocation GLOW = tex("agent_b75_glow");
    private static final ResourceLocation GLOW_ENRAGED = tex("agent_b75_glow_enraged");
    private static final ResourceLocation SHIELD = tex("agent_b75_shield");

    public AgentB75Renderer(EntityRendererProvider.Context context) {
        super(context, new AgentB75Model(context.bakeLayer(AgentB75Model.LAYER_LOCATION)), 1.0F);
        this.addLayer(new GlowLayer(this));
        this.addLayer(new ShieldLayer(this, context.getModelSet()));
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(AgentB75Entity entity) {
        return TEXTURE;
    }

    @Override
    public void render(AgentB75Entity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (!entity.isInvisible() && !GlowRenderTypes.inScreen() && !com.marco.otherside.client.CinematicShader.irisShadowPass()) {
            AgentLights.draw(entity, this.model, partialTick, poseStack, buffer);
        }
        float time = entity.getTentacleTime(partialTick);
        if (time >= 0.0F) {
            renderTentacles(entity, time, partialTick, poseStack, buffer.getBuffer(TentacleRenderer.RENDER_TYPE), packedLight);
        }
    }

    @Override
    protected void scale(AgentB75Entity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public boolean shouldRender(AgentB75Entity entity, Frustum frustum, double camX, double camY, double camZ) {
        // Tentacles reach far beyond the agent's box
        return super.shouldRender(entity, frustum, camX, camY, camZ) || entity.getTentacleTargetId() >= 0 || AgentLights.reaches(entity);
    }

    /**
     * Four tentacles unfold from the back; once the grab starts the two upper ones arc over the shoulders and
     * lash out to the target, then hold on to it while it is dragged in.
     */
    private static void renderTentacles(AgentB75Entity entity, float time, float partialTick, PoseStack poseStack, VertexConsumer consumer, int light) {
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 base = forward.scale(-0.55D).add(0.0D, 2.75D, 0.0D);
        float unfold = Mth.clamp(time / AgentB75Entity.TENTACLE_UNFOLD, 0.0F, 1.0F);
        unfold = 1.0F - (1.0F - unfold) * (1.0F - unfold);

        Vec3 grabbed = null;
        float reach = 0.0F;
        if (entity.level().getEntity(entity.getTentacleTargetId()) instanceof net.minecraft.world.entity.LivingEntity target) {
            grabbed = target.getPosition(partialTick).add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(entity.getPosition(partialTick));
            reach = Mth.clamp((time - AgentB75Entity.TENTACLE_UNFOLD) / AgentB75Entity.TENTACLE_REACH, 0.0F, 1.0F);
            reach = 1.0F - (1.0F - reach) * (1.0F - reach) * (1.0F - reach);
        }
        for (int k = 0; k < 4; k++) {
            double side = k % 2 == 0 ? 1.0D : -1.0D;
            boolean upper = k < 2;
            Vec3 root = base.add(left.scale(0.35D * side)).add(0.0D, upper ? 0.25D : -0.25D, 0.0D);
            Vec3 out = forward.scale(-1.0D).add(left.scale(0.9D * side)).add(up.scale(upper ? 0.8D : -0.3D)).normalize();
            float sway = time + k * 9.0F;
            Vec3 tip = root.add(out.scale(2.6D * unfold)).add(0.0D, Math.sin(sway * 0.2F) * 0.25D, 0.0D);
            Vec3 control = root.add(forward.scale(-0.9D * unfold)).add(0.0D, 0.6D * unfold, 0.0D);
            float wiggle = 0.25F;
            if (upper && grabbed != null && reach > 0.0F) {
                Vec3 hold = grabbed.add(left.scale(0.15D * side));
                tip = tip.lerp(hold, reach);
                control = control.lerp(root.add(0.0D, 2.2D, 0.0D).add(hold.subtract(root).scale(0.4D)), reach);
                wiggle = 0.25F * (1.0F - reach) + 0.08F;
            }
            TentacleRenderer.draw(poseStack, consumer, root, control, tip, 0.17F, 0.06F, sway, wiggle, light);
        }
    }

    @Override
    protected float getFlipDegrees(AgentB75Entity entity) {
        return 0.0F; // the "morte" animation handles the fall
    }

    /** Visor and status lights: off while powered down, amber when awake, red in overdrive. */
    private static class GlowLayer extends RenderLayer<AgentB75Entity, AgentB75Model> {
        GlowLayer(RenderLayerParent<AgentB75Entity, AgentB75Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AgentB75Entity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isDormant()) {
                return;
            }
            boolean overload = false;
            if (entity.deathTime > 0) {
                // Dying: lights stutter while it falls, then flash red faster and faster as the core overloads
                overload = entity.deathTime >= AgentB75Entity.DEATH_OVERLOAD_TICK;
                int tick = (int) ageInTicks;
                boolean on = overload ? (tick % Math.max(1, 4 - (entity.deathTime - AgentB75Entity.DEATH_OVERLOAD_TICK) / 8) == 0)
                        : ((tick * 7919) >> 3) % 3 != 0;
                if (!on) {
                    return;
                }
            }
            var consumer = buffer.getBuffer(RenderType.eyes(entity.isEnraged() || overload ? GLOW_ENRAGED : GLOW));
            this.getParentModel().renderToBuffer(poseStack, consumer, 15728640, OverlayTexture.NO_OVERLAY);
        }
    }

    /** Hexagonal energy shield that flashes around the agent whenever it absorbs an attack. */
    private static class ShieldLayer extends RenderLayer<AgentB75Entity, AgentB75Model> {
        private final AgentB75Model shieldModel;

        ShieldLayer(RenderLayerParent<AgentB75Entity, AgentB75Model> parent, EntityModelSet models) {
            super(parent);
            this.shieldModel = new AgentB75Model(models.bakeLayer(AgentB75Model.SHIELD_LAYER_LOCATION));
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AgentB75Entity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float alpha = entity.getShieldAlpha(partialTick);
            if (alpha <= 0.0F) {
                return;
            }
            this.shieldModel.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
            this.shieldModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            float scroll = ageInTicks * 0.02F;
            var consumer = buffer.getBuffer(RenderType.energySwirl(SHIELD, scroll % 1.0F, (scroll * 0.7F) % 1.0F));
            int r = (int) (90 * alpha);
            int g = (int) (210 * alpha);
            int b = (int) (255 * alpha);
            int color = 0xFF000000 | (r << 16) | (g << 8) | b;
            this.shieldModel.renderToBuffer(poseStack, consumer, 15728640, OverlayTexture.NO_OVERLAY, color);
        }
    }
}
