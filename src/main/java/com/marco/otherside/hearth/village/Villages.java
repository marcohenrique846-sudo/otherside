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
    /** How near a player must come to found a village. */
    private static final int FOUND = 144;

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
        for (Village v : data.villages.values()) {
            if (!level.isLoaded(v.center)) {
                continue;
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
                if (site.isPresent() && site.get().distToCenterSqr(player.getX(), site.get().getY(), player.getZ()) < (double) FOUND * FOUND
                        && data.at(site.get().getX(), site.get().getZ(), VillagePlan.WALL + 8) == null) {
                    data.found(level, id, site.get(), rx + i == 0 && rz + j == 0 || Math.floorMod(id * 31L + level.getSeed(), 100L) < 45);
                }
            }
        }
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
            var source = level.getChunkSource().getGenerator().getBiomeSource();
            var sampler = level.getChunkSource().randomState().sampler();
            for (int t = 0; t < 25; t++) {
                int x = bx + (t % 5 - 2) * 72 * (t == 0 ? 0 : 1);
                int z = bz + (t / 5 - 2) * 72 * (t == 0 ? 0 : 1);
                if (t == 0) {
                    x = bx;
                    z = bz;
                }
                Holder<Biome> biome = source.getNoiseBiome(x >> 2, 64 >> 2, z >> 2, sampler);
                if (good(biome)) {
                    return Optional.of(new BlockPos(x, 64, z));
                }
            }
            return Optional.empty();
        });
    }

    private static boolean good(Holder<Biome> b) {
        return !b.is(BiomeTags.IS_OCEAN) && !b.is(BiomeTags.IS_DEEP_OCEAN) && !b.is(BiomeTags.IS_RIVER) && !b.is(BiomeTags.IS_BEACH)
                && !b.is(Biomes.SWAMP) && !b.is(Biomes.MANGROVE_SWAMP) && !b.is(Biomes.JAGGED_PEAKS) && !b.is(Biomes.FROZEN_PEAKS)
                && !b.is(Biomes.STONY_PEAKS) && !b.is(Biomes.STONY_SHORE) && !b.is(Biomes.MUSHROOM_FIELDS) && !b.is(Biomes.WINDSWEPT_HILLS)
                && !b.is(Biomes.WINDSWEPT_GRAVELLY_HILLS);
    }

    /** Founds a village at {@code site} (its height found from the ground round it). */
    public Village found(ServerLevel level, long id, BlockPos site, boolean walled) {
        level.getChunk(site.getX() >> 4, site.getZ() >> 4);
        int[] hs = new int[25];
        int n = 0;
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                hs[n++] = Village.groundY(level, site.getX() + i * 8, site.getZ() + j * 8) + 1;
            }
        }
        java.util.Arrays.sort(hs);
        int y = Math.max(level.getSeaLevel() + 1, hs[12]);
        BlockPos center = new BlockPos(site.getX(), y, site.getZ());
        long seed = level.getSeed() ^ id * 0x2545F4914F6CDD1DL;
        Village v = new Village(id, name(seed), center, seed, Style.of(level.getBiome(center)), walled);
        v.lastTick = level.getGameTime();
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
        AABB box = new AABB(v.center).inflate(VillagePlan.WALL + 12, 48, VillagePlan.WALL + 12);
        int villagers = level.getEntitiesOfClass(HearthVillagerEntity.class, box, e -> e.villageId() == v.id).size();
        int guards = level.getEntitiesOfClass(HearthGuardEntity.class, box, e -> e.villageId() == v.id).size();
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
        AABB box = new AABB(v.center).inflate(VillagePlan.WALL + 12, 48, VillagePlan.WALL + 12);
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
        Village near = data.at(at.getX(), at.getZ(), VillagePlan.WALL + 8);
        if (near != null) {
            c.getSource().sendFailure(Component.translatable("commands.otherside.village.too_close", near.name));
            return 0;
        }
        Village v = data.found(level, at.asLong() | 1L << 62, at, walled);
        c.getSource().sendSuccess(() -> Component.translatable("commands.otherside.village.founded", v.name), true);
        return 1;
    }
}
