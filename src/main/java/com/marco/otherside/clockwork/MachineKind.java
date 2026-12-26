package com.marco.otherside.clockwork;

/** 1.94.0: the machines: the least torque that moves each, the turns an operation takes, and how long it lasts unhurried. */
public enum MachineKind {
    SAWMILL("sawmill", 1.0D, 2.0D, 30),
    GRINDER("grinder", 1.0D, 4.0D, 40),
    LOOM("strap_loom", 2.0D, 4.0D, 40),
    HAMMER("forge_hammer", 4.0D, 4.0D, 40),
    PRESS("spring_press", 8.0D, 4.0D, 60);

    public final String id;
    final double torque;
    final double turns;
    final int ticks;

    MachineKind(String id, double torque, double turns, int ticks) {
        this.id = id;
        this.torque = torque;
        this.turns = turns;
        this.ticks = ticks;
    }

    public float torque() {
        return (float) ClockConfig.of(ClockConfig.MACHINE_TORQUE[this.ordinal()]);
    }

    /** What an operation spends. */
    public float energy() {
        return this.torque() * (float) ClockConfig.of(ClockConfig.MACHINE_TURNS[this.ordinal()]);
    }

    public int ticks() {
        return ClockConfig.of(ClockConfig.MACHINE_TICKS[this.ordinal()]);
    }
}
