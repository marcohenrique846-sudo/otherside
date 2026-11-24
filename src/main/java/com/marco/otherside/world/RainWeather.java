package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * How hard it rains (1.52.0). Each time it starts raining in the Overworld the rain is given a strength: light (a drizzle:
 * thinner and quieter, the sky only a little grey), medium (the game's own rain) or heavy (a downpour: dense slanting
 * sheets of rain, the air thick and grey, splashes everywhere, louder). A thunderstorm is always heavy. It only shows on
 * the clients ({@code client.RainClient}). {@code /weather rain light|medium|heavy [duration]} makes it rain that way.
 */
public final class RainWeather {

    public enum Strength {
        LIGHT(0.15F), MEDIUM(0.4F), HEAVY(0.85F);

        /**
         * 1.53.0: how hard the wind blows in a rain this strong (0..1; the stronger the rain, the more wind): it slants the
         * rain and carries the falling leaves ({@code client.WindClient}).
         */
        public final float wind;

        Strength(float wind) {
            this.wind = wind;
        }

        public String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        public static Strength of(int ordinal) {
            return values()[Mth.clamp(ordinal, 0, values().length - 1)];
        }
    }

    /** Out of 100: how often a rain is light, and light or medium (the rest is heavy). */
    public static final int LIGHT_CHANCE = 40;
    public static final int MEDIUM_CHANCE = 80;
    private static final String DATA = "otherside_rain";

    /** Client: receives the rain's strength (set by the client setup). */
    public static Consumer<Sync> clientRain = payload -> {
    };

    private RainWeather() {
    }

    /** The Overworld's rain, saved with it. */
    public static final class Data extends SavedData {
        public Strength strength = Strength.MEDIUM;
        boolean wasRaining;
        boolean wasThundering;

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data data = new Data();
            data.strength = Strength.of(tag.getInt("Strength"));
            data.wasRaining = tag.getBoolean("WasRaining");
            data.wasThundering = tag.getBoolean("WasThundering");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("Strength", this.strength.ordinal());
            tag.putBoolean("WasRaining", this.wasRaining);
            tag.putBoolean("WasThundering", this.wasThundering);
            return tag;
        }
    }

    private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

    public static Data data(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA);
    }

    /** Server to client: how hard it rains (the client shows it only while it rains). */
    public record Sync(int strength) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "rain"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec(
                (p, buf) -> buf.writeVarInt(p.strength), buf -> new Sync(buf.readVarInt()));

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Sync.TYPE, Sync.CODEC,
                (payload, context) -> clientRain.accept(payload)));
        NeoForge.EVENT_BUS.addListener(RainWeather::onLevelTick);
        NeoForge.EVENT_BUS.addListener(RainWeather::registerCommands);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncTo(e.getEntity()));
    }

    /** A strength for a new rain: thunder is always heavy, else light, medium or heavy by chance. */
    public static Strength pick(RandomSource random, boolean thunder) {
        if (thunder) {
            return Strength.HEAVY;
        }
        int roll = random.nextInt(100);
        return roll < LIGHT_CHANCE ? Strength.LIGHT : roll < MEDIUM_CHANCE ? Strength.MEDIUM : Strength.HEAVY;
    }

    public static Strength strength(MinecraftServer server) {
        return data(server.overworld()).strength;
    }

    /** Sets the strength now (it keeps it until the rain ends). */
    public static void set(ServerLevel overworld, Strength strength) {
        Data data = data(overworld);
        data.strength = strength;
        data.wasRaining = overworld.getLevelData().isRaining();
        data.wasThundering = overworld.getLevelData().isThundering();
        data.setDirty();
        syncAll(overworld.getServer());
        // a fresh rain comes from a way of its own, unless a wind is already blowing
        if (!WindWeather.isWindy(overworld.getServer())) {
            WindWeather.turn(overworld, overworld.random.nextFloat() * 360.0F);
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Data data = data(level);
        boolean raining = level.getLevelData().isRaining();
        boolean thundering = raining && level.getLevelData().isThundering();
        if (raining && !data.wasRaining) {
            set(level, pick(level.random, thundering));
        } else if (thundering && !data.wasThundering && data.strength != Strength.HEAVY) {
            // a storm breaking in a rain that was already falling
            set(level, Strength.HEAVY);
        } else if (raining != data.wasRaining || thundering != data.wasThundering) {
            data.wasRaining = raining;
            data.wasThundering = thundering;
            data.setDirty();
        }
    }

    private static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncTo(player);
        }
    }

    private static void syncTo(Player player) {
        if (!(player instanceof ServerPlayer sp) || sp.connection == null || !sp.connection.hasChannel(Sync.TYPE)) {
            return;
        }
        sp.connection.send(new Sync(data(sp.server.overworld()).strength.ordinal()));
    }

    /** {@code /weather rain light|medium|heavy [duration]}: rain of that strength in the Overworld. */
    private static void registerCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> rain = Commands.literal("rain");
        for (Strength strength : Strength.values()) {
            rain.then(Commands.literal(strength.key())
                    .executes(c -> rain(c.getSource(), strength, -1))
                    .then(Commands.argument("duration", TimeArgument.time(1))
                            .executes(c -> rain(c.getSource(), strength, IntegerArgumentType.getInteger(c, "duration")))));
        }
        event.getDispatcher().register(Commands.literal("weather").requires(source -> source.hasPermission(2)).then(rain));
    }

    public static int rain(CommandSourceStack source, Strength strength, int time) {
        ServerLevel overworld = source.getServer().overworld();
        int duration = time == -1 ? ServerLevel.RAIN_DURATION.sample(overworld.getRandom()) : time;
        overworld.setWeatherParameters(0, duration, true, false);
        set(overworld, strength);
        source.sendSuccess(() -> Component.translatable("commands.otherside.weather.rain." + strength.key()), true);
        return duration;
    }
}
