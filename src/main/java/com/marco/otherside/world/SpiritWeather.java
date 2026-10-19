package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Spirit Dimension's own weather. A dimension other than the Overworld normally shares the Overworld's weather;
 * here the Spirit Dimension gets weather data of its own (installed over its level data when it loads, kept in its
 * saved data), so:
 * <ul>
 *   <li><b>it rains more often:</b> the clear spells between rains are a quarter as long and the rains half again as
 *       long as in the Overworld (it rains about half the time);</li>
 *   <li><b>Soul Force:</b> now and then (every 5 to 15 minutes) a wind of souls blows for 1 to 2 minutes from one
 *       direction. It drags the animals lightly (the small ones more) and the clients draw it as streaming pale
 *       wisps, with a soft howl.</li>
 * </ul>
 * {@code /weather clear|rain|thunder} run in the Spirit Dimension sets its own weather ({@code clear} also calms the
 * Soul Force), and {@code /weather soul_force [duration]} raises the Soul Force there.
 */
public final class SpiritWeather {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, OtherSide.MODID);
    /** The Soul Force's streaming wisps. */
    public static final Supplier<SimpleParticleType> SOUL_WISP = PARTICLES.register("soul_wisp", () -> new SimpleParticleType(false));

    /** Clear spells are this many times shorter than the Overworld's; rains this many times longer. */
    public static final int CLEAR_DIVISOR = 4;
    public static final float RAIN_FACTOR = 1.5F;
    public static final int WIND_GAP_MIN = 5 * 60 * 20;
    public static final int WIND_GAP_MAX = 15 * 60 * 20;
    public static final int WIND_MIN = 60 * 20;
    public static final int WIND_MAX = 2 * 60 * 20;
    /** Ticks the wind takes to rise and to die down. */
    public static final int WIND_RAMP = 200;
    private static final String DATA = "otherside_spirit_weather";

    /** Client: receives the Soul Force state (set by the client setup). */
    public static Consumer<WindSync> clientWind = payload -> {
    };

    private SpiritWeather() {
    }

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
        modBus.addListener(SpiritWeather::registerPayloads);
        NeoForge.EVENT_BUS.addListener(SpiritWeather::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(SpiritWeather::onLevelTick);
        NeoForge.EVENT_BUS.addListener(SpiritWeather::registerCommands);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncTo(e.getEntity()));
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(WindSync.TYPE, WindSync.CODEC, (payload, context) -> clientWind.accept(payload));
    }

    // ---------------------------------------------------------------------
    // Saved state
    // ---------------------------------------------------------------------

    /** The Spirit Dimension's weather and wind, saved with it. */
    public static final class Data extends SavedData {
        public boolean raining;
        public int rainTime;
        boolean thundering;
        int thunderTime;
        int clearTime;
        public int windLeft;
        public int windTotal;
        public float windAngle;
        int windGap = WIND_GAP_MIN;
        boolean fresh = true;

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data data = new Data();
            data.raining = tag.getBoolean("Raining");
            data.rainTime = tag.getInt("RainTime");
            data.thundering = tag.getBoolean("Thundering");
            data.thunderTime = tag.getInt("ThunderTime");
            data.clearTime = tag.getInt("ClearTime");
            data.windLeft = tag.getInt("WindLeft");
            data.windTotal = tag.getInt("WindTotal");
            data.windAngle = tag.getFloat("WindAngle");
            data.windGap = tag.contains("WindGap") ? tag.getInt("WindGap") : WIND_GAP_MIN;
            data.fresh = false;
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putBoolean("Raining", this.raining);
            tag.putInt("RainTime", this.rainTime);
            tag.putBoolean("Thundering", this.thundering);
            tag.putInt("ThunderTime", this.thunderTime);
            tag.putInt("ClearTime", this.clearTime);
            tag.putInt("WindLeft", this.windLeft);
            tag.putInt("WindTotal", this.windTotal);
            tag.putFloat("WindAngle", this.windAngle);
            tag.putInt("WindGap", this.windGap);
            return tag;
        }
    }

    private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

    public static Data data(ServerLevel spirit) {
        return spirit.getDataStorage().computeIfAbsent(FACTORY, DATA);
    }

    /**
     * The Spirit Dimension's level data: everything is the Overworld's (time, rules, spawn...) except the weather,
     * which is its own. A new clear spell or rain the weather cycle draws is shortened / lengthened on the way in.
     */
    public static final class SpiritLevelData extends DerivedLevelData {
        private final Data data;

        public SpiritLevelData(WorldData worldData, ServerLevelData overworld, Data data) {
            super(worldData, overworld);
            this.data = data;
        }

        @Override
        public boolean isRaining() {
            return this.data.raining;
        }

        @Override
        public void setRaining(boolean raining) {
            this.data.raining = raining;
            this.data.setDirty();
        }

        @Override
        public int getRainTime() {
            return this.data.rainTime;
        }

        @Override
        public void setRainTime(int time) {
            if (time > this.data.rainTime + 1) {
                // a new spell drawn: clear spells (while dry) shorter, rains longer
                time = this.data.raining ? Math.round(time * RAIN_FACTOR) : Math.max(1, time / CLEAR_DIVISOR);
            }
            this.data.rainTime = time;
            this.data.setDirty();
        }

        @Override
        public boolean isThundering() {
            return this.data.thundering;
        }

        @Override
        public void setThundering(boolean thundering) {
            this.data.thundering = thundering;
            this.data.setDirty();
        }

        @Override
        public int getThunderTime() {
            return this.data.thunderTime;
        }

        @Override
        public void setThunderTime(int time) {
            this.data.thunderTime = time;
            this.data.setDirty();
        }

        @Override
        public int getClearWeatherTime() {
            return this.data.clearTime;
        }

        @Override
        public void setClearWeatherTime(int time) {
            this.data.clearTime = time;
            this.data.setDirty();
        }
    }

    /** Puts the Spirit Dimension on its own weather (once, when it loads). */
    private static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == SpiritDimension.SPIRIT) {
            install(level);
        }
    }

    public static void install(ServerLevel spirit) {
        if (spirit.levelData instanceof SpiritLevelData) {
            return;
        }
        MinecraftServer server = spirit.getServer();
        Data data = data(spirit);
        ServerLevelData overworld = server.getWorldData().overworldData();
        if (data.fresh) {
            // first time: start from the Overworld's current weather
            data.raining = overworld.isRaining();
            data.rainTime = overworld.getRainTime();
            data.thundering = overworld.isThundering();
            data.thunderTime = overworld.getThunderTime();
            data.fresh = false;
            data.setDirty();
        }
        SpiritLevelData own = new SpiritLevelData(server.getWorldData(), overworld, data);
        spirit.levelData = own;
        spirit.serverLevelData = own;
    }

    // ---------------------------------------------------------------------
    // Soul Force
    // ---------------------------------------------------------------------

    /** 0..1: how hard the wind blows {@code left} ticks before the end of a {@code total}-tick gust. */
    public static float strength(int left, int total) {
        if (left <= 0 || total <= 0) {
            return 0.0F;
        }
        return Mth.clamp(Math.min((total - left) / (float) WIND_RAMP, left / (float) WIND_RAMP), 0.0F, 1.0F);
    }

    public static boolean isWindy(ServerLevel spirit) {
        return data(spirit).windLeft > 0;
    }

    /** Starts the Soul Force now, blowing toward {@code angle} degrees (yaw), for {@code ticks}. */
    public static void startWind(ServerLevel spirit, int ticks, float angle) {
        Data data = data(spirit);
        data.windTotal = data.windLeft = Math.max(WIND_RAMP * 2, ticks);
        data.windAngle = angle;
        data.setDirty();
        for (ServerPlayer player : spirit.players()) {
            player.displayClientMessage(Component.translatable("message.otherside.soul_force").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), true);
        }
        syncAll(spirit);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != SpiritDimension.SPIRIT) {
            return;
        }
        Data data = data(level);
        if (data.windLeft > 0) {
            data.windLeft--;
            if (data.windLeft % 2 == 0) {
                blow(level, data);
            }
            if (data.windLeft == 0) {
                data.windGap = Mth.nextInt(level.random, WIND_GAP_MIN, WIND_GAP_MAX);
                syncAll(level);
            }
            if (data.windLeft % 200 == 0) {
                data.setDirty();
            }
        } else if (!level.players().isEmpty() && --data.windGap <= 0) {
            startWind(level, Mth.nextInt(level.random, WIND_MIN, WIND_MAX), level.random.nextFloat() * 360.0F);
        }
    }

    /** Drags the animals near players along the wind: the small ones (chickens, rabbits, bats...) more. */
    public static void blow(ServerLevel level, Data data) {
        float strength = strength(data.windLeft, data.windTotal);
        if (strength <= 0.0F) {
            return;
        }
        double dx = -Mth.sin(data.windAngle * Mth.DEG_TO_RAD);
        double dz = Mth.cos(data.windAngle * Mth.DEG_TO_RAD);
        Set<Entity> pushed = new HashSet<>();
        for (Player player : level.players()) {
            for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(48.0D, 24.0D, 48.0D),
                    e -> SpiritDimension.isSpiritCreature(e) && !e.isPassenger() && !(e instanceof Mob mob && mob.isLeashed()))) {
                if (pushed.add(entity)) {
                    double push = (entity.getBbWidth() * entity.getBbHeight() < 0.6F ? 0.05D : 0.014D) * strength;
                    entity.push(dx * push, 0.0D, dz * push);
                    entity.hurtMarked = true;
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // /weather
    // ---------------------------------------------------------------------

    private static final int CLEAR = 0;
    private static final int RAIN = 1;
    private static final int THUNDER = 2;

    /**
     * Adds to the vanilla {@code /weather} (Brigadier merges the two trees, and the commands given here replace the
     * vanilla ones): in the Spirit Dimension clear / rain / thunder set its own weather, elsewhere they do what they
     * always did (the Overworld's weather); {@code soul_force} raises the Soul Force.
     */
    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("weather").requires(source -> source.hasPermission(2))
                .then(weatherBranch("clear", CLEAR))
                .then(weatherBranch("rain", RAIN))
                .then(weatherBranch("thunder", THUNDER))
                .then(Commands.literal("soul_force")
                        .executes(c -> soulForce(c.getSource(), -1))
                        .then(Commands.argument("duration", TimeArgument.time(1))
                                .executes(c -> soulForce(c.getSource(), IntegerArgumentType.getInteger(c, "duration"))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> weatherBranch(String name, int kind) {
        return Commands.literal(name)
                .executes(c -> setWeather(c.getSource(), kind, -1))
                .then(Commands.argument("duration", TimeArgument.time(1))
                        .executes(c -> setWeather(c.getSource(), kind, IntegerArgumentType.getInteger(c, "duration"))));
    }

    private static int setWeather(CommandSourceStack source, int kind, int time) {
        ServerLevel level = source.getLevel();
        boolean spirit = level.dimension() == SpiritDimension.SPIRIT;
        ServerLevel target = spirit ? level : source.getServer().overworld();
        int duration = time;
        if (duration == -1) {
            duration = (kind == CLEAR ? ServerLevel.RAIN_DELAY : kind == RAIN ? ServerLevel.RAIN_DURATION : ServerLevel.THUNDER_DURATION)
                    .sample(target.getRandom());
            if (spirit) {
                duration = kind == CLEAR ? Math.max(1, duration / CLEAR_DIVISOR) : Math.round(duration * RAIN_FACTOR);
            }
        }
        String key = kind == CLEAR ? "clear" : kind == RAIN ? "rain" : "thunder";
        if (spirit) {
            setExact(level, kind == CLEAR ? duration : 0, kind == CLEAR ? 0 : duration, kind != CLEAR, kind == THUNDER);
            if (kind == CLEAR) {
                calm(level);
            }
            source.sendSuccess(() -> Component.translatable("commands.otherside.weather.spirit." + key), true);
        } else {
            target.setWeatherParameters(kind == CLEAR ? duration : 0, kind == CLEAR ? 0 : duration, kind != CLEAR, kind == THUNDER);
            if (kind == CLEAR) {
                WindWeather.calm(target);
            }
            source.sendSuccess(() -> Component.translatable("commands.weather.set." + key), true);
        }
        return duration;
    }

    private static int soulForce(CommandSourceStack source, int time) {
        ServerLevel level = source.getLevel();
        if (level.dimension() != SpiritDimension.SPIRIT) {
            source.sendFailure(Component.translatable("commands.otherside.weather.soul_force.only_spirit"));
            return 0;
        }
        int duration = time == -1 ? Mth.nextInt(level.random, WIND_MIN, WIND_MAX) : time;
        startWind(level, duration, level.random.nextFloat() * 360.0F);
        source.sendSuccess(() -> Component.translatable("commands.otherside.weather.soul_force"), true);
        return duration;
    }

    /**
     * Sets the Spirit Dimension's weather exactly as given (unlike {@link ServerLevel#setWeatherParameters}, whose
     * new spell would be shortened / lengthened on the way in).
     */
    public static void setExact(ServerLevel spirit, int clearTime, int weatherTime, boolean raining, boolean thundering) {
        install(spirit);
        setExact(data(spirit), clearTime, weatherTime, raining, thundering);
    }

    public static void setExact(Data data, int clearTime, int weatherTime, boolean raining, boolean thundering) {
        data.clearTime = clearTime;
        data.rainTime = weatherTime;
        data.thunderTime = weatherTime;
        data.raining = raining;
        data.thundering = thundering;
        data.setDirty();
    }

    /** Stops the Soul Force now (and the next one comes after a fresh pause). */
    public static void calm(ServerLevel spirit) {
        Data data = data(spirit);
        if (data.windLeft > 0) {
            data.windLeft = 0;
            data.windGap = Mth.nextInt(spirit.random, WIND_GAP_MIN, WIND_GAP_MAX);
            data.setDirty();
            syncAll(spirit);
        }
    }

    // ---------------------------------------------------------------------
    // Syncing
    // ---------------------------------------------------------------------

    /** Server to client: the Soul Force in the player's dimension (left 0: calm). */
    public record WindSync(int left, int total, float angle) implements CustomPacketPayload {
        public static final Type<WindSync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "soul_force"));
        public static final StreamCodec<FriendlyByteBuf, WindSync> CODEC = CustomPacketPayload.codec(
                (w, buf) -> {
                    buf.writeVarInt(w.left);
                    buf.writeVarInt(w.total);
                    buf.writeFloat(w.angle);
                },
                buf -> new WindSync(buf.readVarInt(), buf.readVarInt(), buf.readFloat()));

        @Override
        public Type<WindSync> type() {
            return TYPE;
        }
    }

    private static void syncAll(ServerLevel spirit) {
        for (ServerPlayer player : spirit.players()) {
            syncTo(player);
        }
    }

    private static void syncTo(Player player) {
        if (!(player instanceof ServerPlayer sp) || sp.connection == null || !sp.connection.hasChannel(WindSync.TYPE)) {
            return;
        }
        if (sp.level().dimension() == SpiritDimension.SPIRIT) {
            Data data = data(sp.serverLevel());
            sp.connection.send(new WindSync(data.windLeft, data.windTotal, data.windAngle));
        } else {
            sp.connection.send(new WindSync(0, 0, 0.0F));
        }
    }
}
