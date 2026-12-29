package com.marco.otherside.worldgen.pyramid;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.98.0: the great pyramid of the Dune Guardian as it is drawn, whole, from its seed (1.99.0: larger by half, its altar gone and
 * a throne hall in its place). Its gate faces south (+z); y 0 is the floor, one walks at y 1.
 * <pre>
 *   outside    127 x 127 and 58 high, four great steps of worn casing, bands of colour, a point of gold and light; a causeway
 *              with obelisks, two seated falcons 16 high, a stair of nine steps up to the gate
 *   gate y 8   the long gallery comes down to the antechamber (z 28..33), from which one sees the throne through bars
 *   east       a corridor of tripwires, the guards' room, a pit crossed on a beam, the hall of the scales; its door to the great hall
 *   west       a corridor with tripwires, the scribes' room, the armoury; its door to the great hall
 *   north      east the tomb (from it a stair to the crypt, under the vault), west the embalmers' room
 *   great hall 51 x 51, 42 high, its ceiling stepping in to the sun that hangs in it; two rows of pillars, and at its north end,
 *              on a dais, under a winged sun, the throne, and she on it, asleep
 *   vault      north of the great hall, its door behind the throne: the Sand Seal, that only the guardian's fall opens
 * </pre>
 * Each part is drawn as it was in the smaller pyramid and moved as a whole ({@link #move}): the wings by {@link #OUT}, the gate and
 * the causeway by {@link #FAR}.
 */
public final class SunPyramidPlan {

    static final int X0 = -68;
    static final int X1 = 68;
    static final int Y0 = -13;
    static final int Y1 = 62;
    static final int Z0 = -68;
    static final int Z1 = 84;

    /** Half the great hall's floor; its walls stand straight up to {@link #SPRING}, then step in. */
    static final int HALL = 25;
    static final int SPRING = 17;
    /** The floor of the gate, and of the crypt. */
    static final int GATE = 8;
    static final int CRYPT = -10;
    private static final int OUT = 8;
    private static final int FAR = 16;
    /** How far the middle of the hall is before the throne, and how high it stands. */
    public static final int THRONE_WAY = 17;
    static final int THRONE_Y = 4;

    public enum What { CHEST, VAULT, SPAWN_HUSK, HUSK, DISPENSER, SAND, POT, THRONE }

    record Mark(BlockPos at, What what) {
    }

    private static final int NX = X1 - X0 + 1;
    private static final int NY = Y1 - Y0 + 1;
    private static final int NZ = Z1 - Z0 + 1;

    final List<Mark> marks = new ArrayList<>();
    private final BlockState[] cells = new BlockState[NX * NY * NZ];
    private final boolean[] stands = new boolean[NX * NZ];
    private final int salt;
    /** Where the part being drawn is moved to. */
    private int ox;
    private int oz;

    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState CUT = Blocks.CUT_SANDSTONE.defaultBlockState();
    private static final BlockState CARVED = Blocks.CHISELED_SANDSTONE.defaultBlockState();
    private static final BlockState RED = Blocks.CUT_RED_SANDSTONE.defaultBlockState();
    private static final BlockState RED_SMOOTH = Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState();
    private static final BlockState TEAL = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
    private static final BlockState TURQUOISE = Blocks.WARPED_WART_BLOCK.defaultBlockState();
    private static final BlockState PRISM = Blocks.DARK_PRISMARINE.defaultBlockState();
    private static final BlockState OCHRE = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    private static final BlockState DARK = Blocks.BROWN_TERRACOTTA.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState GLOW = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState BRICK = OtherSide.DUNE_BRICKS.get().defaultBlockState();
    private static final BlockState SIGNS = OtherSide.DUNE_GLYPHS.get().defaultBlockState();
    private static final BlockState TRIM = OtherSide.DUNE_TRIM.get().defaultBlockState();
    private static final BlockState TILE = OtherSide.DUNE_TILE.get().defaultBlockState();
    private static final BlockState SHAFT = OtherSide.DUNE_PILLAR.get().defaultBlockState();
    private static final BlockState LAMP = OtherSide.DUNE_LAMP.get().defaultBlockState();
    private static final BlockState LIMESTONE = Blocks.CALCITE.defaultBlockState();
    private static final BlockState FIRE = Blocks.CAMPFIRE.defaultBlockState();
    private static final BlockState WALL = Blocks.SANDSTONE_WALL.defaultBlockState();
    private static final BlockState SLAB = Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState();

    SunPyramidPlan(long seed) {
        this.salt = (int) (seed ^ seed >>> 32) & 0xFFFF;
        this.mass();
        this.move(0, FAR);
        this.causeway();
        this.gate();
        this.move(0, 0);
        this.hall();
        this.move(0, OUT);
        this.gallery();
        // (the rooms before the wings, whose doors are cut through these rooms' walls)
        this.move(OUT, -OUT);
        this.tomb();
        this.move(-OUT, -OUT);
        this.embalmers();
        this.eastWing();
        this.westWing();
        this.crypt();
        this.move(0, -OUT);
        this.vault();
        // no chest under a block that keeps it shut (a pilaster ran down onto one of them)
        for (Mark mark : this.marks) {
            BlockPos over = mark.at().above();
            if (mark.what() == What.CHEST || mark.what() == What.VAULT) {
                BlockState above = this.get(over.getX(), over.getY(), over.getZ());
                if (above != null && !above.isAir()) {
                    this.cells[index(over.getX(), over.getY(), over.getZ())] = AIR;
                }
            }
        }
    }

    /** For a client that wants to know what a pyramid is made of ({@link PyramidWard}). */
    public static SunPyramidPlan of(long seed) {
        return new SunPyramidPlan(seed);
    }

    /** What is drawn from now on is moved by so much. */
    private void move(int x, int z) {
        this.ox = x;
        this.oz = z;
    }

    // ------------------------------------------------------------------ the sheet it is drawn on

    private static int index(int x, int y, int z) {
        return ((x - X0) * NZ + z - Z0) * NY + y - Y0;
    }

    private static boolean on(int x, int y, int z) {
        return x >= X0 && x <= X1 && y >= Y0 && y <= Y1 && z >= Z0 && z <= Z1;
    }

    /** What is at a cell: null, what was there stays. */
    BlockState get(int x, int y, int z) {
        return on(x, y, z) ? this.cells[index(x, y, z)] : null;
    }

    /** Whether the foundations go down to the ground here. */
    boolean stands(int x, int z) {
        return on(x, 0, z) && this.stands[(x - X0) * NZ + z - Z0];
    }

    /** What has been drawn there. */
    private BlockState there(int x, int y, int z) {
        return this.get(x + this.ox, y, z + this.oz);
    }

    private void stand(int x, int z) {
        if (on(x + this.ox, 0, z + this.oz)) {
            this.stands[(x + this.ox - X0) * NZ + z + this.oz - Z0] = true;
        }
    }

    private void set(int x, int y, int z, BlockState state) {
        x += this.ox;
        z += this.oz;
        if (on(x, y, z)) {
            this.cells[index(x, y, z)] = state;
        }
    }

    private interface Paint {
        BlockState at(int x, int y, int z);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int y = y0; y <= y1; y++) {
                    this.set(x, y, z, paint.at(x, y, z));
                }
            }
        }
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        this.fill(x0, y0, z0, x1, y1, z1, (x, y, z) -> state);
    }

    private void mark(int x, int y, int z, What what) {
        this.marks.add(new Mark(new BlockPos(x + this.ox, y, z + this.oz), what));
    }

    private double hash(int x, int y, int z, int more) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L ^ (this.salt + more) * 7919L;
        h = (h ^ h >>> 13) * 0x5DEECE66DL + 0xB;
        h ^= h >>> 17;
        h *= 0x2545F4914F6CDD1DL;
        return (h >>> 40 & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Smooth noise, 0..1: patches {@code size} blocks across. */
    private double noise(double x, double y, double z, double size, int more) {
        x /= size;
        y /= size;
        z /= size;
        int i = Mth.floor(x);
        int j = Mth.floor(y);
        int k = Mth.floor(z);
        double u = Mth.smoothstep(x - i);
        double v = Mth.smoothstep(y - j);
        double w = Mth.smoothstep(z - k);
        double out = 0.0D;
        for (int n = 0; n < 8; n++) {
            int a = n & 1;
            int b = n >> 1 & 1;
            int c = n >> 2;
            out += (a == 0 ? 1.0D - u : u) * (b == 0 ? 1.0D - v : v) * (c == 0 ? 1.0D - w : w) * this.hash(i + a, j + b, k + c, more);
        }
        return out;
    }

    // ------------------------------------------------------------------ stuffs

    private static BlockState stair(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState under(Block block, Direction facing) {
        return stair(block, facing).setValue(StairBlock.HALF, Half.TOP);
    }

    /** The rock it is built of. */
    BlockState rock(int x, int y, int z) {
        double odd = this.hash(x, y, z, 2);
        return odd < 0.14D ? CUT : odd < 0.2D ? SMOOTH : SANDSTONE;
    }

    /** The walls within: a red foot, smooth blocks in courses, a painted band at eye level and a carved one under the ceiling. */
    private BlockState inner(int along, int up, int height) {
        if (up <= 0) {
            return RED;
        }
        if (up == 1) {
            return CUT;
        }
        if (up == 4 && height >= 6) {
            return SIGNS;
        }
        if (up == height - 1) {
            return TRIM;
        }
        return BRICK;
    }

    private BlockState paving(int x, int z) {
        double odd = this.hash(x, 0, z, 9);
        if (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0) {
            return odd < 0.1D ? SANDSTONE : CUT;
        }
        return Math.floorMod(x, 4) == 2 && Math.floorMod(z, 4) == 2 ? TILE : odd < 0.08D ? SANDSTONE : SMOOTH;
    }

    /**
     * A room: the space from (x0, floor + 1, z0) to (x1, floor + height, z1), with a dressed wall, floor and ceiling round it;
     * in a wide one pilasters stand out of the walls, every fifth block.
     */
    private void room(int x0, int z0, int x1, int z1, int floor, int height) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean edge = x < x0 || x > x1 || z < z0 || z > z1;
                int along = x < x0 || x > x1 ? z : x;
                this.set(x, floor, z, edge ? RED : this.paving(x, z));
                for (int y = 1; y <= height; y++) {
                    this.set(x, floor + y, z, edge ? this.inner(along, y, height) : AIR);
                }
                this.set(x, floor + height + 1, z, Math.floorMod(x + z, 4) == 0 && !edge ? CARVED : CUT);
            }
        }
        if (x1 - x0 >= 8 && z1 - z0 >= 6) {
            for (int x = x0 + 1; x < x1; x += 5) {
                this.pilaster(x, floor, z0, height);
                this.pilaster(x, floor, z1, height);
            }
            for (int z = z0 + 5; z < z1 - 2; z += 5) {
                this.pilaster(x0, floor, z, height);
                this.pilaster(x1, floor, z, height);
            }
        }
    }

    private void pilaster(int x, int floor, int z, int height) {
        this.set(x, floor + 1, z, TRIM);
        for (int y = 2; y < height; y++) {
            this.set(x, floor + y, z, SHAFT);
        }
        this.set(x, floor + height, z, TRIM);
    }

    /** A passage: like a room, narrow, a lantern hanging every so often. */
    private void passage(int x0, int z0, int x1, int z1, int floor, int height) {
        this.room(x0, z0, x1, z1, floor, height);
        boolean along = Math.abs(x1 - x0) > Math.abs(z1 - z0);
        for (int i = (along ? x0 : z0) + 3; i < (along ? x1 : z1) - 1; i += 7) {
            this.lantern(along ? i : (x0 + x1) / 2, floor + height, along ? (z0 + z1) / 2 : i, 1);
        }
    }

    /** A doorway cut through a wall, its lintel painted: {@code half} blocks to each side of its middle. */
    private void door(int x, int z, boolean alongX, int half, int through, int floor, int height) {
        for (int a = -half - 1; a <= half + 1; a++) {
            for (int b = 0; b < through; b++) {
                int px = alongX ? x + a : x + b;
                int pz = alongX ? z + b : z + a;
                boolean jamb = Math.abs(a) > half;
                this.set(px, floor, pz, RED);
                for (int y = 1; y <= height; y++) {
                    this.set(px, floor + y, pz, jamb ? y == height ? GOLD : SHAFT : AIR);
                }
                this.set(px, floor + height + 1, pz, Math.abs(a) <= half ? TRIM : LAMP);
            }
        }
    }

    private void lantern(int x, int ceiling, int z, int chains) {
        for (int i = 0; i < chains; i++) {
            this.set(x, ceiling - i, z, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        this.set(x, ceiling - chains, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** A bowl of fire on a stand. */
    private void brazier(int x, int y, int z) {
        this.set(x, y, z, WALL.setValue(WallBlock.UP, true));
        this.set(x, y + 1, z, CARVED);
        this.set(x, y + 2, z, FIRE);
    }

    private void chest(int x, int y, int z, Direction facing, What what) {
        this.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        this.mark(x, y, z, what);
    }

    private void pot(int x, int y, int z) {
        this.set(x, y, z, Blocks.DECORATED_POT.defaultBlockState());
        this.mark(x, y, z, What.POT);
    }

    // ------------------------------------------------------------------ outside

    /** Half its width at height {@code y}: four steps, each two blocks further in. */
    static int half(int y) {
        return y <= 0 ? 63 : 63 - y - (y >= 15 ? 2 : 0) - (y >= 30 ? 2 : 0) - (y >= 45 ? 2 : 0);
    }

    private void mass() {
        for (int x = -64; x <= 64; x++) {
            for (int z = -64; z <= 64; z++) {
                int a = Math.max(Math.abs(x), Math.abs(z));
                this.stand(x, z);
                for (int y = Y0; y <= Y1; y++) {
                    int half = half(y);
                    if (y < 0) {
                        // the foundations: only what the crypt is dug in
                        if (Math.abs(x) <= 42 && z <= 0 && z >= -46) {
                            this.set(x, y, z, this.rock(x, y, z));
                        }
                    } else if (a == 64 && y == 0) {
                        this.set(x, y, z, SMOOTH);
                    } else if (a < half) {
                        this.set(x, y, z, this.rock(x, y, z));
                    } else if (a == half && half >= 0) {
                        this.set(x, y, z, this.casing(x, y, z, a));
                    }
                }
            }
        }
        // on the ledges of the steps: a low wall, and fires
        for (int ledge : new int[]{15, 30, 45}) {
            int out = half(ledge - 1) - 1;
            for (int i = -out; i <= out; i++) {
                for (int side = 0; side < 4; side++) {
                    int x = side == 0 ? i : side == 1 ? -i : side == 2 ? out : -out;
                    int z = side == 0 ? out : side == 1 ? -out : i;
                    boolean corner = Math.abs(i) == out;
                    if (corner) {
                        this.set(x, ledge, z, GOLD);
                        this.set(x, ledge + 1, z, CARVED);
                        this.set(x, ledge + 2, z, FIRE);
                    } else if (Math.floorMod(i, 9) == 0) {
                        this.set(x, ledge, z, CARVED);
                        this.set(x, ledge + 1, z, FIRE);
                    } else if (this.noise(x, ledge, z, 5.0D, 31) > 0.3D) {
                        this.set(x, ledge, z, Math.floorMod(i, 3) == 0 ? WALL : SLAB);
                    }
                }
            }
        }
        // the point: light held in gold
        for (int y = 52; y <= 57; y++) {
            int half = half(y);
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == half) {
                        boolean corner = Math.abs(x) == half && Math.abs(z) == half;
                        this.set(x, y, z, corner || y == 57 ? GOLD : y == 52 ? TURQUOISE : LAMP);
                    }
                }
            }
        }
        this.set(0, 58, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** The casing: a smooth slope of stairs, painted in two bands, broken where the wind has had it (more of it the lower one goes). */
    private BlockState casing(int x, int y, int z, int a) {
        boolean corner = Math.abs(x) == a && Math.abs(z) == a;
        int along = Math.abs(x) == a ? z : x;
        if (corner) {
            return y % 5 == 0 ? CARVED : CUT;
        }
        if (y == 14 || y == 29 || y == 44) {
            return Math.floorMod(along, 6) == 0 ? OCHRE : Math.floorMod(along, 3) == 0 ? SIGNS : TRIM;
        }
        if (y == 13 || y == 28 || y == 43) {
            return PRISM;
        }
        double worn = this.noise(x, y * 1.4D, z, 5.5D, 21) + (30 - y) * 0.005D;
        if (worn > 0.79D && y > 0) {
            return null;
        }
        if (worn > 0.62D) {
            return this.hash(x, y, z, 4) < 0.25D ? CUT : SANDSTONE;
        }
        Direction in = Math.abs(x) == a ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
        return stair(worn > 0.5D ? Blocks.SANDSTONE_STAIRS : Blocks.SMOOTH_SANDSTONE_STAIRS, in);
    }

    private void causeway() {
        for (int z = 48; z <= Z1 - FAR; z++) {
            for (int x = -9; x <= 9; x++) {
                this.stand(x, z);
                int a = Math.abs(x);
                this.set(x, 0, z, a == 9 ? CUT : a == 8 ? RED : a == 3 ? RED_SMOOTH : this.paving(x, z));
                for (int y = 1; y <= 14; y++) {
                    this.set(x, y, z, AIR);
                }
                if (a == 9 && z > 57) {
                    this.set(x, 1, z, z % 4 == 0 ? CARVED : SLAB);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            this.obelisk(7 * side, 62, 21);
            this.falcon(17 * side, 49);
            this.sphinx(6 * side, 56, side);
        }
    }

    private void obelisk(int x, int z, int high) {
        this.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, CUT);
        this.fill(x - 1, 2, z - 1, x + 1, 2, z + 1, (px, py, pz) -> px == x && pz == z ? CUT : px == x || pz == z ? stair(Blocks.SMOOTH_SANDSTONE_STAIRS, px < x ? Direction.EAST : px > x ? Direction.WEST : pz < z ? Direction.SOUTH : Direction.NORTH) : SLAB);
        for (int y = 2; y <= high; y++) {
            this.set(x, y, z, y == high ? GOLD : y == 3 || y == high - 1 ? TRIM : y % 2 == 0 ? SIGNS : BRICK);
        }
        this.set(x, high + 1, z, WALL);
    }

    /** A lion lying by the way, its paws toward it. */
    private void sphinx(int x, int z, int side) {
        Direction out = side > 0 ? Direction.EAST : Direction.WEST;
        this.fill(x - 1, 1, z - 2, x + 1, 1, z + 2, CUT);
        this.fill(x, 2, z - 2, x, 2, z + 1, SMOOTH);
        this.set(x, 3, z - 1, SLAB);
        this.set(x, 3, z, SMOOTH);
        this.set(x, 3, z + 1, SMOOTH);
        this.set(x, 4, z + 1, CARVED);
        this.set(x, 5, z + 1, SLAB);
        for (int s = -1; s <= 1; s += 2) {
            this.set(x + s, 2, z + 2, SLAB);
            this.set(x + s, 2, z - 2, stair(Blocks.SMOOTH_SANDSTONE_STAIRS, s < 0 ? Direction.EAST : Direction.WEST));
            this.set(x + s, 3, z + 1, TEAL);
        }
        this.set(x, 2, z + 2, stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
        this.set(x + side, 1, z, stair(Blocks.SMOOTH_SANDSTONE_STAIRS, out.getOpposite()));
    }

    /** A seated falcon, sixteen high, looking south: throne, legs, a man's body with the bird's head, the sun upon it. */
    private void falcon(int cx, int cz) {
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 5; z <= cz + 5; z++) {
                this.stand(x, z);
                for (int y = 1; y <= 17; y++) {
                    this.set(x, y, z, AIR);
                }
            }
        }
        this.fill(cx - 4, 0, cz - 5, cx + 4, 0, cz + 5, CUT);
        this.fill(cx - 4, 1, cz - 5, cx + 4, 1, cz + 5, (x, y, z) -> Math.abs(x - cx) == 4 || Math.abs(z - cz) == 5 ? RED : SMOOTH);
        // the throne
        this.fill(cx - 3, 2, cz - 4, cx + 3, 5, cz, (x, y, z) -> y == 5 ? TEAL : Math.abs(x - cx) == 3 && y == 3 ? OCHRE : CUT);
        this.fill(cx - 3, 6, cz - 4, cx + 3, 9, cz - 4, (x, y, z) -> y == 9 ? CARVED : CUT);
        // its legs, and the cloth between
        for (int s = -1; s <= 1; s += 2) {
            this.fill(cx + s, 2, cz + 1, cx + 2 * s, 5, cz + 3, (x, y, z) -> z == cz + 3 && y == 5 ? stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH) : SMOOTH);
            this.fill(cx + s, 2, cz + 4, cx + 2 * s, 2, cz + 4, SLAB);
            this.fill(cx + s, 6, cz - 1, cx + 2 * s, 6, cz + 2, SLAB);
            // its arms along its thighs
            this.fill(cx + 3 * s, 6, cz - 1, cx + 3 * s, 6, cz + 2, SMOOTH);
            this.fill(cx + 3 * s, 7, cz - 2, cx + 3 * s, 10, cz - 2, (x, y, z) -> y == 8 ? TEAL : SMOOTH);
        }
        this.fill(cx, 2, cz + 1, cx, 5, cz + 2, (x, y, z) -> y == 5 ? OCHRE : TEAL);
        // its body
        this.fill(cx - 2, 6, cz - 3, cx + 2, 10, cz - 2, SMOOTH);
        this.fill(cx - 2, 10, cz - 3, cx + 2, 10, cz - 1, (x, y, z) -> z == cz - 1 ? Math.abs(x - cx) % 2 == 0 ? TEAL : OCHRE : SMOOTH);
        this.fill(cx - 1, 6, cz - 1, cx + 1, 6, cz - 1, OCHRE);
        // the bird's head, its headcloth down its back
        this.fill(cx - 1, 11, cz - 3, cx + 1, 13, cz - 1, SMOOTH);
        this.fill(cx - 2, 10, cz - 3, cx - 2, 13, cz - 3, TEAL);
        this.fill(cx + 2, 10, cz - 3, cx + 2, 13, cz - 3, TEAL);
        this.set(cx - 1, 12, cz - 1, Blocks.BLACK_TERRACOTTA.defaultBlockState());
        this.set(cx + 1, 12, cz - 1, Blocks.BLACK_TERRACOTTA.defaultBlockState());
        this.set(cx, 12, cz, GOLD);
        this.set(cx, 11, cz, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
        this.set(cx, 13, cz, stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
        this.set(cx, 14, cz - 2, CARVED);
        // the disc
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y < 3; y++) {
                if (Math.abs(x) == 2 ? y == 1 : true) {
                    this.set(cx + x, 15 + y, cz - 2, x == 0 && y == 1 ? GLOW : Math.abs(x) == 2 || y != 1 && x != 0 ? OCHRE : GOLD);
                }
            }
        }
    }

    /** The stair up the slope, and the gate that stands out of it. */
    private void gate() {
        // the stair: y 1 at z 51, up to y 8 at z 44, then a landing
        for (int z = 40; z <= 53; z++) {
            int top = z <= 43 ? GATE : Math.max(0, GATE - (z - 43));
            for (int x = -7; x <= 7; x++) {
                int a = Math.abs(x);
                if (z >= 48) {
                    this.stand(x, z);
                }
                int high = a >= 6 ? Math.min(GATE + 1, Math.max(2, top + 2)) : top;
                for (int y = 1; y <= high; y++) {
                    this.set(x, y, z, a >= 6 ? y == high ? a == 6 ? SMOOTH : CUT : y == high - 1 ? TEAL : CUT : CUT);
                }
                if (a < 6 && z > 43 && top > 0) {
                    this.set(x, top, z, stair(a == 0 ? Blocks.SMOOTH_RED_SANDSTONE_STAIRS : Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
                } else if (a < 6 && top > 0) {
                    this.set(x, top, z, a == 0 ? RED_SMOOTH : this.paving(x, z));
                }
                for (int y = high + 1; y <= 22; y++) {
                    this.set(x, y, z, AIR);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.brazier(7 * s, 3, 53);
            this.brazier(7 * s, GATE + 2, 43);
        }
        // the pylon: leaning walls, a cornice, the winged sun over the way in
        for (int y = 0; y <= 14; y++) {
            int wide = 10 - y / 5;
            for (int x = -wide; x <= wide; x++) {
                for (int z = 34; z <= 40 - y / 8; z++) {
                    boolean face = z == 40 - y / 8;
                    boolean edge = Math.abs(x) == wide;
                    BlockState made = face && edge ? CARVED : face ? y == 13 ? TRIM : y == 0 ? RED : Math.floorMod(x, 5) == 0 && y < 11 ? SHAFT : y == 7 ? SIGNS : BRICK : this.rock(x, y, z);
                    this.set(x, GATE + y, z, made);
                }
            }
        }
        for (int x = -9; x <= 9; x++) {
            this.set(x, GATE + 15, 39, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
            this.set(x, GATE + 15, 38, CUT);
            this.fill(x, GATE + 15, 34, x, GATE + 15, 37, CUT);
            this.set(x, GATE + 16, 39, Math.floorMod(x, 3) == 0 ? CARVED : SLAB);
        }
        // the sun, five wide, and its wings
        int face = 39;
        for (int x = -8; x <= 8; x++) {
            int a = Math.abs(x);
            for (int y = 8; y <= 12; y++) {
                boolean disc = a * a + (y - 10) * (y - 10) <= 5;
                boolean wing = a > 2 && y <= 12 - (a > 6 ? 1 : 0) && y >= 9 + (a - 3) / 2;
                if (disc) {
                    this.set(x, GATE + y, face + 1, a == 0 && y == 10 ? LAMP : a * a + (y - 10) * (y - 10) <= 2 ? GOLD : OCHRE);
                } else if (wing) {
                    this.set(x, GATE + y, face + 1, y == 12 - (a > 6 ? 1 : 0) ? OCHRE : (a + y) % 2 == 0 ? TEAL : PRISM);
                }
            }
        }
        // the way in, five wide and seven high
        for (int z = 34; z <= 41; z++) {
            for (int x = -3; x <= 3; x++) {
                for (int y = 1; y <= 7; y++) {
                    this.set(x, GATE + y, z, Math.abs(x) == 3 || y == 7 ? z >= 39 ? (y % 3 == 0 ? LAMP : SIGNS) : this.inner(z, y, 7) : AIR);
                }
                this.set(x, GATE, z, x == 0 ? RED_SMOOTH : CUT);
            }
        }
        // (nothing before the door)
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 6; y++) {
                this.set(x, GATE + y, 41, AIR);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.set(3 * s, GATE + 7, 41, AIR);
            for (int y = 1; y <= 7; y++) {
                this.set(3 * s, GATE + y, 41, AIR);
            }
            this.brazier(5 * s, GATE + 1, 42);
        }
        for (int x = -2; x <= 2; x++) {
            this.set(x, GATE + 7, 41, AIR);
        }
    }

    // ------------------------------------------------------------------ within

    /** From the gate a tall gallery steps down to the antechamber. */
    private void gallery() {
        for (int z = 26; z <= 45; z++) {
            int floor = z >= 34 ? GATE : GATE - (34 - z);
            int high = 7;
            for (int x = -4; x <= 4; x++) {
                int a = Math.abs(x);
                this.set(x, floor, z, a > 2 ? RED : z < 34 ? stair(a == 0 ? Blocks.SMOOTH_RED_SANDSTONE_STAIRS : Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.SOUTH) : a == 0 ? RED_SMOOTH : CUT);
                this.set(x, floor - 1, z, CUT);
                for (int y = 1; y <= high + 2; y++) {
                    // its walls step in overhead
                    int wide = y <= 5 ? 2 : y <= 7 ? 1 : 0;
                    this.set(x, floor + y, z, a <= wide ? AIR : a == wide + 1 ? this.inner(z, y, 9) : this.rock(x, floor + y, z));
                }
            }
            if (z % 4 == 0) {
                this.lantern(0, floor + high + 2, z, 2);
            }
        }
        this.room(-8, 20, 8, 25, 0, 7);
        this.door(0, 26, true, 2, 1, 0, 5);
        // the north wall: the eye of the sun, and barred windows from which one sees the altar
        for (int x = -7; x <= 7; x++) {
            for (int y = 1; y <= 7; y++) {
                boolean window = Math.abs(Math.abs(x) - 5) <= 1 && y >= 2 && y <= 4;
                for (int z = 18; z <= 19; z++) {
                    this.set(x, y, z, window ? z == 19 ? Blocks.IRON_BARS.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true) : AIR : this.inner(x, y, 7));
                }
            }
        }
        String[] eye = {"..kkkkk..", ".kgggggk.", "kgggkgggk", ".kgggggk.", "..kkkkk..", "...k..kk."};
        for (int j = 0; j < 6; j++) {
            for (int i = 0; i < 9; i++) {
                char c = eye[j].charAt(i);
                if (c != '.' && Math.abs(i - 4) <= 3) {
                    this.set(i - 4, 7 - j, 19, c == 'k' ? i == 4 && j == 2 ? LAMP : PRISM : OCHRE);
                }
            }
        }
        this.brazier(-7, 1, 24);
        this.brazier(7, 1, 24);
        this.pot(-7, 1, 20);
        this.pot(7, 1, 20);
    }

    /** A wire across a corridor: whoever breaks or treads on it is shot at from both walls. */
    private void trap(int x, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            this.set(x, 1, z, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true).setValue(TripWireBlock.NORTH, true).setValue(TripWireBlock.SOUTH, true));
        }
        for (int side = 0; side < 2; side++) {
            int wall = side == 0 ? z0 - 1 : z1 + 1;
            Direction in = side == 0 ? Direction.SOUTH : Direction.NORTH;
            // the hook stands in a niche of the wall; over what it hangs on is the dispenser's back
            this.set(x, 1, wall, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, in).setValue(TripWireHookBlock.ATTACHED, true));
            int back = wall - in.getStepZ();
            this.set(x, 1, back, CUT);
            this.set(x, 2, back, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, in));
            this.set(x, 2, wall, AIR);
            this.mark(x, 2, back, What.DISPENSER);
        }
    }

    private void eastWing() {
        // antechamber, wires, the guards
        this.move(0, OUT);
        this.passage(10, 22, 30, 24, 0, 5);
        this.door(9, 23, false, 1, 1, 0, 4);
        this.trap(13, 22, 24);
        this.trap(19, 22, 24);
        this.trap(25, 22, 24);
        this.move(OUT, OUT);
        this.room(24, 17, 34, 27, 0, 6);
        this.door(23, 23, false, 1, 1, 0, 4);
        this.brazier(25, 1, 26);
        this.brazier(33, 1, 18);
        this.lantern(29, 6, 22, 2);
        this.set(33, 1, 25, Blocks.SPAWNER.defaultBlockState());
        this.mark(33, 1, 25, What.SPAWN_HUSK);
        this.chest(33, 1, 21, Direction.WEST, What.CHEST);
        this.pot(33, 1, 22);
        this.pot(25, 1, 18);
        for (int i = 0; i < 3; i++) {
            this.set(26 + i, 1, 26, i == 1 ? Blocks.GRINDSTONE.defaultBlockState() : Blocks.HAY_BLOCK.defaultBlockState());
        }
        // the pit, and the beam that winds across it
        this.move(OUT, 0);
        this.passage(28, 5, 30, 15 + OUT, 0, 6);
        this.move(OUT, OUT);
        this.door(29, 16, true, 1, 1, 0, 4);
        this.move(OUT, 0);
        for (int z = 7; z <= 13; z++) {
            for (int x = 28; x <= 30; x++) {
                for (int y = -6; y <= 0; y++) {
                    this.set(x, y, z, y == -6 ? CUT : y == -5 && this.hash(x, y, z, 6) < 0.7D ? Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP) : AIR);
                }
            }
            int beam = z <= 8 ? 28 : z <= 10 ? 29 : 30;
            this.set(beam, 0, z, CUT);
            if (z == 8 || z == 10) {
                this.set(beam + 1, 0, z, CUT);
            }
        }
        for (int x = 27; x <= 31; x++) {
            for (int y = -7; y < 0; y++) {
                this.set(x, y, 6, SMOOTH);
                this.set(x, y, 14, SMOOTH);
            }
        }
        for (int z = 6; z <= 14; z++) {
            for (int y = -7; y < 0; y++) {
                this.set(27, y, z, y == -3 ? DARK : SMOOTH);
                this.set(31, y, z, y == -3 ? DARK : SMOOTH);
            }
            for (int x = 28; x <= 30; x++) {
                this.set(x, -7, z, CUT);
            }
        }
        // (one who falls in and lives climbs out)
        for (int y = -5; y <= 0; y++) {
            this.set(28, y, 13, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
        }
        // the hall of the scales
        this.room(22, -6, 34, 3, 0, 7);
        this.door(29, 4, true, 1, 1, 0, 4);
        this.scales(33, -1);
        this.brazier(23, 1, -5);
        this.brazier(23, 1, 2);
        this.lantern(28, 7, -1, 3);
        this.chest(33, 1, -4, Direction.WEST, What.CHEST);
        this.pot(33, 1, 2);
        this.pot(32, 1, 2);
        // to the great hall
        this.passage(19, -1, 20, 1, 0, 5);
        this.door(21, 0, false, 1, 1, 0, 4);
        this.door(18, 0, false, 1, 1, 0, 5);
        // and north
        this.passage(28, -14 - OUT, 30, -8, 0, 5);
        this.door(29, -7, true, 1, 1, 0, 4);
        this.move(OUT, -OUT);
        this.door(29, -15, true, 1, 1, 0, 4);
    }

    /** The scales that weigh a heart against a feather, against the east wall. */
    private void scales(int x, int z) {
        this.fill(x, 1, z - 2, x, 1, z + 2, CUT);
        this.fill(x, 2, z, x, 5, z, (px, py, pz) -> py == 5 ? GOLD : WALL.setValue(WallBlock.UP, true));
        for (int s = -1; s <= 1; s += 2) {
            this.set(x, 5, z + s, under(Blocks.SMOOTH_SANDSTONE_STAIRS, s < 0 ? Direction.SOUTH : Direction.NORTH));
            this.set(x, 5, z + 2 * s, CUT);
            this.set(x, 4, z + 2 * s, Blocks.CHAIN.defaultBlockState());
            this.set(x, 3, z + 2 * s, s < 0 ? Blocks.CHAIN.defaultBlockState() : Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        this.set(x, 2, z - 2, Blocks.RED_TERRACOTTA.defaultBlockState());
    }

    private void westWing() {
        this.move(0, OUT);
        this.passage(-30, 22, -10, 24, 0, 5);
        this.door(-9, 23, false, 1, 1, 0, 4);
        this.trap(-15, 22, 24);
        this.trap(-23, 22, 24);
        this.move(-OUT, OUT);
        // the scribes' room
        this.room(-34, 17, -24, 27, 0, 6);
        this.door(-23, 23, false, 1, 1, 0, 4);
        for (int z = 18; z <= 26; z++) {
            if (z != 22) {
                for (int y = 1; y <= 3; y++) {
                    this.set(-34, y, z, y == 2 && z % 3 == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.EAST) : Blocks.BOOKSHELF.defaultBlockState());
                }
                this.set(-34, 4, z, SLAB);
            }
        }
        this.chest(-34, 1, 22, Direction.EAST, What.CHEST);
        for (int s = 0; s < 2; s++) {
            this.set(-30 + 3 * s, 1, 23, s == 0 ? Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.NORTH) : Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            this.set(-30 + 3 * s, 1, 22, stair(Blocks.ACACIA_STAIRS, Direction.NORTH));
        }
        this.lantern(-29, 6, 21, 2);
        this.brazier(-25, 1, 18);
        this.pot(-25, 1, 26);
        this.pot(-26, 1, 26);
        this.move(-OUT, 0);
        this.passage(-30, 5, -28, 15 + OUT, 0, 6);
        this.move(-OUT, OUT);
        this.door(-29, 16, true, 1, 1, 0, 4);
        this.move(-OUT, 0);
        // the armoury
        this.room(-34, -6, -22, 3, 0, 7);
        this.door(-29, 4, true, 1, 1, 0, 4);
        this.chest(-33, 1, -4, Direction.EAST, What.CHEST);
        this.set(-33, 1, -1, Blocks.ANVIL.defaultBlockState().setValue(net.minecraft.world.level.block.AnvilBlock.FACING, Direction.NORTH));
        this.set(-33, 1, 1, Blocks.SMITHING_TABLE.defaultBlockState());
        for (int x = -31; x <= -25; x += 3) {
            // racks of spears
            this.set(x, 1, -6, Blocks.ACACIA_FENCE.defaultBlockState());
            this.set(x, 2, -6, Blocks.ACACIA_FENCE.defaultBlockState());
            this.set(x, 3, -6, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
        this.brazier(-23, 1, -5);
        this.brazier(-23, 1, 2);
        this.lantern(-28, 7, -1, 3);
        this.mark(-28, 1, -3, What.HUSK);
        this.mark(-26, 1, 0, What.HUSK);
        this.passage(-20, -1, -19, 1, 0, 5);
        this.door(-21, 0, false, 1, 1, 0, 4);
        this.door(-18, 0, false, 1, 1, 0, 5);
        this.passage(-30, -14 - OUT, -28, -8, 0, 5);
        this.door(-29, -7, true, 1, 1, 0, 4);
        this.move(-OUT, -OUT);
        this.door(-29, -15, true, 1, 1, 0, 4);
    }

    /** A stone coffin, its lid with a face of gold; the head to the north. */
    private void coffin(int x, int y, int z) {
        this.fill(x - 1, y, z - 2, x + 1, y, z + 2, CUT);
        for (int k = -2; k <= 1; k++) {
            this.set(x, y + 1, z + k, k == -2 ? GOLD : k == -1 ? TEAL : k == 0 ? OCHRE : TEAL);
            for (int s = -1; s <= 1; s += 2) {
                this.set(x + s, y + 1, z + k, stair(Blocks.SMOOTH_SANDSTONE_STAIRS, s < 0 ? Direction.EAST : Direction.WEST));
            }
        }
    }

    private void tomb() {
        this.room(22, -26, 34, -16, 0, 7);
        this.fill(26, 1, -24, 30, 1, -18, (x, y, z) -> x == 26 || x == 30 || z == -24 || z == -18 ? SLAB : CUT);
        this.coffin(28, 2, -21);
        this.chest(33, 1, -21, Direction.WEST, What.CHEST);
        this.chest(33, 1, -18, Direction.WEST, What.CHEST);
        this.brazier(25, 1, -25);
        this.brazier(31, 1, -25);
        this.lantern(28, 7, -21, 2);
        for (int i = 0; i < 4; i++) {
            this.pot(23 + i % 2, 1, -17 - (i / 2) * 8);
        }
        this.mark(24, 1, -21, What.HUSK);
        // the stair down to the crypt: west from its north-west corner
        this.door(22, -28, true, 0, 1, 0, 3);
        for (int i = 0; i <= 11; i++) {
            int x = 23 - i;
            int floor = i == 0 ? 0 : Math.max(CRYPT, -i + 1);
            for (int z = -31; z <= -28; z++) {
                boolean wall = z == -31 || z == -28;
                for (int y = 0; y <= 5; y++) {
                    this.set(x, floor + y, z, wall || y == 5 ? this.inner(x, y, 5) : y == 0 ? i > 1 && floor > CRYPT ? stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.EAST) : CUT : AIR);
                }
            }
        }
        for (int i = 3; i <= 9; i += 3) {
            this.set(23 - i, -i + 4, -31, GLOW);
        }
        for (int y = 0; y <= 4; y++) {
            for (int z = -30; z <= -29; z++) {
                this.set(24, y, z, y == 0 ? CUT : SMOOTH);
            }
        }
        this.door(22, -28, true, 0, 2, 0, 3);
    }

    private void embalmers() {
        this.room(-34, -26, -22, -16, 0, 7);
        for (int i = 0; i < 3; i++) {
            // tables, and jars of what was taken out
            this.set(-31 + i * 3, 1, -21, SLAB.setValue(SlabBlock.TYPE, SlabType.DOUBLE));
            this.set(-31 + i * 3, 1, -20, i == 1 ? Blocks.BONE_BLOCK.defaultBlockState() : SLAB.setValue(SlabBlock.TYPE, SlabType.DOUBLE));
            this.set(-31 + i * 3, 2, -21, i == 1 ? Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true).setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3) : AIR);
            this.pot(-31 + i * 3, 1, -25);
        }
        this.set(-33, 1, -18, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(-33, 1, -24, Blocks.SPAWNER.defaultBlockState());
        this.mark(-33, 1, -24, What.SPAWN_HUSK);
        this.chest(-33, 1, -21, Direction.EAST, What.CHEST);
        this.brazier(-23, 1, -25);
        this.brazier(-23, 1, -17);
        this.lantern(-28, 7, -21, 2);
        for (int x = -32; x <= -24; x++) {
            for (int z = -24; z <= -18; z++) {
                if (this.hash(x, 7, z, 12) < 0.08D && this.there(x, 7, z) == AIR) {
                    this.set(x, 7, z, Blocks.COBWEB.defaultBlockState());
                }
            }
        }
    }

    /** Under the vault: columns, a channel of black water between two walks, three coffins, what the sand still hides. */
    private void crypt() {
        this.move(0, -OUT);
        this.room(-20, -32, 19, -10, CRYPT, 7);
        for (int z = -30; z <= -12; z += 6) {
            for (int x : new int[]{-14, -7, 6, 13}) {
                for (int y = 1; y <= 7; y++) {
                    this.set(x, CRYPT + y, z, y == 1 || y == 7 ? TRIM : y == 4 ? SIGNS : SHAFT);
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    this.set(x + d.getStepX(), CRYPT + 7, z + d.getStepZ(), under(Blocks.SMOOTH_SANDSTONE_STAIRS, d.getOpposite()));
                }
            }
        }
        // the channel, with bridges
        for (int z = -31; z <= -11; z++) {
            for (int x = -2; x <= 1; x++) {
                boolean bridge = z == -26 || z == -25 || z == -16 || z == -15;
                this.set(x, CRYPT - 1, z, DARK);
                this.set(x, CRYPT, z, bridge ? RED_SMOOTH : Blocks.WATER.defaultBlockState());
            }
            this.set(-3, CRYPT, z, RED);
            this.set(2, CRYPT, z, RED);
        }
        this.coffin(-18, CRYPT + 1, -20);
        this.coffin(-18, CRYPT + 1, -27);
        this.coffin(-18, CRYPT + 1, -13);
        this.chest(-5, CRYPT + 1, -32, Direction.SOUTH, What.CHEST);
        this.chest(17, CRYPT + 1, -11, Direction.NORTH, What.CHEST);
        this.set(18, CRYPT + 1, -21, Blocks.SPAWNER.defaultBlockState());
        this.mark(18, CRYPT + 1, -21, What.SPAWN_HUSK);
        for (int x : new int[]{-6, 4}) {
            this.lantern(x == -6 ? -4 : 4, CRYPT + 7, -21, 2);
            this.lantern(x == -6 ? -4 : 4, CRYPT + 7, -13, 2);
            this.lantern(x == -6 ? -4 : 4, CRYPT + 7, -29, 2);
        }
        // drifts of sand on the floor; some of it hides things
        for (int x = 3; x <= 19; x++) {
            for (int z = -20; z <= -12; z++) {
                if (this.noise(x, 0, z, 3.0D, 40) > 0.55D && this.there(x, CRYPT + 1, z) == AIR) {
                    boolean hides = this.hash(x, 1, z, 41) < 0.2D;
                    this.set(x, CRYPT, z, hides ? Blocks.SUSPICIOUS_SAND.defaultBlockState() : Blocks.SAND.defaultBlockState());
                    this.set(x, CRYPT - 1, z, CUT);
                    if (hides) {
                        this.mark(x, CRYPT, z, What.SAND);
                    }
                }
            }
        }
        // the way in from the stair
        this.move(OUT, -OUT);
        for (int x = 12; x <= 13; x++) {
            for (int z = -31; z <= -28; z++) {
                boolean wall = z == -31 || z == -28;
                for (int y = 0; y <= 5; y++) {
                    this.set(x, CRYPT + y, z, y == 0 ? RED : wall ? x == 12 ? CARVED : this.inner(x, y, 5) : y == 5 ? TEAL : AIR);
                }
            }
        }
    }

    /** The great hall: all the room she needs, and the sun hanging in it. */
    private void hall() {
        // its walls straight, then stepping in
        for (int y = 0; y <= SPRING + HALL; y++) {
            int half = y <= SPRING ? HALL : HALL - (y - SPRING);
            for (int x = -half - 1; x <= half + 1; x++) {
                for (int z = -half - 1; z <= half + 1; z++) {
                    int a = Math.max(Math.abs(x), Math.abs(z));
                    if (y == 0) {
                        this.set(x, y, z, a > HALL ? RED : this.mosaic(x, z));
                        this.set(x, -1, z, CUT);
                    } else if (a > half) {
                        int along = Math.abs(x) > half ? z : x;
                        if (y > SPRING) {
                            // the ribs of the ceiling shine
                            boolean rib = Math.abs(along) == 0 || Math.abs(along) == half / 2 + 1 && y % 2 == 0;
                            this.set(x, y, z, rib && y % 3 == 0 ? LAMP : y % 4 == 0 ? TRIM : y % 4 == 2 ? SIGNS : BRICK);
                        } else {
                            this.set(x, y, z, this.mural(along, y));
                        }
                    } else {
                        this.set(x, y, z, AIR);
                    }
                }
            }
        }
        // under the eaves, a cornice
        for (int i = -HALL; i <= HALL; i++) {
            this.set(i, SPRING, -HALL, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH));
            this.set(i, SPRING, HALL, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.SOUTH));
            this.set(-HALL, SPRING, i, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.WEST));
            this.set(HALL, SPRING, i, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.EAST));
        }
        // two rows of pillars, three thick: what one hides behind
        for (int s = -1; s <= 1; s += 2) {
            for (int z : new int[]{-14, -5, 5, 14}) {
                this.pillar(16 * s, z);
            }
        }
        // the corners: fires
        for (int s = -1; s <= 1; s += 2) {
            for (int t = -1; t <= 1; t += 2) {
                this.fill(23 * s, 1, 23 * t, 24 * s, 1, 24 * t, CUT);
                this.brazier(24 * s, 2, 24 * t);
                this.set(23 * s, 2, 23 * t, SLAB);
            }
        }
        this.dais();
        // light with no lamp to it, so that the whole floor can be seen in the fight
        for (int x = -24; x <= 24; x += 6) {
            for (int z = -24; z <= 24; z += 6) {
                for (int y = 5; y <= 29; y += 8) {
                    if (this.there(x, y, z) == AIR) {
                        this.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, y == 5 ? 12 : 9));
                    }
                }
            }
        }
        // the sun: a disc of light in a ring of gold, on chains
        for (int y = 35; y <= 41; y++) {
            this.set(0, y, 0, Blocks.CHAIN.defaultBlockState());
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int d = x * x + z * z;
                if (d <= 29) {
                    this.set(x, 34, z, d <= 5 ? LAMP : d <= 10 ? OCHRE : d <= 18 ? LAMP : GOLD);
                }
            }
        }
    }

    /** At the north end: a dais of three steps, the throne on it, and behind it a wall with the sun and its wings. */
    private void dais() {
        for (int y = 1; y <= 3; y++) {
            int wide = 9 - y;
            int front = -10 - y;
            int back = -23 + y;
            for (int x = -wide; x <= wide; x++) {
                for (int z = back; z <= front; z++) {
                    boolean side = Math.abs(x) == wide;
                    BlockState made;
                    if (side && (z == front || z == back)) {
                        made = SLAB;
                    } else if (z == front) {
                        made = stair(Math.abs(x) <= 1 ? Blocks.SMOOTH_RED_SANDSTONE_STAIRS : Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH);
                    } else if (z == back) {
                        made = stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.SOUTH);
                    } else if (side) {
                        made = stair(Blocks.SMOOTH_SANDSTONE_STAIRS, x > 0 ? Direction.WEST : Direction.EAST);
                    } else {
                        made = y < 3 ? BRICK : Math.abs(x) <= 1 ? RED_SMOOTH : Math.abs(x) == 2 || z == front - 1 ? TILE : BRICK;
                    }
                    this.set(x, y, z, made);
                }
            }
        }
        // the wall behind her: stepped at its top, a niche of signs in it
        for (int x = -5; x <= 5; x++) {
            int a = Math.abs(x);
            int top = a <= 1 ? 18 : a <= 3 ? 17 : 15;
            for (int y = THRONE_Y; y <= top; y++) {
                BlockState made = y == top ? GOLD : y == top - 1 ? TRIM : a == 5 ? SHAFT : a == 4 ? SIGNS : y % 5 == 3 ? TRIM : a == 3 ? BRICK : y % 2 == 0 ? SIGNS : BRICK;
                this.set(x, y, -20, made);
                this.set(x, y, -19, a >= 4 || y >= top - 1 ? made : AIR);
            }
            // (the niche glows from below, behind the throne)
            if (a == 3) {
                this.set(x, THRONE_Y, -19, LAMP);
                this.set(x, THRONE_Y + 9, -19, LAMP);
            }
        }
        // the sun over it, and its wings: feathers in three rows, gold, turquoise and lapis
        int sy = 14;
        for (int x = -12; x <= 12; x++) {
            int a = Math.abs(x);
            for (int y = sy - 5; y <= sy + 4; y++) {
                int d = x * x + (y - sy) * (y - sy);
                if (d <= 10) {
                    this.set(x, y, -18, d <= 2 ? LAMP : d <= 5 ? OCHRE : GOLD);
                } else if (a >= 3) {
                    int under = sy + 1 + (a - 3) / 4 - y;
                    int deep = 5 - (a - 3) / 2;
                    if (under >= 0 && under <= deep) {
                        this.set(x, y, -18, under == 0 ? GOLD : under <= 1 ? OCHRE : under <= 3 ? TEAL : Blocks.LAPIS_BLOCK.defaultBlockState());
                    }
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.brazier(5 * s, THRONE_Y, -14);
            // two seated beasts at the foot of the steps
            this.fill(10 * s, 1, -13, 11 * s, 1, -10, CUT);
            this.fill(10 * s, 2, -13, 11 * s, 2, -11, SMOOTH);
            this.fill(10 * s, 3, -13, 11 * s, 3, -12, SMOOTH);
            this.fill(10 * s, 4, -12, 11 * s, 4, -12, TEAL);
            this.fill(10 * s, 4, -11, 11 * s, 4, -11, GOLD);
            this.fill(10 * s, 3, -11, 11 * s, 3, -11, TRIM);
            this.fill(10 * s, 2, -10, 11 * s, 2, -10, SLAB);
        }
        this.set(0, THRONE_Y, -THRONE_WAY, OtherSide.SUN_THRONE.get().defaultBlockState());
        this.mark(0, THRONE_Y, -THRONE_WAY, What.THRONE);
    }

    /** The floor: a sun twelve blocks across, its rays reaching to the pillars. */
    private BlockState mosaic(int x, int z) {
        double r = Math.sqrt(x * x + z * z) * 17.0D / HALL;
        double a = Math.atan2(z, x);
        double ray = Math.abs(Mth.positiveModulo(a / (Math.PI / 8.0D) + 0.5D, 1.0D) - 0.5D) * 2.0D;
        if (r > 16.2D) {
            return TILE;
        }
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (ax == 14 && az == 0 || ax == 0 && az == 14 || ax == 10 && az == 10 || ax == 6 && az == 6 || ax == 22 && az % 10 == 0) {
            return LAMP; // lamps let into the floor, at the rays' ends
        }
        if (r < 5.2D) {
            return r > 4.3D ? TILE : RED_SMOOTH;
        }
        if (r < 6.2D) {
            return OCHRE;
        }
        if (r < 14.0D && ray < 0.62D * (14.0D - r) / 8.0D) {
            return r < 9.0D ? OCHRE : RED;
        }
        if (r >= 14.0D && r < 15.0D) {
            return TILE;
        }
        return this.hash(x, 0, z, 14) < 0.1D ? SANDSTONE : (x + z) % 2 == 0 ? SMOOTH : CUT;
    }

    /** The hall's walls: a frieze of figures walking toward the altar's end, under a band of stars. */
    private static final String[] FIGURE = {
            "...gg...",
            "..gggg..",
            "...dd...",
            "..ddddd.",
            "...ww...",
            ".dwwwwd.",
            "..wwww..",
            "..oooo..",
            "...dd...",
            "..d..d..",
            "..d..dd."};

    private BlockState mural(int along, int y) {
        if (y <= 1) {
            return RED;
        }
        if (y == 2 || y == 14) {
            return TRIM;
        }
        if (y == 13 || y == 16) {
            return SIGNS;
        }
        if (y > 14) {
            return y == SPRING ? TRIM : BRICK;
        }
        int row = 12 - y;
        if (row >= 0 && row < FIGURE.length - 1) {
            int column = Math.floorMod(along + 4, 9);
            if (column < 8) {
                char c = FIGURE[row].charAt(column);
                if (c != '.') {
                    return c == 'g' ? OCHRE : c == 'd' ? DARK : c == 'w' ? LIMESTONE : TEAL;
                }
            } else {
                return SHAFT;
            }
        }
        return BRICK;
    }

    private void pillar(int cx, int cz) {
        for (int y = 1; y <= SPRING; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean corner = x != 0 && z != 0;
                    BlockState made = y == 1 || y == 11 ? RED : y == 12 || y == 4 ? TRIM : y == 5 || y == 10 ? SIGNS : corner ? SHAFT : BRICK;
                    if ((y == 12 || y == 4) && !corner) {
                        made = LAMP;
                    }
                    this.set(cx + x, y, cz + z, made);
                }
            }
        }
        // its head opens like a flower
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int a = Math.max(Math.abs(x), Math.abs(z));
                if (a == 2 && !(Math.abs(x) == 2 && Math.abs(z) == 2)) {
                    this.set(cx + x, 13, cz + z, under(Blocks.SMOOTH_SANDSTONE_STAIRS, Math.abs(x) == 2 ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH));
                }
                if (a <= 2) {
                    this.set(cx + x, 14, cz + z, a == 2 ? OCHRE : CUT);
                    this.set(cx + x, 16, cz + z, SHAFT);
                    this.set(cx + x, 17, cz + z, TRIM);
                    this.set(cx + x, 15, cz + z, CUT);
                }
            }
        }
        for (int y = SPRING + 1; y <= SPRING + 9; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (this.there(cx + x, y, cz + z) == AIR) {
                        this.set(cx + x, y, cz + z, SHAFT);
                    }
                }
            }
        }
    }

    private void vault() {
        this.room(-7, -30, 7, -21, 0, 8);
        // the door: the seal of sand, in a frame of gold
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 7; y++) {
                for (int z = -20; z <= -18; z++) {
                    boolean way = Math.abs(x) <= 1 && y >= 1 && y <= 4;
                    boolean frame = Math.abs(x) <= 2 && y <= 5;
                    this.set(x, y, z, way ? z == -19 ? OtherSide.SAND_SEAL.get().defaultBlockState() : AIR : frame ? y == 0 ? RED : Math.abs(x) == 2 && y == 5 ? GOLD : SHAFT : TRIM);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.brazier(6 * s, 1, -22);
            this.chest(5 * s, 1, -30, Direction.SOUTH, What.VAULT);
            this.chest(2 * s, 1, -30, Direction.SOUTH, What.VAULT);
            // heaps of what was given her
            this.set(6 * s, 1, -28, GOLD);
            this.set(6 * s, 1, -27, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
            this.set(6 * s, 2, -28, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
            this.set(5 * s, 1, -28, SLAB);
            this.pot(6 * s, 1, -25);
            this.lantern(3 * s, 8, -25, 2);
        }
        this.fill(-1, 1, -26, 1, 1, -24, (x, y, z) -> x == 0 && z == -25 ? RED_SMOOTH : SLAB);
        this.set(0, 2, -25, Blocks.LAPIS_BLOCK.defaultBlockState());
        this.set(0, 3, -25, Blocks.LANTERN.defaultBlockState());
    }
}
