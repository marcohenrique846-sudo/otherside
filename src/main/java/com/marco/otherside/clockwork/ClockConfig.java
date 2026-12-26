package com.marco.otherside.clockwork;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 1.94.0: every number of the clockwork (config file {@code otherside-corda.toml}; the server's are the ones that count, and
 * are sent to the players who join it). As the design document says, they are a place to start balancing from.
 */
public final class ClockConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static final ModConfigSpec.DoubleValue[] SPRING_TORQUE = new ModConfigSpec.DoubleValue[SpringTier.values().length];
    static final ModConfigSpec.DoubleValue[] SPRING_TURNS = new ModConfigSpec.DoubleValue[SpringTier.values().length];
    static final ModConfigSpec.DoubleValue[] MACHINE_TORQUE = new ModConfigSpec.DoubleValue[MachineKind.values().length];
    static final ModConfigSpec.DoubleValue[] MACHINE_TURNS = new ModConfigSpec.DoubleValue[MachineKind.values().length];
    static final ModConfigSpec.IntValue[] MACHINE_TICKS = new ModConfigSpec.IntValue[MachineKind.values().length];
    public static final ModConfigSpec.IntValue[] PENDULUM = new ModConfigSpec.IntValue[3];

    static {
        BUILDER.comment("Springs: energy = torque x turns").push("springs");
        for (SpringTier tier : SpringTier.values()) {
            SPRING_TORQUE[tier.ordinal()] = BUILDER.defineInRange(tier.id + "_torque", tier.torque, 0.25D, 1024.0D);
            SPRING_TURNS[tier.ordinal()] = BUILDER.defineInRange(tier.id + "_turns", tier.turns, 1.0D, 100000.0D);
        }
        BUILDER.pop().comment("Generators: torque, and energy a second").push("generators");
    }

    public static final ModConfigSpec.DoubleValue CRANK_TORQUE = BUILDER.defineInRange("hand_crank_torque", 1.0D, 0.25D, 1024.0D);
    public static final ModConfigSpec.DoubleValue CRANK_ENERGY = BUILDER.defineInRange("hand_crank_energy", 4.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.DoubleValue WHEEL_TORQUE = BUILDER.defineInRange("water_wheel_torque", 2.0D, 0.25D, 1024.0D);
    public static final ModConfigSpec.DoubleValue WHEEL_ENERGY = BUILDER.defineInRange("water_wheel_energy", 16.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.DoubleValue MILL_TORQUE_MIN = BUILDER.comment("The windmill goes from the least to the most with its height and the weather")
            .defineInRange("windmill_torque_least", 1.0D, 0.25D, 1024.0D);
    public static final ModConfigSpec.DoubleValue MILL_TORQUE_MAX = BUILDER.defineInRange("windmill_torque_most", 4.0D, 0.25D, 1024.0D);
    public static final ModConfigSpec.DoubleValue MILL_ENERGY_MIN = BUILDER.defineInRange("windmill_energy_least", 8.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.DoubleValue MILL_ENERGY_MAX = BUILDER.defineInRange("windmill_energy_most", 24.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.DoubleValue FURNACE_TORQUE = BUILDER.defineInRange("expansion_furnace_torque", 8.0D, 0.25D, 1024.0D);
    public static final ModConfigSpec.DoubleValue FURNACE_ENERGY = BUILDER.defineInRange("expansion_furnace_energy", 64.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.IntValue FURNACE_WATER = BUILDER.comment("Water the expansion furnace drinks a second (a bucket: 1000)")
            .defineInRange("expansion_furnace_water", 20, 0, 4000);

    static {
        BUILDER.pop().comment("Shafts and gears").push("shafts");
    }

    public static final ModConfigSpec.IntValue SHAFT_FREE = BUILDER.comment("Blocks a shaft goes without loss; each further stretch of this length loses some")
            .defineInRange("free_length", 16, 1, 512);
    public static final ModConfigSpec.DoubleValue SHAFT_LOSS = BUILDER.defineInRange("loss_each_stretch", 0.05D, 0.0D, 1.0D);
    public static final ModConfigSpec.DoubleValue GEAR_RATIO = BUILDER.comment("What the reduction gear multiplies the torque by (and divides the turns by)")
            .defineInRange("reduction", 2.0D, 1.0D, 64.0D);

    static {
        BUILDER.pop().comment("Counterweight: energy = weight x height").push("counterweight");
    }

    public static final ModConfigSpec.DoubleValue WEIGHT_STONE = BUILDER.defineInRange("stone_weight", 8.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.DoubleValue WEIGHT_IRON = BUILDER.defineInRange("iron_weight", 32.0D, 0.0D, 10000.0D);
    public static final ModConfigSpec.IntValue WEIGHT_DROP = BUILDER.comment("The farthest it hangs").defineInRange("longest_drop", 24, 1, 256);

    static {
        BUILDER.pop().comment("Control").push("control");
        String[] names = {"short", "medium", "long"};
        int[] ticks = {10, 20, 40};
        for (int i = 0; i < 3; i++) {
            PENDULUM[i] = BUILDER.defineInRange("pendulum_" + names[i] + "_ticks", ticks[i], 2, 1200);
        }
    }

    public static final ModConfigSpec.DoubleValue PULSE_ENERGY = BUILDER.comment("What each beat of the escapement costs").defineInRange("pulse_energy", 1.0D, 0.0D, 1000.0D);
    public static final ModConfigSpec.DoubleValue BELL_AT = BUILDER.comment("The end bell rings at this part of the turns").defineInRange("bell_at", 0.10D, 0.0D, 1.0D);

    static {
        BUILDER.pop().comment("Machines: each operation spends least torque x turns").push("machines");
        for (MachineKind kind : MachineKind.values()) {
            MACHINE_TORQUE[kind.ordinal()] = BUILDER.defineInRange(kind.id + "_torque", kind.torque, 0.25D, 1024.0D);
            MACHINE_TURNS[kind.ordinal()] = BUILDER.defineInRange(kind.id + "_turns", kind.turns, 0.0D, 10000.0D);
            MACHINE_TICKS[kind.ordinal()] = BUILDER.defineInRange(kind.id + "_ticks", kind.ticks, 1, 12000);
        }
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
    public static final String FILE = "otherside-corda.toml";

    private ClockConfig() {
    }

    /** The number set (before the file is read, in the title screen for one: the one it starts from). */
    public static double of(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int of(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
