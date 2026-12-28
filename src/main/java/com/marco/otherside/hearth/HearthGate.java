package com.marco.otherside.hearth;

import com.marco.otherside.OtherSide;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 1.89.0: the way between the two worlds.
 * <ul>
 *   <li>The first time one joins a world or server (1.96.0: only then) one is dealt two cards, the Overworld and the
 *       Hearthlands, and picks where to be ({@link Choose} to the client, {@link Chosen} back); Esc stays where one is.</li>
 *   <li>Whoever dies in the Hearthlands comes back to them, and so does one who dies elsewhere with no bed, having come
 *       from there ({@link #home(Player)}: the last of the two worlds one was in).</li>
 *   <li>Whoever comes into the Hearthlands by the card, or is born again there, is put together out of light
 *       ({@link #rise}): held in place and unharmed for {@link #RISE_TICKS} ticks while every client near draws it
 *       ({@link Rise}).</li>
 * </ul>
 */
public final class HearthGate {

    /** How long one takes to rise out of the light (ticks). */
    public static final int RISE_TICKS = 120;
    /**
     * The pitch one is held at while rising: looking up, so the camera in front of them stands above and looks down (the
     * client's {@code LightRebirth} keeps the same; a hold that sent another pitch would drop the camera into the ground).
     */
    public static final float RISE_PITCH = -20.0F;

    /** Kept in the part of a player's data that outlives death: the cards were dealt; one was picked; the last world of the two. */
    private static final String DEALT = "otherside_worlds_dealt";
    private static final String PICKED = "otherside_worlds_picked";
    private static final String FROM_HEARTH = "otherside_from_hearthlands";

    /** Players rising now: where (held there) and the game time they began; {@code null} where: on their next tick. */
    private static final Map<UUID, Rising> RISING = new HashMap<>();

    /** Client hooks, set by the client: the card screen to open, and a player to draw rising. */
    public static Consumer<Choose> clientChoose = c -> {
    };
    public static Consumer<Rise> clientRise = r -> {
    };

    private record Rising(Vec3 at, long since) {
    }

    private HearthGate() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    /** To the client: deal the cards; {@code here} is where the player is (0 the Overworld, 1 the Hearthlands, -1 elsewhere). */
    public record Choose(int here) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = payloadType("hearth_choose");
        public static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::here, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** To the server: the card picked (0 the Overworld, 1 the Hearthlands). */
    public record Chosen(int world) implements CustomPacketPayload {
        public static final Type<Chosen> TYPE = payloadType("hearth_chosen");
        public static final StreamCodec<ByteBuf, Chosen> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Chosen::world, Chosen::new);

        @Override
        public Type<Chosen> type() {
            return TYPE;
        }
    }

    /** To the clients: {@code entityId} rises out of the light now. */
    public record Rise(int entityId) implements CustomPacketPayload {
        public static final Type<Rise> TYPE = payloadType("hearth_rise");
        public static final StreamCodec<ByteBuf, Rise> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Rise::entityId, Rise::new);

        @Override
        public Type<Rise> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1").optional();
            registrar.playToClient(Choose.TYPE, Choose.CODEC, (p, c) -> clientChoose.accept(p));
            registrar.playToClient(Rise.TYPE, Rise.CODEC, (p, c) -> clientRise.accept(p));
            registrar.playToServer(Chosen.TYPE, Chosen.CODEC, (p, c) -> choose((ServerPlayer) c.player(), p.world()));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                remember(player, player.level());
                if (firstTime(player)) {
                    deal(player);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> remember(e.getEntity(), e.getEntity().level()));
        // (dying makes a new player, with none of the old one's data but what is said to persist: where to come back to is
        // settled here, from the one who died)
        NeoForge.EVENT_BUS.addListener((PlayerRespawnPositionEvent e) -> {
            if (!e.isFromEndFight() && e.getEntity() instanceof ServerPlayer player && comesBackHere(player, e.getDimensionTransition())) {
                ServerLevel hearth = player.server.getLevel(Hearthlands.LEVEL);
                if (hearth != null) {
                    e.setDimensionTransition(new DimensionTransition(hearth, Hearthlands.arrival(hearth), Vec3.ZERO, 180.0F, 0.0F, DimensionTransition.DO_NOTHING));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> Hearthlands.keepReturn(e.getOriginal(), e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player && !e.isEndConquered()) {
                reborn(player);
            }
        });
        // by the server's tick (a player's own tick is their connection's, and a test's mock player has none)
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (RISING.isEmpty()) {
                return;
            }
            for (UUID id : java.util.List.copyOf(RISING.keySet())) {
                ServerPlayer player = e.getServer().getPlayerList().getPlayer(id);
                if (player == null) {
                    RISING.remove(id);
                } else {
                    tick(player);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof Player p && rising(p)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> RISING.remove(e.getEntity().getUUID()));
    }

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /**
     * Whether {@code player} is new to this world: never picked a card, and either has not played here at all or left before
     * picking. One who played here before the cards were kept in mind is not asked again.
     */
    public static boolean firstTime(ServerPlayer player) {
        CompoundTag data = kept(player);
        if (data.getBoolean(PICKED)) {
            return false;
        }
        if (!data.getBoolean(DEALT) && player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 0) {
            data.putBoolean(PICKED, true);
            return false;
        }
        data.putBoolean(DEALT, true);
        return true;
    }

    /** Remembers for {@code entity} which of the two worlds it is in ({@code level} is neither: it stays as it was). */
    public static void remember(Entity entity, Level level) {
        boolean hearth = Hearthlands.in(level);
        if (hearth || level.dimension() == Level.OVERWORLD) {
            (entity instanceof Player player ? kept(player) : entity.getPersistentData()).putBoolean(FROM_HEARTH, hearth);
        }
    }

    /** Whether the last of the two worlds {@code entity} was in is the Hearthlands: where a portal in the Nether takes it back to. */
    public static boolean fromHearth(Entity entity) {
        return (entity instanceof Player player ? kept(player) : entity.getPersistentData()).getBoolean(FROM_HEARTH);
    }

    /**
     * Whether {@code player}, who has died, is to come back where one arrives in the Hearthlands, {@code said} being what the
     * game would do: having died there, unless their bed is there too; or having come from there, and with no bed anywhere.
     */
    public static boolean comesBackHere(ServerPlayer player, DimensionTransition said) {
        boolean bed = player.getRespawnPosition() != null && !said.missingRespawnBlock();
        if (Hearthlands.in(player.level())) {
            return !(bed && Hearthlands.in(said.newLevel()));
        }
        return !bed && fromHearth(player) && player.level().dimension() != Level.OVERWORLD
                && !com.marco.otherside.world.IslandTravel.isIsland(com.marco.otherside.world.StarAtlas.Place.of(player.level().dimension()));
    }

    /** Deals the cards to {@code player}, if their client knows them (not a test's mock player) and they are in either world. */
    static void deal(ServerPlayer player) {
        int here = Hearthlands.in(player.level()) ? 1 : player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD ? 0 : -1;
        if (here >= 0 && player.connection != null && player.connection.hasChannel(Choose.TYPE)
                && player.server.getLevel(Hearthlands.LEVEL) != null) {
            PacketDistributor.sendToPlayer(player, new Choose(here));
        }
    }

    /** The card {@code player} picked: off to that world (rising in light, in the Hearthlands), or nothing if already there. */
    public static void choose(ServerPlayer player, int world) {
        CompoundTag data = kept(player);
        if (rising(player) || !data.getBoolean(DEALT) || data.getBoolean(PICKED)) {
            return; // (nobody travels by sending the packet again)
        }
        data.putBoolean(PICKED, true);
        if (world == 1 && !Hearthlands.in(player.level())) {
            if (Hearthlands.travel(player)) {
                RISING.put(player.getUUID(), new Rising(null, 0L));
            }
        } else if (world == 0 && Hearthlands.in(player.level())) {
            Hearthlands.home(player);
        }
    }

    /** A player born again: whoever is, in the Hearthlands, is put together out of light. */
    static void reborn(ServerPlayer player) {
        remember(player, player.level());
        if (Hearthlands.in(player.level())) {
            RISING.put(player.getUUID(), new Rising(null, 0L));
        }
    }

    /** {@code player} is put together out of light where they stand, now. */
    public static void rise(ServerPlayer player) {
        Vec3 at = player.position();
        player.setXRot(RISE_PITCH);
        RISING.put(player.getUUID(), new Rising(at, player.level().getGameTime()));
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        Rise packet = new Rise(player.getId());
        for (ServerPlayer near : player.serverLevel().players()) {
            if (near.distanceToSqr(player) < 96.0D * 96.0D && near.connection != null && near.connection.hasChannel(Rise.TYPE)) {
                PacketDistributor.sendToPlayer(near, packet);
            }
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.3F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    public static boolean rising(Player player) {
        return RISING.containsKey(player.getUUID());
    }

    /** Holds a rising player in place until they are out of the light. */
    static void tick(ServerPlayer player) {
        Rising r = RISING.get(player.getUUID());
        if (r == null) {
            return;
        }
        if (r.at() == null) {
            // arrived (or respawned) last tick: begin where they stand
            rise(player);
            return;
        }
        long age = player.level().getGameTime() - r.since();
        if (age >= RISE_TICKS || age < 0) {
            RISING.remove(player.getUUID());
            ServerLevel level = player.serverLevel();
            level.playSound(null, r.at().x, r.at().y, r.at().z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
            level.sendParticles(ParticleTypes.END_ROD, r.at().x, r.at().y + 1.0D, r.at().z, 40, 0.4D, 0.8D, 0.4D, 0.12D);
            return;
        }
        if (age == RISE_TICKS * 3 / 4) {
            ServerLevel level = player.serverLevel();
            level.playSound(null, r.at().x, r.at().y, r.at().z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.2F);
        }
        if (player.position().distanceToSqr(r.at()) > 0.09D) { // the client holds itself too: this is the backstop
            player.teleportTo(player.serverLevel(), r.at().x, r.at().y, r.at().z, player.getYRot(), RISE_PITCH);
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
    }
}
