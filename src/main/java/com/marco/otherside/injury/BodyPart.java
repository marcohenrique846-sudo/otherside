package com.marco.otherside.injury;

/**
 * The parts of the body a blow can wound in the combat mode (see {@link Injuries}), from the top down. {@code low} and
 * {@code high} are where on the body (0 the soles, 1 the top of the head) a blow lands on it.
 */
public enum BodyPart {
    HEAD("head", 0.8F, 1.01F),
    TORSO("torso", 0.5F, 0.8F),
    ARMS("arms", 0.45F, 0.8F),
    LEGS("legs", 0.15F, 0.5F),
    FEET("feet", -0.01F, 0.15F);

    public static final BodyPart[] ALL = values();

    public final String key;
    public final float low;
    public final float high;

    BodyPart(String key, float low, float high) {
        this.key = key;
        this.low = low;
        this.high = high;
    }

    public static BodyPart byIndex(int i) {
        return ALL[Math.floorMod(i, ALL.length)];
    }

    /**
     * The part a blow landing at {@code height} (0 the soles, 1 the top of the head) wounds; between the shoulders and
     * the hips, {@code roll} (0 to 1) picks the arms or the torso.
     */
    public static BodyPart at(float height, float roll) {
        if (height >= HEAD.low) {
            return HEAD;
        }
        if (height >= TORSO.low) {
            return roll < 0.4F ? ARMS : TORSO;
        }
        if (height >= LEGS.low) {
            return LEGS;
        }
        return FEET;
    }
}
