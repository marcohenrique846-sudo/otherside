package com.marco.otherside.client.cutscene;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 1.72.0: the timing and the path of an island's entry animation ({@link IslandIntro}), kept apart from the drawing (client
 * only) so the tests can check it. Key poses: a little drift back (anticipation, 0–{@link #ANTICIPATION}), then the camera
 * sweeps down an arc from high over the island to the traveller's eyes (slow in, slow out) and hands the view back.
 */
public final class IntroPath {

    /** How long the whole animation lasts (ticks). */
    public static final int TICKS = 120;
    /** The drift back before the sweep (fraction of the animation). */
    public static final float ANTICIPATION = 0.08F;
    /** When the sweep reaches the eyes (fraction). */
    public static final float LANDED = 0.8F;
    /** When the title shows, and when it has gone (fractions). */
    public static final float TITLE_IN = 0.14F;
    public static final float TITLE_OUT = 0.86F;

    private IntroPath() {
    }

    /** Slow in, slow out (0..1 to 0..1). */
    public static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
    }

    /** Fast out with a little overshoot, settling (UI coming in). */
    public static float easeOutBack(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.7F * t * t * t + 1.7F * t * t;
    }

    /** Slow, then faster (UI going away). */
    public static float easeIn(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t;
    }

    /** How far along its arc the camera is at {@code t}: a touch backward first, then the sweep, then held at the eyes. */
    public static float along(float t) {
        if (t < ANTICIPATION) {
            return -0.025F * Mth.sin(t / ANTICIPATION * Mth.PI);
        }
        return ease((t - ANTICIPATION) / (LANDED - ANTICIPATION));
    }

    /** A point of the arc from {@code from} by way of {@code bend} to {@code to} (a quadratic curve; s may go a little past 0). */
    public static Vec3 arc(Vec3 from, Vec3 bend, Vec3 to, float s) {
        double u = 1.0D - s;
        return from.scale(u * u).add(bend.scale(2.0D * u * s)).add(to.scale((double) s * s));
    }

    /** How much of the view is the animation's (1) rather than the player's own (0): handed back at the end. */
    public static float blend(float t) {
        return t < 0.88F ? 1.0F : 1.0F - ease((t - 0.88F) / 0.12F);
    }

    /**
     * Where the sweep starts: out from {@code landmark} toward the arrival {@code at}, turned a little aside, {@code distance}
     * away and {@code height} up.
     */
    public static Vec3 start(Vec3 landmark, Vec3 at, double distance, double height) {
        double a = Math.atan2(at.z - landmark.z, at.x - landmark.x) - 0.6D;
        return new Vec3(landmark.x + Math.cos(a) * distance, landmark.y + height, landmark.z + Math.sin(a) * distance);
    }

    /** The bend of the arc: over and behind the arrival, a little aside, so the camera comes down onto the traveller from above. */
    public static Vec3 bend(Vec3 landmark, Vec3 at) {
        Vec3 out = new Vec3(at.x - landmark.x, 0.0D, at.z - landmark.z).normalize();
        return at.add(out.scale(10.0D)).add(out.z * 6.0D, 16.0D, -out.x * 6.0D);
    }
}
