package com.marco.otherside.client.cyber;

import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.SurgeryTableBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/**
 * The Surgery Table's chair (1.104.0), what stands still and the two arms at its shoulders. At rest
 * they hang as on the sheet, swaying a little, the claws opening and closing now and then; with somebody on the chair they
 * rise and wait over their shoulders; operating, they go from place to place on the body in quick moves that overshoot and
 * settle. Over that the lights: the cyan of the joints and the red of the vents at the back.
 */
public class SurgeryTableRenderer implements BlockEntityRenderer<SurgeryTableBlock.SurgeryTableBlockEntity> {

    private static final String[] STILL = {"base", "seat", "back"};
    /** How long the arms work after an implant went in or came out, in ticks. */
    private static final int WORK = 34;

    /** What is kept of a chair between frames. */
    private static final class Arms {
        final ChairMesh.Arm[] both = {new ChairMesh.Arm(-1), new ChairMesh.Arm(1)};
        final Vector3f[] at = {new Vector3f(both[0].claws), new Vector3f(both[1].claws)};
        final Vector3f[] speed = {new Vector3f(), new Vector3f()};
        float awake;
        float busy;
        long frame;
    }

    public SurgeryTableRenderer(BlockEntityRendererProvider.Context context) {
        ChairMesh.forget();
    }

    @Override
    public void render(SurgeryTableBlock.SurgeryTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (!(table.arms instanceof Arms)) {
            table.arms = new Arms();
        }
        Arms arms = (Arms) table.arms;
        float t = mc.level.getGameTime() + partialTick + (table.getBlockPos().asLong() % 97L);
        this.move(table, arms, mc.level.getGameTime(), t);

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        // the facing is the side of its back; the model's front is +z
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - table.getBlockState().getValue(SurgeryTableBlock.FACING).toYRot()));
        pose.scale(ChairMesh.PX, ChairMesh.PX, ChairMesh.PX);
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutout(ChairMesh.TEXTURE));
        for (String part : STILL) {
            ChairMesh.draw(pose, solid, part, false, light, -1);
            ChairMesh.draw(pose, solid, part, true, light, -1);
        }
        for (ChairMesh.Arm arm : arms.both) {
            arm.draw(pose, solid, false, light, -1);
            arm.draw(pose, solid, true, light, -1);
        }
        if (!CinematicShader.irisShadowPass()) {
            VertexConsumer shine = buffers.getBuffer(RenderType.eyes(ChairMesh.TEXTURE));
            float breath = 0.5F + 0.12F * Mth.sin(t * 0.09F) + 0.35F * arms.awake;
            float flicker = arms.busy * 0.25F * Mth.sin(t * 1.9F);
            int a = Mth.clamp((int) ((breath + flicker) * 255.0F), 0, 255);
            int lit = 0xFF000000 | a << 16 | a << 8 | a; // (added to what is behind, so darker is weaker)
            for (String part : STILL) {
                ChairMesh.draw(pose, shine, part, true, light, lit);
            }
            for (ChairMesh.Arm arm : arms.both) {
                arm.draw(pose, shine, true, light, lit);
            }
        }
        pose.popPose();
    }

    private void move(SurgeryTableBlock.SurgeryTableBlockEntity table, Arms arms, long time, float t) {
        long now = Util.getMillis();
        float dt = arms.frame == 0L ? 0.0F : Math.min(0.1F, (now - arms.frame) / 1000.0F);
        arms.frame = now;
        boolean mine = SurgeryScreen.operatingAt(table.getBlockPos());
        boolean working = time - table.operatedAt < WORK;
        boolean seated = mine || working || time - table.seatedAt < 10L;
        arms.awake += ((seated ? 1.0F : 0.0F) - arms.awake) * (1.0F - (float) Math.exp(-3.5F * dt));
        arms.busy += ((working ? 1.0F : 0.0F) - arms.busy) * (1.0F - (float) Math.exp(-9.0F * dt));
        for (int i = 0; i < 2; i++) {
            ChairMesh.Arm arm = arms.both[i];
            int side = arm.side;
            float phase = side * 1.7F;
            arm.rest();
            Vector3f to = new Vector3f(arm.claws).add(Mth.sin(t * 0.035F + phase) * 1.1F, Mth.sin(t * 0.05F + phase * 2.0F) * 0.7F, Mth.sin(t * 0.028F + phase) * 1.3F);
            // now and then it tries its claws
            float cycle = Mth.positiveModulo(t + side * 61.0F, 170.0F);
            float snap = cycle < 24.0F ? Mth.sin(cycle / 24.0F * Mth.TWO_PI * 2.0F) * Mth.sin(cycle / 24.0F * Mth.PI) : 0.0F;
            arm.open += 1.5F + snap * 10.0F;
            arm.twist = 18.0F * arms.awake * side * Mth.sin(t * 0.04F + phase);
            if (seated) {
                to.set(side * (11.5F + Mth.sin(t * 0.06F + phase)), 31.0F + Mth.sin(t * 0.045F + phase) * 1.2F, 9.0F + Mth.sin(t * 0.038F - phase));
            }
            if (working) {
                // from place to place on the part of the body, a new one every few ticks
                int n = (int) (time - table.operatedAt) / 6;
                Vector3f spot = body(table.part, side);
                float a = Mth.sin(n * 12.99F + side * 4.1F) * 43758.5F;
                float b = Mth.sin(n * 78.23F + side * 9.7F) * 24634.6F;
                to.set(spot).add((Mth.frac(a) - 0.5F) * 5.0F, (Mth.frac(b) - 0.5F) * 4.0F, n % 2 == 0 ? 1.0F : 6.5F);
                arm.open = 2.0F + 14.0F * (n % 2);
                arm.twist = (Mth.frac(a + b) - 0.5F) * 110.0F;
            }
            arm.bend.lerp(new Vector3f(side, 0.55F, 0.25F), Mth.clamp(arms.awake, 0.0F, 1.0F));
            spring(arms.at[i], arms.speed[i], to, working ? 260.0F : 46.0F, working ? 20.0F : 10.0F, dt);
            arm.claws.set(arms.at[i]);
            arm.reach();
        }
    }

    private static void spring(Vector3f at, Vector3f speed, Vector3f to, float strength, float damping, float dt) {
        int steps = Math.max(1, Mth.ceil(dt * 120.0F));
        float h = dt / steps;
        for (int i = 0; i < steps; i++) {
            speed.add((to.x - at.x) * strength * h - speed.x * damping * h, (to.y - at.y) * strength * h - speed.y * damping * h,
                    (to.z - at.z) * strength * h - speed.z * damping * h);
            at.add(speed.x * h, speed.y * h, speed.z * h);
        }
    }

    /** Where a part of the body of one on the chair is (the sheet's pixels), for the arm at {@code side}. */
    private static Vector3f body(Implant.Part part, int side) {
        return switch (part) {
            case EYES -> new Vector3f(side * 2.5F, 41.0F, 5.5F);
            case NERVES -> new Vector3f(side * 1.5F, 36.0F, 4.5F);
            case CHEST -> new Vector3f(side * 1.5F, 32.0F, 4.0F);
            case TORSO -> new Vector3f(side * 3.0F, 27.0F, 4.0F);
            case ARMS -> new Vector3f(side * 8.0F, 27.5F, 7.0F);
            case LEGS -> new Vector3f(side * 3.5F, 24.5F, 13.0F);
        };
    }

    @Override
    public int getViewDistance() {
        return 128; // all of the chair is drawn here, not only its arms
    }

    @Override
    public AABB getRenderBoundingBox(SurgeryTableBlock.SurgeryTableBlockEntity table) {
        return new AABB(table.getBlockPos()).inflate(1.5D, 1.0D, 1.5D).expandTowards(0.0D, 1.5D, 0.0D);
    }
}
