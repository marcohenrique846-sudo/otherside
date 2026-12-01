package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusRide;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.worldgen.colossus.ColossusGenerator;
import com.marco.otherside.worldgen.colossus.ColossusPlan;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.78.0: the Colossus Isle, a great grey island under heavy fog ({@link ColossusPlan}), reached by the Star Atlas, and the
 * colossus that walks round it carrying an island on its back ({@link ColossusWalk}, {@link ColossusIsland}). It is not
 * an entity: where it is follows from the world's clock. This lays it onto the world: bodies bump into the island on its
 * back (a mixin asks {@link #shapes}) and ride along on it, one climbs its hanging roots, and its feet push aside whoever
 * is under them. It never attacks.
 * <p>
 * A player is moved by their own client, so only the client holds them up and carries them; the server does both for
 * everything else (and trusts the client for players: {@code mixin.core.ColossusFloatingMixin} keeps it from taking one
 * standing there for flying).
 */
public final class ColossusIsle {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "colossus_isle"));
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, OtherSide.MODID);

    static {
        GENERATORS.register("colossus_isle", () -> ColossusGenerator.CODEC);
    }

    /** How near (blocks, across) the colossus a player must be to have met it (its bestiary entry). */
    public static final double SIGHT = 150.0D;
    /** How fast one goes up a root, and slips down it. */
    public static final double CLIMB = 0.32D;
    private static final double SLIP = -0.14D;

    /** Whether a player on a root is trying to go up it (the client reads its keys: forward or jump). */
    public static java.util.function.Predicate<Player> goingUp = player -> player.zza > 0.0F;

    /** For the GameTests, whose server has no such world: a level taken for the isle. */
    @Nullable
    private static Level test;
    /** The time each body was last carried to (so a jump of the clock carries it just as far). */
    private static final Map<Entity, Long> LAST = Collections.synchronizedMap(new WeakHashMap<>());

    private ColossusIsle() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre event) -> {
            Entity entity = event.getEntity();
            if (here(entity.level()) && moves(entity)) {
                tick(entity, entity.level().getGameTime());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            // one climbing is not falling (the server counts the fall from what the client tells it)
            Player player = event.getEntity();
            if (!player.level().isClientSide && here(player.level())
                    && ColossusRide.root(ColossusWalk.frame(player.level().getGameTime()), player.position()) != null) {
                player.resetFallDistance();
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL && level.getGameTime() % 20 == 0) {
                for (ServerPlayer player : level.players()) {
                    meet(player, level.getGameTime());
                }
            }
        });
    }

    public static boolean here(Level level) {
        return level.dimension() == LEVEL || level == test;
    }

    public static void treatAsIsleForTest(@Nullable Level level) {
        test = level;
    }

    /** Where the Star Atlas brings one: the old landing inside the colossus's way. */
    public static Vec3 arrival() {
        return Vec3.atBottomCenterOf(ColossusPlan.ARRIVAL);
    }

    /** Where the colossus is now in {@code level}. */
    public static ColossusWalk.Frame frame(Level level) {
        return ColossusWalk.frame(level.getGameTime());
    }

    /** Whether this side moves {@code entity}: the client its own player (and what they ride), the server the rest. */
    private static boolean moves(Entity entity) {
        if (entity.isPassenger()) {
            return false;
        }
        if (entity.level().isClientSide) {
            return entity.isControlledByLocalInstance();
        }
        return !(entity instanceof Player) && !(entity.getControllingPassenger() instanceof Player);
    }

    /** The island's blocks that {@code box} overlaps, for {@code entity} (null: anything) in {@code level}. */
    public static List<VoxelShape> shapes(Level level, @Nullable Entity entity, AABB box) {
        // (a player on the server is moved as their client says)
        if (entity instanceof Player && !level.isClientSide || entity != null && !level.isClientSide
                && entity.getControllingPassenger() instanceof Player) {
            return List.of();
        }
        if (entity instanceof Player player && player.isSpectator()) {
            return List.of();
        }
        return ColossusRide.shapes(frame(level), box);
    }

    /** Before a body's own tick at {@code time}: carried along if it rides, climbing, pushed from under a foot. */
    public static void tick(Entity entity, long time) {
        if (entity instanceof Player player && (player.getAbilities().flying || player.isSpectator())) {
            LAST.remove(entity);
            return;
        }
        Long seen = LAST.put(entity, time);
        // where it stood was where the colossus was a tick ago (or, if this body was last seen a moment before that, then)
        long from = seen != null && time - seen > 0L && time - seen <= 20L ? seen : time - 1L;
        ColossusWalk.Frame before = ColossusWalk.frame(from);
        if (ColossusRide.riding(before, entity.position())) {
            Vec3 at = ColossusRide.carried(entity.position(), from, time);
            float turn = ColossusRide.turned(from, time);
            entity.setPos(at.x, at.y, at.z);
            entity.setYRot(entity.getYRot() + turn);
            if (entity instanceof LivingEntity living) {
                living.yBodyRot += turn;
                living.yHeadRot += turn;
            }
        }
        ColossusWalk.Frame now = ColossusWalk.frame(time);
        if (entity instanceof Player player) {
            climb(player, now, goingUp.test(player));
        }
        Vec3 pushed = ColossusRide.pushed(time, entity.position());
        if (pushed != null) {
            entity.setPos(pushed.x, pushed.y, pushed.z);
        }
    }

    /**
     * Climbing a root: going {@code up} (forward or jump) climbs, sneaking holds still, otherwise one slips down; at the
     * top, a step onto the island.
     */
    public static void climb(Player player, ColossusWalk.Frame frame, boolean up) {
        ColossusIsland.Root root = ColossusRide.root(frame, player.position());
        if (root == null || player.isPassenger()) {
            return;
        }
        Vec3 local = frame.toLocal(player.position());
        // standing on the ground by it, not trying to go up: nothing holds them
        if (!up && player.onGround()) {
            return;
        }
        player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();
        if (up && local.y > root.top() - 0.7D) {
            // over the rim: onto the island
            Vec3 in = frame.toWorld(local.x + root.inward(), local.y, local.z).subtract(player.position()).normalize().scale(0.24D);
            player.setDeltaMovement(in.x, 0.3D, in.z);
            return;
        }
        // drawn gently to the root
        Vec3 to = frame.toWorld(root.u(), local.y, root.v()).subtract(player.position()).scale(0.12D);
        double rise = up ? CLIMB : player.isShiftKeyDown() ? 0.0D : SLIP;
        player.setDeltaMovement(motion.x * 0.4D + to.x, rise, motion.z * 0.4D + to.z);
    }

    /** A player near the colossus has met it. */
    public static void meet(ServerPlayer player, long time) {
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        double dx = player.getX() - frame.x();
        double dz = player.getZ() - frame.z();
        if (dx * dx + dz * dz < SIGHT * SIGHT) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get());
            Bestiary.of(player).see(id);
        }
    }
}
