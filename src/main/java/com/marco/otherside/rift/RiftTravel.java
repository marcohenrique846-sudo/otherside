package com.marco.otherside.rift;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 1.104.0: falling through a rift. The server's part is simple and never half done: for {@link #FALL_TICKS} the one who falls is held in
 * the light, unharmed (leaving the game now, they wake in the light and fall again); then they stand on the ground of the other world
 * (leaving now, they are there), held once more until their client has shown them come down out of the sky. All that is seen between, the
 * fall, the tunnel of light and the sky, is the client's ({@code client/rift/RiftCutscene}).
 */
public final class RiftTravel {

    /** From being taken by the light to the other world, and from there to standing on one's feet (as the client shows it). */
    public static final int FALL_TICKS = 92;
    public static final int ARRIVE_TICKS = 144;
    /** How high in the sky of the other world one comes out. */
    public static final int HEIGHT = 90;
    /** When in the fall the other side is got ready; the longest the client is waited for; how long nothing harms one afterwards. */
    private static final int READY = 46;
    private static final int PATIENCE = 20 * 60;
    private static final int SAFE = 100;
    /** Kept of a player: the rift by which they last came into the Eden. */
    private static final String CAME = "otherside_rift_came";

    /** One on the way: {@code to} is null until the other side is ready. */
    private static final class Journey {
        final boolean out;
        final BlockPos heart;
        final List<Entity> company;
        Vec3 at;
        long since;
        boolean arrived;
        boolean hurried;
        ServerLevel to;
        BlockPos landing;

        Journey(boolean out, BlockPos heart, Vec3 at, long since, List<Entity> company) {
            this.out = out;
            this.heart = heart;
            this.at = at;
            this.since = since;
            this.company = company;
        }
    }

    private static final Map<UUID, Journey> JOURNEYS = new HashMap<>();
    /** Until when (the server's ticks) nothing harms one who has just come down. */
    private static final Map<UUID, Long> SAFE_UNTIL = new HashMap<>();

    /** The world on the other side; the tests, whose server has no Eden, put another in its place. */
    public static Function<MinecraftServer, ServerLevel> eden = server -> server.getLevel(CrimsonEden.LEVEL);

    /** Client hooks. */
    public static Consumer<Fall> clientFall = f -> {
    };
    public static Consumer<Arrive> clientArrive = a -> {
    };

    private RiftTravel() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path));
    }

    /** To the clients near: {@code entityId}, who is at {@code y}, falls into the rift whose heart is at {@code heart}. */
    public record Fall(int entityId, BlockPos heart, double x, double y, double z, boolean toEden) implements CustomPacketPayload {
        public static final Type<Fall> TYPE = payloadType("rift_fall");
        public static final StreamCodec<ByteBuf, Fall> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fall::entityId, BlockPos.STREAM_CODEC, Fall::heart, ByteBufCodecs.DOUBLE, Fall::x,
                ByteBufCodecs.DOUBLE, Fall::y, ByteBufCodecs.DOUBLE, Fall::z, ByteBufCodecs.BOOL, Fall::toEden, Fall::new);

        @Override
        public Type<Fall> type() {
            return TYPE;
        }
    }

    /** To the clients near: {@code entityId} comes out of the sky over {@code landing}. */
    public record Arrive(int entityId, BlockPos landing, boolean toEden) implements CustomPacketPayload {
        public static final Type<Arrive> TYPE = payloadType("rift_arrive");
        public static final StreamCodec<ByteBuf, Arrive> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Arrive::entityId, BlockPos.STREAM_CODEC, Arrive::landing, ByteBufCodecs.BOOL, Arrive::toEden,
                Arrive::new);

        @Override
        public Type<Arrive> type() {
            return TYPE;
        }
    }

    /** From the client: it has seen enough of the fall ({@code landed} false), or has come down. */
    public record Seen(boolean landed) implements CustomPacketPayload {
        public static final Type<Seen> TYPE = payloadType("rift_seen");
        public static final StreamCodec<ByteBuf, Seen> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Seen::landed, Seen::new);

        @Override
        public Type<Seen> type() {
            return TYPE;
        }
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1").optional();
            registrar.playToClient(Fall.TYPE, Fall.CODEC, (p, c) -> clientFall.accept(p));
            registrar.playToClient(Arrive.TYPE, Arrive.CODEC, (p, c) -> clientArrive.accept(p));
            registrar.playToServer(Seen.TYPE, Seen.CODEC, (p, c) -> seen(c.player(), p.landed()));
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!JOURNEYS.isEmpty()) {
                for (UUID id : List.copyOf(JOURNEYS.keySet())) {
                    ServerPlayer player = e.getServer().getPlayerList().getPlayer(id);
                    if (player == null || !player.isAlive()) {
                        JOURNEYS.remove(id);
                    } else {
                        tick(player, JOURNEYS.get(id));
                    }
                }
            }
            if (!SAFE_UNTIL.isEmpty()) {
                SAFE_UNTIL.values().removeIf(until -> until < e.getServer().getTickCount());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (safe(e.getEntity()) || e.getSource().is(DamageTypeTags.IS_FALL) && RiftBlockEntity.touches(e.getEntity().level(), e.getEntity()))) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (safe(e.getEntity()) || RiftBlockEntity.touches(e.getEntity().level(), e.getEntity())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof Player player && travelling(player)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            JOURNEYS.remove(e.getEntity().getUUID());
            SAFE_UNTIL.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> {
            if (e.getOriginal().getPersistentData().contains(CAME)) {
                e.getEntity().getPersistentData().putLong(CAME, e.getOriginal().getPersistentData().getLong(CAME));
            }
        });
    }

    /** Whether {@code player} is falling through a rift, or coming out of one. */
    public static boolean travelling(Player player) {
        return JOURNEYS.containsKey(player.getUUID());
    }

    private static boolean safe(LivingEntity entity) {
        return entity instanceof Player player && !player.level().isClientSide && (travelling(player) || SAFE_UNTIL.containsKey(player.getUUID()));
    }

    /** Whether {@code entity} goes along with somebody who is falling (and so is not lifted out). */
    static boolean follows(Entity entity) {
        return JOURNEYS.values().stream().anyMatch(j -> j.company.contains(entity));
    }

    // ------------------------------------------------------------------------------------------------------------------ the fall

    /** {@code player} has been taken by the light of the rift at {@code heart}. */
    public static boolean begin(ServerLevel level, ServerPlayer player, BlockPos heart) {
        if (travelling(player) || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        ServerLevel eden = RiftTravel.eden.apply(level.getServer());
        boolean out = eden != null && level != eden;
        if (eden == null || !out && RiftPairs.get(level.getServer()).back(heart, came(player)) == null) {
            // it leads nowhere: the light throws them back out
            player.setDeltaMovement(0.0D, 1.9D, 0.0D);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200, 0, false, false));
            return false;
        }
        List<Entity> company = company(level, player, heart);
        player.stopRiding();
        player.ejectPassengers();
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        player.stopUsingItem();
        player.closeContainer();
        Vec3 from = player.position();
        Vec3 at = held(heart, from);
        JOURNEYS.put(player.getUUID(), new Journey(out, heart.immutable(), at, level.getServer().getTickCount(), company));
        Fall packet = new Fall(player.getId(), heart.immutable(), from.x, from.y, from.z, out);
        tell(level, player, packet);
        level.playSound(null, from.x, from.y, from.z, Rift.ENTER.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        hold(player, at);
        // (the land over there begins to be made)
        BlockPos known = out ? RiftPairs.get(level.getServer()).known(level.dimension(), heart) : null;
        if (out) {
            BlockPos near = known == null ? heart : known;
            eden.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(near), 5, near);
        } else {
            RiftPairs.Pair pair = RiftPairs.get(level.getServer()).back(heart, came(player));
            ServerLevel home = pair == null ? null : level.getServer().getLevel(pair.level());
            if (home != null) {
                home.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pair.here()), 5, pair.here());
            }
        }
        return true;
    }

    /**
     * Where one who fell in at {@code from} is held, by the server and by their own client: in the light itself, where nobody is taken for
     * one who flies, and where they would fall again should they leave the game meanwhile.
     */
    public static Vec3 held(BlockPos heart, Vec3 from) {
        double r = Math.min(3.0D, from.subtract(Vec3.atCenterOf(heart)).horizontalDistance());
        double a = Math.atan2(from.z - heart.getZ() - 0.5D, from.x - heart.getX() - 0.5D);
        return new Vec3(heart.getX() + 0.5D + Math.cos(a) * r, heart.getY() - 0.4D, heart.getZ() + 0.5D + Math.sin(a) * r);
    }

    @Nullable
    private static BlockPos came(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(CAME) ? BlockPos.of(data.getLong(CAME)) : null;
    }

    /** Who goes along, without a scene of their own: what they ride, what they lead, and their tame animals that fell in with them. */
    private static List<Entity> company(ServerLevel level, ServerPlayer player, BlockPos heart) {
        List<Entity> out = new ArrayList<>();
        Entity mount = player.getVehicle();
        if (mount != null && !(mount instanceof Player)) {
            out.add(mount);
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(heart).inflate(14.0D, 20.0D, 14.0D))) {
            boolean led = mob.getLeashHolder() == player;
            boolean fell = mob instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID()) && !(mob instanceof TamableAnimal t && t.isOrderedToSit())
                    && mob.getY() < heart.getY() + RiftShape.DEPTH - 2 && mob.position().subtract(Vec3.atCenterOf(heart)).horizontalDistance() < 8.0D;
            if ((led || fell) && !out.contains(mob)) {
                out.add(mob);
            }
        }
        return out;
    }

    private static void tell(ServerLevel level, ServerPlayer player, CustomPacketPayload packet) {
        for (ServerPlayer near : level.players()) {
            if ((near == player || near.distanceToSqr(player) < 160.0D * 160.0D) && near.connection != null && near.connection.hasChannel(packet.type())) {
                PacketDistributor.sendToPlayer(near, packet);
            }
        }
    }

    private static void seen(Player player, boolean landed) {
        Journey j = JOURNEYS.get(player.getUUID());
        if (j == null) {
            return;
        }
        if (!landed) {
            j.hurried |= !j.arrived;
        } else if (j.arrived) {
            end((ServerPlayer) player);
        }
    }

    private static void hold(ServerPlayer player, Vec3 at) {
        if (player.position().distanceToSqr(at) > 0.09D) { // (the client holds itself too)
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, java.util.Set.of(net.minecraft.world.entity.RelativeMovement.X_ROT, net.minecraft.world.entity.RelativeMovement.Y_ROT), 0.0F, 0.0F);
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
    }

    private static void tick(ServerPlayer player, Journey j) {
        long age = player.server.getTickCount() - j.since;
        if (j.arrived) {
            hold(player, j.at);
            // a client that shows nothing of it is not waited for
            boolean shows = player.connection != null && player.connection.hasChannel(Arrive.TYPE);
            if (age > (shows ? PATIENCE : 20)) {
                end(player);
            }
            return;
        }
        hold(player, j.at);
        for (Entity other : j.company) {
            other.fallDistance = 0.0F;
        }
        if (j.to == null && (age >= READY || j.hurried) && !ready(player, j)) {
            JOURNEYS.remove(player.getUUID()); // (begin() will throw them out)
            return;
        }
        if (age >= FALL_TICKS || j.hurried && j.to != null) {
            cross(player, j);
        }
    }

    /** Finds where they come down (made, the first time, with the rift back); false if there is no such place any more. */
    private static boolean ready(ServerPlayer player, Journey j) {
        ServerLevel from = player.serverLevel();
        RiftPairs pairs = RiftPairs.get(player.server);
        ServerLevel eden = RiftTravel.eden.apply(player.server);
        if (eden == null) {
            return false;
        }
        if (j.out) {
            j.landing = pairs.there(from, j.heart, eden);
            j.to = eden;
        } else {
            RiftPairs.Pair pair = pairs.back(j.heart, came(player));
            ServerLevel home = pair == null ? null : player.server.getLevel(pair.level());
            if (home == null) {
                return false;
            }
            BlockPos beside = RiftPairs.beside(home, pair.here());
            j.landing = beside != null ? beside : com.marco.otherside.hearth.Hearthlands.land(home, pair.here().getX() + 16, pair.here().getZ(), null);
            j.to = home;
        }
        j.to.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(j.landing), 6, j.landing);
        return true;
    }

    /** Into the other world. */
    private static void cross(ServerPlayer player, Journey j) {
        ServerLevel from = player.serverLevel();
        Vec3 dest = Vec3.atBottomCenterOf(j.landing);
        if (j.out) {
            player.getPersistentData().putLong(CAME, j.heart.asLong());
        }
        List<Mob> led = new ArrayList<>();
        for (Entity other : j.company) {
            if (other.isAlive() && other.level() == from) {
                boolean leash = other instanceof Mob mob && mob.getLeashHolder() == player;
                if (leash) {
                    ((Mob) other).dropLeash(true, false);
                }
                double a = other.getId();
                Entity there = other.changeDimension(new DimensionTransition(j.to, dest.add(Math.cos(a) * 1.5D, 0.1D, Math.sin(a) * 1.5D), Vec3.ZERO, other.getYRot(), other.getXRot(), DimensionTransition.DO_NOTHING));
                if (there != null) {
                    there.fallDistance = 0.0F;
                    if (leash && there instanceof Mob mob) {
                        led.add(mob);
                    }
                }
            }
        }
        j.arrived = true;
        j.at = dest;
        j.since = player.server.getTickCount();
        player.setDeltaMovement(Vec3.ZERO);
        player.changeDimension(new DimensionTransition(j.to, dest, Vec3.ZERO, player.getYRot(), 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
        player.fallDistance = 0.0F;
        led.forEach(mob -> mob.setLeashedTo(player, true));
        tell(j.to, player, new Arrive(player.getId(), j.landing, j.out));
    }

    private static void end(ServerPlayer player) {
        JOURNEYS.remove(player.getUUID());
        SAFE_UNTIL.put(player.getUUID(), (long) player.server.getTickCount() + SAFE);
        player.fallDistance = 0.0F;
    }
}
