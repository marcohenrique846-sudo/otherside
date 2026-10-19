package com.marco.otherside.entity;

/**
 * Length of the boss intro cutscenes (client: {@code client/cutscene}). The server holds the boss's attacks
 * until the cutscene is over, so nobody gets hit while their camera is locked.
 */
public final class BossIntro {

    public static final int AGENT_B75_TICKS = 120;
    public static final int ANCIENT_BLADE_TICKS = 120;
    public static final int PORTAL_GUARDIAN_TICKS = 120;
    public static final int BONE_NIGHTMARE_TICKS = 120;

    private BossIntro() {
    }
}
