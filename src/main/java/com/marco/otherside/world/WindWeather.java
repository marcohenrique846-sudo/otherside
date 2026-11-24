package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Wind, a weather of the Overworld: now and then (every 10 to 25 minutes) a light wind blows for 3 to 6 minutes from
 * one direction, rising and dying down slowly. It only shows on the clients ({@code client.WindClient}): a few faint
 * streaks and bits of leaf carried along, more leaves falling, the grass and flowers swaying gently, a soft sound.
 * {@code /weather wind [duration]} raises it, {@code /weather clear} calms it.
 */
public final class WindWeather {

    public static final int GAP_MIN = 10 * 60 * 20;
    public static final int GAP_MAX = 25 * 60 * 20;
    public static final int MIN = 3 * 60 * 20;
    public static final int MAX = 6 * 60 * 20;
    /** Ticks the wind takes to rise and to die down. */
    public static final int RAMP = 300;
    private static final String DATA = "otherside_wind";

    /** Client: receives the wind (set by the client setup). */
    public static Consumer<Sync> clientWind = payload -> {
    };

    private WindWeather() {
    }

    /** The Overworld's wind, saved with it. */
    public static final class Data extends SavedData {
        public int left;
        public int total;
        public float angle;
        int gap = GAP_MIN;

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data data = new Data();
            data.left = tag.getInt("Left");
            data.total = tag.getInt("Total");
            data.angle = tag.getFloat("Angle");
            data.gap = tag.contains("Gap") ? tag.getInt("Gap") : GAP_MIN;
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("Left", this.left);
            tag.putInt("Total", this.total);
            tag.putFloat("Angle", this.angle);
            tag.putInt("Gap", this.gap);
            return tag;
        }
    }

    private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

    public static Data data(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA);
    }

    /** Server to client: the wind where the player is ({@code left} 0: none), and the way it blows (yaw, degrees). */
    public record Sync(int left, int total, float angle) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "wind"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.left);
                    buf.writeVarInt(p.total);
                    buf.writeFloat(p.angle);
                },
                buf -> new Sync(buf.readVarInt(), buf.readVarInt(), buf.readFloat()));

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Sync.TYPE, Sync.CODEC,
                (payload, context) -> clientWind.accept(payload)));
        NeoForge.EVENT_BUS.addListener(WindWeather::onLevelTick);
        NeoForge.EVENT_BUS.addListener(WindWeather::registerCommands);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncTo(e.getEntity()));
    }

    /** 0..1: how hard the wind blows {@code left} ticks before the end of a {@code total}-tick spell. */
    public static float strength(int left, int total) {
        if (left <= 0 || total <= 0) {
            return 0.0F;
        }
        return Mth.clamp(Math.min((total - left) / (float) RAMP, left / (float) RAMP), 0.0F, 1.0F);
    }

    public static boolean isWindy(MinecraftServer server) {
        return data(server.overworld()).left > 0;
    }

    /** Starts the wind now, blowing toward {@code angle} degrees (yaw), for {@code ticks}. */
    public static void start(ServerLevel overworld, int ticks, float angle) {
        Data data = data(overworld);
        data.total = data.left = Math.max(RAMP * 2, ticks);
        data.angle = angle;
        data.setDirty();
        syncAll(overworld.getServer());
    }

    /** 1.53.0: turns the way the air moves (for the rain's own wind) without starting a wind. */
    public static void turn(ServerLevel overworld, float angle) {
        Data data = data(overworld);
        data.angle = angle;
        data.setDirty();
        syncAll(overworld.getServer());
    }

    /** The way the wind blows (yaw, degrees): the wind's, or a rain's. */
    public static float angle(MinecraftServer server) {
        return data(server.overworld()).angle;
    }

    /** Stops the wind now (the next comes after a fresh pause). */
    public static void calm(ServerLevel overworld) {
        Data data = data(overworld);
        if (data.left > 0) {
            data.left = 0;
            data.gap = Mth.nextInt(overworld.random, GAP_MIN, GAP_MAX);
            data.setDirty();
            syncAll(overworld.getServer());
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Data data = data(level);
        if (data.left > 0) {
            data.left--;
            if (data.left == 0) {
                data.gap = Mth.nextInt(level.random, GAP_MIN, GAP_MAX);
                syncAll(level.getServer());
            }
            if (data.left % 200 == 0) {
                data.setDirty();
                syncAll(level.getServer()); // keeps the clients' count right
            }
        } else if (!level.players().isEmpty() && --data.gap <= 0) {
            start(level, Mth.nextInt(level.random, MIN, MAX), level.random.nextFloat() * 360.0F);
        }
    }

    private static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncTo(player);
        }
    }

    /** The wind blows in the Overworld only. */
    private static void syncTo(Player player) {
        if (!(player instanceof ServerPlayer sp) || sp.connection == null || !sp.connection.hasChannel(Sync.TYPE)) {
            return;
        }
        Data data = data(sp.server.overworld());
        boolean here = sp.level().dimension() == Level.OVERWORLD;
        sp.connection.send(new Sync(here ? data.left : 0, data.total, data.angle));
    }

    /** {@code /weather wind [duration]}: the wind in the Overworld. */
    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("weather").requires(source -> source.hasPermission(2))
                .then(Commands.literal("wind")
                        .executes(c -> wind(c.getSource(), -1))
                        .then(Commands.argument("duration", TimeArgument.time(1))
                                .executes(c -> wind(c.getSource(), IntegerArgumentType.getInteger(c, "duration"))))));
    }

    private static int wind(CommandSourceStack source, int time) {
        ServerLevel overworld = source.getServer().overworld();
        int duration = time == -1 ? Mth.nextInt(overworld.random, MIN, MAX) : time;
        start(overworld, duration, overworld.random.nextFloat() * 360.0F);
        source.sendSuccess(() -> Component.translatable("commands.otherside.weather.wind"), true);
        return duration;
    }
}
