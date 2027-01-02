package com.marco.otherside.worldgen.bunker;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.CageGlassBlock;
import com.marco.otherside.block.KeycardReaderBlock;
import com.marco.otherside.flesh.Bunker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.106.0: the flesh bunker, whole, from its seed, in place of the Flesh Lab. One goes in from the south (+z); y 0 is the ground.
 * <pre>
 *   above    a guard house of concrete, and from it a straight stair down to
 *   first    (floor at -13) a corridor and six rooms: watch, beds, Flesh Fish in cages, library, cold store, canteen; at its north end a stair to
 *   second   (-21) the same corridor: servers, records, Flesh Rats in cages, operating room, furnace, tanks; at its south end a deep stair to
 *   third    (-37) two Flesh Brutes behind glass and one that is not, a gate, and the test hall: 37 by 37 and 14 high, a gallery round it, and in
 *            its middle the great tank with what waits in it ({@link com.marco.otherside.flesh.FleshAmalgamEntity})
 * </pre>
 */
public final class BunkerPlan {

    static final int X0 = -22;
    static final int X1 = 22;
    static final int Y0 = -39;
    static final int Y1 = 13;
    static final int Z0 = -32;
    static final int Z1 = 46;
    static final int F1 = -13;
    static final int F2 = -21;
    static final int F3 = -37;
    /** The middle of the hall. */
    private static final int CZ = -11;
    /** What is in the tank stands here. */
    public static final BlockPos BOSS = new BlockPos(0, F3 + 3, CZ);
    /** Just inside the guard house's door. */
    public static final BlockPos ENTRY = new BlockPos(0, 1, 39);

    public enum What { OFFICE, CHEST, LIBRARY, ARMOURY, LECTERN, FISH, CAGED_FISH, RAT, CAGED_RAT, BRUTE, CAGED_BRUTE, BOSS }

    /** {@code more}: which report lies on a lectern. */
    public record Mark(BlockPos at, What what, int more) {
    }

    private interface Paint {
        BlockState at(int x, int y, int z);
    }

    private static final int NX = X1 - X0 + 1;
    private static final int NY = Y1 - Y0 + 1;
    private static final int NZ = Z1 - Z0 + 1;

    final List<Mark> marks = new ArrayList<>();
    private final BlockState[] cells = new BlockState[NX * NY * NZ];
    private final boolean[] stands = new boolean[NX * NZ];
    private final int salt;

    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    /** What the whole is cut out of; {@link #skin} paints what one sees of it. */
    private static final BlockState MASS = Blocks.STONE.defaultBlockState();
    private static final BlockState BRICK = Bunker.BRICKS.get().defaultBlockState();
    private static final BlockState TILE = Bunker.TILES.get().defaultBlockState();
    private static final BlockState HAZARD = Bunker.HAZARD.get().defaultBlockState();
    private static final BlockState TANK = Bunker.TANK_GLASS.get().defaultBlockState();
    private static final BlockState STAIN = Bunker.STAIN.get().defaultBlockState();
    private static final BlockState CAGE = OtherSide.CAGE_GLASS.get().defaultBlockState();
    private static final BlockState DARK = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState GREY = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState PALE = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState DESK = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState RAIL = Blocks.BAMBOO_FENCE.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState SERVER = OtherSide.SERVER.get().defaultBlockState();

    BunkerPlan(long seed) {
        this.salt = (int) (seed ^ seed >>> 32) & 0xFFFF;
        this.mass();
        this.entry();
        this.corridor(F1);
        this.corridor(F2);
        this.down();
        this.deep();
        this.watch();
        this.beds();
        this.cages(F1, What.CAGED_FISH, What.FISH);
        this.library();
        this.cold();
        this.canteen();
        this.servers();
        this.records();
        this.cages(F2, What.CAGED_RAT, What.RAT);
        this.operating();
        this.furnace();
        this.tanks();
        this.cells();
        this.hall();
        this.tank();
        this.skin();
        this.blood();
        this.house();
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

    boolean stands(int x, int z) {
        return on(x, 0, z) && this.stands[(x - X0) * NZ + z - Z0];
    }

    /** What it stands on, down to the ground. */
    BlockState rock(int x, int y, int z) {
        double odd = this.hash(x, y, z, 2);
        return odd < 0.25D ? Blocks.COBBLESTONE.defaultBlockState() : odd < 0.4D ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    private void set(int x, int y, int z, BlockState state) {
        if (on(x, y, z)) {
            this.cells[index(x, y, z)] = state;
        }
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                    this.set(x, y, z, paint.at(x, y, z));
                }
            }
        }
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        this.fill(x0, y0, z0, x1, y1, z1, (x, y, z) -> state);
    }

    private double hash(int x, int y, int z, int more) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L ^ (this.salt + more * 7919L) * 2654435761L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private double noise(double x, double z, double size, int more) {
        int a = Mth.floor(x / size);
        int b = Mth.floor(z / size);
        double fx = x / size - a;
        double fz = z / size - b;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp(fz, Mth.lerp(fx, this.hash(a, more, b, 5), this.hash(a + 1, more, b, 5)), Mth.lerp(fx, this.hash(a, more, b + 1, 5), this.hash(a + 1, more, b + 1, 5)));
    }

    private static BlockState stair(Direction up) {
        return Bunker.BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static BlockState under(Direction wall) {
        return stair(wall).setValue(StairBlock.HALF, Half.TOP);
    }

    private static BlockState facing(Block block, Direction way) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, way);
    }

    /** A tube on a ceiling, along x or z. */
    private static BlockState lamp(boolean alongZ) {
        return Bunker.LAMP.get().defaultBlockState().setValue(Bunker.Lamp.FACING, Direction.DOWN).setValue(Bunker.Lamp.TURNED, alongZ);
    }

    /** A tube on a wall, its light falling {@code away} from it. */
    private static BlockState sconce(Direction away) {
        return Bunker.LAMP.get().defaultBlockState().setValue(Bunker.Lamp.FACING, away);
    }

    private void mark(int x, int y, int z, What what) {
        this.marks.add(new Mark(new BlockPos(x, y, z), what, 0));
    }

    private void chest(int x, int y, int z, Direction way, What what) {
        this.set(x, y, z, facing(Blocks.CHEST, way));
        this.mark(x, y, z, what);
    }

    private void lectern(int x, int y, int z, Direction way, int report) {
        this.set(x, y, z, facing(Blocks.LECTERN, way).setValue(LecternBlock.HAS_BOOK, true));
        this.marks.add(new Mark(new BlockPos(x, y, z), What.LECTERN, report));
    }

    private static BlockState computer(Direction way) {
        return OtherSide.COMPUTER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, way);
    }

    // ------------------------------------------------------------------ what it is cut out of

    private void mass() {
        this.fill(-19, F2 - 1, -22, 19, F1 + 7, 22, MASS);
        this.fill(-5, F2 - 1, -31, 5, F1 + 7, -22, MASS);
        this.fill(-5, F3 - 1, 22, 5, F2 + 6, 31, MASS);
        this.fill(-20, F3 - 1, -31, 20, F2 - 1, 9, MASS);
        this.fill(-14, F3 - 1, 8, 14, F3 + 8, 22, MASS);
    }

    /** Down from the guard house to the first floor. */
    private void entry() {
        for (int z = 33; z >= 21; z--) {
            int y = z - 33;
            this.fill(-4, y - 2, z, 4, Math.min(6, y + 7), z, MASS);
            this.fill(-2, y + 1, z, 2, Math.min(4, y + 5), z, AIR);
            this.fill(-2, y, z, 2, y, z, stair(Direction.SOUTH));
            if (z % 4 == 1) {
                this.set(-3, y + 3, z, GREY);
                this.set(3, y + 3, z, GREY);
                this.set(-2, y + 3, z, sconce(Direction.EAST));
                this.set(2, y + 3, z, sconce(Direction.WEST));
            }
        }
        this.fill(-2, F1 + 1, 20, 2, F1 + 5, 21, AIR);
        for (int z = 21; z <= 33; z++) {
            this.fill(-2, z - 33, z, 2, z - 33, z, stair(Direction.SOUTH));
        }
    }

    // ------------------------------------------------------------------ the corridors and the stairs between them

    private void corridor(int f) {
        this.fill(-2, f + 1, -20, 2, f + 5, 20, AIR);
        for (int z : new int[]{-18, -9, -4, 4, 9, 18}) {
            for (int s = -1; s <= 1; s += 2) {
                this.fill(2 * s, f + 1, z, 2 * s, f + 5, z, DARK);
            }
            this.fill(-1, f + 5, z, 1, f + 5, z, DARK);
            this.set(-1, f + 4, z, under(Direction.WEST));
            this.set(1, f + 4, z, under(Direction.EAST));
        }
        for (int z = -20; z <= 20; z++) {
            if (Math.abs(z) % 5 != 0 && this.get(0, f + 5, z) == AIR && !(f == F2 && this.hash(z / 5, f, 0, 9) < 0.25D)) {
                this.set(0, f + 5, z, lamp(true));
            }
        }
        for (int room = -1; room <= 1; room++) {
            for (int s = -1; s <= 1; s += 2) {
                int c = 14 * room;
                this.fill(s * 4, f + 1, c - 6, s * 17, f + 5, c + 6, AIR);
                // its door: two wide, three high, under stripes
                this.fill(s * 3, f + 1, c - 1, s * 3, f + 3, c, AIR);
                this.fill(s * 3, f + 4, c - 2, s * 3, f + 4, c + 1, HAZARD);
                this.fill(s * 3, f + 1, c - 2, s * 3, f + 3, c - 2, DARK);
                this.fill(s * 3, f + 1, c + 1, s * 3, f + 3, c + 1, DARK);
                for (int i : new int[]{3, 10}) {
                    for (int z = c - 4; z <= c + 4; z++) {
                        if (z != c && !(f == F2 && this.hash(i, room, s, 11) < 0.2D)) {
                            this.set(s * (4 + i), f + 5, z, lamp(true));
                        }
                    }
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int z : new int[]{-11, 6}) {
                this.set(2 * s, f + 2, z, facing(Bunker.PANEL.get(), s > 0 ? Direction.WEST : Direction.EAST));
            }
        }
    }

    /** From the first floor to the second, at the north end: down northward on the west, back southward on the east. */
    private void down() {
        this.fill(-3, F2 + 1, -29, 3, F1 + 5, -22, AIR);
        this.fill(-2, F1 + 1, -21, 2, F1 + 4, -21, AIR);
        this.fill(-2, F2 + 1, -21, 2, F2 + 4, -21, AIR);
        this.fill(-3, F1 - 1, -22, 3, F1, -22, MASS);
        this.flight(-3, -1, F1, -23, -1, true);
        this.fill(-3, F1 - 5, -29, 3, F1 - 4, -27, MASS);
        this.flight(1, 3, F1 - 4, -26, 1, false);
        this.fill(0, F2 + 1, -26, 0, F1 + 1, -23, BARS);
        this.fill(1, F1, -23, 3, F1, -23, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        this.fill(1, F1 + 1, -23, 3, F1 + 1, -23, BARS);
        this.set(-2, F1 + 5, -26, lamp(true));
        this.set(2, F1 + 5, -26, lamp(true));
        for (int x = -1; x <= 1; x++) {
            this.set(x, F1 - 1, -29, sconce(Direction.SOUTH));
            this.set(x, F1 + 3, -29, sconce(Direction.SOUTH));
        }
    }

    /** Four steps, from the floor {@code top} at {@code z} on, toward {@code way}. */
    private void flight(int x0, int x1, int top, int z, int way, boolean open) {
        for (int i = 0; i < 4; i++) {
            this.fill(x0, top - i - 1, z + i * way, x1, top - i - 1, z + i * way, MASS);
            this.fill(x0, top - i, z + i * way, x1, top - i, z + i * way, stair(way > 0 ? Direction.NORTH : Direction.SOUTH));
        }
    }

    /** From the second floor to the third, at the south end: four flights round a wall. */
    private void deep() {
        this.fill(-3, F3 + 1, 22, 3, F2 + 5, 29, AIR);
        this.fill(-2, F2 + 1, 21, 2, F2 + 4, 21, AIR);
        this.fill(-2, F3 + 1, 21, 2, F3 + 4, 21, AIR);
        this.fill(0, F3 + 1, 23, 0, F2 + 1, 26, (x, y, z) -> z == 23 || z == 26 ? DARK : BRICK);
        this.fill(-3, F2 - 1, 22, 3, F2, 22, MASS);
        for (int turn = 0; turn < 2; turn++) {
            int top = F2 - 8 * turn;
            this.flight(-3, -1, top, 23, 1, true);
            this.fill(-3, top - 5, 27, 3, top - 4, 29, MASS);
            this.flight(1, 3, top - 4, 26, -1, false);
            if (turn == 0) {
                this.fill(-3, top - 9, 22, 3, top - 8, 22, MASS);
            }
            for (int x = -1; x <= 1; x++) {
                this.set(x, top - 1, 29, sconce(Direction.NORTH));
            }
            this.set(-3, top - 5, 24, sconce(Direction.EAST));
            this.set(3, top - 3, 24, sconce(Direction.WEST));
        }
        this.fill(1, F2, 23, 3, F2, 23, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        this.fill(1, F2 + 1, 23, 3, F2 + 1, 23, BARS);
        this.fill(1, F2 - 7, 23, 3, F2 - 7, 23, BARS);
        for (int x = -1; x <= 1; x++) {
            this.set(x, F2 + 5, 25, lamp(false));
            this.set(x, F3 + 4, 22, AIR);
        }
    }

    // ------------------------------------------------------------------ the first floor

    private static int at(int side, int i) {
        return side * (4 + i);
    }

    private static Direction in(int side) {
        return side > 0 ? Direction.WEST : Direction.EAST;
    }

    /** South-east: the watch. */
    private void watch() {
        int f = F1;
        for (int z = 9; z <= 16; z++) {
            this.set(at(1, 5), f + 1, z, z == 9 || z == 16 ? SMOOTH : z % 3 == 0 ? facing(Bunker.CONSOLE.get(), Direction.EAST) : DESK);
        }
        this.set(at(1, 5), f + 2, 10, computer(Direction.EAST));
        this.set(at(1, 5), f + 2, 14, computer(Direction.EAST));
        this.set(at(1, 7), f + 1, 10, facing(Bunker.CHAIR.get(), Direction.WEST));
        this.set(at(1, 7), f + 1, 14, facing(Bunker.CHAIR.get(), Direction.SOUTH));
        for (int z = 9; z <= 19; z++) {
            if (z % 3 != 0) {
                this.fill(at(1, 13), f + 1, z, at(1, 13), f + 2, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
            }
        }
        this.chest(at(1, 11), f + 1, 20, Direction.NORTH, What.OFFICE);
        this.chest(at(1, 3), f + 1, 20, Direction.NORTH, What.CHEST);
        this.set(at(1, 6), f + 2, 20, facing(Bunker.PANEL.get(), Direction.NORTH));
        this.set(at(1, 8), f + 2, 20, facing(Bunker.PANEL.get(), Direction.NORTH));
        this.lectern(at(1, 1), f + 1, 9, Direction.SOUTH, 0);
        // a table to eat and play cards at, and a wall of screens
        this.fill(at(1, 9), f + 1, 17, at(1, 10), f + 1, 18, DESK);
        this.set(at(1, 9), f + 2, 17, Blocks.CANDLE.defaultBlockState());
        this.set(at(1, 8), f + 1, 17, facing(Bunker.CHAIR.get(), Direction.EAST));
        this.set(at(1, 11), f + 1, 18, facing(Bunker.CHAIR.get(), Direction.WEST));
        for (int i = 4; i <= 9; i++) {
            this.set(at(1, i), f + 1, 8, facing(Bunker.CONSOLE.get(), Direction.SOUTH));
        }
        this.set(at(1, 11), f + 1, 8, facing(Bunker.CART.get(), Direction.SOUTH));
    }

    /** South-west: bunks. */
    private void beds() {
        int f = F1;
        for (int z = 8; z <= 20; z += 3) {
            BlockState bed = facing(Blocks.GRAY_BED, Direction.WEST);
            this.set(at(-1, 12), f + 1, z, bed.setValue(BedBlock.PART, BedPart.FOOT));
            this.set(at(-1, 13), f + 1, z, bed.setValue(BedBlock.PART, BedPart.HEAD));
            if (z < 20) {
                this.set(at(-1, 13), f + 1, z + 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
                this.set(at(-1, 13), f + 2, z + 1, z % 2 == 0 ? Blocks.LANTERN.defaultBlockState() : Blocks.POTTED_DEAD_BUSH.defaultBlockState());
            }
        }
        this.fill(at(-1, 5), f + 1, 11, at(-1, 9), f + 1, 17, (x, y, z) -> this.hash(x, y, z, 21) < 0.12D ? AIR : Blocks.GRAY_CARPET.defaultBlockState());
        this.chest(at(-1, 4), f + 1, 20, Direction.NORTH, What.CHEST);
        this.set(at(-1, 5), f + 1, 20, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.NORTH));
        // lockers down the middle
        for (int z = 11; z <= 17; z++) {
            this.fill(at(-1, 3), f + 1, z, at(-1, 3), f + 2, z, z == 14 ? BRICK : Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, z % 2 == 0 ? Direction.EAST : Direction.WEST));
            this.set(at(-1, 3), f + 3, z, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
        this.set(at(-1, 7), f + 1, 8, DESK);
        this.set(at(-1, 7), f + 2, 8, computer(Direction.SOUTH));
        this.set(at(-1, 7), f + 1, 10, facing(Bunker.CHAIR.get(), Direction.NORTH));
        this.set(at(-1, 6), f + 1, 8, DESK);
        this.set(at(-1, 8), f + 1, 8, DESK);
    }

    /** East, in the middle, on both floors: three cells behind glass; on the second floor the middle one stands open. */
    private void cages(int f, What caged, What free) {
        int front = at(1, 7);
        this.fill(front, f + 1, -6, front, f + 5, 6, CAGE);
        this.fill(front + 1, f + 1, -2, at(1, 13), f + 5, -2, BRICK);
        this.fill(front + 1, f + 1, 2, at(1, 13), f + 5, 2, BRICK);
        for (int z : new int[]{-2, 2}) {
            this.fill(front, f + 1, z, front, f + 5, z, DARK);
        }
        this.fill(front, f + 5, -6, front, f + 5, 6, HAZARD);
        for (int k = -1; k <= 1; k++) {
            int z = k * 4 + (k < 0 ? -1 : k > 0 ? 1 : 0);
            boolean open = f == F2 && k == 0;
            BlockState door = CAGE.setValue(CageGlassBlock.DOOR, true).setValue(CageGlassBlock.OPEN, open);
            this.set(front, f + 1, z, door);
            this.set(front, f + 2, z, door);
            this.set(front, f + 2, z - 1, facing(OtherSide.KEYCARD_READER.get(), Direction.WEST).setValue(KeycardReaderBlock.UNLOCKED, open));
            this.fill(front + 1, f, z - 1, at(1, 13), f, z + 1, (x, y, q) -> this.hash(x, y, q, 31) < 0.3D ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
            this.set(at(1, 12), f + 1, z + 1, Blocks.BONE_BLOCK.defaultBlockState());
            if (open) {
                this.mark(at(1, 4), f + 1, 2, free);
                this.mark(at(1, 2), f + 1, -4, free);
            } else {
                this.mark(at(1, 10), f + 1, z, caged);
                if (k != 0) {
                    this.mark(at(1, 11), f + 1, z - (f == F1 ? 1 : 0), caged);
                }
            }
        }
        this.set(at(1, 2), f + 1, 5, facing(Bunker.CONSOLE.get(), Direction.WEST));
        this.set(at(1, 2), f + 1, 6, facing(Bunker.CONSOLE.get(), Direction.WEST));
        this.set(at(1, 0), f + 1, 5, facing(Bunker.CHAIR.get(), Direction.EAST));
        this.lectern(at(1, 1), f + 1, -6, Direction.SOUTH, f == F1 ? 1 : 3);
        this.set(at(1, 3), f + 1, -6, facing(Bunker.CYLINDER.get(), Direction.NORTH));
        this.set(at(1, 4), f + 1, -6, facing(Bunker.CYLINDER.get(), Direction.NORTH));
        this.set(at(1, 4), f + 1, 6, facing(Bunker.BARREL.get(), Direction.NORTH));
    }

    /** West, in the middle: the library. */
    private void library() {
        int f = F1;
        for (int z = -6; z <= 6; z++) {
            this.fill(at(-1, 13), f + 1, z, at(-1, 13), f + 4, z, Math.abs(z) % 4 == 2 ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
        }
        for (int s = -1; s <= 1; s += 2) {
            this.fill(at(-1, 4), f + 1, 3 * s, at(-1, 9), f + 3, 3 * s, (x, y, z) -> this.hash(x, y, z, 41) < 0.14D ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
            this.fill(at(-1, 4), f + 4, 3 * s, at(-1, 9), f + 4, 3 * s, Blocks.SPRUCE_SLAB.defaultBlockState());
            this.set(at(-1, 3), f + 1, 3 * s, Blocks.SPRUCE_LOG.defaultBlockState());
            this.set(at(-1, 3), f + 2, 3 * s, Blocks.LANTERN.defaultBlockState());
        }
        this.fill(at(-1, 6), f + 1, -1, at(-1, 9), f + 1, 0, Blocks.BROWN_CARPET.defaultBlockState());
        this.lectern(at(-1, 11), f + 1, -5, in(-1), 2);
        this.lectern(at(-1, 11), f + 1, 5, in(-1), 4);
        this.chest(at(-1, 12), f + 1, 0, in(-1), What.LIBRARY);
        this.set(at(-1, 2), f + 1, 6, DESK);
        this.set(at(-1, 3), f + 1, 6, DESK);
        this.set(at(-1, 3), f + 2, 6, Blocks.POTTED_FERN.defaultBlockState());
    }

    /** North-east: the cold store, and what got out in it. */
    private void cold() {
        int f = F1;
        this.fill(at(1, 0), f, -20, at(1, 13), f, -8, (x, y, z) -> this.noise(x, z, 4, 51) > 0.5D ? Blocks.PACKED_ICE.defaultBlockState() : TILE);
        int mx = at(1, 9);
        int mz = -15;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                double r = Math.hypot(x, z);
                if (r > 2.5D) {
                    continue;
                }
                this.set(mx + x, f + 1, mz + z, GREY);
                this.set(mx + x, f + 5, mz + z, WHITE);
                if (r >= 1.5D) {
                    boolean broken = z > 0 && x < 1;
                    this.set(mx + x, f + 2, mz + z, TANK);
                    for (int y = 3; y <= 4; y++) {
                        if (!broken && !(this.hash(x, y, z, 52) < 0.2D)) {
                            this.set(mx + x, f + y, mz + z, TANK);
                        }
                    }
                }
            }
        }
        for (int z = -20; z <= -18; z++) {
            this.set(at(1, 13), f + 1, z, facing(Bunker.BARREL.get(), Direction.WEST));
        }
        this.set(at(1, 12), f + 1, -20, facing(Bunker.BARREL.get(), Direction.SOUTH));
        this.set(at(1, 13), f + 2, -20, facing(Bunker.BARREL.get(), Direction.SOUTH));
        for (int z = -12; z <= -9; z++) {
            this.set(at(1, 13), f + 1, z, facing(Bunker.CYLINDER.get(), Direction.WEST));
        }
        for (int i = 2; i <= 5; i++) {
            this.set(at(1, i), f + 1, -20, Blocks.PACKED_ICE.defaultBlockState());
            this.set(at(1, i), f + 2, -20, i % 2 == 0 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
        }
        for (int i = 2; i <= 6; i += 2) {
            this.set(at(1, i), f + 5, -18, CHAIN);
            this.set(at(1, i), f + 4, -18, CHAIN);
        }
        this.chest(at(1, 8), f + 1, -20, Direction.SOUTH, What.CHEST);
        this.mark(at(1, 5), f + 1, -12, What.FISH);
        this.mark(at(1, 11), f + 1, -10, What.FISH);
        this.mark(at(1, 4), f + 1, -17, What.FISH);
    }

    /** North-west: the canteen. */
    private void canteen() {
        int f = F1;
        for (int z : new int[]{-17, -11}) {
            this.fill(at(-1, 4), f + 1, z, at(-1, 9), f + 1, z, DESK);
            for (int i = 4; i <= 9; i++) {
                if (this.hash(i, z, 0, 61) < 0.75D) {
                    this.set(at(-1, i), f + 1, z - 1, facing(Bunker.CHAIR.get(), Direction.SOUTH));
                }
                if (this.hash(i, z, 1, 61) < 0.75D) {
                    this.set(at(-1, i), f + 1, z + 1, facing(Bunker.CHAIR.get(), Direction.NORTH));
                }
            }
            this.set(at(-1, 5), f + 2, z, Blocks.CANDLE.defaultBlockState());
            this.set(at(-1, 8), f + 2, z, z == -11 ? Blocks.CAKE.defaultBlockState() : Blocks.FLOWER_POT.defaultBlockState());
        }
        for (int z = -20; z <= -8; z++) {
            BlockState s = switch ((z + 20) % 6) {
                case 0 -> facing(Blocks.SMOKER, Direction.EAST);
                case 1, 4 -> SMOOTH;
                case 2 -> Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 2);
                case 3 -> facing(Blocks.FURNACE, Direction.EAST);
                default -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST);
            };
            this.set(at(-1, 13), f + 1, z, s);
            this.set(at(-1, 13), f + 4, z, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
        this.chest(at(-1, 2), f + 1, -20, Direction.SOUTH, What.CHEST);
        this.set(at(-1, 3), f + 1, -20, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        this.set(at(-1, 3), f + 1, -20, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        this.mark(at(-1, 10), f + 1, -14, What.FISH);
    }

    // ------------------------------------------------------------------ the second floor

    private void servers() {
        int f = F2;
        for (int i : new int[]{4, 7, 10}) {
            for (int z = 9; z <= 19; z++) {
                if (z == 14 || z == 13) {
                    continue;
                }
                this.fill(at(1, i), f + 1, z, at(1, i), f + 3, z, SERVER);
            }
        }
        this.set(at(1, 13), f + 1, 20, facing(OtherSide.DATA_SERVER.get(), Direction.WEST));
        this.set(at(1, 13), f + 1, 12, facing(OtherSide.DATA_SERVER.get(), Direction.WEST));
        this.set(at(1, 13), f + 2, 16, facing(Bunker.PANEL.get(), Direction.WEST));
        this.set(at(1, 13), f + 2, 17, facing(Bunker.PANEL.get(), Direction.WEST));
        this.chest(at(1, 13), f + 1, 8, Direction.WEST, What.CHEST);
        this.set(at(1, 1), f + 1, 20, facing(Bunker.CONSOLE.get(), Direction.NORTH));
        this.set(at(1, 2), f + 1, 20, facing(Bunker.CONSOLE.get(), Direction.NORTH));
        this.set(at(1, 1), f + 1, 18, facing(Bunker.CHAIR.get(), Direction.SOUTH));
    }

    private void records() {
        int f = F2;
        for (int i = 3; i <= 12; i += 3) {
            for (int s = 0; s <= 1; s++) {
                int z0 = s == 0 ? 8 : 16;
                this.fill(at(-1, i), f + 1, z0, at(-1, i), f + 3, z0 + 3, (x, y, z) -> this.hash(x, y, z, 71) < 0.3D ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST)
                        : this.hash(x, y, z, 72) < 0.2D ? BARS : facing(Blocks.CHISELED_BOOKSHELF, Direction.EAST));
            }
        }
        this.lectern(at(-1, 13), f + 1, 13, Direction.EAST, 5);
        this.chest(at(-1, 13), f + 1, 14, Direction.EAST, What.CHEST);
        this.mark(at(-1, 8), f + 1, 14, What.RAT);
    }

    /** West, in the middle: where they were opened. */
    private void operating() {
        int f = F2;
        this.fill(at(-1, 0), f, -6, at(-1, 13), f, 6, TILE);
        for (int z : new int[]{-4, 4}) {
            this.set(at(-1, 7), f + 1, z, OtherSide.SURGERY_TABLE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            this.set(at(-1, 7), f + 5, z + 1, facing(Bunker.ARM.get(), Direction.SOUTH));
            this.set(at(-1, 10), f + 1, z, facing(Bunker.CYLINDER.get(), Direction.EAST));
            this.set(at(-1, 4), f + 1, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1));
        }
        this.set(at(-1, 6), f + 1, -2, facing(Bunker.CART.get(), Direction.EAST));
        this.set(at(-1, 6), f + 1, 2, facing(Bunker.CART.get(), Direction.EAST));
        for (int z = -3; z <= 2; z++) {
            this.set(at(-1, 13), f + 1, z, z == -3 || z == 2 ? facing(Bunker.BARREL.get(), Direction.EAST) : facing(Bunker.CONSOLE.get(), Direction.EAST));
        }
        this.set(at(-1, 11), f + 1, -1, facing(Bunker.CHAIR.get(), Direction.WEST));
        this.chest(at(-1, 13), f + 1, 6, Direction.EAST, What.CHEST);
        this.set(at(-1, 13), f + 2, -5, facing(Bunker.PANEL.get(), Direction.EAST));
        this.lectern(at(-1, 11), f + 1, 1, Direction.EAST, 6);
    }

    /** North-east: what was left of them went in here. */
    private void furnace() {
        int f = F2;
        BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        this.fill(at(1, 10), f + 1, -18, at(1, 13), f + 5, -10, brick);
        this.fill(at(1, 11), f + 1, -17, at(1, 12), f + 3, -11, AIR);
        this.fill(at(1, 11), f + 1, -17, at(1, 12), f + 1, -11, Blocks.LAVA.defaultBlockState());
        this.fill(at(1, 10), f + 1, -17, at(1, 10), f + 1, -11, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        this.fill(at(1, 10), f + 2, -17, at(1, 10), f + 3, -11, (x, y, z) -> z == -14 ? brick : BARS);
        this.fill(at(1, 9), f, -18, at(1, 9), f, -10, HAZARD);
        for (int i = 2; i <= 6; i += 2) {
            this.set(at(1, i), f + 1, -20, facing(Bunker.BARREL.get(), Direction.SOUTH));
            this.set(at(1, i + 1), f + 1, -20, this.hash(i, 0, 0, 81) < 0.5D ? Blocks.BONE_BLOCK.defaultBlockState() : facing(Bunker.BARREL.get(), Direction.WEST));
        }
        this.set(at(1, 5), f + 1, -9, Blocks.BONE_BLOCK.defaultBlockState());
        this.set(at(1, 6), f + 1, -8, Blocks.BONE_BLOCK.defaultBlockState());
        this.set(at(1, 6), f + 1, -9, Blocks.SKELETON_SKULL.defaultBlockState());
        this.chest(at(1, 9), f + 1, -20, Direction.SOUTH, What.CHEST);
        this.mark(at(1, 5), f + 1, -14, What.RAT);
    }

    /** North-west: small tanks, all empty, one of them from the inside. */
    private void tanks() {
        int f = F2;
        int k = 0;
        for (int i : new int[]{5, 11}) {
            for (int z : new int[]{-18, -14, -10}) {
                int x = at(-1, i);
                boolean burst = k++ == 2;
                this.fill(x - 1, f + 1, z - 1, x + 1, f + 1, z + 1, GREY);
                this.fill(x - 1, f + 5, z - 1, x + 1, f + 5, z + 1, WHITE);
                this.set(x, f + 1, z, Blocks.SEA_LANTERN.defaultBlockState());
                for (int y = 2; y <= 4; y++) {
                    for (int q = 0; q < 9; q++) {
                        int dx = q % 3 - 1;
                        int dz = q / 3 - 1;
                        this.set(x + dx, f + y, z + dz, q == 4 ? burst ? AIR : WATER : burst && this.hash(q, y, z, 91) < 0.6D ? AIR : TANK);
                    }
                }
            }
        }
        this.set(at(-1, 8), f + 1, -20, facing(Bunker.CONSOLE.get(), Direction.SOUTH));
        this.set(at(-1, 8), f + 1, -8, facing(Bunker.CONSOLE.get(), Direction.NORTH));
        this.chest(at(-1, 13), f + 1, -12, Direction.EAST, What.CHEST);
        this.mark(at(-1, 8), f + 1, -13, What.RAT);
    }

    // ------------------------------------------------------------------ the third floor

    /** Before the hall: two Brutes behind glass, one that is not, and the arms nobody reached. */
    private void cells() {
        int f = F3;
        this.fill(-12, f + 1, 9, 12, f + 6, 20, AIR);
        for (int s = -1; s <= 1; s += 2) {
            this.fill(6 * s, f + 1, 10, 6 * s, f + 6, 18, CAGE);
            this.fill(6 * s, f + 1, 10, 12 * s, f + 6, 10, BRICK);
            this.fill(6 * s, f + 1, 18, 12 * s, f + 6, 18, BRICK);
            this.fill(6 * s, f + 1, 10, 6 * s, f + 6, 10, DARK);
            this.fill(6 * s, f + 1, 18, 6 * s, f + 6, 18, DARK);
            this.fill(6 * s, f + 6, 10, 6 * s, f + 6, 18, HAZARD);
            BlockState door = CAGE.setValue(CageGlassBlock.DOOR, true);
            this.fill(6 * s, f + 1, 14, 6 * s, f + 4, 15, door);
            this.set(6 * s, f + 2, 13, facing(OtherSide.KEYCARD_READER.get(), in(s)));
            this.fill(7 * s, f, 11, 12 * s, f, 17, (x, y, z) -> this.hash(x, y, z, 31) < 0.35D ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
            this.set(11 * s, f + 1, 11, Blocks.BONE_BLOCK.defaultBlockState());
            this.set(12 * s, f + 1, 12, Blocks.BONE_BLOCK.defaultBlockState());
            this.mark(9 * s, f + 1, 14, What.CAGED_BRUTE);
            for (int z = 11; z <= 17; z++) {
                this.set(10 * s, f + 6, z, lamp(true));
                this.set(3 * s, f + 6, z, lamp(true));
            }
            this.chest(5 * s, f + 1, 20, in(s), s > 0 ? What.ARMOURY : What.CHEST);
            this.set(4 * s, f + 1, 9, facing(Bunker.BARREL.get(), Direction.SOUTH));
            this.set(5 * s, f + 1, 9, facing(Bunker.CYLINDER.get(), Direction.SOUTH));
        }
        this.lectern(-4, f + 1, 20, Direction.EAST, 7);
        this.mark(0, f + 1, 12, What.BRUTE);
    }

    private static double off(int x, int z) {
        return Math.hypot(x, z - CZ);
    }

    private boolean steps(int x, int z) {
        return Math.abs(x) >= 17 && (x < 0 ? z <= -3 && z >= -9 : z >= -19 && z <= -13);
    }

    private void hall() {
        int f = F3;
        int top = F2 - 2;
        int g = f + 7;
        this.fill(-18, f + 1, -29, 18, top, 7, AIR);
        // the gate
        this.fill(-2, f + 1, 8, 2, f + 4, 8, AIR);
        this.fill(-3, f + 5, 8, 3, f + 5, 8, HAZARD);
        this.fill(-3, f + 1, 8, -3, f + 4, 8, HAZARD);
        this.fill(3, f + 1, 8, 3, f + 4, 8, HAZARD);
        this.fill(-18, f, -29, 18, f, 7, (x, y, z) -> {
            double r = off(x, z);
            if (r >= 9.4D && r < 10.6D) {
                return HAZARD;
            }
            return Math.floorMod(x, 6) == 0 || Math.floorMod(z - CZ, 6) == 0 ? SMOOTH : this.hash(x, y, z, 101) < 0.05D ? Blocks.ANDESITE.defaultBlockState() : PALE;
        });
        // the gallery, its edge, its rail, what holds it
        for (int x = -18; x <= 18; x++) {
            for (int z = -29; z <= 7; z++) {
                int dx = Math.abs(x) - 14;
                int dz = Math.max(-25 - z, z - 3);
                if (dx < 0 && dz < 0) {
                    continue;
                }
                boolean edge = dx <= 0 && dz <= 0;
                if (this.steps(x, z)) {
                    continue;
                }
                this.set(x, g, z, edge ? DARK : Math.floorMod(x + z, 2) == 0 ? SMOOTH : PALE);
                if (edge) {
                    this.set(x, g + 1, z, RAIL);
                    if (Math.floorMod(dx == 0 ? z : x, 4) == 1) {
                        this.set(x, g - 1, z, under(dx == 0 ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH));
                    }
                } else if (Math.abs(x) == 16 && dz < 0 || dz == 2 && Math.abs(x) < 14) {
                    this.set(x, g - 1, z, Math.floorMod(dz == 2 ? x : z, 6) < 4 ? lamp(dz != 2) : AIR);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            // the stairs, in the gallery's outer half, and a rail about their well
            for (int i = 0; i < 7; i++) {
                int z = s < 0 ? -3 - i : -19 + i;
                this.fill(17 * s, f + 1, z, 18 * s, f + i, z, MASS);
                this.fill(17 * s, f + 1 + i, z, 18 * s, f + 1 + i, z, stair(s < 0 ? Direction.NORTH : Direction.SOUTH));
                this.set(16 * s, g + 1, z, i < 6 ? RAIL : AIR);
            }
            int foot = s < 0 ? -2 : -20;
            this.fill(17 * s, g + 1, foot, 18 * s, g + 1, foot, RAIL);
            this.set(16 * s, g + 1, foot, RAIL);
            this.fill(16 * s, g, s < 0 ? -9 : -19, 16 * s, g, s < 0 ? -3 : -13, SMOOTH);
            for (int z : new int[]{-28, -22, s < 0 ? -16 : -10, 1, 6}) {
                this.fill(18 * s, f + 1, z, 18 * s, top, z, DARK);
                this.set(17 * s, g + 5, z, under(s > 0 ? Direction.EAST : Direction.WEST));
            }
            for (int z : new int[]{-25, -19, -7, 4}) {
                this.set(18 * s, g + 3, z, sconce(s > 0 ? Direction.WEST : Direction.EAST));
            }
        }
        // beams, and long tubes between them
        for (int z = -29; z <= 7; z++) {
            for (int x = -18; x <= 18; x++) {
                int k = Math.floorMod(z - CZ, 6);
                if (k == 3) {
                    this.set(x, top, z, DARK);
                } else if (k == 0 && Math.floorMod(x, 7) > 1) {
                    this.set(x, top, z, lamp(false));
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int q = -1; q <= 1; q += 2) {
                this.fill(11 * s, top - 3, CZ + 10 * q, 11 * s, top, CZ + 10 * q, CHAIN);
                this.set(11 * s, top - 4, CZ + 10 * q, Blocks.SHROOMLIGHT.defaultBlockState());
            }
            // the arms over the tank
            this.fill(11 * s, top - 4, CZ, 11 * s, top, CZ, (x, y, z) -> y == top ? DARK : Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
            this.set(11 * s, top - 5, CZ, facing(Bunker.ARM.get(), s > 0 ? Direction.EAST : Direction.WEST));
        }
        this.props(f, g);
    }

    /** What stands along the hall's walls. */
    private void props(int f, int g) {
        // north: racks
        for (int x = -13; x <= 13; x++) {
            if (Math.floorMod(x, 5) != 0) {
                this.fill(x, f + 1, -29, x, f + 3, -29, SERVER);
            }
        }
        for (int x = -2; x <= 2; x++) {
            this.set(x, f + 1, -27, facing(Bunker.CONSOLE.get(), Direction.SOUTH));
        }
        // east: desks (south of the stair's foot, north of it barrels)
        for (int z = -9; z <= -1; z++) {
            boolean seat = Math.floorMod(z, 3) == 0;
            if (this.get(18, f + 1, z) == AIR) {
                this.set(18, f + 1, z, DESK);
                if (seat) {
                    this.set(18, f + 2, z, computer(Direction.WEST));
                    this.set(16, f + 1, z, facing(Bunker.CHAIR.get(), Direction.EAST));
                }
            }
        }
        for (int[] p : new int[][]{{17, -28}, {17, -27}, {16, -28}, {18, -26}, {-17, 7}, {-16, 7}, {-18, 5}, {-17, 5}, {13, 7}, {14, 7}}) {
            this.set(p[0], f + 1, p[1], facing(Bunker.BARREL.get(), this.hash(p[0], 0, p[1], 7) < 0.5D ? Direction.SOUTH : Direction.EAST));
        }
        this.set(17, f + 2, -28, facing(Bunker.BARREL.get(), Direction.SOUTH));
        for (int[] p : new int[][]{{-17, -28}, {-17, -27}, {-16, -28}, {17, 7}, {16, 7}, {-18, -1}}) {
            this.set(p[0], f + 1, p[1], facing(Bunker.CYLINDER.get(), Direction.SOUTH));
        }
        // west: the generator
        for (int z = -20; z <= -17; z++) {
            this.set(-18, f + 1, z, facing(Blocks.BLAST_FURNACE, Direction.EAST));
            this.set(-17, f + 1, z, z == -20 || z == -17 ? DARK : Blocks.IRON_BLOCK.defaultBlockState());
            this.set(-18, f + 2, z, z == -20 || z == -17 ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.REDSTONE_BLOCK.defaultBlockState());
            this.set(-18, f + 3, z, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
        for (int z : new int[]{-26, -24, -13, -11}) {
            this.set(-18, f + 2, z, facing(Bunker.PANEL.get(), Direction.EAST));
        }
        for (int x : new int[]{-9, -6, 6, 9}) {
            this.set(x, f + 2, 7, facing(Bunker.PANEL.get(), Direction.NORTH));
        }
        // up on the gallery: consoles that look down on it, and a chest
        for (int x = -4; x <= 4; x++) {
            if (x != 0) {
                this.set(x, g + 1, -27, facing(Bunker.CONSOLE.get(), Direction.NORTH));
            }
        }
        this.set(-2, g + 1, -29, facing(Bunker.CHAIR.get(), Direction.SOUTH));
        this.set(3, g + 1, -29, facing(Bunker.CHAIR.get(), Direction.SOUTH));
        this.chest(-13, g + 1, -29, Direction.SOUTH, What.CHEST);
        this.chest(13, g + 1, 7, Direction.NORTH, What.ARMOURY);
        this.set(-10, g + 1, 7, DESK);
        this.set(-9, g + 1, 7, DESK);
        this.set(-10, g + 2, 7, computer(Direction.NORTH));
        this.set(-10, g + 1, 5, facing(Bunker.CHAIR.get(), Direction.SOUTH));
    }

    private void lay(int x, int y, int z, Direction along) {
        if (this.get(x, y, z) == AIR) {
            this.set(x, y, z, facing(Bunker.CABLES.get(), along));
        }
    }

    private void tank() {
        int f = F3;
        int top = F2 - 2;
        for (int x = -9; x <= 9; x++) {
            for (int z = CZ - 9; z <= CZ + 9; z++) {
                double r = off(x, z);
                double turn = Math.toDegrees(Math.atan2(z - CZ, x));
                if (r < 8.6D) {
                    this.set(x, f + 1, z, r >= 7.6D ? Math.floorMod((int) Math.round(turn / 12.0D), 2) == 0 ? DARK : SMOOTH : GREY);
                }
                if (r < 7.6D) {
                    this.set(x, f + 2, z, r < 2.3D || r > 4.0D && r < 5.0D && Math.floorMod((int) Math.round(turn / 15.0D), 2) == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : r < 7.0D ? WHITE : DARK);
                    this.fill(x, top - 2, z, x, top, z, r >= 6.9D ? DARK : WHITE);
                }
                if (r < 2.3D || r > 4.0D && r < 5.0D) {
                    this.set(x, top - 2, z, Blocks.SEA_LANTERN.defaultBlockState());
                }
                if (r < 7.0D) {
                    this.fill(x, f + 3, z, x, top - 3, z, r >= 6.0D ? TANK : WATER);
                }
            }
        }
        for (int k = -1; k <= 1; k++) {
            this.set(9, f + 1, CZ + k, facing(Bunker.CONSOLE.get(), Direction.EAST));
            this.set(-9, f + 1, CZ + k, facing(Bunker.CONSOLE.get(), Direction.WEST));
            this.set(k, f + 1, CZ - 9, facing(Bunker.CONSOLE.get(), Direction.NORTH));
        }
        for (int s = -1; s <= 1; s += 2) {
            this.set(7 * s, f + 1, CZ + 7, facing(Bunker.PUMP.get(), s > 0 ? Direction.SOUTH : Direction.EAST));
            this.set(7 * s, f + 1, CZ - 7, facing(Bunker.PUMP.get(), Direction.NORTH));
            // cables from its foot to the walls: over the floor, clear of the ways one walks
            for (int z = CZ + 10; z <= 6; z++) {
                this.lay(4 * s, f + 1, z, Direction.NORTH);
            }
            for (int x = 10; x <= 16; x++) {
                this.lay(x * s, f + 1, CZ, Direction.EAST);
                this.lay(x * s, f + 1, CZ - 5, Direction.EAST);
            }
            for (int z = CZ - 10; z >= -28; z--) {
                this.lay(5 * s, f + 1, z, Direction.NORTH);
            }
            this.set(12 * s, f + 1, 0, facing(Bunker.CART.get(), s > 0 ? Direction.WEST : Direction.EAST));
            this.set(11 * s, f + 1, -23, facing(Bunker.CART.get(), Direction.SOUTH));
            // windows nobody looks out of any more
            this.fill(19 * s, f + 3, 3, 19 * s, f + 4, 5, Blocks.TINTED_GLASS.defaultBlockState());
            this.fill(19 * s, f + 3, -26, 19 * s, f + 4, -24, Blocks.TINTED_GLASS.defaultBlockState());
        }
        this.marks.add(new Mark(BOSS, What.BOSS, 0));
    }

    // ------------------------------------------------------------------ its paint

    /** Paints what one sees of the mass: a dark foot, tiles, a band in the floor's colour, bricks over them. */
    private void skin() {
        BlockState[] old = this.cells.clone();
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                for (int y = Y0; y <= Y1; y++) {
                    if (old[index(x, y, z)] != MASS) {
                        continue;
                    }
                    int f = y >= F1 - 1 ? F1 : y >= F2 - 1 ? F2 : F3;
                    boolean over = on(x, y + 1, z) && thin(old[index(x, y + 1, z)]);
                    boolean under = on(x, y - 1, z) && thin(old[index(x, y - 1, z)]);
                    boolean stairs = z > 20 || z < -21;
                    BlockState paint;
                    if (over) {
                        double odd = this.hash(x, y, z, 111);
                        paint = stairs ? SMOOTH : f == F1 ? TILE : f == F2 ? odd < 0.16D ? SMOOTH : odd < 0.24D ? PALE : TILE : odd < 0.1D ? Blocks.ANDESITE.defaultBlockState() : SMOOTH;
                    } else if (under) {
                        paint = f == F1 ? WHITE : f == F2 ? PALE : GREY;
                    } else if (stairs || f == F3 && z < 8) {
                        paint = f == F3 && z < 8 && y == F3 + 1 ? DARK : f == F3 && z < 8 && (y == F3 + 3 || y == F3 + 9) ? GREY : BRICK;
                    } else {
                        int rel = y - f;
                        paint = rel == 1 ? GREY : rel == 2 ? TILE : rel == 3 ? f == F1 ? Blocks.LIME_TERRACOTTA.defaultBlockState() : f == F2 ? Blocks.YELLOW_TERRACOTTA.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState()
                                : f == F1 ? WHITE : BRICK;
                    }
                    this.cells[index(x, y, z)] = paint;
                }
            }
        }
    }

    private static boolean thin(BlockState state) {
        return state != null && (state.isAir() || !state.canOcclude());
    }

    /** More of it the deeper one goes, and along the corridors a trail. */
    private void blood() {
        for (int f : new int[]{F1, F2, F3}) {
            double much = f == F1 ? 0.03D : f == F2 ? 0.08D : 0.06D;
            for (int x = -18; x <= 18; x++) {
                for (int z = -29; z <= 20; z++) {
                    if (this.get(x, f + 1, z) != AIR || !solid(this.get(x, f, z)) || f == F3 && off(x, z) < 9.0D) {
                        continue;
                    }
                    double spot = this.noise(x, z, 5, 121 + f);
                    double trail = Math.abs(x) <= 2 && z > -20 ? Math.abs(x - 1.2D * Math.sin(z * 0.45D + f)) < 0.8D ? 0.30D : 0.0D : 0.0D;
                    if (this.hash(x, f, z, 122) < (spot > 0.72D ? much * 5.0D : much * 0.5D) + (f == F1 ? trail * 0.3D : trail)) {
                        this.set(x, f + 1, z, STAIN);
                    }
                }
            }
        }
    }

    private static boolean solid(BlockState state) {
        return state != null && state.canOcclude();
    }

    // ------------------------------------------------------------------ above the ground

    private BlockState concrete(int x, int y, int z) {
        double n = this.noise(x + z * 0.7D, y * 1.7D + z * 0.3D, 3.5D, 131);
        double odd = this.hash(x, y, z, 132);
        if (y <= 1 && odd < 0.45D) {
            return odd < 0.2D ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        }
        return n > 0.62D ? Blocks.ANDESITE.defaultBlockState() : odd < 0.08D ? BRICK : PALE;
    }

    private void house() {
        for (int x = -8; x <= 8; x++) {
            for (int z = 27; z <= 45; z++) {
                boolean body = Math.abs(x) <= 6 && z >= 28 && z <= 42;
                if (Math.abs(x) <= 6 && z <= 43) {
                    this.stands[(x - X0) * NZ + z - Z0] = true;
                }
                if (!body) {
                    continue;
                }
                for (int y = -1; y <= 7; y++) {
                    // thick walls that lean in, a roof with cut corners
                    int lean = y <= 1 ? 0 : y <= 4 ? 1 : y == 5 ? 1 : y == 6 ? 2 : 4;
                    boolean in = Math.abs(x) <= 6 - lean && z >= 28 + Math.max(0, lean - 1) && z <= 42 - lean;
                    boolean stairwell = z <= 33;
                    if (!in || stairwell && y < z - 33 - 2) {
                        continue;
                    }
                    boolean room = Math.abs(x) <= 3 && z >= 34 && z <= 40 && y >= 1 && y <= 4;
                    boolean shaft = Math.abs(x) <= 2 && z >= 28 && z <= 33 && y >= z - 33 && y <= Math.min(4, z - 33 + 5);
                    if (shaft) {
                        continue;                                                                     // (made in entry)
                    }
                    BlockState made = room ? AIR : y == 0 && Math.abs(x) <= 3 && z >= 34 && z <= 40 ? SMOOTH : this.concrete(x, y, z);
                    this.set(x, y, z, made);
                }
            }
        }
        // the way in
        this.fill(-1, 1, 41, 1, 3, 46, AIR);
        this.fill(-2, 4, 43, 2, 5, 46, AIR);
        this.fill(-2, 1, 41, -2, 3, 41, HAZARD);
        this.fill(2, 1, 41, 2, 3, 41, HAZARD);
        this.fill(-2, 4, 41, 2, 4, 41, HAZARD);
        for (int x = -1; x <= 1; x++) {
            this.fill(x, 0, 41, x, 0, 42, SMOOTH);
            this.set(x, 4, 42, sconce(Direction.SOUTH));
        }
        for (int s = -1; s <= 1; s += 2) {
            // slits, and a light in the room
            for (int z : new int[]{36, 38}) {
                this.set(4 * s, 3, z, AIR);
                this.set(5 * s, 3, z, BARS);
            }
            this.set(2 * s, 4, 37, lamp(true));
            this.set(2 * s, 4, 36, lamp(true));
            // what was thrown up in front of it
            this.fill(4 * s, 1, 44, 6 * s, 1, 44, Blocks.PACKED_MUD.defaultBlockState());
            this.set(5 * s, 2, 44, Blocks.MUD_BRICK_SLAB.defaultBlockState());
            this.fill(4 * s, 0, 44, 6 * s, 0, 44, Blocks.PACKED_MUD.defaultBlockState());
            this.set(3 * s, 0, 43, SMOOTH);
        }
        this.set(3, 1, 43, facing(Bunker.BARREL.get(), Direction.SOUTH));
        this.set(3, 1, 40, facing(Bunker.BARREL.get(), Direction.NORTH));
        this.set(3, 1, 39, facing(Bunker.BARREL.get(), Direction.WEST));
        this.set(-3, 1, 40, DESK);
        this.set(-3, 1, 39, DESK);
        this.set(-3, 2, 39, computer(Direction.EAST));
        this.set(-3, 2, 36, facing(Bunker.PANEL.get(), Direction.EAST));
        // the roof: moss, an aerial, a vent
        for (int x = -4; x <= 4; x++) {
            for (int z = 30; z <= 40; z++) {
                if (this.get(x, 7, z) == null && solid(this.get(x, 6, z)) && this.noise(x, z, 3, 141) > 0.56D) {
                    this.set(x, 7, z, Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
        }
        this.fill(2, 8, 33, 2, 11, 33, BARS);
        this.set(2, 12, 33, Blocks.LIGHTNING_ROD.defaultBlockState());
        this.set(-2, 8, 36, Blocks.STONE_BRICK_WALL.defaultBlockState());
        this.set(-2, 9, 36, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        for (int y = 7; y <= 7; y++) {
            this.set(2, y, 33, PALE);
            this.set(-2, y, 36, PALE);
        }
    }
}
