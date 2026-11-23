package com.marco.otherside.worldgen.castle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * The Void Castle (1.45.0, remade 1.47.0): an island of cracked, spiked stone floating in the void, and on it a castle grown like a
 * favela, hundreds of rooms piled on one another, laid out from the world's seed.
 *
 * <p>The castle stands on a grid of cells ({@link #C} blocks) and storeys ({@link #H} blocks, a floor between each),
 * highest in the middle and falling towards the edge, with lone towers sticking up. Each storey is packed with rooms of
 * one to many cells, each its own kind (bedrooms, dormitories, kitchens, store rooms, dining rooms, libraries, chapels,
 * pillared galleries, wide corridors and tight winding passages) and its own stone or wood. Since 1.47.0 every cell has
 * its own ring of wall, so two rooms side by side are parted by two walls, each in its room's own stuff; the walls have
 * depth (pilasters where cells meet, a cornice of stairs under each ceiling, arched doors; outside, a black shell with
 * sills, lintels, buttresses and ledges). The rooms of a storey open into one another through doors, the storeys are
 * joined mostly by spiral stairs (ladders where there is no room for one), and every room can be walked to from the gate.
 * The avenue runs from the gate to the great hall, which ends in the Void Seal; past it lies the round arena under its
 * dome, where The Silhouette dwells. The roofs are terraces with parapets, chimneys and pointed spires.</p>
 *
 * <p>The plan is a list of {@link Piece}s laid in order; a chunk only lays the pieces that reach into it (kept in an
 * index by chunk), so the castle, however big, is generated chunk by chunk like any terrain.</p>
 */
public final class CastlePlan {

    /** The mountain's top (1.48.0: the castle stands up on a mountain in the island's middle), and the level of the castle's ground floor blocks. */
    public static final int GROUND = 103;
    /** The first air over the ground floor. */
    public static final int F = 104;
    /** The lowland round the mountain, where travellers arrive (1.48.0). */
    public static final int LOW = 63;
    /**
     * A cell: C blocks a side. Since 1.47.0 each cell has its own ring of wall (its first and last block), so two rooms side by
     * side are parted by two walls, each in its own room's stone or wood; C - 2 blocks of room inside.
     */
    public static final int C = 7;
    /** A storey: a floor every H blocks, H - 1 blocks of air between. */
    public static final int H = 6;
    /** Cells on a side of the grid. */
    public static final int N = 36;
    /** The most storeys a column can have. */
    public static final int KMAX = 16;
    /** The grid's west (and north) edge. */
    public static final int X0 = -(N * C) / 2 - 3;
    public static final int Z0 = X0;
    /** The column of the avenue and the middle of the great hall. */
    public static final int IC = N / 2;
    public static final int JC = N / 2 - 1;
    /** The row of cells the gate opens out of: the castle's front (nothing of it stands further out round the gate). */
    public static final int JG = JC + 11;
    /** The castle's front wall, where the gate opens. */
    public static final int ZGATE = Z0 + (JG + 1) * C - 1;
    /** The mountain (1.48.0): its middle (under the castle's), the radius of its flat top and its flank, a block down for each block out. */
    public static final int MOUNT_X = 0;
    public static final int MOUNT_Z = Z0 + JC * C + 3;
    public static final int TOP_R = 140;
    public static final int FLANK = GROUND - LOW;
    /** The road round the mountain: how far round it winds from its foot, and where it ends (south, at the way to the gate). */
    public static final double ROAD_TURNS = 0.9D;
    public static final double ROAD_END = Math.PI / 2.0D;
    public static final double ROAD_START = ROAD_END - ROAD_TURNS * Math.PI * 2.0D;
    /** The road's foot on the lowland. */
    public static final double FOOT_X = MOUNT_X + Math.cos(ROAD_START) * (TOP_R + FLANK);
    public static final double FOOT_Z = MOUNT_Z + Math.sin(ROAD_START) * (TOP_R + FLANK);
    /** Where travellers arrive (and stand), on a ring on the lowland a little out from the road's foot (1.48.0). */
    public static final BlockPos ARRIVAL = new BlockPos((int) Math.round(MOUNT_X + Math.cos(ROAD_START) * (TOP_R + FLANK + 16)), LOW + 1,
            (int) Math.round(MOUNT_Z + Math.sin(ROAD_START) * (TOP_R + FLANK + 16)));
    /** The portal home set into the ground (1.48.0), beside the spawn (1.49.0: no longer one on the plaza before the gate). */
    public static final List<BlockPos> RETURN_PORTALS = List.of(
            new BlockPos(ARRIVAL.getX() + (int) Math.round(-Math.sin(ROAD_START) * 12.0D), LOW, ARRIVAL.getZ() + (int) Math.round(Math.cos(ROAD_START) * 12.0D)));
    /** The spawn's round plaza (1.49.0): its radius, and the pillars round it. */
    public static final int SPAWN_R = 8;
    /** The arena (1.47.0): a round hall under a dome in the middle of the castle, past a sealed gate at the end of the great hall. */
    public static final int ARENA_X = 0;
    public static final int ARENA_Z = Z0 + (JC - 1) * C + 3;
    /** Its floor is open this far from the middle (blocks). */
    public static final int ARENA_R = 21;
    /** Storeys it fills (its dome's crown is the last block under them). */
    public static final int ARENA_K = 4;
    /** The great library's cells (1.48.0; 1.49.0: nine by ten, four storeys), west of the arena. */
    public static final int LIB_I0 = IC - 12;
    public static final int LIB_J0 = JC - 6;
    public static final int LIB_W = 9;
    public static final int LIB_D = 10;
    public static final int LIB_K = 4;
    /** The sealed gate into it: the face of the seal, and the lock in the middle of it. */
    public static final int SEAL_Z = Z0 + (JC + 3) * C - 1;
    public static final BlockPos LOCK = new BlockPos(0, F + 3, SEAL_Z);

    public enum Kind {
        BEDROOM, QUARTERS, KITCHEN, STORAGE, DINING, LIBRARY, CHAPEL, GALLERY, CORRIDOR, NARROW, HALL, AVENUE, ARENA, GRAND_LIBRARY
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
        /** Everything its furnishing put, along the walls too. */
        final List<Long> placed = new ArrayList<>();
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

        /** The room's inside, wall to wall (x0..x1, z0..z1); its own walls are the ring round it. */
        public int x0() {
            return X0 + this.i0 * C + 1;
        }

        public int x1() {
            return X0 + (this.i1 + 1) * C - 2;
        }

        public int z0() {
            return Z0 + this.j0 * C + 1;
        }

        public int z1() {
            return Z0 + (this.j1 + 1) * C - 2;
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

        public boolean inside(int x, int z) {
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
    private int stairs;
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
        this.add(X0 - 2, F - 1, Z0 - 2, X0 + N * C + 1, F - 1 + KMAX * H + 3, Z0 + N * C + 1, this::warrenAt);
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

    /** The round arena under its dome, past the seal at the end of the great hall. */
    public Room arena() {
        return this.rooms.get(2);
    }

    /** The great library (1.48.0), west of the arena. */
    public Room library() {
        return this.rooms.get(3);
    }

    /** Spiral stairs between the storeys (the rest are ladders). */
    public int stairs() {
        return this.stairs;
    }

    /** Whether {@code s} is of a room's own wall (its stone or wood, posts and band), to tell its walls from another's. */
    public boolean ownWall(Room rm, BlockState s) {
        Palette p = PALETTES[rm.palette];
        Block b = s.getBlock();
        return b == p.wall.getBlock() || b == p.wall2.getBlock() || b == p.wall3.getBlock() || b == p.post.getBlock() || b == p.band.getBlock();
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

    /** The room on a cell's storey (null: none). */
    public Room roomAt(int i, int j, int k) {
        int id = this.room(i, j, k);
        return id < 0 ? null : this.rooms.get(id);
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
    private record Palette(BlockState wall, BlockState wall2, BlockState wall3, BlockState post, BlockState band, Block stair) {
        BlockState at(int x, int y, int z) {
            double v = hash(x, y, z);
            return v < 0.08D ? this.wall2 : v < 0.14D ? this.wall3 : this.wall;
        }

        /** A step of its stairs, the back to {@code facing}; upside down for a cornice or the corner of an arch. */
        BlockState step(Direction facing, boolean top) {
            return this.stair.defaultBlockState().setValue(StairBlock.FACING, facing)
                    .setValue(StairBlock.HALF, top ? net.minecraft.world.level.block.state.properties.Half.TOP
                            : net.minecraft.world.level.block.state.properties.Half.BOTTOM);
        }
    }

    private static final Palette[] PALETTES = {
            /* 0 */ new Palette(BRICKS, CRACKED, TILES, BLACK, POLISHED, Blocks.DEEPSLATE_BRICK_STAIRS),
            /* 1 */ new Palette(BLACK_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), BLACK, BLACK_CHISELED, POLISHED,
                    Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS),
            /* 2 */ new Palette(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                    Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), POLISHED, Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.STONE_BRICK_STAIRS),
            /* 3 */ new Palette(Blocks.TUFF_BRICKS.defaultBlockState(), Blocks.POLISHED_TUFF.defaultBlockState(),
                    Blocks.CHISELED_TUFF_BRICKS.defaultBlockState(), POLISHED, Blocks.CHISELED_TUFF.defaultBlockState(), Blocks.TUFF_BRICK_STAIRS),
            /* 4 */ new Palette(Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState(), BLACK, POLISHED, Blocks.COBBLED_DEEPSLATE_STAIRS),
            /* 5 */ new Palette(Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.DARK_OAK_PLANKS.defaultBlockState(),
                    Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), Blocks.DARK_OAK_LOG.defaultBlockState(),
                    Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), Blocks.DARK_OAK_STAIRS),
            /* 6 */ new Palette(Blocks.OAK_PLANKS.defaultBlockState(), Blocks.STRIPPED_OAK_WOOD.defaultBlockState(),
                    Blocks.BIRCH_PLANKS.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(),
                    Blocks.SPRUCE_STAIRS),
            /* 7 */ new Palette(Blocks.BRICKS.defaultBlockState(), Blocks.MUD_BRICKS.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                    Blocks.DARK_OAK_LOG.defaultBlockState(), Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), Blocks.BRICK_STAIRS),
            /* 8 */ new Palette(Blocks.CALCITE.defaultBlockState(), Blocks.DIORITE.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(),
                    Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), Blocks.SPRUCE_STAIRS),
            /* 9 */ new Palette(Blocks.MANGROVE_PLANKS.defaultBlockState(), Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState(),
                    Blocks.MUD_BRICKS.defaultBlockState(), Blocks.MANGROVE_LOG.defaultBlockState(), Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState(),
                    Blocks.MANGROVE_STAIRS),
    };

    /** Which inner walls each kind of room may have: homely wood and plaster in bedrooms, brick in kitchens, rock in the tight passages. */
    private static final Map<Kind, int[]> INNER = new EnumMap<>(Map.ofEntries(
            Map.entry(Kind.BEDROOM, new int[]{6, 5, 8, 9, 7}),
            Map.entry(Kind.QUARTERS, new int[]{6, 5, 8, 2}),
            Map.entry(Kind.KITCHEN, new int[]{7, 2, 4, 8}),
            Map.entry(Kind.STORAGE, new int[]{4, 5, 2, 6}),
            Map.entry(Kind.DINING, new int[]{5, 7, 9, 8, 6}),
            Map.entry(Kind.LIBRARY, new int[]{5, 9, 6}),
            Map.entry(Kind.GRAND_LIBRARY, new int[]{5, 9}),
            Map.entry(Kind.CHAPEL, new int[]{8, 2, 0}),
            Map.entry(Kind.GALLERY, new int[]{2, 3, 8, 0}),
            Map.entry(Kind.CORRIDOR, new int[]{2, 3, 0, 4, 8}),
            Map.entry(Kind.NARROW, new int[]{0, 2, 3, 4, 1}),
            Map.entry(Kind.HALL, new int[]{0, 1}),
            Map.entry(Kind.AVENUE, new int[]{0, 1}),
            Map.entry(Kind.ARENA, new int[]{1})));

    /** The shell: black stone outside every wall, dirtier and rougher low down, with a polished band at each floor. */
    private static final BlockState BLACKSTONE = Blocks.BLACKSTONE.defaultBlockState();
    private static final BlockState BLACK_CRACKED = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();

    /** Whether the castle stands at a grid place on storey {@code k}: in one of a room's cells (its own walls are in them). */
    private boolean occupied(int gx, int gz, int k) {
        return this.room(Math.floorDiv(gx, C), Math.floorDiv(gz, C), k) >= 0;
    }

    /** Whether a place is in the castle (at a floor line, the storey below counts too: its roof). */
    private boolean built(int gx, int gz, int k, int ly) {
        return this.occupied(gx, gz, k) || ly == 0 && this.occupied(gx, gz, k - 1);
    }

    private boolean builtAt(int x, int y, int z) {
        int gy = y - (F - 1);
        return gy >= 0 && this.built(x - X0, z - Z0, gy / H, gy % H);
    }

    /** A window or bars in the wall (not a door: the way through a door is air). */
    private static boolean pane(@Nullable BlockState s) {
        return s != null && !s.isAir() && !s.canOcclude();
    }

    private static final BlockState BLACK_STEP = Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState();
    private static final BlockState BLACK_BRICK_STEP = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState();
    private static final BlockState LEDGE = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);

    private static BlockState upside(BlockState stair, Direction facing) {
        return stair.setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP);
    }

    /**
     * The outer layer of the walls: one block outside the castle all round, at every storey and round every roof. A window or door
     * in the wall behind is left open (so they sit back in the wall), with a sill under it and a carved lintel over it.
     */
    @Nullable
    private BlockState shell(int gx, int gz, int k, int ly, int x, int y, int z) {
        boolean near = false;
        boolean side = false;
        Direction toWall = null;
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
                        toWall = Direction.fromDelta(dx, 0, dz);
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
        // under a window a sill, over it a lintel
        int bx = x + toWall.getStepX();
        int bz = z + toWall.getStepZ();
        if (this.builtAt(bx, y + 1, bz) && pane(this.warrenAt(bx, y + 1, bz))) {
            return upside(BLACK_STEP, toWall);
        }
        if (this.builtAt(bx, y - 1, bz) && pane(this.warrenAt(bx, y - 1, bz))) {
            return BLACK_CHISELED;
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

    /**
     * Two blocks out from the castle (1.47.0): buttresses where each cell's walls meet the next (capped with a step under the roof)
     * and a ledge along every floor between them, so no outer wall is flat.
     */
    @Nullable
    private BlockState buttress(int gx, int gz, int k, int ly) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int wx = gx + 2 * d.getStepX();
            int wz = gz + 2 * d.getStepZ();
            if (!this.built(wx, wz, k, ly)) {
                continue;
            }
            boolean wall = this.occupied(wx, wz, k);
            int along = Math.floorMod(d.getStepX() != 0 ? gz : gx, C);
            if (along == 0 || along == C - 1) {
                if (wall) {
                    return ly == 0 ? BLACK : BLACK_BRICKS;
                }
                return ly == 0 ? BLACK_BRICK_STEP.setValue(StairBlock.FACING, d) : null;
            }
            if (ly == 0 && k > 0 && wall && this.occupied(wx, wz, k - 1)) {
                return LEDGE;
            }
        }
        return null;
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

    /**
     * The castle's own chest tables (1.49.0): each the game's table it is named after, and now and then the Void Key, which is
     * only found here.
     */
    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("otherside", "chests/void_castle/" + path.substring(path.lastIndexOf('/') + 1)));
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
        // nothing stands out in front of the gate (1.47.0: the avenue no longer runs out alone past the rest)
        for (int i = IC - 3; i <= IC + 3; i++) {
            for (int j = JG + 1; j < N; j++) {
                this.h[i][j] = 0;
            }
        }
        // the arena under its dome in the middle, the great hall before it, and the avenue to them between rooms
        for (int i = IC - 3; i <= IC + 3; i++) {
            for (int j = JC - 4; j <= JC + 2; j++) {
                this.h[i][j] = Math.max(this.h[i][j], ARENA_K + 1);
            }
        }
        for (int i = IC - 2; i <= IC + 2; i++) {
            for (int j = JC + 3; j <= JC + 5; j++) {
                this.h[i][j] = Math.max(this.h[i][j], 3);
            }
            for (int j = JC + 6; j <= JG; j++) {
                this.h[i][j] = Math.max(this.h[i][j], 2);
            }
        }
        this.h[IC][JG] = Math.max(this.h[IC][JG], 4);
        // the great library (1.48.0; four storeys since 1.49.0): under its skylight, nothing over it
        for (int i = LIB_I0; i < LIB_I0 + LIB_W; i++) {
            for (int j = LIB_J0; j < LIB_J0 + LIB_D; j++) {
                this.h[i][j] = LIB_K;
            }
        }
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
        this.addRoom(IC - 2, JC + 3, IC + 2, JC + 5, 0, 1, Kind.HALL, r);
        this.addRoom(IC, JC + 6, IC, JG, 0, 1, Kind.AVENUE, r);
        this.addRoom(IC - 3, JC - 4, IC + 3, JC + 2, 0, ARENA_K - 1, Kind.ARENA, r);
        this.addRoom(LIB_I0, LIB_J0, LIB_I0 + LIB_W - 1, LIB_J0 + LIB_D - 1, 0, LIB_K - 1, Kind.GRAND_LIBRARY, r);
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
                        // the arena is shut off: the only way in is the sealed gate from the great hall
                        if (b < 0 || b == a || this.rooms.get(b).k0 != k || this.rooms.get(a).kind == Kind.ARENA
                                || this.rooms.get(b).kind == Kind.ARENA) {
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

    /**
     * A door through the two walls east of (dir 0) or south of (dir 1) cell (i, j) on storey k, from room a to room b. A wide
     * door is arched: each room's own steps upside down in its top corners.
     */
    private void door(int k, int i, int j, int dir, Room a, Room b) {
        boolean narrow = small(a.kind) || small(b.kind);
        int u0 = narrow ? 3 : 2;
        int u1 = narrow ? 3 : 4;
        int top = narrow ? 2 : 3;
        int y0 = F + k * H;
        for (int u = u0; u <= u1; u++) {
            for (int layer = 0; layer < 2; layer++) {
                Room own = layer == 0 ? a : b;
                int x;
                int z;
                Direction jamb;
                if (dir == 0) {
                    x = X0 + i * C + C - 1 + layer;
                    z = Z0 + j * C + u;
                    jamb = u == u0 ? Direction.NORTH : Direction.SOUTH;
                } else {
                    x = X0 + i * C + u;
                    z = Z0 + j * C + C - 1 + layer;
                    jamb = u == u0 ? Direction.WEST : Direction.EAST;
                }
                for (int y = y0; y <= y0 + top; y++) {
                    boolean corner = !narrow && y == y0 + top && (u == u0 || u == u1);
                    this.decor.put(key(x, y, z), corner ? PALETTES[own.palette].step(jamb, true) : AIR);
                }
            }
            if (dir == 0) {
                a.reserved.add(tile(X0 + i * C + C - 2, Z0 + j * C + u));
                b.reserved.add(tile(X0 + (i + 1) * C + 1, Z0 + j * C + u));
            } else {
                a.reserved.add(tile(X0 + i * C + u, Z0 + j * C + C - 2));
                b.reserved.add(tile(X0 + i * C + u, Z0 + (j + 1) * C + 1));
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
                    if (low >= 0 && low != up.id && this.rooms.get(low).kind != Kind.ARENA) {
                        cand.add(new int[]{low, up.id, i, j});
                    }
                }
            }
        }
        Collections.shuffle(cand, r);
        // the cells each pair of rooms (one over the other) share
        Map<Long, List<int[]>> pairs = new LinkedHashMap<>();
        for (int[] c : cand) {
            pairs.computeIfAbsent(((long) c[0] << 32) | c[1], p -> new ArrayList<>()).add(c);
        }
        List<List<int[]>> order = new ArrayList<>(pairs.values());
        // from the bottom up (a room's way in is laid before its way out, so a tower one cell wide always has room for both);
        // a tight passage can't take a ladder's post: climb out of it only when nothing else will do (it widens)
        order.sort(Comparator.<List<int[]>>comparingInt(p -> this.rooms.get(p.get(0)[1]).k0)
                .thenComparing(p -> this.rooms.get(p.get(0)[0]).kind == Kind.NARROW));
        for (List<int[]> pair : order) {
            Room low = this.rooms.get(pair.get(0)[0]);
            Room up = this.rooms.get(pair.get(0)[1]);
            if (uf.find(low.id) == uf.find(up.id) && r.nextFloat() >= 0.03F) {
                continue;
            }
            // since 1.47.0 a spiral stair round a post wherever one fits in any of their cells, a ladder only where none would
            boolean joined = false;
            for (int[] c : pair) {
                if (this.spiral(low, up, c[2], c[3], r)) {
                    joined = true;
                    break;
                }
            }
            for (int n = 0; n < pair.size() && !joined && uf.find(low.id) != uf.find(up.id); n++) {
                joined = this.ladder(low, up, pair.get(n)[2], pair.get(n)[3], r);
            }
            if (joined) {
                uf.union(low.id, up.id);
            }
        }
    }

    /** The ring round the middle of a cell (cell coordinates, round clockwise), where a spiral stair's steps go. */
    private static final int[][] RING = {{2, 2}, {3, 2}, {4, 2}, {4, 3}, {4, 4}, {3, 4}, {2, 4}, {2, 3}};

    /**
     * A spiral stair (1.47.0) in cell (i, j) from {@code low} up into {@code up}: six steps of the lower room's own stairs round a
     * post in the middle, one for each block of the storey, the last set in the floor above; the three before it climb through a
     * hole in that floor (room for the head), and a lamp stands on the post up there.
     */
    private boolean spiral(Room low, Room up, int i, int j, Random r) {
        if (low.kind == Kind.NARROW || low.kind == Kind.AVENUE || low.kind == Kind.ARENA || up.kind == Kind.NARROW
                || up.floorY() - low.floorY() != H) {
            return false;
        }
        int ox = X0 + i * C;
        int oz = Z0 + j * C;
        int start = r.nextInt(RING.length);
        int turn = r.nextBoolean() ? 1 : -1;
        int[][] p = new int[RING.length][];
        for (int n = 0; n < RING.length; n++) {
            p[n] = RING[Math.floorMod(start + turn * n, RING.length)];
        }
        List<Long> lowTiles = new ArrayList<>();
        for (int a = 2; a <= 4; a++) {
            for (int b = 2; b <= 4; b++) {
                lowTiles.add(tile(ox + a, oz + b));
            }
        }
        // the way onto the first step and off the last, from outside the ring
        List<Long> lowWay = outward(ox, oz, p[0]);
        List<Long> upTiles = new ArrayList<>(List.of(tile(ox + 3, oz + 3), tile(ox + p[2][0], oz + p[2][1]), tile(ox + p[3][0], oz + p[3][1]),
                tile(ox + p[4][0], oz + p[4][1]), tile(ox + p[5][0], oz + p[5][1]), tile(ox + p[6][0], oz + p[6][1])));
        List<Long> upWay = outward(ox, oz, p[5]);
        for (long t : lowTiles) {
            if (low.reserved.contains(t) || this.pillar(low, BlockPos.getX(t), BlockPos.getZ(t))) {
                return false;
            }
        }
        for (long t : upTiles) {
            if (up.reserved.contains(t)) {
                return false;
            }
        }
        for (long t : lowWay) {
            if (this.pilaster(low, BlockPos.getX(t), BlockPos.getZ(t))) {
                return false;
            }
        }
        for (long t : upWay) {
            if (this.pilaster(up, BlockPos.getX(t), BlockPos.getZ(t))) {
                return false;
            }
        }
        Palette pal = PALETTES[low.palette];
        // laid tentatively: taken back if its steps or its hole would cut a door off from the rest of either room
        Map<Long, BlockState> was = new HashMap<>();
        Set<Long> lowWas = new HashSet<>(low.reserved);
        Set<Long> upWas = new HashSet<>(up.reserved);
        BiConsumer<Long, BlockState> lay = (key, state) -> {
            was.putIfAbsent(key, this.decor.get(key));
            this.decor.put(key, state);
        };
        for (int y = low.floorY() + 1; y < up.floorY(); y++) {
            lay.accept(key(ox + 3, y, oz + 3), pal.post);
        }
        for (int n = 0; n < 6; n++) {
            Direction go = Direction.fromDelta(p[n + 1][0] - p[n][0], 0, p[n + 1][1] - p[n][1]);
            lay.accept(key(ox + p[n][0], low.floorY() + 1 + n, oz + p[n][1]), pal.step(go, false));
        }
        // the hole over the top steps, and a lamp on the post up there
        lay.accept(key(ox + p[2][0], up.floorY(), oz + p[2][1]), AIR);
        lay.accept(key(ox + p[3][0], up.floorY(), oz + p[3][1]), AIR);
        lay.accept(key(ox + p[4][0], up.floorY(), oz + p[4][1]), AIR);
        lay.accept(key(ox + 3, up.floorY() + 1, oz + 3), BLACK_WALL);
        lay.accept(key(ox + 3, up.floorY() + 2, oz + 3), LANTERN);
        low.reserved.addAll(lowWay);
        up.reserved.addAll(upWay);
        up.reserved.add(tile(ox + p[5][0], oz + p[5][1]));
        up.reserved.add(tile(ox + p[6][0], oz + p[6][1]));
        // and a way kept clear round the hole, so nothing along the walls shuts a door in between it and the hole
        for (int n = 2; n <= 4; n++) {
            up.reserved.addAll(outward(ox, oz, p[n]));
        }
        boolean ok = this.flows(low) && this.flows(up);
        if (!ok) {
            was.forEach((key, state) -> {
                if (state == null) {
                    this.decor.remove(key);
                } else {
                    this.decor.put(key, state);
                }
            });
            low.reserved.retainAll(lowWas);
            up.reserved.retainAll(upWas);
            return false;
        }
        low.reserved.addAll(lowTiles);
        up.reserved.addAll(upTiles);
        this.stairs++;
        return true;
    }

    /** The tiles just outside the ring next to a place on it. */
    private static List<Long> outward(int ox, int oz, int[] at) {
        List<Long> out = new ArrayList<>();
        if (at[0] != 3) {
            out.add(tile(ox + at[0] + Integer.signum(at[0] - 3), oz + at[1]));
        }
        if (at[1] != 3) {
            out.add(tile(ox + at[0], oz + at[1] + Integer.signum(at[1] - 3)));
        }
        return out;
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
        // where a spiral stair comes up into this cell, its post (with the lamp on it) can carry a ladder on up instead
        int cx = X0 + i * C + 3;
        int cz = Z0 + j * C + 3;
        if (this.decor.get(key(cx, low.floorY() + 1, cz)) != BLACK_WALL) {
            return false;
        }
        for (int n = 0; n < 4; n++) {
            Direction away = Direction.from2DDataValue((start + n) % 4);
            int lx = cx + away.getStepX();
            int lz = cz + away.getStepZ();
            if (low.reserved.contains(tile(lx, lz)) || up.reserved.contains(tile(lx, lz))) {
                continue;
            }
            BlockState post = PALETTES[low.palette].post;
            for (int y = low.floorY() + 1; y < up.floorY(); y++) {
                this.decor.put(key(cx, y, cz), post);
                this.decor.put(key(lx, y, lz), ladder(away));
            }
            this.decor.put(key(lx, up.floorY(), lz), ladder(away));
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
        // the arched gate from the great hall into the arena, shut by the seal (see arenaAt)
        Room hall = this.hall();
        for (int x = -2; x <= 2; x++) {
            for (int y = F; y <= F + 6; y++) {
                boolean corner = y == F + 6 && Math.abs(x) == 2;
                this.decor.put(key(x, y, SEAL_Z + 1), corner ? PALETTES[hall.palette].step(x < 0 ? Direction.WEST : Direction.EAST, true) : AIR);
            }
            hall.reserved.add(tile(x, SEAL_Z + 2));
            hall.reserved.add(tile(x, SEAL_Z + 3));
        }
        // a few small doors out onto the island from the ground floor
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                int a = this.room(i, j, 0);
                if (a < 3) {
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
                x = X0 + o[0] * C + (o[3] > 0 ? C - 1 : 0);
                z = Z0 + o[1] * C + 3;
                fx = x - o[3];
                fz = z;
            } else {
                x = X0 + o[0] * C + 3;
                z = Z0 + o[1] * C + (o[3] > 0 ? C - 1 : 0);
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
        if (gx < -2 || gz < -2 || gy < 0 || gx > N * C + 1 || gz > N * C + 1) {
            return null;
        }
        int k = gy / H;
        int ly = gy % H;
        if (k > KMAX) {
            return null;
        }
        int i = Math.floorDiv(gx, C);
        int j = Math.floorDiv(gz, C);
        if (k < ARENA_K && arenaCell(i, j)) {
            return this.arenaAt(x, y, z);
        }
        int a = this.room(i, j, k);
        int b = this.room(i, j, k - 1);
        if (a >= 0 && (ly != 0 || a == b)) {
            return this.inRoom(this.rooms.get(a), i, j, k, x, y, z);
        }
        if (a >= 0) {
            // its floor, with the band of its walls round the edge
            Room rm = this.rooms.get(a);
            return rm.inside(x, z) ? this.floor(rm, x, z) : PALETTES[rm.palette].band;
        }
        if (b >= 0) {
            if (ly == 0) {
                Room under = this.rooms.get(b);
                BlockState sky = under.kind == Kind.GRAND_LIBRARY ? this.skylight(under, x, z) : null;
                return sky != null ? sky : roofAt(x, z);
            }
            if (ly <= 2) {
                BlockState p = this.parapet(i, j, k, Math.floorMod(gx, C), Math.floorMod(gz, C), ly, gx + gz);
                if (p != null) {
                    return p;
                }
            }
        }
        BlockState s = this.shell(gx, gz, k, ly, x, y, z);
        return s != null ? s : this.buttress(gx, gz, k, ly);
    }

    private static boolean arenaCell(int i, int j) {
        return i >= IC - 3 && i <= IC + 3 && j >= JC - 4 && j <= JC + 2;
    }

    /**
     * A place in one of a room's cells: inside, its air (and its pillars, pilasters and cornice); on the ring round it, its own wall
     * (1.47.0: no room shares a wall with another), with a post at its corners and wherever two of its cells meet, and its windows
     * where the other side is outside.
     */
    private BlockState inRoom(Room rm, int i, int j, int k, int x, int y, int z) {
        if (rm.inside(x, z)) {
            return this.roomAir(rm, x, y, z);
        }
        boolean west = x < rm.x0();
        boolean east = x > rm.x1();
        boolean north = z < rm.z0();
        boolean south = z > rm.z1();
        Palette pal = PALETTES[rm.palette];
        if ((west || east) && (north || south)) {
            return pal.post;
        }
        int u = west || east ? Math.floorMod(z - Z0, C) : Math.floorMod(x - X0, C);
        if (u == 0 || u == C - 1) {
            return pal.post;
        }
        int ni = west ? i - 1 : east ? i + 1 : i;
        int nj = north ? j - 1 : south ? j + 1 : j;
        if (this.room(ni, nj, k) < 0) {
            BlockState w = this.window(rm, u, y);
            if (w != null) {
                return w;
            }
        }
        return pal.at(x, y, z);
    }

    /** The edge of a roof over a drop: a parapet, with merlons. */
    @Nullable
    private BlockState parapet(int i, int j, int k, int li, int lj, int ly, int sum) {
        boolean edge = li == 0 && this.drop(i - 1, j, k) || li == C - 1 && this.drop(i + 1, j, k)
                || lj == 0 && this.drop(i, j - 1, k) || lj == C - 1 && this.drop(i, j + 1, k);
        if (!edge) {
            return null;
        }
        return ly == 1 ? BLACK : (sum & 1) == 1 ? BLACK_BRICKS : null;
    }

    private boolean drop(int i, int j, int k) {
        return this.room(i, j, k) < 0 && this.room(i, j, k - 1) < 0;
    }

    /** Inside a room: air, but a tight passage's rock, a big room's pillars, the pilasters along its walls and a cornice at the top. */
    private BlockState roomAir(Room rm, int x, int y, int z) {
        Palette pal = PALETTES[rm.palette];
        if (rm.kind == Kind.NARROW) {
            int ly = y - rm.floorY();
            return ly >= 4 || !rm.open.contains(tile(x, z)) ? pal.at(x, y, z) : AIR;
        }
        if (this.pillar(rm, x, z) || this.pilaster(rm, x, z)) {
            return pal.post;
        }
        if (y == rm.ceilY() - 1) {
            boolean w = x == rm.x0();
            boolean e = x == rm.x1();
            boolean n = z == rm.z0();
            boolean s = z == rm.z1();
            if ((w || e) && (n || s)) {
                return pal.band;
            }
            if (w || e || n || s) {
                return pal.step(w ? Direction.WEST : e ? Direction.EAST : n ? Direction.NORTH : Direction.SOUTH, true);
            }
        }
        return AIR;
    }

    /** Big rooms keep a pillar (two blocks a side) where four of their cells meet. */
    private boolean pillar(Room rm, int x, int z) {
        if (!(rm.kind == Kind.HALL || rm.kind == Kind.GALLERY || rm.kind == Kind.CHAPEL || rm.kind == Kind.LIBRARY)) {
            return false;
        }
        int lx = Math.floorMod(x - X0, C);
        int lz = Math.floorMod(z - Z0, C);
        if (lx != 0 && lx != C - 1 || lz != 0 && lz != C - 1) {
            return false;
        }
        int bi = Math.floorDiv(x - X0, C) + (lx == 0 ? 0 : 1);
        int bj = Math.floorDiv(z - Z0, C) + (lz == 0 ? 0 : 1);
        return bi > rm.i0 && bi <= rm.i1 && bj > rm.j0 && bj <= rm.j1;
    }

    /** A pilaster (1.47.0): two blocks of post standing out from the wall wherever two of the room's cells meet along it. */
    private boolean pilaster(Room rm, int x, int z) {
        if (rm.kind == Kind.NARROW || rm.kind == Kind.ARENA || !rm.inside(x, z)) {
            return false;
        }
        if (x == rm.x0() || x == rm.x1()) {
            int lz = Math.floorMod(z - Z0, C);
            if (lz == 0 || lz == C - 1) {
                return true;
            }
        }
        if (z == rm.z0() || z == rm.z1()) {
            int lx = Math.floorMod(x - X0, C);
            return lx == 0 || lx == C - 1;
        }
        return false;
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
            case HALL, AVENUE, ARENA -> hash(x, 2, z) < 0.03D ? GILDED : check ? POLISHED : BLACK;
            case GRAND_LIBRARY -> Math.abs(x - (rm.x0() + rm.x1()) / 2) <= 3 ? (check ? POLISHED : BLACK) : Blocks.DARK_OAK_PLANKS.defaultBlockState();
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
            case GRAND_LIBRARY -> u >= 2 && u <= 4 && ry > GALLERIES[GALLERIES.length - 1] && ry < tall ? this.glass(u, y) : null;
            case NARROW -> u == 3 && ry == 2 ? BARS : null;
            case STORAGE, KITCHEN -> u == 3 && (ry == 2 || ry == 3) ? BARS : null;
            default -> u == 3 && (ry == 2 || ry == 3) ? this.glassA : null;
        };
    }

    // ---------------------------------------------------------------------
    // The arena (1.47.0)
    // ---------------------------------------------------------------------

    /** Where the arena's wall begins to curve over into its dome, and its crown (blocks over its floor). */
    public static final int DOME_AT = 12;
    public static final int DOME_TOP = 22;

    private static BlockState seal(boolean lock) {
        return com.marco.otherside.OtherSide.VOID_SEAL.get().defaultBlockState().setValue(com.marco.otherside.block.VoidSealBlock.LOCK, lock);
    }

    /** How far from the arena's middle it is open at {@code ry} blocks over its floor. */
    public static double arenaOpen(int ry) {
        if (ry <= DOME_AT) {
            return ARENA_R;
        }
        double t = (ry - DOME_AT) / (double) (DOME_TOP - DOME_AT);
        return ARENA_R * Math.sqrt(Math.max(0.0D, 1.0D - t * t));
    }

    /** Whether a place is in the arena's open space (over its floor, under its dome). */
    public static boolean inArena(double x, double y, double z) {
        double dx = x - (ARENA_X + 0.5D);
        double dz = z - (ARENA_Z + 0.5D);
        int ry = (int) Math.floor(y) - F;
        return ry >= 0 && ry < DOME_TOP && Math.sqrt(dx * dx + dz * dz) < arenaOpen(ry) - 0.5D;
    }

    /**
     * The arena: a round floor of black stone ringed and spoked, with glowing runes; a wall of carved pilasters with lamps and
     * stained glass between, curving over into a ribbed dome hung with soul lanterns; a throne on a dais at its north end; and the
     * arched gate from the great hall, shut by the Void Seal until a Void Key opens its lock.
     */
    private BlockState arenaAt(int x, int y, int z) {
        double dx = x - ARENA_X;
        double dz = z - ARENA_Z;
        double r = Math.sqrt(dx * dx + dz * dz);
        int ry = y - F;
        if (Math.abs(x) <= 2 && z >= ARENA_Z + ARENA_R - 2 && z <= SEAL_Z && ry >= 0 && ry <= 6 && (ry < 6 || Math.abs(x) <= 1)) {
            return z == SEAL_Z ? seal(x == LOCK.getX() && y == LOCK.getY()) : AIR;
        }
        if (ry < 0) {
            return this.arenaFloor(x, z, r, dx, dz);
        }
        double open = arenaOpen(ry);
        if (r < open - 0.5D) {
            return this.arenaInside(x, z, r, ry, dx, dz);
        }
        if (r < open + 1.0D) {
            return this.arenaFace(r, ry, dx, dz, x, y, z);
        }
        return BRICKS;
    }

    private static boolean ring(double r, double at) {
        return r >= at - 0.5D && r < at + 0.5D;
    }

    /** How far (blocks, along the circle) a place is from the nearest of {@code count} even marks round it, offset by {@code off} turns. */
    private static double fromMark(double dx, double dz, double r, int count, double off) {
        double turns = Math.atan2(dz, dx) / (Math.PI * 2.0D) * count - off;
        double frac = turns - Math.floor(turns + 0.5D);
        return Math.abs(frac) / count * Math.PI * 2.0D * r;
    }

    private BlockState arenaFloor(int x, int z, double r, double dx, double dz) {
        if (r > ARENA_R + 1.0D) {
            return BRICKS;
        }
        if (r < 2.5D) {
            return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        if (r < 3.5D) {
            return GILDED;
        }
        if (ring(r, 7.0D) || ring(r, 13.0D)) {
            return BLACK_CHISELED;
        }
        if (ring(r, 18.0D)) {
            return CHISELED;
        }
        if (r >= 9.5D && r < 11.0D && fromMark(dx, dz, r, 8, 0.5D) < 1.0D) {
            return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        if (r < 18.0D && fromMark(dx, dz, r, 12, 0.0D) < 0.6D) {
            return POLISHED;
        }
        if (r >= 19.5D) {
            return BLACKSTONE;
        }
        return hash(x, F - 1, z) < 0.35D ? BLACK_BRICKS : BLACK;
    }

    private BlockState arenaInside(int x, int z, double r, int ry, double dx, double dz) {
        // the dais and the throne at the north end, soul fires either side of it
        if (dz <= -15.0D && Math.abs(dx) <= 4.0D) {
            if (ry == 0) {
                if (dz == -15.0D) {
                    return BLACK_STEP.setValue(StairBlock.FACING, Direction.NORTH);
                }
                return Math.abs(dx) == 4.0D ? BLACK_CHISELED : BLACK;
            }
            if (ry == 1 && dx == 0.0D && dz == -18.0D) {
                return BLACK_STEP.setValue(StairBlock.FACING, Direction.NORTH);
            }
            if (dx == 0.0D && dz == -19.0D && ry <= 3) {
                return ry == 3 ? GILDED : BLACK_WALL;
            }
            if (Math.abs(dx) == 1.0D && dz == -19.0D && ry == 1) {
                return GILDED;
            }
            if (Math.abs(dx) == 1.0D && dz == -19.0D && ry == 2) {
                return candles(4);
            }
            if (Math.abs(dx) == 3.0D && dz == -16.0D && ry == 1) {
                return Blocks.SOUL_CAMPFIRE.defaultBlockState();
            }
        }
        // lanterns hung from the dome: one in the middle, eight round it
        boolean middle = dx == 0.0D && dz == 0.0D;
        boolean round = false;
        for (int n = 0; n < 8 && !middle; n++) {
            double a = Math.PI * 2.0D * n / 8.0D + Math.PI / 8.0D;
            if (x == ARENA_X + (int) Math.round(Math.cos(a) * 9.0D) && z == ARENA_Z + (int) Math.round(Math.sin(a) * 9.0D)) {
                round = true;
                break;
            }
        }
        if (middle || round) {
            int lamp = middle ? 14 : 15;
            if (ry == lamp) {
                return SOUL_HANGING;
            }
            if (ry > lamp) {
                return CHAIN;
            }
        }
        return AIR;
    }

    private BlockState arenaFace(double r, int ry, double dx, double dz, int x, int y, int z) {
        boolean pilaster = fromMark(dx, dz, r, 24, 0.0D) < 1.0D;
        if (pilaster) {
            boolean lamp = (ry == 3 || ry == 9) && Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI * 2.0D) * 24.0D), 2) == 0;
            return lamp ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState() : BLACK_CHISELED;
        }
        if (ry == 0) {
            return POLISHED;
        }
        if (ry == 4 || ry == DOME_AT - 2) {
            return BLACK;
        }
        if (ry >= 5 && ry <= 8 && Math.floorMod((int) Math.floor(Math.atan2(dz, dx) / (Math.PI * 2.0D) * 24.0D), 2) == 0) {
            return this.glass((int) Math.round(r * Math.atan2(dz, dx)), y);
        }
        return hash(x, y, z) < 0.07D ? BLACK_CRACKED : BLACK_BRICKS;
    }

    // ---------------------------------------------------------------------
    // Furnishing the rooms
    // ---------------------------------------------------------------------

    private boolean free(Room rm, int x, int z) {
        return rm.inside(x, z) && !rm.reserved.contains(tile(x, z)) && !this.pillar(rm, x, z) && !this.pilaster(rm, x, z)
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
        if (!this.decor.containsKey(k)) {
            rm.placed.add(k);
        }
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
        if (rm.kind == Kind.ARENA) {
            return;
        }
        if (rm.kind == Kind.GRAND_LIBRARY) {
            this.grandLibrary(rm, r);
            return;
        }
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
                if (this.decor.containsKey(key(cx, top, cz)) || this.decor.containsKey(key(cx, y, cz))) {
                    continue; // the post of a spiral stair
                }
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
        switch (rm.kind) {
            case HALL, AVENUE -> this.banners(rm, 4);
            case DINING, CHAPEL, GALLERY -> this.banners(rm, 6);
            case CORRIDOR -> this.banners(rm, 9);
            default -> {
            }
        }
        if (!this.flows(rm)) {
            for (long k : rm.middle) {
                this.decor.remove(k);
            }
            rm.middle.clear();
        }
        if (!this.flows(rm)) {
            // a spiral stair stands fast in the middle: then what is along the walls can shut a door in; bare it
            for (long k : rm.placed) {
                this.decor.remove(k);
            }
        }
    }

    private static final Block[] BANNERS = {Blocks.RED_WALL_BANNER, Blocks.PURPLE_WALL_BANNER, Blocks.BLUE_WALL_BANNER,
            Blocks.GREEN_WALL_BANNER, Blocks.BROWN_WALL_BANNER, Blocks.GRAY_WALL_BANNER, Blocks.CYAN_WALL_BANNER, Blocks.BLACK_WALL_BANNER};

    /** Banners of the room's cloth hung on its walls, one every {@code every} blocks round it, never over a window or a door. */
    private void banners(Room rm, int every) {
        int y = rm.floorY() + 3;
        BlockState banner = BANNERS[rm.cloth].defaultBlockState();
        List<int[]> ring = this.ringTiles(rm);
        for (int n = every / 2; n < ring.size(); n += every) {
            int[] t = ring.get(n);
            int x = t[0];
            int z = t[1];
            boolean w = x == rm.x0();
            boolean e = x == rm.x1();
            boolean no = z == rm.z0();
            boolean s = z == rm.z1();
            if ((w || e) && (no || s) || rm.reserved.contains(tile(x, z)) || this.pilaster(rm, x, z) || this.pillar(rm, x, z)) {
                continue;
            }
            if (this.decor.containsKey(key(x, y, z)) || this.decor.containsKey(key(x, y - 1, z)) || this.decor.containsKey(key(x, y - 2, z))) {
                continue;
            }
            Direction out = w ? Direction.EAST : e ? Direction.WEST : no ? Direction.SOUTH : Direction.NORTH;
            BlockState behind = this.warrenAt(x - out.getStepX(), y, z - out.getStepZ());
            BlockState below = this.warrenAt(x - out.getStepX(), y - 1, z - out.getStepZ());
            if (behind == null || !behind.canOcclude() || below == null || !below.canOcclude()) {
                continue;
            }
            this.put(rm, x, y, z, banner.setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, out), false);
        }
    }

    private boolean walkable(Room rm, int x, int y, int z) {
        if (!rm.inside(x, z) || this.pillar(rm, x, z) || this.pilaster(rm, x, z)) {
            return false;
        }
        if (this.decor.get(key(x, y - 1, z)) == AIR) {
            return false; // the hole a spiral stair comes up through: one can drop down it but not climb back out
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
                boolean carved = dy == 1 && hash(t[0], y, t[1]) < 0.3D;
                this.put(rm, t[0], y + dy, t[1], carved ? Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, inward(rm, t[0], t[1])) : BOOKS, false);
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

    /** The great library's galleries round its walls (blocks over its floor): one at each storey over the first (1.49.0: three). */
    public static final int GALLERY_1 = H;
    public static final int GALLERY_2 = 2 * H;
    public static final int[] GALLERIES = {H, 2 * H, 3 * H};
    private static final int BAND = 4;
    private static final BlockState PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState RAIL = Blocks.DARK_OAK_FENCE.defaultBlockState();
    private static final BlockState LOG = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();

    /**
     * A flight of stairs in the great library (1.49.0): its first step at ({@code x}, {@code base} + 1, {@code z}), each next one a
     * block further {@code up} and a block higher, {@code rise} steps in all, {@code width} wide toward {@code across}.
     */
    public record Flight(int x, int z, Direction up, int base, int rise, Direction across, int width) {
    }

    private final List<Flight> flights = new ArrayList<>();
    private int bridges;

    /** The great library's flights of stairs (GameTests). */
    public List<Flight> libraryFlights() {
        return this.flights;
    }

    /** The bridges across the great library between its galleries (GameTests). */
    public int libraryBridges() {
        return this.bridges;
    }

    /** Whether (lx, lz) of the great library lies under its galleries (the band round its walls). */
    private static boolean band(Room rm, int lx, int lz) {
        int w = rm.x1() - rm.x0();
        int d = rm.z1() - rm.z0();
        return lx >= 0 && lz >= 0 && lx <= w && lz <= d && (lx < BAND || lx > w - BAND || lz < BAND || lz > d - BAND);
    }

    /** A step of a stair one climbs going {@code up} (its tall back that way). */
    private static BlockState step(Direction up) {
        return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static BlockState shelf(int x, int y, int z, Direction face, double carved) {
        return hash(x, y, z) < carved ? Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, face) : BOOKS;
    }

    /**
     * Lays a flight (steps, and under them a solid body: bookshelves on its sides, planks within) and notes in {@code holes} the
     * tiles of the level it climbs to that must stay open over the last steps, so one's head clears it.
     */
    private void flight(Room rm, Flight f, Set<Long> holes) {
        for (int n = 1; n <= f.rise; n++) {
            for (int c = 0; c < f.width; c++) {
                int x = f.x + f.up.getStepX() * (n - 1) + f.across.getStepX() * c;
                int z = f.z + f.up.getStepZ() * (n - 1) + f.across.getStepZ() * c;
                this.put(rm, x, f.base + n, z, step(f.up), false);
                boolean side = c == 0 || c == f.width - 1;
                for (int y = f.base + 1; y < f.base + n; y++) {
                    this.put(rm, x, y, z, side ? shelf(x, y, z, f.up.getOpposite(), 0.0D) : PLANKS, false);
                }
                if (n >= f.rise - 3 && n < f.rise) {
                    holes.add(key(x, f.base + f.rise, z));
                }
            }
        }
        this.flights.add(f);
    }

    /** The tiles a flight stands on, and the one before its first step and after its last, by (lx, lz) of the room. */
    private static boolean flightCovers(Flight f, Room rm, int lxa, int lxb, int lza, int lzb) {
        for (int n = 0; n <= f.rise + 1; n++) {
            for (int c = 0; c < f.width; c++) {
                int lx = f.x - rm.x0() + f.up.getStepX() * (n - 1) + f.across.getStepX() * c;
                int lz = f.z - rm.z0() + f.up.getStepZ() * (n - 1) + f.across.getStepZ() * c;
                if (lx >= lxa && lx <= lxb && lz >= lza && lz <= lzb) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The great library (1.48.0; giant and laid anew from the seed since 1.49.0): four storeys high under a skylight, its walls lined
     * with books from the floor to the ceiling, three galleries running round them on posts with railings. A broad stair climbs from
     * the nave to the first gallery (at its south end, sometimes at its north end too); a narrower flight along the east or west
     * gallery climbs to each next one, and bridges may cross the hall between the upper galleries. The floor either side of the
     * nave is laid in bays, each of its own sort: rows of tall bookcases across it, stacks along it, reading corners with tables and
     * low walls of books, towers of books, studies round an enchanting table. Down the nave, reading tables with chairs and
     * candles; chandeliers hang over it all.
     */
    private void grandLibrary(Room rm, Random r) {
        int x0 = rm.x0();
        int z0 = rm.z0();
        int w = rm.x1() - x0;
        int d = rm.z1() - z0;
        int cx = w / 2;
        int fy = rm.floorY();
        int tall = rm.ceilY() - fy;
        int levels = GALLERIES.length;
        Set<Long> holes = new HashSet<>();
        Set<Long> gaps = new HashSet<>();
        // the broad stair to the first gallery: south from the end of the nave, sometimes also north from its head
        int half = r.nextBoolean() ? 1 : 2;
        boolean northStair = r.nextInt(3) == 0;
        Flight south = new Flight(x0 + cx - half, z0 + d - BAND - GALLERY_1 + 1, Direction.SOUTH, fy, GALLERY_1, Direction.EAST, 2 * half + 1);
        this.flight(rm, south, holes);
        for (int lx = cx - half; lx <= cx + half; lx++) {
            gaps.add(key(x0 + lx, fy + GALLERY_1, z0 + d - BAND + 1));
        }
        if (northStair) {
            Flight north = new Flight(x0 + cx - half, z0 + BAND + GALLERY_1 - 1, Direction.NORTH, fy, GALLERY_1, Direction.EAST, 2 * half + 1);
            this.flight(rm, north, holes);
            for (int lx = cx - half; lx <= cx + half; lx++) {
                gaps.add(key(x0 + lx, fy + GALLERY_1, z0 + BAND - 1));
            }
        }
        // cheeks either side of the broad stairs, with a railing on them
        for (Flight f : new ArrayList<>(this.flights)) {
            for (int n = 1; n <= f.rise; n++) {
                for (int s = -1; s <= f.width; s += f.width + 1) {
                    int x = f.x + f.across.getStepX() * s;
                    int z = f.z + f.up.getStepZ() * (n - 1);
                    for (int y = f.base + 1; y <= f.base + n; y++) {
                        this.put(rm, x, y, z, y == f.base + n ? PLANKS : LOG, false);
                    }
                    if (n < f.rise) {
                        this.put(rm, x, f.base + n + 1, z, RAIL, false);
                    }
                }
            }
        }
        // a narrower flight in the east or west gallery up to each next one, never two over each other on one side
        boolean west = r.nextBoolean();
        List<Flight> upper = new ArrayList<>();
        for (int g = 1; g < levels; g++) {
            int base = fy + GALLERIES[g - 1];
            int rise = GALLERIES[g] - GALLERIES[g - 1];
            Flight chosen = null;
            for (int attempt = 0; attempt < 24 && chosen == null; attempt++) {
                Direction up = r.nextBoolean() ? Direction.SOUTH : Direction.NORTH;
                int lo = BAND + 2;
                int hi = d - BAND - 2 - rise;
                int start = lo + r.nextInt(Math.max(1, hi - lo));
                int lz = up == Direction.SOUTH ? start : start + rise - 1;
                int lx = west ? 1 : w - 2;
                Flight f = new Flight(x0 + lx, z0 + lz, up, base, rise, Direction.EAST, 2);
                boolean door = false;
                int za = Math.min(start, start + rise - 1) - 2;
                int zb = Math.max(start, start + rise - 1) + 2;
                for (int z = za; z <= zb; z++) {
                    door |= rm.reserved.contains(tile(west ? x0 : x0 + w, z0 + z));
                }
                if (!door) {
                    chosen = f;
                }
            }
            if (chosen != null) {
                this.flight(rm, chosen, holes);
                upper.add(chosen);
                // a railing across the far end of the hole it climbs through
                Flight f = chosen;
                int endZ = f.z + f.up.getStepZ() * (f.rise - 5);
                for (int c = 0; c < f.width; c++) {
                    this.put(rm, f.x + c, f.base + f.rise + 1, endZ, RAIL, false);
                }
            }
            west = !west;
        }
        // bridges across the hall from one side's gallery to the other's, between the chandeliers
        Set<Long> bridgeTiles = new HashSet<>();
        for (int g = 1; g < levels; g++) {
            if (r.nextInt(10) >= 7) {
                continue;
            }
            int gy = fy + GALLERIES[g];
            List<Integer> spots = new ArrayList<>();
            for (int b = 13; b + 3 < d - BAND - 1; b += 12) {
                spots.add(b);
            }
            Collections.shuffle(spots, r);
            for (int b : spots) {
                boolean clash = false;
                for (Flight f : upper) {
                    clash |= flightCovers(f, rm, 0, w, b - 1, b + 4);
                }
                if (clash) {
                    continue;
                }
                for (int lx = BAND - 1; lx <= w - BAND + 1; lx++) {
                    for (int lz = b; lz <= b + 3; lz++) {
                        if (!band(rm, lx, lz)) {
                            this.put(rm, x0 + lx, gy, z0 + lz, PLANKS, false);
                            bridgeTiles.add(tile(x0 + lx, z0 + lz));
                        }
                        boolean end = lx == BAND - 1 || lx == w - BAND + 1;
                        if (end && lz > b && lz < b + 3) {
                            gaps.add(key(x0 + lx, gy, z0 + lz));
                        } else if (!band(rm, lx, lz) && (lz == b || lz == b + 3)) {
                            this.put(rm, x0 + lx, gy + 1, z0 + lz, RAIL, false);
                        }
                    }
                    if (!band(rm, lx, b) && Math.floorMod(lx - cx, 6) == 3) {
                        this.put(rm, x0 + lx, gy - 1, z0 + b + 1 + (lx & 1), LANTERN_HANGING, false);
                    }
                }
                this.bridges++;
                break;
            }
        }
        // the galleries, with railings along their inner edge (open where stairs and bridges come up), and posts under that edge
        for (int g = 0; g < levels; g++) {
            int gy = fy + GALLERIES[g];
            int below = g == 0 ? fy : fy + GALLERIES[g - 1];
            for (int lx = 0; lx <= w; lx++) {
                for (int lz = 0; lz <= d; lz++) {
                    int x = x0 + lx;
                    int z = z0 + lz;
                    if (!band(rm, lx, lz) || this.pilaster(rm, x, z) || holes.contains(key(x, gy, z))
                            || this.decor.containsKey(key(x, gy, z))) {
                        continue;
                    }
                    this.put(rm, x, gy, z, PLANKS, false);
                    boolean edge = !band(rm, lx + 1, lz) || !band(rm, lx - 1, lz) || !band(rm, lx, lz + 1) || !band(rm, lx, lz - 1);
                    if (!edge || gaps.contains(key(x, gy, z))) {
                        continue;
                    }
                    if (!this.decor.containsKey(key(x, gy + 1, z))) {
                        this.put(rm, x, gy + 1, z, RAIL, false);
                    }
                    boolean corner = (lx == BAND - 1 || lx == w - BAND + 1) && (lz == BAND - 1 || lz == d - BAND + 1);
                    boolean post = corner || (lx == BAND - 1 || lx == w - BAND + 1) && lz % 6 == 0 || (lz == BAND - 1 || lz == d - BAND + 1) && lx % 6 == 0;
                    if (post && !gaps.contains(key(x, below, z))) {
                        for (int y = below + 1; y < gy; y++) {
                            if (!this.decor.containsKey(key(x, y, z)) || this.decor.get(key(x, y, z)) == RAIL) {
                                this.put(rm, x, y, z, LOG, false);
                            }
                        }
                    }
                }
            }
        }
        // the walls lined with books on every level (on the top one, round the tall windows)
        for (int[] t : this.ringTiles(rm)) {
            int x = t[0];
            int z = t[1];
            if (this.pilaster(rm, x, z) || rm.reserved.contains(tile(x, z))) {
                continue;
            }
            boolean side = x == rm.x0() || x == rm.x1();
            int u = side ? Math.floorMod(z - Z0, C) : Math.floorMod(x - X0, C);
            for (int s = 0; s <= levels; s++) {
                int from = s == 0 ? 1 : GALLERIES[s - 1] + 1;
                int to = s < levels ? GALLERIES[s] - 2 : tall - 2;
                if (s == levels && u >= 2 && u <= 4) {
                    continue;
                }
                for (int ry = from; ry <= to; ry++) {
                    if (!this.decor.containsKey(key(x, fy + ry, z))) {
                        this.put(rm, x, fy + ry, z, shelf(x, fy + ry, z, inward(rm, x, z), 0.18D), false);
                    }
                }
            }
        }
        // the floor either side of the nave, in bays of their own sorts
        int stairFrom = d - BAND - GALLERY_1 - 1;
        int stairTo = northStair ? BAND + GALLERY_1 + 1 : BAND;
        for (int sideX = -1; sideX <= 1; sideX += 2) {
            int a = sideX < 0 ? BAND + 1 : cx + 5;
            int b = sideX < 0 ? cx - 5 : w - BAND - 1;
            int z = BAND + 1;
            while (z + 5 <= d - BAND - 1) {
                int len = Math.min(6 + r.nextInt(4), d - BAND - 1 - z + 1);
                int pick = r.nextInt(10);
                if (pick < 4) {
                    this.shelfRows(rm, a, b, z, z + len - 1, r);
                } else if (pick < 6) {
                    this.shelfStacks(rm, a, b, z, z + len - 1, r);
                } else if (pick < 8) {
                    this.readingBay(rm, a, b, z, z + len - 1, r);
                } else if (pick < 9) {
                    this.bookTower(rm, (a + b) / 2, z + len / 2, r);
                } else {
                    this.study(rm, (a + b) / 2, z + len / 2, r);
                }
                z += len + 1 + r.nextInt(2);
            }
        }
        // the nave: reading tables with chairs and candles, carpet down either side
        BlockState carpet = CLOTH[rm.cloth][1].defaultBlockState();
        for (int lz = stairTo + 2; lz < stairFrom; lz++) {
            boolean table = Math.floorMod(lz - BAND - 2, 7) < 5;
            for (int lx = cx - 3; lx <= cx + 3; lx++) {
                int x = x0 + lx;
                int z = z0 + lz;
                int off = lx - cx;
                if (this.decor.containsKey(key(x, fy + 1, z))) {
                    continue;
                }
                if (Math.abs(off) == 3) {
                    this.put(rm, x, fy + 1, z, carpet, false);
                } else if (table && Math.abs(off) <= 1) {
                    this.put(rm, x, fy + 1, z, TABLE, true);
                    if (off == 0 && Math.floorMod(lz, 2) == 0) {
                        this.put(rm, x, fy + 2, z, candles(1 + r.nextInt(3)), true);
                    }
                } else if (table && Math.abs(off) == 2 && Math.floorMod(lz, 2) == 1) {
                    this.put(rm, x, fy + 1, z, chair(off < 0 ? Direction.WEST : Direction.EAST), true);
                }
            }
        }
        if (!northStair) {
            this.put(rm, x0 + cx, fy + 1, z0 + BAND, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH), true);
        }
        this.put(rm, x0 + cx, fy + 1, z0 + stairFrom, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.NORTH), true);
        // lanterns hung under the galleries
        for (int[] t : this.ringTiles(rm)) {
            int lx = t[0] - x0;
            int lz = t[1] - z0;
            if (Math.floorMod(lx + lz, 8) != 4) {
                continue;
            }
            int mx = lx == 0 ? 2 : lx == w ? w - 2 : lx;
            int mz = lz == 0 ? 2 : lz == d ? d - 2 : lz;
            for (int level : GALLERIES) {
                long k = key(x0 + mx, fy + level - 1, z0 + mz);
                if (!this.decor.containsKey(k) && !this.decor.containsKey(key(x0 + mx, fy + level - 2, z0 + mz))
                        && this.decor.get(key(x0 + mx, fy + level, z0 + mz)) == PLANKS) {
                    this.put(rm, x0 + mx, fy + level - 1, z0 + mz, LANTERN_HANGING, false);
                }
            }
        }
        // chandeliers from the skylight's frame over the nave
        int top = rm.ceilY() - 1;
        for (int lz = 8; lz <= d - 6; lz += 12) {
            int x = x0 + cx;
            int z = z0 + lz;
            int drop = 3 + r.nextInt(3);
            for (int y = top; y > top - drop; y--) {
                this.put(rm, x, y, z, CHAIN, false);
            }
            int arm = top - drop;
            this.put(rm, x, arm, z, RAIL, false);
            this.put(rm, x, arm - 1, z, SOUL_HANGING, false);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                for (int n = 1; n <= 2; n++) {
                    this.put(rm, x + dir.getStepX() * n, arm, z + dir.getStepZ() * n, RAIL, false);
                }
                this.put(rm, x + dir.getStepX() * 2, arm - 1, z + dir.getStepZ() * 2, LANTERN_HANGING, false);
            }
        }
        // a few chests of old books along the walls
        int chests = 0;
        for (int[] t : this.ringTiles(rm)) {
            if (chests < 4 && this.decor.get(key(t[0], fy + 1, t[1])) != null && this.decor.get(key(t[0], fy + 1, t[1])).is(Blocks.BOOKSHELF)
                    && hash(t[0], 31, t[1]) < 0.03D && !this.pilaster(rm, t[0], t[1]) && !rm.reserved.contains(tile(t[0], t[1]))) {
                for (int ry = 2; ry <= GALLERY_1 - 2; ry++) {
                    this.decor.remove(key(t[0], fy + ry, t[1]));
                }
                this.chest(rm, t[0], t[1], "chests/stronghold_library");
                chests++;
            }
        }
    }

    /** Rows of tall bookcases across a bay (two deep, aisles of two between), some broken by a way through. */
    private void shelfRows(Room rm, int a, int b, int za, int zb, Random r) {
        int fy = rm.floorY();
        int tallest = 3 + r.nextInt(3);
        for (int lz = za; lz + 1 <= zb; lz += 4) {
            int gap = b - a > 10 ? a + 3 + r.nextInt(b - a - 6) : Integer.MIN_VALUE;
            for (int lx = a; lx <= b; lx++) {
                if (lx == gap || lx == gap + 1) {
                    continue;
                }
                int x = rm.x0() + lx;
                for (int row = 0; row < 2; row++) {
                    int z = rm.z0() + lz + row;
                    for (int ry = 1; ry <= tallest; ry++) {
                        this.put(rm, x, fy + ry, z, shelf(x, fy + ry, z, row == 0 ? Direction.NORTH : Direction.SOUTH, 0.12D), true);
                    }
                }
                boolean end = lx == a || lx == b || lx == gap - 1 || lx == gap + 2;
                if (end && tallest <= 4) {
                    this.put(rm, x, fy + tallest + 1, rm.z0() + lz + (lx & 1), LANTERN, true);
                }
            }
        }
    }

    /** Stacks of books along a bay, one deep, with narrow aisles between. */
    private void shelfStacks(Room rm, int a, int b, int za, int zb, Random r) {
        int fy = rm.floorY();
        int tallest = 3 + r.nextInt(2);
        for (int lx = a + 1; lx <= b - 1; lx += 3) {
            int x = rm.x0() + lx;
            for (int lz = za + 1; lz <= zb - 1; lz++) {
                int z = rm.z0() + lz;
                for (int ry = 1; ry <= tallest; ry++) {
                    this.put(rm, x, fy + ry, z, shelf(x, fy + ry, z, (lz & 1) == 0 ? Direction.EAST : Direction.WEST, 0.15D), true);
                }
            }
            this.put(rm, x, fy + tallest + 1, rm.z0() + za + 1, LANTERN, true);
        }
    }

    /** A reading corner: a low wall of books round it, carpet within, a long table or two with chairs and candles. */
    private void readingBay(Room rm, int a, int b, int za, int zb, Random r) {
        int fy = rm.floorY();
        BlockState carpet = CLOTH[(rm.cloth + 1 + r.nextInt(CLOTH.length - 1)) % CLOTH.length][1].defaultBlockState();
        int mid = (a + b) / 2;
        for (int lx = a; lx <= b; lx++) {
            for (int lz = za; lz <= zb; lz++) {
                int x = rm.x0() + lx;
                int z = rm.z0() + lz;
                boolean rim = lx == a || lx == b || lz == za || lz == zb;
                if (rim) {
                    boolean way = Math.abs(lx - mid) <= 1 || Math.abs(lz - (za + zb) / 2) <= 0;
                    if (!way) {
                        this.put(rm, x, fy + 1, z, shelf(x, fy + 1, z, Direction.NORTH, 0.2D), true);
                        if ((lx + lz & 3) == 0) {
                            this.put(rm, x, fy + 2, z, candles(1 + r.nextInt(2)), true);
                        }
                    }
                } else {
                    this.put(rm, x, fy + 1, z, carpet, true);
                }
            }
        }
        for (int tz = za + 2; tz + 2 <= zb - 1; tz += 4) {
            for (int lx = a + 3; lx <= b - 3; lx++) {
                int x = rm.x0() + lx;
                int z = rm.z0() + tz;
                this.put(rm, x, fy + 1, z, TABLE, true);
                if ((lx & 1) == 0) {
                    this.put(rm, x, fy + 2, z, candles(1 + r.nextInt(3)), true);
                }
                this.put(rm, x, fy + 1, z - 1, chair(Direction.NORTH), true);
                this.put(rm, x, fy + 1, z + 1, chair(Direction.SOUTH), true);
            }
        }
    }

    /** A tower of books three across, standing high over the floor, crowned with a lantern. */
    private void bookTower(Room rm, int lx, int lz, Random r) {
        int fy = rm.floorY();
        int high = 6 + r.nextInt(3);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = rm.x0() + lx + dx;
                int z = rm.z0() + lz + dz;
                boolean corner = dx != 0 && dz != 0;
                for (int ry = 1; ry <= high; ry++) {
                    Direction face = dx < 0 ? Direction.WEST : dx > 0 ? Direction.EAST : dz < 0 ? Direction.NORTH : Direction.SOUTH;
                    this.put(rm, x, fy + ry, z, corner ? LOG : shelf(x, fy + ry, z, face, 0.25D), true);
                }
            }
        }
        int x = rm.x0() + lx;
        int z = rm.z0() + lz;
        this.put(rm, x, fy + high + 1, z, PLANKS, true);
        this.put(rm, x, fy + high + 2, z, LANTERN, true);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            this.put(rm, x + dir.getStepX() * 2, fy + 1, z + dir.getStepZ() * 2,
                    Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, dir), true);
        }
    }

    /** A study: an enchanting table in a ring of low bookshelves, lecterns and candles round it. */
    private void study(Room rm, int lx, int lz, Random r) {
        int fy = rm.floorY();
        int x = rm.x0() + lx;
        int z = rm.z0() + lz;
        this.put(rm, x, fy + 1, z, Blocks.ENCHANTING_TABLE.defaultBlockState(), true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != 2 || dx == 0) {
                    continue;
                }
                this.put(rm, x + dx, fy + 1, z + dz, shelf(x + dx, fy + 1, z + dz, Direction.NORTH, 0.3D), true);
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                    this.put(rm, x + dx, fy + 2, z + dz, candles(2 + r.nextInt(3)), true);
                } else if (r.nextInt(3) == 0) {
                    this.put(rm, x + dx, fy + 2, z + dz, shelf(x + dx, fy + 2, z + dz, Direction.SOUTH, 0.3D), true);
                }
            }
        }
    }

    /** The great library's ceiling: a skylight of glass in a frame of black stone over all but its edges. */
    @Nullable
    private BlockState skylight(Room rm, int x, int z) {
        if (!rm.inside(x, z)) {
            return null;
        }
        int lx = x - rm.x0();
        int lz = z - rm.z0();
        if (lx < BAND + 1 || lz < BAND + 1 || lx > rm.x1() - rm.x0() - BAND - 1 || lz > rm.z1() - rm.z0() - BAND - 1) {
            return null;
        }
        return lx % 4 == 0 || lz % 4 == 0 ? BLACK : Blocks.GLASS.defaultBlockState();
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
        // at the north end the sealed gate to the arena, guarded by gilded posts with soul lanterns
        for (int s = -1; s <= 1; s += 2) {
            for (int dy = 0; dy < 3; dy++) {
                this.put(rm, s * 3, y + dy, rm.z0(), dy == 2 ? GILDED : BLACK_CHISELED, false);
            }
            this.put(rm, s * 3, y + 3, rm.z0(), SOUL_LANTERN, false);
            this.put(rm, s * 6, y, rm.z0(), GILDED, false);
            this.put(rm, s * 6, y + 1, rm.z0(), candles(4), false);
            this.chest(rm, s * 7, rm.z0(), "chests/ancient_city");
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
    // The island (1.48.0: far wider, the castle up on a mountain in its middle, a road winding round the mountain up to it)
    // ---------------------------------------------------------------------

    private double rim(double angle) {
        return 262.0D + 10.0D * Math.sin(3.0D * angle + this.p1) + 6.0D * Math.sin(7.0D * angle + this.p2) + 3.0D * Math.sin(13.0D * angle + this.p3);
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

    /** The straight way over the mountain's top, from the road's end to the gate. */
    private static boolean onWay(int x, int z) {
        return Math.abs(x) <= 16 && z >= ZGATE - 2 && z <= MOUNT_Z + TOP_R + 3;
    }

    /** Round the arrival (its ring and the portal home beside it) and along the path from it to the road's foot: kept level and clear. */
    private static boolean atArrival(int x, int z) {
        double ax = ARRIVAL.getX();
        double az = ARRIVAL.getZ();
        if ((x - ax) * (x - ax) + (z - az) * (z - az) <= 18.0D * 18.0D) {
            return true;
        }
        double vx = FOOT_X - ax;
        double vz = FOOT_Z - az;
        double s = Mth.clamp(((x - ax) * vx + (z - az) * vz) / (vx * vx + vz * vz), 0.0D, 1.0D);
        double ex = ax + vx * s - x;
        double ez = az + vz * s - z;
        return ex * ex + ez * ez <= 36.0D;
    }

    /**
     * Where along the road (0 at its foot on the lowland, 1 at its end on the mountain's top) the direction {@code angle} from the
     * mountain's middle crosses it, or -1 where it does not (the stretch of flank between its foot and its end).
     */
    public static double roadT(double angle) {
        double u = (ROAD_END - angle) % (Math.PI * 2.0D);
        if (u < 0.0D) {
            u += Math.PI * 2.0D;
        }
        double s = u / (ROAD_TURNS * Math.PI * 2.0D);
        return s > 1.0D ? -1.0D : 1.0D - s;
    }

    /** How far from the mountain's middle the road's middle line runs at {@code t}: it climbs the flank as it winds in. */
    public static double roadRadius(double t) {
        return TOP_R + FLANK * (1.0D - t);
    }

    /** The height one stands at on the road at {@code t}, in half blocks (odd: on a slab): rising half a block at a time. */
    public static int roadStand2(double t) {
        return (int) Math.round(2.0D * (LOW + 1 + t * FLANK));
    }

    /** The road's middle line at {@code t} (x, z). */
    public static double[] roadPoint(double t) {
        double a = ROAD_START + t * ROAD_TURNS * Math.PI * 2.0D;
        double rr = roadRadius(t);
        return new double[]{MOUNT_X + Math.cos(a) * rr, MOUNT_Z + Math.sin(a) * rr};
    }

    /** How long the road is (blocks along its middle line, roughly). */
    private static final double ROAD_LENGTH = ROAD_TURNS * Math.PI * 2.0D * (TOP_R + FLANK / 2.0D);

    /**
     * A column of the island: its top block (MIN_VALUE off the island), its lowest, how deep a crack cuts into it; on the road,
     * the height one stands at (half blocks); {@code edge} 1 for the road's parapet, 2 for a lamp post on it; {@code bare} where
     * loose stones may lie.
     */
    private record Ground(int x, int z, int top, int bottom, int crack, int road2, int edge, boolean bare) {
    }

    /** The last column worked out, per thread: a column is asked for block by block up its height. */
    private final ThreadLocal<Ground[]> lastGround = ThreadLocal.withInitial(() -> new Ground[1]);

    private Ground ground(int x, int z) {
        Ground[] last = this.lastGround.get();
        Ground g = last[0];
        if (g == null || g.x != x || g.z != z) {
            g = this.makeGround(x, z);
            last[0] = g;
        }
        return g;
    }

    private Ground makeGround(int x, int z) {
        double di = Math.sqrt((double) x * x + (double) z * z);
        double rim = this.rim(Math.atan2(z, x));
        if (di > rim) {
            return new Ground(x, z, Integer.MIN_VALUE, 0, 0, 0, 0, false);
        }
        double mx = x - MOUNT_X;
        double mz = z - MOUNT_Z;
        double dm = Math.sqrt(mx * mx + mz * mz);
        boolean way = onWay(x, z);
        boolean arrival = atArrival(x, z);
        boolean bare = !way && !arrival;
        int top;
        if (dm <= TOP_R) {
            // the mountain's top: flat round the castle and along the way, a little rolling elsewhere
            top = GROUND;
            if (!way && dm < TOP_R - 8.0D && !this.nearCastle(x, z, 10)) {
                top += (int) Math.round(1.2D * wave(x * 0.5D, z * 0.5D) + 0.6D * wave(x * 1.3D + 7.0D, z * 1.1D - 3.0D));
            }
            bare = bare && !this.nearCastle(x, z, 6);
        } else if (dm <= TOP_R + FLANK + 2.0D) {
            // its flank: down a block for each block out, craggy
            double crag = 2.4D * wave(x * 0.23D + 11.0D, z * 0.23D) + 1.2D * wave(x * 0.7D, z * 0.7D + 5.0D) + (hash(x, 9, z) - 0.5D);
            top = Math.max(LOW, Math.min(GROUND + 3, (int) Math.round(GROUND - (dm - TOP_R) + crag)));
        } else {
            // the lowland round it
            top = LOW;
            if (!arrival) {
                top += (int) Math.round(1.6D * wave(x * 0.5D, z * 0.5D) + 0.9D * wave(x * 1.3D + 7.0D, z * 1.1D - 3.0D));
            }
            top -= (int) Math.round(Math.max(0.0D, di / rim - 0.9D) * 60.0D);
        }
        int road2 = 0;
        int edge = 0;
        boolean nearRoad = false;
        double t = roadT(Math.atan2(mz, mx));
        if (t >= 0.0D && !arrival) {
            double off = dm - roadRadius(t);
            int s2 = roadStand2(t);
            int roadTop = (s2 - 1) >> 1;
            nearRoad = Math.abs(off) < 7.0D;
            if (Math.abs(off) <= 2.0D) {
                top = roadTop;
                road2 = s2;
                bare = false;
            } else if (off > 2.0D && off <= 3.0D && t > 0.03D && t < 0.985D) {
                // the parapet on the open side, a lamp on it every so often
                top = roadTop;
                double along = t * ROAD_LENGTH;
                edge = along - Math.floor(along / 16.0D) * 16.0D < 1.2D ? 2 : 1;
                bare = false;
            } else if (off < -2.0D && off >= -8.0D && dm > TOP_R && !way) {
                top = Math.max(top, roadTop + 2); // the cut into the flank on the inner side
            } else if (off > 3.0D && off <= 9.0D) {
                top = Math.min(top, roadTop - 1); // nothing rises over the parapet on the open side
            }
        }
        int crack = 0;
        if (bare && !nearRoad && dm > TOP_R + FLANK + 4.0D) {
            crack = this.crack(x, z);
        }
        return new Ground(x, z, top, this.bottom(x, z), crack, road2, edge, bare);
    }

    private int bottom(int x, int z) {
        double d = Math.sqrt((double) x * x + (double) z * z);
        double e = d / this.rim(Math.atan2(z, x));
        double depth = 10.0D + 44.0D * Math.pow(Math.max(0.0D, 1.0D - e * e), 0.75D) + 4.0D * wave(x, z);
        return Math.max(4, (int) Math.round(LOW - depth));
    }

    /** How deep a crack runs down at a column (0: none): the edges of a field of jagged cells, deeper and wider towards the rim. */
    private int crack(int x, int z) {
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

    private BlockState topRock(int x, int y, int z) {
        double v = hash(x, y, z);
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

    /** The road's paving: dark tiles down its middle, bricks at the sides, a slab where it stands half a block up. */
    private static BlockState paving(int x, int z, boolean half, boolean middle) {
        double v = hash(x, 77, z);
        Block b;
        if (half) {
            b = middle ? Blocks.DEEPSLATE_TILE_SLAB : v < 0.12D ? Blocks.COBBLED_DEEPSLATE_SLAB : Blocks.DEEPSLATE_BRICK_SLAB;
            return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        }
        b = middle ? v < 0.15D ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES
                : v < 0.12D ? Blocks.COBBLED_DEEPSLATE : v < 0.25D ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS;
        return b.defaultBlockState();
    }

    private void island(Random r) {
        this.add(-290, 0, -290, 290, GROUND + 6, 290, (x, y, z) -> {
            Ground g = this.ground(x, z);
            int top = g.top();
            if (top == Integer.MIN_VALUE || y < g.bottom() || y > top + 3) {
                return null;
            }
            if (g.road2() > 0) {
                if (y > top) {
                    return null;
                }
                if (y == top) {
                    double t = roadT(Math.atan2(z - MOUNT_Z, x - MOUNT_X));
                    double mx = x - MOUNT_X;
                    double mz = z - MOUNT_Z;
                    boolean middle = Math.abs(Math.sqrt(mx * mx + mz * mz) - roadRadius(t)) <= 0.8D;
                    return paving(x, z, (g.road2() & 1) == 1, middle);
                }
                return y == top - 1 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : this.rock(x, y, z);
            }
            if (g.edge() > 0) {
                if (y == top + 1) {
                    return g.edge() == 2 ? Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState() : Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState();
                }
                if (g.edge() == 2 && y == top + 2) {
                    return Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
                }
                if (g.edge() == 2 && y == top + 3) {
                    return LANTERN;
                }
                if (y > top) {
                    return null;
                }
                return y == top ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : this.rock(x, y, z);
            }
            if (y > top + 1) {
                return null;
            }
            int c = g.crack();
            if (c > 0 && y > top - c) {
                return null;
            }
            if (y == top + 1) {
                // loose stones and little spikes on the bare rock
                if (!g.bare()) {
                    return null;
                }
                double v = hash(x, y, z);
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
                boolean lip = c == 0 && g.bare() && (this.crack(x + 1, z) > 0 || this.crack(x - 1, z) > 0 || this.crack(x, z + 1) > 0 || this.crack(x, z - 1) > 0)
                        && Math.sqrt((double) (x - MOUNT_X) * (x - MOUNT_X) + (double) (z - MOUNT_Z) * (z - MOUNT_Z)) > TOP_R + FLANK + 5.0D;
                return lip ? (hash(x, y, z) < 0.5D ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState()) : this.topRock(x, y, z);
            }
            if (y <= g.bottom() + 1) {
                return hash(x, y, z) < 0.5D ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            }
            return this.rock(x, y, z);
        });
        // spikes up out of the lowland, leaning out near the rim
        int up = 100 + r.nextInt(40);
        int tries = 0;
        while (this.spikes < up && tries++ < up * 30) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rim = this.rim(a);
            double d = rim * (0.2D + r.nextDouble() * 0.75D);
            int cx = (int) Math.round(Math.cos(a) * d);
            int cz = (int) Math.round(Math.sin(a) * d);
            double dm = Math.sqrt((double) (cx - MOUNT_X) * (cx - MOUNT_X) + (double) (cz - MOUNT_Z) * (cz - MOUNT_Z));
            Ground g = this.makeGround(cx, cz);
            if (dm < TOP_R + FLANK + 10.0D || g.top() == Integer.MIN_VALUE || !g.bare() || atArrival(cx, cz)
                    || roadT(Math.atan2(cz - MOUNT_Z, cx - MOUNT_X)) >= 0.0D && dm < TOP_R + FLANK + 16.0D) {
                continue;
            }
            int base = g.top() - g.crack();
            double e = d / rim;
            int height = 8 + r.nextInt(18) + (r.nextFloat() < 0.15F ? 16 : 0);
            double rad = 1.5D + r.nextDouble() * 3.0D;
            double lean = e > 0.8D ? 0.15D + r.nextDouble() * 0.35D : r.nextDouble() * 0.15D;
            double la = e > 0.8D ? a : r.nextDouble() * Math.PI * 2.0D;
            this.spike(cx, base, cz, height, rad, Math.cos(la) * lean, Math.sin(la) * lean, 1);
        }
        // and spikes hanging under it, longest under the middle
        int down = 100 + r.nextInt(30);
        for (int n = 0; n < down; n++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rim = this.rim(a);
            double d = rim * Math.sqrt(r.nextDouble()) * 0.92D;
            int cx = (int) Math.round(Math.cos(a) * d);
            int cz = (int) Math.round(Math.sin(a) * d);
            int base = this.bottom(cx, cz) + 2;
            int length = Math.min(base - 2, 8 + r.nextInt(16) + (int) ((1.0D - d / rim) * 22.0D));
            if (length < 5) {
                continue;
            }
            double rad = 1.5D + r.nextDouble() * 3.5D;
            this.spike(cx, base, cz, length, rad, (r.nextDouble() - 0.5D) * 0.2D, (r.nextDouble() - 0.5D) * 0.2D, -1);
        }
        // rocky islets floating round it, spiked underneath
        int count = 16 + r.nextInt(8);
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double dist = 300.0D + r.nextDouble() * 45.0D;
            int cx = (int) Math.round(Math.cos(a) * dist);
            int cz = (int) Math.round(Math.sin(a) * dist);
            int cy = LOW - 20 + r.nextInt(70);
            int rad = 3 + r.nextInt(7);
            this.add(cx - rad, cy - rad * 3, cz - rad, cx + rad, cy + rad, cz + rad, (x, y, z) -> {
                double dx = x - cx;
                double dz = z - cz;
                double dy = y - cy;
                double flat = (dx * dx + dz * dz) / (rad * rad);
                double jag = hash(x, y, z) * 0.2D;
                if (dy >= 0) {
                    // a low dome on top
                    double k = rad * 0.45D;
                    return flat + dy * dy / (k * k) > 1.0D - jag ? null : this.topRock(x, y, z);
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
    // The plaza at the gate, the way to the road's end, the arrival on the lowland and the portals home
    // ---------------------------------------------------------------------

    private void plaza() {
        // the paving runs up to the castle's foot; the air over it stops short of the shell and buttresses of the front wall
        int pz0 = ZGATE + 3;
        int pz1 = ZGATE + 16;
        this.add(-14, GROUND, ZGATE + 1, 14, GROUND + 3, pz1, (x, y, z) -> {
            if (y > GROUND) {
                return z >= pz0 ? AIR : null;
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
        int wayEnd = MOUNT_Z + TOP_R + 2;
        this.add(-3, GROUND, pz1 + 1, 3, GROUND + 3, wayEnd, (x, y, z) -> {
            if (y > GROUND) {
                return AIR;
            }
            return Math.abs(x) == 3 ? TILES : POLISHED;
        });
        // braziers at the gate, lamps along the way
        for (int s = -1; s <= 1; s += 2) {
            int gx = s * 4;
            this.add(gx, GROUND + 1, pz0, gx, GROUND + 4, pz0, (x, y, z) -> y < GROUND + 3 ? BLACK_BRICKS : y == GROUND + 3 ? GILDED : SOUL_LANTERN);
            for (int lz = pz1 + 4; lz < wayEnd - 3; lz += 7) {
                int lx = s * 5;
                this.add(lx, GROUND, lz, lx, GROUND + 4, lz, (x, y, z) -> y <= GROUND + 1 ? BLACK_BRICKS : y < GROUND + 4 ? BLACK_WALL : LANTERN);
            }
        }
        // the arrival down on the lowland: a ring of carved stone, soul fires on its diagonals, and a paved path to the road's foot
        int ax = ARRIVAL.getX();
        int az = ARRIVAL.getZ();
        this.add(Math.min(ax, (int) FOOT_X) - 4, LOW, Math.min(az, (int) FOOT_Z) - 4, Math.max(ax, (int) FOOT_X) + 4, LOW + 3,
                Math.max(az, (int) FOOT_Z) + 4, (x, y, z) -> {
                    double vx = FOOT_X - ax;
                    double vz = FOOT_Z - az;
                    double s = Mth.clamp(((x - ax) * vx + (z - az) * vz) / (vx * vx + vz * vz), 0.0D, 1.0D);
                    double ex = ax + vx * s - x;
                    double ez = az + vz * s - z;
                    double e = Math.sqrt(ex * ex + ez * ez);
                    if (e > 2.5D) {
                        return null;
                    }
                    if (y > LOW) {
                        return AIR;
                    }
                    return e > 1.5D ? TILES : POLISHED;
                });
        // the spawn (1.49.0): a round plaza where travellers appear, a star of gilded rays in its middle, rings of carved stone,
        // and pillars round it with soul lanterns on them (open toward the road and toward the portal home)
        this.add(ax - SPAWN_R - 1, LOW, az - SPAWN_R - 1, ax + SPAWN_R + 1, LOW + 1, az + SPAWN_R + 1, (x, y, z) -> {
            double dx = x - ax;
            double dz = z - az;
            double rr = Math.sqrt(dx * dx + dz * dz);
            if (rr > SPAWN_R + 0.5D) {
                return null;
            }
            if (y == LOW + 1) {
                return AIR;
            }
            if (rr >= SPAWN_R - 0.5D) {
                return CHISELED;
            }
            if (rr < 1.0D) {
                return GILDED;
            }
            double ray = Math.abs(Math.sin(Math.atan2(dz, dx) * 4.0D));
            if (rr < 3.6D && ray < 0.2D) {
                return GILDED;
            }
            if (rr >= 3.6D && rr < 4.6D) {
                return BLACK_CHISELED;
            }
            return Math.floorMod((int) Math.floor(rr), 2) == 0 ? POLISHED : TILES;
        });
        double toFoot = Math.atan2(FOOT_Z - az, FOOT_X - ax);
        double toPortal = Math.atan2(RETURN_PORTALS.get(0).getZ() - az, RETURN_PORTALS.get(0).getX() - ax);
        for (int n = 0; n < 8; n++) {
            double ang = n * Math.PI / 4.0D + Math.PI / 8.0D;
            if (Math.abs(Mth.wrapDegrees(Math.toDegrees(ang - toFoot))) < 35.0D || Math.abs(Mth.wrapDegrees(Math.toDegrees(ang - toPortal))) < 30.0D) {
                continue;
            }
            int px = (int) Math.round(ax + Math.cos(ang) * (SPAWN_R - 1));
            int pz = (int) Math.round(az + Math.sin(ang) * (SPAWN_R - 1));
            this.add(px, LOW + 1, pz, px, LOW + 5, pz, (x, y, z) -> y <= LOW + 2 ? BLACK_BRICKS : y == LOW + 3 ? BLACK_WALL : y == LOW + 4 ? BLACK_CHISELED : SOUL_LANTERN);
        }
        for (BlockPos p : RETURN_PORTALS) {
            this.portal(p);
        }
    }

    /**
     * A portal home set into the ground (1.48.0): three by three of the void's portal at the level of the paving, so one steps
     * down into it, in a frame of carved black stone with a soul lantern on a post at each corner.
     */
    private void portal(BlockPos at) {
        int cx = at.getX();
        int cy = at.getY();
        int cz = at.getZ();
        this.add(cx - 2, cy - 1, cz - 2, cx + 2, cy + 3, cz + 2, (x, y, z) -> {
            int dx = Math.abs(x - cx);
            int dz = Math.abs(z - cz);
            boolean corner = dx == 2 && dz == 2;
            if (y == cy - 1) {
                return dx <= 1 && dz <= 1 ? BLACK : null;
            }
            if (y == cy) {
                if (dx <= 1 && dz <= 1) {
                    return com.marco.otherside.OtherSide.VOID_RETURN_PORTAL.get().defaultBlockState();
                }
                return corner ? GILDED : BLACK_CHISELED;
            }
            if (!corner) {
                return y <= cy + 2 && dx <= 1 && dz <= 1 ? AIR : null;
            }
            return y == cy + 1 ? BLACK_BRICKS : y == cy + 2 ? BLACK_WALL : SOUL_LANTERN;
        });
    }
}
