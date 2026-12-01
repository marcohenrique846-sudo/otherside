package com.marco.otherside.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static com.marco.otherside.combat.CombatPose.HEAD;
import static com.marco.otherside.combat.CombatPose.LEAN;
import static com.marco.otherside.combat.CombatPose.LEFT_ARM;
import static com.marco.otherside.combat.CombatPose.LEFT_BLADE;
import static com.marco.otherside.combat.CombatPose.LEFT_GRIP;
import static com.marco.otherside.combat.CombatPose.LEFT_LEG;
import static com.marco.otherside.combat.CombatPose.LEFT_PUSH;
import static com.marco.otherside.combat.CombatPose.LEFT_WEIGHT;
import static com.marco.otherside.combat.CombatPose.LIFT;
import static com.marco.otherside.combat.CombatPose.LUNGE;
import static com.marco.otherside.combat.CombatPose.RIGHT_ARM;
import static com.marco.otherside.combat.CombatPose.RIGHT_BLADE;
import static com.marco.otherside.combat.CombatPose.RIGHT_GRIP;
import static com.marco.otherside.combat.CombatPose.RIGHT_LEG;
import static com.marco.otherside.combat.CombatPose.RIGHT_PUSH;
import static com.marco.otherside.combat.CombatPose.RIGHT_WEIGHT;
import static com.marco.otherside.combat.CombatPose.SPREAD;
import static com.marco.otherside.combat.CombatPose.TUMBLE;
import static com.marco.otherside.combat.CombatPose.TWIST;
import static com.marco.otherside.combat.CombatPose.YAW;

/**
 * 1.78.0: every blow of the combat mode as keyframes with smooth curves between them (as Blockbench's "smooth" keys:
 * a Catmull-Rom spline through the keys). A blow goes from the pose it starts in (the guard, or wherever the blow before
 * it in the combo had got to) through its anticipation, its wind-up, two keys of the strike, the contact (on the tick the
 * server strikes), the follow-through carried past it, a settle and back to the guard. The keys are written for the
 * right hand striking and mirrored for the left.
 */
public final class CombatClips {

    private CombatClips() {
    }

    /** A keyframed blow: sample it at any time from 0 to its length. */
    public static final class Clip {
        private final float[] times;
        private final CombatPose[] keys;
        /** Keys the motion comes to rest on (no speed through them). */
        private final boolean[] rest;

        private Clip(float[] times, CombatPose[] keys, boolean[] rest) {
            this.times = times;
            this.keys = keys;
            this.rest = rest;
        }

        public int size() {
            return this.times.length;
        }

        public float time(int i) {
            return this.times[i];
        }

        public CombatPose key(int i) {
            return this.keys[i];
        }

        public float length() {
            return this.times[this.times.length - 1];
        }

        private float speed(int i, int channel) {
            if (i <= 0 || i >= this.times.length - 1 || this.rest[i]) {
                return 0.0F;
            }
            return (this.keys[i + 1].v[channel] - this.keys[i - 1].v[channel]) / (this.times[i + 1] - this.times[i - 1]);
        }

        public CombatPose sample(float t) {
            int n = this.times.length;
            if (t <= this.times[0]) {
                return this.keys[0].copy();
            }
            if (t >= this.times[n - 1]) {
                return this.keys[n - 1].copy();
            }
            int i = 0;
            while (t > this.times[i + 1]) {
                i++;
            }
            float h = this.times[i + 1] - this.times[i];
            float u = (t - this.times[i]) / h;
            float u2 = u * u;
            float u3 = u2 * u;
            float a = 2.0F * u3 - 3.0F * u2 + 1.0F;
            float b = u3 - 2.0F * u2 + u;
            float c = -2.0F * u3 + 3.0F * u2;
            float d = u3 - u2;
            CombatPose p = new CombatPose();
            for (int k = 0; k < CombatPose.SIZE; k++) {
                p.v[k] = a * this.keys[i].v[k] + b * h * this.speed(i, k) + c * this.keys[i + 1].v[k] + d * h * this.speed(i + 1, k);
            }
            for (int k : new int[]{RIGHT_WEIGHT, LEFT_WEIGHT, RIGHT_GRIP, LEFT_GRIP, LUNGE}) {
                p.v[k] = Mth.clamp(p.v[k], 0.0F, 1.0F);
            }
            p.v[LIFT] = Math.max(0.0F, p.v[LIFT]);
            return p;
        }
    }

    /** Gathers keys in order of time. */
    private static final class Keys {
        private final List<float[]> times = new ArrayList<>();
        private final List<CombatPose> poses = new ArrayList<>();

        CombatPose at(float t, CombatPose pose) {
            return this.at(t, pose, false);
        }

        CombatPose at(float t, CombatPose pose, boolean rest) {
            float last = this.times.isEmpty() ? -1.0F : this.times.get(this.times.size() - 1)[0];
            this.times.add(new float[]{Math.max(t, last + 0.25F), rest ? 1.0F : 0.0F});
            this.poses.add(pose);
            return pose;
        }

        /** The clip, its last key exactly at {@code end} (keys squeezed back before it if need be). */
        Clip build(float end) {
            int n = this.times.size();
            float[] t = new float[n];
            boolean[] rest = new boolean[n];
            for (int i = 0; i < n; i++) {
                t[i] = this.times.get(i)[0];
                rest[i] = this.times.get(i)[1] > 0.0F;
            }
            t[n - 1] = end;
            for (int i = n - 2; i > 0; i--) {
                t[i] = Math.min(t[i], t[i + 1] - 0.2F);
            }
            return new Clip(t, this.poses.toArray(new CombatPose[0]), rest);
        }
    }

    // ---------------------------------------------------------------------
    // Guards
    // ---------------------------------------------------------------------

    /**
     * The guard of {@code style}, the weapon in the right hand (mirror it for the left): each weapon its own way, a foot
     * ahead of the other. {@code twoHanded}: both hands on the weapon.
     */
    private static CombatPose rightGuard(Style style, boolean twoHanded) {
        CombatPose p = new CombatPose()
                .set(RIGHT_WEIGHT, 0.88F).set(LEFT_WEIGHT, 0.75F)
                .set(LUNGE, 0.42F).set(RIGHT_LEG, 0.34F).set(LEFT_LEG, -0.42F).set(SPREAD, 0.1F)
                .set(TWIST, 0.14F).set(LEAN, 0.07F)
                .dir(RIGHT_ARM, 0.15D, -0.75D, 0.55D).dir(RIGHT_BLADE, -0.15D, 0.6D, 0.8D)
                .dir(LEFT_ARM, -0.2D, -0.85D, 0.35D).dir(LEFT_BLADE, 0.0D, 1.0D, 0.0D);
        switch (style) {
            case FISTS -> p.dir(RIGHT_ARM, 0.15D, -0.45D, 0.75D).dir(RIGHT_BLADE, 0.0D, 1.0D, 0.0D)
                    .dir(LEFT_ARM, 0.1D, -0.35D, 0.8D).set(LEFT_WEIGHT, 0.88F).set(TWIST, 0.26F).set(LEAN, 0.12F);
            case SWORD -> p.set(LEFT_WEIGHT, 0.62F);
            case AXE -> p.dir(RIGHT_ARM, 0.25D, -0.85D, 0.4D).dir(RIGHT_BLADE, -0.05D, 0.85D, 0.5D).set(LEFT_WEIGHT, 0.62F);
            case LONGSWORD -> p.dir(RIGHT_ARM, 0.1D, -0.7D, 0.6D).dir(RIGHT_BLADE, -0.25D, 0.75D, 0.6D);
            case GREATSWORD -> p.dir(RIGHT_ARM, 0.3D, -0.6D, 0.55D).dir(RIGHT_BLADE, 0.3D, 0.55D, -0.75D)
                    .set(TWIST, 0.24F).set(LUNGE, 0.55F);
            case SPEAR -> p.dir(RIGHT_ARM, 0.25D, -0.85D, 0.4D).dir(RIGHT_BLADE, -0.1D, 0.35D, 1.0D)
                    .dir(LEFT_ARM, 0.05D, -0.5D, 0.85D).dir(LEFT_BLADE, -0.1D, 0.35D, 1.0D)
                    .set(LEFT_WEIGHT, 0.88F).set(TWIST, 0.34F).set(LUNGE, 0.62F);
            case DAGGERS -> p.dir(RIGHT_ARM, 0.12D, -0.6D, 0.75D).dir(RIGHT_BLADE, 0.1D, -0.35D, 0.9D)
                    .dir(LEFT_ARM, -0.12D, -0.55D, 0.8D).dir(LEFT_BLADE, -0.1D, -0.3D, 0.9D)
                    .set(LEFT_WEIGHT, 0.88F).set(LEAN, 0.18F);
        }
        if (twoHanded && style != Style.SPEAR) {
            p.set(LEFT_GRIP, 1.0F).set(LEFT_WEIGHT, 0.88F).dir(LEFT_BLADE, p.dir(RIGHT_BLADE));
        }
        return p;
    }

    /** The guard of {@code style} for a fighter whose weapon is in the right hand ({@code mainRight}) or the left. */
    public static CombatPose guard(Style style, boolean mainRight, boolean twoHanded) {
        CombatPose p = rightGuard(style, twoHanded);
        return mainRight ? p : p.mirrored();
    }

    // ---------------------------------------------------------------------
    // The blows
    // ---------------------------------------------------------------------

    /**
     * The blow {@code move} as keys. {@code style}: the weapon's; {@code mainRight}: whether the weapon is in the right hand;
     * {@code twoHanded}: both hands on it; {@code from}: the pose it begins in (null: the guard).
     */
    public static Clip build(Move move, Style style, boolean mainRight, boolean twoHanded, @Nullable CombatPose from) {
        boolean strikeRight = mainRight != move.offHand;
        CombatPose guard = guard(style, mainRight, twoHanded);
        // (everything below is written for the right hand striking, and mirrored at the end if it is the left)
        CombatPose g = strikeRight ? guard : guard.mirrored();
        CombatPose start = from == null ? g.copy() : strikeRight ? from.copy() : from.mirrored();
        start.v[YAW] = Mth.wrapDegrees(start.v[YAW]);
        start.v[TUMBLE] = Mth.wrapDegrees(start.v[TUMBLE]);
        Keys keys = new Keys();
        keys.at(0.0F, start);
        switch (move.anim) {
            case SLASH -> slash(keys, move, style, g);
            case SMASH -> smash(keys, move, g);
            case THRUST -> thrust(keys, move, g);
            case SPIN -> spin(keys, move, g);
            case PUNCH -> punch(keys, move, g);
            case UPPERCUT -> uppercut(keys, move, g);
            case FLURRY -> flurry(keys, move, g);
            case ROLL -> roll(keys, move, g);
            case STEP -> step(keys, move, g);
        }
        Clip clip = keys.build(move.duration);
        if (strikeRight) {
            return clip;
        }
        CombatPose[] mirrored = new CombatPose[clip.keys.length];
        for (int i = 0; i < mirrored.length; i++) {
            mirrored[i] = clip.keys[i].mirrored();
        }
        return new Clip(clip.times, mirrored, clip.rest);
    }

    /** When the wind-up ends and the strike begins (the blow's ticks). */
    public static float windUp(Move move) {
        return Math.max(1.0F, move.firstHit() - (move.duration >= 15 ? 3.0F : 2.0F));
    }

    private static boolean heavy(Move move) {
        return move.duration >= 14;
    }

    /** The end of a blow: the guard again, the whole body's turn brought round. */
    private static void home(Keys keys, Move move, CombatPose g, float yaw) {
        keys.at(move.duration, g.copy().set(YAW, yaw), true);
    }

    private static void slash(Keys keys, Move move, Style style, CombatPose g) {
        float a = windUp(move);
        float h = move.firstHit();
        float d = move.duration;
        float angle = move.angle * Mth.DEG_TO_RAD;
        Vec3 from = new Vec3(Mth.cos(angle), Mth.sin(angle), 0.0D);
        float side = (float) from.x;
        float above = Math.max(0.0F, (float) from.y);
        boolean big = heavy(move) || style == Style.GREATSWORD || style == Style.AXE;
        float w = big ? 1.25F : 1.0F;
        // anticipation: the weapon already on its way back, the body dipping into it
        CombatPose antic = swing(g, move, from, big ? 95.0F : 80.0F, 0.35F);
        antic.set(LEAN, 0.1F).set(LUNGE, 0.45F).set(YAW, 6.0F * side * w);
        keys.at(a * 0.5F, antic);
        // wound up: as far back as it goes
        CombatPose wind = swing(g, move, from, big ? 158.0F : 135.0F, 0.0F);
        wind.set(LEAN, -0.1F * w - 0.14F * above).set(LUNGE, 0.55F).set(YAW, 17.0F * side * w).set(HEAD, -0.08F * above)
                .set(RIGHT_PUSH, -1.2F).set(RIGHT_LEG, 0.42F).set(LEFT_LEG, -0.3F);
        keys.at(a, wind);
        // the strike
        CombatPose early = swing(g, move, from, big ? 120.0F : 102.0F, 0.25F);
        early.set(LEAN, -0.02F + 0.04F * above).set(LUNGE, 0.7F).set(YAW, 9.0F * side * w)
                .set(RIGHT_LEG, 0.1F).set(LEFT_LEG, -0.5F);
        keys.at(Mth.lerp(0.36F, a, h), early);
        CombatPose mid = swing(g, move, from, 40.0F, 0.7F);
        mid.set(LEAN, 0.16F * w + 0.1F * above).set(LUNGE, 0.9F).set(YAW, -3.0F * side * w).set(RIGHT_PUSH, 1.5F)
                .set(RIGHT_LEG, -0.4F).set(LEFT_LEG, 0.35F);
        keys.at(Mth.lerp(0.72F, a, h), mid);
        CombatPose hit = swing(g, move, from, -30.0F, 1.0F);
        hit.set(LEAN, 0.26F * w + 0.22F * above).set(LUNGE, 1.0F).set(YAW, -14.0F * side * w).set(RIGHT_PUSH, 2.2F)
                .set(RIGHT_LEG, -0.68F).set(LEFT_LEG, 0.55F).set(HEAD, 0.14F * above);
        keys.at(h, hit);
        // carried on past it
        CombatPose follow = swing(g, move, from, big ? -128.0F : -112.0F, 1.0F);
        follow.set(LEAN, 0.3F * w + 0.28F * above).set(LUNGE, 1.0F).set(YAW, -25.0F * side * w).set(RIGHT_PUSH, 1.0F)
                .set(RIGHT_LEG, -0.7F).set(LEFT_LEG, 0.58F).set(HEAD, 0.18F * above);
        keys.at(h + 1.7F, follow);
        // settling, then gathering itself back
        CombatPose settle = swing(g, move, from, big ? -108.0F : -94.0F, 0.9F);
        settle.set(LEAN, 0.2F * w + 0.18F * above).set(LUNGE, 0.85F).set(YAW, -17.0F * side * w)
                .set(RIGHT_LEG, -0.5F).set(LEFT_LEG, 0.45F);
        keys.at(Mth.lerp(0.42F, h + 1.7F, d), settle);
        CombatPose back = CombatPose.lerp(settle, g, 0.62F).add(LEAN, -0.04F);
        keys.at(Mth.lerp(0.74F, h + 1.7F, d), back);
        home(keys, move, g, 0.0F);
    }

    /** The pose of a cut with the blade {@code theta} degrees round its circle ({@code from}: where it comes from). */
    private static CombatPose swing(CombatPose g, Move move, Vec3 from, float theta, float reach) {
        CombatPose p = g.copy();
        float r = theta * Mth.DEG_TO_RAD;
        Vec3 blade = new Vec3(0.0D, 0.0D, 1.0D).scale(Mth.cos(r)).add(from.scale(Mth.sin(r))).normalize();
        Vec3 arm = blade.scale(0.75D).add(0.2D, -0.35D, 0.35D + 0.2D * reach).normalize();
        p.dir(RIGHT_ARM, arm).dir(RIGHT_BLADE, blade).set(RIGHT_WEIGHT, 1.0F);
        if (move.twoHanded) {
            p.set(LEFT_GRIP, 1.0F).set(LEFT_WEIGHT, 1.0F).dir(LEFT_BLADE, blade);
        } else {
            // the free arm: forward while winding up, thrown back with the blow, for balance
            double k = Mth.clamp(reach, 0.0F, 1.0F);
            p.set(LEFT_GRIP, 0.0F).set(LEFT_WEIGHT, 0.85F)
                    .dir(LEFT_ARM, -0.35D - 0.3D * k, -0.55D - 0.2D * k, 0.75D - 1.15D * k).dir(LEFT_BLADE, 0.0D, 0.2D, 1.0D);
        }
        p.set(TWIST, (float) Math.atan2(blade.x, Math.max(0.2D, blade.z)) * 0.55F);
        return p;
    }

    private static void smash(Keys keys, Move move, CombatPose g) {
        float a = windUp(move);
        float h = move.firstHit();
        float d = move.duration;
        float jump = move == Move.EARTHQUAKE ? 1.15F : move == Move.AIR_STRIKE ? 0.75F : move == Move.CLEAVER ? 0.4F : 0.18F;
        // crouching to gather itself, the weapon starting up
        CombatPose crouch = over(g, move, 0.15D, -0.15D, 0.85D, 65.0F);
        crouch.set(LEAN, 0.3F).set(LUNGE, 0.85F).set(RIGHT_LEG, 0.5F).set(LEFT_LEG, -0.62F);
        keys.at(a * 0.35F, crouch);
        CombatPose rise = over(g, move, 0.2D, 0.55D, 0.65D, 120.0F);
        rise.set(LEAN, -0.1F).set(LUNGE, 0.4F).set(LIFT, jump * 0.55F).set(RIGHT_LEG, 0.1F).set(LEFT_LEG, -0.5F).set(HEAD, -0.15F);
        keys.at(a * 0.68F, rise);
        // at the top: the blade right back over the head, the body arched, the knees drawn up
        CombatPose top = over(g, move, 0.12D, 0.95D, -0.05D, 168.0F);
        top.set(LEAN, -0.32F).set(LUNGE, 0.85F).set(LIFT, jump).set(RIGHT_LEG, -0.35F).set(LEFT_LEG, -0.85F).set(HEAD, -0.22F);
        keys.at(a, top);
        CombatPose falling = over(g, move, 0.1D, 0.7D, 0.6D, 95.0F);
        falling.set(LEAN, 0.08F).set(LUNGE, 0.8F).set(LIFT, jump * 0.75F).set(RIGHT_LEG, -0.5F).set(LEFT_LEG, -0.35F);
        keys.at(Mth.lerp(0.5F, a, h), falling);
        CombatPose hit = over(g, move, 0.08D, -0.42D, 0.92D, -32.0F);
        hit.set(LEAN, 0.6F).set(LUNGE, 1.0F).set(LIFT, 0.0F).set(RIGHT_LEG, -0.8F).set(LEFT_LEG, 0.7F).set(SPREAD, 0.2F)
                .set(RIGHT_PUSH, 2.0F).set(HEAD, 0.25F);
        keys.at(h, hit);
        // driven into the ground and held there a moment
        CombatPose deep = over(g, move, 0.06D, -0.7D, 0.72D, -58.0F);
        deep.set(LEAN, 0.74F).set(LUNGE, 1.0F).set(RIGHT_LEG, -0.88F).set(LEFT_LEG, 0.74F).set(SPREAD, 0.24F).set(HEAD, 0.3F);
        keys.at(h + 1.3F, deep, true);
        CombatPose held = deep.copy().set(LEAN, 0.66F).set(HEAD, 0.2F);
        keys.at(Mth.lerp(0.5F, h + 1.3F, d), held);
        keys.at(Mth.lerp(0.8F, h + 1.3F, d), CombatPose.lerp(held, g, 0.65F));
        home(keys, move, g, 0.0F);
    }

    /** A pose of an overhead blow: the arm along ({@code x}, {@code y}, {@code z}), the blade {@code theta} degrees up from ahead. */
    private static CombatPose over(CombatPose g, Move move, double x, double y, double z, float theta) {
        float r = theta * Mth.DEG_TO_RAD;
        Vec3 blade = new Vec3(0.05D, Mth.sin(r), Mth.cos(r)).normalize();
        CombatPose p = g.copy().dir(RIGHT_ARM, x, y, z).dir(RIGHT_BLADE, blade).dir(LEFT_BLADE, blade)
                .set(RIGHT_WEIGHT, 1.0F).set(LEFT_WEIGHT, 1.0F).set(TWIST, 0.0F);
        return p.set(LEFT_GRIP, 1.0F);
    }

    private static void thrust(Keys keys, Move move, CombatPose g) {
        float a = windUp(move);
        float h = move.firstHit();
        float d = move.duration;
        // the second spear thrust comes from low down, the others level
        double low = move == Move.SPEAR_2 ? -0.35D : 0.0D;
        float far = move == Move.PIERCING_LUNGE || move == Move.STORM_CHARGE ? 1.25F : 1.0F;
        CombatPose antic = stab(g, move, 0.3D, -0.78D + low, 0.1D, low, 0.0F);
        antic.set(TWIST, 0.34F).set(LEAN, 0.1F).set(LUNGE, 0.5F);
        keys.at(a * 0.5F, antic);
        CombatPose wind = stab(g, move, 0.4D, -0.62D + low, -0.6D, low * 0.7D, -2.8F);
        wind.set(TWIST, 0.55F * far).set(LEAN, -0.12F).set(LUNGE, 0.6F).set(YAW, 16.0F * far).set(RIGHT_LEG, 0.45F).set(LEFT_LEG, -0.28F);
        keys.at(a, wind);
        if (move.hits.length > 1) {
            // a thrust on every hit, drawn back between them
            for (int i = 0; i < move.hits.length; i++) {
                float hit = move.hits[i];
                keys.at(hit, thrustOut(g, move, i % 2 == 0 ? 0.0D : 0.22D, far));
                if (i < move.hits.length - 1) {
                    float next = move.hits[i + 1];
                    CombatPose pull = stab(g, move, 0.32D, -0.55D, -0.15D, 0.0D, -1.2F);
                    pull.set(TWIST, 0.25F).set(LEAN, 0.15F).set(LUNGE, 0.9F).set(RIGHT_LEG, i % 2 == 0 ? 0.4F : -0.55F)
                            .set(LEFT_LEG, i % 2 == 0 ? -0.55F : 0.4F);
                    keys.at((hit + next) * 0.5F, pull);
                }
            }
            h = move.hits[move.hits.length - 1];
        } else {
            CombatPose mid = stab(g, move, 0.2D, -0.5D + low * 0.5D, 0.45D, low * 0.3D, 0.6F);
            mid.set(TWIST, 0.08F).set(LEAN, 0.16F).set(LUNGE, 0.85F).set(YAW, 2.0F).set(RIGHT_LEG, -0.3F).set(LEFT_LEG, 0.2F);
            keys.at(Mth.lerp(0.55F, a, h), mid);
            keys.at(h, thrustOut(g, move, 0.0D, far));
        }
        CombatPose follow = thrustOut(g, move, 0.04D, far);
        follow.add(RIGHT_PUSH, 0.9F).add(LEAN, 0.07F).add(TWIST, -0.08F).add(YAW, -4.0F);
        keys.at(h + 1.4F, follow);
        CombatPose settle = CombatPose.lerp(follow, g, 0.3F);
        keys.at(Mth.lerp(0.45F, h + 1.4F, d), settle);
        keys.at(Mth.lerp(0.76F, h + 1.4F, d), CombatPose.lerp(follow, g, 0.75F));
        home(keys, move, g, 0.0F);
    }

    private static CombatPose thrustOut(CombatPose g, Move move, double up, float far) {
        CombatPose p = stab(g, move, 0.04D, -0.14D + up, 1.0D, up, 4.0F * far);
        return p.set(TWIST, -0.38F).set(LEAN, 0.34F * far).set(LUNGE, 1.0F).set(YAW, -13.0F)
                .set(RIGHT_LEG, -0.78F * Math.min(1.15F, far)).set(LEFT_LEG, 0.62F).set(HEAD, -0.12F);
    }

    /** A pose of a stab: the arm along ({@code x}, {@code y}, {@code z}), the point {@code tip} up, the shoulder pushed. */
    private static CombatPose stab(CombatPose g, Move move, double x, double y, double z, double tip, float push) {
        CombatPose p = g.copy().dir(RIGHT_ARM, x, y, z).dir(RIGHT_BLADE, -0.03D, 0.05D + tip * 0.5D, 1.0D)
                .set(RIGHT_WEIGHT, 1.0F).set(RIGHT_PUSH, push);
        if (move.twoHanded) {
            p.set(LEFT_GRIP, 0.0F).set(LEFT_WEIGHT, 1.0F).dir(LEFT_ARM, 0.3D, -0.7D + z * 0.2D, 0.25D + z * 0.45D)
                    .dir(LEFT_BLADE, p.dir(RIGHT_BLADE)).set(LEFT_PUSH, push * 0.4F);
        } else {
            p.set(LEFT_GRIP, 0.0F).set(LEFT_WEIGHT, 0.85F).dir(LEFT_ARM, -0.45D, -0.75D, 0.2D - z * 0.5D).dir(LEFT_BLADE, 0.0D, 0.0D, 1.0D);
        }
        return p;
    }

    private static void spin(Keys keys, Move move, CombatPose g) {
        float a = windUp(move);
        float d = move.duration;
        float turns = move.hits.length > 1 ? 2.0F : 1.0F;
        CombatPose antic = whirl(g, move, 0.6D, -0.4D, 0.35D);
        antic.set(YAW, -14.0F).set(LEAN, 0.2F).set(LUNGE, 0.6F);
        keys.at(a * 0.45F, antic);
        // coiled the other way before going round
        CombatPose wind = whirl(g, move, 0.85D, -0.15D, -0.45D);
        wind.set(YAW, -48.0F).set(LEAN, 0.22F).set(TWIST, 0.5F).set(LUNGE, 0.85F).set(RIGHT_LEG, 0.55F).set(LEFT_LEG, -0.5F);
        keys.at(a, wind, true);
        // round and round: fastest in the middle of the strike
        float go = d - 3.2F - a;
        float full = 360.0F * turns;
        float[] along = turns > 1.0F ? new float[]{0.16F, 0.34F, 0.52F, 0.7F, 0.87F} : new float[]{0.2F, 0.42F, 0.66F, 0.86F};
        float[] share = turns > 1.0F ? new float[]{0.1F, 0.32F, 0.56F, 0.78F, 0.93F} : new float[]{0.17F, 0.52F, 0.8F, 0.95F};
        for (int i = 0; i < along.length; i++) {
            boolean even = i % 2 == 0;
            CombatPose round = whirl(g, move, 0.88D, even ? -0.1D : -0.28D, 0.3D);
            round.set(YAW, full * share[i]).set(LEAN, even ? 0.16F : 0.24F).set(TWIST, -0.2F).set(LUNGE, 0.75F)
                    .set(LIFT, even ? 0.12F : 0.04F).set(RIGHT_LEG, even ? -0.45F : 0.2F).set(LEFT_LEG, even ? 0.2F : -0.45F).set(SPREAD, 0.22F);
            keys.at(a + go * along[i], round);
        }
        CombatPose follow = whirl(g, move, 0.55D, -0.5D, 0.7D);
        follow.set(YAW, full + 24.0F).set(LEAN, 0.28F).set(TWIST, -0.45F).set(LUNGE, 1.0F).set(RIGHT_LEG, -0.55F).set(LEFT_LEG, 0.5F);
        keys.at(d - 2.6F, follow);
        keys.at(d - 1.2F, CombatPose.lerp(follow, g, 0.6F).set(YAW, full - 5.0F));
        home(keys, move, g, full);
    }

    private static CombatPose whirl(CombatPose g, Move move, double x, double y, double z) {
        Vec3 blade = new Vec3(x * 0.5D, 0.0D, Math.max(0.35D, z + 0.55D)).normalize();
        CombatPose p = g.copy().dir(RIGHT_ARM, x, y, z).dir(RIGHT_BLADE, blade).set(RIGHT_WEIGHT, 1.0F);
        if (move.twoHanded) {
            p.set(LEFT_GRIP, 1.0F).set(LEFT_WEIGHT, 1.0F).dir(LEFT_BLADE, blade);
        } else {
            p.set(LEFT_GRIP, 0.0F).set(LEFT_WEIGHT, 0.85F).dir(LEFT_ARM, -0.85D, -0.3D, -0.1D).dir(LEFT_BLADE, 0.0D, 0.0D, 1.0D);
        }
        return p;
    }

    private static void punch(Keys keys, Move move, CombatPose g) {
        float a = windUp(move);
        float h = move.firstHit();
        float d = move.duration;
        // the cross (the rear hand) turns the whole body into it, the jab hardly
        float w = move == Move.CROSS ? 1.5F : 1.0F;
        CombatPose antic = fist(g, 0.28D, -0.52D, 0.5D, -0.8F);
        antic.add(TWIST, 0.12F * w).add(LEAN, 0.04F);
        keys.at(a * 0.5F, antic);
        CombatPose wind = fist(g, 0.45D, -0.55D, 0.1D, -2.0F);
        wind.set(TWIST, 0.4F * w).set(LEAN, 0.04F).set(LUNGE, 0.55F).set(YAW, 10.0F * w);
        keys.at(a, wind);
        CombatPose mid = fist(g, 0.2D, -0.25D, 0.85D, 1.2F);
        mid.set(TWIST, -0.05F).set(LEAN, 0.15F).set(LUNGE, 0.75F).set(YAW, -2.0F * w);
        keys.at(Mth.lerp(0.55F, a, h), mid);
        CombatPose hit = fist(g, -0.04D, -0.04D, 1.0D, 3.2F);
        hit.set(TWIST, -0.42F * w).set(LEAN, 0.24F).set(LUNGE, 0.9F).set(YAW, -12.0F * w).set(RIGHT_LEG, -0.28F * w).set(LEFT_LEG, -0.3F);
        keys.at(h, hit);
        CombatPose follow = hit.copy().add(RIGHT_PUSH, 0.6F).add(TWIST, -0.1F * w).add(LEAN, 0.04F);
        keys.at(h + 1.1F, follow);
        keys.at(Mth.lerp(0.45F, h + 1.1F, d), CombatPose.lerp(follow, g, 0.55F).add(RIGHT_PUSH, -0.5F));
        home(keys, move, g, 0.0F);
    }

    private static CombatPose fist(CombatPose g, double x, double y, double z, float push) {
        // the other fist stays by the chin
        return g.copy().dir(RIGHT_ARM, x, y, z).dir(RIGHT_BLADE, 0.0D, 1.0D, 0.0D).set(RIGHT_WEIGHT, 1.0F).set(RIGHT_PUSH, push)
                .set(LEFT_GRIP, 0.0F).set(LEFT_WEIGHT, 0.95F).dir(LEFT_ARM, 0.18D, -0.22D, 0.78D).dir(LEFT_BLADE, 0.0D, 1.0D, 0.0D);
    }

    private static void uppercut(Keys keys, Move move, CombatPose g) {
        float a = windUp(move);
        float h = move.firstHit();
        float d = move.duration;
        float jump = move == Move.RISING_FIST ? 0.75F : 0.12F;
        CombatPose antic = fist(g, 0.35D, -0.85D, 0.3D, 0.0F);
        antic.set(LEAN, 0.28F).set(LUNGE, 0.75F).set(TWIST, 0.3F);
        keys.at(a * 0.5F, antic);
        // crouched to spring
        CombatPose wind = fist(g, 0.42D, -0.88D, -0.3D, -1.0F);
        wind.set(LEAN, 0.46F).set(LUNGE, 1.0F).set(TWIST, 0.5F).set(YAW, 18.0F).set(RIGHT_LEG, 0.6F).set(LEFT_LEG, -0.75F).set(HEAD, 0.15F);
        keys.at(a, wind);
        CombatPose mid = fist(g, 0.24D, -0.45D, 0.88D, 1.0F);
        mid.set(LEAN, 0.16F).set(LUNGE, 0.75F).set(TWIST, 0.05F).set(LIFT, jump * 0.2F);
        keys.at(Mth.lerp(0.55F, a, h), mid);
        CombatPose hit = fist(g, 0.0D, 0.55D, 0.82D, 2.0F);
        hit.set(LEAN, -0.18F).set(LUNGE, 0.55F).set(TWIST, -0.38F).set(YAW, -16.0F).set(LIFT, jump * 0.75F).set(HEAD, -0.2F)
                .set(RIGHT_LEG, -0.2F).set(LEFT_LEG, -0.55F);
        keys.at(h, hit);
        CombatPose follow = fist(g, -0.14D, 0.98D, 0.14D, 1.4F);
        follow.set(LEAN, -0.34F).set(LUNGE, 0.6F).set(TWIST, -0.5F).set(YAW, -22.0F).set(LIFT, jump).set(HEAD, -0.3F)
                .set(RIGHT_LEG, 0.12F).set(LEFT_LEG, -0.7F);
        keys.at(h + 1.8F, follow);
        CombatPose land = CombatPose.lerp(follow, g, 0.5F).set(LIFT, 0.0F).set(LEAN, 0.2F).set(LUNGE, 0.85F);
        keys.at(Mth.lerp(0.62F, h + 1.8F, d), land);
        home(keys, move, g, 0.0F);
    }

    private static void flurry(Keys keys, Move move, CombatPose g) {
        float d = move.duration;
        CombatPose gather = g.copy().dir(RIGHT_ARM, 0.35D, -0.55D, -0.1D).dir(LEFT_ARM, -0.35D, -0.55D, -0.1D)
                .set(RIGHT_WEIGHT, 1.0F).set(LEFT_WEIGHT, 1.0F).set(LEAN, 0.3F).set(LUNGE, 0.8F).set(TWIST, 0.0F)
                .set(RIGHT_LEG, 0.35F).set(LEFT_LEG, -0.45F);
        keys.at(2.0F, gather);
        // the hands stab in turn on every hit, each from a slightly different height
        for (int i = 0; i < move.hits.length; i++) {
            boolean right = i % 2 == 0;
            double up = new double[]{-0.1D, 0.2D, -0.35D}[i % 3];
            CombatPose p = gather.copy();
            int arm = right ? RIGHT_ARM : LEFT_ARM;
            int other = right ? LEFT_ARM : RIGHT_ARM;
            double side = right ? 1.0D : -1.0D;
            p.dir(arm, 0.02D * side, up, 1.0D).dir(right ? RIGHT_BLADE : LEFT_BLADE, 0.0D, up * 0.3D, 1.0D)
                    .dir(other, -0.2D * side, -0.65D, 0.05D).dir(right ? LEFT_BLADE : RIGHT_BLADE, 0.0D, 0.6D, 0.8D)
                    .set(right ? RIGHT_PUSH : LEFT_PUSH, 3.0F).set(right ? LEFT_PUSH : RIGHT_PUSH, -1.0F)
                    .set(TWIST, right ? -0.28F : 0.28F).set(LEAN, 0.24F + (float) up * 0.2F)
                    .set(RIGHT_LEG, right ? -0.35F : 0.2F).set(LEFT_LEG, right ? 0.2F : -0.5F);
            keys.at(move.hits[i], p);
        }
        // both blades flung out wide at the end
        CombatPose fling = gather.copy().dir(RIGHT_ARM, 0.85D, -0.3D, 0.4D).dir(RIGHT_BLADE, 0.9D, 0.1D, 0.4D)
                .dir(LEFT_ARM, -0.85D, -0.3D, 0.4D).dir(LEFT_BLADE, -0.9D, 0.1D, 0.4D).set(LEAN, 0.05F);
        keys.at(d - 2.2F, fling);
        home(keys, move, g, 0.0F);
    }

    private static void roll(Keys keys, Move move, CombatPose g) {
        float d = move.duration;
        CombatPose tuck = g.copy().dir(RIGHT_ARM, 0.2D, -0.3D, 0.9D).dir(LEFT_ARM, -0.2D, -0.3D, 0.9D)
                .set(RIGHT_WEIGHT, 1.0F).set(LEFT_WEIGHT, 1.0F).set(RIGHT_GRIP, 0.0F).set(LEFT_GRIP, 0.0F)
                .set(LUNGE, 1.0F).set(RIGHT_LEG, -1.45F).set(LEFT_LEG, -1.2F).set(SPREAD, 0.05F).set(HEAD, 0.65F).set(LEAN, 0.15F)
                .set(TWIST, 0.0F);
        // a dip the other way, over, a little past upright, and settled
        keys.at(d * 0.12F, CombatPose.lerp(g, tuck, 0.45F).set(TUMBLE, -14.0F));
        keys.at(d * 0.28F, tuck.copy().set(TUMBLE, 62.0F));
        keys.at(d * 0.48F, tuck.copy().set(TUMBLE, 190.0F));
        keys.at(d * 0.66F, tuck.copy().set(TUMBLE, 300.0F));
        keys.at(d * 0.84F, CombatPose.lerp(tuck, g, 0.55F).set(TUMBLE, 368.0F).set(LUNGE, 1.0F).set(RIGHT_LEG, 0.5F).set(LEFT_LEG, -0.7F));
        home(keys, move, g, 0.0F);
        keys.poses.get(keys.poses.size() - 1).set(TUMBLE, 360.0F);
    }

    private static void step(Keys keys, Move move, CombatPose g) {
        float d = move.duration;
        CombatPose low = g.copy().dir(RIGHT_ARM, 0.4D, -0.8D, 0.3D).dir(LEFT_ARM, -0.4D, -0.8D, 0.3D)
                .set(RIGHT_WEIGHT, 0.8F).set(LEFT_WEIGHT, 0.8F).set(RIGHT_GRIP, 0.0F).set(LEFT_GRIP, 0.0F).set(LUNGE, 1.0F);
        keys.at(d * 0.16F, low.copy().set(TUMBLE, -7.0F).set(RIGHT_LEG, 0.4F).set(LEFT_LEG, -0.45F));
        keys.at(d * 0.42F, low.copy().set(TUMBLE, 19.0F).set(LIFT, 0.14F).set(RIGHT_LEG, -0.75F).set(LEFT_LEG, 0.6F));
        keys.at(d * 0.7F, low.copy().set(TUMBLE, 7.0F).set(RIGHT_LEG, -0.25F).set(LEFT_LEG, 0.3F));
        keys.at(d * 0.86F, CombatPose.lerp(low, g, 0.7F).set(TUMBLE, -4.0F));
        home(keys, move, g, 0.0F);
    }
}
