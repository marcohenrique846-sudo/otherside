package com.marco.otherside.client.combat;

import com.marco.otherside.combat.CombatPayloads;
import com.marco.otherside.combat.Move;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The combat mode's blows felt as well as seen, in the manner of Epic Fight: a blow that lands freezes both bodies for an
 * instant (the hit-stop, {@link CombatAnimator#hitStop}), leaves a bright slash mark across the one hit (a star for a
 * thrust, a burst for a punch), throws sparks, and shakes the screen of the one striking and, harder, of the one struck;
 * a smash into the ground sends a ring rolling out over it. The glowing things are drawn added onto the scene
 * ({@link #GLOW}, also the blades' trails).
 */
public final class CombatFx {

    /** Additive glow, both faces, no depth written: the trails, the slash marks, the rings. */
    public static final RenderType GLOW = RenderType.create("otherside_combat_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            4096, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));

    /** A mark left by a blow: where, when (client ticks), how big, what kind, its colour, its tilt across the view. */
    private record Mark(Vec3 at, float born, float size, int kind, int color, float tilt) {
    }

    private static final List<Mark> MARKS = new ArrayList<>();
    private static float ticks;
    /** The screen shaking now (degrees, dying away). */
    private static float shake;

    private CombatFx() {
    }

    /** A blow landed (told by the server). */
    static void onImpact(CombatPayloads.Impact impact) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Move move = Move.byIndex(impact.move());
        boolean special = CombatAnimator.isSpecial(move);
        Vec3 at = new Vec3(impact.x(), impact.y(), impact.z());
        RandomSource random = mc.level.random;
        int me = mc.player.getId();
        Entity attacker = mc.level.getEntity(impact.attacker());
        if (impact.kind() == CombatPayloads.Impact.GROUND) {
            MARKS.add(new Mark(at, ticks, impact.power(), CombatPayloads.Impact.GROUND, special ? 0xFFB050 : 0xFFE6C8, 0.0F));
            double d = mc.player.position().distanceTo(at);
            kick((float) Mth.clamp(1.0D - d / (impact.power() * 3.0D), 0.0D, 1.0D) * (special ? 3.2F : 2.0F));
            return;
        }
        float power = impact.power();
        // the hit-stop: heavier blows hold longer
        float stop = power >= 1.8F ? 3.0F : power >= 1.3F ? 2.5F : 1.7F;
        CombatAnimator.hitStop(impact.attacker(), stop);
        CombatAnimator.hitStop(impact.target(), stop);
        boolean hostile = attacker != null && !(attacker instanceof net.minecraft.world.entity.player.Player);
        int color = special ? 0xFFB040 : hostile ? 0xFF6A50 : 0xFFFFFF;
        float tilt = move.anim == Move.Anim.SLASH || move.anim == Move.Anim.SMASH ? (move.angle - 90.0F) * 0.6F + (random.nextFloat() - 0.5F) * 20.0F
                : random.nextFloat() * 180.0F;
        MARKS.add(new Mark(at, ticks, 0.7F + Math.min(1.2F, power * 0.35F), impact.kind(), color, tilt));
        // sparks: white for a blade, dust for a fist
        int n = 6 + Math.round(power * 4.0F);
        Vector3f rgb = new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        DustParticleOptions dust = new DustParticleOptions(rgb, 0.6F);
        for (int i = 0; i < n; i++) {
            double vx = (random.nextDouble() - 0.5D) * 0.6D;
            double vy = random.nextDouble() * 0.35D;
            double vz = (random.nextDouble() - 0.5D) * 0.6D;
            if (impact.kind() == CombatPayloads.Impact.BLUNT) {
                mc.level.addParticle(ParticleTypes.POOF, at.x, at.y, at.z, vx * 0.3D, vy * 0.3D, vz * 0.3D);
            } else {
                mc.level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, vx * 1.6D, vy * 1.6D, vz * 1.6D);
            }
            mc.level.addParticle(dust, at.x, at.y, at.z, vx, vy, vz);
        }
        if (special) {
            for (int i = 0; i < 6; i++) {
                mc.level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, (random.nextDouble() - 0.5D) * 0.2D, random.nextDouble() * 0.15D,
                        (random.nextDouble() - 0.5D) * 0.2D);
            }
        }
        if (impact.target() == me) {
            kick(1.2F + power * 1.2F);
        } else if (impact.attacker() == me) {
            kick(0.35F + power * 0.45F);
        }
    }

    /** Two blows met at ({@code x}, {@code y}, {@code z}): a big gold star where the blades crossed. */
    static void clash(double x, double y, double z) {
        Vec3 at = new Vec3(x, y, z);
        MARKS.add(new Mark(at, ticks, 1.8F, CombatPayloads.Impact.PIERCE, 0xFFE9A0, 45.0F));
        MARKS.add(new Mark(at, ticks, 1.2F, CombatPayloads.Impact.PIERCE, 0xFFFFFF, 0.0F));
    }

    /** The screen shaken by {@code amount} (degrees). */
    static void kick(float amount) {
        shake = Math.max(shake, amount);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            MARKS.clear();
            shake = 0.0F;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        shake *= 0.72F;
        if (shake < 0.02F) {
            shake = 0.0F;
        }
        MARKS.removeIf(m -> ticks - m.born > (m.kind == CombatPayloads.Impact.GROUND ? 12.0F : 7.0F));
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake <= 0.0F) {
            return;
        }
        float time = ticks + (float) event.getPartialTick();
        event.setPitch(event.getPitch() + Mth.sin(time * 3.7F) * shake);
        event.setYaw(event.getYaw() + Mth.cos(time * 3.1F) * shake * 0.7F);
        event.setRoll(event.getRoll() + Mth.sin(time * 4.3F + 1.0F) * shake * 0.8F);
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MARKS.isEmpty() || mc.level == null) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(GLOW);
        float now = ticks + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Mark m : MARKS) {
            float age = now - m.born;
            pose.pushPose();
            pose.translate(m.at.x - eye.x, m.at.y - eye.y, m.at.z - eye.z);
            if (m.kind == CombatPayloads.Impact.GROUND) {
                ring(pose, vc, m, age);
            } else {
                pose.mulPose(camera.rotation());
                mark(pose, vc, m, age);
            }
            pose.popPose();
        }
        buffers.endBatch(GLOW);
    }

    /** The slash mark (a long thin blade of light crossing the body, opening fast and thinning out), with a flash in its middle. */
    private static void mark(PoseStack pose, VertexConsumer vc, Mark m, float age) {
        float life = Mth.clamp(age / 7.0F, 0.0F, 1.0F);
        float open = 1.0F - (1.0F - Math.min(1.0F, age / 1.5F)) * (1.0F - Math.min(1.0F, age / 1.5F));
        float fade = 1.0F - life;
        int r = m.color >> 16 & 255;
        int g = m.color >> 8 & 255;
        int b = m.color & 255;
        Matrix4f mat;
        // the flash: a soft square burst, quickly gone
        float flash = Math.max(0.0F, 1.0F - age / 3.0F);
        if (flash > 0.0F) {
            float f = m.size * (0.35F + 0.4F * (1.0F - flash));
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F + m.tilt));
            mat = pose.last().pose();
            quad(vc, mat, -f, -f, f, f, r, g, b, Math.round(flash * 150), 0);
            pose.popPose();
        }
        int strokes = m.kind == CombatPayloads.Impact.PIERCE ? 4 : m.kind == CombatPayloads.Impact.BLUNT ? 6 : 1;
        for (int i = 0; i < strokes; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(m.tilt + i * 180.0F / strokes));
            mat = pose.last().pose();
            float len = m.size * (m.kind == CombatPayloads.Impact.CUT ? 1.6F : 0.75F) * open;
            float thick = m.size * (m.kind == CombatPayloads.Impact.CUT ? 0.09F : 0.06F) * (1.0F - life * 0.8F);
            int a = Math.round(fade * 235);
            // a diamond: bright along its middle, sharp at the ends
            vc.addVertex(mat, -len, 0.0F, 0.0F).setColor(r, g, b, 0);
            vc.addVertex(mat, 0.0F, thick, 0.0F).setColor(r, g, b, a);
            vc.addVertex(mat, len, 0.0F, 0.0F).setColor(r, g, b, 0);
            vc.addVertex(mat, 0.0F, -thick, 0.0F).setColor(r, g, b, a);
            pose.popPose();
        }
    }

    /** The ring of a smash rolling out over the ground. */
    private static void ring(PoseStack pose, VertexConsumer vc, Mark m, float age) {
        float life = Mth.clamp(age / 12.0F, 0.0F, 1.0F);
        float radius = m.size * (1.0F - (1.0F - life) * (1.0F - life) * (1.0F - life));
        float width = 0.25F + 0.5F * (1.0F - life);
        int a = Math.round((1.0F - life) * 200);
        int r = m.color >> 16 & 255;
        int g = m.color >> 8 & 255;
        int b = m.color & 255;
        Matrix4f mat = pose.last().pose();
        int seg = 40;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg;
            float a1 = (i + 1) * Mth.TWO_PI / seg;
            float in = Math.max(0.0F, radius - width);
            vc.addVertex(mat, Mth.cos(a0) * in, 0.0F, Mth.sin(a0) * in).setColor(r, g, b, 0);
            vc.addVertex(mat, Mth.cos(a0) * radius, 0.0F, Mth.sin(a0) * radius).setColor(r, g, b, a);
            vc.addVertex(mat, Mth.cos(a1) * radius, 0.0F, Mth.sin(a1) * radius).setColor(r, g, b, a);
            vc.addVertex(mat, Mth.cos(a1) * in, 0.0F, Mth.sin(a1) * in).setColor(r, g, b, 0);
            // a faint wall of dust standing up on its edge
            vc.addVertex(mat, Mth.cos(a0) * radius, 0.0F, Mth.sin(a0) * radius).setColor(r, g, b, a / 2);
            vc.addVertex(mat, Mth.cos(a0) * radius, width * 0.8F, Mth.sin(a0) * radius).setColor(r, g, b, 0);
            vc.addVertex(mat, Mth.cos(a1) * radius, width * 0.8F, Mth.sin(a1) * radius).setColor(r, g, b, 0);
            vc.addVertex(mat, Mth.cos(a1) * radius, 0.0F, Mth.sin(a1) * radius).setColor(r, g, b, a / 2);
        }
    }

    /** A flat quad in the xy plane, one colour (alpha {@code a} in the middle when {@code soft} is 0). */
    private static void quad(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1, int r, int g, int b, int a, int soft) {
        // drawn as four triangles fanned from the middle (as quads with a doubled corner): bright centre, dark rim
        float cx = (x0 + x1) / 2.0F;
        float cy = (y0 + y1) / 2.0F;
        float[][] corners = {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}};
        for (int i = 0; i < 4; i++) {
            float[] p = corners[i];
            float[] q = corners[(i + 1) % 4];
            vc.addVertex(mat, cx, cy, 0.0F).setColor(r, g, b, a);
            vc.addVertex(mat, p[0], p[1], 0.0F).setColor(r, g, b, soft);
            vc.addVertex(mat, q[0], q[1], 0.0F).setColor(r, g, b, soft);
            vc.addVertex(mat, cx, cy, 0.0F).setColor(r, g, b, a);
        }
    }
}
