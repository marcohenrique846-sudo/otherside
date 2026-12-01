package com.marco.otherside.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 1.78.0: a pose of the combat mode as numbers, so that whole poses can be keyframed and blended ({@link CombatClips}).
 * Everything is in the body's own frame (x: the fighter's right, y: up, z: forward); angles of the torso and legs are
 * the model's (radians), the turns of the whole body are in degrees.
 */
public final class CombatPose {

    /** Where the right arm points (3) and where the item in it points (3), then the same for the left arm. */
    public static final int RIGHT_ARM = 0;
    public static final int RIGHT_BLADE = 3;
    public static final int LEFT_ARM = 6;
    public static final int LEFT_BLADE = 9;
    /** How much of each arm's pose shows over the model's own animation (0..1). */
    public static final int RIGHT_WEIGHT = 12;
    public static final int LEFT_WEIGHT = 13;
    /** How far each shoulder is thrust forward (model pixels). */
    public static final int RIGHT_PUSH = 14;
    public static final int LEFT_PUSH = 15;
    /** How much each hand reaches for the other's grip instead of its own direction (two hands on one weapon). */
    public static final int RIGHT_GRIP = 16;
    public static final int LEFT_GRIP = 17;
    /** The torso turned (positive: the right shoulder goes back) and bent forward. */
    public static final int TWIST = 18;
    public static final int LEAN = 19;
    /** How much the legs take the stance below (0..1), each leg swung (negative: forward) and both spread. */
    public static final int LUNGE = 20;
    public static final int RIGHT_LEG = 21;
    public static final int LEFT_LEG = 22;
    public static final int SPREAD = 23;
    /** The whole body turned to the right (degrees), raised off the ground (blocks) and the head bowed. */
    public static final int YAW = 24;
    public static final int LIFT = 25;
    public static final int HEAD = 26;
    /** The whole body tumbling or leaning along a dodge's direction (degrees). */
    public static final int TUMBLE = 27;
    public static final int SIZE = 28;

    public final float[] v = new float[SIZE];

    public CombatPose copy() {
        CombatPose p = new CombatPose();
        System.arraycopy(this.v, 0, p.v, 0, SIZE);
        return p;
    }

    public float get(int channel) {
        return this.v[channel];
    }

    public CombatPose set(int channel, float value) {
        this.v[channel] = value;
        return this;
    }

    public CombatPose add(int channel, float value) {
        this.v[channel] += value;
        return this;
    }

    /** Sets the direction at {@code channel} (one of the four direction channels), made a unit long. */
    public CombatPose dir(int channel, double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        if (l > 1.0E-6D) {
            this.v[channel] = (float) (x / l);
            this.v[channel + 1] = (float) (y / l);
            this.v[channel + 2] = (float) (z / l);
        }
        return this;
    }

    public CombatPose dir(int channel, Vec3 d) {
        return this.dir(channel, d.x, d.y, d.z);
    }

    public Vec3 dir(int channel) {
        return new Vec3(this.v[channel], this.v[channel + 1], this.v[channel + 2]);
    }

    /** The same pose in a mirror: the arms and legs change places, everything to the right goes to the left. */
    public CombatPose mirrored() {
        CombatPose p = this.copy();
        int[][] swaps = {{RIGHT_ARM, LEFT_ARM}, {RIGHT_ARM + 1, LEFT_ARM + 1}, {RIGHT_ARM + 2, LEFT_ARM + 2},
                {RIGHT_BLADE, LEFT_BLADE}, {RIGHT_BLADE + 1, LEFT_BLADE + 1}, {RIGHT_BLADE + 2, LEFT_BLADE + 2},
                {RIGHT_WEIGHT, LEFT_WEIGHT}, {RIGHT_PUSH, LEFT_PUSH}, {RIGHT_GRIP, LEFT_GRIP}, {RIGHT_LEG, LEFT_LEG}};
        for (int[] s : swaps) {
            p.v[s[0]] = this.v[s[1]];
            p.v[s[1]] = this.v[s[0]];
        }
        for (int x : new int[]{RIGHT_ARM, RIGHT_BLADE, LEFT_ARM, LEFT_BLADE, TWIST, YAW}) {
            p.v[x] = -p.v[x];
        }
        return p;
    }

    /** {@code a} turned into {@code b} by {@code k} (0..1). */
    public static CombatPose lerp(CombatPose a, CombatPose b, float k) {
        CombatPose p = new CombatPose();
        for (int i = 0; i < SIZE; i++) {
            p.v[i] = Mth.lerp(k, a.v[i], b.v[i]);
        }
        return p;
    }
}
