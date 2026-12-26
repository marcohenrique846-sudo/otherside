package com.marco.otherside.clockwork;

import net.minecraft.util.StringRepresentable;

/** 1.94.0: what a spring is made of: its strength (torque) and how many turns it holds. Energy = torque x turns. */
public enum SpringTier implements StringRepresentable {
    WOOD("wood", 1.0D, 64.0D, 0xFFB98A52),
    COPPER("copper", 2.0D, 128.0D, 0xFFE07B4F),
    STEEL("steel", 4.0D, 256.0D, 0xFFA9B6C4),
    ALLOY("alloy", 8.0D, 512.0D, 0xFF8F7BE0);

    public final String id;
    final double torque;
    final double turns;
    public final int color;

    SpringTier(String id, double torque, double turns, int color) {
        this.id = id;
        this.torque = torque;
        this.turns = turns;
        this.color = color;
    }

    public float torque() {
        return (float) ClockConfig.of(ClockConfig.SPRING_TORQUE[this.ordinal()]);
    }

    public float turns() {
        return (float) ClockConfig.of(ClockConfig.SPRING_TURNS[this.ordinal()]);
    }

    public float energy() {
        return this.torque() * this.turns();
    }

    @Override
    public String getSerializedName() {
        return this.id;
    }
}
