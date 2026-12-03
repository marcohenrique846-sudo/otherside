package com.marco.otherside.cyber;

import java.util.Locale;

/**
 * The cyber-human's implants, one per part of the body ({@link Part}), put in at the Surgery Table. The first one
 * makes the player a cyber-human; taking the last one out makes them human again.
 */
public enum Implant {
    /** Eyes: sees in the dark, and the creature looked at shows its name and health. */
    CYBER_OPTICS(Part.EYES),
    /** Nervous system: the Neural Accelerator (key B) slows the world around for a few seconds. */
    NEURAL_ACCELERATOR(Part.NERVES),
    /** Arms: stronger blows and faster mining. */
    HYDRAULIC_ARMS(Part.ARMS),
    /** Torso: plates under the skin, armor that is always worn. */
    SUBDERMAL_PLATING(Part.TORSO),
    /** Legs: higher jumps and softer falls. */
    REINFORCED_TENDONS(Part.LEGS),
    /** Eyes (1.83.0): hold R to scan the creatures in sight and see in the dark. Takes the optics' place. */
    SCANNER_EYE(Part.EYES),
    /** Chest (1.83.0): on death, a little robot to survive as until the body grows back (see {@link Rebirth}). */
    REBIRTH_CORE(Part.CHEST);

    /** The parts of the body an implant goes in (the Surgery Table's slots). */
    public enum Part {
        EYES, NERVES, ARMS, TORSO, LEGS, CHEST;

        public String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public final Part part;

    Implant(Part part) {
        this.part = part;
    }

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public static Implant byIndex(int i) {
        Implant[] all = values();
        return all[Math.floorMod(i, all.length)];
    }

    /** The implant that goes in {@code part}. */
    public static Implant of(Part part) {
        for (Implant implant : values()) {
            if (implant.part == part) {
                return implant;
            }
        }
        throw new IllegalArgumentException(part.name());
    }
}
