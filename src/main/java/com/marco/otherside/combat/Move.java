package com.marco.otherside.combat;

/**
 * One blow (or dodge) of the combat mode: how long it takes, the ticks it strikes on, how far and how wide it reaches,
 * what it multiplies the attacker's damage by, the stamina it costs, how far it carries the attacker forward and how
 * hard it throws the ones it hits. {@link Anim} tells the client how to pose the body ({@code angle}: where a slash
 * comes from, seen from behind: 0 from the right going left, 180 from the left going right, 90 from above, 270 from
 * below).
 */
public enum Move {
    // fists
    JAB(Anim.PUNCH, 0, false, false, 8, new int[]{3}, 2.6F, 70, 1.0F, 0.6F, 0.15F, 0.3F),
    CROSS(Anim.PUNCH, 0, false, true, 8, new int[]{3}, 2.6F, 70, 1.1F, 0.6F, 0.15F, 0.3F),
    HOOK(Anim.UPPERCUT, 0, false, false, 12, new int[]{5}, 2.6F, 80, 1.4F, 1.0F, 0.2F, 0.6F),
    // any sword
    SWORD_1(Anim.SLASH, 20, false, false, 10, new int[]{4}, 3.0F, 110, 1.0F, 1.0F, 0.2F, 0.35F),
    SWORD_2(Anim.SLASH, 200, false, false, 10, new int[]{4}, 3.0F, 110, 1.05F, 1.0F, 0.2F, 0.35F),
    SWORD_3(Anim.SLASH, 90, false, false, 13, new int[]{6}, 3.0F, 90, 1.35F, 1.4F, 0.3F, 0.6F),
    // any axe
    AXE_1(Anim.SLASH, 60, false, false, 14, new int[]{7}, 3.0F, 100, 1.15F, 1.5F, 0.2F, 0.5F),
    AXE_2(Anim.SLASH, 110, false, false, 16, new int[]{8}, 3.0F, 100, 1.4F, 1.8F, 0.25F, 0.8F),
    // the Longsword: wide two-handed cuts
    LONGSWORD_1(Anim.SLASH, 15, true, false, 12, new int[]{5}, 3.4F, 130, 1.0F, 1.2F, 0.25F, 0.4F),
    LONGSWORD_2(Anim.SLASH, 195, true, false, 12, new int[]{5}, 3.4F, 130, 1.1F, 1.2F, 0.25F, 0.4F),
    LONGSWORD_3(Anim.SLASH, 95, true, false, 15, new int[]{7}, 3.4F, 100, 1.5F, 1.6F, 0.35F, 0.7F),
    // the Greatsword: slow sweeps all around the front, then a smash into the ground
    GREATSWORD_1(Anim.SLASH, 10, true, false, 17, new int[]{8}, 3.8F, 170, 1.0F, 2.0F, 0.2F, 0.6F),
    GREATSWORD_2(Anim.SLASH, 190, true, false, 17, new int[]{8}, 3.8F, 170, 1.15F, 2.0F, 0.2F, 0.6F),
    GREATSWORD_3(Anim.SMASH, 90, true, false, 22, new int[]{11}, 3.8F, 360, 1.8F, 2.6F, 0.3F, 1.0F),
    // the Spear: long thrusts, then a sweep all around
    SPEAR_1(Anim.THRUST, 0, true, false, 11, new int[]{5}, 4.6F, 35, 1.0F, 1.0F, 0.3F, 0.4F),
    SPEAR_2(Anim.THRUST, 0, true, false, 11, new int[]{5}, 4.6F, 35, 1.1F, 1.0F, 0.3F, 0.4F),
    SPEAR_3(Anim.SPIN, 0, true, false, 16, new int[]{8}, 4.0F, 360, 1.25F, 1.6F, 0.1F, 0.7F),
    // the Daggers: quick cuts and stabs with one hand, then the other
    DAGGERS_1(Anim.SLASH, 30, false, false, 6, new int[]{2}, 2.6F, 90, 1.0F, 0.5F, 0.15F, 0.15F),
    DAGGERS_2(Anim.SLASH, 210, false, true, 6, new int[]{2}, 2.6F, 90, 1.0F, 0.5F, 0.15F, 0.15F),
    DAGGERS_3(Anim.THRUST, 0, false, false, 7, new int[]{3}, 2.8F, 40, 1.05F, 0.5F, 0.2F, 0.15F),
    DAGGERS_4(Anim.THRUST, 0, false, true, 7, new int[]{3}, 2.8F, 40, 1.05F, 0.5F, 0.2F, 0.15F),
    DAGGERS_5(Anim.SLASH, 80, false, false, 10, new int[]{4}, 2.8F, 110, 1.4F, 0.8F, 0.25F, 0.4F),
    // the skills' blows
    DASH_STRIKE(Anim.SLASH, 0, false, false, 12, new int[]{4}, 3.2F, 120, 1.4F, 1.5F, 0.9F, 0.6F),
    AIR_STRIKE(Anim.SMASH, 90, false, false, 14, new int[]{7}, 3.0F, 360, 1.8F, 1.5F, 0.0F, 0.8F),
    FINISHER(Anim.SPIN, 0, false, false, 16, new int[]{7}, 3.4F, 360, 1.6F, 2.0F, 0.2F, 0.9F),
    // the weapons' specials (filling the fury bar)
    RISING_FIST(Anim.UPPERCUT, 0, false, false, 14, new int[]{6}, 2.8F, 90, 2.0F, 0.0F, 0.4F, 0.4F),
    PIERCING_LUNGE(Anim.THRUST, 0, false, false, 14, new int[]{6}, 4.2F, 40, 2.2F, 0.0F, 1.0F, 0.8F),
    CLEAVER(Anim.SMASH, 90, false, false, 20, new int[]{10}, 3.5F, 120, 2.4F, 0.0F, 0.3F, 1.0F),
    WHIRLWIND(Anim.SPIN, 0, true, false, 20, new int[]{6, 10, 14}, 3.6F, 360, 1.0F, 0.0F, 0.3F, 0.4F),
    EARTHQUAKE(Anim.SMASH, 90, true, false, 26, new int[]{16}, 5.0F, 360, 2.5F, 0.0F, 0.5F, 1.2F),
    STORM_CHARGE(Anim.THRUST, 0, true, false, 18, new int[]{4, 7, 10, 13}, 2.6F, 360, 0.8F, 0.0F, 1.4F, 0.5F),
    BLADE_STORM(Anim.FLURRY, 0, false, false, 24, new int[]{4, 6, 8, 10, 12, 14, 16, 18, 20}, 2.8F, 120, 0.45F, 0.0F, 0.1F, 0.05F),
    // the dodges (no blow: their ticks without damage)
    ROLL(Anim.ROLL, 0, false, false, 12, new int[0], 0.0F, 0, 0.0F, 3.0F, 0.85F, 0.0F),
    STEP(Anim.STEP, 0, false, false, 7, new int[0], 0.0F, 0, 0.0F, 2.0F, 0.65F, 0.0F);

    /** How the client poses the body for a move. */
    public enum Anim {
        SLASH, THRUST, SMASH, SPIN, PUNCH, UPPERCUT, FLURRY, ROLL, STEP
    }

    public final Anim anim;
    public final float angle;
    public final boolean twoHanded;
    /** Struck with the other hand (the daggers' and the fists' second blows). */
    public final boolean offHand;
    public final int duration;
    public final int[] hits;
    public final float reach;
    /** How wide it reaches, in degrees (360: all around). */
    public final float arc;
    public final float damage;
    public final float stamina;
    /** How fast it carries the attacker forward (blocks a tick, at the start). */
    public final float lunge;
    public final float knockback;

    Move(Anim anim, float angle, boolean twoHanded, boolean offHand, int duration, int[] hits, float reach, float arc,
         float damage, float stamina, float lunge, float knockback) {
        this.anim = anim;
        this.angle = angle;
        this.twoHanded = twoHanded;
        this.offHand = offHand;
        this.duration = duration;
        this.hits = hits;
        this.reach = reach;
        this.arc = arc;
        this.damage = damage;
        this.stamina = stamina;
        this.lunge = lunge;
        this.knockback = knockback;
    }

    public boolean dodge() {
        return this.anim == Anim.ROLL || this.anim == Anim.STEP;
    }

    /** The first tick it strikes on (the end of its wind-up), or its length for a dodge. */
    public int firstHit() {
        return this.hits.length > 0 ? this.hits[0] : this.duration;
    }

    public static Move byIndex(int i) {
        Move[] all = values();
        return all[Math.floorMod(i, all.length)];
    }
}
