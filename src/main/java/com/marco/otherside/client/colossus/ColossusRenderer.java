package com.marco.otherside.client.colossus;

import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.entity.ColossusEntity;
import com.marco.otherside.world.ColossusIsle;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3d;

import java.util.List;

/**
 * 1.78.0: draws the colossus where the world's clock puts it ({@link ColossusParts}). 1.79.0: from meshes kept on the
 * graphics card ({@link ColossusMesh}), its shadow cast on the ground ({@link ColossusShadow}), the blocks set down on it
 * ({@link ColossusBuilding}) and its effects ({@link ColossusEffects}). Also its small picture in the bestiary.
 */
public final class ColossusRenderer {

    /** Farther than this from its middle it is not drawn (it is long lost in the mist). */
    private static final double SEEN = 1000.0D;
    /** Where the haze on it begins and is thickest (blocks from the eye), and how thick it gets. */
    private static final float HAZE_FROM = 170.0F;
    private static final float HAZE_TO = 700.0F;
    private static final float HAZE = 0.86F;

    private ColossusRenderer() {
    }

    /** The time the world is drawn at: between the last tick and this one, as every body is. */
    public static double time(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0.0D : mc.level.getGameTime() - 1 + partial;
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        boolean solid = event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        boolean clear = event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES;
        if (!solid && !clear || mc.level == null || !ColossusIsle.here(mc.level)) {
            return;
        }
        double time = time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        Vec3 camera = event.getCamera().getPosition();
        if (Math.hypot(frame.x() - camera.x, frame.z() - camera.z) > SEEN) {
            return;
        }
        if (solid) {
            ColossusMesh.prepare();
            meshes(event, ColossusParts.posed(time), time);
            ColossusBuilding.render(event, frame);
            ColossusEffects.renderSolid(event, frame, time);
        } else {
            ColossusShadow.render(event, frame, time);
            ColossusEffects.renderClear(event, frame, time);
        }
    }

    private static RenderType type(int layer) {
        return layer == ColossusMesh.SOLID ? RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS)
                : layer == ColossusMesh.PLANTS ? RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS)
                : RenderType.eyes(InventoryMenu.BLOCK_ATLAS);
    }

    private static void meshes(RenderLevelStageEvent event, List<ColossusParts.Posed> parts, double time) {
        Vec3 camera = event.getCamera().getPosition();
        boolean pack = CinematicShader.irisShaders();
        boolean fluid = event.getCamera().getFluidInCamera() != FogType.NONE;
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        float[] fog = RenderSystem.getShaderFogColor().clone();
        // the runes breathe, slowly
        float pulse = 0.62F + 0.38F * Mth.sin((float) (time % 100000.0D) * 0.045F);
        for (int layer = 0; layer < ColossusMesh.LAYERS; layer++) {
            RenderType type = type(layer);
            type.setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            for (ColossusParts.Posed part : parts) {
                List<ColossusMesh.Sector> sectors = ColossusMesh.sectors(part.shape());
                if (sectors.isEmpty()) {
                    continue;
                }
                Matrix4d beside = new Matrix4d().translation(-camera.x, -camera.y, -camera.z).mul(part.world());
                Matrix4f view = new Matrix4f(event.getModelViewMatrix()).mul(new Matrix4f().set(beside.get(new float[16])));
                for (ColossusMesh.Sector sector : sectors) {
                    VertexBuffer buffer = sector.buffers[layer];
                    if (buffer == null) {
                        continue;
                    }
                    Vector3d middle = part.world().transformPosition(new Vector3d(sector.x, sector.y, sector.z));
                    double r = sector.reach * 1.8D;
                    if (!event.getFrustum().isVisible(new AABB(middle.x - r, middle.y - r, middle.z - r, middle.x + r, middle.y + r,
                            middle.z + r))) {
                        continue;
                    }
                    float haze = Mth.clamp((float) (middle.distance(camera.x, camera.y, camera.z) - HAZE_FROM) / (HAZE_TO - HAZE_FROM),
                            0.0F, 1.0F) * HAZE;
                    if (layer == ColossusMesh.GLOW) {
                        // what shines is not washed out by the mist, only dimmed by it
                        RenderSystem.setShaderFogStart(1.0E6F);
                        RenderSystem.setShaderFogEnd(2.0E6F);
                        float bright = (pulse * 0.4F + 0.6F) * (1.0F - haze * 0.55F);
                        RenderSystem.setShaderColor(bright, bright, bright, 1.0F);
                    } else if (fluid) {
                        RenderSystem.setShaderFogStart(start);
                        RenderSystem.setShaderFogEnd(end);
                    } else if (pack) {
                        // a shader pack works the fog out for itself, from where each corner is
                        RenderSystem.setShaderFogStart(HAZE_FROM);
                        RenderSystem.setShaderFogEnd(HAZE_TO + 100.0F);
                    } else {
                        // the game's own shader measures it from the mesh's own middle: one haze for the whole sector
                        RenderSystem.setShaderFogStart(-2.0F);
                        RenderSystem.setShaderFogEnd(-1.0F);
                        RenderSystem.setShaderFogColor(fog[0], fog[1], fog[2], haze);
                    }
                    buffer.bind();
                    buffer.drawWithShader(view, event.getProjectionMatrix(), shader);
                }
            }
            VertexBuffer.unbind();
            type.clearRenderState();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
        RenderSystem.setShaderFogColor(fog[0], fog[1], fog[2], fog[3]);
    }

    /** The pose of the colossus's own frame, for what is drawn the ordinary way. */
    static void frame(PoseStack pose, ColossusWalk.Frame frame, Vec3 camera) {
        pose.translate(frame.x() - camera.x, ColossusWalk.GROUND - camera.y, frame.z() - camera.z);
        // its own frame: x to the side, z forward
        pose.mulPose(Axis.YP.rotation((float) -frame.yaw()));
    }

    /** Its picture in the bestiary: the whole of it, small and coarse ({@link ColossusPicture}), walking on the spot. */
    public static class Picture extends EntityRenderer<ColossusEntity> {

        public Picture(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ColossusEntity entity, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
            float s = 9.6F / 410.0F;
            pose.scale(s, s, s);
            pose.translate(0.0F, 0.0F, 15.0F);
            ColossusPicture.draw(pose, buffers, time(partial) * 4.0D, light);
            pose.popPose();
            super.render(entity, entityYaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(ColossusEntity entity) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
