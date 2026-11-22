package com.marco.otherside.worldgen.castle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.core.Direction.Axis;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Void Castle (1.44.0): an island floating in the void with a huge gothic castle on it, laid out from the world's
 * seed. A nave of seven to nine bays with tall pillars, pointed arches and a ribbed vault (its chandeliers hanging from
 * the ribs), side aisles under lean-to roofs, flying buttresses with pinnacles; a west front with a deep portal, a rose
 * window and two square towers with spires; a transept crossed under a copper dome with a lantern and a needle spire;
 * an apse with a throne on a dais; on one side a cloister (galleries round a courtyard with a fountain, a round tower at
 * each corner), on the other a two-storey library ending in a round tower; and a plaza and a lamp-lit way down to where
 * travellers arrive. Small islets float around. The seed picks the bays, the heights, the spires, the glass and the
 * cloth, and which side the cloister and the library stand.
 *
 * <p>The plan is a list of {@link Piece}s laid in order (built solid, carved, then furnished); a chunk only lays the
 * pieces that reach into it, so the castle, however big, is generated chunk by chunk like any terrain.</p>
 */
public final class CastlePlan {

    /** The island's grass, and the level of the castle's floor blocks. */
    public static final int GROUND = 63;
    /** The first air over the floor. */
    public static final int F = 64;
    /** Where travellers arrive (and stand), on a ring at the end of the way to the castle. */
    public static final BlockPos ARRIVAL = new BlockPos(0, F, 76);
    private static final int BAY = 8;

    public record Chest(BlockPos pos, Direction facing, ResourceKey<LootTable> loot) {
    }

    private static volatile CastlePlan cached;

    private final long seed;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Chest> chests = new ArrayList<>();
    // the seed's choices
    public final int bays;
    public final int zN;
    public final int zS;
    public final int zc;
    public final int xT;
    public final int towerH;
    public final int spireH;
    public final int crossSpire;
    /** The side (+1 east, -1 west) of the cloister; the library stands on the other. */
    public final int cloisterSide;
    private final BlockState glassA;
    private final BlockState glassB;
    private final BlockState carpet;
    private final BlockState wool;
    private final BlockState woolTrim;
    private final double p1;
    private final double p2;
    private final double p3;

    // the phases: built solid, carved, the late solids (towers over the galleries), their insides, the furnishing
    private final List<Piece> mass = new ArrayList<>();
    private final List<Piece> carve = new ArrayList<>();
    private final List<Piece> mass2 = new ArrayList<>();
    private final List<Piece> carve2 = new ArrayList<>();
    private final List<Piece> detail = new ArrayList<>();

    public static CastlePlan of(long seed) {
        CastlePlan plan = cached;
        if (plan == null || plan.seed != seed) {
            plan = new CastlePlan(seed);
            cached = plan;
        }
        return plan;
    }

    private CastlePlan(long seed) {
        this.seed = seed;
        Random r = new Random(seed ^ 0x5EEDCA57L);
        this.bays = 7 + r.nextInt(3);
        int length = this.bays * BAY;
        this.zN = -length / 2;
        this.zS = this.zN + length;
        this.zc = this.zN + 16;
        this.xT = 32 + r.nextInt(5);
        this.towerH = 72 + r.nextInt(16);
        this.spireH = 26 + r.nextInt(12);
        this.crossSpire = 52 + r.nextInt(24);
        this.cloisterSide = r.nextBoolean() ? 1 : -1;
        BlockState[] glass = {Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(),
                Blocks.BLUE_STAINED_GLASS.defaultBlockState(), Blocks.CYAN_STAINED_GLASS.defaultBlockState(),
                Blocks.YELLOW_STAINED_GLASS.defaultBlockState(), Blocks.RED_STAINED_GLASS.defaultBlockState(),
                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), Blocks.ORANGE_STAINED_GLASS.defaultBlockState()};
        int a = r.nextInt(glass.length);
        this.glassA = glass[a];
        this.glassB = glass[(a + 1 + r.nextInt(glass.length - 1)) % glass.length];
        Block[][] cloth = {{Blocks.RED_CARPET, Blocks.RED_WOOL, Blocks.YELLOW_WOOL}, {Blocks.PURPLE_CARPET, Blocks.PURPLE_WOOL, Blocks.YELLOW_WOOL},
                {Blocks.BLUE_CARPET, Blocks.BLUE_WOOL, Blocks.LIGHT_GRAY_WOOL}, {Blocks.BLACK_CARPET, Blocks.BLACK_WOOL, Blocks.RED_WOOL},
                {Blocks.GREEN_CARPET, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL}};
        Block[] c = cloth[r.nextInt(cloth.length)];
        this.carpet = c[0].defaultBlockState();
        this.wool = c[1].defaultBlockState();
        this.woolTrim = c[2].defaultBlockState();
        this.p1 = r.nextDouble() * Math.PI * 2.0D;
        this.p2 = r.nextDouble() * Math.PI * 2.0D;
        this.p3 = r.nextDouble() * Math.PI * 2.0D;

        this.island(r);
        this.nave();
        this.facade();
        for (int s = -1; s <= 1; s += 2) {
            this.frontTower(s);
        }
        this.transept();
        this.crossing();
        this.apse();
        this.buttresses();
        this.cloister(this.cloisterSide);
        this.library(-this.cloisterSide);
        this.plaza();
        this.pieces.addAll(this.mass);
        this.pieces.addAll(this.carve);
        this.pieces.addAll(this.mass2);
        this.pieces.addAll(this.carve2);
        this.pieces.addAll(this.detail);
    }

    public long seed() {
        return this.seed;
    }

    public List<Piece> pieces() {
        return this.pieces;
    }

    public List<Chest> chests() {
        return this.chests;
    }

    // ---------------------------------------------------------------------
    // Laying it down
    // ---------------------------------------------------------------------

    /** What the plan puts at a place (the last piece there that says something), or null: the void. */
    @Nullable
    public BlockState blockAt(int x, int y, int z) {
        for (int i = this.pieces.size() - 1; i >= 0; i--) {
            Piece p = this.pieces.get(i);
            if (p.contains(x, y, z)) {
                BlockState s = p.fill().at(x, y, z);
                if (s != null) {
                    return s;
                }
            }
        }
        return null;
    }

    /** What the plan puts in a column from {@code y0} to {@code y1} (null: the void), quicker than asking block by block. */
    public BlockState[] column(int x, int z, int y0, int y1) {
        List<Piece> here = new ArrayList<>();
        for (Piece p : this.pieces) {
            if (x >= p.x0() && x <= p.x1() && z >= p.z0() && z <= p.z1()) {
                here.add(p);
            }
        }
        BlockState[] out = new BlockState[y1 - y0 + 1];
        for (int y = y0; y <= y1; y++) {
            for (int i = here.size() - 1; i >= 0; i--) {
                Piece p = here.get(i);
                if (y >= p.y0() && y <= p.y1()) {
                    BlockState st = p.fill().at(x, y, z);
                    if (st != null) {
                        out[y - y0] = st;
                        break;
                    }
                }
            }
        }
        return out;
    }

    /** Lays every piece that reaches into {@code chunk}. Walls, fences, chains and water are marked to settle afterwards. */
    public void fill(ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        int xa = cp.getMinBlockX();
        int za = cp.getMinBlockZ();
        int xb = xa + 15;
        int zb = za + 15;
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight() - 1;
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Piece p : this.pieces) {
            if (!p.meets(xa, za, xb, zb)) {
                continue;
            }
            int x0 = Math.max(p.x0(), xa);
            int x1 = Math.min(p.x1(), xb);
            int z0 = Math.max(p.z0(), za);
            int z1 = Math.min(p.z1(), zb);
            int y0 = Math.max(p.y0(), minY);
            int y1 = Math.min(p.y1(), maxY);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (int y = y0; y <= y1; y++) {
                        BlockState s = p.fill().at(x, y, z);
                        if (s == null) {
                            continue;
                        }
                        pos.set(x, y, z);
                        chunk.setBlockState(pos, s, false);
                        ocean.update(x & 15, y, z & 15, s);
                        surface.update(x & 15, y, z & 15, s);
                        Block block = s.getBlock();
                        if (block instanceof WallBlock || block instanceof CrossCollisionBlock || block instanceof LiquidBlock) {
                            chunk.markPosForPostprocessing(pos);
                        }
                        if (s.hasBlockEntity()) {
                            // made when the chunk is done, as the game does for blocks set while generating
                            CompoundTag tag = new CompoundTag();
                            tag.putInt("x", x);
                            tag.putInt("y", y);
                            tag.putInt("z", z);
                            tag.putString("id", "DUMMY");
                            chunk.setBlockEntityNbt(tag);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Materials
    // ---------------------------------------------------------------------

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState CRACKED_TILES = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState POLISHED = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState BLACK_BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState BLACK = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_CHISELED = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState GILDED = Blocks.GILDED_BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_WALL = Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
    private static final BlockState COPPER = Blocks.OXIDIZED_CUT_COPPER.defaultBlockState();
    private static final BlockState COPPER2 = Blocks.WEATHERED_CUT_COPPER.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState CHAIN_X = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Axis.X);
    private static final BlockState CHAIN_Z = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Axis.Z);
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState LANTERN_HANGING = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState SOUL_HANGING = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState();
    private static final BlockState BOOKS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState FENCE = Blocks.DARK_OAK_FENCE.defaultBlockState();
    private static final BlockState TABLE = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();

    private static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    private static BlockState ladder(Direction facing) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
    }

    /** A number in [0, 1) for a place, always the same. */
    static double hash(int x, int y, int z) {
        long h = x * 3129871L ^ z * 116129781L ^ y * 9180193L;
        h = h * h * 42317861L + h * 11L;
        h ^= h >>> 29;
        return ((h >>> 16) & 0xFFFFFF) / (double) 0x1000000;
    }

    /** The castle's stone: deepslate bricks, some cracked, some tiles, a band of polished deepslate every nine rows, dark at the foot. */
    private static BlockState stone(int x, int y, int z) {
        if (y <= F) {
            return BLACK_BRICKS;
        }
        if (Math.floorMod(y - F, 9) == 0) {
            return POLISHED;
        }
        double h = hash(x, y, z);
        return h < 0.07D ? CRACKED : h < 0.12D ? TILES : BRICKS;
    }

    private static BlockState roof(int x, int y, int z) {
        return hash(x, y, z) < 0.08D ? CRACKED_TILES : TILES;
    }

    /** Stained glass in leaded rows: mostly the first colour, every third row and the tips the second. */
    private BlockState glass(int u, int y) {
        return Math.floorMod(y, 3) == 0 || Math.floorMod(u + y, 5) == 0 ? this.glassB : this.glassA;
    }

    /** Whether a lancet window {@code 2 * half} wide, centred at {@code d} 0, takes row {@code y} (pointed above {@code top}). */
    private static boolean lancet(double d, double half, int y, int bottom, int top) {
        if (d > half || y < bottom) {
            return false;
        }
        int tip = (int) Math.round((half - d) * 1.3D);
        return y <= top + tip;
    }

    private void add(int xa, int ya, int za, int xb, int yb, int zb, Piece.Fill fill, List<Piece> phase) {
        phase.add(Piece.of(xa, ya, za, xb, yb, zb, fill));
    }

    /** A piece in a frame mirrored on x by {@code m} (1: as written, -1: mirrored): the fill sees the frame's x. */
    private void addM(int m, int lxa, int ya, int za, int lxb, int yb, int zb, Piece.Fill fill, List<Piece> phase) {
        phase.add(Piece.of(m * lxa, ya, za, m * lxb, yb, zb, (x, y, z) -> fill.at(m * x, y, z)));
    }

    /** A direction drawn in a mirrored frame, as it is in the world. */
    private static Direction mirror(int m, Direction d) {
        return m < 0 && d.getAxis() == Axis.X ? d.getOpposite() : d;
    }

    // ---------------------------------------------------------------------
    // The island
    // ---------------------------------------------------------------------

    private double rim(double angle) {
        return 108.0D + 9.0D * Math.sin(3.0D * angle + this.p1) + 5.0D * Math.sin(7.0D * angle + this.p2) + 2.5D * Math.sin(13.0D * angle + this.p3);
    }

    private static double wave(double x, double z) {
        return Math.sin(x * 0.11D + Math.cos(z * 0.07D) * 2.0D) * 0.5D + Math.sin(z * 0.13D - x * 0.05D) * 0.5D;
    }

    private void island(Random r) {
        // the island: flat round the castle, dropping a little at its rim, its underside a rough cone of stone
        this.add(-130, 0, -130, 130, GROUND + 1, 130, (x, y, z) -> {
            double d = Math.sqrt((double) x * x + (double) z * z);
            double rim = this.rim(Math.atan2(z, x));
            if (d > rim) {
                return null;
            }
            double e = d / rim;
            int top = GROUND - (int) Math.round(Math.max(0.0D, e - 0.88D) * 25.0D);
            double depth = 10.0D + 52.0D * Math.pow(Math.max(0.0D, 1.0D - e * e), 0.75D) + 5.0D * wave(x, z);
            int bottom = (int) Math.round(GROUND - depth);
            double h = hash(x, y, z);
            if (y > top) {
                if (y == top + 1 && d > 24.0D && h < 0.14D) {
                    return h < 0.02D ? Blocks.FERN.defaultBlockState() : Blocks.SHORT_GRASS.defaultBlockState();
                }
                return null;
            }
            if (y < bottom) {
                // roots hanging under it
                return y == bottom - 1 && h < 0.06D ? Blocks.HANGING_ROOTS.defaultBlockState() : null;
            }
            if (y == top) {
                return e > 0.97D || h < 0.04D ? Blocks.MOSS_BLOCK.defaultBlockState() : GRASS;
            }
            if (y >= top - 3) {
                return y == bottom ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.DIRT.defaultBlockState();
            }
            if (y <= bottom + 1) {
                return h < 0.5D ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.TUFF.defaultBlockState();
            }
            boolean deep = y < 34;
            if (h < 0.006D) {
                return deep ? Blocks.DEEPSLATE_IRON_ORE.defaultBlockState() : Blocks.IRON_ORE.defaultBlockState();
            }
            if (h < 0.014D) {
                return deep ? Blocks.DEEPSLATE_COAL_ORE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState();
            }
            double patch = wave(x * 0.7D + y, z * 0.7D - y);
            if (patch > 0.75D) {
                return Blocks.TUFF.defaultBlockState();
            }
            if (patch < -0.8D) {
                return Blocks.ANDESITE.defaultBlockState();
            }
            return deep ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }, this.mass);
        // islets floating round it
        int count = 10 + r.nextInt(8);
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double dist = 136.0D + r.nextDouble() * 28.0D;
            int cx = (int) Math.round(Math.cos(a) * dist);
            int cz = (int) Math.round(Math.sin(a) * dist);
            int cy = 40 + r.nextInt(50);
            int rad = 3 + r.nextInt(5);
            this.add(cx - rad, cy - rad * 2, cz - rad, cx + rad, cy + rad, cz + rad, (x, y, z) -> {
                double dx = x - cx;
                double dz = z - cz;
                double dy = y - cy;
                double k = dy > 0 ? rad * 0.45D : rad * 1.7D;
                double v = (dx * dx + dz * dz) / (rad * rad) + dy * dy / (k * k);
                if (v > 1.0D - hash(x, y, z) * 0.15D) {
                    return null;
                }
                double above = dy + 1 > 0 ? rad * 0.45D : rad * 1.7D;
                boolean top = (dx * dx + dz * dz) / (rad * rad) + (dy + 1) * (dy + 1) / (above * above) > 1.0D;
                return top ? GRASS : dy > -2 ? Blocks.DIRT.defaultBlockState() : hash(x, y, z) < 0.2D ? Blocks.TUFF.defaultBlockState() : Blocks.STONE.defaultBlockState();
            }, this.mass);
        }
    }

    // ---------------------------------------------------------------------
    // The nave and its aisles
    // ---------------------------------------------------------------------

    /** The nave's vault: the first solid block over the middle of the nave at {@code x}. */
    private static double naveVault(int x) {
        return F + 21 + 9.0D * Math.sqrt(Math.max(0.0D, 1.0D - (x / 8.0D) * (x / 8.0D)));
    }

    private boolean inTransept(int z, int margin) {
        return z >= this.zc - 8 - margin && z <= this.zc + 8 + margin;
    }

    private void nave() {
        int zN = this.zN;
        int zS = this.zS;
        // the aisles' walls, with lancet windows in each bay (glass outside, a reveal inside)
        this.add(-16, F - 1, zN, 16, F + 15, zS, (x, y, z) -> {
            int ax = Math.abs(x);
            int u = Math.floorMod(z - zN, BAY);
            if (ax >= 15 && z < zS - 8 && !this.inTransept(z, 1) && lancet(Math.abs(u - 4.5D), 2.0D, y, F + 3, F + 10)) {
                return ax == 16 ? this.glass(u, y) : AIR;
            }
            return stone(x, y, z);
        }, this.mass);
        // the clerestory above the arcade, its tall windows over the aisle roofs
        this.add(-10, F + 16, zN, 10, F + 34, zS, (x, y, z) -> {
            int ax = Math.abs(x);
            int u = Math.floorMod(z - zN, BAY);
            if (ax >= 9 && !this.inTransept(z, 1) && z < zS - 2 && lancet(Math.abs(u - 4.5D), 2.0D, y, F + 19, F + 27)) {
                return ax == 10 ? this.glass(u, y) : AIR;
            }
            return stone(x, y, z);
        }, this.mass);
        // the nave's roof: steep, its ridge capped, a crest of little posts along it
        this.add(-12, F + 35, zN, 12, F + 48, zS, (x, y, z) -> {
            int k = y - (F + 35);
            int ax = Math.abs(x);
            if (k > 12 - ax) {
                return k == 13 - ax && ax == 0 && Math.floorMod(z, 2) == 0 ? BLACK_WALL : null;
            }
            if (k == 12 - ax) {
                return ax == 0 ? BLACK_BRICKS : roof(x, y, z);
            }
            return ax == 12 ? BLACK_BRICKS : roof(x, y, z);
        }, this.mass);
        // the aisles' lean-to roofs
        this.add(-16, F + 16, zN, 16, F + 21, zS, (x, y, z) -> {
            int ax = Math.abs(x);
            return ax >= 11 && y - (F + 16) <= 16 - ax ? roof(x, y, z) : null;
        }, this.mass);
        // inside: the nave under its vault, the aisles, the arcade between them
        this.add(-7, F, zN + 1, 7, F + 30, zS - 1, (x, y, z) -> y < naveVault(x) ? AIR : null, this.carve);
        this.add(-14, F, zN + 1, 14, F + 13, zS - 1, (x, y, z) -> {
            int ax = Math.abs(x);
            if (ax < 11) {
                return null;
            }
            double t = (ax - 12.5D) / 2.6D;
            return y < F + 10 + 3.5D * Math.sqrt(Math.max(0.0D, 1.0D - t * t)) ? AIR : null;
        }, this.carve);
        this.add(-10, F, zN + 1, 10, F + 14, zS - 1, (x, y, z) -> {
            int ax = Math.abs(x);
            if (ax < 8) {
                return null;
            }
            int u = Math.floorMod(z - zN, BAY);
            if (u <= 1 && !this.inTransept(z, 0)) {
                return null;
            }
            double d = Math.abs(u - 4.5D);
            return y < F + 9 + Math.round((3.0D - Math.min(3.0D, d)) * 1.6D) ? AIR : null;
        }, this.carve);
        // doors from the aisles into the front towers
        for (int s = -1; s <= 1; s += 2) {
            this.add(s * 15, F, zS - 4, s * 18, F + 4, zS - 2, (x, y, z) -> AIR, this.carve);
        }
        // the floors: the nave's in a checker, the aisles' in tiles, a runner of carpet down the middle
        this.add(-15, F - 1, zN + 1, 15, F - 1, zS - 1, (x, y, z) -> {
            int ax = Math.abs(x);
            if (ax > 7) {
                return ax == 15 ? BLACK_BRICKS : TILES;
            }
            if (ax == 2) {
                return BLACK_CHISELED;
            }
            return (x + z & 1) == 0 ? POLISHED : BLACK;
        }, this.detail);
        this.add(-1, F, zN + 2, 1, F, zS - 1, (x, y, z) -> this.inTransept(z, 0) ? null : this.carpet, this.detail);
        for (int k = 1; k < this.bays; k++) {
            int zb = zN + k * BAY;
            if (this.inTransept(zb, 1)) {
                continue;
            }
            for (int s = -1; s <= 1; s += 2) {
                // a pillar: a dark plinth, a shaft, a carved capital; and its shaft on, up to the vault
                this.add(s * 8, F, zb, s * 10, F + 14, zb + 1, (x, y, z) -> y == F ? BLACK_BRICKS : y == F + 1 ? BLACK
                        : y >= F + 12 ? CHISELED : POLISHED, this.detail);
                this.add(s * 8, F + 15, zb, s * 8, F + 24, zb + 1, (x, y, z) -> POLISHED, this.detail);
                // candles at its foot, and a hanging of cloth on its face
                this.add(s * 7, F, zb, s * 7, F, zb + 1, (x, y, z) -> candles(2 + Math.floorMod(z, 2)), this.detail);
                this.add(s * 7, F + 3, zb, s * 7, F + 10, zb + 1, (x, y, z) -> y == F + 3 || y == F + 10 ? this.woolTrim : this.wool, this.detail);
            }
        }
        // the ribs of the vault: across at each pillar, along its crown, and diagonally in each bay, with gilded bosses
        this.add(-7, F + 20, zN + 1, 7, F + 31, zS - 1, (x, y, z) -> {
            if (this.inTransept(z, 0) || y != (int) Math.ceil(naveVault(x))) {
                return null;
            }
            int u = Math.floorMod(z - zN, BAY);
            boolean boss = x == 0 && (u == 4 || u == 5);
            boolean rib = u <= 1 || x == 0 || Math.abs(Math.abs(x) / 7.0D - Math.abs(u - 4.5D) / 3.5D) < 0.16D;
            return boss ? GILDED : rib ? BLACK_BRICKS : null;
        }, this.detail);
        // a chandelier in each bay, hung from the crown of the vault; a lantern in each bay of the aisles
        for (int k = 0; k < this.bays; k++) {
            int cz = zN + k * BAY + 4;
            if (this.inTransept(cz, 2) || cz > zS - 3) {
                continue;
            }
            this.chandelier(0, cz, F + 18, F + 29, false);
            for (int s = -1; s <= 1; s += 2) {
                int x = s * 12;
                this.add(x, F + 9, cz, x, F + 13, cz, (xx, y, zz) -> y == F + 9 ? LANTERN_HANGING : CHAIN, this.detail);
            }
        }
    }

    /** A chandelier: a hub on a chain from {@code top}, four arms of chain with lanterns, a soul lantern under the hub. */
    private void chandelier(int cx, int cz, int low, int top, boolean soul) {
        this.add(cx - 2, low, cz - 2, cx + 2, top, cz + 2, (x, y, z) -> {
            int dx = x - cx;
            int dz = z - cz;
            int arm = low + 2;
            if (dx == 0 && dz == 0) {
                return y > arm ? CHAIN : y == arm ? BLACK_CHISELED : y == arm - 1 ? CHAIN : y == low ? SOUL_HANGING : null;
            }
            if (dx != 0 && dz != 0) {
                return null;
            }
            int d = Math.abs(dx) + Math.abs(dz);
            if (y == arm) {
                return dx != 0 ? CHAIN_X : CHAIN_Z;
            }
            if (d == 2 && y == arm - 1) {
                return CHAIN;
            }
            if (d == 2 && y == low) {
                return soul ? SOUL_HANGING : LANTERN_HANGING;
            }
            return null;
        }, this.detail);
    }

    // ---------------------------------------------------------------------
    // The west front and its towers
    // ---------------------------------------------------------------------

    private void facade() {
        int zS = this.zS;
        this.add(-16, F - 1, zS, 16, F + 49, zS + 2, (x, y, z) -> {
            int ax = Math.abs(x);
            int k = y - (F + 35);
            if (k > 14 - ax) {
                return k == 15 - ax && ax == 0 ? ROD : null;
            }
            boolean outer = z == zS + 2;
            // the portal, pointed and deep, its arches in bands
            if (ax <= 3 && y < F + 9 + Math.round((3.5D - ax) * 1.2D)) {
                return AIR;
            }
            if (outer && ax <= 5 && y < F + 12 + Math.round((5.5D - ax) * 1.1D)) {
                return ((ax + y) & 1) == 0 ? BLACK_BRICKS : CHISELED;
            }
            // the rose window
            double dy = y - (F + 26);
            double rr = Math.sqrt(x * x + dy * dy);
            if (rr <= 7.5D) {
                if (!outer) {
                    return rr <= 6.5D ? AIR : stone(x, y, z);
                }
                if (rr > 6.5D) {
                    return CHISELED;
                }
                if (rr < 1.5D) {
                    return this.glassB;
                }
                double a = Math.atan2(dy, x);
                if (Math.abs(Math.sin(6.0D * a)) < 0.22D || Math.abs(rr - 4.0D) < 0.45D) {
                    return BLACK;
                }
                return rr < 4.0D ? this.glassB : this.glassA;
            }
            // a gallery of niches over the portal
            if (outer && ax >= 6 && ax <= 14 && y >= F + 15 && y <= F + 17 && ax % 3 == 1) {
                return AIR;
            }
            if (k >= 0 && k == 14 - ax) {
                return BLACK_BRICKS;
            }
            return stone(x, y, z);
        }, this.mass);
        // the doorway's floor and the arch's inner face
        this.add(-3, F - 1, zS - 1, 3, F - 1, zS + 2, (x, y, z) -> BLACK_BRICKS, this.detail);
        // lanterns on either side of the portal
        for (int s = -1; s <= 1; s += 2) {
            this.add(s * 7, F, zS + 3, s * 7, F + 3, zS + 3, (x, y, z) -> y == F ? BLACK_BRICKS : y < F + 3 ? BLACK_WALL : LANTERN, this.detail);
        }
    }

    /** A square tower at the west front, on side {@code s}: windows up it, a belfry, a parapet and a spire with pinnacles. */
    private void frontTower(int s) {
        int cx = s * 23;
        int cz = this.zS;
        int top = F + this.towerH;
        this.add(cx - 6, F - 1, cz - 6, cx + 6, top, cz + 6, (x, y, z) -> {
            int lx = x - cx;
            int lz = z - cz;
            boolean ring = Math.abs(lx) == 6 || Math.abs(lz) == 6;
            if (y == top) {
                return ring && ((lx + lz) & 1) == 0 ? BLACK_BRICKS : null;
            }
            if (Math.abs(lx) == 6 && Math.abs(lz) == 6) {
                return BLACK_BRICKS;
            }
            if (ring) {
                int t = Math.abs(lx) == 6 ? lz : lx;
                // the belfry: tall openings near the top, a mullion down their middle
                if (y >= top - 16 && y <= top - 4 && Math.abs(t) <= 2) {
                    return t == 0 ? POLISHED : AIR;
                }
                int level = Math.floorMod(y - F, 14);
                if (Math.abs(t) <= 1 && y > F + 4 && y < top - 18 && lancet(Math.abs(t), 1.5D, level, 4, 9)) {
                    return this.glass(t, y);
                }
            }
            return stone(x, y, z);
        }, this.mass);
        // inside: floors every fourteen blocks, a ladder up the west wall
        this.add(cx - 5, F, cz - 5, cx + 5, top - 1, cz + 5, (x, y, z) -> {
            int lx = x - cx;
            int lz = z - cz;
            if (Math.abs(lx) == 5 || Math.abs(lz) == 5) {
                return null;
            }
            if (lx == -4 && lz == 0) {
                return ladder(Direction.EAST);
            }
            if (y == top - 1 || (y > F && Math.floorMod(y - F + 1, 14) == 0)) {
                return POLISHED;
            }
            return AIR;
        }, this.carve);
        // the spire: an octagon narrowing to a point, ribbed at its corners
        int base = top;
        int height = this.spireH;
        this.add(cx - 5, base, cz - 5, cx + 5, base + height + 1, cz + 5, (x, y, z) -> {
            int lx = x - cx;
            int lz = z - cz;
            double t = (y - base) / (double) height;
            if (t > 1.0D) {
                return lx == 0 && lz == 0 ? ROD : null;
            }
            double rr = 4.5D * (1.0D - t);
            int ax = Math.abs(lx);
            int az = Math.abs(lz);
            boolean in = Math.max(ax, az) <= rr && ax + az <= rr * 1.42D;
            if (!in) {
                return null;
            }
            boolean inner = Math.max(ax, az) <= rr - 1.2D && ax + az <= (rr - 1.2D) * 1.42D;
            if (inner && y > base) {
                return null;
            }
            return ax == az || lx == 0 || lz == 0 ? BLACK_BRICKS : roof(x, y, z);
        }, this.mass2);
        // pinnacles at the corners of the parapet
        for (int px = -1; px <= 1; px += 2) {
            for (int pz = -1; pz <= 1; pz += 2) {
                int x0 = cx + px * 5;
                int z0 = cz + pz * 5;
                this.add(x0, top, z0, x0, top + 6, z0, (x, y, z) -> y < top + 4 ? BLACK_BRICKS : y < top + 6 ? BLACK_WALL : ROD, this.mass2);
            }
        }
    }

    // ---------------------------------------------------------------------
    // The transept, the crossing and the apse
    // ---------------------------------------------------------------------

    private void transept() {
        int zc = this.zc;
        int xT = this.xT;
        this.add(-xT, F - 1, zc - 8, xT, F + 34, zc + 8, (x, y, z) -> {
            int ax = Math.abs(x);
            int lz = z - zc;
            int alz = Math.abs(lz);
            // windows down its long sides (past the aisles)
            if (alz >= 7 && ax > 18 && ax < xT - 2 && lancet(Math.abs(Math.floorMod(x, BAY) - 3.5D), 2.0D, y, F + 4, F + 23)) {
                return alz == 8 ? this.glass(x, y) : AIR;
            }
            // its end walls: a smaller rose high up
            if (ax >= xT - 1) {
                double dy = y - (F + 23);
                double rr = Math.sqrt(lz * lz + dy * dy);
                if (rr <= 5.5D) {
                    if (ax == xT - 1) {
                        return rr > 4.5D ? stone(x, y, z) : AIR;
                    }
                    if (rr > 4.5D) {
                        return CHISELED;
                    }
                    double a = Math.atan2(dy, lz);
                    return Math.abs(Math.sin(4.0D * a)) < 0.25D ? BLACK : rr < 2.0D ? this.glassB : this.glassA;
                }
            }
            return stone(x, y, z);
        }, this.mass);
        this.add(-xT, F + 35, zc - 10, xT, F + 46, zc + 10, (x, y, z) -> {
            int k = y - (F + 35);
            int alz = Math.abs(z - zc);
            if (k > 10 - alz) {
                return null;
            }
            if (k == 10 - alz) {
                return alz == 0 ? BLACK_BRICKS : roof(x, y, z);
            }
            return alz == 10 || Math.abs(x) == xT ? BLACK_BRICKS : roof(x, y, z);
        }, this.mass);
        this.add(-xT + 2, F, zc - 6, xT - 2, F + 30, zc + 6, (x, y, z) -> {
            double t = (z - zc) / 8.0D;
            return y < F + 21 + 9.0D * Math.sqrt(Math.max(0.0D, 1.0D - t * t)) ? AIR : null;
        }, this.carve);
        this.add(-xT + 1, F - 1, zc - 7, xT - 1, F - 1, zc + 7, (x, y, z) -> {
            int ax = Math.abs(x);
            if (ax > 9 || Math.abs(z - zc) > 7) {
                return (x + z & 1) == 0 ? POLISHED : BLACK;
            }
            return null;
        }, this.detail);
        // ribs and bosses of the transept's vault
        this.add(-xT + 2, F + 20, zc - 6, xT - 2, F + 31, zc + 6, (x, y, z) -> {
            if (Math.abs(x) <= 8) {
                return null;
            }
            double t = (z - zc) / 8.0D;
            int surface = (int) Math.ceil(F + 21 + 9.0D * Math.sqrt(Math.max(0.0D, 1.0D - t * t)));
            if (y != surface) {
                return null;
            }
            int u = Math.floorMod(x, BAY);
            int lz = z - zc;
            boolean boss = lz == 0 && (u == 4 || u == 3);
            boolean rib = u <= 1 || lz == 0 || Math.abs(Math.abs(lz) / 7.0D - Math.abs(u - 3.5D) / 3.5D) < 0.16D;
            return boss ? GILDED : rib ? BLACK_BRICKS : null;
        }, this.detail);
        for (int s = -1; s <= 1; s += 2) {
            for (int cx = 16; cx < xT - 3; cx += 8) {
                this.chandelier(s * cx, zc, F + 18, F + 29, false);
            }
            // the doors to the wings at its ends
            int sx = s;
            this.add(s * (xT - 2), F, zc - 2, s * (xT + 1), F + 7, zc + 2, (x, y, z) ->
                    y < F + 5 + Math.round((2.5D - Math.abs(z - this.zc)) * 1.2D) ? AIR : null, this.carve2);
            this.add(s * (xT - 2), F - 1, zc - 2, s * (xT + 1), F - 1, zc + 2, (x, y, z) -> BLACK_BRICKS, this.detail);
            if (sx == 0) {
                return;
            }
        }
    }

    private void crossing() {
        int zc = this.zc;
        // the drum over the crossing, its windows round it; the copper dome on it, ribbed; a lantern; the needle spire
        this.add(-10, F + 35, zc - 10, 10, F + 47, zc + 10, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (z - zc) * (z - zc));
            if (rr > 9.5D) {
                return null;
            }
            if (rr < 8.5D) {
                return AIR;
            }
            double a = Math.atan2(z - zc, x);
            if (y >= F + 38 && y <= F + 45 && Math.abs(Math.sin(4.0D * a)) > 0.45D) {
                return this.glass((int) Math.round(a * 10.0D), y);
            }
            return y == F + 47 ? BLACK_BRICKS : stone(x, y, z);
        }, this.mass2);
        this.add(-10, F + 48, zc - 10, 10, F + 58, zc + 10, (x, y, z) -> {
            double dy = y - (F + 47);
            double rr = Math.sqrt(x * x + dy * dy + (z - zc) * (z - zc));
            if (rr > 9.5D) {
                return null;
            }
            if (rr < 8.5D) {
                return AIR;
            }
            double a = Math.atan2(z - zc, x);
            return Math.abs(Math.sin(4.0D * a)) < 0.12D ? BLACK_BRICKS : (hash(x, y, z) < 0.25D ? COPPER2 : COPPER);
        }, this.mass2);
        this.add(-3, F + 56, zc - 3, 3, F + 62, zc + 3, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (z - zc) * (z - zc));
            if (rr > 2.5D) {
                return null;
            }
            if (y == F + 62) {
                return COPPER;
            }
            if (rr < 1.5D) {
                return y == F + 56 ? BLACK : AIR;
            }
            return (x + z & 1) == 0 ? BLACK_BRICKS : this.glassB;
        }, this.mass2);
        int spire = this.crossSpire;
        this.add(-3, F + 63, zc - 3, 3, F + 63 + spire + 1, zc + 3, (x, y, z) -> {
            double t = (y - (F + 63)) / (double) spire;
            int lz = z - zc;
            if (t > 1.0D) {
                return x == 0 && lz == 0 ? ROD : null;
            }
            double rr = 2.6D * (1.0D - t);
            int ax = Math.abs(x);
            int az = Math.abs(lz);
            if (Math.max(ax, az) > rr || ax + az > rr * 1.42D) {
                return t > 0.92D && x == 0 && lz == 0 ? GILDED : null;
            }
            return Math.floorMod(y, 8) == 0 ? COPPER : BLACK_BRICKS;
        }, this.mass2);
        // inside: up through the crossing into the dome
        this.add(-8, F + 20, zc - 8, 8, F + 55, zc + 8, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (z - zc) * (z - zc));
            if (y <= F + 47) {
                return rr <= 7.5D ? AIR : null;
            }
            double dy = y - (F + 47);
            return rr * rr + dy * dy < 8.5D * 8.5D ? AIR : null;
        }, this.carve2);
        // a great ring of lanterns on chains from the dome's top
        this.add(-5, F + 22, zc - 5, 5, F + 55, zc + 5, (x, y, z) -> {
            int lz = z - zc;
            double rr = Math.sqrt(x * x + lz * lz);
            if (x == 0 && lz == 0) {
                return y > F + 24 ? CHAIN : y == F + 24 ? GILDED : y == F + 23 ? CHAIN : y == F + 22 ? SOUL_HANGING : null;
            }
            if (Math.abs(rr - 4.0D) < 0.5D && (x == 0 || lz == 0 || Math.abs(x) == Math.abs(lz))) {
                if (y == F + 26) {
                    return BLACK_WALL;
                }
                if (y == F + 25) {
                    return CHAIN;
                }
                if (y == F + 24) {
                    return LANTERN_HANGING;
                }
                if (y > F + 26 && y < F + 47 && (x == 0 || lz == 0)) {
                    return CHAIN;
                }
            }
            return null;
        }, this.detail);
        // the floor of the crossing: a compass of rings and rays, gilded at its heart
        this.add(-7, F - 1, zc - 7, 7, F - 1, zc + 7, (x, y, z) -> {
            int lz = z - zc;
            double rr = Math.sqrt(x * x + lz * lz);
            if (rr > 7.5D) {
                return null;
            }
            if (rr < 1.0D) {
                return GILDED;
            }
            if (x == 0 || lz == 0 || Math.abs(x) == Math.abs(lz)) {
                return BLACK_CHISELED;
            }
            return ((int) rr & 1) == 0 ? POLISHED : BLACK;
        }, this.detail);
    }

    private void apse() {
        int zN = this.zN;
        this.add(-17, F - 1, zN - 17, 17, F + 34, zN, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (double) (z - zN) * (z - zN));
            if (rr > 16.5D) {
                return null;
            }
            if (rr < 14.0D) {
                return y == F - 1 ? ((x + z & 1) == 0 ? POLISHED : BLACK) : stone(x, y, z);
            }
            double a = Math.atan2(z - zN, x);
            double sector = (a + Math.PI) / (Math.PI / 8.0D);
            double frac = sector - Math.floor(sector);
            if (y >= F + 4 && Math.abs(frac - 0.5D) < 0.22D && y <= F + 22 + Math.round((0.22D - Math.abs(frac - 0.5D)) * 9.0D)) {
                return rr >= 15.5D ? this.glass((int) sector, y) : AIR;
            }
            return stone(x, y, z);
        }, this.mass);
        this.add(-18, F + 35, zN - 18, 18, F + 52, zN, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (double) (z - zN) * (z - zN));
            int k = y - (F + 35);
            double edge = 17.5D - k * 1.15D;
            if (rr > edge) {
                return null;
            }
            return rr > edge - 1.5D ? roof(x, y, z) : null;
        }, this.mass);
        this.add(-13, F, zN - 13, 13, F + 30, zN, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (double) (z - zN) * (z - zN));
            if (rr >= 14.0D) {
                return null;
            }
            double t = rr / 14.0D;
            return y < F + 20 + 10.0D * Math.sqrt(Math.max(0.0D, 1.0D - t * t)) ? AIR : null;
        }, this.carve);
        // the throne on its dais, facing down the nave, braziers of soul fire by it
        int tz = zN - 8;
        this.add(-6, F, tz - 6, 6, F + 1, tz + 6, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (double) (z - tz) * (z - tz));
            if (y == F) {
                return rr < 6.0D ? BLACK : null;
            }
            return rr < 4.0D ? BLACK_BRICKS : null;
        }, this.detail);
        this.add(-2, F + 2, zN - 11, 2, F + 8, zN - 10, (x, y, z) -> {
            int ax = Math.abs(x);
            boolean back = z == zN - 11;
            if (ax == 2) {
                return y <= F + 3 ? BLACK_BRICKS : null;
            }
            if (back) {
                if (y <= F + 6) {
                    return BLACK_BRICKS;
                }
                return ax == 0 ? (y == F + 8 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : GILDED) : (y == F + 7 ? GILDED : null);
            }
            return y == F + 2 ? BLACK : null;
        }, this.detail);
        for (int s = -1; s <= 1; s += 2) {
            this.add(s * 3, F + 2, tz, s * 3, F + 2, tz, (x, y, z) -> Blocks.SOUL_CAMPFIRE.defaultBlockState(), this.detail);
            this.chests.add(new Chest(new BlockPos(s * 5, F, zN - 12), Direction.SOUTH, loot("chests/ancient_city")));
        }
        // soul lanterns round the apse, on chains from the vault
        for (int i = 0; i < 7; i++) {
            double a = Math.PI + Math.PI * (i + 0.5D) / 7.0D;
            int lx = (int) Math.round(Math.cos(a) * 10.0D);
            int lz = zN + (int) Math.round(Math.sin(a) * 10.0D);
            this.add(lx, F + 12, lz, lx, F + 28, lz, (x, y, z) -> y == F + 12 ? SOUL_HANGING : CHAIN, this.detail); // up into the half-dome (F + 27 at r 10)
        }
    }

    // ---------------------------------------------------------------------
    // Buttresses
    // ---------------------------------------------------------------------

    private void buttresses() {
        for (int k = 1; k < this.bays; k++) {
            int zb = this.zN + k * BAY;
            if (this.inTransept(zb, 3) || zb > this.zS - 9) {
                continue;
            }
            for (int s = -1; s <= 1; s += 2) {
                // the pier, its pinnacle, and the flying arch over the aisle roof to the clerestory
                this.add(s * 17, F - 1, zb, s * 19, F + 20, zb + 1, CastlePlan::stone, this.mass2);
                int ss = s;
                this.add(s * 17, F + 21, zb, s * 19, F + 27, zb + 1, (x, y, z) -> {
                    int lev = y - (F + 21);
                    if (lev < 3) {
                        return BLACK_BRICKS;
                    }
                    if (Math.abs(x) != 18 || z != zb) {
                        return null;
                    }
                    return lev < 5 ? BLACK_WALL : lev == 5 ? BLACK_WALL : ROD;
                }, this.mass2);
                this.add(s * 11, F + 19, zb, s * 16, F + 28, zb + 1, (x, y, z) -> {
                    int t = Math.abs(x) - 11;
                    int crown = F + 27 - t;
                    return y == crown || y == crown - 1 ? (ss > 0 ? POLISHED : POLISHED) : null;
                }, this.mass2);
            }
        }
    }

    // ---------------------------------------------------------------------
    // The cloister
    // ---------------------------------------------------------------------

    private void cloister(int m) {
        int x0 = this.xT;
        int x1 = this.xT + 36;
        int z0 = this.zc - 18;
        int z1 = this.zc + 18;
        int mx = (x0 + x1) / 2;
        int zc = this.zc;
        // the galleries round the courtyard (outer wall with windows, inner wall an arcade), a parapet on their roof
        this.addM(m, x0, F - 1, z0, x1, F + 13, z1, (lx, y, z) -> {
            boolean court = lx > x0 + 8 && lx < x1 - 8 && z > z0 + 8 && z < z1 - 8;
            if (court) {
                return null;
            }
            boolean outerWall = lx == x0 || lx == x1 || z == z0 || z == z1;
            if (y == F + 13) {
                boolean edge = outerWall || lx == x0 + 8 || lx == x1 - 8 || z == z0 + 8 || z == z1 - 8;
                return edge && ((lx + z) & 1) == 0 ? BLACK_BRICKS : null;
            }
            if (outerWall && !(lx == x0 && Math.abs(z - zc) <= 9)) {
                int t = lx == x0 || lx == x1 ? z : lx;
                if (lancet(Math.abs(Math.floorMod(t, 6) - 2.5D), 1.0D, y, F + 3, F + 7)) {
                    return this.glass(t, y);
                }
            }
            return stone(lx, y, z);
        }, this.mass);
        this.addM(m, x0 + 1, F, z0 + 1, x1 - 1, F + 9, z1 - 1, (lx, y, z) -> {
            boolean band = lx < x0 + 8 || lx > x1 - 8 || z < z0 + 8 || z > z1 - 8;
            boolean innerWall = (lx == x0 + 8 || lx == x1 - 8) && z >= z0 + 8 && z <= z1 - 8
                    || (z == z0 + 8 || z == z1 - 8) && lx >= x0 + 8 && lx <= x1 - 8;
            if (innerWall) {
                int t = lx == x0 + 8 || lx == x1 - 8 ? z : lx;
                int u = Math.floorMod(t, 4);
                boolean corner = (lx == x0 + 8 || lx == x1 - 8) && (z == z0 + 8 || z == z1 - 8);
                if (u == 0 || corner) {
                    return POLISHED;
                }
                return y < F + 5 + Math.round((1.5D - Math.abs(u - 2.0D)) * 1.2D) ? AIR : null;
            }
            return band ? AIR : null;
        }, this.carve);
        // the floors of the galleries, their ribbed ceilings, their lanterns
        this.addM(m, x0 + 1, F - 1, z0 + 1, x1 - 1, F - 1, z1 - 1, (lx, y, z) -> {
            boolean band = lx < x0 + 8 || lx > x1 - 8 || z < z0 + 8 || z > z1 - 8;
            return band ? ((lx + z & 1) == 0 ? POLISHED : TILES) : null;
        }, this.detail);
        this.addM(m, x0 + 1, F + 10, z0 + 1, x1 - 1, F + 10, z1 - 1, (lx, y, z) -> {
            boolean band = lx < x0 + 8 || lx > x1 - 8 || z < z0 + 8 || z > z1 - 8;
            if (!band) {
                return null;
            }
            boolean ew = lx < x0 + 8 || lx > x1 - 8;
            int t = ew ? z : lx;
            return Math.floorMod(t, 4) == 0 ? BLACK_BRICKS : null;
        }, this.detail);
        for (int t = z0 + 4; t <= z1 - 4; t += 6) {
            for (int lx : new int[]{x0 + 4, x1 - 4}) {
                this.addM(m, lx, F + 6, t, lx, F + 9, t, (xx, y, z) -> y == F + 6 ? LANTERN_HANGING : CHAIN, this.detail);
            }
        }
        for (int t = x0 + 10; t <= x1 - 10; t += 6) {
            for (int lz : new int[]{z0 + 4, z1 - 4}) {
                this.addM(m, t, F + 6, lz, t, F + 9, lz, (xx, y, z) -> y == F + 6 ? LANTERN_HANGING : CHAIN, this.detail);
            }
        }
        // the courtyard: grass crossed by paths, a fountain in the middle, flowering bushes and lamps
        this.addM(m, x0 + 9, GROUND, z0 + 9, x1 - 9, F + 4, z1 - 9, (lx, y, z) -> {
            int dx = lx - mx;
            int dz = z - zc;
            double rr = Math.sqrt(dx * dx + dz * dz);
            if (rr <= 3.5D) {
                if (y == GROUND) {
                    return BLACK_BRICKS;
                }
                if (y == F) {
                    return rr > 2.5D ? BLACK : rr < 0.6D ? CHISELED : WATER;
                }
                if (rr < 0.6D) {
                    return y < F + 3 ? CHISELED : y == F + 3 ? WATER : null;
                }
                return null;
            }
            if (y == GROUND) {
                return Math.abs(dx) <= 1 || Math.abs(dz) <= 1 ? POLISHED : GRASS;
            }
            boolean bush = Math.abs(Math.abs(dx) - 6) <= 0 && Math.abs(Math.abs(dz) - 6) <= 0;
            if (y == F && bush) {
                return Blocks.FLOWERING_AZALEA.defaultBlockState();
            }
            boolean lamp = Math.abs(dx) == 3 && Math.abs(dz) == 3;
            if (lamp) {
                return y == F ? BLACK_BRICKS : y < F + 3 ? BLACK_WALL : y == F + 3 ? LANTERN : null;
            }
            if (y == F && hash(lx, y, z) < 0.12D && Math.abs(dx) > 1 && Math.abs(dz) > 1) {
                return hash(lx, y + 1, z) < 0.5D ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.ALLIUM.defaultBlockState();
            }
            return y > GROUND ? AIR : null;
        }, this.detail);
        // a round tower at each corner, with a copper cone
        int[][] corners = {{x0, z0}, {x0, z1}, {x1, z0}, {x1, z1}};
        for (int i = 0; i < corners.length; i++) {
            int[] c = corners[i];
            this.roundTower(m, c[0], c[1], 5.5D, F + 30, 16, true, Math.atan2(zc - c[1], mx - c[0]));
            if (i == 3) {
                this.chests.add(new Chest(new BlockPos(m * (c[0] - 2), F, c[1] - 2), Direction.NORTH, loot("chests/stronghold_corridor")));
            }
        }
    }

    /**
     * A round tower centred at frame-x {@code lx}, z {@code cz}: its wall with slits, floors inside every ten blocks and a
     * ladder, and a cone on it (copper or slate) {@code cone} high.
     */
    private void roundTower(int m, int lx, int cz, double radius, int top, int cone, boolean copper, double door) {
        int r = (int) Math.ceil(radius) + 1;
        this.addM(m, lx - r, F - 1, cz - r, lx + r, top, cz + r, (x, y, z) -> {
            double rr = Math.sqrt((x - lx) * (x - lx) + (z - cz) * (z - cz));
            if (rr > radius) {
                return null;
            }
            if (rr < radius - 1.2D) {
                return null;
            }
            double a = Math.atan2(z - cz, x - lx);
            if (Math.floorMod(y - F, 10) >= 3 && Math.floorMod(y - F, 10) <= 6 && Math.abs(Math.sin(2.0D * a)) < 0.2D && y > F + 6) {
                return this.glassA;
            }
            return y == top ? BLACK_BRICKS : stone(x, y, z);
        }, this.mass2);
        this.addM(m, lx - r, F, cz - r, lx + r, top - 1, cz + r, (x, y, z) -> {
            double rr = Math.sqrt((x - lx) * (x - lx) + (z - cz) * (z - cz));
            if (rr >= radius - 1.2D) {
                return null;
            }
            int ix = (int) Math.floor(radius - 1.2D);
            if (x == lx + ix && z == cz) {
                return ladder(mirror(m, Direction.WEST));
            }
            if (y == top - 1 || (y > F + 1 && Math.floorMod(y - F + 1, 10) == 0)) {
                return y == top - 1 ? BLACK_BRICKS : POLISHED;
            }
            return AIR;
        }, this.carve2);
        if (!Double.isNaN(door)) {
            // a pointed door in its wall, toward {@code door}
            this.addM(m, lx - r, F, cz - r, lx + r, F + 5, cz + r, (x, y, z) -> {
                double rr = Math.sqrt((x - lx) * (x - lx) + (z - cz) * (z - cz));
                if (rr < radius - 1.5D || rr > radius + 0.5D) {
                    return null;
                }
                double a = Math.abs(Math.atan2(Math.sin(Math.atan2(z - cz, x - lx) - door), Math.cos(Math.atan2(z - cz, x - lx) - door)));
                double half = 1.6D / radius;
                return a < half && y < F + 3 + Math.round((half - a) * radius * 1.2D) ? AIR : null;
            }, this.carve2);
        }
        this.addM(m, lx - r - 1, top + 1, cz - r - 1, lx + r + 1, top + cone + 1, cz + r + 1, (x, y, z) -> {
            double rr = Math.sqrt((x - lx) * (x - lx) + (z - cz) * (z - cz));
            int k = y - (top + 1);
            double edge = (radius + 1.0D) * (1.0D - k / (double) cone);
            if (k > cone) {
                return null;
            }
            if (rr > edge) {
                return k == cone && x == lx && z == cz ? ROD : null;
            }
            if (rr < edge - 1.3D && k > 0) {
                return null;
            }
            if (copper) {
                return hash(x, y, z) < 0.25D ? COPPER2 : COPPER;
            }
            return roof(x, y, z);
        }, this.mass2);
    }

    // ---------------------------------------------------------------------
    // The library
    // ---------------------------------------------------------------------

    private void library(int m) {
        int x0 = this.xT;
        int x1 = this.xT + 32;
        int z0 = this.zc - 12;
        int z1 = this.zc + 12;
        int zc = this.zc;
        this.addM(m, x0, F - 1, z0, x1, F + 24, z1, (lx, y, z) -> {
            boolean longWall = z == z0 || z == z1 || z == z0 + 1 || z == z1 - 1;
            if (longWall && lx > x0 + 2 && lx < x1 - 2 && lancet(Math.abs(Math.floorMod(lx, 6) - 2.5D), 1.5D, y, F + 8, F + 18)) {
                return z == z0 || z == z1 ? this.glass(lx, y) : AIR;
            }
            return stone(lx, y, z);
        }, this.mass);
        this.addM(m, x0, F + 25, z0 - 2, x1 + 1, F + 39, z1 + 2, (lx, y, z) -> {
            int k = y - (F + 25);
            int az = Math.abs(z - zc);
            if (k > 14 - az) {
                return null;
            }
            if (k == 14 - az) {
                return az == 0 ? BLACK_BRICKS : roof(lx, y, z);
            }
            return az == 14 || lx == x1 + 1 ? BLACK_BRICKS : roof(lx, y, z);
        }, this.mass);
        this.addM(m, x0 + 1, F, z0 + 2, x1 - 1, F + 23, z1 - 2, (lx, y, z) -> {
            double t = (z - zc) / 11.5D;
            return y < F + 16 + 6.0D * Math.sqrt(Math.max(0.0D, 1.0D - t * t)) ? AIR : null;
        }, this.carve);
        // the floor of dark wood with a border, a runner down the middle
        this.addM(m, x0 + 1, F - 1, z0 + 2, x1 - 1, F, z1 - 2, (lx, y, z) -> {
            if (y == F) {
                return Math.abs(z - zc) <= 1 && lx > x0 + 3 && lx < x1 - 3 ? this.carpet : null;
            }
            return lx == x0 + 1 || lx == x1 - 1 || z == z0 + 2 || z == z1 - 2 ? POLISHED : PLANKS;
        }, this.detail);
        // shelves: along the long walls, two tiers with a balcony between; stacks out from the walls below; ladders up
        this.addM(m, x0 + 1, F, z0 + 2, x1 - 1, F + 13, z1 - 2, (lx, y, z) -> {
            boolean wallSide = z == z0 + 2 || z == z1 - 2;
            int az = Math.abs(z - zc);
            boolean windowCol = lancet(Math.abs(Math.floorMod(lx, 6) - 2.5D), 1.5D, F + 8, F + 8, F + 18);
            // the balcony
            if (y == F + 6 && az >= 7) {
                return PLANKS;
            }
            if (y == F + 7 && az == 7) {
                return FENCE;
            }
            if (lx == x0 + 1 && az == 6 && y < F + 6) {
                return ladder(mirror(m, Direction.EAST));
            }
            if (wallSide && y < F + 6 && lx > x0 + 1) {
                return BOOKS;
            }
            if (wallSide && y > F + 6 && y < F + 13 && !windowCol) {
                return BOOKS;
            }
            int stack = Math.floorMod(lx - x0 - 5, 5);
            if (stack == 0 && lx > x0 + 4 && lx < x1 - 3 && az >= 7 && az <= 9 && y < F + 4) {
                return BOOKS;
            }
            return null;
        }, this.detail);
        // reading tables down the middle with candles, a lectern at each end
        for (int lx = x0 + 5; lx + 4 <= x1 - 5; lx += 7) {
            for (int s = -1; s <= 1; s += 2) {
                int tz = zc + s * 3;
                int start = lx;
                this.addM(m, lx, F, tz, lx + 3, F + 1, tz, (x, y, z) -> {
                    if (y == F) {
                        return TABLE;
                    }
                    return (x - start) % 3 == 1 ? candles(1 + Math.floorMod(x, 3)) : null;
                }, this.detail);
            }
        }
        this.addM(m, x0 + 3, F, zc, x0 + 3, F, zc, (x, y, z) ->
                Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, mirror(m, Direction.EAST)), this.detail);
        // soul lanterns on chains down the middle
        for (int lx = x0 + 6; lx <= x1 - 4; lx += 8) {
            this.addM(m, lx, F + 14, zc, lx, F + 21, zc, (x, y, z) -> y == F + 14 ? SOUL_HANGING : CHAIN, this.detail);
        }
        for (int k = 0; k < 3; k++) {
            int lx = x0 + 7 + k * 10;
            this.chests.add(new Chest(new BlockPos(m * lx, F, z0 + 3), Direction.SOUTH, loot("chests/stronghold_library")));
        }
        // the round tower at its end, with a slate spire and an open room at the top
        int tx = x1 + 7;
        this.roundTower(m, tx, zc, 8.5D, F + 58, 30, false, Double.NaN);
        this.addM(m, tx - 9, F + 48, zc - 9, tx + 9, F + 55, zc + 9, (lx, y, z) -> {
            double rr = Math.sqrt((lx - tx) * (lx - tx) + (z - zc) * (z - zc));
            if (rr > 8.5D || rr < 7.0D) {
                return null;
            }
            double a = Math.atan2(z - zc, lx - tx);
            return Math.abs(Math.sin(4.0D * a)) > 0.38D && y < F + 54 ? AIR : null;
        }, this.carve2);
        this.addM(m, x1 - 2, F, zc - 2, x1 + 1, F + 7, zc + 2, (lx, y, z) ->
                y < F + 5 + Math.round((2.5D - Math.abs(z - this.zc)) * 1.2D) ? AIR : null, this.carve2);
    }

    // ---------------------------------------------------------------------
    // The plaza and the way down to the arrival
    // ---------------------------------------------------------------------

    private void plaza() {
        int zS = this.zS;
        int pz0 = zS + 3;
        int pz1 = zS + 26;
        this.add(-30, GROUND, pz0, 30, GROUND + 1, pz1, (x, y, z) -> {
            if (y == GROUND + 1) {
                return AIR;
            }
            int ax = Math.abs(x);
            if (ax == 30 || z == pz0 || z == pz1) {
                return TILES;
            }
            if (ax <= 3) {
                return ax == 3 ? BLACK_BRICKS : POLISHED;
            }
            return ((x >> 1) + (z >> 1) & 1) == 0 ? POLISHED : BRICKS;
        }, this.detail);
        this.add(-3, GROUND, pz1 + 1, 3, GROUND + 1, ARRIVAL.getZ() + 4, (x, y, z) -> {
            if (y == GROUND + 1) {
                return AIR;
            }
            return Math.abs(x) == 3 ? TILES : POLISHED;
        }, this.detail);
        // obelisks on the plaza, lamps along the way
        for (int s = -1; s <= 1; s += 2) {
            for (int oz : new int[]{pz0 + 7, pz0 + 17}) {
                int ox = s * 18;
                this.add(ox - 1, GROUND + 1, oz - 1, ox + 1, GROUND + 9, oz + 1, (x, y, z) -> {
                    boolean mid = x == ox && z == oz;
                    if (y == GROUND + 1) {
                        return CHISELED;
                    }
                    if (!mid) {
                        return null;
                    }
                    return y < GROUND + 8 ? BLACK_BRICKS : y == GROUND + 8 ? GILDED : SOUL_LANTERN;
                }, this.detail);
            }
            for (int lz = pz1 + 4; lz < ARRIVAL.getZ() - 4; lz += 8) {
                int lx = s * 5;
                this.add(lx, GROUND + 1, lz, lx, GROUND + 4, lz, (x, y, z) -> y == GROUND + 1 ? BLACK_BRICKS : y < GROUND + 4 ? BLACK_WALL : LANTERN, this.detail);
            }
        }
        // the arrival: a ring of carved stone, soul fires at its four points
        int az = ARRIVAL.getZ();
        this.add(-6, GROUND, az - 6, 6, GROUND + 1, az + 6, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (z - az) * (z - az));
            if (y == GROUND + 1) {
                boolean point = Math.abs(x) == 3 && Math.abs(z - az) == 3; // on the diagonals, clear of the way
                return point ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : rr <= 4.5D ? AIR : null;
            }
            if (rr > 4.5D) {
                return null;
            }
            if (rr >= 3.5D) {
                return CHISELED;
            }
            return rr < 1.0D ? GILDED : POLISHED;
        }, this.detail);
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(path));
    }
}
