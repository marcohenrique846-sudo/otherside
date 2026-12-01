package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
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
 * colossus that walks round it carrying an island on its back ({@link ColossusWalk}, {@link
 * com.marco.otherside.colossus.ColossusParts}). It is not an entity: where it is follows from the world's clock. This lays
 * it onto the world: bodies bump into every part of it (a mixin asks {@link #shapes}), ride along on whatever of it bears
 * them, and are put out of the way of whatever of it moves into them; blocks are set down on it ({@link ColossusBuild}).
 * It never attacks.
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
    public static final double SIGHT = 320.0D;

    /** 1.80.0: the client's hold on the grips of the parkour: true when it has placed {@code entity} (hanging from one). */
    public static java.util.function.BiPredicate<Entity, Long> grip = (entity, time) -> false;

    /** The blocks set down on the colossus as this client knows them (the client keeps it filled in). */
    public static ColossusRide.Built clientBuilt = ColossusRide.Built.NOTHING;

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
        // 1.80.0: a player on the server has no colossus under them (their client holds them up), so their own tick would let them
        // fall on, a block or more a tick, and what they should pick up (at their feet, within half a block) is left behind
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> {
            Player player = event.getEntity();
            if (!player.level().isClientSide && here(player.level()) && !player.getAbilities().flying && !player.isSpectator()
                    && player.getDeltaMovement().y < -0.1D
                    && ColossusRide.riding(player.level().getGameTime(), player.position(), built(player.level())) >= 0) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, -0.1D, motion.z);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL) {
                crush(level, level.getGameTime());
                if (level.getGameTime() % 100 == 3) {
                    staff(level, level.getGameTime());
                }
                if (level.getGameTime() % 20 == 0) {
                    for (ServerPlayer player : level.players()) {
                        meet(player, level.getGameTime());
                    }
                }
            }
        });
    }

    /**
     * 1.80.0: the people of the hotel are where they should be: whoever of them is missing is put at their place (while a player
     * is near enough that it is loaded), and a place that has more than one is left with one.
     */
    public static void staff(ServerLevel level, long time) {
        if (level.players().isEmpty()) {
            return;
        }
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        var keepers = com.marco.otherside.colossus.ColossusHotel.KEEPERS;
        for (int i = 0; i < keepers.size(); i++) {
            var keeper = keepers.get(i);
            Vec3 at = frame.toWorld(keeper.u(), keeper.y(), keeper.v());
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at);
            if (!level.isLoaded(pos) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(pos))) {
                continue;
            }
            int place = i;
            List<com.marco.otherside.entity.PlazaMerchantEntity> here = level.getEntitiesOfClass(
                    com.marco.otherside.entity.PlazaMerchantEntity.class, new AABB(pos).inflate(40.0D), m -> m.slot() == place);
            if (here.isEmpty()) {
                com.marco.otherside.entity.PlazaMerchantEntity m = OtherSide.PLAZA_MERCHANT.get().create(level);
                if (m != null) {
                    float yaw = keeper.yaw() + (float) Math.toDegrees(frame.yaw());
                    m.moveTo(at.x, at.y, at.z, yaw, 0.0F);
                    m.setYHeadRot(yaw);
                    m.setYBodyRot(yaw);
                    m.setShop(com.marco.otherside.entity.PlazaMerchantEntity.Shop.valueOf(keeper.shop()));
                    m.keep(i);
                    level.addFreshEntity(m);
                }
            } else {
                for (int k = 1; k < here.size(); k++) {
                    here.get(k).discard();
                }
            }
        }
    }

    /** Whether the foot of {@code leg} is coming down at {@code time}, or has only just come down. */
    public static boolean treading(ColossusWalk.Leg leg, double time) {
        Vec3 now = ColossusWalk.foot(leg, time);
        Vec3 before = ColossusWalk.foot(leg, time - 1.0D);
        if (now.y < before.y - 0.02D) {
            return true;
        }
        double in = time / ColossusWalk.CYCLE - leg.phase - ColossusWalk.stride(leg, time);
        return in >= ColossusWalk.SWING && (in - ColossusWalk.SWING) * ColossusWalk.CYCLE < 4.0D;
    }

    /** 1.80.0: whoever is caught under a foot as it comes down is crushed. */
    public static void crush(ServerLevel level, long time) {
        if (level.players().isEmpty()) {
            return;
        }
        ColossusRide.Built built = built(level);
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            if (!treading(leg, time)) {
                continue;
            }
            int index = com.marco.otherside.colossus.ColossusParts.LEGS + leg.ordinal() * 3 + 2;
            AABB reach = com.marco.otherside.colossus.ColossusParts.posed(time).get(index).bounds();
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, reach.inflate(1.0D),
                    entity -> entity.isAlive() && !entity.isSpectator() && !entity.noPhysics)) {
                // (their head, and the little way it is about to come down)
                AABB body = victim.getBoundingBox().deflate(0.12D, 0.0D, 0.12D).expandTowards(0.0D, 0.8D, 0.0D);
                if (ColossusRide.touches(time, body, built, index)) {
                    victim.hurt(level.damageSources().cramming(), 1000.0F);
                }
            }
        }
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

    /** The landing, or the ground over it where that land was made before the landing was moved there (1.79.0). */
    public static Vec3 landing(ServerLevel level) {
        Vec3 at = arrival();
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at);
        level.getChunk(pos);
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return top > at.y ? new Vec3(at.x, top, at.z) : at;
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
            // (a dropped item is told about only now and then: the client carries it along itself, as the server does)
            return entity.isControlledByLocalInstance() || entity instanceof net.minecraft.world.entity.item.ItemEntity
                    || entity instanceof net.minecraft.world.entity.ExperienceOrb;
        }
        return !(entity instanceof Player) && !(entity.getControllingPassenger() instanceof Player)
                && !(entity instanceof com.marco.otherside.entity.PlazaMerchantEntity keeper && keeper.onColossus());
    }

    /** The blocks set down on the colossus, as {@code level}'s side knows them. */
    public static ColossusRide.Built built(Level level) {
        if (level.isClientSide) {
            return clientBuilt;
        }
        return level instanceof ServerLevel server ? ColossusBuild.of(server).built() : ColossusRide.Built.NOTHING;
    }

    /** What of the colossus {@code box} overlaps, for {@code entity} (null: anything) in {@code level}. */
    public static List<VoxelShape> shapes(Level level, @Nullable Entity entity, AABB box) {
        // (a player on the server is moved as their client says)
        if (entity instanceof Player && !level.isClientSide || entity != null && !level.isClientSide
                && entity.getControllingPassenger() instanceof Player) {
            return List.of();
        }
        if (entity instanceof Player player && player.isSpectator()) {
            return List.of();
        }
        return ColossusRide.shapes(level.getGameTime(), box, built(level));
    }

    /**
     * Before a body's own tick at {@code time}: carried along by whatever of the colossus bears it, and put out of the way
     * of whatever of it has moved into it.
     */
    public static void tick(Entity entity, long time) {
        // (a dropped item that overlaps a block's edge turns its physics off to be shoved out of it, and must go along all the same)
        boolean thing = entity instanceof net.minecraft.world.entity.item.ItemEntity || entity instanceof net.minecraft.world.entity.ExperienceOrb
                || entity instanceof net.minecraft.world.entity.item.PrimedTnt;
        if (entity.noPhysics && !thing || entity instanceof Player spectator && spectator.isSpectator()) {
            LAST.remove(entity);
            return;
        }
        if (entity.level().isClientSide && grip.test(entity, time)) {
            LAST.put(entity, time);
            return;
        }
        ColossusRide.Built built = built(entity.level());
        Long seen = LAST.put(entity, time);
        // where it stood was where the colossus was a tick ago (or, if this body was last seen a moment before that, then)
        long from = seen != null && time - seen > 0L && time - seen <= 20L ? seen : time - 1L;
        // one who flies is not borne by it, though still put out of its way
        boolean flies = entity instanceof Player player && player.getAbilities().flying;
        int part = flies ? -1 : ColossusRide.riding(from, entity.position(), built);
        if (part >= 0) {
            Vec3 at = ColossusRide.carried(entity.position(), part, from, time);
            float turn = ColossusRide.turned(from, time);
            entity.setPos(at.x, at.y, at.z);
            entity.setYRot(entity.getYRot() + turn);
            if (entity instanceof LivingEntity living) {
                living.yBodyRot += turn;
                living.yHeadRot += turn;
            }
        }
        Vec3 out = ColossusRide.escape(time, entity.getBoundingBox(), built);
        if (out == null) {
            out = ColossusRide.settle(time, entity.getBoundingBox(), built);
        }
        if (out != null) {
            entity.setPos(entity.getX() + out.x, entity.getY() + out.y, entity.getZ() + out.z);
            entity.resetFallDistance();
            Vec3 motion = entity.getDeltaMovement();
            if (out.y > 0.0D && motion.y < 0.0D) {
                entity.setDeltaMovement(motion.x, 0.0D, motion.z);
            }
        }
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
