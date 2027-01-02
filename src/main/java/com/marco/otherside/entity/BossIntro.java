package com.marco.otherside.entity;

/**
 * Length of the boss intro cutscenes (client: {@code client/cutscene}). The server holds the boss's attacks
 * until the cutscene is over, so nobody gets hit while their camera is locked. Each cutscene plays once per player
 * ({@link com.marco.otherside.magic.Bestiary}): when everyone near has already watched it, the boss does not wait.
 */
public final class BossIntro {

    public static final int AGENT_B75_TICKS = 120;
    public static final int ANCIENT_BLADE_TICKS = 120;
    public static final int PORTAL_GUARDIAN_TICKS = 120;
    public static final int BONE_NIGHTMARE_TICKS = 120;
    public static final int LITTLE_ANGEL_TICKS = 150;
    public static final int SILHOUETTE_TICKS = 160;
    public static final int DUNE_GUARDIAN_TICKS = 156;
    /** From the first cow to its name, on the second great blow of its theme, and back to the player. */
    public static final int FLESH_AMALGAM_TICKS = 190;

    private BossIntro() {
    }

    /** Ticks {@code boss} holds its attacks after waking: {@code ticks}, or none if everyone near has seen {@code cutscene}. */
    public static int hold(net.minecraft.world.entity.LivingEntity boss, String cutscene, int ticks) {
        return com.marco.otherside.magic.Bestiary.introFor(boss, cutscene) ? Math.max(0, ticks) : 0;
    }
}
