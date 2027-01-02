package com.marco.otherside.hearth.village;

import java.util.Map;
import java.util.ArrayList;
import com.marco.otherside.hearth.village.VillagePlan.Kind;
import com.marco.otherside.hearth.village.VillagePlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

import java.util.List;

/**
 * 1.86.0: one Hearthlands village. It grows with time (days of growth, faster the more is traded with it) through
 * {@link VillagePlan#MAX_LEVEL} levels; at each level the plan asks for more and better buildings, and the villagers put
 * them up one at a time, block by block from the bottom ({@link #work}), old buildings rebuilt into their next tier where
 * they stand. The roads are paved and lit, walled villages close a wall round themselves, and the gates shut at night.
 */
public final class Village {

    /** The levels of a lot job, below its floor to the top of its roof. */
    private static final int LOW = -10;
    private static final int HIGH = 26;
    /**
     * Blocks put per tick while the builder hammers, and when the village is catching up (1.87.0: slow enough that a
     * building is seen to rise under the hammer, a small house in some twenty seconds).
     */
    private static final int PACE = 1;
    private static final int RUSH = 3;

    public final long id;
    public final String name;
    public final BlockPos center;
    public final long seed;
    public final Style style;
    public final boolean walled;
    public double growth;
    public long lastTick;
    public int wealth;
    public int spawned;
    public int guardsSpawned;
    public long nextVillager;
    public long nextGuard;
    public boolean gatesOpen = true;
    public final int[] built;
    final int[] baseY;
    public int roadTier;
    public int roadLength;
    public boolean wallBuilt;
    /** 1.89.0: whether its chests were stocked (the villages built before 1.89.0 had them empty: filled once, when near). */
    public boolean stocked = true;
    /** 1.95.0: the way its buildings are drawn; an older village is put right once, when near ({@link #refit}). */
    public static final int LAYOUT = 3; // (3: the walls of 1.102.0)
    public int layout = LAYOUT;
    /** 1.104.0: whether what earlier versions left hanging over it was looked for and taken away ({@link #sweep}). */
    public static final int SWEEP = 2;
    public int swept;
    private int sweeping;
    private Hanging hanging;
    private int refitting;
    private Job refit;
    private Job wallAgain;
    private boolean wallDone;
    /** Whether the wild trees were felled over the village's ground (the first work of all). */
    public boolean cleared;
    /** 1.87.0: whether the village stands at its starting age (it is built out of sight before anyone sees it). */
    public boolean ready = true;
    /** When a builder last struck with the hammer at any of the village's work. */
    public long hammered = Long.MIN_VALUE;
    /** 1.88.0: the builders about, by id, and when each was last seen (saved: one in ground not loaded is not made twice). */
    public final java.util.Map<java.util.UUID, Long> builders = new java.util.HashMap<>();
    /** When a builder was last sent for. */
    public long builderCalled = Long.MIN_VALUE / 2;
    final java.util.List<Long> gates = new java.util.ArrayList<>();

    /** 1.88.0: the work in hand: several buildings at once (one to a builder), or one of the village's own works. */
    final List<Job> jobs = new java.util.ArrayList<>();
    /**
     * 1.88.0: the land the village is laid on: its own ground heights smoothed out over twenty blocks, flat round the
     * plaza ({@link #GSTEP}-block grid over {@link #GR} blocks each way), or null (a village from before).
     */
    int[] grade;
    /** Whether the land was shaped to {@link #grade}. */
    public boolean graded = true;
    private final List<Lot> lots;

    /**
     * One piece of work: a building (type 0, its lot and the tier it is raised to), the roads (1), the wall (2), the
     * felling of the trees (3) or the shaping of the land (4). Builders claim the buildings, one each, and the work goes
     * up only while they hammer at it ({@link #boost}).
     */
    public static final class Job {
        final int type;
        final int lot;
        final int tier;
        int index;
        Canvas canvas;
        int[] shape;
        Canvas old;
        float[] weight;
        Hanging hanging;
        /** When it was last hammered at, and how hard (blocks a tick, summed over the builders at it this tick). */
        long hammered = Long.MIN_VALUE / 2;
        double boost;
        double carry;
        java.util.UUID builder;
        long claimed = Long.MIN_VALUE / 2;
        /** The last block put (where the hammer sends its chips flying). */
        public BlockPos lastPlaced;

        Job(int type, int lot, int tier) {
            this.type = type;
            this.lot = lot;
            this.tier = tier;
        }

        public int type() {
            return type;
        }

        public int lot() {
            return lot;
        }

        /** A builder at it this tick, putting {@code speed} blocks a tick. */
        public void hammer(long now, double speed) {
            hammered = now;
            boost += speed;
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("type", type);
            t.putInt("lot", lot);
            t.putInt("tier", tier);
            t.putInt("index", index);
            return t;
        }
    }

    public Village(long id, String name, BlockPos center, long seed, Style style, boolean walled) {
        this.id = id;
        this.name = name;
        this.center = center;
        this.seed = seed;
        this.style = style;
        this.walled = walled;
        this.lots = VillagePlan.lots(seed);
        this.built = new int[lots.size()];
        this.baseY = new int[lots.size()];
        java.util.Arrays.fill(baseY, Integer.MIN_VALUE);
    }

    public List<Lot> lots() {
        return lots;
    }

    public int level() {
        return VillagePlan.level(growth);
    }

    /** Whether {@code (x, z)} (world) is inside the village (its wall, or where the wall would be). */
    public boolean contains(int x, int z, int margin) {
        return Math.abs(x - center.getX()) <= VillagePlan.REACH + margin && Math.abs(z - center.getZ()) <= VillagePlan.REACH + margin;
    }

    /** How fast it grows: up to twice as fast with trade. */
    public double rate() {
        return 1.0D + Math.min(1.0D, wealth / 256.0D);
    }

    /** The world centre of a lot (at its floor, once it has one). */
    public BlockPos lotCenter(Lot lot) {
        int y = baseY[lot.id()] == Integer.MIN_VALUE ? center.getY() : baseY[lot.id()];
        return new BlockPos(center.getX() + lot.centerX(), y, center.getZ() + lot.centerZ());
    }

    /**
     * Where a builder stands to work at {@code job}: round a building (before it, then beside it, behind it and at its
     * other side as it goes up), at the plaza for the roads and the land, by the wall.
     */
    public BlockPos builderSite(ServerLevel level, Job job) {
        int x;
        int z;
        if (job.type == 0 && job.lot > 0) {
            Lot lot = lots.get(job.lot);
            int w = lot.localW();
            int d = lot.localD();
            int[][] round = {{w / 2, -2}, {-2, d / 2}, {w / 2, d + 1}, {w + 1, d / 2}};
            int[] at = round[job.index / Math.max(400, w * d * 4) % 4];
            x = lot.worldX(Math.max(0, Math.min(w - 1, at[0])), Math.max(0, Math.min(d - 1, at[1])));
            z = lot.worldZ(Math.max(0, Math.min(w - 1, at[0])), Math.max(0, Math.min(d - 1, at[1])));
            // step out of the lot on the chosen side
            x += Integer.signum(x - lot.centerX()) * (Math.abs(x - lot.centerX()) * 2 >= lot.w() - 2 ? 2 : 0);
            z += Integer.signum(z - lot.centerZ()) * (Math.abs(z - lot.centerZ()) * 2 >= lot.d() - 2 ? 2 : 0);
        } else if (job.type == 2) {
            x = VillagePlan.WALL - 4;
            z = 0;
        } else {
            x = 0;
            z = VillagePlan.PLAZA + 1;
        }
        x += center.getX();
        z += center.getZ();
        // somewhere to stand near the village's own height (not on a roof or under an eave): ground with room above
        int ref = job.type == 0 && baseY[job.lot] != Integer.MIN_VALUE ? baseY[job.lot] : center.getY();
        for (int y = ref + 8; y > ref - 16; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                return p;
            }
        }
        return new BlockPos(x, groundY(level, x, z) + 1, z);
    }

    /** Where {@code job} is going on. */
    public BlockPos jobSite(Job job) {
        if (job.type == 0) {
            return lotCenter(lots.get(job.lot));
        }
        if (job.type == 2) {
            return center.offset(VillagePlan.WALL - 4, 0, 0);
        }
        return center;
    }

    /** Where the first work in hand is going on (null when nothing is being built). */
    public BlockPos jobSite() {
        return jobs.isEmpty() ? null : jobSite(jobs.get(0));
    }

    public List<Job> jobs() {
        return jobs;
    }

    /** How many buildings stand (the plaza not counted). */
    public int buildings() {
        int n = 0;
        for (int i = 1; i < built.length; i++) {
            if (built[i] > 0) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ growth and jobs

    /** Time passes (also while nobody was near: it is counted from {@link #lastTick}). */
    public void grow(long now) {
        if (lastTick <= 0) {
            lastTick = now;
        }
        long dt = Math.max(0L, now - lastTick);
        growth = Math.min(VillagePlan.LEVEL_DAYS[VillagePlan.MAX_LEVEL] + 5.0D, growth + dt / 24000.0D * rate());
        lastTick = now;
    }

    /**
     * The next work to take up (the felling, the land, the plaza, the roads, the wall, new buildings, then upgrades), or
     * none. The village's own works are done alone; buildings, several at once.
     */
    Job nextJob() {
        int level = level();
        boolean idle = jobs.isEmpty();
        if (!cleared) {
            return idle ? new Job(3, 0, 1) : null;
        }
        if (!graded && grade != null) {
            return idle ? new Job(4, 0, 1) : null;
        }
        int plaza = lots.get(0).tier(level);
        if (built[0] < plaza) {
            return idle ? new Job(0, 0, plaza) : null;
        }
        int rt = VillagePlan.roadTier(level);
        int rl = VillagePlan.roadLength(level);
        if (roadTier < rt || roadLength < rl) {
            return idle ? new Job(1, 0, rt) : null;
        }
        if (walled && level >= 2 && !wallBuilt) {
            return idle ? new Job(2, 0, 1) : null;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (Lot lot : lots) {
                int target = lot.tier(level);
                if (lot.id() > 0 && built[lot.id()] < target && (pass == 1 || built[lot.id()] == 0) && !inHand(lot.id())) {
                    return new Job(0, lot.id(), target);
                }
            }
        }
        return null;
    }

    private boolean inHand(int lot) {
        for (Job j : jobs) {
            if (j.type == 0 && j.lot == lot) {
                return true;
            }
        }
        return false;
    }

    public boolean busy() {
        return !jobs.isEmpty();
    }

    /**
     * A builder ({@code who}) asks for work: their own building, else one nobody is at, else a new one, else a hand at
     * the village's own work. Null when there is nothing to do.
     */
    public Job claim(java.util.UUID who, long now) {
        for (Job j : jobs) {
            if (who.equals(j.builder) && now - j.claimed < 200) {
                j.claimed = now;
                return j;
            }
        }
        for (Job j : jobs) {
            if (j.builder == null || now - j.claimed >= 200) {
                j.builder = who;
                j.claimed = now;
                return j;
            }
        }
        Job n = ready ? nextJob() : null;
        if (n != null) {
            n.builder = who;
            n.claimed = now;
            jobs.add(n);
            return n;
        }
        return jobs.isEmpty() ? null : jobs.get(0);
    }

    /**
     * Puts up to {@code budget} blocks of the first work in hand (taking one up if there is none): the village built out
     * of sight, or by command. Returns whether there is still work to do.
     */
    public boolean work(ServerLevel level, int budget) {
        if (jobs.isEmpty()) {
            Job j = nextJob();
            if (j == null) {
                return false;
            }
            jobs.add(j);
        }
        run(level, jobs.get(0), budget);
        return !jobs.isEmpty() || nextJob() != null;
    }

    /** Up to {@code budget} blocks of {@code job}; the job is let go of when done. */
    private void run(ServerLevel level, Job job, int budget) {
        int done = 0;
        int steps = 0;
        while (done < budget && steps < budget * 8 + 64 && jobs.contains(job)) {
            boolean placed = switch (job.type) {
                case 0 -> lotStep(level, job);
                case 1 -> roadStep(level, job);
                case 3 -> clearStep(level, job);
                case 4 -> gradeStep(level, job);
                default -> wallStep(level, job);
            };
            steps++;
            if (placed) {
                done++;
            }
        }
    }

    /**
     * The work of a tick: each building goes up as fast as its builders hammer (and not at all without them); the land
     * and the felling go briskly on their own, the roads and the wall at four times the builders' pace. With nobody
     * at work, a slow trickle, so a village whose builders are lost still grows.
     */
    public void tickWork(ServerLevel level) {
        if (!ready) {
            return;
        }
        long now = level.getGameTime();
        boolean worked = false;
        for (Job j : List.copyOf(jobs)) {
            if (j.type == 3 || j.type == 4) {
                run(level, j, 160);
                worked = true;
                continue;
            }
            if (now - j.hammered <= 30) {
                worked = true;
                j.carry += j.boost * (j.type == 0 ? 1.0D : 4.0D);
                j.boost = 0.0D;
                int n = (int) j.carry;
                if (n > 0) {
                    j.carry -= n;
                    run(level, j, n);
                }
            }
        }
        if (!worked && now % 40 == 0) {
            work(level, 1);
        }
    }

    /** Builds everything the current level asks for at once (the command). */
    public void finishAll(ServerLevel level) {
        for (int guard = 0; guard < 800 && work(level, 1_000_000); guard++) {
            // keep going
        }
    }

    // ------------------------------------------------------------------ the lots

    private boolean lotStep(ServerLevel level, Job job) {
        Lot lot = lots.get(job.lot);
        int w = lot.localW();
        int d = lot.localD();
        int total = w * d * (HIGH - LOW + 1);
        if (job.index >= total) {
            finishLot(level, lot, job);
            return false;
        }
        if (job.canvas == null) {
            job.canvas = VillageBuilds.draw(lot, job.tier, style, seed);
            if (baseY[lot.id()] == Integer.MIN_VALUE) {
                baseY[lot.id()] = baseOf(level, lot);
            }
            job.old = built[lot.id()] == 0 ? null : VillageBuilds.draw(lot, built[lot.id()], style, seed);
            job.shape = shape(level, lot, job.canvas, job.old);
        }
        Canvas jobCanvas = job.canvas;
        Canvas oldCanvas = job.old;
        int i = job.index++;
        int layer = i / (w * d);
        int rem = i % (w * d);
        int lx = rem % w;
        int lz = rem / w;
        int y = LOW + layer;
        BlockPos pos = new BlockPos(center.getX() + lot.worldX(lx, lz), baseY[lot.id()] + y, center.getZ() + lot.worldZ(lx, lz));
        BlockState now = level.getBlockState(pos);
        BlockState drawn = jobCanvas.get(lx, y, lz);
        int top = job.shape[lx + lz * w];
        BlockState want;
        if (top == KEEP) {
            // a column left as it was, but for what the building's old tier had there
            if (drawn == null && !(y >= 0 && oldCanvas != null && oldCanvas.has(lx, y, lz))) {
                return false;
            }
            want = drawn != null ? drawn : Blocks.AIR.defaultBlockState();
        } else if (drawn != null) {
            want = drawn;
        } else if (y < top) {
            if (!loose(now)) {
                return false;
            }
            want = top == -1 && jobCanvas.has(lx, 0, lz) ? style.base.defaultBlockState() : Blocks.DIRT.defaultBlockState();
        } else if (y == top) {
            if (earth(now) && !now.is(Blocks.DIRT)) {
                return false;
            }
            want = ground();
        } else {
            if (now.isAir()) {
                return false;
            }
            want = Blocks.AIR.defaultBlockState();
        }
        want = want.rotate(lot.rotation());
        if (now == want) {
            return false;
        }
        if (job == refit && now.hasBlockEntity() && level.getBlockEntity(pos) instanceof net.minecraft.world.Container box && holds(box)) {
            return false; // somebody keeps something there
        }
        place(level, pos, want);
        stock(level, pos, lot.kind(), want);
        if (!want.isAir()) {
            job.lastPlaced = pos;
        }
        return !want.isAir();
    }

    /**
     * 1.89.0: a chest or barrel just put in a building gets the loot of its trade (the vanilla village chests: a house's
     * food and odds and ends, the smith's iron, the chapel's gold and lapis, the library's maps), drawn when first opened.
     */
    public static void stock(ServerLevel level, BlockPos pos, Kind kind, BlockState state) {
        if (!state.is(Blocks.CHEST) && !state.is(Blocks.BARREL)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box && box.isEmpty()) {
            box.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/village/" + lootOf(kind, state, pos))),
                    level.getSeed() ^ pos.asLong());
        }
    }

    /** The vanilla village chest a building's {@code kind} keeps (the barrel of a smithy is the toolsmith's). */
    public static String lootOf(Kind kind, BlockState state, BlockPos pos) {
        boolean barrel = state.is(Blocks.BARREL);
        int h = (int) (pos.asLong() * 0x9E3779B97F4A7C15L >>> 63);
        return switch (kind) {
            case SMITH -> barrel ? "village_toolsmith" : "village_weaponsmith";
            case MARKET -> barrel ? "village_fletcher" : h == 0 ? "village_butcher" : "village_shepherd";
            case TAVERN -> barrel ? "village_butcher" : "village_plains_house";
            case LIBRARY -> "village_cartographer";
            case CHAPEL -> "village_temple";
            case HALL -> barrel ? "village_mason" : "village_cartographer";
            case TOWER -> barrel ? "village_fletcher" : "village_armorer";
            case FARM -> barrel ? "village_fisher" : "village_plains_house";
            case PEN -> barrel ? "village_tannery" : "village_shepherd";
            default -> barrel ? "village_tannery" : "village_plains_house";
        };
    }

    /** 1.89.0: stocks the empty chests and barrels of the buildings already up (a village from before 1.89.0), once. */
    public void restock(ServerLevel level) {
        stocked = true;
        for (Lot lot : lots) {
            int tier = built[lot.id()];
            if (lot.kind() == Kind.PLAZA || tier == 0 || baseY[lot.id()] == Integer.MIN_VALUE) {
                continue;
            }
            Canvas c = VillageBuilds.draw(lot, tier, style, seed);
            for (var e : c.blocks().entrySet()) {
                BlockState st = e.getValue();
                if (!st.is(Blocks.CHEST) && !st.is(Blocks.BARREL)) {
                    continue;
                }
                long k = e.getKey();
                int lx = (int) (k >> 20 & 0x3FF);
                int y = (int) (k >> 10 & 0x3FF) - 64;
                int lz = (int) (k & 0x3FF);
                BlockPos pos = new BlockPos(center.getX() + lot.worldX(lx, lz), baseY[lot.id()] + y, center.getZ() + lot.worldZ(lx, lz));
                if (level.isLoaded(pos)) {
                    stock(level, pos, lot.kind(), level.getBlockState(pos));
                }
            }
        }
    }

    /** {@link #shape}: a column to leave alone. */
    private static final int KEEP = Integer.MIN_VALUE;

    /**
     * The ground each column of a lot is shaped to, relative to its floor: flat (-1) under the building and two blocks
     * round it; further out, on a first build, easing back to the land's own height (so a lot is no square cut in a
     * hill nor a square pad on it); on a rebuild, left as it is.
     */
    private int[] shape(ServerLevel level, Lot lot, Canvas canvas, Canvas old) {
        int w = lot.localW();
        int d = lot.localD();
        boolean[] foot = new boolean[w * d];
        for (long k : canvas.blocks().keySet()) {
            int x = (int) (k >> 20 & 0x3FF);
            int yy = (int) (k >> 10 & 0x3FF) - 64;
            int z = (int) (k & 0x3FF);
            if (yy >= -1 && x < w && z < d) {
                foot[x + z * w] = true;
            }
        }
        int[] out = new int[w * d];
        int base = baseY[lot.id()];
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                int near = 99;
                for (int i = 0; i < w; i++) {
                    for (int j = 0; j < d; j++) {
                        if (foot[i + j * w]) {
                            near = Math.min(near, Math.max(Math.abs(i - x), Math.abs(j - z)));
                        }
                    }
                }
                if (near <= 2) {
                    out[x + z * w] = -1;
                } else if (old != null) {
                    out[x + z * w] = KEEP;
                } else {
                    int nat = groundY(level, center.getX() + lot.worldX(x, z), center.getZ() + lot.worldZ(x, z)) - base;
                    double f = Math.min(1.0D, (near - 2) / 6.0D);
                    f = f * f * (3.0D - 2.0D * f);
                    out[x + z * w] = (int) Math.round(-1 + (nat + 1) * f);
                }
            }
        }
        return out;
    }

    /** Soil, stone and the like: what the top of the ground may be made of. */
    private static boolean earth(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.DIRT_PATH)
                || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.PACKED_ICE);
    }

    /** 1.104.0: an ore of the game, of this mod or of another (by the common tag, or made like the game's). */
    static boolean ore(BlockState s) {
        return s.is(Tags.Blocks.ORES) || s.is(Blocks.RAW_IRON_BLOCK) || s.is(Blocks.RAW_COPPER_BLOCK)
                || s.getBlock() instanceof net.minecraft.world.level.block.DropExperienceBlock && !s.is(Blocks.SCULK)
                || s.getBlock() instanceof net.minecraft.world.level.block.RedStoneOreBlock;
    }

    /**
     * Ground that shaping the land may cut. 1.104.0: with all that lies in it, ores, veins of other stone, geodes (only the soil and
     * the plain stone round them used to go, and they were left hanging over the village).
     */
    public static boolean natural(BlockState s) {
        return earth(s) || ore(s) || s.is(Tags.Blocks.STONES) || s.is(BlockTags.ICE) || s.is(Blocks.CALCITE) || s.is(Blocks.SMOOTH_BASALT)
                || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.SUSPICIOUS_GRAVEL) || s.is(Blocks.INFESTED_STONE) || s.is(Blocks.INFESTED_DEEPSLATE)
                || s.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) && s.getFluidState().isEmpty();
    }

    /** What is {@link #natural}, and what is so only where nobody has built yet: boulders, geodes, fossils, sculk. */
    static boolean wild(BlockState s) {
        return natural(s) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.AMETHYST_BLOCK)
                || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.BONE_BLOCK) || s.is(Blocks.SCULK) || s.is(Blocks.SCULK_CATALYST)
                || s.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock;
    }

    /** The parts of a banana plant, whatever they are (the mod's blocks so named). */
    private static java.util.Set<Block> banana;

    static boolean banana(BlockState s) {
        if (banana == null) {
            java.util.Set<Block> all = new java.util.HashSet<>();
            for (var key : net.minecraft.core.registries.BuiltInRegistries.BLOCK.keySet()) {
                if (key.getNamespace().equals(com.marco.otherside.OtherSide.MODID) && key.getPath().startsWith("banana_")) {
                    all.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key));
                }
            }
            banana = all;
        }
        return banana.contains(s.getBlock());
    }

    /** All that grows on the ground or on what grows there, and is no part of the ground itself. */
    static boolean growth(BlockState s) {
        return plant(s) || woody(s) || banana(s) || s.is(BlockTags.LEAVES) || s.is(Blocks.BEE_NEST) || s.is(Blocks.COCOA) || s.is(Blocks.CACTUS)
                || s.is(Blocks.BAMBOO) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.POINTED_DRIPSTONE)
                || s.is(Blocks.BIG_DRIPLEAF) || s.is(Blocks.BIG_DRIPLEAF_STEM) || s.is(Blocks.SPORE_BLOSSOM) || s.is(BlockTags.CAVE_VINES)
                || s.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock && !s.is(BlockTags.WOOL_CARPETS)
                || s.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock;
    }

    private BlockState ground() {
        return (style == Style.DESERT ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    /** How far past a lot's edge the land is eased into it. */
    static final int BLEND = 5;

    /**
     * Eases the free land round a newly built lot (not other lots, the roads or the plaza) from the height at the lot's
     * edge back to its own, cutting or heaping soil, so no step is left at the lot's border.
     *
     * <p>1.95.0: the height at the edge is that of the lot's own ground ({@link #floorOf}). It was read from the world, and
     * where a chimney stood at the edge that was the chimney's top: earth was heaped up the house as high as its roof.
     * {@code mend} only takes such heaps away again (a village from before).
     */
    private void blendAround(ServerLevel level, Lot lot, Job job, boolean mend) {
        int[] floor = floorOf(level, lot, job);
        int x0 = lot.x0();
        int z0 = lot.z0();
        int x1 = x0 + lot.w() - 1;
        int z1 = z0 + lot.d() - 1;
        for (int x = x0 - BLEND; x <= x1 + BLEND; x++) {
            for (int z = z0 - BLEND; z <= z1 + BLEND; z++) {
                int dist = Math.max(Math.max(x0 - x, x - x1), Math.max(z0 - z, z - z1));
                if (dist <= 0 || Math.abs(x) <= 4 || Math.abs(z) <= 4 || x * x + z * z <= (VillagePlan.PLAZA + 2) * (VillagePlan.PLAZA + 2)
                        || inAnyLot(x, z) || walled && wallBuilt && VillageWall.covers(x, z)) {
                    continue;
                }
                int ex = Math.max(x0, Math.min(x1, x));
                int ez = Math.max(z0, Math.min(z1, z));
                int wx = center.getX() + x;
                int wz = center.getZ() + z;
                int edge = floor[ex - x0 + (ez - z0) * lot.w()];
                int nat = groundY(level, wx, wz);
                if (!level.getFluidState(new BlockPos(wx, nat, wz)).isEmpty()) {
                    continue;
                }
                double f = dist / (double) (BLEND + 1);
                f = f * f * (3.0D - 2.0D * f);
                int target = (int) Math.round(edge + (nat - edge) * f);
                if (mend) {
                    // the land as it was laid out; without that, only what stands far over the lot's ground is a heap
                    int land = grade != null ? (int) Math.round(gradeAt(grade, x, z)) : dist <= 3 ? Math.min(nat, edge + 4) : nat;
                    target = (int) Math.round(edge + (land - edge) * f);
                    if (nat <= target + 2) {
                        continue;
                    }
                }
                if (target < nat) {
                    cut(level, wx, nat, target, wz, false);
                } else if (target > nat) {
                    for (int y = nat; y <= target; y++) {
                        BlockPos p = new BlockPos(wx, y, wz);
                        BlockState st = level.getBlockState(p);
                        if (y == nat ? natural(st) : loose(st)) {
                            level.setBlock(p, y == target ? ground() : Blocks.DIRT.defaultBlockState(), 2 | 16);
                        }
                    }
                    clearPlants(level, new BlockPos(wx, target + 1, wz));
                }
            }
        }
    }

    /** The ground of a lot as it was just shaped, column by column (by the world's x and z from its corner). */
    private int[] floorOf(ServerLevel level, Lot lot, Job job) {
        Canvas canvas = job.canvas != null ? job.canvas : VillageBuilds.draw(lot, job.tier, style, seed);
        int w = lot.localW();
        int d = lot.localD();
        int[] out = new int[lot.w() * lot.d()];
        for (int lx = 0; lx < w; lx++) {
            for (int lz = 0; lz < d; lz++) {
                boolean stands = false;
                for (int y = -1; y <= Canvas.MAX_Y && !stands; y++) {
                    stands = canvas.has(lx, y, lz);
                }
                int x = lot.worldX(lx, lz);
                int z = lot.worldZ(lx, lz);
                int shaped = job.shape == null ? -1 : job.shape[lx + lz * w];
                out[x - lot.x0() + (z - lot.z0()) * lot.w()] = stands ? baseY[lot.id()] - 1
                        : shaped == KEEP ? groundY(level, center.getX() + x, center.getZ() + z) : baseY[lot.id()] + shaped;
            }
        }
        return out;
    }

    private static boolean holds(net.minecraft.world.Container box) {
        if (box instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity r && r.getLootTable() != null) {
            return false; // never opened
        }
        return !box.isEmpty();
    }

    /**
     * 1.95.0: puts a village from before right, once, a lot at a time: every building laid again as it is drawn now (its
     * rooms, its way up; what a player keeps in a chest stays), and the earth once heaped up against it taken away.
     * Returns whether there is more to do.
     */
    public boolean refit(ServerLevel level, int steps) {
        for (int n = 0; n < steps; ) {
            if (layout >= 2 || refitting >= lots.size()) {
                // then the wall, over the thin one of before
                if (walled && wallBuilt && !wallDone) {
                    if (wallAgain == null) {
                        wallAgain = new Job(2, 0, 1);
                        wallHeights = null;
                    }
                    wallDone = wallAgain.index >= VillageWall.COLUMNS;
                    wallStep(level, wallAgain);
                    n += 12;
                    continue;
                }
                layout = LAYOUT;
                refit = null;
                wallAgain = null;
                return false;
            }
            Lot lot = lots.get(refitting);
            boolean house = lot.kind() != Kind.PLAZA && lot.kind() != Kind.FARM && lot.kind() != Kind.PEN;
            if (built[lot.id()] == 0 || baseY[lot.id()] == Integer.MIN_VALUE || inHand(lot.id())) {
                refitting++;
                continue;
            }
            if (refit == null) {
                refit = new Job(0, lot.id(), built[lot.id()]);
                if (!house) {
                    refit.index = Integer.MAX_VALUE; // a field keeps its crops: only the heaps round it go
                }
            }
            if (house && refit.index < lot.w() * lot.d() * (HIGH - LOW + 1)) {
                lotStep(level, refit);
                n++;
                continue;
            }
            blendAround(level, lot, refit, true);
            refit = null;
            refitting++;
            n += 2000;
        }
        return true;
    }

    /**
     * 1.104.0: looks over {@code columns} of the village's ground for what the shaping of its land left in the air before this version
     * (ores, banana plants with no foot) and takes it away ({@link Hanging}); in the end it is marked as done, and kept so.
     */
    public void sweep(ServerLevel level, int columns) {
        int side = 2 * GR + 1;
        if (hanging == null) {
            hanging = new Hanging(level, this, false);
        }
        for (int n = 0; n < columns && sweeping < side * side; n++, sweeping++) {
            int x = center.getX() - GR + sweeping % side, z = center.getZ() - GR + sweeping / side;
            if (swept < 1) {
                hanging.column(x, z);
            }
            // 1.106.0: fences that still reach for earth long dug away
            if (level.hasChunk(x >> 4, z >> 4)) {
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y > top - 20 && y > level.getMinBuildHeight(); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.StairBlock)) {
                        rejoin(level, p);
                    }
                }
            }
        }
        if (sweeping >= side * side) {
            if (hanging.taken > 0) {
                com.marco.otherside.OtherSide.LOGGER.info("Hearthlands: {} blocks that hung over {} taken away", hanging.taken, name);
            }
            swept = SWEEP;
            sweeping = 0;
            hanging = null;
        }
    }

    private static void clearPlants(ServerLevel level, BlockPos p) {
        for (int dy = 0; dy <= 1; dy++) {
            BlockState st = level.getBlockState(p.above(dy));
            if (plant(st)) {
                clear(level, p.above(dy));
            } else {
                return;
            }
        }
    }

    /**
     * Cuts a column of the land down from {@code nat} to {@code target}, with all that is in it and on it: what grows there goes
     * whole, root and crown (half felled, or on ground dug from under it, it hung in the air), and so does what it leaves without a
     * hold. What somebody built stays. {@code wild}: nobody has been here yet ({@link #wild}).
     */
    private void cut(ServerLevel level, int wx, int nat, int target, int wz, boolean wild) {
        for (int y = nat + 1; y <= nat + 3; y++) {
            BlockPos p = new BlockPos(wx, y, wz);
            if (woody(level.getBlockState(p))) {
                fellTree(level, p);
                break;
            }
        }
        List<BlockPos> gone = new ArrayList<>();
        int top = nat;
        while (top < nat + 24 && growth(level.getBlockState(new BlockPos(wx, top + 1, wz))) && !level.getBlockState(new BlockPos(wx, top + 1, wz)).is(BlockTags.LEAVES)) {
            top++; // (cactus, cane, bamboo, both halves of the tall flowers)
        }
        for (int y = top; y > target; y--) {
            BlockPos p = new BlockPos(wx, y, wz);
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                continue;
            }
            if (wild ? wild(st) || !st.getFluidState().isEmpty() : natural(st)) {
                clear(level, p);
                gone.add(p);
            } else if (growth(st) && !st.is(BlockTags.LEAVES)) {
                clear(level, p);
                gone.add(p);
            }
        }
        BlockPos floor = new BlockPos(wx, target, wz);
        BlockState under = level.getBlockState(floor);
        if (wild ? wild(under) || loose(under) : natural(under)) {
            level.setBlock(floor, ground(), 2 | 16); // (a cave that came open is roofed over)
            if (wild && loose(level.getBlockState(floor.below()))) {
                level.setBlock(floor.below(), Blocks.DIRT.defaultBlockState(), 2 | 16);
            }
        }
        if (wild) {
            for (BlockPos p : gone) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    drain(level, p.relative(d)); // (a pond or a spring whose bank this was)
                }
            }
        }
        prune(level, gone);
    }

    /**
     * Empties the water (or lava) at {@code at} with all that is joined to it, above the level of the sea; a great lake is left as it
     * is. Returns where it was.
     */
    static java.util.Set<BlockPos> drain(ServerLevel level, BlockPos at) {
        if (!fluid(level, at)) {
            return java.util.Set.of();
        }
        java.util.Set<BlockPos> body = body(level, at);
        if (body.size() > LAKE) {
            return java.util.Set.of();
        }
        body.forEach(p -> clear(level, p));
        prune(level, body);
        return body;
    }

    private static final int LAKE = 6000;

    /** The water joined to {@code at}, above the sea's (more than {@link #LAKE}: not all of it). */
    private static java.util.Set<BlockPos> body(ServerLevel level, BlockPos at) {
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> body = new java.util.LinkedHashSet<>();
        open.add(at);
        body.add(at);
        while (!open.isEmpty() && body.size() <= LAKE) {
            BlockPos p = open.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (!body.contains(q) && level.hasChunk(q.getX() >> 4, q.getZ() >> 4) && fluid(level, q)) {
                    body.add(q);
                    open.add(q);
                }
            }
        }
        return body;
    }

    /** Water or lava above the level of the sea, with the plants that live in it (not what somebody filled with it). */
    private static boolean fluid(ServerLevel level, BlockPos p) {
        if (p.getY() < level.getChunkSource().getGenerator().getSeaLevel()) {
            return false;
        }
        BlockState s = level.getBlockState(p);
        return !s.getFluidState().isEmpty() && (s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock || s.canBeReplaced()
                || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS));
    }

    /**
     * 1.104.0: takes away a pond left standing in the air where its hill was cut from round it: still water with nothing beside it,
     * which no water somebody poured can be (it would run). The earth left under it is brought down to the village's ground, and the
     * roads, which bridged it, are laid again. Returns how many blocks of water there were. {@code known}: water looked at before.
     */
    int dryOut(ServerLevel level, BlockPos at, it.unimi.dsi.fastutil.longs.LongSet known) {
        if (known.contains(at.asLong()) || !fluid(level, at)) {
            return 0;
        }
        java.util.Set<BlockPos> body = body(level, at);
        body.forEach(p -> known.add(p.asLong()));
        int bare = 0;
        int top = Integer.MIN_VALUE;
        for (BlockPos p : body) {
            top = Math.max(top, p.getY());
            if (level.getFluidState(p).isSource()) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(p.relative(d)).isAir()) {
                        bare++;
                        break;
                    }
                }
            }
        }
        if (body.size() > LAKE || bare < 6 || body.stream().anyMatch(p -> inAnyLot(p.getX() - center.getX(), p.getZ() - center.getZ()))) {
            return 0; // (the water of a lot is the village's own)
        }
        java.util.Set<Long> columns = new java.util.HashSet<>();
        for (BlockPos p : drain(level, at)) {
            columns.add(BlockPos.asLong(p.getX() - center.getX(), 0, p.getZ() - center.getZ()));
        }
        boolean road = false;
        float[] weight = grade == null ? null : gradeWeights();
        for (long c : java.util.List.copyOf(columns)) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int x = BlockPos.getX(c) + dx;
                    int z = BlockPos.getZ(c) + dz;
                    BlockPos p = new BlockPos(center.getX() + x, top, center.getZ() + z);
                    if (Math.min(Math.abs(x), Math.abs(z)) <= 3 && (level.getBlockState(p).is(style.floor) || level.getBlockState(p).is(style.fence))) {
                        clear(level, p);
                        if (level.getBlockState(p.above()).is(style.fence)) {
                            clear(level, p.above());
                        }
                        columns.add(BlockPos.asLong(x, 0, z));
                        road = true;
                    }
                }
            }
        }
        for (long c : columns) {
            int x = BlockPos.getX(c);
            int z = BlockPos.getZ(c);
            if (weight != null && Math.abs(x) <= GR && Math.abs(z) <= GR && weight[x + GR + (z + GR) * (2 * GR + 1)] > 0.0F && !inAnyLot(x, z)) {
                gradeColumn(level, x, z, weight[x + GR + (z + GR) * (2 * GR + 1)], false);
            }
        }
        if (road) {
            roadTier = 0;
            roadLength = 0;
        }
        return body.size();
    }

    /** Grass, ferns, flowers, bushes, saplings, mushrooms and the like (water plants excepted). */
    public static boolean plant(BlockState st) {
        return !st.isAir() && st.getFluidState().isEmpty()
                && (st.canBeReplaced() || st.getBlock() instanceof net.minecraft.world.level.block.BushBlock || st.is(BlockTags.FLOWERS)
                || st.is(Blocks.SUGAR_CANE) || st.is(Blocks.SWEET_BERRY_BUSH));
    }

    private boolean inAnyLot(int x, int z) {
        for (Lot l : lots) {
            if (x >= l.x0() && x < l.x0() + l.w() && z >= l.z0() && z < l.z0() + l.d()) {
                return true;
            }
        }
        return false;
    }

    private void finishLot(ServerLevel level, Lot lot, Job job) {
        int before = built[lot.id()];
        built[lot.id()] = job.tier;
        if (before == 0) {
            blendAround(level, lot, job, false);
        }
        if (lot.kind() == Kind.PEN && before == 0) {
            // the pen is stocked when it is first fenced
            BlockPos at = lotCenter(lot);
            for (int k = 0; k < 4; k++) {
                var type = k % 2 == 0 ? net.minecraft.world.entity.EntityType.COW : net.minecraft.world.entity.EntityType.SHEEP;
                var animal = type.create(level);
                if (animal != null) {
                    animal.moveTo(at.getX() + 0.5D + (k - 1.5D), at.getY() + 0.1D, at.getZ() + 0.5D, k * 90.0F, 0.0F);
                    animal.setPersistenceRequired();
                    level.addFreshEntity(animal);
                }
            }
        }
        jobs.remove(job);
    }

    /** The floor of a lot: the height of the ground at its front (so its door meets the road), kept near the plaza's. */
    private int baseOf(ServerLevel level, Lot lot) {
        if (lot.kind() == Kind.PLAZA) {
            return center.getY();
        }
        int w = lot.localW();
        int[] hs = new int[5];
        for (int i = 0; i < 5; i++) {
            int lx = Math.max(0, Math.min(w - 1, w / 2 + (i - 2) * 2));
            int lz = i % 2;
            hs[i] = groundY(level, center.getX() + lot.worldX(lx, lz), center.getZ() + lot.worldZ(lx, lz)) + 1;
        }
        java.util.Arrays.sort(hs);
        return Math.max(center.getY() - 12, Math.min(center.getY() + 12, hs[2]));
    }

    // ------------------------------------------------------------------ the lie of the land

    /** The grade's grid: a sample every {@code GSTEP} blocks, {@code GR} blocks out each way. */
    public static final int GSTEP = 4;
    public static final int GR = VillagePlan.REACH + 12;
    public static final int GN = 2 * GR / GSTEP + 1;
    /** How far past the village's works the shaped land eases back into the wild. */
    static final int BAND = 10;

    /**
     * 1.88.0: the land a village is laid on, from the ground round {@code (cx, cz)}: its heights smoothed over some thirty
     * blocks (so no lot is a square cut in a hill or a step above its road), the plaza flat and the ground round it
     * easing into it.
     */
    public static int[] sampleGrade(ServerLevel level, int cx, int cz) {
        double[] h = new double[GN * GN];
        for (int i = 0; i < GN; i++) {
            for (int j = 0; j < GN; j++) {
                // the generator's own height (the land as it is laid out, before trees): the chunks round a village
                // just founded are mostly not made yet, and a heightmap there reads the bottom of the world
                h[i + j * GN] = level.getChunkSource().getGenerator().getBaseHeight(cx + (i - GN / 2) * GSTEP, cz + (j - GN / 2) * GSTEP,
                        Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()) - 1;
            }
        }
        return gradeOf(h);
    }

    /** The grade from the ground's heights on its grid ({@code GN x GN}, a sample every {@code GSTEP} blocks). */
    public static int[] gradeOf(double[] h) {
        for (int pass = 0; pass < 6; pass++) {
            double[] out = new double[GN * GN];
            for (int i = 0; i < GN; i++) {
                for (int j = 0; j < GN; j++) {
                    double sum = 0.0D;
                    int n = 0;
                    for (int a = -2; a <= 2; a++) {
                        for (int b = -2; b <= 2; b++) {
                            int x = i + a;
                            int z = j + b;
                            if (x >= 0 && z >= 0 && x < GN && z < GN) {
                                sum += h[x + z * GN];
                                n++;
                            }
                        }
                    }
                    out[i + j * GN] = sum / n;
                }
            }
            h = out;
        }
        double mid = h[GN / 2 + GN / 2 * GN];
        int[] g = new int[GN * GN];
        for (int i = 0; i < GN; i++) {
            for (int j = 0; j < GN; j++) {
                double r = Math.hypot((i - GN / 2) * GSTEP, (j - GN / 2) * GSTEP);
                double f = Math.max(0.0D, Math.min(1.0D, (r - VillagePlan.PLAZA - 4) / 28.0D));
                f = f * f * (3.0D - 2.0D * f);
                g[i + j * GN] = (int) Math.round((mid + (h[i + j * GN] - mid) * f) * 8.0D);
            }
        }
        return g;
    }

    /** The height the land is graded to at {@code (x, z)} (relative), or NaN without a grade. */
    public double gradeHere(int x, int z) {
        return grade == null ? Double.NaN : gradeAt(grade, x, z);
    }

    /** The graded height at {@code (x, z)} relative to a grade's centre (eighths of a block in the grid, bilinear). */
    public static double gradeAt(int[] grade, int x, int z) {
        double gx = Math.max(0.0D, Math.min(GN - 1.001D, (x + GR) / (double) GSTEP));
        double gz = Math.max(0.0D, Math.min(GN - 1.001D, (z + GR) / (double) GSTEP));
        int i = (int) gx;
        int j = (int) gz;
        double fx = gx - i;
        double fz = gz - j;
        double a = grade[i + j * GN] * (1 - fx) + grade[i + 1 + j * GN] * fx;
        double b = grade[i + (j + 1) * GN] * (1 - fx) + grade[i + 1 + (j + 1) * GN] * fx;
        return (a * (1 - fz) + b * fz) / 8.0D;
    }

    /**
     * Shapes one column of the land to the grade: in full where the village builds (and its margins), easing back to
     * the wild over {@link #BAND} blocks beyond; cut or heaped soil, grass on top. Water is left alone.
     */
    private boolean gradeStep(ServerLevel level, Job job) {
        int side = 2 * GR + 1;
        // 1.104.0: then a second look at it all, for whatever of the wild the cutting left without a hold
        if (job.index >= side * side * (ready ? 1 : 2) || grade == null) {
            graded = true;
            jobs.remove(job);
            return false;
        }
        if (job.index >= side * side) {
            if (job.hanging == null) {
                job.hanging = new Hanging(level, this, true);
            }
            int at = job.index++ - side * side;
            return job.hanging.column(center.getX() - GR + at % side, center.getZ() - GR + at / side) > 0;
        }
        if (job.weight == null) {
            job.weight = gradeWeights();
        }
        int i = job.index++;
        float w = job.weight[i];
        if (w <= 0.0F) {
            return false;
        }
        return gradeColumn(level, -GR + i % side, -GR + i / side, w, true);
    }

    private boolean gradeColumn(ServerLevel level, int lx, int lz, float w, boolean wild) {
        int wx = center.getX() + lx;
        int wz = center.getZ() + lz;
        int nat = groundY(level, wx, wz);
        BlockPos top0 = new BlockPos(wx, nat, wz);
        if (!level.getFluidState(top0).isEmpty()) {
            // 1.104.0: a pond up on a hill goes with the hill (it was left standing in the air, a block of water); the sea and the
            // rivers stay
            if (!wild || Math.round(nat + (gradeAt(grade, lx, lz) - nat) * w) >= nat || drain(level, top0).isEmpty()) {
                return false;
            }
            nat = groundY(level, wx, wz);
            if (!level.getFluidState(new BlockPos(wx, nat, wz)).isEmpty()) {
                return false;
            }
        }
        int target = (int) Math.round(nat + (gradeAt(grade, lx, lz) - nat) * w);
        target = Math.max(nat - 12, Math.min(nat + 12, target)); // never a pit or a tower, whatever the grade says
        if (target == nat) {
            return false;
        }
        if (target < nat) {
            cut(level, wx, nat, target, wz, wild);
        } else {
            for (int y = nat; y <= target; y++) {
                BlockPos p = new BlockPos(wx, y, wz);
                BlockState st = level.getBlockState(p);
                if (y == nat ? natural(st) : loose(st)) {
                    level.setBlock(p, y == target ? ground() : Blocks.DIRT.defaultBlockState(), 2 | 16);
                }
            }
            clearPlants(level, new BlockPos(wx, target + 1, wz));
        }
        return true;
    }

    /** How fully each column is shaped: 1 where the village builds, easing to 0 over {@link #BAND} blocks. */
    private float[] gradeWeights() {
        int side = 2 * GR + 1;
        int[] dist = new int[side * side];
        for (int i = 0; i < dist.length; i++) {
            dist[i] = builtOn(-GR + i % side, -GR + i / side) ? 0 : 999;
        }
        // chessboard distance, two passes
        for (int z = 0; z < side; z++) {
            for (int x = 0; x < side; x++) {
                int k = x + z * side;
                if (x > 0) dist[k] = Math.min(dist[k], dist[k - 1] + 1);
                if (z > 0) dist[k] = Math.min(dist[k], dist[k - side] + 1);
                if (x > 0 && z > 0) dist[k] = Math.min(dist[k], dist[k - side - 1] + 1);
                if (x < side - 1 && z > 0) dist[k] = Math.min(dist[k], dist[k - side + 1] + 1);
            }
        }
        for (int z = side - 1; z >= 0; z--) {
            for (int x = side - 1; x >= 0; x--) {
                int k = x + z * side;
                if (x < side - 1) dist[k] = Math.min(dist[k], dist[k + 1] + 1);
                if (z < side - 1) dist[k] = Math.min(dist[k], dist[k + side] + 1);
                if (x < side - 1 && z < side - 1) dist[k] = Math.min(dist[k], dist[k + side + 1] + 1);
                if (x > 0 && z < side - 1) dist[k] = Math.min(dist[k], dist[k + side - 1] + 1);
            }
        }
        float[] w = new float[side * side];
        for (int k = 0; k < w.length; k++) {
            float f = Math.max(0.0F, 1.0F - dist[k] / (float) (BAND + 1));
            w[k] = f * f * (3.0F - 2.0F * f);
        }
        return w;
    }

    // ------------------------------------------------------------------ felling the wild trees

    /** How far out the trees are felled: the wall and a little beyond. */
    static final int CLEAR = VillagePlan.REACH + 3;

    /** Fells the trees of one column of the village's ground (logs, leaves, vines, nests), from the ground up. */
    private boolean clearStep(ServerLevel level, Job job) {
        int side = 2 * CLEAR + 1;
        if (job.index >= side * side) {
            cleared = true;
            jobs.remove(job);
            return false;
        }
        int i = job.index++;
        int lx = -CLEAR + i % side;
        int lz = -CLEAR + i / side;
        if (!builtOn(lx, lz)) {
            // 1.87.0: only what the village stands on is felled (a whole square read as a square scar in the woods)
            return false;
        }
        int x = center.getX() + lx;
        int z = center.getZ() + lz;
        int ground = groundY(level, x, z);
        boolean felled = false;
        for (int y = ground + 1; y <= ground + 3; y++) {
            if (woody(level.getBlockState(new BlockPos(x, y, z)))) {
                felled = fellTree(level, new BlockPos(x, y, z));
                break;
            }
        }
        List<BlockPos> gone = new ArrayList<>();
        for (int y = ground + 1; y <= ground + 44; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState st = level.getBlockState(p);
            if (woody(st)) {
                felled = fellTree(level, p); // (a bough over it: cut off by itself, it left a bare trunk standing beside)
            } else if (growth(st) && !plant(st) || st.is(Blocks.VINE)) {
                clear(level, p);
                gone.add(p);
                felled = true;
            }
        }
        prune(level, gone);
        return felled;
    }

    /** What stands of itself in a tree: its wood, the stems and caps of great mushrooms, a banana plant's stem. */
    private static boolean woody(BlockState st) {
        return st.is(BlockTags.LOGS) || st.is(com.marco.otherside.flora.Flora.BANANA_STEM.get()) || st.is(Blocks.MUSHROOM_STEM) || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK);
    }

    private static boolean wildLeaf(BlockState st) {
        return st.is(BlockTags.LEAVES) && !(st.hasProperty(BlockStateProperties.PERSISTENT) && st.getValue(BlockStateProperties.PERSISTENT));
    }

    /** The wood joined to a block of it (corners too), as far as a tree reaches from there. */
    private static java.util.Set<BlockPos> joined(ServerLevel level, BlockPos start) {
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> wood = new java.util.LinkedHashSet<>();
        open.add(start);
        wood.add(start);
        while (!open.isEmpty() && wood.size() < 4000) {
            BlockPos p = open.poll();
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (Math.abs(q.getX() - start.getX()) <= 16 && Math.abs(q.getZ() - start.getZ()) <= 16 && Math.abs(q.getY() - start.getY()) <= 44
                        && !wood.contains(q) && woody(level.getBlockState(q))) {
                    BlockPos n = q.immutable();
                    wood.add(n);
                    open.add(n);
                }
            }
        }
        return wood;
    }

    /**
     * 1.88.0: fells a whole wild tree from a log of its trunk. 1.93.0: all the wood joined to it, and then what that leaves
     * hanging ({@link #prune}); the trees whose crowns only touch it stand.
     */
    public static boolean fellTree(ServerLevel level, BlockPos start) {
        java.util.Set<BlockPos> wood = joined(level, start);
        wood.forEach(p -> clear(level, p));
        prune(level, wood);
        return true;
    }

    /**
     * 1.93.0: takes away what hangs in the air once {@code gone} is: boughs joined to no trunk, leaves with no wood behind
     * them, and the vines, nests, cocoa and snow that were on them.
     */
    static void prune(ServerLevel level, java.util.Collection<BlockPos> gone) {
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>(gone);
        java.util.Set<BlockPos> stands = new java.util.HashSet<>();
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                BlockState st = level.getBlockState(q);
                if (st.isAir()) {
                    continue;
                }
                if (woody(st)) {
                    if (stands.contains(q)) {
                        continue;
                    }
                    java.util.Set<BlockPos> bough = new java.util.HashSet<>();
                    if (stands(level, q.immutable(), stands, bough)) {
                        stands.addAll(bough);
                    } else {
                        bough.forEach(b -> clear(level, b));
                        open.addAll(bough);
                    }
                    continue;
                }
                if (q.distManhattan(p) != 1) {
                    continue;
                }
                boolean falls = wildLeaf(st) ? !held(level, q, st)
                        : st.is(Blocks.SNOW) ? q.getY() > p.getY()
                        : st.is(Blocks.BEE_NEST) && java.util.Arrays.stream(net.minecraft.core.Direction.values()).noneMatch(d -> woody(level.getBlockState(q.relative(d))))
                        || growth(st) && !st.is(BlockTags.LEAVES) && !st.canSurvive(level, q);
                if (falls) {
                    clear(level, q);
                    open.add(q.immutable());
                }
            }
        }
    }

    /**
     * Whether the wood joined to {@code start} stands on something; {@code seen}: what of it was looked at (all of it when it
     * does not). The lowest first, so that it goes down the trunk to the ground and looks no further.
     */
    private static boolean stands(ServerLevel level, BlockPos start, java.util.Set<BlockPos> known, java.util.Set<BlockPos> seen) {
        java.util.PriorityQueue<BlockPos> open = new java.util.PriorityQueue<>(java.util.Comparator.comparingInt(BlockPos::getY));
        open.add(start);
        seen.add(start);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            if (seen.size() > 1500 || known.contains(p) || onSomething(level, p)) {
                return true;
            }
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (!seen.contains(q) && woody(level.getBlockState(q))) {
                    BlockPos n = q.immutable();
                    seen.add(n);
                    open.add(n);
                }
            }
        }
        return false;
    }

    /** Whether a piece of wood rests on, or is built against, something that is no part of a tree. */
    private static boolean onSomething(ServerLevel level, BlockPos wood) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            BlockState st = level.getBlockState(wood.relative(d));
            if (!st.isAir() && !st.canBeReplaced() && !growth(st)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a leaf is still joined to wood: each has beside it one that is a step nearer to it (or the wood itself). */
    private static boolean held(ServerLevel level, BlockPos at, BlockState leaf) {
        int far = leaf.hasProperty(BlockStateProperties.DISTANCE) ? leaf.getValue(BlockStateProperties.DISTANCE) : 7;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            BlockState st = level.getBlockState(at.relative(d));
            if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) && st.hasProperty(BlockStateProperties.DISTANCE) && st.getValue(BlockStateProperties.DISTANCE) < far) {
                return true;
            }
        }
        return false;
    }

    /** Whether the village will put anything at {@code (x, z)} (relative): its plaza, roads, lots or wall, and a margin. */
    private boolean builtOn(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (x * x + z * z <= (VillagePlan.PLAZA + 3) * (VillagePlan.PLAZA + 3) || ax <= 5 && az <= VillagePlan.REACH || az <= 5 && ax <= VillagePlan.REACH) {
            return true;
        }
        if (walled && Math.abs(Math.max(ax, az) - VillagePlan.WALL) <= 5) {
            return true;
        }
        for (Lot l : lots) {
            if (x >= l.x0() - 3 && x < l.x0() + l.w() + 3 && z >= l.z0() - 3 && z < l.z0() + l.d() + 3) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ the roads and their lamps

    private int roadLen() {
        return VillagePlan.roadLength(level());
    }

    private boolean roadStep(ServerLevel level, Job job) {
        int len = roadLen();
        int run = len - VillagePlan.ROAD_START + 1;
        int columns = 4 * run * 7;
        int perArm = VillagePlan.LAMPS.length * 2;
        if (job.index >= columns + 4 * perArm) {
            roadTier = job.tier;
            roadLength = len;
            jobs.remove(job);
            return false;
        }
        int i = job.index++;
        if (i < columns) {
            int arm = i / (run * 7);
            int rem = i % (run * 7);
            int along = VillagePlan.ROAD_START + rem / 7;
            int across = rem % 7 - 3;
            if (walled && along >= VillageWall.INNER && along <= VillageWall.OUTER && wallBuilt) {
                return false; // the gateway is the wall's
            }
            return pave(level, VillagePlan.ARMS[arm], along, across, job.tier);
        }
        int k = i - columns;
        int arm = k / perArm;
        int lamp = k % perArm;
        int along = VillagePlan.LAMPS[lamp / 2];
        int side = lamp % 2 == 0 ? 1 : -1;
        if (along > len) {
            return false;
        }
        Direction dir = VillagePlan.ARMS[arm];
        Direction perp = dir.getClockWise();
        int x = center.getX() + dir.getStepX() * along + perp.getStepX() * 3 * side;
        int z = center.getZ() + dir.getStepZ() * along + perp.getStepZ() * 3 * side;
        int y = groundY(level, x, z);
        // clear the old lamp (and anything grown there), then put up the new one, its arm over the road
        Direction inward = side > 0 ? perp.getOpposite() : perp;
        for (int[] o : new int[][]{{0, 0}, {inward.getStepX(), inward.getStepZ()}, {dir.getStepX(), dir.getStepZ()}, {-dir.getStepX(), -dir.getStepZ()}}) {
            for (int dy = 1; dy <= 7; dy++) {
                BlockPos p = new BlockPos(x + o[0], y + dy, z + o[1]);
                if (lampPart(level.getBlockState(p))) {
                    clear(level, p);
                }
            }
        }
        VillageBuilds.lamp((px, py, pz, state) -> place(level, new BlockPos(px, py, pz), state), x, y, z, job.tier, inward, style);
        return true;
    }

    private boolean pave(ServerLevel level, Direction arm, int along, int across, int jobTier) {
        Direction perp = arm.getClockWise();
        int x = center.getX() + arm.getStepX() * along + perp.getStepX() * across;
        int z = center.getZ() + arm.getStepZ() * along + perp.getStepZ() * across;
        int y = groundY(level, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState now = level.getBlockState(pos);
        int a = Math.abs(across);
        int h = hash(x, 0, z);
        BlockState want = null;
        if (!now.getFluidState().isEmpty()) {
            // a plank bridge over water
            want = a <= 2 ? style.floor.defaultBlockState() : a == 3 ? style.fence.defaultBlockState() : null;
            if (a == 3) {
                place(level, pos.above(), style.fence.defaultBlockState());
                return true;
            }
        } else {
            switch (jobTier) {
                case 1 -> want = a <= 1 ? (h < 20 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState()
                        : a == 2 && h < 55 ? Blocks.DIRT_PATH.defaultBlockState() : null;
                case 2 -> want = a <= 1 ? (h < 22 ? Blocks.MOSSY_COBBLESTONE : h < 38 ? Blocks.STONE : Blocks.COBBLESTONE).defaultBlockState()
                        : a == 2 ? Blocks.DIRT_PATH.defaultBlockState() : h < 30 ? Blocks.DIRT_PATH.defaultBlockState() : null;
                default -> want = a <= 1 ? (h < 14 ? Blocks.CRACKED_STONE_BRICKS : h < 30 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState()
                        : a == 2 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState();
            }
        }
        // the road is clear of plants, logs and leaves above it
        List<BlockPos> gone = new ArrayList<>();
        for (int dy = 1; dy <= 5; dy++) {
            BlockPos p = pos.above(dy);
            BlockState up = level.getBlockState(p);
            if (!up.isAir() && growth(up)) {
                clear(level, p);
                gone.add(p);
            }
        }
        prune(level, gone);
        if (want == null || now == want) {
            return false;
        }
        place(level, pos, want);
        return true;
    }

    // ------------------------------------------------------------------ the wall

    /** The lie of the wall ({@link VillageWall#heights}), taken once, when it is begun: afterwards the wall itself would be in the way. */
    private int[] wallHeights;
    private VillageWall wall;

    /** The whole wall at once (for the demo). */
    public void raiseWall(ServerLevel level) {
        Job job = new Job(2, 0, 1);
        while (!wallBuilt) {
            wallStep(level, job);
        }
    }

    private boolean wallStep(ServerLevel level, Job job) {
        if (job.index >= VillageWall.COLUMNS) {
            wallBuilt = true;
            jobs.remove(job);
            return false;
        }
        if (wallHeights == null) {
            wallHeights = VillageWall.heights((x, z) -> groundY(level, center.getX() + x, center.getZ() + z), center.getY());
            wall = null;
            gates.clear();
        }
        if (wall == null) {
            wall = new VillageWall(style, seed, wallHeights);
        }
        int[] at = VillageWall.at(job.index++);
        int x = center.getX() + VillageWall.dx(at[0], at[1], at[2]);
        int z = center.getZ() + VillageWall.dz(at[0], at[1], at[2]);
        VillageWall.Column column = wall.column(at[0], at[1], at[2], groundY(level, x, z));
        if (column.blocks.isEmpty()) {
            return false;
        }
        if (column.foundation != Integer.MAX_VALUE) {
            BlockState stone = column.blocks.get(column.foundation);
            for (int y = column.foundation - 1; y > column.foundation - 14; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (!loose(level.getBlockState(p))) {
                    break;
                }
                place(level, p, stone);
            }
        }
        column.blocks.forEach((y, state) -> {
            BlockPos p = new BlockPos(x, y, z);
            if (state.isAir() && level.getBlockState(p).isAir()) {
                return;
            }
            if (y == column.gate) {
                state = state.setValue(BlockStateProperties.OPEN, gatesOpen);
                gates.add(p.asLong());
            }
            place(level, p, state);
        });
        return true;
    }

    /** Opens the gates in the day and shuts them at night (only those in loaded ground). */
    public void gates(ServerLevel level, boolean night) {
        boolean open = !night;
        if (open == gatesOpen) {
            return;
        }
        gatesOpen = open;
        for (long l : gates) {
            BlockPos p = BlockPos.of(l);
            if (level.isLoaded(p)) {
                BlockState state = level.getBlockState(p);
                if (state.hasProperty(BlockStateProperties.OPEN) && state.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock) {
                    level.setBlock(p, state.setValue(BlockStateProperties.OPEN, open), 2);
                }
            }
        }
    }

    /** Rows of the demo's gallery ({@link #gallery}): the kind and the seed of each. */
    public static final List<Map.Entry<VillagePlan.Kind, Long>> GALLERY = galleryRows();

    private static List<Map.Entry<VillagePlan.Kind, Long>> galleryRows() {
        List<Map.Entry<VillagePlan.Kind, Long>> rows = new ArrayList<>();
        for (VillagePlan.Kind kind : VillagePlan.Kind.values()) {
            if (kind == VillagePlan.Kind.PLAZA) {
                continue;
            }
            for (long seed : kind == VillagePlan.Kind.HOUSE ? new long[]{3L, 8L, 21L} : new long[]{5L}) {
                rows.add(Map.entry(kind, seed));
            }
        }
        return rows;
    }

    /**
     * For the demo: every kind of building at every tier, side by side on a grass floor at {@code origin} (a row a kind,
     * the tiers from west to east, fronts to the north, rows {@code 40} blocks apart).
     */
    public static void gallery(ServerLevel level, BlockPos origin, Style style) {
        List<Lot> lots = VillagePlan.lots(1234L);
        for (int row = 0; row < GALLERY.size(); row++) {
            VillagePlan.Kind kind = GALLERY.get(row).getKey();
            long seed = GALLERY.get(row).getValue();
            Lot real = lots.stream().filter(l -> l.kind() == kind).findFirst().orElseThrow();
            Lot lot = new Lot(real.id(), kind, 0, 0, real.localW(), real.localD(), Direction.NORTH, real.unlock(), real.lag());
            for (int tier = 1; tier <= kind.maxTier; tier++) {
                BlockPos at = origin.offset((tier - 1) * 26, 0, row * 40);
                for (int x = -3; x < lot.w() + 3; x++) {
                    for (int z = -3; z < lot.d() + 3; z++) {
                        level.setBlock(at.offset(x, -2, z), Blocks.DIRT.defaultBlockState(), 2 | 16);
                        level.setBlock(at.offset(x, -1, z), (x < 0 || z < 0 || x >= lot.w() || z >= lot.d() ? Blocks.GRASS_BLOCK : style.base).defaultBlockState(), 2 | 16);
                    }
                }
                Canvas c = VillageBuilds.draw(lot, tier, style, seed);
                for (var e : c.blocks().entrySet()) {
                    long k = e.getKey();
                    int x = (int) (k >> 20 & 0x3FF);
                    int y = (int) (k >> 10 & 0x3FF) - 64;
                    int z = (int) (k & 0x3FF);
                    place(level, at.offset(x, y, z), e.getValue());
                    stock(level, at.offset(x, y, z), kind, e.getValue());
                }
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Sets a block quietly (no neighbour updates, so water and sand stay put), keeping fences and walls joined up. */
    static void place(ServerLevel level, BlockPos pos, BlockState state) {
        if (VillageBuilds.shaped(state)) {
            state = Block.updateFromNeighbourShapes(state, level, pos);
        }
        level.setBlock(pos, state, 2 | 16);
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            BlockState ns = level.getBlockState(n);
            if (VillageBuilds.shaped(ns)) {
                BlockState shaped = Block.updateFromNeighbourShapes(ns, level, n);
                if (shaped != ns) {
                    level.setBlock(n, shaped, 2 | 16);
                }
            }
        }
    }

    /** 1.106.0: takes a block away as quietly, and lets go of it the fences and walls that were joined to it. */
    static boolean clear(ServerLevel level, BlockPos pos) {
        boolean gone = level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        for (Direction d : Direction.values()) {
            rejoin(level, pos.relative(d));
        }
        return gone;
    }

    /** A fence, a wall or bars with the arms its neighbours ask for. */
    private static boolean rejoin(ServerLevel level, BlockPos pos) {
        BlockState now = level.getBlockState(pos);
        if (!VillageBuilds.shaped(now)) {
            return false;
        }
        BlockState shaped = Block.updateFromNeighbourShapes(now, level, pos);
        return shaped != now && !shaped.isAir() && level.setBlock(pos, shaped, 2 | 16);
    }

    /** Whether a block gives way to a foundation (air, water, plants, flowers too, leaves, snow). */
    static boolean loose(BlockState state) {
        return state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES) || plant(state);
    }

    static boolean lampPart(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.LANTERN || b == Blocks.CHAIN || b instanceof net.minecraft.world.level.block.FenceBlock
                || b instanceof net.minecraft.world.level.block.WallBlock || state.canBeReplaced();
    }

    /** The top of the ground at a column: past plants, leaves, logs, snow and lamp posts. Water counts as ground. */
    public static int groundY(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        int stop = Math.max(level.getMinBuildHeight(), y - 44);
        while (y > stop) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (!s.getFluidState().isEmpty()) {
                return y;
            }
            // (1.104.0: all that grows; the stem of a banana plant was taken for a hill, and a road laid over its top)
            if (s.isAir() || growth(s) || lampPart(s)) {
                y--;
                continue;
            }
            return y;
        }
        return y;
    }

    private int hash(int x, int y, int z) {
        long h = seed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L);
        h ^= h >>> 31;
        h *= 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return (int) Math.floorMod(h, 100L);
    }

    // ------------------------------------------------------------------ saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("id", id);
        tag.putString("name", name);
        tag.putLong("center", center.asLong());
        tag.putLong("seed", seed);
        tag.putString("style", style.name());
        tag.putBoolean("walled", walled);
        tag.putDouble("growth", growth);
        tag.putLong("last", lastTick);
        tag.putInt("wealth", wealth);
        tag.putInt("spawned", spawned);
        tag.putInt("guards", guardsSpawned);
        tag.putIntArray("built", built);
        tag.putIntArray("base", baseY);
        tag.putInt("roadTier", roadTier);
        tag.putInt("roadLength", roadLength);
        tag.putBoolean("wallBuilt", wallBuilt);
        if (wallHeights != null) {
            tag.putIntArray("wallHeights", wallHeights);
        }
        tag.putBoolean("stocked", stocked);
        tag.putInt("layout", layout);
        tag.putInt("swept", swept);
        tag.putBoolean("cleared", cleared);
        tag.putBoolean("ready", ready);
        tag.putBoolean("graded", graded);
        if (grade != null) {
            tag.putIntArray("grade", grade);
        }
        ListTag seen = new ListTag();
        builders.forEach((u, t) -> {
            CompoundTag b = new CompoundTag();
            b.putUUID("id", u);
            b.putLong("seen", t);
            seen.add(b);
        });
        tag.put("builders", seen);
        tag.putBoolean("open", gatesOpen);
        tag.putLongArray("gates", gates.stream().mapToLong(Long::longValue).toArray());
        ListTag work = new ListTag();
        for (Job j : jobs) {
            work.add(j.save());
        }
        tag.put("jobs", work);
        return tag;
    }

    public static Village load(CompoundTag tag) {
        Style style;
        try {
            style = Style.valueOf(tag.getString("style"));
        } catch (IllegalArgumentException e) {
            style = Style.OAK;
        }
        Village v = new Village(tag.getLong("id"), tag.getString("name"), BlockPos.of(tag.getLong("center")), tag.getLong("seed"), style,
                tag.getBoolean("walled"));
        v.growth = tag.getDouble("growth");
        v.lastTick = tag.getLong("last");
        v.wealth = tag.getInt("wealth");
        v.spawned = tag.getInt("spawned");
        v.guardsSpawned = tag.getInt("guards");
        int[] b = tag.getIntArray("built");
        System.arraycopy(b, 0, v.built, 0, Math.min(b.length, v.built.length));
        int[] base = tag.getIntArray("base");
        System.arraycopy(base, 0, v.baseY, 0, Math.min(base.length, v.baseY.length));
        v.roadTier = tag.getInt("roadTier");
        v.roadLength = tag.getInt("roadLength");
        v.wallBuilt = tag.getBoolean("wallBuilt");
        if (tag.getIntArray("wallHeights").length == VillageWall.SECTIONS * 8 + 8) {
            v.wallHeights = tag.getIntArray("wallHeights");
        }
        v.stocked = tag.getBoolean("stocked");
        v.layout = Math.max(1, tag.getInt("layout"));
        v.swept = tag.getInt("swept");
        // villages from before the felling had begun to build: their own posts are logs, so they are left as they are
        v.cleared = tag.contains("cleared") ? tag.getBoolean("cleared") : v.built[0] > 0;
        v.gatesOpen = !tag.contains("open") || tag.getBoolean("open");
        v.ready = !tag.contains("ready") || tag.getBoolean("ready");
        v.graded = tag.contains("graded") ? tag.getBoolean("graded") : true;
        v.grade = tag.contains("grade") ? tag.getIntArray("grade") : null;
        if (v.grade != null && v.grade.length != GN * GN) {
            v.grade = null;
            v.graded = true;
        }
        ListTag seen = tag.getList("builders", Tag.TAG_COMPOUND);
        for (int i = 0; i < seen.size(); i++) {
            v.builders.put(seen.getCompound(i).getUUID("id"), seen.getCompound(i).getLong("seen"));
        }
        for (long l : tag.getLongArray("gates")) {
            v.gates.add(l);
        }
        if (tag.contains("jobs")) {
            ListTag work = tag.getList("jobs", Tag.TAG_COMPOUND);
            for (int i = 0; i < work.size(); i++) {
                CompoundTag t = work.getCompound(i);
                Job j = new Job(t.getInt("type"), t.getInt("lot"), t.getInt("tier"));
                j.index = v.layout < LAYOUT && (j.type == 0 || j.type == 2) ? 0 : t.getInt("index"); // drawn anew: from the start
                v.jobs.add(j);
            }
        } else if (tag.contains("jobType") && tag.getInt("jobType") >= 0) {
            // a village from before 1.88.0: its one job
            Job j = new Job(tag.getInt("jobType"), tag.getInt("jobLot"), tag.getInt("jobTier"));
            j.index = tag.getInt("jobIndex");
            v.jobs.add(j);
        }
        return v;
    }
}
