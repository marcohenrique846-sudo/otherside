package com.marco.otherside.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The player's own "Particle settings" for the mod's visual effects (the wind's particles, water and lava, falling leaves
 * and swaying plants): {@link Level#OFF} (the default), {@link Level#OPTIMIZED} or {@link Level#DEFAULT}. It is a client
 * config ({@code otherside-client.toml}), so each player chooses for themselves and nothing goes to the server: in
 * multiplayer every player sees the effects their own way.
 */
public final class ParticleSettings {

    public enum Level {
        OFF(0.0F),
        OPTIMIZED(0.5F),
        DEFAULT(1.0F);

        /** How many of the effects' particles there are, against the full amount. */
        public final float amount;

        Level(float amount) {
            this.amount = amount;
        }

        public Component label() {
            return Component.translatable("options.otherside.particles." + this.name().toLowerCase(java.util.Locale.ROOT));
        }

        public Component tooltip() {
            return Component.translatable("options.otherside.particles." + this.name().toLowerCase(java.util.Locale.ROOT) + ".tooltip");
        }
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<Level> LEVEL = BUILDER
            .comment("The mod's visual effects (wind, water and lava, falling leaves, swaying plants): OFF, OPTIMIZED or DEFAULT")
            .translation("options.otherside.particles")
            .defineEnum("particleEffects", Level.OFF);

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Set by the dev demos (which show the effects whatever the config says). */
    public static Level forced;

    private ParticleSettings() {
    }

    public static Level level() {
        if (forced != null) {
            return forced;
        }
        return SPEC.isLoaded() ? LEVEL.get() : LEVEL.getDefault();
    }

    public static void set(Level level) {
        if (SPEC.isLoaded()) {
            LEVEL.set(level);
            LEVEL.save();
        }
    }

    /** How many of the effects' particles to make now (0: none), with the game's own particle setting too. */
    public static float amount() {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return 0.0F;
        }
        return level().amount * (status == ParticleStatus.DECREASED ? 0.5F : 1.0F);
    }
}
