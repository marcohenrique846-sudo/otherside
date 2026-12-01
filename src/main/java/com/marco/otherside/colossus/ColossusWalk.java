package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 1.78.0: the walk of the colossus that carries an island on its back, round and round a great circle on its own island.
 * Where it is, which way it faces and where each foot stands come from the world's clock alone, so the server and every
 * client agree without a word between them: nothing of it is saved or sent.
 * <p>
 * Its own frame: {@code u} to one side, {@code y} up from the ground it walks on, {@code v} forward. Each foot stays
 * planted, quite still, while the body passes over it, then swings forward in a high arc to where it will stand next; the
 * four take their turns a quarter of a stride apart.
 */
public final class ColossusWalk {

    /** The circle it walks (blocks from the island's middle). */
    public static final double PATH_RADIUS = 230.0D;
    /** The ground it walks on: the air just above its island's flat path. */
    public static final double GROUND = 111.0D;
    /** Ticks for one stride (each foot lifted once), and strides to a whole lap. */
    public static final int CYCLE = 360;
    public static final int STRIDES = 36;
    public static final long LAP = (long) CYCLE * STRIDES;
    /** The share of a stride a foot is in the air. */
    public static final double SWING = 0.2D;
    /** How high a foot is lifted (blocks). */
    public static final double LIFT = 22.0D;
    /** How far to a side of its middle line its feet stand. */
    public static final double STANCE = 72.0D;

    /** Where its body is and which way it faces ({@code yaw} as the game's, but in radians). */
    public record Frame(double x, double z, double yaw) {
        /** The world position of the point ({@code u}, {@code y}, {@code v}) of its own frame. */
        public Vec3 toWorld(double u, double y, double v) {
            double cos = Math.cos(this.yaw);
            double sin = Math.sin(this.yaw);
            // forward is (-sin, cos), the side (cos, sin)
            return new Vec3(this.x + cos * u - sin * v, GROUND + y, this.z + sin * u + cos * v);
        }

        public Vec3 toWorld(Vec3 local) {
            return this.toWorld(local.x, local.y, local.z);
        }

        /** The point of its own frame that lies at the world position {@code at}: (u, y, v). */
        public Vec3 toLocal(Vec3 at) {
            double dx = at.x - this.x;
            double dz = at.z - this.z;
            double cos = Math.cos(this.yaw);
            double sin = Math.sin(this.yaw);
            return new Vec3(dx * cos + dz * sin, at.y - GROUND, -dx * sin + dz * cos);
        }

        public Vec3 middle() {
            return new Vec3(this.x, GROUND, this.z);
        }
    }

    /** The four legs: which side, fore or hind, and how far into the stride (0..1) each lifts. */
    public enum Leg {
        LEFT_HIND(1, -1, 0.0D),
        LEFT_FRONT(1, 1, 0.25D),
        RIGHT_HIND(-1, -1, 0.5D),
        RIGHT_FRONT(-1, 1, 0.75D);

        public final int side;
        public final int fore;
        public final double phase;

        Leg(int side, int fore, double phase) {
            this.side = side;
            this.fore = fore;
            this.phase = phase;
        }

        /** The hip, in the colossus's frame. */
        public Vec3 hip() {
            return new Vec3(this.side * 54.0D, 75.0D, this.fore * 57.0D - 6.0D);
        }

        /**
         * Where the foot stands under it when the body is right over it. The fore and hind feet of a side are two and three
         * quarter strides apart (seen from the middle of the circle), so that the hind foot steps into the fore foot's print.
         */
        public Vec3 rest() {
            double half = 2.75D * Math.PI / STRIDES;
            return new Vec3(this.side * STANCE, 0.0D, this.fore * (PATH_RADIUS + this.side * STANCE) * Math.tan(half));
        }
    }

    private ColossusWalk() {
    }

    public static Frame frame(double time) {
        double a = (time % LAP) / LAP * Math.PI * 2.0D;
        // going round, forward along the circle's tangent: forward = (-sin a, cos a), so its yaw is a
        return new Frame(Math.cos(a) * PATH_RADIUS, Math.sin(a) * PATH_RADIUS, a);
    }

    /** Where the foot of {@code leg} stands after its {@code n}-th step (on the ground). */
    public static Vec3 plant(Leg leg, long n) {
        // down from the end of the swing to the next lift: the body is right over it half-way through
        double middle = (n + leg.phase + (1.0D + SWING) * 0.5D) * CYCLE;
        return frame(middle).toWorld(leg.rest());
    }

    /** The number of the stride the foot of {@code leg} is in at {@code time} (it lifts as each begins). */
    public static long stride(Leg leg, double time) {
        return (long) Math.floor(time / CYCLE - leg.phase);
    }

    /** How many times the foot of {@code leg} has come down by {@code time}. */
    public static long landings(Leg leg, double time) {
        return (long) Math.floor(time / CYCLE - leg.phase - SWING);
    }

    /** Where the foot of {@code leg} is at {@code time} (its sole), in the world. */
    public static Vec3 foot(Leg leg, double time) {
        long n = stride(leg, time);
        double in = time / CYCLE - leg.phase - n;
        if (in >= SWING) {
            return plant(leg, n);
        }
        Vec3 from = plant(leg, n - 1);
        Vec3 to = plant(leg, n);
        double k = in / SWING;
        // slow off the ground, quick through the air, and down hard
        double along = k * k * (3.0D - 2.0D * k);
        double up = Math.sin(Math.PI * Math.pow(k, 0.8D));
        return from.lerp(to, along).add(0.0D, LIFT * up, 0.0D);
    }

    /**
     * Which way the foot of {@code leg} points at {@code time} (as a frame's yaw): as the body faced half-way through the
     * stance it is in, quite still while it stands, and turning to the next as it swings.
     */
    public static double footYaw(Leg leg, double time) {
        long n = stride(leg, time);
        double in = time / CYCLE - leg.phase - n;
        double to = frame((n + leg.phase + (1.0D + SWING) * 0.5D) * CYCLE).yaw();
        if (in >= SWING) {
            return to;
        }
        double from = frame((n - 1 + leg.phase + (1.0D + SWING) * 0.5D) * CYCLE).yaw();
        double k = in / SWING;
        double turn = Math.atan2(Math.sin(to - from), Math.cos(to - from));
        return from + turn * k * k * (3.0D - 2.0D * k);
    }

    /** Whether the foot of {@code leg} is off the ground at {@code time}. */
    public static boolean swinging(Leg leg, double time) {
        return time / CYCLE - leg.phase - stride(leg, time) < SWING;
    }

    /**
     * The knee of a leg from {@code hip} to {@code ankle} whose two bones are {@code upper} and {@code lower} long, bent
     * toward {@code hint} (all in one frame).
     */
    public static Vec3 knee(Vec3 hip, Vec3 ankle, double upper, double lower, Vec3 hint) {
        Vec3 d = ankle.subtract(hip);
        double dist = Mth.clamp(d.length(), Math.abs(upper - lower) + 0.1D, upper + lower - 0.1D);
        Vec3 along = d.normalize();
        double cos = Mth.clamp((upper * upper + dist * dist - lower * lower) / (2.0D * upper * dist), -1.0D, 1.0D);
        double sin = Math.sqrt(1.0D - cos * cos);
        Vec3 bend = hint.subtract(along.scale(hint.dot(along))).normalize();
        return hip.add(along.scale(cos * upper)).add(bend.scale(sin * upper));
    }
}
