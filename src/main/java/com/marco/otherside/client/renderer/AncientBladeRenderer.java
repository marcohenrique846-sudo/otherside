package com.marco.otherside.client.renderer;

import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.model.AncientBladeModel;
import com.marco.otherside.entity.AncientBladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The Ancient Blade: the metal of its mesh, then the crystal, its light and the trail it leaves ({@link BladeLights}). */
public class AncientBladeRenderer extends MobRenderer<AncientBladeEntity, AncientBladeModel> {

    private static final float SCALE = 1.5F;

    public AncientBladeRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientBladeModel(context.bakeLayer(AncientBladeModel.LAYER_LOCATION)), 0.6F);
        this.addLayer(new LightLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AncientBladeEntity entity) {
        return entity.isEnraged() ? BladeLights.TEXTURE_ENRAGED : BladeLights.TEXTURE;
    }

    @Override
    protected void scale(AncientBladeEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected float getFlipDegrees(AncientBladeEntity entity) {
        return 0.0F; // Shatters in place instead of tipping over
    }

    /** The crystal and every light; in phase 2 they burn. */
    private static class LightLayer extends RenderLayer<AncientBladeEntity, AncientBladeModel> {
        private static final int STEPS = 14;
        private static final float STEP = 0.35F;

        LightLayer(RenderLayerParent<AncientBladeEntity, AncientBladeModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AncientBladeEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            AncientBladeModel model = this.getParentModel();
            boolean enraged = entity.isEnraged();
            float power = AncientBladeModel.memory(entity).power;
            float pulse = 0.5F + 0.5F * Mth.sin(ageInTicks * (enraged ? 0.28F : 0.12F));
            float shine = 0.34F + 0.1F * pulse + 0.5F * power;
            if (entity.deathTime > 0) {
                // it breaks: its light beats faster until nothing else is seen
                float end = entity.deathTime / (float) AncientBladeEntity.DEATH_DURATION;
                shine = 0.6F + 0.4F * Mth.sin(ageInTicks * (0.5F + 2.0F * end)) + end;
            }
            pose.pushPose();
            model.blade().translateAndRotate(pose);
            BladeLights.glass(pose, buffer, enraged, model.roll(), shine, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
            BladeLights.around(pose, buffer, ageInTicks, power, enraged, 3);
            pose.popPose();
            if (!CinematicShader.irisShadowPass() && !GlowRenderTypes.inScreen()) {
                this.trail(pose, buffer, entity, partialTick, ageInTicks, headPitch * Mth.DEG_TO_RAD, enraged);
            }
        }

        private void trail(PoseStack pose, MultiBufferSource buffer, AncientBladeEntity entity, float partialTick, float ageInTicks, float pitch, boolean enraged) {
            float age = entity.getStateAge(ageInTicks);
            float strength = switch (entity.getAttackState()) {
                case AncientBladeEntity.STATE_SLASH, AncientBladeEntity.STATE_LUNGING, AncientBladeEntity.STATE_WAVES, AncientBladeEntity.STATE_PLUNGE -> 1.0F;
                case AncientBladeEntity.STATE_SPIN -> 0.85F * Mth.clamp(age / 8.0F, 0.0F, 1.0F);
                default -> 0.0F;
            };
            int steps = Math.min(STEPS, (int) (age / STEP));
            if (strength <= 0.0F || entity.deathTime > 0 || steps < 2) {
                return;
            }
            Vec3 move = entity.position().subtract(entity.xo, entity.yo, entity.zo);
            Vector3f[][] edges = new Vector3f[steps][];
            for (int i = 0; i < steps; i++) {
                float ago = i * STEP;
                float[] p = AncientBladeModel.aim(entity, age - ago, ageInTicks - ago, pitch);
                Matrix4f m = new Matrix4f(pose.last().pose()).translate(p[AncientBladeModel.X] / 16.0F, p[AncientBladeModel.Y] / 16.0F, p[AncientBladeModel.Z] / 16.0F)
                        .rotateZYX(p[AncientBladeModel.ZROT], p[AncientBladeModel.YROT], p[AncientBladeModel.XROT]);
                Vector3f back = move.toVector3f().mul(-ago);
                // (in a part's space: sixteenths, y down)
                Vector3f tip = m.transformPosition(0.0F, 23.0F / 16.0F, 0.0F, new Vector3f()).add(back);
                Vector3f up = m.transformPosition(0.0F, -4.0F / 16.0F, 0.0F, new Vector3f()).add(back);
                edges[i] = new Vector3f[]{tip, up};
            }
            BladeLights.trail(buffer, edges, enraged, strength);
        }
    }
}
