package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.entity.ColossusEntity;
import com.marco.otherside.world.ColossusIsle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * 1.78.0: draws the colossus where the world's clock puts it: its island and body, the head looking slowly about (the jaw
 * dropping as it groans), the tail swaying, and each leg bent from its hip to where its foot stands or swings
 * ({@link ColossusWalk}); the climbing roots hang from the island's rim. Also its small picture in the bestiary.
 */
public final class ColossusRenderer {

    /** Where the neck, the jaw (in the head) and the tail are rooted, in the colossus's frame. */
    private static final Vec3 NECK = new Vec3(0.0D, 33.0D, 22.0D);
    private static final Vec3 JAW = new Vec3(0.0D, 0.0D, 21.0D);
    private static final Vec3 TAIL = new Vec3(0.0D, 31.0D, -35.0D);
    /** Ticks from one groan to the next, and how long one lasts. */
    public static final int GROAN_EVERY = 900;
    public static final int GROAN_FOR = 90;

    private ColossusRenderer() {
    }

    /** The time the world is drawn at: between the last tick and this one, as every body is. */
    public static double time(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0.0D : mc.level.getGameTime() - 1 + partial;
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || !ColossusIsle.here(mc.level)) {
            return;
        }
        double time = time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        Vec3 camera = event.getCamera().getPosition();
        double away = Math.hypot(frame.x() - camera.x, frame.z() - camera.z);
        if (away > ColossusSenses.FOG_END + 100.0D) {
            return; // lost in the fog
        }
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(frame.x() - camera.x, ColossusWalk.GROUND - camera.y, frame.z() - camera.z);
        // its own frame: x to the side, z forward
        pose.mulPose(Axis.YP.rotation((float) -frame.yaw()));
        Vec3[] feet = new Vec3[4];
        float[] lifted = new float[4];
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            Vec3 foot = ColossusWalk.foot(leg, time);
            feet[leg.ordinal()] = frame.toLocal(foot);
            lifted[leg.ordinal()] = (float) Mth.clamp((foot.y - ColossusWalk.GROUND) / ColossusWalk.LIFT, 0.0D, 1.0D);
        }
        draw(pose, buffers, time, feet, lifted, LightTexture.pack(0, 15));
        pose.popPose();
        buffers.endBatch(solid());
        buffers.endBatch(clear());
    }

    private static RenderType solid() {
        return RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    }

    private static RenderType clear() {
        return RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS);
    }

    /** Everything of it, in its own frame: {@code feet} where each sole is, {@code lifted} how far up each (0..1). */
    private static void draw(PoseStack pose, MultiBufferSource buffers, double time, Vec3[] feet, float[] lifted, int light) {
        ColossusModel model = ColossusModel.get();
        VertexConsumer solid = buffers.getBuffer(solid());
        emit(model.island, pose, solid, light);
        emit(model.body, pose, solid, light);
        for (ColossusIsland.Root root : ColossusIsland.ROOTS) {
            rootStrand(pose, solid, root, time, light);
        }
        float t = (float) (time % 240000.0D);
        // the head, looking slowly about; the jaw drops for a groan
        float groan = groaning(time);
        pose.pushPose();
        pose.translate(NECK.x, NECK.y, NECK.z);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.0045F) * 15.0F + Mth.sin(t * 0.013F) * 4.0F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 0.0071F) * 4.0F + Mth.sin(t * Mth.TWO_PI / (ColossusWalk.CYCLE / 4.0F)) * 1.3F
                - groan * 9.0F));
        emit(model.head, pose, solid, light);
        pose.translate(JAW.x, JAW.y, JAW.z);
        pose.mulPose(Axis.XP.rotationDegrees(2.0F + Mth.sin(t * 0.045F) * 1.5F + groan * 20.0F));
        emit(model.jaw, pose, solid, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(TAIL.x, TAIL.y, TAIL.z);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.017F) * 10.0F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 0.029F) * 3.0F));
        emit(model.tail, pose, solid, light);
        pose.popPose();
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            int i = leg.ordinal();
            Vec3 hip = leg.hip();
            Vec3 ankle = feet[i].add(0.0D, ColossusModel.ANKLE, 0.0D);
            Vec3 knee = ColossusWalk.knee(hip, ankle, ColossusModel.THIGH, ColossusModel.SHIN,
                    new Vec3(leg.side * 0.75D, 0.0D, leg.fore * 0.65D));
            bone(pose, solid, model.thighs.get(i), hip, knee, ColossusModel.THIGH, light);
            bone(pose, solid, model.shins.get(i), knee, ankle, ColossusModel.SHIN, light);
            pose.pushPose();
            pose.translate(feet[i].x, feet[i].y, feet[i].z);
            // the toes trail as the foot lifts
            pose.mulPose(Axis.XP.rotationDegrees(lifted[i] * 18.0F));
            emit(model.feet.get(i), pose, solid, light);
            pose.popPose();
        }
        emit(model.water, pose, buffers.getBuffer(clear()), light);
    }

    /** How far the jaw is dropped in a groan (0..1). */
    public static float groaning(double time) {
        double in = time % GROAN_EVERY;
        return in < GROAN_FOR ? Mth.sin((float) (in / GROAN_FOR) * Mth.PI) : 0.0F;
    }

    private static void bone(PoseStack pose, VertexConsumer vc, List<ColossusModel.Quad> quads, Vec3 from, Vec3 to, float length,
                             int light) {
        Vector3f along = to.subtract(from).toVector3f();
        float stretch = along.length() / length;
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, -1.0F, 0.0F), along.normalize()));
        // (a step too far for the bones stretches them a little rather than leaving the foot behind)
        pose.scale(1.0F, Mth.clamp(stretch, 0.85F, 1.2F), 1.0F);
        emit(quads, pose, vc, light);
        pose.popPose();
    }

    /** A climbing root: a thick twisted strand of wood from the rim almost to the ground, leaves here and there. */
    private static void rootStrand(PoseStack pose, VertexConsumer vc, ColossusIsland.Root root, double time, int light) {
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        var wood = atlas.apply(ResourceLocation.withDefaultNamespace("block/mangrove_roots_side"));
        var core = atlas.apply(ResourceLocation.withDefaultNamespace("block/mangrove_log"));
        var leaf = atlas.apply(ResourceLocation.withDefaultNamespace("block/azalea_leaves"));
        PoseStack.Pose p = pose.last();
        float bottom = 0.5F;
        float top = (float) root.top() + 0.6F;
        for (float y = bottom; y < top; y += 1.0F) {
            float y1 = Math.min(top, y + 1.0F);
            float sway = Mth.sin(y * 0.7F + (float) root.v()) * 0.18F;
            float sway1 = Mth.sin(y1 * 0.7F + (float) root.v()) * 0.18F;
            float u = (float) root.u();
            float v = (float) root.v();
            // a solid core, and open roots crossed about it, so it shows from every side
            float w = 0.28F;
            float[][] corners = {{-w, -w}, {w, -w}, {w, w}, {-w, w}};
            for (int side = 0; side < 4; side++) {
                float[] a = corners[side];
                float[] b = corners[(side + 1) % 4];
                int color = side % 2 == 0 ? 0xFFD8C0A0 : 0xFFB89C80;
                vertex(vc, p, u + a[0] + sway1, y1, v + a[1], core.getU0(), core.getV0(), color, light);
                vertex(vc, p, u + a[0] + sway, y, v + a[1], core.getU0(), core.getV1(), color, light);
                vertex(vc, p, u + b[0] + sway, y, v + b[1], core.getU(0.6F), core.getV1(), color, light);
                vertex(vc, p, u + b[0] + sway1, y1, v + b[1], core.getU(0.6F), core.getV0(), color, light);
            }
            for (float[] axis : new float[][]{{0.75F, 0.0F}, {0.0F, 0.75F}, {0.55F, 0.55F}, {0.55F, -0.55F}}) {
                float dx = axis[0];
                float dz = axis[1];
                vertex(vc, p, u - dx + sway1, y1, v - dz, wood.getU0(), wood.getV0(), 0xFFC8AC8C, light);
                vertex(vc, p, u - dx + sway, y, v - dz, wood.getU0(), wood.getV1(), 0xFFC8AC8C, light);
                vertex(vc, p, u + dx + sway, y, v + dz, wood.getU1(), wood.getV1(), 0xFFC8AC8C, light);
                vertex(vc, p, u + dx + sway1, y1, v + dz, wood.getU1(), wood.getV0(), 0xFFC8AC8C, light);
            }
            if (Mth.floor(y) % 5 == 3) {
                float s = 0.9F;
                vertex(vc, p, u - s + sway, y + 0.9F, v - s, leaf.getU0(), leaf.getV0(), 0xFF8CA070, light);
                vertex(vc, p, u - s + sway, y - 0.3F, v + s, leaf.getU0(), leaf.getV1(), 0xFF8CA070, light);
                vertex(vc, p, u + s + sway, y - 0.3F, v + s, leaf.getU1(), leaf.getV1(), 0xFF8CA070, light);
                vertex(vc, p, u + s + sway, y + 0.9F, v - s, leaf.getU1(), leaf.getV0(), 0xFF8CA070, light);
            }
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v, int color, int light) {
        vc.addVertex(p, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(p, 0.0F, 1.0F, 0.0F);
    }

    private static void emit(List<ColossusModel.Quad> quads, PoseStack pose, VertexConsumer vc, int light) {
        PoseStack.Pose p = pose.last();
        for (ColossusModel.Quad q : quads) {
            float[] c = q.corners();
            int lit = q.glow() ? LightTexture.FULL_BRIGHT : light;
            for (int i = 0; i < 20; i += 5) {
                vc.addVertex(p, c[i], c[i + 1], c[i + 2]).setColor(q.color()).setUv(c[i + 3], c[i + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(p, q.nx(), q.ny(), q.nz());
            }
        }
    }

    /** Its picture in the bestiary: the whole of it, small, treading on the spot. */
    public static class Picture extends EntityRenderer<ColossusEntity> {

        public Picture(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ColossusEntity entity, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            double time = time(partial);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
            float s = 3.4F / (ColossusIsland.SHELF + 36.0F);
            pose.scale(s, s, s);
            pose.translate(0.0F, 0.0F, -6.0F);
            Vec3[] feet = new Vec3[4];
            float[] lifted = new float[4];
            for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
                double in = (time / 80.0D - leg.phase) % 1.0D;
                in = in < 0.0D ? in + 1.0D : in;
                lifted[leg.ordinal()] = in < 0.22D ? Mth.sin((float) (in / 0.22D) * Mth.PI) : 0.0F;
                feet[leg.ordinal()] = leg.rest().add(0.0D, lifted[leg.ordinal()] * 6.0D, 0.0D);
            }
            draw(pose, buffers, time, feet, lifted, light);
            pose.popPose();
            super.render(entity, entityYaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(ColossusEntity entity) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
