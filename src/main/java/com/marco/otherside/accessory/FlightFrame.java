package com.marco.otherside.accessory;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 1.77.0: which way a flyer on the Seraph Wing faces, as two directions at right angles: ahead and over their head. The
 * turns are the flyer's own (pitching after a roll goes sideways to the ground, a loop goes right over), which the game's
 * yaw and pitch alone cannot hold; {@link #yaw}, {@link #pitch} and {@link #roll} give them back to the game and camera.
 * Angles in degrees: a positive pitch noses down, a positive yaw turns right, a positive roll dips the right wing.
 */
public record FlightFrame(Vec3 forward, Vec3 up) {

    /** The frame of a look ({@code yaw}, {@code pitch}, as the game has them) rolled by {@code roll}. */
    public static FlightFrame of(float yaw, float pitch, float roll) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        Vec3 forward = new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
        return new FlightFrame(forward, levelUp(y, p)).roll(roll);
    }

    private static Vec3 levelUp(double yaw, double pitch) {
        return new Vec3(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
    }

    public Vec3 right() {
        return this.forward.cross(this.up);
    }

    /** Nose down by {@code degrees} (about the flyer's own wings). */
    public FlightFrame pitch(double degrees) {
        double a = Math.toRadians(degrees);
        return square(this.forward.scale(Math.cos(a)).subtract(this.up.scale(Math.sin(a))),
                this.up.scale(Math.cos(a)).add(this.forward.scale(Math.sin(a))));
    }

    /** To the flyer's own right by {@code degrees}. */
    public FlightFrame yawBy(double degrees) {
        double a = Math.toRadians(degrees);
        return square(this.forward.scale(Math.cos(a)).add(this.right().scale(Math.sin(a))), this.up);
    }

    /** Rolled by {@code degrees}, the right wing going down. */
    public FlightFrame roll(double degrees) {
        double a = Math.toRadians(degrees);
        return square(this.forward, this.up.scale(Math.cos(a)).add(this.right().scale(Math.sin(a))));
    }

    /** Turned by {@code degrees} to the right about the world's upright (a banked wing carrying the flyer round). */
    public FlightFrame turn(double degrees) {
        double a = Math.toRadians(degrees);
        return square(around(this.forward, a), around(this.up, a));
    }

    private static Vec3 around(Vec3 v, double a) {
        return new Vec3(v.x * Math.cos(a) - v.z * Math.sin(a), v.y, v.x * Math.sin(a) + v.z * Math.cos(a));
    }

    /** The two kept at right angles and of length one, so many small turns do not wear them out of true. */
    private static FlightFrame square(Vec3 forward, Vec3 up) {
        Vec3 f = forward.normalize();
        Vec3 u = up.subtract(f.scale(up.dot(f))).normalize();
        return new FlightFrame(f, u);
    }

    /** The game's yaw for this look (looking straight up or down, the way the head points tells it). */
    public float yaw() {
        double x = this.forward.x;
        double z = this.forward.z;
        if (x * x + z * z < 1.0E-8D) {
            double s = this.forward.y < 0.0D ? 1.0D : -1.0D;
            x = this.up.x * s;
            z = this.up.z * s;
        }
        return (float) (Mth.atan2(-x, z) * Mth.RAD_TO_DEG);
    }

    /** The game's pitch for this look: -90 (up) to 90 (down). */
    public float pitch() {
        return (float) (-Math.asin(Mth.clamp(this.forward.y, -1.0D, 1.0D)) * Mth.RAD_TO_DEG);
    }

    /** How far the flyer is rolled from level, for that yaw and pitch: -180 to 180. */
    public float roll() {
        double y = Math.toRadians(this.yaw());
        double p = Math.toRadians(this.pitch());
        Vec3 level = levelUp(y, p);
        Vec3 side = this.forward.cross(level);
        return (float) (Math.atan2(this.up.dot(side), this.up.dot(level)) * 180.0D / Math.PI);
    }

    // --- The flight's speed (blocks a tick along the look)
    public static final double MIN_SPEED = 0.35D;
    public static final double MAX_SPEED = SeraphWing.TOP_SPEED;
    /** What holding forward adds to the speed each tick, and holding back takes off. */
    public static final double SPEED_UP = 0.045D;
    public static final double SLOW_DOWN = 0.06D;

    /** The speed set after a tick with forward and back held or not; with neither it stays. */
    public static double throttle(double speed, boolean forward, boolean back) {
        double v = speed + (forward ? SPEED_UP : 0.0D) - (back ? SLOW_DOWN : 0.0D);
        return Mth.clamp(v, MIN_SPEED, MAX_SPEED);
    }
}
