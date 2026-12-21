package com.marco.otherside.hearth.village;

import com.marco.otherside.hearth.village.VillagePlan.Kind;
import com.marco.otherside.hearth.village.VillagePlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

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
    /** Whether the wild trees were felled over the village's ground (the first work of all). */
    public boolean cleared;
    /** 1.87.0: whether the village stands at its starting age (it is built out of sight before anyone sees it). */
    public boolean ready = true;
    /** When the builder last struck with the hammer (the work goes briskly only while they do). */
    public long hammered = Long.MIN_VALUE;
    /** When the builder was last about (saved, so a builder in a chunk not loaded is not made twice). */
    public long builderSeen = Long.MIN_VALUE / 2;
    /** The last block put (where the builder's hammer sends its chips flying). */
    public BlockPos lastPlaced;
    final java.util.List<Long> gates = new java.util.ArrayList<>();

    /** The job in hand: -1 none, 0 a lot, 1 the roads, 2 the wall. */
    int jobType = -1;
    int jobLot;
    int jobTier;
    int jobIndex;
    private Canvas jobCanvas;
    private final List<Lot> lots;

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
        return Math.abs(x - center.getX()) <= VillagePlan.WALL + margin && Math.abs(z - center.getZ()) <= VillagePlan.WALL + margin;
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

    /** Where the builder stands to work: before the lot's front, at the plaza for the roads, by the wall. */
    public BlockPos builderSite(ServerLevel level) {
        int x;
        int z;
        if (jobType == 0 && jobLot > 0) {
            Lot lot = lots.get(jobLot);
            x = lot.worldX(lot.localW() / 2, -2);
            z = lot.worldZ(lot.localW() / 2, -2);
        } else if (jobType == 2) {
            x = VillagePlan.WALL - 4;
            z = 0;
        } else if (jobType < 0) {
            return null;
        } else {
            x = 0;
            z = VillagePlan.PLAZA + 1;
        }
        x += center.getX();
        z += center.getZ();
        return new BlockPos(x, groundY(level, x, z) + 1, z);
    }

    /** Where the work is going on now (null when nothing is being built). */
    public BlockPos jobSite() {
        if (jobType == 0) {
            return lotCenter(lots.get(jobLot));
        }
        if (jobType == 1) {
            return center;
        }
        if (jobType == 2) {
            return center.offset(VillagePlan.WALL - 4, 0, 0);
        }
        return null;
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

    /** Picks the next job (the plaza, the roads, the wall, new buildings, then upgrades), or none. */
    boolean pickJob() {
        int level = level();
        if (!cleared) {
            start(3, 0, 1);
            return true;
        }
        int plaza = lots.get(0).tier(level);
        if (built[0] < plaza) {
            start(0, 0, plaza);
            return true;
        }
        int rt = VillagePlan.roadTier(level);
        int rl = VillagePlan.roadLength(level);
        if (roadTier < rt || roadLength < rl) {
            start(1, 0, rt);
            return true;
        }
        if (walled && level >= 2 && !wallBuilt) {
            start(2, 0, 1);
            return true;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (Lot lot : lots) {
                int target = lot.tier(level);
                if (built[lot.id()] < target && (pass == 1 || built[lot.id()] == 0)) {
                    start(0, lot.id(), target);
                    return true;
                }
            }
        }
        return false;
    }

    private void start(int type, int lot, int tier) {
        jobType = type;
        jobLot = lot;
        jobTier = tier;
        jobIndex = 0;
        jobCanvas = null;
    }

    public boolean busy() {
        return jobType >= 0;
    }

    /**
     * Puts up to {@code budget} blocks of the job in hand (choosing one first if there is none). Returns whether there is
     * still work to do.
     */
    public boolean work(ServerLevel level, int budget) {
        if (jobType < 0 && !pickJob()) {
            return false;
        }
        int done = 0;
        int steps = 0;
        while (done < budget && steps < budget * 8 && jobType >= 0) {
            boolean placed = switch (jobType) {
                case 0 -> lotStep(level);
                case 1 -> roadStep(level);
                case 3 -> clearStep(level);
                default -> wallStep(level);
            };
            steps++;
            if (placed) {
                done++;
            }
        }
        return jobType >= 0 || pickJob();
    }

    /** {@link #work} at the pace the place calls for: briskly in view, faster while catching up. */
    public void tickWork(ServerLevel level) {
        if (!ready) {
            return;
        }
        if (level.getGameTime() - hammered > 60) {
            // nobody at work: a slow trickle, so a village whose builder is lost still grows
            if (level.getGameTime() % 20 == 0) {
                work(level, 1);
            }
            return;
        }
        int pending = 0;
        int lvl = level();
        for (Lot lot : lots) {
            if (built[lot.id()] < lot.tier(lvl)) {
                pending++;
            }
        }
        work(level, pending > 2 ? RUSH : PACE);
    }

    /** Builds everything the current level asks for at once (the command). */
    public void finishAll(ServerLevel level) {
        for (int guard = 0; guard < 400 && (jobType >= 0 || pickJob()); guard++) {
            work(level, 1_000_000);
        }
    }

    // ------------------------------------------------------------------ the lots

    private boolean lotStep(ServerLevel level) {
        Lot lot = lots.get(jobLot);
        int w = lot.localW();
        int d = lot.localD();
        int total = w * d * (HIGH - LOW + 1);
        if (jobIndex >= total) {
            finishLot(level, lot);
            return false;
        }
        if (jobCanvas == null) {
            jobCanvas = VillageBuilds.draw(lot, jobTier, style, seed);
            if (baseY[lot.id()] == Integer.MIN_VALUE) {
                baseY[lot.id()] = baseOf(level, lot);
            }
            jobShape = shape(level, lot, jobCanvas, built[lot.id()] == 0 ? null : VillageBuilds.draw(lot, built[lot.id()], style, seed));
        }
        int i = jobIndex++;
        int layer = i / (w * d);
        int rem = i % (w * d);
        int lx = rem % w;
        int lz = rem / w;
        int y = LOW + layer;
        BlockPos pos = new BlockPos(center.getX() + lot.worldX(lx, lz), baseY[lot.id()] + y, center.getZ() + lot.worldZ(lx, lz));
        BlockState now = level.getBlockState(pos);
        BlockState drawn = jobCanvas.get(lx, y, lz);
        int top = jobShape[lx + lz * w];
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
            if (natural(now) && !now.is(Blocks.DIRT)) {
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
        place(level, pos, want);
        if (!want.isAir()) {
            lastPlaced = pos;
        }
        return !want.isAir();
    }

    /** {@link #shape}: a column to leave alone. */
    private static final int KEEP = Integer.MIN_VALUE;
    private int[] jobShape;
    private Canvas oldCanvas;

    /**
     * The ground each column of a lot is shaped to, relative to its floor: flat (-1) under the building and two blocks
     * round it; further out, on a first build, easing back to the land's own height (so a lot is no square cut in a
     * hill nor a square pad on it); on a rebuild, left as it is.
     */
    private int[] shape(ServerLevel level, Lot lot, Canvas canvas, Canvas old) {
        int w = lot.localW();
        int d = lot.localD();
        oldCanvas = old;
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

    /** Soil, stone and the like: ground that shaping the land may cut or keep. */
    static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.DIRT_PATH)
                || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.PACKED_ICE);
    }

    private BlockState ground() {
        return (style == Style.DESERT ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    /** How far past a lot's edge the land is eased into it. */
    static final int BLEND = 5;

    /**
     * Eases the free land round a newly built lot (not other lots, the roads or the plaza) from the height at the lot's
     * edge back to its own, cutting or heaping soil, so no step is left at the lot's border.
     */
    private void blendAround(ServerLevel level, Lot lot) {
        int x0 = lot.x0();
        int z0 = lot.z0();
        int x1 = x0 + lot.w() - 1;
        int z1 = z0 + lot.d() - 1;
        for (int x = x0 - BLEND; x <= x1 + BLEND; x++) {
            for (int z = z0 - BLEND; z <= z1 + BLEND; z++) {
                int dist = Math.max(Math.max(x0 - x, x - x1), Math.max(z0 - z, z - z1));
                if (dist <= 0 || Math.abs(x) <= 4 || Math.abs(z) <= 4 || x * x + z * z <= (VillagePlan.PLAZA + 2) * (VillagePlan.PLAZA + 2)
                        || inAnyLot(x, z)) {
                    continue;
                }
                int ex = Math.max(x0, Math.min(x1, x));
                int ez = Math.max(z0, Math.min(z1, z));
                int wx = center.getX() + x;
                int wz = center.getZ() + z;
                int edge = groundY(level, center.getX() + ex, center.getZ() + ez);
                int nat = groundY(level, wx, wz);
                if (!level.getFluidState(new BlockPos(wx, nat, wz)).isEmpty()) {
                    continue;
                }
                double f = dist / (double) (BLEND + 1);
                f = f * f * (3.0D - 2.0D * f);
                int target = (int) Math.round(edge + (nat - edge) * f);
                if (target < nat) {
                    for (int y = nat; y > target; y--) {
                        BlockPos p = new BlockPos(wx, y, wz);
                        if (natural(level.getBlockState(p))) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
                    BlockPos top = new BlockPos(wx, target, wz);
                    if (natural(level.getBlockState(top))) {
                        level.setBlock(top, ground(), 2 | 16);
                    }
                    clearPlants(level, top.above());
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

    private static void clearPlants(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    private boolean inAnyLot(int x, int z) {
        for (Lot l : lots) {
            if (x >= l.x0() && x < l.x0() + l.w() && z >= l.z0() && z < l.z0() + l.d()) {
                return true;
            }
        }
        return false;
    }

    private void finishLot(ServerLevel level, Lot lot) {
        int before = built[lot.id()];
        built[lot.id()] = jobTier;
        if (before == 0) {
            blendAround(level, lot);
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
        jobType = -1;
        jobCanvas = null;
    }

    /** The floor of a lot: the middle height of its ground, kept near the plaza's. */
    private int baseOf(ServerLevel level, Lot lot) {
        if (lot.kind() == Kind.PLAZA) {
            return center.getY();
        }
        int[] hs = new int[9];
        int n = 0;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int x = center.getX() + lot.x0() + 1 + i * (lot.w() - 3) / 2;
                int z = center.getZ() + lot.z0() + 1 + j * (lot.d() - 3) / 2;
                hs[n++] = groundY(level, x, z) + 1;
            }
        }
        java.util.Arrays.sort(hs);
        int mid = hs[4];
        return Math.max(center.getY() - 6, Math.min(center.getY() + 6, mid));
    }

    // ------------------------------------------------------------------ felling the wild trees

    /** How far out the trees are felled: the wall and a little beyond. */
    static final int CLEAR = VillagePlan.WALL + 3;

    /** Fells the trees of one column of the village's ground (logs, leaves, vines, nests), from the ground up. */
    private boolean clearStep(ServerLevel level) {
        int side = 2 * CLEAR + 1;
        if (jobIndex >= side * side) {
            cleared = true;
            jobType = -1;
            return false;
        }
        int i = jobIndex++;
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
        for (int y = ground + 1; y <= ground + 32; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState st = level.getBlockState(p);
            if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || st.is(Blocks.VINE) || st.is(Blocks.BEE_NEST)
                    || st.is(Blocks.COCOA) || st.is(Blocks.MUSHROOM_STEM) || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                felled = true;
            }
        }
        return felled;
    }

    /** Whether the village will put anything at {@code (x, z)} (relative): its plaza, roads, lots or wall, and a margin. */
    private boolean builtOn(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (x * x + z * z <= (VillagePlan.PLAZA + 3) * (VillagePlan.PLAZA + 3) || ax <= 5 || az <= 5) {
            return true;
        }
        if (walled && Math.abs(Math.max(ax, az) - VillagePlan.WALL) <= 3) {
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

    private boolean roadStep(ServerLevel level) {
        int len = roadLen();
        int run = len - VillagePlan.ROAD_START + 1;
        int columns = 4 * run * 7;
        int perArm = VillagePlan.LAMPS.length * 2;
        if (jobIndex >= columns + 4 * perArm) {
            roadTier = jobTier;
            roadLength = len;
            jobType = -1;
            return false;
        }
        int i = jobIndex++;
        if (i < columns) {
            int arm = i / (run * 7);
            int rem = i % (run * 7);
            int along = VillagePlan.ROAD_START + rem / 7;
            int across = rem % 7 - 3;
            return pave(level, VillagePlan.ARMS[arm], along, across);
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
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
        VillageBuilds.lamp((px, py, pz, state) -> place(level, new BlockPos(px, py, pz), state), x, y, z, jobTier, inward, style);
        return true;
    }

    private boolean pave(ServerLevel level, Direction arm, int along, int across) {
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
        for (int dy = 1; dy <= 5; dy++) {
            BlockPos p = pos.above(dy);
            BlockState up = level.getBlockState(p);
            if (!up.isAir() && (up.canBeReplaced() || up.is(BlockTags.LOGS) || up.is(BlockTags.LEAVES) || up.is(Blocks.SNOW))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        if (want == null || now == want) {
            return false;
        }
        place(level, pos, want);
        return true;
    }

    // ------------------------------------------------------------------ the wall

    private boolean wallStep(ServerLevel level) {
        int r = VillagePlan.WALL;
        int side = 2 * r + 1;
        int total = 4 * side * 2;
        if (jobIndex >= total) {
            wallBuilt = true;
            jobType = -1;
            return false;
        }
        int i = jobIndex++;
        int s = i / (side * 2);
        int t = (i % (side * 2)) / 2 - r;
        int k = i % 2;
        Direction out = VillagePlan.ARMS[s];
        int dx;
        int dz;
        if (out.getAxis() == Direction.Axis.X) {
            dx = out.getStepX() * (r - k);
            dz = t;
        } else {
            dx = t;
            dz = out.getStepZ() * (r - k);
        }
        int x = center.getX() + dx;
        int z = center.getZ() + dz;
        int ground = groundY(level, x, z);
        boolean gate = Math.abs(t) <= 2;
        boolean corner = Math.abs(dx) >= r - 3 && Math.abs(dz) >= r - 3;
        int top = Math.min(ground + 12, Math.max(ground + 5, center.getY() + 4)) + (corner ? 3 : 0);
        for (int y = ground - 3; y <= ground; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (loose(level.getBlockState(p)) || y == ground) {
                place(level, p, gate && y == ground ? Blocks.STONE_BRICKS.defaultBlockState() : wallStone(x, y, z));
            }
        }
        for (int y = ground + 1; y <= top; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (gate && y <= ground + 4) {
                if (k == 0 && y == ground + 1) {
                    place(level, p, style.gate.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out)
                            .setValue(BlockStateProperties.OPEN, gatesOpen));
                    gates.add(p.asLong());
                } else {
                    place(level, p, Blocks.AIR.defaultBlockState());
                }
            } else {
                place(level, p, gate && y == ground + 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : wallStone(x, y, z));
            }
        }
        // battlements on the outer row, lanterns along the walk inside
        if (k == 0 && Math.floorMod(t, 2) == 0) {
            place(level, new BlockPos(x, top + 1, z), wallStone(x, top + 1, z));
        }
        if (k == 1 && Math.floorMod(t, 12) == 6) {
            place(level, new BlockPos(x, top + 1, z), Canvas.lantern(false));
        }
        if (gate && k == 0 && Math.abs(t) == 2) {
            place(level, new BlockPos(x, top + 1, z), Blocks.STONE_BRICK_WALL.defaultBlockState());
            place(level, new BlockPos(x, top + 2, z), Canvas.lantern(false));
        }
        return true;
    }

    private BlockState wallStone(int x, int y, int z) {
        int h = hash(x, y, z);
        Block b = h < 12 ? Blocks.MOSSY_STONE_BRICKS : h < 22 ? Blocks.CRACKED_STONE_BRICKS : y % 6 == 0 ? Blocks.STONE_BRICKS
                : style == Style.DESERT ? Blocks.SANDSTONE : Blocks.STONE_BRICKS;
        return b.defaultBlockState();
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

    /** Whether a block gives way to a foundation (air, water, plants, leaves, snow). */
    static boolean loose(BlockState state) {
        return state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES);
    }

    private static boolean lampPart(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.LANTERN || b == Blocks.CHAIN || b instanceof net.minecraft.world.level.block.FenceBlock
                || b instanceof net.minecraft.world.level.block.WallBlock || state.canBeReplaced();
    }

    /** The top of the ground at a column: past plants, leaves, logs, snow and lamp posts. Water counts as ground. */
    public static int groundY(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        int stop = Math.max(level.getMinBuildHeight(), y - 30);
        while (y > stop) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (!s.getFluidState().isEmpty()) {
                return y;
            }
            if (s.isAir() || s.canBeReplaced() || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || lampPart(s) || s.is(Blocks.SNOW)
                    || s.is(Blocks.LANTERN)) {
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
        tag.putBoolean("cleared", cleared);
        tag.putBoolean("ready", ready);
        tag.putLong("builderSeen", builderSeen);
        tag.putBoolean("open", gatesOpen);
        tag.putLongArray("gates", gates.stream().mapToLong(Long::longValue).toArray());
        tag.putInt("jobType", jobType);
        tag.putInt("jobLot", jobLot);
        tag.putInt("jobTier", jobTier);
        tag.putInt("jobIndex", jobIndex);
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
        // villages from before the felling had begun to build: their own posts are logs, so they are left as they are
        v.cleared = tag.contains("cleared") ? tag.getBoolean("cleared") : v.built[0] > 0;
        v.gatesOpen = !tag.contains("open") || tag.getBoolean("open");
        v.ready = !tag.contains("ready") || tag.getBoolean("ready");
        v.builderSeen = tag.contains("builderSeen") ? tag.getLong("builderSeen") : Long.MIN_VALUE / 2;
        for (long l : tag.getLongArray("gates")) {
            v.gates.add(l);
        }
        v.jobType = tag.contains("jobType") ? tag.getInt("jobType") : -1;
        v.jobLot = tag.getInt("jobLot");
        v.jobTier = tag.getInt("jobTier");
        v.jobIndex = tag.getInt("jobIndex");
        return v;
    }
}
