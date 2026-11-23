package com.marco.otherside.worldgen.castle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The Void Castle (1.45.0): an island of cracked, spiked stone floating in the void, and on it a castle grown like a
 * favela, hundreds of rooms piled on one another, laid out from the world's seed.
 *
 * <p>The castle stands on a grid of cells ({@link #C} blocks, a wall line between each) and storeys ({@link #H}
 * blocks, a floor between each), highest in the middle and falling towards the edge, with lone towers sticking up.
 * Each storey is packed with rooms of one to many cells, each its own kind (bedrooms, dormitories, kitchens, store
 * rooms, dining rooms, libraries, chapels, pillared galleries, wide corridors and tight winding passages) and its own
 * stone, so the walls are a patchwork. The rooms of a storey open into one another through doors, the storeys are
 * joined by ladders in shafts, and every room can be walked to from the gate. A tall avenue runs from the gate to a
 * great hall with a throne in the middle; the roofs are terraces with parapets, chimneys and pointed spires.</p>
 *
 * <p>The plan is a list of {@link Piece}s laid in order; a chunk only lays the pieces that reach into it (kept in an
 * index by chunk), so the castle, however big, is generated chunk by chunk like any terrain.</p>
 */
public final class CastlePlan {

    /** The island's top, and the level of the castle's ground floor blocks. */
    public static final int GROUND = 63;
    /** The first air over the ground floor. */
    public static final int F = 64;
    /** A cell: a wall line every C blocks, C - 1 blocks of room between. */
    public static final int C = 6;
    /** A storey: a floor every H blocks, H - 1 blocks of air between. */
    public static final int H = 6;
    /** Cells on a side of the grid. */
    public static final int N = 36;
    /** The most storeys a column can have. */
    public static final int KMAX = 16;
    /** The grid's west (and north) wall line. */
    public static final int X0 = -(N * C) / 2 - 3;
    public static final int Z0 = X0;
    /** The column of the avenue and the middle of the great hall. */
    public static final int IC = N / 2;
    public static final int JC = N / 2 - 1;
    /** The grid's south wall line, where the gate opens. */
    public static final int ZGATE = Z0 + N * C;
    /** Where travellers arrive (and stand), on a ring at the end of the way to the gate. */
    public static final BlockPos ARRIVAL = new BlockPos(0, F, ZGATE + 34);

    public enum Kind {
        BEDROOM, QUARTERS, KITCHEN, STORAGE, DINING, LIBRARY, CHAPEL, GALLERY, CORRIDOR, NARROW, HALL, AVENUE
    }

    public record Chest(BlockPos pos, Direction facing, ResourceKey<LootTable> loot) {
    }

    /** A room: a box of cells on one storey (two for the hall and the avenue), its kind, its stone and its cloth. */
    public static final class Room {
        public final int id;
        public final int i0;
        public final int j0;
        public final int i1;
        public final int j1;
        public final int k0;
        public final int k1;
        Kind kind;
        final int palette;
        final int cloth;
        final Set<Long> reserved = new HashSet<>();
        final Set<Long> open = new HashSet<>();
        final List<Long> middle = new ArrayList<>();
        final List<Chest> chests = new ArrayList<>();

        Room(int id, int i0, int j0, int i1, int j1, int k0, int k1, Kind kind, int palette, int cloth) {
            this.id = id;
            this.i0 = i0;
            this.j0 = j0;
            this.i1 = i1;
            this.j1 = j1;
            this.k0 = k0;
            this.k1 = k1;
            this.kind = kind;
            this.palette = palette;
            this.cloth = cloth;
        }

        public Kind kind() {
            return this.kind;
        }

        /** The room's inside, wall to wall (x0..x1, z0..z1). */
        public int x0() {
            return X0 + this.i0 * C + 1;
        }

        public int x1() {
            return X0 + (this.i1 + 1) * C - 1;
        }

        public int z0() {
            return Z0 + this.j0 * C + 1;
        }

        public int z1() {
            return Z0 + (this.j1 + 1) * C - 1;
        }

        /** The floor's blocks (the first air is one above). */
        public int floorY() {
            return F - 1 + this.k0 * H;
        }

        /** The ceiling's blocks. */
        public int ceilY() {
            return F - 1 + (this.k1 + 1) * H;
        }

        public boolean tall() {
            return this.k1 > this.k0;
        }

        public int cells() {
            return (this.i1 - this.i0 + 1) * (this.j1 - this.j0 + 1);
        }

        boolean inside(int x, int z) {
            return x >= this.x0() && x <= this.x1() && z >= this.z0() && z <= this.z1();
        }
    }

    private static volatile CastlePlan cached;

    private final long seed;
    private final List<Piece> pieces = new ArrayList<>();
    private final Map<Long, List<Piece>> index = new HashMap<>();
    private final List<Chest> chests = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();
    private final int[][] h = new int[N][N];
    private final int[] grid = new int[KMAX * N * N];
    private final Map<Long, BlockState> decor = new HashMap<>();
    private final BlockState glassA;
    private final BlockState glassB;
    private final double p1;
    private final double p2;
    private final double p3;
    private int spikes;
    private int ladders;
    private int doors;
    private int highest;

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
        BlockState[] glass = {Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(),
                Blocks.BLUE_STAINED_GLASS.defaultBlockState(), Blocks.CYAN_STAINED_GLASS.defaultBlockState(),
                Blocks.YELLOW_STAINED_GLASS.defaultBlockState(), Blocks.RED_STAINED_GLASS.defaultBlockState(),
                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), Blocks.ORANGE_STAINED_GLASS.defaultBlockState()};
        int a = r.nextInt(glass.length);
        this.glassA = glass[a];
        this.glassB = glass[(a + 1 + r.nextInt(glass.length - 1)) % glass.length];
        this.p1 = r.nextDouble() * Math.PI * 2.0D;
        this.p2 = r.nextDouble() * Math.PI * 2.0D;
        this.p3 = r.nextDouble() * Math.PI * 2.0D;
        java.util.Arrays.fill(this.grid, -1);

        this.heights(r);
        this.packRooms(r);
        UnionFind uf = new UnionFind(this.rooms.size());
        this.doors(r, uf);
        this.gateAndSideDoors(r);
        this.ladders(r, uf);
        for (Room rm : this.rooms) {
            if (rm.kind == Kind.NARROW) {
                this.narrowPath(rm, r);
            }
        }
        for (Room rm : this.rooms) {
            this.furnish(rm, r);
            this.chests.addAll(rm.chests);
        }

        this.island(r);
        this.add(X0 - 1, F - 1, Z0 - 1, X0 + N * C + 1, F - 1 + KMAX * H + 3, Z0 + N * C + 1, this::warrenAt);
        this.roofs(r);
        this.plaza();

        for (Piece p : this.pieces) {
            for (int cx = p.x0() >> 4; cx <= p.x1() >> 4; cx++) {
                for (int cz = p.z0() >> 4; cz <= p.z1() >> 4; cz++) {
                    this.index.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(p);
                }
            }
        }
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

    public List<Room> rooms() {
        return this.rooms;
    }

    /** The great hall in the middle (the throne at its north end). */
    public Room hall() {
        return this.rooms.get(0);
    }

    /** The avenue from the gate to the hall. */
    public Room avenue() {
        return this.rooms.get(1);
    }

    /** The storeys of the highest column. */
    public int highest() {
        return this.highest;
    }

    public int spikes() {
        return this.spikes;
    }

    public int ladders() {
        return this.ladders;
    }

    public int doors() {
        return this.doors;
    }

    /** Storeys over a cell (0: no castle there). */
    public int storeys(int i, int j) {
        return i < 0 || j < 0 || i >= N || j >= N ? 0 : this.h[i][j];
    }

    /** A short mark of this castle's shape, the same for the same seed. */
    public String signature() {
        int sum = 0;
        for (int[] row : this.h) {
            for (int v : row) {
                sum = sum * 31 + v;
            }
        }
        return this.rooms.size() + "/" + this.highest + "/" + sum;
    }

    public Map<Kind, Integer> kinds() {
        Map<Kind, Integer> out = new EnumMap<>(Kind.class);
        for (Room rm : this.rooms) {
            out.merge(rm.kind, 1, Integer::sum);
        }
        return out;
    }

    // ---------------------------------------------------------------------
    // Laying it down
    // ---------------------------------------------------------------------

    private List<Piece> near(int x, int z) {
        return this.index.getOrDefault(ChunkPos.asLong(x >> 4, z >> 4), List.of());
    }

    /** What the plan puts at a place (the last piece there that says something), or null: the void. */
    @Nullable
    public BlockState blockAt(int x, int y, int z) {
        List<Piece> here = this.near(x, z);
        for (int i = here.size() - 1; i >= 0; i--) {
            Piece p = here.get(i);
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
        for (Piece p : this.near(x, z)) {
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

    /** Lays every piece that reaches into {@code chunk}. Walls, fences, bars and water are marked to settle afterwards. */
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
        for (Piece p : this.index.getOrDefault(cp.toLong(), List.of())) {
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

    private void add(int xa, int ya, int za, int xb, int yb, int zb, Piece.Fill fill) {
        this.pieces.add(Piece.of(xa, ya, za, xb, yb, zb, fill));
    }

    // ---------------------------------------------------------------------
    // Materials
    // ---------------------------------------------------------------------

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState POLISHED = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    private static final BlockState BLACK_BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState BLACK = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_CHISELED = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState GILDED = Blocks.GILDED_BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_WALL = Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
    private static final BlockState COPPER = Blocks.OXIDIZED_CUT_COPPER.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState LANTERN_HANGING = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState SOUL_HANGING = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState();
    private static final BlockState BOOKS = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState TABLE = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();

    /**
     * A room's inner wall (since 1.46.0 the castle's walls have two layers: a room's own wall inside, in its own stone or wood,
     * and the black stone shell outside, see {@link #shell}): mostly the first block, some of the other two, the posts at its
     * corners and the band at each floor.
     */
    private record Palette(BlockState wall, BlockState wall2, BlockState wall3, BlockState post, BlockState band) {
        BlockState at(int x, int y, int z) {
            double v = hash(x, y, z);
            return v < 0.08D ? this.wall2 : v < 0.14D ? this.wall3 : this.wall;
        }
    }

    private static final Palette[] PALETTES = {
            /* 0 */ new Palette(BRICKS, CRACKED, TILES, BLACK, POLISHED),
            /* 1 */ new Palette(BLACK_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), BLACK, BLACK_CHISELED, POLISHED),
            /* 2 */ new Palette(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                    Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), POLISHED, Blocks.POLISHED_ANDESITE.defaultBlockState()),
            /* 3 */ new Palette(Blocks.TUFF_BRICKS.defaultBlockState(), Blocks.POLISHED_TUFF.defaultBlockState(),
                    Blocks.CHISELED_TUFF_BRICKS.defaultBlockState(), POLISHED, Blocks.CHISELED_TUFF.defaultBlockState()),
            /* 4 */ new Palette(Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState(), BLACK, POLISHED),
            /* 5 */ new Palette(Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.DARK_OAK_PLANKS.defaultBlockState(),
                    Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), Blocks.DARK_OAK_LOG.defaultBlockState(),
                    Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()),
            /* 6 */ new Palette(Blocks.OAK_PLANKS.defaultBlockState(), Blocks.STRIPPED_OAK_WOOD.defaultBlockState(),
                    Blocks.BIRCH_PLANKS.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()),
            /* 7 */ new Palette(Blocks.BRICKS.defaultBlockState(), Blocks.MUD_BRICKS.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                    Blocks.DARK_OAK_LOG.defaultBlockState(), Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState()),
            /* 8 */ new Palette(Blocks.CALCITE.defaultBlockState(), Blocks.DIORITE.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(),
                    Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()),
            /* 9 */ new Palette(Blocks.MANGROVE_PLANKS.defaultBlockState(), Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState(),
                    Blocks.MUD_BRICKS.defaultBlockState(), Blocks.MANGROVE_LOG.defaultBlockState(), Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState()),
    };

    /** Which inner walls each kind of room may have: homely wood and plaster in bedrooms, brick in kitchens, rock in the tight passages. */
    private static final Map<Kind, int[]> INNER = new EnumMap<>(Map.ofEntries(
            Map.entry(Kind.BEDROOM, new int[]{6, 5, 8, 9, 7}),
            Map.entry(Kind.QUARTERS, new int[]{6, 5, 8, 2}),
            Map.entry(Kind.KITCHEN, new int[]{7, 2, 4, 8}),
            Map.entry(Kind.STORAGE, new int[]{4, 5, 2, 6}),
            Map.entry(Kind.DINING, new int[]{5, 7, 9, 8, 6}),
            Map.entry(Kind.LIBRARY, new int[]{5, 9, 6}),
            Map.entry(Kind.CHAPEL, new int[]{8, 2, 0}),
            Map.entry(Kind.GALLERY, new int[]{2, 3, 8, 0}),
            Map.entry(Kind.CORRIDOR, new int[]{2, 3, 0, 4, 8}),
            Map.entry(Kind.NARROW, new int[]{0, 2, 3, 4, 1}),
            Map.entry(Kind.HALL, new int[]{0, 1}),
            Map.entry(Kind.AVENUE, new int[]{0, 1})));

    /** The shell: black stone outside every wall, dirtier and rougher low down, with a polished band at each floor. */
    private static final BlockState BLACKSTONE = Blocks.BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_CRACKED = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();

    /** Whether the castle stands at a grid place on storey {@code k}: in a room's cell, or on a wall line or corner of one. */
    private boolean occupied(int gx, int gz, int k) {
        int i = Math.floorDiv(gx, C);
        int j = Math.floorDiv(gz, C);
        boolean onX = Math.floorMod(gx, C) == 0;
        boolean onZ = Math.floorMod(gz, C) == 0;
        if (!onX && !onZ) {
            return this.room(i, j, k) >= 0;
        }
        if (!onZ) {
            return this.room(i - 1, j, k) >= 0 || this.room(i, j, k) >= 0;
        }
        if (!onX) {
            return this.room(i, j - 1, k) >= 0 || this.room(i, j, k) >= 0;
        }
        return this.room(i - 1, j - 1, k) >= 0 || this.room(i, j - 1, k) >= 0 || this.room(i - 1, j, k) >= 0 || this.room(i, j, k) >= 0;
    }

    /** Whether a place is in the castle (at a floor line, the storey below counts too: its roof). */
    private boolean built(int gx, int gz, int k, int ly) {
        return this.occupied(gx, gz, k) || ly == 0 && this.occupied(gx, gz, k - 1);
    }

    /**
     * The outer layer of the walls: one block outside the castle all round, at every storey and round every roof. A window or door
     * in the wall behind is left open (so they sit back in the wall).
     */
    @Nullable
    private BlockState shell(int gx, int gz, int k, int ly, int x, int y, int z) {
        boolean near = false;
        boolean side = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && this.built(gx + dx, gz + dz, k, ly)) {
                    near = true;
                    if (dx == 0 || dz == 0) {
                        side = true;
                        BlockState behind = this.warrenAt(x + dx, y, z + dz);
                        if (behind == null || !behind.canOcclude()) {
                            return AIR;
                        }
                    }
                }
            }
        }
        if (!near) {
            return null;
        }
        if (ly == 0 || !side) {
            return BLACK;
        }
        // rough and dirty at the foot, cleaner bricks up high
        double t = Math.min(1.0D, (y - F) / 30.0D);
        double v = hash(x, y, z) + (hash(x >> 1, y >> 1, z >> 1) - 0.5D) * 0.3D;
        if (v < 0.45D - t * 0.4D) {
            return BLACKSTONE;
        }
        if (v < 0.55D - t * 0.4D) {
            return BLACK_CRACKED;
        }
        return hash(x, y + 7, z) < 0.004D ? GILDED : BLACK_BRICKS;
    }

    /** A roof's top: black stone and dark tiles. */
    private static BlockState roofAt(int x, int z) {
        return hash(x, 3, z) < 0.25D ? BLACKSTONE : TILES;
    }

    private static final Block[][] CLOTH = {
            {Blocks.RED_BED, Blocks.RED_CARPET}, {Blocks.PURPLE_BED, Blocks.PURPLE_CARPET}, {Blocks.BLUE_BED, Blocks.BLUE_CARPET},
            {Blocks.GREEN_BED, Blocks.GREEN_CARPET}, {Blocks.BROWN_BED, Blocks.BROWN_CARPET}, {Blocks.GRAY_BED, Blocks.GRAY_CARPET},
            {Blocks.CYAN_BED, Blocks.CYAN_CARPET}, {Blocks.BLACK_BED, Blocks.BLACK_CARPET}};

    private static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    private static BlockState ladder(Direction facing) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
    }

    private static BlockState chair(Direction back) {
        return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back);
    }

    private static BlockState dripstone(Direction tip) {
        return Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, tip)
                .setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP);
    }

    /** A number in [0, 1) for a place, always the same. */
    static double hash(int x, int y, int z) {
        long v = x * 3129871L ^ z * 116129781L ^ y * 9180193L;
        v = v * v * 42317861L + v * 11L;
        v ^= v >>> 29;
        return ((v >>> 16) & 0xFFFFFF) / (double) 0x1000000;
    }

    private static double wave(double x, double z) {
        return Math.sin(x * 0.11D + Math.cos(z * 0.07D) * 2.0D) * 0.5D + Math.sin(z * 0.13D - x * 0.05D) * 0.5D;
    }

    /** Stained glass in leaded rows: mostly the first colour, every third row and the tips the second. */
    private BlockState glass(int u, int y) {
        return Math.floorMod(y, 3) == 0 || Math.floorMod(u + y, 5) == 0 ? this.glassB : this.glassA;
    }

    private static long key(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    private static long tile(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    private static boolean passable(@Nullable BlockState s) {
        return s == null || s.isAir() || s.is(Blocks.LADDER)
                || s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                || s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Axis.Y) < 0.1D;
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(path));
    }

    // ---------------------------------------------------------------------
    // The grid: how many storeys each cell has, and the rooms on them
    // ---------------------------------------------------------------------

    private int room(int i, int j, int k) {
        if (i < 0 || j < 0 || i >= N || j >= N || k < 0 || k >= KMAX) {
            return -1;
        }
        return this.grid[(k * N + j) * N + i];
    }

    private void heights(Random r) {
        int maxH = 9 + r.nextInt(3);
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                double dx = i - IC;
                double dz = j - JC;
                double d = Math.sqrt(dx * dx + dz * dz);
                double a = Math.atan2(dz, dx);
                double rad = 13.0D + 2.4D * Math.sin(3.0D * a + this.p1) + 1.4D * Math.sin(5.0D * a + this.p2) + 0.8D * Math.sin(9.0D * a + this.p3);
                if (d > rad) {
                    continue;
                }
                double e = d / rad;
                double base = 1.0D + (maxH - 1) * Math.pow(1.0D - e, 0.85D);
                double noise = 1.4D * Math.sin(i * 0.8D + this.p2) * Math.cos(j * 0.7D + this.p3) + (hash(i, 7, j) - 0.5D) * 2.2D;
                this.h[i][j] = Math.max(1, Math.min(KMAX - 4, (int) Math.round(base + noise)));
            }
        }
        // lone towers sticking up out of the roofs
        int towers = 12 + r.nextInt(8);
        for (int t = 0; t < towers; t++) {
            int i = r.nextInt(N);
            int j = r.nextInt(N);
            if (this.h[i][j] > 0) {
                this.h[i][j] = Math.min(KMAX - 1, this.h[i][j] + 3 + r.nextInt(5));
            }
        }
        // the great hall and the avenue to it, and the gatehouse over the gate
        for (int i = IC - 2; i <= IC + 2; i++) {
            for (int j = JC - 2; j <= JC + 1; j++) {
                this.h[i][j] = Math.max(this.h[i][j], 3);
            }
        }
        for (int j = JC + 2; j < N; j++) {
            this.h[IC][j] = Math.max(this.h[IC][j], 2);
        }
        this.h[IC][N - 1] = Math.max(this.h[IC][N - 1], 4);
        for (int[] row : this.h) {
            for (int v : row) {
                this.highest = Math.max(this.highest, v);
            }
        }
    }

    private Room addRoom(int i0, int j0, int i1, int j1, int k0, int k1, Kind kind, Random r) {
        int[] choice = INNER.get(kind);
        int pal = choice[r.nextInt(choice.length)];
        Room rm = new Room(this.rooms.size(), i0, j0, i1, j1, k0, k1, kind, pal, r.nextInt(CLOTH.length));
        this.rooms.add(rm);
        for (int k = k0; k <= k1; k++) {
            for (int i = i0; i <= i1; i++) {
                for (int j = j0; j <= j1; j++) {
                    this.grid[(k * N + j) * N + i] = rm.id;
                }
            }
        }
        return rm;
    }

    private boolean fits(int i0, int j0, int w, int d, int k) {
        if (i0 < 0 || j0 < 0 || i0 + w > N || j0 + d > N) {
            return false;
        }
        for (int i = i0; i < i0 + w; i++) {
            for (int j = j0; j < j0 + d; j++) {
                if (k >= this.h[i][j] || this.room(i, j, k) >= 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Kind pick(Random r, Object... weighted) {
        double total = 0.0D;
        for (int n = 1; n < weighted.length; n += 2) {
            total += (Double) weighted[n];
        }
        double v = r.nextDouble() * total;
        for (int n = 0; n < weighted.length; n += 2) {
            v -= (Double) weighted[n + 1];
            if (v < 0.0D) {
                return (Kind) weighted[n];
            }
        }
        return (Kind) weighted[0];
    }

    private static Kind kindFor(int w, int d, Random r) {
        int lo = Math.min(w, d);
        int hi = Math.max(w, d);
        if (hi == 1) {
            return pick(r, Kind.BEDROOM, 0.4D, Kind.STORAGE, 0.3D, Kind.KITCHEN, 0.3D);
        }
        if (lo == 1 && hi == 2) {
            return pick(r, Kind.QUARTERS, 0.35D, Kind.KITCHEN, 0.15D, Kind.STORAGE, 0.1D, Kind.NARROW, 0.2D, Kind.CORRIDOR, 0.2D);
        }
        if (lo == 1) {
            return pick(r, Kind.NARROW, 0.5D, Kind.CORRIDOR, 0.5D);
        }
        if (hi == 2) {
            return pick(r, Kind.DINING, 0.3D, Kind.LIBRARY, 0.3D, Kind.CHAPEL, 0.15D, Kind.QUARTERS, 0.25D);
        }
        return pick(r, Kind.GALLERY, 0.35D, Kind.DINING, 0.22D, Kind.LIBRARY, 0.25D, Kind.CHAPEL, 0.18D);
    }

    private void packRooms(Random r) {
        this.addRoom(IC - 2, JC - 2, IC + 2, JC + 1, 0, 1, Kind.HALL, r);
        this.addRoom(IC, JC + 2, IC, N - 1, 0, 1, Kind.AVENUE, r);
        List<int[]> cells = new ArrayList<>();
        for (int k = 0; k < KMAX; k++) {
            cells.clear();
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < N; j++) {
                    if (k < this.h[i][j] && this.room(i, j, k) < 0) {
                        cells.add(new int[]{i, j});
                    }
                }
            }
            Collections.shuffle(cells, r);
            for (int[] c : cells) {
                if (this.room(c[0], c[1], k) >= 0) {
                    continue;
                }
                double s = r.nextDouble();
                int a;
                int b;
                if (s < 0.26D) {
                    a = 1;
                    b = 1;
                } else if (s < 0.46D) {
                    a = 2;
                    b = 1;
                } else if (s < 0.68D) {
                    a = 3 + r.nextInt(4);
                    b = 1;
                } else if (s < 0.82D) {
                    a = 2;
                    b = 2;
                } else if (s < 0.90D) {
                    a = 3;
                    b = 2;
                } else if (s < 0.95D) {
                    a = 3;
                    b = 3;
                } else {
                    a = 4 + r.nextInt(3);
                    b = 2;
                }
                if (r.nextBoolean()) {
                    int t = a;
                    a = b;
                    b = t;
                }
                boolean done = false;
                for (int w = a; w >= 1 && !done; w--) {
                    for (int d = b; d >= 1 && !done; d--) {
                        int[][] anchors = {{c[0], c[1]}, {c[0] - w + 1, c[1]}, {c[0], c[1] - d + 1}, {c[0] - w + 1, c[1] - d + 1}};
                        for (int[] an : anchors) {
                            if (this.fits(an[0], an[1], w, d, k)) {
                                this.addRoom(an[0], an[1], an[0] + w - 1, an[1] + d - 1, k, k, kindFor(w, d, r), r);
                                done = true;
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Doors within a storey, ladders between them
    // ---------------------------------------------------------------------

    private static final class UnionFind {
        final int[] parent;

        UnionFind(int n) {
            this.parent = new int[n];
            for (int i = 0; i < n; i++) {
                this.parent[i] = i;
            }
        }

        int find(int a) {
            while (this.parent[a] != a) {
                this.parent[a] = this.parent[this.parent[a]];
                a = this.parent[a];
            }
            return a;
        }

        boolean union(int a, int b) {
            int ra = this.find(a);
            int rb = this.find(b);
            if (ra == rb) {
                return false;
            }
            this.parent[ra] = rb;
            return true;
        }
    }

    private static boolean small(Kind k) {
        return k == Kind.BEDROOM || k == Kind.QUARTERS || k == Kind.KITCHEN || k == Kind.STORAGE || k == Kind.NARROW;
    }

    private void doors(Random r, UnionFind uf) {
        Map<Long, List<int[]>> edges = new LinkedHashMap<>();
        for (int k = 0; k < KMAX; k++) {
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < N; j++) {
                    int a = this.room(i, j, k);
                    if (a < 0 || this.rooms.get(a).k0 != k) {
                        continue;
                    }
                    for (int dir = 0; dir < 2; dir++) {
                        int b = dir == 0 ? this.room(i + 1, j, k) : this.room(i, j + 1, k);
                        if (b < 0 || b == a || this.rooms.get(b).k0 != k) {
                            continue;
                        }
                        long pair = ((long) Math.min(a, b) << 32) | Math.max(a, b);
                        edges.computeIfAbsent(pair, p -> new ArrayList<>()).add(new int[]{k, i, j, dir});
                    }
                }
            }
        }
        // the avenue opens into the great hall
        long main = ((long) 0 << 32) | 1;
        int[] gate = edges.remove(main).get(0);
        this.door(gate[0], gate[1], gate[2], gate[3], this.hall(), this.avenue());
        uf.union(0, 1);
        List<List<int[]>> pairs = new ArrayList<>(edges.values());
        Collections.shuffle(pairs, r);
        for (List<int[]> pair : pairs) {
            int[] e = pair.get(r.nextInt(pair.size()));
            int a = this.room(e[1], e[2], e[0]);
            int b = e[3] == 0 ? this.room(e[1] + 1, e[2], e[0]) : this.room(e[1], e[2] + 1, e[0]);
            if (uf.union(a, b) || r.nextFloat() < 0.14F) {
                this.door(e[0], e[1], e[2], e[3], this.rooms.get(a), this.rooms.get(b));
            }
        }
    }

    /** A door in the wall east of (dir 0) or south of (dir 1) cell (i, j) on storey k, from room a to room b. */
    private void door(int k, int i, int j, int dir, Room a, Room b) {
        boolean narrow = small(a.kind) || small(b.kind);
        int u0 = narrow ? 3 : 2;
        int u1 = narrow ? 3 : 4;
        int top = narrow ? 2 : 3;
        int y0 = F + k * H;
        for (int u = u0; u <= u1; u++) {
            int x;
            int z;
            if (dir == 0) {
                x = X0 + (i + 1) * C;
                z = Z0 + j * C + u;
                a.reserved.add(tile(x - 1, z));
                b.reserved.add(tile(x + 1, z));
            } else {
                x = X0 + i * C + u;
                z = Z0 + (j + 1) * C;
                a.reserved.add(tile(x, z - 1));
                b.reserved.add(tile(x, z + 1));
            }
            for (int y = y0; y <= y0 + top; y++) {
                this.decor.put(key(x, y, z), AIR);
            }
        }
        this.doors++;
    }

    /** Ways a ladder can stand in a cell: the post it leans on and the ladder, in the cell's own coordinates (1..5), facing away. */
    private static final int[][] LADDER_SPOTS = {{3, 1, 3, 2}, {3, 5, 3, 4}, {1, 3, 2, 3}, {5, 3, 4, 3}};
    private static final Direction[] LADDER_FACING = {Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST};

    private void ladders(Random r, UnionFind uf) {
        List<int[]> cand = new ArrayList<>();
        for (Room up : this.rooms) {
            if (up.k0 == 0) {
                continue;
            }
            for (int i = up.i0; i <= up.i1; i++) {
                for (int j = up.j0; j <= up.j1; j++) {
                    int low = this.room(i, j, up.k0 - 1);
                    if (low >= 0 && low != up.id) {
                        cand.add(new int[]{low, up.id, i, j});
                    }
                }
            }
        }
        Collections.shuffle(cand, r);
        // a tight passage can't take a ladder's post; climb out of it only when nothing else will do (it widens)
        cand.sort((p, q) -> Boolean.compare(this.rooms.get(p[0]).kind == Kind.NARROW, this.rooms.get(q[0]).kind == Kind.NARROW));
        for (int[] c : cand) {
            Room low = this.rooms.get(c[0]);
            Room up = this.rooms.get(c[1]);
            if (uf.find(low.id) != uf.find(up.id) || r.nextFloat() < 0.03F) {
                if (this.ladder(low, up, c[2], c[3], r)) {
                    uf.union(low.id, up.id);
                }
            }
        }
    }

    private boolean ladder(Room low, Room up, int i, int j, Random r) {
        // in a long room one cell wide the ladder goes against a side wall, out of the way down the middle
        int[] order;
        if (low.i0 == low.i1 && low.j1 > low.j0) {
            order = low.kind == Kind.AVENUE ? new int[]{2, 3} : new int[]{2, 3, 0, 1};
        } else if (low.j0 == low.j1 && low.i1 > low.i0) {
            order = new int[]{0, 1, 2, 3};
        } else {
            order = new int[]{0, 1, 2, 3};
        }
        int start = r.nextInt(2);
        for (int n = 0; n < order.length; n++) {
            int s = n < 2 && order.length > 2 || order.length == 2 ? order[(start + n) % 2] : order[n];
            int[] spot = LADDER_SPOTS[s];
            int px = X0 + i * C + spot[0];
            int pz = Z0 + j * C + spot[1];
            int lx = X0 + i * C + spot[2];
            int lz = Z0 + j * C + spot[3];
            if (low.reserved.contains(tile(px, pz)) || low.reserved.contains(tile(lx, lz)) || up.reserved.contains(tile(lx, lz))) {
                continue;
            }
            if (low.kind == Kind.NARROW) {
                low.kind = Kind.CORRIDOR;
            }
            BlockState post = PALETTES[low.palette].post;
            for (int y = low.floorY() + 1; y < up.floorY(); y++) {
                this.decor.put(key(px, y, pz), post);
                this.decor.put(key(lx, y, lz), ladder(LADDER_FACING[s]));
            }
            // through the floor above, leaning on it
            this.decor.put(key(lx, up.floorY(), lz), ladder(LADDER_FACING[s]));
            low.reserved.add(tile(px, pz));
            low.reserved.add(tile(lx, lz));
            up.reserved.add(tile(lx, lz));
            this.ladders++;
            return true;
        }
        return false;
    }

    private void gateAndSideDoors(Random r) {
        Room avenue = this.avenue();
        for (int x = -1; x <= 1; x++) {
            for (int y = F; y <= F + 3; y++) {
                this.decor.put(key(x, y, ZGATE), AIR);
            }
            this.decor.put(key(x, F + 4, ZGATE), BARS);
            avenue.reserved.add(tile(x, ZGATE - 1));
        }
        // a few small doors out onto the island from the ground floor
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                int a = this.room(i, j, 0);
                if (a < 2) {
                    continue;
                }
                if (this.room(i + 1, j, 0) < 0) {
                    out.add(new int[]{i, j, 0, 1});
                }
                if (this.room(i - 1, j, 0) < 0) {
                    out.add(new int[]{i, j, 0, -1});
                }
                if (this.room(i, j + 1, 0) < 0) {
                    out.add(new int[]{i, j, 1, 1});
                }
                if (this.room(i, j - 1, 0) < 0) {
                    out.add(new int[]{i, j, 1, -1});
                }
            }
        }
        Collections.shuffle(out, r);
        for (int n = 0; n < Math.min(8, out.size()); n++) {
            int[] o = out.get(n);
            Room rm = this.rooms.get(this.room(o[0], o[1], 0));
            int x;
            int z;
            int fx;
            int fz;
            if (o[2] == 0) {
                x = X0 + (o[3] > 0 ? o[0] + 1 : o[0]) * C;
                z = Z0 + o[1] * C + 3;
                fx = x - o[3];
                fz = z;
            } else {
                x = X0 + o[0] * C + 3;
                z = Z0 + (o[3] > 0 ? o[1] + 1 : o[1]) * C;
                fx = x;
                fz = z - o[3];
            }
            if (rm.reserved.contains(tile(fx, fz))) {
                continue;
            }
            for (int y = F; y <= F + 2; y++) {
                this.decor.put(key(x, y, z), AIR);
            }
            rm.reserved.add(tile(fx, fz));
            this.doors++;
        }
    }

    /** A tight passage's way: one block wide, wandering a little, with a branch to each door and ladder. */
    private void narrowPath(Room rm, Random r) {
        boolean alongX = rm.i1 - rm.i0 >= rm.j1 - rm.j0;
        int t0 = alongX ? rm.x0() : rm.z0();
        int t1 = alongX ? rm.x1() : rm.z1();
        int across0 = alongX ? rm.z0() : rm.x0();
        int[] at = new int[t1 - t0 + 1];
        int o = 2;
        for (int t = t0; t <= t1; t++) {
            int prev = o;
            if (r.nextFloat() < 0.18F) {
                o = Math.max(1, Math.min(3, o + (r.nextBoolean() ? 1 : -1)));
            }
            at[t - t0] = o;
            rm.open.add(alongX ? tile(t, across0 + o) : tile(across0 + o, t));
            rm.open.add(alongX ? tile(t, across0 + prev) : tile(across0 + prev, t));
        }
        for (long res : rm.reserved) {
            int x = BlockPos.getX(res);
            int z = BlockPos.getZ(res);
            int t = alongX ? x : z;
            int a = (alongX ? z : x) - across0;
            int to = at[Math.max(0, Math.min(at.length - 1, t - t0))];
            for (int s = Math.min(a, to); s <= Math.max(a, to); s++) {
                rm.open.add(alongX ? tile(t, across0 + s) : tile(across0 + s, t));
            }
        }
    }

    // ---------------------------------------------------------------------
    // The castle's blocks
    // ---------------------------------------------------------------------

    @Nullable
    private BlockState warrenAt(int x, int y, int z) {
        BlockState d = this.decor.get(key(x, y, z));
        if (d != null) {
            return d;
        }
        int gx = x - X0;
        int gz = z - Z0;
        int gy = y - (F - 1);
        if (gx < -1 || gz < -1 || gy < 0 || gx > N * C + 1 || gz > N * C + 1) {
            return null;
        }
        int k = gy / H;
        int ly = gy % H;
        if (k > KMAX) {
            return null;
        }
        if (!this.built(gx, gz, k, ly)) {
            BlockState s = this.shell(gx, gz, k, ly, x, y, z);
            if (s != null || gx < 0 || gz < 0 || gx > N * C || gz > N * C) {
                return s;
            }
        }
        int i = gx / C;
        int j = gz / C;
        int li = gx % C;
        int lj = gz % C;
        if (li != 0 && lj != 0) {
            return this.cellAt(i, j, k, ly, x, y, z);
        }
        if (li == 0 && lj != 0) {
            return this.lineAt(i - 1, j, i, j, k, ly, lj, x, y, z);
        }
        if (li != 0) {
            return this.lineAt(i, j - 1, i, j, k, ly, li, x, y, z);
        }
        return this.cornerAt(i, j, k, ly, x, y, z);
    }

    private BlockState cellAt(int i, int j, int k, int ly, int x, int y, int z) {
        int a = this.room(i, j, k);
        if (ly == 0) {
            int b = this.room(i, j, k - 1);
            if (a >= 0 && a == b) {
                return this.roomAir(this.rooms.get(a), x, y, z);
            }
            if (a >= 0) {
                return this.floor(this.rooms.get(a), x, z);
            }
            return b >= 0 ? roofAt(x, z) : null;
        }
        return a < 0 ? null : this.roomAir(this.rooms.get(a), x, y, z);
    }

    private static int owner(int... ids) {
        int best = -1;
        for (int id : ids) {
            if (id >= 0 && (best < 0 || id < best)) {
                best = id;
            }
        }
        return best;
    }

    @Nullable
    private BlockState lineAt(int ai, int aj, int bi, int bj, int k, int ly, int u, int x, int y, int z) {
        int a = this.room(ai, aj, k);
        int b = this.room(bi, bj, k);
        if (ly == 0) {
            int a1 = this.room(ai, aj, k - 1);
            int b1 = this.room(bi, bj, k - 1);
            if (a >= 0 && a == b && a == a1 && a == b1) {
                return this.roomAir(this.rooms.get(a), x, y, z);
            }
            if (a >= 0 && a == b) {
                return this.floor(this.rooms.get(a), x, z);
            }
            int o = owner(a, b, a1, b1);
            if (o < 0) {
                return null;
            }
            // a tall room's windows run on past its middle floor
            int tall = a >= 0 && a == a1 && b < 0 && b1 < 0 ? a : b >= 0 && b == b1 && a < 0 && a1 < 0 ? b : -1;
            if (tall >= 0) {
                BlockState w = this.window(this.rooms.get(tall), u, y);
                if (w != null) {
                    return w;
                }
            }
            return PALETTES[this.rooms.get(o).palette].band;
        }
        if (a >= 0 && a == b) {
            return this.roomAir(this.rooms.get(a), x, y, z);
        }
        if (a < 0 && b < 0) {
            // the edge of a roof: a parapet with merlons
            int a1 = this.room(ai, aj, k - 1);
            int b1 = this.room(bi, bj, k - 1);
            if (a1 >= 0 == b1 >= 0) {
                return null;
            }
            if (ly == 1) {
                return BLACK;
            }
            return ly == 2 && (u & 1) == 1 ? BLACK_BRICKS : null;
        }
        Room o = this.rooms.get(owner(a, b));
        if (a < 0 || b < 0) {
            BlockState w = this.window(o, u, y);
            if (w != null) {
                return w;
            }
        }
        return PALETTES[o.palette].at(x, y, z);
    }

    @Nullable
    private BlockState cornerAt(int i, int j, int k, int ly, int x, int y, int z) {
        int r00 = this.room(i - 1, j - 1, k);
        int r10 = this.room(i, j - 1, k);
        int r01 = this.room(i - 1, j, k);
        int r11 = this.room(i, j, k);
        boolean same = r00 >= 0 && r00 == r10 && r00 == r01 && r00 == r11;
        if (ly == 0) {
            int l00 = this.room(i - 1, j - 1, k - 1);
            int l10 = this.room(i, j - 1, k - 1);
            int l01 = this.room(i - 1, j, k - 1);
            int l11 = this.room(i, j, k - 1);
            if (same && r00 == l00 && r00 == l10 && r00 == l01 && r00 == l11) {
                return this.roomAir(this.rooms.get(r00), x, y, z);
            }
            if (same) {
                return this.floor(this.rooms.get(r00), x, z);
            }
            int o = owner(r00, r10, r01, r11, l00, l10, l01, l11);
            return o < 0 ? null : PALETTES[this.rooms.get(o).palette].band;
        }
        if (same) {
            return this.roomAir(this.rooms.get(r00), x, y, z);
        }
        int o = owner(r00, r10, r01, r11);
        if (o < 0) {
            int l00 = this.room(i - 1, j - 1, k - 1);
            int l10 = this.room(i, j - 1, k - 1);
            int l01 = this.room(i - 1, j, k - 1);
            int l11 = this.room(i, j, k - 1);
            int roofs = (l00 >= 0 ? 1 : 0) + (l10 >= 0 ? 1 : 0) + (l01 >= 0 ? 1 : 0) + (l11 >= 0 ? 1 : 0);
            if (roofs == 0 || roofs == 4 || ly > 2) {
                return null;
            }
            return ly == 1 ? BLACK : BLACK_BRICKS;
        }
        return PALETTES[this.rooms.get(o).palette].post;
    }

    /** Inside a room: air, but a tight passage's rock and a hall's pillars. */
    private BlockState roomAir(Room rm, int x, int y, int z) {
        if (rm.kind == Kind.NARROW) {
            int ly = y - rm.floorY();
            return ly >= 4 || !rm.open.contains(tile(x, z)) ? PALETTES[rm.palette].at(x, y, z) : AIR;
        }
        if (this.pillar(rm, x, z)) {
            return PALETTES[rm.palette].post;
        }
        return AIR;
    }

    /** Big rooms keep a pillar where four of their cells meet. */
    private boolean pillar(Room rm, int x, int z) {
        if (!(rm.kind == Kind.HALL || rm.kind == Kind.GALLERY || rm.kind == Kind.CHAPEL || rm.kind == Kind.LIBRARY)) {
            return false;
        }
        int gx = x - X0;
        int gz = z - Z0;
        if (gx % C != 0 || gz % C != 0) {
            return false;
        }
        int i = gx / C;
        int j = gz / C;
        return i > rm.i0 && i <= rm.i1 && j > rm.j0 && j <= rm.j1;
    }

    private BlockState floor(Room rm, int x, int z) {
        boolean check = (x + z & 1) == 0;
        return switch (rm.kind) {
            case BEDROOM, QUARTERS -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case LIBRARY -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case KITCHEN -> check ? Blocks.POLISHED_ANDESITE.defaultBlockState() : POLISHED;
            case STORAGE -> hash(x, 1, z) < 0.3D ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            case DINING -> check ? POLISHED : BLACK;
            case CHAPEL -> x == (rm.x0() + rm.x1()) / 2 ? BLACK_CHISELED : BLACK;
            case HALL, AVENUE -> hash(x, 2, z) < 0.03D ? GILDED : check ? POLISHED : BLACK;
            case GALLERY, CORRIDOR -> TILES;
            case NARROW -> PALETTES[rm.palette].at(x, F - 1, z);
        };
    }

    @Nullable
    private BlockState window(Room rm, int u, int y) {
        int ry = y - rm.floorY();
        int tall = rm.ceilY() - rm.floorY() - 1;
        return switch (rm.kind) {
            case HALL, AVENUE, CHAPEL, GALLERY -> u >= 2 && u <= 4 && ry >= 2 && ry <= tall - (u == 3 ? 1 : 2) ? this.glass(u, y) : null;
            case NARROW -> u == 3 && ry == 2 ? BARS : null;
            case STORAGE, KITCHEN -> u == 3 && (ry == 2 || ry == 3) ? BARS : null;
            default -> u == 3 && (ry == 2 || ry == 3) ? this.glassA : null;
        };
    }

    // ---------------------------------------------------------------------
    // Furnishing the rooms
    // ---------------------------------------------------------------------

    private boolean free(Room rm, int x, int z) {
        return rm.inside(x, z) && !rm.reserved.contains(tile(x, z)) && !this.pillar(rm, x, z)
                && !this.decor.containsKey(key(x, rm.floorY() + 1, z));
    }

    private boolean ring(Room rm, int x, int z) {
        return x == rm.x0() || x == rm.x1() || z == rm.z0() || z == rm.z1();
    }

    /** Away from the walls by two: where things may stand in the middle of a room, leaving a free walk round it. */
    private boolean core(Room rm, int x, int z) {
        return x >= rm.x0() + 2 && x <= rm.x1() - 2 && z >= rm.z0() + 2 && z <= rm.z1() - 2;
    }

    private static Direction inward(Room rm, int x, int z) {
        if (z == rm.z0()) {
            return Direction.SOUTH;
        }
        if (z == rm.z1()) {
            return Direction.NORTH;
        }
        return x == rm.x0() ? Direction.EAST : Direction.WEST;
    }

    /** The tiles along the walls, round the room. */
    private List<int[]> ringTiles(Room rm) {
        List<int[]> out = new ArrayList<>();
        for (int x = rm.x0(); x <= rm.x1(); x++) {
            out.add(new int[]{x, rm.z0()});
        }
        for (int z = rm.z0() + 1; z <= rm.z1(); z++) {
            out.add(new int[]{rm.x1(), z});
        }
        for (int x = rm.x1() - 1; x >= rm.x0(); x--) {
            out.add(new int[]{x, rm.z1()});
        }
        for (int z = rm.z1() - 1; z > rm.z0(); z--) {
            out.add(new int[]{rm.x0(), z});
        }
        return out;
    }

    private void put(Room rm, int x, int y, int z, BlockState s, boolean middle) {
        long k = key(x, y, z);
        this.decor.put(k, s);
        if (middle) {
            rm.middle.add(k);
        }
    }

    private void chest(Room rm, int x, int z, String loot) {
        this.decor.put(key(x, rm.floorY() + 1, z), AIR);
        rm.chests.add(new Chest(new BlockPos(x, rm.floorY() + 1, z), inward(rm, x, z), loot(loot)));
    }

    private void furnish(Room rm, Random r) {
        int y = rm.floorY() + 1;
        int top = rm.ceilY() - 1;
        if (rm.kind == Kind.NARROW) {
            for (long t : rm.open) {
                int x = BlockPos.getX(t);
                int z = BlockPos.getZ(t);
                if (!rm.reserved.contains(t) && Math.floorMod(x + z, 4) == 0) {
                    this.put(rm, x, y + 2, z, SOUL_HANGING, false);
                }
            }
            return;
        }
        // light: a lantern in the middle of each cell, chandeliers in the tall rooms
        for (int i = rm.i0; i <= rm.i1; i++) {
            for (int j = rm.j0; j <= rm.j1; j++) {
                int cx = X0 + i * C + 3;
                int cz = Z0 + j * C + 3;
                if (rm.tall()) {
                    this.put(rm, cx, top, cz, CHAIN, false);
                    this.put(rm, cx, top - 1, cz, CHAIN, false);
                    this.put(rm, cx, top - 2, cz, rm.kind == Kind.AVENUE ? SOUL_HANGING : LANTERN_HANGING, false);
                } else {
                    this.put(rm, cx, top, cz, rm.kind == Kind.STORAGE || rm.kind == Kind.CHAPEL ? SOUL_HANGING : LANTERN_HANGING, false);
                }
            }
        }
        switch (rm.kind) {
            case BEDROOM -> this.bedroom(rm, r);
            case QUARTERS -> this.quarters(rm, r);
            case KITCHEN -> this.kitchen(rm, r);
            case STORAGE -> this.storage(rm, r);
            case DINING -> this.dining(rm, r);
            case LIBRARY -> this.library(rm, r);
            case CHAPEL -> this.chapel(rm, r);
            case HALL -> this.greatHall(rm, r);
            case GALLERY, CORRIDOR, AVENUE -> this.corridor(rm, r);
            default -> {
            }
        }
        if (!this.flows(rm)) {
            for (long k : rm.middle) {
                this.decor.remove(k);
            }
            rm.middle.clear();
        }
    }

    private boolean walkable(Room rm, int x, int y, int z) {
        if (!rm.inside(x, z) || this.pillar(rm, x, z)) {
            return false;
        }
        return passable(this.decor.get(key(x, y, z))) && passable(this.decor.get(key(x, y + 1, z)));
    }

    /** Whether every door and ladder of a room can still be walked to from the others, round its furniture. */
    private boolean flows(Room rm) {
        int y = rm.floorY() + 1;
        List<long[]> need = new ArrayList<>();
        for (long t : rm.reserved) {
            int x = BlockPos.getX(t);
            int z = BlockPos.getZ(t);
            if (this.walkable(rm, x, y, z)) {
                need.add(new long[]{x, z});
            }
        }
        if (need.size() < 2) {
            return true;
        }
        Set<Long> seen = new HashSet<>();
        ArrayDeque<long[]> queue = new ArrayDeque<>();
        queue.add(need.get(0));
        seen.add(tile((int) need.get(0)[0], (int) need.get(0)[1]));
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            long[] p = queue.poll();
            for (int[] s : steps) {
                int nx = (int) p[0] + s[0];
                int nz = (int) p[1] + s[1];
                if (this.walkable(rm, nx, y, nz) && seen.add(tile(nx, nz))) {
                    queue.add(new long[]{nx, nz});
                }
            }
        }
        for (long[] n : need) {
            if (!seen.contains(tile((int) n[0], (int) n[1]))) {
                return false;
            }
        }
        return true;
    }

    private void carpet(Room rm, boolean ringToo) {
        BlockState c = CLOTH[rm.cloth][1].defaultBlockState();
        int y = rm.floorY() + 1;
        for (int x = rm.x0(); x <= rm.x1(); x++) {
            for (int z = rm.z0(); z <= rm.z1(); z++) {
                if ((ringToo || !this.ring(rm, x, z)) && this.free(rm, x, z)) {
                    this.put(rm, x, y, z, c, false);
                }
            }
        }
    }

    private boolean bed(Room rm, List<int[]> side, int idx, Direction toHead) {
        if (idx < 0 || idx + 1 >= side.size()) {
            return false;
        }
        int[] p = side.get(idx);
        int[] q = side.get(idx + 1);
        if (!this.free(rm, p[0], p[1]) || !this.free(rm, q[0], q[1])) {
            return false;
        }
        int y = rm.floorY() + 1;
        BlockState bed = CLOTH[rm.cloth][0].defaultBlockState().setValue(BedBlock.FACING, toHead);
        this.put(rm, p[0], y, p[1], bed.setValue(BedBlock.PART, BedPart.FOOT), false);
        this.put(rm, q[0], y, q[1], bed.setValue(BedBlock.PART, BedPart.HEAD), false);
        return true;
    }

    /** One side of a room's walls as a row of tiles, and the way along it. */
    private List<int[]> side(Room rm, int s) {
        List<int[]> out = new ArrayList<>();
        switch (s) {
            case 0 -> {
                for (int x = rm.x0(); x <= rm.x1(); x++) {
                    out.add(new int[]{x, rm.z0()});
                }
            }
            case 1 -> {
                for (int x = rm.x0(); x <= rm.x1(); x++) {
                    out.add(new int[]{x, rm.z1()});
                }
            }
            case 2 -> {
                for (int z = rm.z0(); z <= rm.z1(); z++) {
                    out.add(new int[]{rm.x0(), z});
                }
            }
            default -> {
                for (int z = rm.z0(); z <= rm.z1(); z++) {
                    out.add(new int[]{rm.x1(), z});
                }
            }
        }
        return out;
    }

    private static Direction along(int s) {
        return s < 2 ? Direction.EAST : Direction.SOUTH;
    }

    private void bedroom(Room rm, Random r) {
        int y = rm.floorY() + 1;
        int first = r.nextInt(4);
        boolean slept = false;
        for (int n = 0; n < 4 && !slept; n++) {
            int s = (first + n) % 4;
            List<int[]> side = this.side(rm, s);
            int start = r.nextBoolean() ? 0 : side.size() - 2;
            if (this.bed(rm, side, start, along(s))) {
                slept = true;
                int[] night = start == 0 ? side.get(2) : side.get(side.size() - 3);
                if (this.free(rm, night[0], night[1])) {
                    this.put(rm, night[0], y, night[1], TABLE, false);
                    this.put(rm, night[0], y + 1, night[1], candles(1 + r.nextInt(3)), false);
                }
            }
        }
        List<int[]> ring = this.ringTiles(rm);
        Collections.shuffle(ring, r);
        int things = 0;
        boolean chest = r.nextFloat() < 0.35F;
        for (int[] t : ring) {
            if (things >= 3 || !this.free(rm, t[0], t[1])) {
                continue;
            }
            if (chest) {
                this.chest(rm, t[0], t[1], "chests/simple_dungeon");
                chest = false;
            } else {
                BlockState[] stuff = {BOOKS, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP),
                        Blocks.POTTED_WITHER_ROSE.defaultBlockState(), Blocks.CRAFTING_TABLE.defaultBlockState()};
                this.put(rm, t[0], y, t[1], stuff[r.nextInt(stuff.length)], false);
            }
            things++;
        }
        this.carpet(rm, false);
    }

    private void quarters(Room rm, Random r) {
        boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
        int y = rm.floorY() + 1;
        for (int s : alongX ? new int[]{0, 1} : new int[]{2, 3}) {
            List<int[]> side = this.side(rm, s);
            for (int idx = 0; idx + 1 < side.size(); idx += 3) {
                if (this.bed(rm, side, idx, along(s)) && idx + 2 < side.size()) {
                    int[] gap = side.get(idx + 2);
                    if (this.free(rm, gap[0], gap[1]) && r.nextFloat() < 0.3F) {
                        this.chest(rm, gap[0], gap[1], "chests/simple_dungeon");
                    } else if (this.free(rm, gap[0], gap[1]) && r.nextBoolean()) {
                        this.put(rm, gap[0], y, gap[1], TABLE, false);
                        this.put(rm, gap[0], y + 1, gap[1], candles(1), false);
                    }
                }
            }
        }
        this.carpet(rm, false);
    }

    private void kitchen(Room rm, Random r) {
        int y = rm.floorY() + 1;
        boolean chest = r.nextFloat() < 0.25F;
        for (int[] t : this.ringTiles(rm)) {
            if (!this.free(rm, t[0], t[1]) || r.nextFloat() > 0.55F) {
                continue;
            }
            Direction in = inward(rm, t[0], t[1]);
            if (chest) {
                this.chest(rm, t[0], t[1], "chests/village/village_butcher");
                chest = false;
                continue;
            }
            BlockState s = switch (r.nextInt(7)) {
                case 0, 1 -> Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, in).setValue(AbstractFurnaceBlock.LIT, r.nextBoolean());
                case 2 -> Blocks.SMOKER.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, in).setValue(AbstractFurnaceBlock.LIT, true);
                case 3 -> Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
                case 4 -> Blocks.CRAFTING_TABLE.defaultBlockState();
                default -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
            };
            this.put(rm, t[0], y, t[1], s, false);
        }
        for (int x = rm.x0(); x <= rm.x1(); x++) {
            for (int z = rm.z0(); z <= rm.z1(); z++) {
                if (this.core(rm, x, z) && rm.cells() > 1 && this.free(rm, x, z) && (x + z & 3) != 0) {
                    this.put(rm, x, y, z, TABLE, true);
                }
            }
        }
    }

    private void storage(Room rm, Random r) {
        int y = rm.floorY() + 1;
        int top = rm.ceilY() - 1;
        for (int[] t : this.ringTiles(rm)) {
            if (!this.free(rm, t[0], t[1]) || r.nextFloat() > 0.75F) {
                continue;
            }
            float v = r.nextFloat();
            if (v < 0.18F) {
                this.chest(rm, t[0], t[1], "chests/stronghold_crossing");
            } else if (v < 0.7F) {
                BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
                this.put(rm, t[0], y, t[1], barrel, false);
                if (r.nextBoolean()) {
                    this.put(rm, t[0], y + 1, t[1], barrel, false);
                }
            } else {
                this.put(rm, t[0], y, t[1], Blocks.HAY_BLOCK.defaultBlockState(), false);
            }
        }
        // cobwebs in the corners under the ceiling
        for (int[] c : new int[][]{{rm.x0(), rm.z0()}, {rm.x1(), rm.z0()}, {rm.x0(), rm.z1()}, {rm.x1(), rm.z1()}}) {
            if (r.nextBoolean() && !rm.reserved.contains(tile(c[0], c[1]))) {
                this.put(rm, c[0], top, c[1], Blocks.COBWEB.defaultBlockState(), false);
            }
        }
    }

    private void dining(Room rm, Random r) {
        int y = rm.floorY() + 1;
        boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
        int lo0 = alongX ? rm.z0() : rm.x0();
        int lo1 = alongX ? rm.z1() : rm.x1();
        int t0 = (alongX ? rm.x0() : rm.z0()) + 3;
        int t1 = (alongX ? rm.x1() : rm.z1()) - 3;
        int[] rows = lo1 - lo0 >= 16 ? new int[]{lo0 + 5, lo1 - 5} : new int[]{(lo0 + lo1) / 2};
        for (int row : rows) {
            for (int t = t0; t <= t1; t++) {
                int x = alongX ? t : row;
                int z = alongX ? row : t;
                if (!this.free(rm, x, z)) {
                    continue;
                }
                this.put(rm, x, y, z, TABLE, true);
                if (Math.floorMod(t - t0, 3) == 1) {
                    this.put(rm, x, y + 1, z, candles(2 + r.nextInt(3)), true);
                }
                if (Math.floorMod(t - t0, 2) == 0) {
                    for (int side = -1; side <= 1; side += 2) {
                        int cx = alongX ? x : x + side;
                        int cz = alongX ? z + side : z;
                        Direction back = alongX ? (side < 0 ? Direction.NORTH : Direction.SOUTH) : (side < 0 ? Direction.WEST : Direction.EAST);
                        if (this.free(rm, cx, cz)) {
                            this.put(rm, cx, y, cz, chair(back), true);
                        }
                    }
                }
            }
        }
        for (int[] t : this.ringTiles(rm)) {
            if (this.free(rm, t[0], t[1]) && r.nextFloat() < 0.2F) {
                this.put(rm, t[0], y, t[1], r.nextBoolean() ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP) : TABLE, false);
            }
        }
    }

    private void library(Room rm, Random r) {
        int y = rm.floorY() + 1;
        int n = 0;
        for (int[] t : this.ringTiles(rm)) {
            if (!this.free(rm, t[0], t[1])) {
                continue;
            }
            if (n++ % 7 == 3) {
                this.put(rm, t[0], y, t[1], Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, inward(rm, t[0], t[1])), false);
                continue;
            }
            for (int dy = 0; dy < 3; dy++) {
                this.put(rm, t[0], y + dy, t[1], BOOKS, false);
            }
        }
        if (rm.cells() >= 4) {
            boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
            int lo0 = (alongX ? rm.z0() : rm.x0()) + 3;
            int lo1 = (alongX ? rm.z1() : rm.x1()) - 3;
            int t0 = (alongX ? rm.x0() : rm.z0()) + 3;
            int t1 = (alongX ? rm.x1() : rm.z1()) - 3;
            int mid = (t0 + t1) / 2;
            for (int row = lo0; row <= lo1; row += 4) {
                for (int t = t0; t <= t1; t++) {
                    if (Math.abs(t - mid) <= 1) {
                        continue;
                    }
                    int x = alongX ? t : row;
                    int z = alongX ? row : t;
                    if (this.free(rm, x, z)) {
                        this.put(rm, x, y, z, BOOKS, true);
                        this.put(rm, x, y + 1, z, BOOKS, true);
                        if (Math.floorMod(t, 5) == 0) {
                            this.put(rm, x, y + 2, z, candles(1 + r.nextInt(2)), true);
                        }
                    }
                }
            }
        }
        if (r.nextFloat() < 0.4F) {
            for (int[] t : this.ringTiles(rm)) {
                BlockState s = this.decor.get(key(t[0], y, t[1]));
                if (s == BOOKS && !rm.reserved.contains(tile(t[0], t[1]))) {
                    for (int dy = 0; dy < 3; dy++) {
                        this.decor.remove(key(t[0], y + dy, t[1]));
                    }
                    this.chest(rm, t[0], t[1], "chests/stronghold_library");
                    break;
                }
            }
        }
    }

    private void chapel(Room rm, Random r) {
        int y = rm.floorY() + 1;
        int cx = (rm.x0() + rm.x1()) / 2;
        // the altar against the north wall, candles on it, gilded stone either side
        for (int x = cx - 1; x <= cx + 1; x++) {
            if (this.free(rm, x, rm.z0())) {
                this.put(rm, x, y, rm.z0(), BLACK_CHISELED, false);
                this.put(rm, x, y + 1, rm.z0(), candles(x == cx ? 4 : 2), false);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            int x = cx + s * 3;
            if (this.free(rm, x, rm.z0())) {
                this.put(rm, x, y, rm.z0(), GILDED, false);
                this.put(rm, x, y + 1, rm.z0(), SOUL_LANTERN, false);
            }
        }
        // pews facing it, an aisle down the middle
        for (int z = rm.z0() + 3; z <= rm.z1() - 2; z += 2) {
            for (int x = rm.x0() + 2; x <= rm.x1() - 2; x++) {
                if (Math.abs(x - cx) > 1 && this.free(rm, x, z)) {
                    this.put(rm, x, y, z, chair(Direction.SOUTH), true);
                }
            }
        }
        if (r.nextFloat() < 0.5F) {
            for (int[] t : this.ringTiles(rm)) {
                if (t[1] != rm.z0() && this.free(rm, t[0], t[1])) {
                    this.chest(rm, t[0], t[1], "chests/stronghold_corridor");
                    break;
                }
            }
        }
    }

    private void greatHall(Room rm, Random r) {
        int y = rm.floorY() + 1;
        // the throne on a step against the north wall, gilded stone and candles beside it
        this.put(rm, 0, y, rm.z0(), Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH), false);
        this.put(rm, 0, y + 1, rm.z0(), BLACK_WALL, false);
        for (int s = -1; s <= 1; s += 2) {
            this.put(rm, s, y, rm.z0(), GILDED, false);
            this.put(rm, s, y + 1, rm.z0(), candles(4), false);
            this.put(rm, s * 2, y, rm.z0(), GILDED, false);
            this.put(rm, s * 2, y + 1, rm.z0(), SOUL_LANTERN, false);
            this.chest(rm, s * 4, rm.z0(), "chests/ancient_city");
        }
        // a runner from the door to the throne
        BlockState carpet = CLOTH[rm.cloth][1].defaultBlockState();
        for (int z = rm.z0() + 1; z <= rm.z1(); z++) {
            for (int x = -1; x <= 1; x++) {
                if (!this.decor.containsKey(key(x, y, z))) {
                    this.put(rm, x, y, z, carpet, false);
                }
            }
        }
        // long tables down both sides, benches along them
        for (int s = -1; s <= 1; s += 2) {
            int tx = s * 8;
            for (int z = rm.z0() + 4; z <= rm.z1() - 4; z++) {
                if (!this.free(rm, tx, z)) {
                    continue;
                }
                this.put(rm, tx, y, z, TABLE, true);
                if (Math.floorMod(z, 3) == 0) {
                    this.put(rm, tx, y + 1, z, candles(3), true);
                }
                for (int b = -1; b <= 1; b += 2) {
                    if (this.free(rm, tx + b, z)) {
                        this.put(rm, tx + b, y, z, chair(b < 0 ? Direction.WEST : Direction.EAST), true);
                    }
                }
            }
        }
    }

    private void corridor(Room rm, Random r) {
        int y = rm.floorY() + 1;
        boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
        int mid = alongX ? (rm.z0() + rm.z1()) / 2 : (rm.x0() + rm.x1()) / 2;
        int halfWidth = rm.kind == Kind.GALLERY ? 0 : 1;
        BlockState carpet = CLOTH[rm.cloth][1].defaultBlockState();
        int t0 = alongX ? rm.x0() : rm.z0();
        int t1 = alongX ? rm.x1() : rm.z1();
        List<Integer> runners = new ArrayList<>();
        if (rm.kind == Kind.GALLERY) {
            int lo = alongX ? rm.z0() : rm.x0();
            int hi = alongX ? rm.z1() : rm.x1();
            for (int a = lo + 2; a <= hi - 2; a += 6) {
                runners.add(a);
            }
        } else {
            runners.add(mid);
        }
        for (int run : runners) {
            for (int t = t0; t <= t1; t++) {
                for (int w = -halfWidth; w <= halfWidth; w++) {
                    int x = alongX ? t : run + w;
                    int z = alongX ? run + w : t;
                    if (rm.inside(x, z) && !this.decor.containsKey(key(x, y, z)) && !this.pillar(rm, x, z)) {
                        this.put(rm, x, y, z, carpet, false);
                    }
                }
            }
        }
        // posts with lanterns along the walls
        BlockState lamp = rm.kind == Kind.AVENUE ? SOUL_LANTERN : LANTERN;
        for (int[] t : this.ringTiles(rm)) {
            int along = alongX ? t[0] : t[1];
            boolean wallSide = alongX ? t[1] == rm.z0() || t[1] == rm.z1() : t[0] == rm.x0() || t[0] == rm.x1();
            if (wallSide && Math.floorMod(along - t0, 5) == 2 && this.free(rm, t[0], t[1])) {
                this.put(rm, t[0], y, t[1], BLACK_WALL, false);
                this.put(rm, t[0], y + 1, t[1], lamp, false);
            }
        }
    }

    // ---------------------------------------------------------------------
    // The roofs: spires on the towers, chimneys smoking
    // ---------------------------------------------------------------------

    private void roofs(Random r) {
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                int hh = this.h[i][j];
                if (hh == 0) {
                    continue;
                }
                int topY = F - 1 + hh * H;
                boolean peak = hh >= 3 && hh > this.storeys(i + 1, j) && hh > this.storeys(i - 1, j)
                        && hh > this.storeys(i, j + 1) && hh > this.storeys(i, j - 1);
                if (peak && (i == IC && j == N - 1 || r.nextFloat() < 0.75F)) {
                    this.spire(i, j, topY, r);
                } else if (r.nextFloat() < 0.08F) {
                    int x = X0 + i * C + 2;
                    int z = Z0 + j * C + 4;
                    this.decor.put(key(x, topY + 1, z), Blocks.BRICKS.defaultBlockState());
                    this.decor.put(key(x, topY + 2, z), Blocks.BRICKS.defaultBlockState());
                    this.decor.put(key(x, topY + 3, z), Blocks.CAMPFIRE.defaultBlockState());
                }
            }
        }
    }

    private void spire(int i, int j, int topY, Random r) {
        int cx = X0 + i * C + 3;
        int cz = Z0 + j * C + 3;
        int steep = 2 + r.nextInt(2);
        boolean copper = r.nextFloat() < 0.25F;
        int tip = 4 * steep + 2;
        this.add(cx - 4, topY + 1, cz - 4, cx + 4, topY + tip, cz + 4, (x, y, z) -> {
            int t = y - topY;
            int m = Math.max(Math.abs(x - cx), Math.abs(z - cz));
            if (t == 1) {
                // the eave: out over the lower roofs beside it, but not into a taller neighbour on the diagonal
                if (m == 4) {
                    for (int dx = 0; dx <= 1; dx++) {
                        for (int dz = 0; dz <= 1; dz++) {
                            if (this.storeys(Math.floorDiv(x - X0 - dx, C), Math.floorDiv(z - Z0 - dz, C)) > this.h[i][j]) {
                                return null;
                            }
                        }
                    }
                }
                return BLACK_BRICKS;
            }
            if (t == tip) {
                return m == 0 ? ROD : null;
            }
            int hw = 3 - (t - 2) / steep;
            if (m > hw) {
                return null;
            }
            if (copper) {
                return COPPER;
            }
            return hash(x, y, z) < 0.08D ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : TILES;
        });
    }

    // ---------------------------------------------------------------------
    // The island: bare stone, cracked, with spikes up out of it and down under it
    // ---------------------------------------------------------------------

    private double rim(double angle) {
        return 176.0D + 10.0D * Math.sin(3.0D * angle + this.p1) + 6.0D * Math.sin(7.0D * angle + this.p2) + 3.0D * Math.sin(13.0D * angle + this.p3);
    }

    /** Whether the castle stands within {@code m} blocks. */
    private boolean nearCastle(int x, int z, int m) {
        for (int dx = -m; dx <= m; dx += m) {
            for (int dz = -m; dz <= m; dz += m) {
                int gx = x + dx - X0;
                int gz = z + dz - Z0;
                if (gx >= 0 && gz >= 0 && this.storeys(gx / C, gz / C) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean onWay(int x, int z) {
        return Math.abs(x) <= 16 && z >= ZGATE - 2 && z <= ARRIVAL.getZ() + 10;
    }

    /** The island's top at a column (no cracks), or MIN_VALUE off it. */
    private int surface(int x, int z) {
        double d = Math.sqrt((double) x * x + (double) z * z);
        double rim = this.rim(Math.atan2(z, x));
        if (d > rim) {
            return Integer.MIN_VALUE;
        }
        int top = GROUND;
        if (!this.nearCastle(x, z, 10) && !onWay(x, z)) {
            top += (int) Math.round(1.6D * wave(x * 0.5D, z * 0.5D) + 0.9D * wave(x * 1.3D + 7.0D, z * 1.1D - 3.0D));
        }
        return onWay(x, z) ? top : top - (int) Math.round(Math.max(0.0D, d / rim - 0.9D) * 60.0D);
    }

    private int bottom(int x, int z) {
        double d = Math.sqrt((double) x * x + (double) z * z);
        double e = d / this.rim(Math.atan2(z, x));
        double depth = 10.0D + 44.0D * Math.pow(Math.max(0.0D, 1.0D - e * e), 0.75D) + 4.0D * wave(x, z);
        return Math.max(4, (int) Math.round(GROUND - depth));
    }

    /** How deep a crack runs down at a column (0: none): the edges of a field of jagged cells, deeper and wider towards the rim. */
    private int crack(int x, int z) {
        if (this.nearCastle(x, z, 6) || onWay(x, z)) {
            return 0;
        }
        int s = 20;
        int gx = Math.floorDiv(x, s);
        int gz = Math.floorDiv(z, s);
        double d1 = Double.MAX_VALUE;
        double d2 = Double.MAX_VALUE;
        int near = 0;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int cx = gx + a;
                int cz = gz + b;
                double fx = cx * s + hash(cx, 11, cz) * s;
                double fz = cz * s + hash(cx, 23, cz) * s;
                double dd = Math.sqrt((x - fx) * (x - fx) + (z - fz) * (z - fz));
                if (dd < d1) {
                    d2 = d1;
                    d1 = dd;
                    near = cx * 7919 + cz;
                } else if (dd < d2) {
                    d2 = dd;
                }
            }
        }
        double e = Math.sqrt((double) x * x + (double) z * z) / this.rim(Math.atan2(z, x));
        double width = 1.1D + 2.2D * Math.max(0.0D, e - 0.75D);
        if (d2 - d1 > width) {
            return 0;
        }
        return 3 + (int) (hash(near, 5, 3) * 5.0D) + (int) (Math.max(0.0D, e - 0.6D) * 40.0D);
    }

    private BlockState rock(int x, int y, int z) {
        double v = hash(x, y, z);
        double band = wave(x * 0.3D + y * 0.8D, z * 0.3D - y * 0.5D);
        if (v < 0.006D) {
            return y < 40 ? Blocks.DEEPSLATE_IRON_ORE.defaultBlockState() : Blocks.IRON_ORE.defaultBlockState();
        }
        if (v < 0.013D) {
            return y < 40 ? Blocks.DEEPSLATE_COAL_ORE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState();
        }
        if (band > 0.7D) {
            return Blocks.TUFF.defaultBlockState();
        }
        if (band < -0.75D) {
            return Blocks.ANDESITE.defaultBlockState();
        }
        if (y < 40 || band < -0.5D) {
            return Blocks.DEEPSLATE.defaultBlockState();
        }
        return STONE;
    }

    private BlockState topRock(int x, int z) {
        double v = hash(x, GROUND, z);
        double patch = wave(x * 0.35D, z * 0.35D);
        if (v < 0.05D) {
            return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        if (v < 0.12D) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (v < 0.15D) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        if (patch > 0.6D) {
            return Blocks.TUFF.defaultBlockState();
        }
        if (patch < -0.6D) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        }
        return patch > 0.1D ? Blocks.ANDESITE.defaultBlockState() : STONE;
    }

    private void island(Random r) {
        this.add(-200, 0, -200, 200, GROUND + 4, 200, (x, y, z) -> {
            int top = this.surface(x, z);
            if (top == Integer.MIN_VALUE || y > top + 1) {
                return null;
            }
            int bot = this.bottom(x, z);
            if (y < bot) {
                return null;
            }
            int c = this.crack(x, z);
            if (c > 0 && y > top - c) {
                return null;
            }
            if (y == top + 1) {
                // loose stones and little spikes on the bare rock
                double v = hash(x, y, z);
                if (this.nearCastle(x, z, 6) || onWay(x, z)) {
                    return null;
                }
                if (v < 0.012D) {
                    return dripstone(Direction.UP);
                }
                if (v < 0.03D) {
                    return Blocks.COBBLESTONE_SLAB.defaultBlockState();
                }
                if (v < 0.036D) {
                    return Blocks.COBBLESTONE_WALL.defaultBlockState();
                }
                return null;
            }
            if (c > 0 && y == top - c) {
                double v = hash(x, y, z);
                return v < 0.08D ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : v < 0.5D ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState();
            }
            if (y == top) {
                // the lips of the cracks crumble
                boolean lip = this.crack(x + 1, z) > 0 || this.crack(x - 1, z) > 0 || this.crack(x, z + 1) > 0 || this.crack(x, z - 1) > 0;
                return lip ? (hash(x, y, z) < 0.5D ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState()) : this.topRock(x, z);
            }
            if (y <= bot + 1) {
                return hash(x, y, z) < 0.5D ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            }
            return this.rock(x, y, z);
        });
        // spikes up out of the rock, leaning out near the rim
        int up = 70 + r.nextInt(30);
        int tries = 0;
        while (this.spikes < up && tries++ < up * 20) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rim = this.rim(a);
            double d = rim * (0.25D + r.nextDouble() * 0.7D);
            int cx = (int) Math.round(Math.cos(a) * d);
            int cz = (int) Math.round(Math.sin(a) * d);
            if (this.nearCastle(cx, cz, 14) || onWay(cx, cz) || Math.abs(cx) <= 20 && cz > ZGATE - 10) {
                continue;
            }
            int base = this.surface(cx, cz) - this.crack(cx, cz);
            double e = d / rim;
            int height = 8 + r.nextInt(18) + (r.nextFloat() < 0.15F ? 16 : 0);
            double rad = 1.5D + r.nextDouble() * 3.0D;
            double lean = e > 0.8D ? 0.15D + r.nextDouble() * 0.35D : r.nextDouble() * 0.15D;
            double la = e > 0.8D ? a : r.nextDouble() * Math.PI * 2.0D;
            this.spike(cx, base, cz, height, rad, Math.cos(la) * lean, Math.sin(la) * lean, 1);
        }
        // and spikes hanging under it, longest under the middle
        int down = 80 + r.nextInt(30);
        for (int n = 0; n < down; n++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double d = this.rim(a) * Math.sqrt(r.nextDouble()) * 0.92D;
            int cx = (int) Math.round(Math.cos(a) * d);
            int cz = (int) Math.round(Math.sin(a) * d);
            int base = this.bottom(cx, cz) + 2;
            int length = Math.min(base - 2, 8 + r.nextInt(16) + (int) ((1.0D - d / 170.0D) * 20.0D));
            if (length < 5) {
                continue;
            }
            double rad = 1.5D + r.nextDouble() * 3.5D;
            this.spike(cx, base, cz, length, rad, (r.nextDouble() - 0.5D) * 0.2D, (r.nextDouble() - 0.5D) * 0.2D, -1);
        }
        // rocky islets floating round it, spiked underneath
        int count = 12 + r.nextInt(8);
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double dist = 215.0D + r.nextDouble() * 40.0D;
            int cx = (int) Math.round(Math.cos(a) * dist);
            int cz = (int) Math.round(Math.sin(a) * dist);
            int cy = 40 + r.nextInt(50);
            int rad = 3 + r.nextInt(6);
            this.add(cx - rad, cy - rad * 3, cz - rad, cx + rad, cy + rad, cz + rad, (x, y, z) -> {
                double dx = x - cx;
                double dz = z - cz;
                double dy = y - cy;
                double flat = (dx * dx + dz * dz) / (rad * rad);
                double jag = hash(x, y, z) * 0.2D;
                if (dy >= 0) {
                    // a low dome on top
                    double k = rad * 0.45D;
                    return flat + dy * dy / (k * k) > 1.0D - jag ? null : this.topRock(x, z);
                }
                // a cone of rock hanging under it, to a point
                double allowed = 1.0D + dy / (rad * 3.0D);
                return allowed <= 0.0D || flat > allowed * allowed - jag ? null : this.rock(x, y, z);
            });
        }
    }

    /** A spike of dark stone, {@code dir} 1 up from its base, -1 down, a dripstone point at its tip. */
    private void spike(int cx, int base, int cz, int height, double rad, double lx, double lz, int dir) {
        int reach = (int) Math.ceil(rad + Math.max(Math.abs(lx), Math.abs(lz)) * height) + 1;
        int ya = dir > 0 ? base - 3 : base - height - 1;
        int yb = dir > 0 ? base + height + 1 : base + 3;
        this.spikes++;
        this.add(cx - reach, Math.max(1, ya), cz - reach, cx + reach, yb, cz + reach, (x, y, z) -> {
            int t = (y - base) * dir;
            double ox = cx + lx * Math.max(0, t);
            double oz = cz + lz * Math.max(0, t);
            double dx = x - ox;
            double dz = z - oz;
            double dd = dx * dx + dz * dz;
            if (t < 0) {
                // its root, sunk into the rock
                return dd <= (rad + 0.5D) * (rad + 0.5D) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : null;
            }
            boolean axis = x == (int) Math.round(ox) && z == (int) Math.round(oz);
            if (t == height) {
                return axis ? dripstone(dir > 0 ? Direction.UP : Direction.DOWN) : null;
            }
            if (t > height) {
                return null;
            }
            double rr = rad * Math.pow(1.0D - t / (double) height, 1.3D);
            if (!axis && dd > rr * rr) {
                return null;
            }
            double v = hash(x, y, z);
            return v < 0.3D ? Blocks.BLACKSTONE.defaultBlockState() : v < 0.6D ? Blocks.BASALT.defaultBlockState()
                    : v < 0.9D ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
        });
    }

    // ---------------------------------------------------------------------
    // The plaza at the gate and the way down to the arrival
    // ---------------------------------------------------------------------

    private void plaza() {
        int pz0 = ZGATE + 1;
        int pz1 = ZGATE + 14;
        this.add(-14, GROUND, pz0, 14, GROUND + 3, pz1, (x, y, z) -> {
            if (y > GROUND) {
                return AIR;
            }
            int ax = Math.abs(x);
            if (ax == 14 || z == pz1) {
                return TILES;
            }
            if (ax <= 2) {
                return ax == 2 ? BLACK_BRICKS : POLISHED;
            }
            return ((x >> 1) + (z >> 1) & 1) == 0 ? POLISHED : BRICKS;
        });
        this.add(-3, GROUND, pz1 + 1, 3, GROUND + 3, ARRIVAL.getZ() + 4, (x, y, z) -> {
            if (y > GROUND) {
                return AIR;
            }
            return Math.abs(x) == 3 ? TILES : POLISHED;
        });
        // braziers at the gate, lamps along the way
        for (int s = -1; s <= 1; s += 2) {
            int gx = s * 4;
            this.add(gx, GROUND + 1, pz0, gx, GROUND + 4, pz0, (x, y, z) -> y < GROUND + 3 ? BLACK_BRICKS : y == GROUND + 3 ? GILDED : SOUL_LANTERN);
            for (int lz = pz1 + 4; lz < ARRIVAL.getZ() - 4; lz += 7) {
                int lx = s * 5;
                this.add(lx, GROUND, lz, lx, GROUND + 4, lz, (x, y, z) -> y <= GROUND + 1 ? BLACK_BRICKS : y < GROUND + 4 ? BLACK_WALL : LANTERN);
            }
        }
        // the arrival: a ring of carved stone, soul fires on its diagonals, clear of the way
        int az = ARRIVAL.getZ();
        this.add(-6, GROUND, az - 6, 6, GROUND + 1, az + 6, (x, y, z) -> {
            double rr = Math.sqrt(x * x + (z - az) * (z - az));
            if (y == GROUND + 1) {
                boolean point = Math.abs(x) == 3 && Math.abs(z - az) == 3;
                return point ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : rr <= 4.5D ? AIR : null;
            }
            if (rr > 4.5D) {
                return null;
            }
            if (rr >= 3.5D) {
                return CHISELED;
            }
            return rr < 1.0D ? GILDED : POLISHED;
        });
    }
}
