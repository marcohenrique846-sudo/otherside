package com.marco.otherside.client.model;

import com.marco.otherside.entity.PlazaMerchantEntity;
import net.minecraft.util.Mth;

/**
 * 1.76.0: how a shopkeeper of the Fountain Island moves when a customer comes near (kept apart from the model so the tests
 * can pose it): a dip before uncrossing their arms, a little hop and a wave, arms opened over the counter in welcome, then
 * hands at the counter with now and then a gesture of their trade; and a wave goodbye before crossing their arms again as
 * the customer walks away. Angles are the model's (radians): a negative x lifts an arm forward, a positive z lifts the right
 * arm out to its side (the left arm's the other way).
 */
public final class MerchantPose {

    /** The ticks before the arms uncross (the dip). */
    public static final int UNCROSS = 4;
    /** The wave's ticks, then the welcome's, then they stay attentive. */
    public static final int WAVE_END = 38;
    public static final int WELCOME_END = 64;
    /** Every so many ticks a gesture of their trade, lasting {@link #GESTURE}. */
    public static final int GESTURE_EVERY = 90;
    public static final int GESTURE = 34;
    /** The ticks of the goodbye. */
    public static final int FAREWELL = 34;
    private static final float CROSSED = -0.75F;

    private MerchantPose() {
    }

    /** A pose. {@code open}: the arms are apart (else crossed, turned by {@code crossed}); {@code hop} in pixels, up. */
    public static final class Pose {
        public boolean open;
        public float crossed = CROSSED;
        public float rightX;
        public float rightZ;
        public float leftX;
        public float leftZ;
        public float lean;
        public float hop;
        public float nod;
        public float tilt;
        public float turn;
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    /** Ease out, past the mark and back. */
    private static float back(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.70158F * k * k * k + 1.70158F * k * k;
    }

    /** A bump 0 to 1 and back over [from, from + length]. */
    private static float bump(float t, float from, float length) {
        float k = (t - from) / length;
        return k <= 0.0F || k >= 1.0F ? 0.0F : Mth.sin(k * Mth.PI);
    }

    /**
     * The pose: {@code greet} ticks since a customer came near (negative: nobody), {@code farewell} ticks since they left
     * (negative: none), {@code age} the keeper's age.
     */
    public static Pose of(PlazaMerchantEntity.Shop shop, float greet, float farewell, float age) {
        Pose p = new Pose();
        if (greet >= 0.0F) {
            greet(p, shop, greet, age);
        } else if (farewell >= 0.0F && farewell < FAREWELL) {
            farewell(p, farewell);
        } else {
            // waiting, arms crossed, breathing
            p.crossed = CROSSED + Mth.sin(age * 0.08F) * 0.025F;
            if (farewell >= FAREWELL && farewell < FAREWELL + 8) {
                // the arms crossing again settle with a little bounce
                p.crossed = CROSSED + (1.0F - back((farewell - FAREWELL) / 8.0F)) * 0.3F;
            }
        }
        return p;
    }

    private static void greet(Pose p, PlazaMerchantEntity.Shop shop, float t, float age) {
        if (t < UNCROSS) {
            float k = smooth(t / UNCROSS);
            p.crossed = CROSSED + 0.3F * k;
            p.hop = -0.8F * k;
            p.lean = 0.06F * k;
            return;
        }
        p.open = true;
        float breath = Mth.sin(age * 0.09F) * 0.035F;
        // where the arms rest once all is said: toward the counter
        float restX = -0.62F + breath;
        float restZ = 0.1F + breath * 0.5F;
        if (t < WAVE_END) {
            float up = back((t - UNCROSS) / 9.0F);
            p.rightZ = Mth.lerp(up, 0.1F, 2.45F) + Mth.sin((t - 12.0F) * 0.75F) * 0.34F * smooth((t - 10.0F) / 5.0F);
            p.rightX = Mth.lerp(Math.min(1.0F, up), -0.6F, -0.18F);
            // the other arm opens a beat later
            float other = smooth((t - UNCROSS - 3.0F) / 10.0F);
            p.leftX = Mth.lerp(other, -0.6F, -0.3F);
            p.leftZ = -Mth.lerp(other, 0.1F, 0.42F);
            p.hop = -0.8F * (1.0F - smooth((t - UNCROSS) / 3.0F)) + 2.4F * bump(t, UNCROSS + 1.0F, 10.0F)
                    - 0.5F * bump(t, UNCROSS + 11.0F, 6.0F);
            p.tilt = 0.17F * smooth((t - UNCROSS) / 8.0F) * (1.0F - smooth((t - 30.0F) / 8.0F));
            p.nod = 0.35F * bump(t, 27.0F, 9.0F);
            p.lean = Mth.lerp(smooth((t - UNCROSS) / 6.0F), 0.06F, -0.04F);
            return;
        }
        // from the raised hand to the open welcome over the counter, then down to rest
        float welcome = smooth((t - WAVE_END) / 10.0F);
        float rest = smooth((t - WELCOME_END + 6.0F) / 12.0F);
        float wr = 2.45F + Mth.sin((WAVE_END - 12.0F) * 0.75F) * 0.34F;
        p.rightZ = Mth.lerp(rest, Mth.lerp(welcome, wr, 0.6F), restZ);
        p.rightX = Mth.lerp(rest, Mth.lerp(welcome, -0.18F, -1.15F), restX);
        p.leftZ = -Mth.lerp(rest, Mth.lerp(welcome, 0.42F, 0.6F), restZ);
        p.leftX = Mth.lerp(rest, Mth.lerp(welcome, -0.3F, -1.15F), restX + 0.04F);
        p.lean = Mth.lerp(rest, Mth.lerp(welcome, -0.04F, 0.16F), 0.05F);
        p.nod = 0.22F * bump(t, WAVE_END + 8.0F, 14.0F);
        if (t >= WELCOME_END) {
            float since = (t - WELCOME_END) % GESTURE_EVERY;
            float from = GESTURE_EVERY - GESTURE;
            if (since >= from) {
                gesture(p, shop, since - from);
            }
        }
    }

    /** A gesture of their trade, {@code t} ticks into it (0..{@link #GESTURE}), eased in and out of the rest. */
    private static void gesture(Pose p, PlazaMerchantEntity.Shop shop, float t) {
        float w = smooth(t / 7.0F) * (1.0F - smooth((t - (GESTURE - 8.0F)) / 8.0F));
        float rx = p.rightX;
        float rz = p.rightZ;
        float lx = p.leftX;
        float lz = p.leftZ;
        float lean = p.lean;
        switch (shop) {
            case WEAPONS, ARMORY -> {
                // a fist brought down on the counter, twice
                float hit = Math.max(bump(t, 6.0F, 10.0F), bump(t, 18.0F, 10.0F));
                rx = Mth.lerp(hit, -0.75F, -2.1F);
                rz = 0.12F;
                lx = -0.55F;
                lean = 0.1F + (1.0F - hit) * 0.08F;
                p.nod += 0.15F * w * (1.0F - hit);
            }
            case MAGIC -> {
                // both hands raised, drawing circles in the air
                rx = -2.1F + Mth.sin(t * 0.5F) * 0.28F;
                lx = -2.1F + Mth.sin(t * 0.5F + Mth.PI) * 0.28F;
                rz = 0.55F + Mth.cos(t * 0.5F) * 0.25F;
                lz = -0.55F + Mth.cos(t * 0.5F) * 0.25F;
                lean = -0.08F;
                p.nod -= 0.22F * w;
            }
            case EXPLORER -> {
                // a hand shading the eyes, looking one way and the other
                rx = -2.45F;
                rz = -0.42F;
                lx = -0.35F;
                lz = -0.25F;
                p.turn = Mth.sin(t / GESTURE * Mth.TWO_PI) * 0.7F * w;
                lean = 0.12F;
            }
            case APOTHECARY, CLINIC -> {
                // rubbing their hands together
                float rub = Mth.sin(t * 1.1F) * 0.16F;
                rx = -1.2F + rub;
                lx = -1.2F - rub;
                rz = -0.42F;
                lz = 0.42F;
                lean = 0.13F;
                p.tilt += Mth.sin(t * 0.25F) * 0.12F * w;
            }
            case FOOD -> {
                // both arms offering what is on the counter
                float offer = Mth.sin(t * 0.3F) * 0.15F;
                rx = -1.5F + offer;
                lx = -1.5F + offer;
                rz = 0.75F;
                lz = -0.75F;
                lean = -0.06F;
                p.hop += 1.0F * w * Math.abs(Mth.sin(t * 0.3F));
            }
            case RECEPTION -> {
                // a hand held out to welcome, then laid on the counter's bell
                float bell = Math.max(bump(t, 8.0F, 8.0F), bump(t, 20.0F, 8.0F));
                rx = Mth.lerp(bell, -1.9F, -0.9F);
                rz = 0.35F;
                lx = -0.7F;
                lz = -0.2F;
                lean = 0.05F;
                p.nod += 0.2F * w;
            }
            case BAKERY -> {
                // kneading dough
                float knead = Mth.sin(t * 0.7F) * 0.25F;
                rx = -1.1F + knead;
                lx = -1.1F - knead;
                rz = 0.25F;
                lz = -0.25F;
                lean = 0.18F;
                p.nod += 0.12F * w;
            }
            case BAR -> {
                // wiping a glass, round and round
                rx = -1.25F + Mth.sin(t * 0.6F) * 0.2F;
                rz = -0.3F + Mth.cos(t * 0.6F) * 0.2F;
                lx = -1.0F;
                lz = 0.3F;
                lean = 0.08F;
                p.tilt += Mth.sin(t * 0.2F) * 0.1F * w;
            }
            case SWEETS -> {
                // holding up a sweet to show it, and a little hop
                rx = -2.3F + Mth.sin(t * 0.35F) * 0.12F;
                rz = 0.2F;
                lx = -0.4F;
                lz = -0.3F;
                lean = -0.1F;
                p.hop += 0.8F * w * Math.abs(Mth.sin(t * 0.4F));
            }
            case TECH, SCRAPPER -> {
                // tinkering: one hand and then the other, quickly
                rx = -1.15F + Math.max(0.0F, Mth.sin(t * 1.4F)) * -0.4F;
                lx = -1.15F + Math.max(0.0F, -Mth.sin(t * 1.4F)) * -0.4F;
                rz = -0.1F;
                lz = 0.1F;
                lean = 0.2F;
                p.nod += 0.2F * w;
            }
        }
        p.rightX = Mth.lerp(w, p.rightX, rx);
        p.rightZ = Mth.lerp(w, p.rightZ, rz);
        p.leftX = Mth.lerp(w, p.leftX, lx);
        p.leftZ = Mth.lerp(w, p.leftZ, lz);
        p.lean = Mth.lerp(w, p.lean, lean);
    }

    private static void farewell(Pose p, float t) {
        if (t >= FAREWELL - 6) {
            // back to crossing them
            p.crossed = CROSSED + 0.3F;
            p.lean = 0.0F;
            return;
        }
        p.open = true;
        float up = back(t / 8.0F) * (1.0F - smooth((t - 20.0F) / 8.0F));
        p.rightZ = Mth.lerp(up, 0.1F, 2.5F) + Mth.sin(t * 0.8F) * 0.3F * up;
        p.rightX = Mth.lerp(Mth.clamp(up, 0.0F, 1.0F), -0.62F, -0.2F);
        p.leftX = -0.62F;
        p.leftZ = -0.1F;
        p.nod = 0.2F * bump(t, 14.0F, 10.0F);
        p.tilt = 0.1F * Mth.clamp(up, 0.0F, 1.0F);
    }
}
