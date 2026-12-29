package com.marco.otherside.client.renderer;

import com.marco.otherside.client.model.AgentB75Model;
import com.marco.otherside.entity.AgentB75Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 1.100.0: what the Agent B-75's blows look like, all of light drawn where the blow is: the laser of its palm, the sheet of light
 * from its eyes, the waves of its fists, the dome of its pulse, the marks and columns from orbit, its jets, the arcs that run over
 * it once it burns, its core as it goes. Everything is taken from what the server syncs, so it shows what strikes.
 */
final class AgentLights {

    private static final int WHITE = 0xFFEDE0;
    private static final int RED = 0xFF3320;
    private static final int DEEP = 0xC00818;
    private static final int EMBER = 0xFF7A28;
    private static final int PALE = 0xFFB8A0;

    private static final String[] HAND_L = {"agent", "body", "up", "arm_E", "fore_E", "hand_E"};
    private static final String[] HAND_R = {"agent", "body", "up", "arm_D", "fore_D", "hand_D"};
    private static final String[] HEAD = {"agent", "body", "up", "head"};
    private static final String[] TRUNK = {"agent", "body", "up"};
    private static final String[] VENT_L = {"agent", "body", "up", "vent_E"};
    private static final String[] VENT_R = {"agent", "body", "up", "vent_D"};

    private AgentLights() {
    }

    /** Whether its light reaches so far that it is drawn even when it is itself out of sight. */
    static boolean reaches(AgentB75Entity agent) {
        return switch (agent.getAttackState()) {
            case AgentB75Entity.STATE_LASER, AgentB75Entity.STATE_SWEEP, AgentB75Entity.STATE_SLAM, AgentB75Entity.STATE_EMP, AgentB75Entity.STATE_OVERDRIVE,
                 AgentB75Entity.STATE_ORBITAL, AgentB75Entity.STATE_LAND -> true;
            default -> false;
        };
    }

    /** A point of a part (pixels from its pivot, as in Blockbench: y up), from the agent's feet, in blocks. */
    private static Vector3f at(AgentB75Entity agent, AgentB75Model model, float partial, String[] path, float x, float y, float z) {
        PoseStack stack = new PoseStack();
        stack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, agent.yBodyRotO, agent.yBodyRot)));
        stack.scale(-AgentB75Renderer.SCALE, -AgentB75Renderer.SCALE, AgentB75Renderer.SCALE);
        stack.translate(0.0F, -1.501F, 0.0F);
        model.toPart(stack, path);
        return stack.last().pose().transformPosition(new Vector3f(x / 16.0F, -y / 16.0F, z / 16.0F));
    }

    static void draw(AgentB75Entity agent, AgentB75Model model, float partial, PoseStack stack, MultiBufferSource buffers) {
        int state = agent.getAttackState();
        if (state == AgentB75Entity.STATE_DORMANT) {
            return;
        }
        float t = agent.getStateAge(partial);
        float age = agent.tickCount + partial;
        boolean burning = agent.isEnraged();
        int mid = burning ? EMBER : RED;
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();

        if (agent.deathTime > 0) {
            dying(agent, model, partial, stack, out);
            return;
        }
        switch (state) {
            case AgentB75Entity.STATE_WAKING -> waking(agent, model, partial, t, out, m);
            case AgentB75Entity.STATE_LASER -> laser(agent, model, partial, t, mid, stack, out);
            case AgentB75Entity.STATE_SWEEP -> sweep(agent, model, partial, t, mid, out, m);
            case AgentB75Entity.STATE_SLAM -> slam(agent, model, partial, t, mid, stack, out);
            case AgentB75Entity.STATE_EMP -> pulse(agent, t, (float) AgentB75Entity.EMP_RADIUS, mid, out, m);
            case AgentB75Entity.STATE_OVERDRIVE -> pulse(agent, t, (float) AgentB75Entity.OVERDRIVE_RADIUS, EMBER, out, m);
            case AgentB75Entity.STATE_ORBITAL -> orbital(agent, model, partial, t, mid, stack, out);
            case AgentB75Entity.STATE_LEAP -> {
                if (t > 9.0F) {
                    for (String[] vent : new String[][]{VENT_L, VENT_R}) {
                        jet(out, m, at(agent, model, partial, vent, 0.0F, -5.0F, 4.0F), age, 1.0F, mid);
                    }
                }
            }
            case AgentB75Entity.STATE_LAND -> {
                float k = Mth.clamp(t / 12.0F, 0.0F, 1.0F);
                shock(out, m, 5.5F * outCubic(k), 0.9F, mid, 1.0F - k);
            }
            case AgentB75Entity.STATE_DRONES -> {
                float k = 1.0F - Math.min(1.0F, Math.abs(t - 12.0F) / 8.0F);
                if (k > 0.0F) {
                    star(out, m, at(agent, model, partial, VENT_L, 3.0F, 4.0F, 3.0F), 1.3F * k, t, mid, 0.8F * k);
                    star(out, m, at(agent, model, partial, VENT_R, -3.0F, 4.0F, 3.0F), 1.3F * k, -t, mid, 0.8F * k);
                }
            }
            case AgentB75Entity.STATE_PUNCH, AgentB75Entity.STATE_PUNCH_2 -> {
                boolean first = state == AgentB75Entity.STATE_PUNCH;
                float hit = first ? AgentB75Entity.PUNCH_HIT_TICK : AgentB75Entity.PUNCH_2_HIT_TICK;
                float k = 1.0F - Math.min(1.0F, Math.abs(t - hit) / 4.0F);
                if (k > 0.0F) {
                    star(out, m, at(agent, model, partial, first ? HAND_R : HAND_L, 0.0F, -8.0F, 0.0F), 1.1F * k, t * 3.0F, mid, 0.7F * k);
                }
            }
            case AgentB75Entity.STATE_TIRED -> {
                float k = 0.35F + 0.25F * Mth.sin(age * 0.25F);
                star(out, m, at(agent, model, partial, VENT_L, 3.0F, 0.0F, 3.0F), 0.6F, age * 0.3F, EMBER, k);
                star(out, m, at(agent, model, partial, VENT_R, -3.0F, 0.0F, 3.0F), 0.6F, -age * 0.3F, EMBER, k);
            }
            default -> {
            }
        }
        if (burning && state != AgentB75Entity.STATE_TIRED) {
            // its limbs crackle
            Vector3f core = at(agent, model, partial, TRUNK, 0.0F, 12.0F, -5.0F);
            int beat = (int) (age / 3.0F);
            for (int i = 0; i < 3; i++) {
                if (rnd(beat, i, 0) > 0.45F) {
                    continue;
                }
                Vector3f a = new Vector3f(core).add(rnd(beat, i, 1) * 2.0F - 1.0F, rnd(beat, i, 2) * 1.6F - 0.6F, rnd(beat, i, 3) * 2.0F - 1.0F);
                Vector3f b = new Vector3f(a).add(rnd(beat, i, 4) * 1.4F - 0.7F, -0.4F - rnd(beat, i, 5) * 1.6F, rnd(beat, i, 6) * 1.4F - 0.7F);
                arc(out, m, a, b, beat * 31 + i, 0.018F, 0xFFC890, 1.0F - (age / 3.0F - beat) * 0.8F);
            }
        }
    }

    // ------------------------------------------------------------------ its blows

    /** Its power comes back: a ring climbs it, arcs run up to its core. */
    private static void waking(AgentB75Entity agent, AgentB75Model model, float partial, float t, VertexConsumer out, Matrix4f m) {
        float k = Mth.clamp(t / 34.0F, 0.0F, 1.0F);
        if (k < 1.0F) {
            float y = 0.1F + 3.9F * k;
            float a = Mth.sin(k * Mth.PI);
            Light.wall(out, m, y, y + 0.35F, 1.35F, 1.35F, RED, 0.8F * a, 0.0F);
            Light.wall(out, m, y - 1.0F, y, 1.35F, 1.35F, RED, 0.0F, 0.3F * a);
            Light.ring(out, m, y, 1.2F, 1.5F, PALE, 0.0F, 0.8F * a);
        }
        Vector3f core = at(agent, model, partial, TRUNK, 0.0F, 12.0F, -6.0F);
        int beat = (int) (t / 2.0F);
        for (int i = 0; i < 4; i++) {
            float a = rnd(beat, i, 9) * Mth.TWO_PI;
            arc(out, m, new Vector3f(Mth.cos(a) * 1.7F, 0.05F, Mth.sin(a) * 1.7F), core, beat * 17 + i, 0.02F, 0xFF9A80, 0.8F * (1.0F - k * 0.6F));
        }
        float flare = Mth.clamp(1.0F - Math.abs(t - 32.0F) / 8.0F, 0.0F, 1.0F);
        eyes(agent, model, partial, out, m, 0.5F + 0.6F * flare, t, RED, 0.3F * k + 0.7F * flare);
    }

    private static void eyes(AgentB75Entity agent, AgentB75Model model, float partial, VertexConsumer out, Matrix4f m, float size, float t, int c, float alpha) {
        for (int s = -1; s <= 1; s += 2) {
            star(out, m, at(agent, model, partial, HEAD, s * 2.2F, 7.5F, -8.6F), size, t, c, alpha);
        }
    }

    private static void laser(AgentB75Entity agent, AgentB75Model model, float partial, float t, int mid, PoseStack stack, VertexConsumer out) {
        Matrix4f m = stack.last().pose();
        Vector3f hand = at(agent, model, partial, HAND_L, 0.0F, -9.5F, 0.0F);
        Vec3 aim = agent.shownAim(partial);
        Vec3 feet = agent.getPosition(partial);
        if (aim.lengthSqr() < 0.01D) {
            return;
        }
        Vec3 from = feet.add(hand.x, hand.y, hand.z);
        Vec3 end = from.add(aim.subtract(from).normalize().scale(32.0D));
        HitResult hit = agent.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, agent));
        Vec3 to = hit.getLocation().subtract(feet);
        Vector3f tip = new Vector3f((float) to.x, (float) to.y, (float) to.z);
        if (t < AgentB75Entity.LASER_FROM) {
            float k = Mth.clamp(t / AgentB75Entity.LASER_FROM, 0.0F, 1.0F);
            ball(out, stack, hand, 0.08F + 0.3F * k, WHITE, 0.8F * k, t * 0.3F);
            ball(out, stack, hand, 0.14F + 0.45F * k, mid, 0.4F * k, -t * 0.2F);
            star(out, m, hand, 1.4F * k, t * 2.0F, mid, 0.8F * k);
            // light drawn into the palm
            for (int i = 0; i < 9; i++) {
                float life = Mth.frac(t * 0.11F + i * 0.37F);
                Vector3f off = new Vector3f(rnd(i, 1, 1) - 0.5F, rnd(i, 2, 1) - 0.5F, rnd(i, 3, 1) - 0.5F).normalize(1.6F * (1.0F - life));
                star(out, m, new Vector3f(hand).add(off), 0.12F, t, PALE, life * k);
            }
            beam(out, m, hand, tip, 0.02F, mid, 0.35F * k * (Mth.sin(t * 2.4F) > 0.0F ? 1.0F : 0.5F));
            return;
        }
        float open = Mth.clamp((t - AgentB75Entity.LASER_FROM) / 3.0F, 0.0F, 1.0F) * Mth.clamp((AgentB75Entity.LASER_TO + 2.0F - t) / 4.0F, 0.0F, 1.0F);
        if (open <= 0.0F) {
            return;
        }
        float flick = 0.88F + 0.12F * Mth.sin(t * 3.1F);
        beam(out, m, hand, tip, 0.08F * open, WHITE, 1.0F);
        beam(out, m, hand, tip, 0.17F * open * flick, mid, 0.6F);
        beam(out, m, hand, tip, 0.36F * open * flick, DEEP, 0.28F);
        // two threads wound round it
        Vector3f way = new Vector3f(tip).sub(hand);
        float length = way.length();
        way.normalize();
        Vector3f side = new Vector3f(way).cross(0.0F, 1.0F, 0.001F).normalize();
        Vector3f up = new Vector3f(way).cross(side).normalize();
        int n = Mth.clamp((int) (length * 2.2F), 4, 60);
        for (int k = 0; k < 2; k++) {
            Vector3f last = null;
            for (int i = 0; i <= n; i++) {
                float a = i * 0.7F - t * 1.3F + k * Mth.PI;
                float r = 0.3F * open;
                Vector3f p = new Vector3f(hand).add(new Vector3f(way).mul(length * i / n)).add(new Vector3f(side).mul(Mth.cos(a) * r)).add(new Vector3f(up).mul(Mth.sin(a) * r));
                if (last != null) {
                    line(out, m, last, p, 0.022F, PALE, 0.55F * open, 0.55F * open);
                }
                last = p;
            }
        }
        ball(out, stack, hand, 0.34F * open * flick, WHITE, 0.9F, t * 0.3F);
        star(out, m, hand, 1.5F * open * flick, t * 2.0F, mid, 0.85F * open);
        star(out, m, tip, 1.7F * open * flick, -t * 2.4F, mid, 0.9F * open);
        ball(out, stack, tip, 0.3F * open, WHITE, 0.8F, t * 0.4F);
        int beat = (int) (t / 2.0F);
        for (int i = 0; i < 4; i++) {
            Vector3f to2 = new Vector3f(tip).add(rnd(beat, i, 3) * 2.6F - 1.3F, rnd(beat, i, 4) * 1.2F, rnd(beat, i, 5) * 2.6F - 1.3F);
            arc(out, m, tip, to2, beat * 13 + i, 0.02F, PALE, 0.8F * open);
        }
    }

    private static void sweep(AgentB75Entity agent, AgentB75Model model, float partial, float t, int mid, VertexConsumer out, Matrix4f m) {
        float yaw = agent.getHeldYaw();
        float reach = AgentB75Entity.SWEEP_REACH;
        float from = AgentB75Entity.SWEEP_FROM;
        float to = AgentB75Entity.SWEEP_TO;
        if (t < from + 6.0F) {
            // the field it will go over, on the ground
            float a = Mth.clamp(t / 8.0F, 0.0F, 1.0F) * Mth.clamp((from + 6.0F - t) / 6.0F, 0.0F, 1.0F);
            int n = 16;
            for (int i = 0; i < n; i++) {
                Vector3f p = dir(yaw + Mth.lerp(i / (float) n, -AgentB75Entity.SWEEP_ANGLE, AgentB75Entity.SWEEP_ANGLE));
                Vector3f q = dir(yaw + Mth.lerp((i + 1) / (float) n, -AgentB75Entity.SWEEP_ANGLE, AgentB75Entity.SWEEP_ANGLE));
                fan(out, m, p, q, 1.4F, reach * Mth.clamp(t / 10.0F, 0.0F, 1.0F), 0.05F, mid, 0.05F * a, 0.17F * a);
                fan(out, m, p, q, reach - 0.2F, reach, 0.06F, mid, 0.6F * a, 0.6F * a);
            }
        }
        float warm = Mth.clamp(t / from, 0.0F, 1.0F) * Mth.clamp((to + 6.0F - t) / 6.0F, 0.0F, 1.0F);
        eyes(agent, model, partial, out, m, 0.4F + 0.9F * warm, t * 2.0F, mid, 0.9F * warm);
        if (t < from || t > to + 4.0F) {
            return;
        }
        float open = Mth.clamp((t - from) / 2.0F, 0.0F, 1.0F) * Mth.clamp((to + 4.0F - t) / 4.0F, 0.0F, 1.0F);
        Vector3f eye = at(agent, model, partial, HEAD, 0.0F, 7.5F, -8.6F);
        Vec3 feet = agent.getPosition(partial);
        // the sheet now, and what it leaves for a moment
        for (int ghost = 0; ghost < 4; ghost++) {
            float then = t - ghost * 0.9F;
            if (then < from) {
                break;
            }
            float alpha = open * (ghost == 0 ? 1.0F : 0.32F - ghost * 0.08F);
            Vector3f d = dir(yaw + AgentB75Entity.sweepAngle(then));
            Vector3f last = null;
            int n = ghost == 0 ? 12 : 5;
            for (int i = 0; i <= n; i++) {
                float far = Mth.lerp(i / (float) n, 1.6F, reach);
                Vector3f p = new Vector3f(d.x * far, 0.05F, d.z * far);
                HitResult hit = agent.level().clip(new ClipContext(feet.add(eye.x, eye.y, eye.z), feet.add(p.x, p.y, p.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, agent));
                if (hit.getType() != HitResult.Type.MISS) {
                    Vec3 where = hit.getLocation().subtract(feet);
                    p.set((float) where.x, (float) where.y, (float) where.z);
                }
                if (last != null) {
                    band(out, m, ghost == 0 ? mid : DEEP, eye, eye, p, last, 0.75F * alpha, 0.75F * alpha, 0.3F * alpha, 0.3F * alpha);
                    if (ghost == 0) {
                        line(out, m, last, p, 0.07F, WHITE, open, open);
                        line(out, m, last, p, 0.28F, mid, 0.55F * open, 0.55F * open);
                    }
                }
                if (ghost == 0 && i % 3 == 0) {
                    beam(out, m, eye, p, 0.025F, PALE, 0.6F * open);
                    star(out, m, p, 0.55F, t * 3.0F + i, mid, 0.7F * open);
                }
                last = p;
            }
        }
        // the ground it went over glows, and cools
        for (int i = 0; i < 12; i++) {
            float a0 = t - i * 0.9F;
            float a1 = t - (i + 1) * 0.9F;
            if (a1 < from) {
                break;
            }
            float k = 1.0F - i / 12.0F;
            fan(out, m, dir(yaw + AgentB75Entity.sweepAngle(a0)), dir(yaw + AgentB75Entity.sweepAngle(a1)), 1.6F, reach, 0.04F, i < 3 ? mid : DEEP, 0.3F * k * k * open, 0.2F * k * k * open);
        }
    }

    private static void slam(AgentB75Entity agent, AgentB75Model model, float partial, float t, int mid, PoseStack stack, VertexConsumer out) {
        Matrix4f m = stack.last().pose();
        float yaw = agent.getHeldYaw();
        float hit = AgentB75Entity.SLAM_HIT_TICK;
        if (t < hit + 2.0F) {
            float k = Mth.clamp(t / hit, 0.0F, 1.0F);
            for (String[] hand : new String[][]{HAND_L, HAND_R}) {
                star(out, m, at(agent, model, partial, hand, 0.0F, -7.0F, 0.0F), 0.4F + 1.0F * k, t * 2.0F, mid, 0.8F * k);
            }
            for (float way : AgentB75Entity.SLAM_WAYS) {
                // where the waves will run
                float far = AgentB75Entity.SLAM_REACH * outCubic(Mth.clamp(t / 12.0F, 0.0F, 1.0F));
                strip(out, m, yaw + way, 1.0F, far, mid, 0.28F * k * (0.7F + 0.3F * Mth.sin(t * 1.5F)), 0.02F);
            }
        }
        if (t < hit) {
            return;
        }
        float since = t - hit;
        float burst = Mth.clamp(since / 12.0F, 0.0F, 1.0F);
        Vector3f front = dir(yaw).mul(1.6F);
        stack.pushPose();
        stack.translate(front.x, 0.0F, front.z);
        shock(out, stack.last().pose(), 4.2F * outCubic(burst), 1.0F, mid, 1.0F - burst);
        star(out, stack.last().pose(), new Vector3f(0.0F, 0.3F, 0.0F), 3.4F * (1.0F - burst), 1.0F, WHITE, 1.0F - burst);
        stack.popPose();
        for (int w = 0; w < AgentB75Entity.SLAM_WAYS.length; w++) {
            Vector3f d = dir(yaw + AgentB75Entity.SLAM_WAYS[w]);
            Vector3f across = new Vector3f(-d.z, 0.0F, d.x);
            float run = since * AgentB75Entity.SLAM_SPEED + 1.0F;
            float at = Math.min(run, AgentB75Entity.SLAM_REACH);
            float live = Mth.clamp((AgentB75Entity.SLAM_REACH + 1.5F - run) / 3.0F, 0.0F, 1.0F);
            float half = AgentB75Entity.SLAM_HALF + AgentB75Entity.SLAM_SPREAD * at;
            // the crack it leaves, glowing, then cooling
            Vector3f last = new Vector3f(d).mul(1.0F).add(0.0F, 0.05F, 0.0F);
            int steps = (int) (at / 0.8F);
            for (int i = 1; i <= steps; i++) {
                float far = 1.0F + i * 0.8F;
                if (far > at) {
                    break;
                }
                float off = (rnd(agent.getId(), w, i) - 0.5F) * 0.9F;
                Vector3f p = new Vector3f(d).mul(far).add(new Vector3f(across).mul(off)).add(0.0F, 0.05F, 0.0F);
                float cool = Mth.clamp(1.0F - (at - far) / 14.0F - Math.max(0.0F, since - 18.0F) / 8.0F, 0.0F, 1.0F);
                line(out, m, last, p, 0.09F, cool > 0.7F ? PALE : mid, cool, cool);
                line(out, m, last, p, 0.3F, DEEP, 0.4F * cool, 0.4F * cool);
                if (rnd(w, i, 77) < 0.5F) {
                    Vector3f branch = new Vector3f(p).add(new Vector3f(across).mul(off > 0.0F ? 0.9F : -0.9F)).add(new Vector3f(d).mul(0.5F));
                    line(out, m, p, branch, 0.05F, mid, 0.8F * cool, 0.0F);
                }
                last = p;
            }
            if (live <= 0.0F) {
                continue;
            }
            // the wave: a crest that leans over its way, higher in its middle
            int n = 8;
            for (int layer = 0; layer < 2; layer++) {
                float high = (layer == 0 ? 1.25F : 0.7F) * live * (0.9F + 0.1F * Mth.sin(t * 2.0F + w));
                for (int i = 0; i < n; i++) {
                    float a = i / (float) n * 2.0F - 1.0F;
                    float b = (i + 1) / (float) n * 2.0F - 1.0F;
                    Vector3f p0 = crest(d, across, at, a, half, 0.0F, 0.0F);
                    Vector3f p1 = crest(d, across, at, b, half, 0.0F, 0.0F);
                    Vector3f q1 = crest(d, across, at, b, half, high * (1.0F - b * b * 0.8F), 0.5F);
                    Vector3f q0 = crest(d, across, at, a, half, high * (1.0F - a * a * 0.8F), 0.5F);
                    band(out, m, layer == 0 ? mid : WHITE, p0, p1, q1, q0, 0.95F * live, 0.95F * live, 0.0F, 0.0F);
                    // and the light it drags
                    Vector3f r1 = crest(d, across, at - 2.6F, b, half * 0.8F, 0.04F, 0.0F);
                    Vector3f r0 = crest(d, across, at - 2.6F, a, half * 0.8F, 0.04F, 0.0F);
                    if (layer == 0) {
                        band(out, m, DEEP, p0, p1, r1, r0, 0.6F * live, 0.6F * live, 0.0F, 0.0F);
                    }
                }
            }
        }
    }

    private static Vector3f crest(Vector3f d, Vector3f across, float at, float side, float half, float y, float lean) {
        float bow = at - side * side * 0.7F + y * lean;
        return new Vector3f(d).mul(bow).add(new Vector3f(across).mul(side * half)).add(0.0F, y + 0.03F, 0.0F);
    }

    private static void pulse(AgentB75Entity agent, float t, float radius, int mid, VertexConsumer out, Matrix4f m) {
        float hit = AgentB75Entity.EMP_HIT_TICK;
        if (t < hit) {
            float k = Mth.clamp(t / hit, 0.0F, 1.0F);
            // how far it will go
            Light.ring(out, m, 0.06F, radius - 0.18F, radius, mid, 0.25F, 0.8F * Mth.clamp(k * 3.0F, 0.0F, 1.0F));
            Light.ring(out, m, 0.05F, radius * 0.35F, radius, mid, 0.0F, 0.13F * k);
            for (int i = 0; i < 3; i++) {
                float in = Mth.frac(t * 0.09F + i / 3.0F);
                float r = radius * (1.0F - in);
                Light.ring(out, m, 0.08F, Math.max(0.0F, r - 0.35F), r, PALE, 0.0F, 0.6F * in * k);
            }
            int beat = (int) (t / 2.0F);
            for (int i = 0; i < 6; i++) {
                float a = rnd(beat, i, 1) * Mth.TWO_PI;
                float r = radius * (1.0F - k * 0.7F) * (0.5F + 0.5F * rnd(beat, i, 2));
                arc(out, m, new Vector3f(Mth.cos(a) * r, 0.1F, Mth.sin(a) * r), new Vector3f(Mth.cos(a) * 0.5F, 1.4F + rnd(beat, i, 3) * 1.6F, Mth.sin(a) * 0.5F),
                        beat * 7 + i, 0.024F, PALE, 0.9F * k);
            }
            star(out, m, new Vector3f(0.0F, 2.4F, 0.0F), 2.4F * k * k, t, mid, 0.7F * k);
            return;
        }
        float k = Mth.clamp((t - hit) / 13.0F, 0.0F, 1.0F);
        float fade = (1.0F - k) * (1.0F - k);
        if (fade <= 0.0F) {
            return;
        }
        float r = radius * outCubic(k);
        // the dome
        int rows = 7;
        for (int i = 0; i < rows; i++) {
            float a = Mth.HALF_PI * i / rows;
            float b = Mth.HALF_PI * (i + 1) / rows;
            float low = 0.55F * (1.0F - i / (float) rows) + 0.06F;
            float high = 0.55F * (1.0F - (i + 1) / (float) rows) + 0.06F;
            Light.wall(out, m, Mth.sin(a) * r * 0.75F, Mth.sin(b) * r * 0.75F, Mth.cos(a) * r, Mth.cos(b) * r, i == 0 ? PALE : mid, low * fade, high * fade);
        }
        shock(out, m, r, 1.3F, mid, fade);
        int beat = (int) t;
        for (int i = 0; i < 9; i++) {
            float a = rnd(beat, i, 1) * Mth.TWO_PI;
            float up = rnd(beat, i, 2) * 1.1F;
            Vector3f p = new Vector3f(Mth.cos(a) * Mth.cos(up) * r, Mth.sin(up) * r * 0.75F, Mth.sin(a) * Mth.cos(up) * r);
            Vector3f q = new Vector3f(Mth.cos(a + 0.4F) * r, 0.1F, Mth.sin(a + 0.4F) * r);
            arc(out, m, p, q, beat * 5 + i, 0.03F, WHITE, fade);
        }
        star(out, m, new Vector3f(0.0F, 2.2F, 0.0F), 5.0F * fade, 2.0F, WHITE, fade);
    }

    private static void orbital(AgentB75Entity agent, AgentB75Model model, float partial, float t, int mid, PoseStack stack, VertexConsumer out) {
        Vec3 feet = agent.getPosition(partial);
        float mark = AgentB75Entity.ORBITAL_MARK_TICK;
        float hit = AgentB75Entity.ORBITAL_HIT_TICK;
        eyes(agent, model, partial, out, stack.last().pose(), 0.7F, t, mid, 0.6F * Mth.clamp(t / 10.0F, 0.0F, 1.0F));
        if (t < mark) {
            return;
        }
        int i = 0;
        for (Vec3 at : agent.getOrbitalMarks()) {
            Vec3 p = at.subtract(feet);
            stack.pushPose();
            stack.translate(p.x, p.y + 0.06D, p.z);
            Matrix4f flat = stack.last().pose();
            i++;
            if (t < hit) {
                float k = Mth.clamp((t - mark) / (hit - mark), 0.0F, 1.0F);
                float blink = k > 0.7F && Mth.sin(t * 2.6F) < 0.0F ? 0.45F : 1.0F;
                Light.ring(out, flat, 0.0F, 2.38F, 2.5F, mid, 0.9F * blink, 0.9F * blink);
                Light.ring(out, flat, 0.0F, 0.0F, 2.4F, DEEP, 0.12F + 0.3F * k, 0.05F + 0.2F * k);
                // the ring that closes tells when
                float close = Mth.lerp(k, 4.6F, 0.25F);
                Light.ring(out, flat, 0.01F, close - 0.1F, close, PALE, 0.0F, 0.95F);
                for (int q = 0; q < 4; q++) {
                    Light.kite(out, flat, 0.02F, t * 0.06F + Mth.HALF_PI * q + i, 1.5F, 2.2F, 2.95F, 0.16F, mid, 0.9F * blink);
                }
                Matrix4f m = stack.last().pose();
                beam(out, m, new Vector3f(0.0F, 60.0F, 0.0F), new Vector3f(), 0.03F + 0.03F * k, mid, 0.35F + 0.5F * k);
                // what comes down it
                for (int q = 0; q < 3; q++) {
                    float y = 30.0F * (1.0F - Mth.frac(t * 0.07F + q / 3.0F));
                    Light.ring(out, flat, y, 0.25F, 0.45F, PALE, 0.7F, 0.0F);
                }
            } else {
                float k = Mth.clamp((t - hit) / (AgentB75Entity.ORBITAL_DURATION - hit), 0.0F, 1.0F);
                float fade = 1.0F - k * k;
                float wide = (0.4F + 1.5F * outCubic(Math.min(1.0F, k * 5.0F))) * (1.0F - k * 0.75F);
                Matrix4f m = stack.last().pose();
                Vector3f sky = new Vector3f(0.0F, 90.0F, 0.0F);
                beam(out, m, sky, new Vector3f(), wide * 0.35F, WHITE, fade);
                beam(out, m, sky, new Vector3f(), wide * 0.7F, mid, 0.6F * fade);
                beam(out, m, sky, new Vector3f(), wide * 1.15F, DEEP, 0.35F * fade);
                shock(out, flat, 4.4F * outCubic(k), 1.6F, mid, fade * (1.0F - k));
                star(out, m, new Vector3f(0.0F, 0.6F, 0.0F), 3.6F * fade, t, WHITE, fade);
            }
            stack.popPose();
        }
    }

    /** Its core gives out: light leaks from it, more and more. */
    private static void dying(AgentB75Entity agent, AgentB75Model model, float partial, PoseStack stack, VertexConsumer out) {
        float t = agent.deathTime + partial;
        Matrix4f m = stack.last().pose();
        Vector3f core = at(agent, model, partial, TRUNK, 0.0F, 12.0F, -4.0F);
        int beat = (int) (t / 2.0F);
        for (int i = 0; i < 3; i++) {
            Vector3f to = new Vector3f(core).add(rnd(beat, i, 1) * 3.0F - 1.5F, rnd(beat, i, 2) * 2.4F - 1.4F, rnd(beat, i, 3) * 3.0F - 1.5F);
            arc(out, m, core, to, beat * 11 + i, 0.022F, PALE, 0.85F);
        }
        float k = (t - AgentB75Entity.DEATH_OVERLOAD_TICK) / (AgentB75Entity.DEATH_DURATION - AgentB75Entity.DEATH_OVERLOAD_TICK);
        if (k <= 0.0F) {
            return;
        }
        k = Math.min(1.0F, k);
        ball(out, stack, core, 0.2F + 1.1F * k * k, WHITE, 0.9F, t * 0.2F);
        ball(out, stack, core, 0.4F + 1.7F * k * k, RED, 0.35F, -t * 0.15F);
        star(out, m, core, 1.5F + 4.0F * k, t * 2.0F, RED, 0.8F);
        int rays = (int) (4 + 18 * k);
        for (int i = 0; i < rays; i++) {
            float a = i * 2.39996F + t * 0.02F;
            float up = (rnd(i, 5, 5) - 0.35F) * 2.2F;
            Vector3f d = new Vector3f(Mth.cos(a) * Mth.cos(up), Mth.sin(up), Mth.sin(a) * Mth.cos(up));
            Vector3f side = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a)).mul(0.16F + 0.3F * k);
            Vector3f to = new Vector3f(core).add(new Vector3f(d).mul((2.0F + 5.0F * rnd(i, 6, 6)) * k));
            band(out, m, i % 3 == 0 ? PALE : RED, core, core, new Vector3f(to).add(side), new Vector3f(to).sub(side), 0.7F * k, 0.7F * k, 0.0F, 0.0F);
        }
        float pull = 1.0F - Mth.frac(t * 0.08F);
        Light.ring(out, m, 0.06F, 4.0F * pull, 4.0F * pull + 0.4F, RED, 0.0F, 0.6F * k * (1.0F - pull));
    }

    // ------------------------------------------------------------------ of what they are made

    /** A flame, down from a point. */
    private static void jet(VertexConsumer out, Matrix4f m, Vector3f at, float t, float power, int mid) {
        for (int i = 0; i < 3; i++) {
            float len = (2.4F - i * 0.7F) * power * (0.85F + 0.15F * Mth.sin(t * 3.0F + i));
            float wide = 0.34F - i * 0.1F;
            int c = i == 0 ? DEEP : i == 1 ? mid : WHITE;
            int n = 8;
            for (int k = 0; k < n; k++) {
                float a = Mth.TWO_PI * k / n;
                float b = Mth.TWO_PI * (k + 1) / n;
                Vector3f p = new Vector3f(at).add(Mth.cos(a) * wide, 0.0F, Mth.sin(a) * wide);
                Vector3f q = new Vector3f(at).add(Mth.cos(b) * wide, 0.0F, Mth.sin(b) * wide);
                Vector3f tip = new Vector3f(at).add(0.0F, -len, 0.0F);
                band(out, m, c, p, q, tip, tip, 0.8F, 0.8F, 0.0F, 0.0F);
            }
        }
    }

    /** A ring that runs out over the ground, with its low wall. */
    private static void shock(VertexConsumer out, Matrix4f m, float r, float high, int c, float alpha) {
        if (alpha <= 0.0F) {
            return;
        }
        Light.ring(out, m, 0.05F, Math.max(0.0F, r - 1.6F), r, c, 0.0F, 0.7F * alpha);
        Light.wall(out, m, 0.03F, high * alpha, r, r + 0.35F, c, 0.8F * alpha, 0.0F);
        Light.wall(out, m, 0.03F, high * 0.45F * alpha, r, r + 0.15F, WHITE, 0.8F * alpha, 0.0F);
    }

    private static Vector3f dir(float yaw) {
        float a = yaw * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a));
    }

    private static void fan(VertexConsumer out, Matrix4f m, Vector3f p, Vector3f q, float r0, float r1, float y, int c, float a0, float a1) {
        band(out, m, c, new Vector3f(p.x * r0, y, p.z * r0), new Vector3f(q.x * r0, y, q.z * r0), new Vector3f(q.x * r1, y, q.z * r1), new Vector3f(p.x * r1, y, p.z * r1), a0, a0, a1, a1);
    }

    /** The way of a wave, on the ground. */
    private static void strip(VertexConsumer out, Matrix4f m, float yaw, float from, float to, int c, float a0, float a1) {
        Vector3f d = dir(yaw);
        Vector3f across = new Vector3f(-d.z, 0.0F, d.x);
        float h0 = AgentB75Entity.SLAM_HALF + AgentB75Entity.SLAM_SPREAD * from;
        float h1 = AgentB75Entity.SLAM_HALF + AgentB75Entity.SLAM_SPREAD * to;
        Vector3f a = new Vector3f(d).mul(from).add(0.0F, 0.05F, 0.0F);
        Vector3f b = new Vector3f(d).mul(to).add(0.0F, 0.05F, 0.0F);
        Vector3f s0 = new Vector3f(across).mul(h0);
        Vector3f s1 = new Vector3f(across).mul(h1);
        band(out, m, c, new Vector3f(a).add(s0), new Vector3f(a).sub(s0), new Vector3f(b).sub(s1), new Vector3f(b).add(s1), a0, a0, a1, a1);
        line(out, m, new Vector3f(a).add(s0), new Vector3f(b).add(s1), 0.05F, c, a0 * 3.0F, a0);
        line(out, m, new Vector3f(a).sub(s0), new Vector3f(b).sub(s1), 0.05F, c, a0 * 3.0F, a0);
    }

    private static void band(VertexConsumer out, Matrix4f m, int c, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float a0, float a1, float a2, float a3) {
        Light.quad(out, m, c, new float[]{p0.x, p0.y, p0.z, a0}, new float[]{p1.x, p1.y, p1.z, a1}, new float[]{p2.x, p2.y, p2.z, a2}, new float[]{p3.x, p3.y, p3.z, a3});
    }

    private static void beam(VertexConsumer out, Matrix4f m, Vector3f a, Vector3f b, float half, int c, float alpha) {
        Vector3f way = new Vector3f(b).sub(a);
        if (way.lengthSquared() < 1.0E-5F || half <= 0.0F) {
            return;
        }
        way.normalize();
        Vector3f side = Math.abs(way.y) > 0.98F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(way).cross(0.0F, 1.0F, 0.0F).normalize();
        Vector3f up = new Vector3f(way).cross(side).normalize();
        int n = 8;
        for (int i = 0; i < n; i++) {
            float p = Mth.TWO_PI * i / n;
            float q = Mth.TWO_PI * (i + 1) / n;
            Vector3f u = new Vector3f(side).mul(Mth.cos(p) * half).add(new Vector3f(up).mul(Mth.sin(p) * half));
            Vector3f w = new Vector3f(side).mul(Mth.cos(q) * half).add(new Vector3f(up).mul(Mth.sin(q) * half));
            band(out, m, c, new Vector3f(a).add(u), new Vector3f(a).add(w), new Vector3f(b).add(w), new Vector3f(b).add(u), alpha, alpha, alpha, alpha);
        }
    }

    /** A thin line that turns its breadth to the eye (points are near the agent; the camera is asked for its axes only). */
    private static void line(VertexConsumer out, Matrix4f m, Vector3f a, Vector3f b, float half, int c, float a0, float a1) {
        Vector3f look = new Vector3f(Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector());
        Vector3f side = new Vector3f(b).sub(a).cross(look);
        if (side.lengthSquared() < 1.0E-6F) {
            return;
        }
        side.normalize(half);
        band(out, m, c, new Vector3f(a).add(side), new Vector3f(a).sub(side), new Vector3f(b).sub(side), new Vector3f(b).add(side), a0, a0, a1, a1);
    }

    /** A crooked spark from one point to another; the same seed, the same spark. */
    private static void arc(VertexConsumer out, Matrix4f m, Vector3f a, Vector3f b, int seed, float half, int c, float alpha) {
        int n = 6;
        float loose = a.distance(b) * 0.14F;
        Vector3f last = a;
        for (int i = 1; i <= n; i++) {
            Vector3f p = new Vector3f(a).lerp(b, i / (float) n);
            if (i < n) {
                p.add((rnd(seed, i, 11) - 0.5F) * 2.0F * loose, (rnd(seed, i, 12) - 0.5F) * 2.0F * loose, (rnd(seed, i, 13) - 0.5F) * 2.0F * loose);
            }
            line(out, m, last, p, half, WHITE, alpha, alpha);
            line(out, m, last, p, half * 3.5F, c, alpha * 0.4F, alpha * 0.4F);
            last = p;
        }
    }

    private static float rnd(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536.0F;
    }

    private static float outCubic(float k) {
        k = 1.0F - Mth.clamp(k, 0.0F, 1.0F);
        return 1.0F - k * k * k;
    }

    /** A star of light that always faces the eye. */
    private static void star(VertexConsumer out, Matrix4f m, Vector3f at, float size, float t, int c, float alpha) {
        if (size <= 0.01F || alpha <= 0.01F) {
            return;
        }
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = new Vector3f(camera.getLeftVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        for (int i = 0; i < 8; i++) {
            float a = Mth.TWO_PI * i / 8.0F + t * 0.03F;
            float reach = size * (i % 2 == 0 ? 1.0F : 0.55F);
            float w = size * 0.12F;
            Vector3f way = new Vector3f(left).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a)));
            Vector3f across = new Vector3f(left).mul(-Mth.sin(a)).add(new Vector3f(up).mul(Mth.cos(a)));
            Vector3f mid = new Vector3f(at).add(new Vector3f(way).mul(reach * 0.3F));
            band(out, m, c, at, new Vector3f(mid).add(new Vector3f(across).mul(w)), new Vector3f(at).add(new Vector3f(way).mul(reach)), new Vector3f(mid).sub(new Vector3f(across).mul(w)),
                    alpha, alpha * 0.7F, 0.0F, alpha * 0.7F);
        }
    }

    private static void ball(VertexConsumer out, PoseStack stack, Vector3f at, float r, int c, float alpha, float turn) {
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(Axis.YP.rotation(turn));
        Matrix4f m = stack.last().pose();
        int rows = 6;
        for (int i = 0; i < rows; i++) {
            float p = Mth.PI * i / rows - Mth.HALF_PI;
            float q = Mth.PI * (i + 1) / rows - Mth.HALF_PI;
            for (int k = 0; k < 12; k++) {
                float a = Mth.TWO_PI * k / 12.0F;
                float b = Mth.TWO_PI * (k + 1) / 12.0F;
                Light.v(out, m, Mth.cos(a) * Mth.cos(p) * r, Mth.sin(p) * r, Mth.sin(a) * Mth.cos(p) * r, c, alpha);
                Light.v(out, m, Mth.cos(a) * Mth.cos(q) * r, Mth.sin(q) * r, Mth.sin(a) * Mth.cos(q) * r, c, alpha);
                Light.v(out, m, Mth.cos(b) * Mth.cos(q) * r, Mth.sin(q) * r, Mth.sin(b) * Mth.cos(q) * r, c, alpha);
                Light.v(out, m, Mth.cos(b) * Mth.cos(p) * r, Mth.sin(p) * r, Mth.sin(b) * Mth.cos(p) * r, c, alpha);
            }
        }
        stack.popPose();
    }
}
