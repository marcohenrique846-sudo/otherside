package com.marco.otherside.hearth.village;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.hearth.entity.HearthGuardEntity;
import com.marco.otherside.hearth.entity.HearthVillagerEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 1.86.0: the villages of the Hearthlands (a {@link SavedData} of that level). One village stands in each region of
 * {@link #REGION} blocks where the land allows (no sea, river, beach, swamp or bare peak), the first by the arrival
 * point; it is founded when a player first comes near, and grows from then on, whether watched or not.
 */
public final class Villages extends SavedData {

    public static final String NAME = "otherside_hearth_villages";
    public static final int REGION = 768;
    /**
     * How near a player must come for a village to be founded: well beyond sight, as it is built at once to its age
     * (1.87.0; it used to be founded close by and put up block by block before the player's eyes).
     */
    private static final int FOUND = 420;
    /** The chunks round a village's centre kept loaded while it is first built. */
    private static final int AREA = (Village.GR + 4 >> 4) + 1;
    /** Blocks put per tick while a village is first built, out of sight. */
    private static final int PREPARE = 6000;
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TICKET =
            net.minecraft.server.level.TicketType.create("otherside_village", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    /** Sites waiting for their chunks before being founded: region id -> (site, walled). */
    private final Map<Long, Pending> pending = new HashMap<>();

    private record Pending(BlockPos site, boolean walled) {
    }

    private final Map<Long, Village> villages = new HashMap<>();
    private static final Map<Long, Optional<BlockPos>> SITES = new HashMap<>();
    private static final Map<UUID, Long> WHERE = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && Hearthlands.in(level)) {
                tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((MobSpawnEvent.PositionCheck e) -> {
            if (e.getLevel() instanceof ServerLevel level && Hearthlands.in(level) && e.getEntity() instanceof Enemy
                    && e.getSpawnType() == MobSpawnType.NATURAL && shelters(level, (int) e.getX(), (int) e.getZ())) {
                e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        });
        NeoForge.EVENT_BUS.addListener((ExplosionEvent.Detonate e) -> {
            if (e.getLevel() instanceof ServerLevel level && Hearthlands.in(level)) {
                Villages data = get(level);
                e.getAffectedBlocks().removeIf(p -> data.at(p.getX(), p.getZ(), 4) != null);
            }
        });
    }

    public static Villages get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Villages::new, Villages::load, null), NAME);
    }

    public java.util.Collection<Village> all() {
        return villages.values();
    }

    public Village byId(long id) {
        return villages.get(id);
    }

    /** Test helper: keeps {@code v} as one of this level's villages (as founded, without reading the land round it). */
    public void add(Village v) {
        villages.put(v.id, v);
    }

    /** The village whose ground holds {@code (x, z)}. */
    public Village at(int x, int z, int margin) {
        for (Village v : villages.values()) {
            if (v.contains(x, z, margin)) {
                return v;
            }
        }
        return null;
    }

    /** The village nearest {@code pos} within {@code range}. */
    public Village nearest(BlockPos pos, int range) {
        Village best = null;
        double bd = (double) range * range;
        for (Village v : villages.values()) {
            double d = v.center.distSqr(new BlockPos(pos.getX(), v.center.getY(), pos.getZ()));
            if (d <= bd) {
                bd = d;
                best = v;
            }
        }
        return best;
    }

    /** Whether no monster may be born at {@code (x, z)}: inside a walled village, or near any plaza. */
    public static boolean shelters(ServerLevel level, int x, int z) {
        for (Village v : get(level).villages.values()) {
            int dx = Math.abs(x - v.center.getX());
            int dz = Math.abs(z - v.center.getZ());
            if (v.walled && v.wallBuilt && dx < VillagePlan.WALL - 1 && dz < VillagePlan.WALL - 1 || dx < 20 && dz < 20) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ ticking

    private static void tick(ServerLevel level) {
        Villages data = get(level);
        long now = level.getGameTime();
        if (now % 40 == 0) {
            for (ServerPlayer player : level.players()) {
                foundNear(level, data, player);
                announce(data, player);
            }
        }
        boolean night = level.isNight();
        if (now % 10 == 0) {
            data.foundPending(level);
        }
        for (Village v : data.villages.values()) {
            if (!v.ready) {
                data.prepare(level, v, PREPARE);
                continue;
            }
            if (!level.isLoaded(v.center)) {
                continue;
            }
            if (!v.stocked && loaded(level, v.center)) {
                v.restock(level);
            }
            if (v.layout < Village.LAYOUT && loaded(level, v.center)) {
                v.refit(level, 6000);
            }
            v.grow(now);
            v.tickWork(level);
            if (now % 40 == 0) {
                v.gates(level, night);
                populate(level, v, now);
            }
        }
        if (now % 100 == 0 && !data.villages.isEmpty()) {
            data.setDirty();
        }
    }

    /** Founds the villages of the regions round a player as they come near them. */
    private static void foundNear(ServerLevel level, Villages data, ServerPlayer player) {
        int rx = Math.floorDiv(player.getBlockX() + REGION / 2, REGION);
        int rz = Math.floorDiv(player.getBlockZ() + REGION / 2, REGION);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long id = regionId(rx + i, rz + j);
                if (data.villages.containsKey(id)) {
                    continue;
                }
                Optional<BlockPos> site = site(level, rx + i, rz + j);
                if (site.isPresent() && !data.pending.containsKey(id)
                        && site.get().distToCenterSqr(player.getX(), site.get().getY(), player.getZ()) < (double) FOUND * FOUND
                        && data.at(site.get().getX(), site.get().getZ(), VillagePlan.REACH + 8) == null) {
                    // its chunks are loaded (and made, if need be) in the background first
                    data.pending.put(id, new Pending(site.get(), id == firstRegion(level) || Math.floorMod(id * 31L + level.getSeed(), 100L) < 45));
                    level.getChunkSource().addRegionTicket(TICKET, new net.minecraft.world.level.ChunkPos(site.get()), AREA,
                            new net.minecraft.world.level.ChunkPos(site.get()));
                }
            }
        }
    }

    /** Founds the waiting sites whose chunks are all in. */
    private void foundPending(ServerLevel level) {
        var it = pending.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            BlockPos site = e.getValue().site();
            if (!loaded(level, site)) {
                continue;
            }
            it.remove();
            Village v = found(level, e.getKey(), site, e.getValue().walled());
            v.ready = false;
        }
    }

    private static boolean loaded(ServerLevel level, BlockPos site) {
        int cx = site.getX() >> 4;
        int cz = site.getZ() >> 4;
        for (int i = -AREA + 1; i < AREA; i++) {
            for (int j = -AREA + 1; j < AREA; j++) {
                if (!level.hasChunk(cx + i, cz + j)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Builds a new village towards its starting age, {@code budget} blocks at a time; then it lives as any other. */
    private void prepare(ServerLevel level, Village v, int budget) {
        if (!loaded(level, v.center)) {
            level.getChunkSource().addRegionTicket(TICKET, new net.minecraft.world.level.ChunkPos(v.center), AREA, new net.minecraft.world.level.ChunkPos(v.center));
            return;
        }
        if (!v.work(level, budget)) {
            v.ready = true;
            v.lastTick = level.getGameTime();
            level.getChunkSource().removeRegionTicket(TICKET, new net.minecraft.world.level.ChunkPos(v.center), AREA, new net.minecraft.world.level.ChunkPos(v.center));
            setDirty();
            OtherSide.LOGGER.info("Hearthlands: {} stands at level {} ({} buildings)", v.name, v.level(), v.buildings());
        }
    }

    /**
     * Founds and builds at once the villages near {@code (x, z)} (the arrival point: they must stand before the player
     * comes).
     */
    public static void prepareNear(ServerLevel level, int x, int z) {
        Villages data = get(level);
        int rx = Math.floorDiv(x + REGION / 2, REGION);
        int rz = Math.floorDiv(z + REGION / 2, REGION);
        Optional<BlockPos> site = site(level, rx, rz);
        long id = regionId(rx, rz);
        if (site.isEmpty() || data.villages.containsKey(id) || data.at(site.get().getX(), site.get().getZ(), VillagePlan.REACH + 8) != null) {
            Village v = data.villages.get(id);
            if (v != null && !v.ready) {
                v.finishAll(level);
                v.ready = true;
            }
            return;
        }
        data.pending.remove(id);
        Village v = data.found(level, id, site.get(), id == firstRegion(level) || Math.floorMod(id * 31L + level.getSeed(), 100L) < 45);
        v.finishAll(level);
        v.ready = true;
        v.lastTick = level.getGameTime();
    }

    /**
     * How old a village is when found, from its seed: most stand at level 2 to 4, a few are hamlets or towns. The first
     * village (by the arrival point) is young, so its growth is seen.
     */
    /** Test helper: {@link #startAge}. */
    public static double startAgeOf(long seed, boolean first) {
        return startAge(seed, first);
    }

    static double startAge(long seed, boolean first) {
        RandomSource r = RandomSource.create(seed ^ 0xA6E5EEDL);
        int level;
        if (first) {
            level = 1 + r.nextInt(2);
        } else {
            int roll = r.nextInt(100);
            level = roll < 12 ? 1 : roll < 35 ? 2 : roll < 62 ? 3 : roll < 85 ? 4 : 5;
        }
        double[] days = VillagePlan.LEVEL_DAYS;
        double span = level < VillagePlan.MAX_LEVEL ? days[level + 1] - days[level] : 4.0D;
        return days[level] + span * r.nextDouble() * 0.8D;
    }

    private static void announce(Villages data, ServerPlayer player) {
        Village v = data.at(player.getBlockX(), player.getBlockZ(), 0);
        Long last = WHERE.get(player.getUUID());
        long id = v == null ? Long.MIN_VALUE : v.id;
        if (last == null || last != id) {
            WHERE.put(player.getUUID(), id);
            if (v != null) {
                player.displayClientMessage(Component.translatable("message.otherside.village.enter", v.name, v.level()), true);
            }
        }
    }

    public static long regionId(int rx, int rz) {
        return ((long) rx << 32) ^ (rz & 0xFFFFFFFFL);
    }

    /** The regions' first villages, by seed. */
    private static final Map<Long, Long> FIRST = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The region of the first village, by which one arrives (1.100.0: a world begins there): the middle one, or, when that lies
     * under the sea or among mountains, the nearest with good land for one.
     */
    private static long firstRegion(ServerLevel level) {
        return FIRST.computeIfAbsent(level.getSeed(), seed -> {
            for (int ring = 0; ring <= 24; ring++) {
                long best = Long.MIN_VALUE;
                double near = Double.MAX_VALUE;
                for (int rx = -ring; rx <= ring; rx++) {
                    for (int rz = -ring; rz <= ring; rz++) {
                        if (Math.max(Math.abs(rx), Math.abs(rz)) != ring) {
                            continue;
                        }
                        Optional<BlockPos> site = site(level, rx, rz);
                        if (site.isPresent() && site.get().distToCenterSqr(0.0D, 64.0D, 0.0D) < near) {
                            near = site.get().distToCenterSqr(0.0D, 64.0D, 0.0D);
                            best = regionId(rx, rz);
                        }
                    }
                }
                if (near < Double.MAX_VALUE) {
                    return best;
                }
            }
            return regionId(0, 0);
        });
    }

    /** The place of the first village; none in a world with no land for one for miles. */
    public static Optional<BlockPos> firstSite(ServerLevel level) {
        long id = firstRegion(level);
        return site(level, (int) (id >> 32), (int) id);
    }

    /** The site of a region's village (x and z; y is filled in when it is founded), or none if the land is bad. */
    public static Optional<BlockPos> site(ServerLevel level, int rx, int rz) {
        long key = regionId(rx, rz) ^ level.getSeed();
        return SITES.computeIfAbsent(key, k -> {
            RandomSource random = RandomSource.create(level.getSeed() ^ (rx * 341873128712L + rz * 132897987541L));
            int bx = rx * REGION + random.nextInt(301) - 150;
            int bz = rz * REGION + random.nextInt(301) - 150;
            if (rx == 0 && rz == 0) {
                bx = 0;
                bz = 0;
            }
            var generator = level.getChunkSource().getGenerator();
            var source = generator.getBiomeSource();
            var sampler = level.getChunkSource().randomState().sampler();
            // 1.88.0: of the places with good land, the flattest (the first one flat enough)
            BlockPos best = null;
            int bestRough = Integer.MAX_VALUE;
            for (int t = 0; t < 25; t++) {
                int x = bx + (t % 5 - 2) * 72;
                int z = bz + (t / 5 - 2) * 72;
                if (t == 0) {
                    x = bx;
                    z = bz;
                } else if (t == 12) {
                    continue;
                }
                Holder<Biome> biome = source.getNoiseBiome(x >> 2, 64 >> 2, z >> 2, sampler);
                if (!good(biome)) {
                    continue;
                }
                int rough = roughness(level, generator, x, z);
                if (rough < bestRough) {
                    bestRough = rough;
                    best = new BlockPos(x, 64, z);
                }
                if (rough <= 8) {
                    break;
                }
            }
            return Optional.ofNullable(best);
        });
    }

    /** How uneven the land is round {@code (x, z)}: the spread of its heights over the village's ground (from the noise). */
    private static int roughness(ServerLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator, int x, int z) {
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        int sea = level.getSeaLevel();
        int wet = 0;
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                int h = generator.getBaseHeight(x + i * 30, z + j * 30, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,
                        level, level.getChunkSource().randomState());
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
                if (h < sea) {
                    wet++;
                }
            }
        }
        return hi - lo + wet * 4;
    }

    private static boolean good(Holder<Biome> b) {
        return !b.is(BiomeTags.IS_OCEAN) && !b.is(BiomeTags.IS_DEEP_OCEAN) && !b.is(BiomeTags.IS_RIVER) && !b.is(BiomeTags.IS_BEACH)
                && !b.is(Biomes.SWAMP) && !b.is(Biomes.MANGROVE_SWAMP) && !b.is(Biomes.JAGGED_PEAKS) && !b.is(Biomes.FROZEN_PEAKS)
                && !b.is(Biomes.STONY_PEAKS) && !b.is(Biomes.STONY_SHORE) && !b.is(Biomes.MUSHROOM_FIELDS) && !b.is(Biomes.WINDSWEPT_HILLS)
                && !b.is(Biomes.WINDSWEPT_GRAVELLY_HILLS);
    }

    /**
     * Founds a village at {@code site}: the lie of its land is taken first ({@link Village#sampleGrade}), and its plaza
     * set on it.
     */
    public Village found(ServerLevel level, long id, BlockPos site, boolean walled) {
        level.getChunk(site.getX() >> 4, site.getZ() >> 4);
        int[] grade = Village.sampleGrade(level, site.getX(), site.getZ());
        int y = Math.max(level.getSeaLevel() + 1, (int) Math.round(Village.gradeAt(grade, 0, 0)) + 1);
        BlockPos center = new BlockPos(site.getX(), y, site.getZ());
        long seed = level.getSeed() ^ id * 0x2545F4914F6CDD1DL;
        Village v = new Village(id, name(seed), center, seed, Style.of(level.getBiome(center)), walled);
        v.lastTick = level.getGameTime();
        v.growth = startAge(seed, id == firstRegion(level));
        v.grade = grade;
        v.graded = false;
        villages.put(id, v);
        setDirty();
        OtherSide.LOGGER.info("Hearthlands: founded the village {} at {} ({}, {})", v.name, center, v.style, walled ? "walled" : "open");
        return v;
    }

    /** A village name from syllables (it reads the same in every language). */
    static String name(long seed) {
        String[] a = {"Al", "Bren", "Cor", "Dun", "El", "Fen", "Gal", "Hal", "Ira", "Lun", "Mar", "Nor", "Os", "Pel", "Quel", "Rav", "Sol", "Tor", "Val", "Wyn"};
        String[] b = {"dor", "mere", "brook", "vale", "wick", "ford", "holm", "stead", "haven", "moor", "crest", "field", "ton", "garde"};
        RandomSource r = RandomSource.create(seed);
        return a[r.nextInt(a.length)] + b[r.nextInt(b.length)];
    }

    // ------------------------------------------------------------------ the people

    private static void populate(ServerLevel level, Village v, long now) {
        int lvl = v.level();
        AABB box = new AABB(v.center).inflate(VillagePlan.REACH + 12, 48, VillagePlan.REACH + 12);
        int villagers = level.getEntitiesOfClass(HearthVillagerEntity.class, box, e -> e.villageId() == v.id).size();
        int guards = level.getEntitiesOfClass(HearthGuardEntity.class, box, e -> e.villageId() == v.id).size();
        // the builders: as many as the level calls for; one not seen for two minutes is lost (one in ground not
        // loaded is still counted, by the ticks it lived)
        v.builders.values().removeIf(seen -> now - seen > 2400);
        int builders = v.builders.size();
        int wanted = v.built[0] == 0 ? 1 : VillagePlan.builders(lvl);
        if (builders < wanted && now - v.builderCalled > 200) {
            spawnBuilder(level, v);
        }
        if (v.built[0] == 0) {
            return;
        }
        BlockPos at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                v.center.offset(0, 0, VillagePlan.PLAZA - 2));
        if (villagers < VillagePlan.villagers(lvl) && now >= v.nextVillager) {
            HearthVillagerEntity e = OtherSide.HEARTH_VILLAGER.get().create(level);
            if (e != null) {
                Trades.Job job = Trades.Job.ORDER[v.spawned % Trades.Job.ORDER.length];
                e.settle(v, job, Personality.random(level.random), home(v, v.spawned), level.random);
                e.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(e);
                v.spawned++;
            }
            v.nextVillager = now + (villagers < 3 ? 40 : 1200);
        }
        if (guards < VillagePlan.guards(lvl, v.walled) && now >= v.nextGuard) {
            HearthGuardEntity g = OtherSide.HEARTH_GUARD.get().create(level);
            if (g != null) {
                g.settle(v);
                g.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() - 1.5D, level.random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(g);
                v.guardsSpawned++;
            }
            v.nextGuard = now + (guards < 1 ? 40 : 1800);
        }
    }

    private static void spawnBuilder(ServerLevel level, Village v) {
        var b = OtherSide.HEARTH_BUILDER.get().create(level);
        if (b == null) {
            return;
        }
        b.settle(v);
        BlockPos at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                v.center.offset(2, 0, VillagePlan.PLAZA - 1));
        b.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(b);
        v.builders.put(b.getUUID(), level.getGameTime());
        v.builderCalled = level.getGameTime();
    }

    /** The door of the {@code n}-th home (a house, else the plaza). */
    private static BlockPos home(Village v, int n) {
        java.util.List<VillagePlan.Lot> homes = new java.util.ArrayList<>();
        for (VillagePlan.Lot lot : v.lots()) {
            if (lot.kind() == VillagePlan.Kind.HOUSE && v.built[lot.id()] > 0) {
                homes.add(lot);
            }
        }
        if (homes.isEmpty()) {
            return v.center;
        }
        return v.lotCenter(homes.get(n % homes.size())).above();
    }

    /** A trade done: the village grows richer (and so faster). */
    public static void traded(ServerLevel level, long id, int emeralds) {
        Village v = get(level).byId(id);
        if (v != null) {
            v.wealth += Math.max(1, emeralds);
            v.growth += 0.01D * Math.max(1, emeralds);
            get(level).setDirty();
        }
    }

    // ------------------------------------------------------------------ saving

    public static Villages load(CompoundTag tag, HolderLookup.Provider registries) {
        Villages data = new Villages();
        ListTag list = tag.getList("villages", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Village v = Village.load(list.getCompound(i));
            data.villages.put(v.id, v);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Village v : villages.values()) {
            list.add(v.save());
        }
        tag.put("villages", list);
        return tag;
    }

    // ------------------------------------------------------------------ the command

    /** {@code /ots village info | grow <days> [instant] | found [walled]}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("village")
                .then(Commands.literal("info").executes(c -> info(c)))
                .then(Commands.literal("grow")
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 100))
                                .executes(c -> grow(c, false))
                                .then(Commands.literal("instant").executes(c -> grow(c, true)))))
                .then(Commands.literal("found")
                        .executes(c -> found(c, false))
                        .then(Commands.literal("walled").executes(c -> found(c, true))));
    }

    private static Village nearestOf(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getLevel();
        if (!Hearthlands.in(level)) {
            c.getSource().sendFailure(Component.translatable("commands.otherside.village.not_here"));
            return null;
        }
        Village v = get(level).nearest(BlockPos.containing(c.getSource().getPosition()), 400);
        if (v == null) {
            c.getSource().sendFailure(Component.translatable("commands.otherside.village.none"));
        }
        return v;
    }

    private static int info(CommandContext<CommandSourceStack> c) {
        Village v = nearestOf(c);
        if (v == null) {
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        AABB box = new AABB(v.center).inflate(VillagePlan.REACH + 12, 48, VillagePlan.REACH + 12);
        int people = level.getEntitiesOfClass(HearthVillagerEntity.class, box, e -> e.villageId() == v.id).size();
        int guards = level.getEntitiesOfClass(HearthGuardEntity.class, box, e -> e.villageId() == v.id).size();
        int lvl = v.level();
        double next = lvl >= VillagePlan.MAX_LEVEL ? 0.0D : VillagePlan.LEVEL_DAYS[lvl + 1] - v.growth;
        c.getSource().sendSuccess(() -> Component.translatable("commands.otherside.village.info", v.name, lvl,
                String.format(java.util.Locale.ROOT, "%.1f", v.growth), String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, next)),
                v.buildings(), people, guards, v.wealth,
                Component.translatable(v.walled ? "commands.otherside.village.walled" : "commands.otherside.village.open"),
                v.center.getX(), v.center.getY(), v.center.getZ()), false);
        return 1;
    }

    private static int grow(CommandContext<CommandSourceStack> c, boolean instant) {
        Village v = nearestOf(c);
        if (v == null) {
            return 0;
        }
        int days = IntegerArgumentType.getInteger(c, "days");
        v.growth += days;
        if (instant) {
            v.finishAll(c.getSource().getLevel());
        }
        get(c.getSource().getLevel()).setDirty();
        c.getSource().sendSuccess(() -> Component.translatable("commands.otherside.village.grown", v.name, days, v.level()), true);
        return 1;
    }

    private static int found(CommandContext<CommandSourceStack> c, boolean walled) {
        ServerLevel level = c.getSource().getLevel();
        if (!Hearthlands.in(level)) {
            c.getSource().sendFailure(Component.translatable("commands.otherside.village.not_here"));
            return 0;
        }
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        Villages data = get(level);
        Village near = data.at(at.getX(), at.getZ(), VillagePlan.REACH + 8);
        if (near != null) {
            c.getSource().sendFailure(Component.translatable("commands.otherside.village.too_close", near.name));
            return 0;
        }
        Village v = data.found(level, at.asLong() | 1L << 62, at, walled);
        v.growth = 0.0D; // founded by hand: it starts from nothing, and is seen to grow
        c.getSource().sendSuccess(() -> Component.translatable("commands.otherside.village.founded", v.name), true);
        return 1;
    }
}
