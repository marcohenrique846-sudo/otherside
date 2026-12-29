package com.marco.otherside.worldgen.base;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.100.0: the base of the Agent B-75, whole, from its seed, in place of his old camp. Its gate faces south (+z); y 0 is the floor,
 * one walks at y 1.
 * <pre>
 *   wall     eight-sided, 27 from the middle, fallen in places; a gate between two towers and a road of steel
 *   pad      a round field of steel plates, 35 across, where he is fought; barricades to hide behind, lamps let into its rim
 *   pylons   four, at the corners of the yard, one of them broken, its top lying in the sand
 *   yard     fuel tanks to the east, crates to the west, the ashes of whoever came before one by the gate
 *   hangar   north: open to the pad, 11 wide and 12 high; he kneels in it on a platform before the red column that charges him
 *   west     the workshop; east: the control room, and from it a stair down to
 *   lab      under the hangar: the reactor, four tanks (one burst), the two chests at its end
 * </pre>
 */
public final class AgentBasePlan {

    static final int X0 = -30;
    static final int X1 = 30;
    static final int Y0 = -10;
    static final int Y1 = 27;
    static final int Z0 = -30;
    static final int Z1 = 34;
    /** Where he kneels, looking south. */
    public static final BlockPos AGENT = new BlockPos(0, 2, -18);

    public enum What { CHEST, VAULT, AGENT }

    record Mark(BlockPos at, What what) {
    }

    private static final int NX = X1 - X0 + 1;
    private static final int NY = Y1 - Y0 + 1;
    private static final int NZ = Z1 - Z0 + 1;

    final List<Mark> marks = new ArrayList<>();
    private final BlockState[] cells = new BlockState[NX * NY * NZ];
    private final boolean[] stands = new boolean[NX * NZ];
    private final int salt;

    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    private static final BlockState PLATE = OtherSide.B75_PLATING.get().defaultBlockState();
    private static final BlockState TILE = OtherSide.B75_TILES.get().defaultBlockState();
    private static final BlockState HAZARD = OtherSide.B75_HAZARD.get().defaultBlockState();
    private static final BlockState LIGHT = OtherSide.B75_CIRCUIT.get().defaultBlockState();
    private static final BlockState PILLAR = OtherSide.B75_PILLAR.get().defaultBlockState();
    private static final BlockState SLATE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState SLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState GLASS = Blocks.TINTED_GLASS.defaultBlockState();
    private static final BlockState SLAB = Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState();

    AgentBasePlan(long seed) {
        this.salt = (int) (seed ^ seed >>> 32) & 0xFFFF;
        this.ground();
        this.wall();
        this.gate();
        this.pylon(-17, -13, 19, false);
        this.pylon(17, -13, 15, false);
        this.pylon(17, 16, 21, false);
        this.pylon(-17, 16, 9, true);
        this.yard();
        this.barricades();
        this.hangar();
        this.workshop();
        this.control();
        this.lab();
        this.dish(0, 17, -21);
        this.marks.add(new Mark(AGENT, What.AGENT));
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

    /** The rock under it. */
    BlockState rock(int x, int y, int z) {
        double odd = this.hash(x, y, z, 2);
        return y < -3 ? odd < 0.2D ? CRACKED : SLATE_TILE : odd < 0.2D ? Blocks.CUT_SANDSTONE.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState();
    }

    private void set(int x, int y, int z, BlockState state) {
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

    private double hash(int x, int y, int z, int more) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L ^ (this.salt + more) * 7919L;
        h = (h ^ h >>> 13) * 0x5DEECE66DL + 0xB;
        h ^= h >>> 17;
        h *= 0x2545F4914F6CDD1DL;
        return (h >>> 40 & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Smooth noise, 0..1: patches {@code size} blocks across. */
    private double noise(double x, double z, double size, int more) {
        x /= size;
        z /= size;
        int i = Mth.floor(x);
        int k = Mth.floor(z);
        double u = Mth.smoothstep(x - i);
        double w = Mth.smoothstep(z - k);
        return Mth.lerp(w, Mth.lerp(u, this.hash(i, 0, k, more), this.hash(i + 1, 0, k, more)), Mth.lerp(u, this.hash(i, 0, k + 1, more), this.hash(i + 1, 0, k + 1, more)));
    }

    private static BlockState stair(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState under(Block block, Direction facing) {
        return stair(block, facing).setValue(StairBlock.HALF, Half.TOP);
    }

    private static BlockState lying(BlockState pillar, Direction.Axis axis) {
        return pillar.setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** How far out, eight-sided. */
    private static double out(int x, int z) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 0.7071D);
    }

    /** The stuff of its walls: a dark foot, plates, worn places the higher the fewer. */
    private BlockState skin(int x, int y, int z) {
        if (y <= 1) {
            return SLATE;
        }
        double worn = this.hash(x, y, z, 5);
        return worn < 0.10D ? CRACKED : worn < 0.17D ? SLATE_TILE : PLATE;
    }

    // ------------------------------------------------------------------ outside

    private void ground() {
        for (int x = -28; x <= 28; x++) {
            for (int z = -28; z <= 28; z++) {
                if (out(x, z) > 27.6D) {
                    continue;
                }
                this.stands[(x - X0) * NZ + z - Z0] = true;
                this.set(x, 0, z, this.floor(x, z));
                for (int y = 1; y <= 17; y++) {
                    this.set(x, y, z, AIR);
                }
                // sand blown against the wall
                double heap = this.noise(x, z, 6.0D, 21) + (out(x, z) - 22.0D) * 0.06D;
                if (out(x, z) > 20.5D && heap > 0.78D && Math.abs(x) > 5) {
                    this.set(x, 1, z, SAND);
                    if (heap > 0.98D) {
                        this.set(x, 2, z, SAND);
                    }
                }
            }
        }
    }

    private BlockState floor(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        double a = Math.atan2(z, x);
        if (r > 17.6D) {
            double odd = this.noise(x, z, 4.0D, 8);
            return odd > 0.74D ? Blocks.GRAVEL.defaultBlockState() : odd > 0.58D ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : SAND;
        }
        if (r > 16.5D) {
            return HAZARD;
        }
        // lamps, one to each sixteenth, just within the rim
        double step = Math.PI / 8.0D;
        double off = Math.abs(a - Math.round(a / step) * step) * r;
        if (r > 14.4D && r <= 15.4D && off < 0.5D) {
            return LIGHT;
        }
        // his sign in the middle: a ring, and a bar across it
        if (r < 5.4D) {
            if (r > 4.3D || r < 1.2D) {
                return Blocks.RED_NETHER_BRICKS.defaultBlockState();
            }
            return Math.abs(x) <= 0 || Math.abs(z) <= 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : TILE;
        }
        if (r > 9.5D && r < 10.5D) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        double worn = this.noise(x, z, 3.0D, 31);
        if (worn > 0.80D) {
            return CRACKED;
        }
        return Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? SLATE : worn < 0.14D ? PLATE : TILE;
    }

    private void wall() {
        for (int x = -28; x <= 28; x++) {
            for (int z = -28; z <= 28; z++) {
                double o = out(x, z);
                if (o <= 25.4D || o > 27.6D || Math.abs(x) <= 9 && z > 0) {
                    continue;
                }
                double broken = this.noise(x, z, 7.0D, 40);
                int high = broken < 0.24D ? 1 + (int) (this.hash(x, 0, z, 41) * 2.4D) : broken < 0.36D ? 3 + (int) (this.hash(x, 0, z, 41) * 2.0D) : 6;
                boolean inner = o <= 26.5D;
                int along = Math.abs(x) > Math.abs(z) ? z : x;
                boolean rib = Math.floorMod(along, 7) == 0;
                if (!inner && !rib) {
                    high = Math.min(high, 2); // a foot outside; ribs stand out of the plates
                }
                for (int y = 1; y <= high; y++) {
                    this.set(x, y, z, rib ? y == 5 ? LIGHT : PILLAR : y == 5 && high == 6 ? SLATE : this.skin(x, y, z));
                }
                if (high == 6 && inner) {
                    this.set(x, 7, z, rib ? SLAB : BARS);
                }
            }
        }
    }

    private void gate() {
        // the road
        for (int z = 17; z <= Z1; z++) {
            for (int x = -4; x <= 4; x++) {
                boolean edge = Math.abs(x) == 4;
                if (z > 28 && this.hash(x, 0, z, 50) < (z - 28) * 0.11D) {
                    continue; // it goes to pieces in the sand
                }
                this.stands[(x - X0) * NZ + z - Z0] = true;
                this.set(x, 0, z, edge ? SLATE : Math.floorMod(z, 6) == 0 && Math.abs(x) == 2 ? LIGHT : this.hash(x, 0, z, 51) < 0.14D ? CRACKED : TILE);
                for (int y = 1; y <= 8; y++) {
                    this.set(x, y, z, AIR);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int x = 5; x <= 10; x++) {
                for (int z = 23; z <= 28; z++) {
                    this.stands[(s * x - X0) * NZ + z - Z0] = true;
                    boolean corner = (x == 5 || x == 10) && (z == 23 || z == 28);
                    boolean mid = x == 7 || x == 8 || z == 25 || z == 26;
                    for (int y = 1; y <= 11; y++) {
                        this.set(s * x, y, z, corner ? PILLAR : y == 2 || y == 3 ? HAZARD : mid && (y == 6 || y == 8) ? LIGHT : y == 10 ? SLATE : this.skin(x, y, z));
                    }
                    this.set(s * x, 12, z, corner ? LIGHT : x == 5 || x == 10 || z == 23 || z == 28 ? (x + z) % 2 == 0 ? SLATE : SLAB : SLATE);
                }
            }
            this.set(s * 7, 13, 25, LIGHT);
            this.set(s * 7, 14, 25, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP));
        }
        // the beam from one to the other, half of it hanging loose
        for (int x = -4; x <= 4; x++) {
            this.set(x, 9, 25, HAZARD);
            this.set(x, 9, 26, HAZARD);
            this.set(x, 10, 25, Math.abs(x) % 2 == 0 ? LIGHT : SLATE);
            this.set(x, 10, 26, Math.abs(x) % 2 == 0 ? LIGHT : SLATE);
            this.set(x, 11, 25, SLAB);
            this.set(x, 11, 26, SLAB);
        }
        for (int x : new int[]{-3, 3}) {
            this.set(x, 8, 25, CHAIN);
            this.set(x, 7, 25, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** A pylon: a splayed foot, a shaft with lights in it, arms to the pad with hooks on chains. */
    private void pylon(int cx, int cz, int high, boolean broken) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int far = Math.abs(dx) + Math.abs(dz);
                int top = far >= 4 ? 0 : Math.max(Math.abs(dx), Math.abs(dz)) == 2 ? 3 : high;
                for (int y = 1; y <= top; y++) {
                    boolean foot = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                    boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    if (broken && y > high - 3 && this.hash(cx + dx, y, cz + dz, 60) < (y - high + 3) * 0.3D) {
                        break;
                    }
                    this.set(cx + dx, y, cz + dz, foot ? y == 3 ? under(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.UP.getAxis() == Direction.Axis.Y && Math.abs(dx) == 2
                            ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM) : y == 2 ? HAZARD : SLATE
                            : corner ? PILLAR : y % 5 == 4 ? LIGHT : y % 5 == 0 ? SLATE : this.skin(cx + dx, y, cz + dz));
                }
            }
        }
        int in = cx > 0 ? -1 : 1;
        if (broken) {
            // its top lies in the sand beside it
            for (int i = 0; i < 9; i++) {
                for (int d = 0; d < 2; d++) {
                    for (int y = 1; y <= 2; y++) {
                        if (this.hash(i, y, d, 61) > 0.12D + i * 0.02D) {
                            this.set(cx + in * (4 + i), y, cz + 3 + d, i % 4 == 2 ? LIGHT : lying(PILLAR, Direction.Axis.X));
                        }
                    }
                }
            }
            return;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) < 4) {
                    this.set(cx + dx, high + 1, cz + dz, SLATE);
                    if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                        this.set(cx + dx, high + 2, cz + dz, dx == 0 && dz == 0 ? PILLAR : LIGHT);
                    }
                }
            }
        }
        this.set(cx, high + 3, cz, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP));
        for (int i = 2; i <= 6; i++) {
            this.set(cx + in * i, high - 1, cz, lying(PILLAR, Direction.Axis.X));
            if (i < 5) {
                this.set(cx + in * i, high - 2, cz, i == 2 ? PLATE : under(Blocks.POLISHED_DEEPSLATE_STAIRS, in > 0 ? Direction.WEST : Direction.EAST));
            }
        }
        for (int y = high - 2; y >= high - 5; y--) {
            this.set(cx + in * 6, y, cz, CHAIN);
        }
        this.set(cx + in * 6, high - 6, cz, LIGHT);
    }

    private void yard() {
        // the fuel tanks, lying side by side
        for (int k = 0; k < 2; k++) {
            int cz = -3 + k * 7;
            for (int x = 18; x <= 23; x++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        if (Math.abs(dz) + Math.abs(dy) > 3) {
                            continue;
                        }
                        boolean band = x == 19 || x == 22;
                        this.set(x, 4 + dy, cz + dz, band ? HAZARD : this.hash(x, dy, cz + dz, 70) < 0.25D ? Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState() : Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState());
                    }
                }
                if (x == 19 || x == 22) {
                    this.set(x, 1, cz - 1, SLATE);
                    this.set(x, 1, cz + 1, SLATE);
                }
            }
            this.set(17, 4, cz, LIGHT);
            this.set(17, 3, cz, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Direction.WEST));
        }
        // the crates
        int[][] crates = {{-21, -5, 3}, {-23, -2, 2}, {-20, 0, 2}, {-23, 3, 3}, {-19, 5, 2}};
        for (int[] c : crates) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    int high = c[2] - (x + z == 2 ? 1 : 0);
                    for (int y = 1; y <= high; y++) {
                        this.set(c[0] + x, y, c[1] + z, (c[0] + y) % 3 == 0 ? HAZARD : y % 2 == 0 ? Blocks.BARREL.defaultBlockState() : SLATE);
                    }
                }
            }
        }
        this.chest(-20, 1, 3, Direction.EAST, What.CHEST);
        // those who came before one
        this.set(12, 1, 20, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        this.set(12, 0, 20, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        this.set(12, 1, 22, lying(Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(), Direction.Axis.X));
        this.set(13, 1, 22, lying(Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(), Direction.Axis.X));
        this.set(10, 1, 20, lying(Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(), Direction.Axis.Z));
        this.set(14, 1, 21, Blocks.SKELETON_SKULL.defaultBlockState());
    }

    /** What one hides behind: low walls of steel, some knocked about. */
    private void barricades() {
        int[][] at = {{-10, -3, 0}, {10, -3, 0}, {-8, 8, 1}, {8, 8, 1}, {0, 12, 1}, {-13, 4, 0}, {13, 4, 0}};
        for (int[] b : at) {
            for (int i = -2; i <= 2; i++) {
                int x = b[0] + (b[2] == 1 ? i : 0);
                int z = b[1] + (b[2] == 0 ? i : 0);
                if (Math.abs(i) == 2 && this.hash(x, 1, z, 80) < 0.35D) {
                    continue;
                }
                this.set(x, 1, z, HAZARD);
                this.set(x, 2, z, Math.abs(i) == 2 ? SLAB : PLATE);
                if (i == 0) {
                    this.set(x, 2, z, LIGHT);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the hangar and what is round and under it

    private void hangar() {
        for (int x = -14; x <= 14; x++) {
            boolean tall = Math.abs(x) <= 7;
            for (int z = -26; z <= -13; z++) {
                this.stands[(x - X0) * NZ + z - Z0] = true;
                int high = tall ? 15 : 8;
                for (int y = 0; y <= high; y++) {
                    this.set(x, y, z, y == 0 ? SLATE : this.skin(x, y, z));
                }
                boolean rim = z == -26 || z == -13 || Math.abs(x) == (tall ? 7 : 14);
                this.set(x, high + 1, z, rim ? SLATE : AIR);
                if (rim && Math.floorMod(x + z, 3) == 0) {
                    this.set(x, high + 2, z, SLAB);
                }
            }
        }
        // its back: ribs, a dark band where the roofs of the rooms end, slits with light in them
        for (int x = -12; x <= 12; x += 4) {
            boolean tall = Math.abs(x) <= 7;
            for (int y = 1; y <= (tall ? 14 : 7); y++) {
                this.set(x, y, -27, y == 5 ? LIGHT : PILLAR);
            }
            this.set(x, tall ? 15 : 8, -27, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.SOUTH));
        }
        for (int x = -7; x <= 7; x++) {
            this.set(x, 9, -26, SLATE);
            if (Math.floorMod(x, 4) == 2) {
                this.set(x, 11, -26, LIGHT);
                this.set(x, 12, -26, LIGHT);
            }
        }
        // ribs outside, and bands of light under the eaves
        for (int z = -25; z <= -14; z += 4) {
            for (int y = 1; y <= 7; y++) {
                this.set(-15, y, z, PILLAR);
                this.set(15, y, z, PILLAR);
            }
            this.set(-15, 8, z, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.EAST));
            this.set(15, 8, z, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.WEST));
        }
        for (int z = -25; z <= -14; z++) {
            this.set(-7, 12, z, z % 3 == 0 ? LIGHT : SLATE);
            this.set(7, 12, z, z % 3 == 0 ? LIGHT : SLATE);
        }
        // the hall
        for (int x = -5; x <= 5; x++) {
            for (int z = -24; z <= -13; z++) {
                int top = Math.abs(x) == 5 ? 10 : Math.abs(x) == 4 ? 11 : 12;
                for (int y = 1; y <= top; y++) {
                    this.set(x, y, z, AIR);
                }
                this.set(x, 0, z, Math.abs(x) == 5 ? SLATE : Math.floorMod(z, 4) == 0 ? SLATE : TILE);
            }
        }
        // its mouth: pillars that stand out, hazard plates, lights over it
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 1; y <= 13; y++) {
                this.set(s * 6, y, -12, PILLAR);
                this.set(s * 6, y, -13, y <= 3 ? HAZARD : y % 4 == 0 ? LIGHT : PLATE);
                this.set(s * 7, y, -13, y <= 3 ? HAZARD : this.skin(s * 7, y, -13));
            }
            this.set(s * 6, 14, -12, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        }
        for (int x = -5; x <= 5; x++) {
            this.set(x, 13, -13, HAZARD);
            this.set(x, 14, -13, Math.abs(x) % 2 == 1 ? LIGHT : SLATE);
            this.set(x, 13, -12, under(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        }
        // ribs within, and what holds him: arms from both walls, chains from the roof
        for (int z : new int[]{-23, -18, -14}) {
            for (int s = -1; s <= 1; s += 2) {
                for (int y = 1; y <= 10; y++) {
                    this.set(s * 5, y, z, y == 7 ? LIGHT : PILLAR);
                }
                this.set(s * 4, 11, z, under(Blocks.POLISHED_DEEPSLATE_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.set(s * 4, 5, -18, lying(PILLAR, Direction.Axis.X));
            this.set(s * 3, 5, -18, LIGHT);
            for (int y = 12; y >= 8; y--) {
                this.set(s * 2, y, -17, CHAIN);
                this.set(s * 3, y, -21, CHAIN);
            }
            this.set(s * 2, 7, -17, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        // more light over him, from the roof and high on the walls
        for (int z = -22; z <= -14; z += 4) {
            for (int x = -2; x <= 2; x += 2) {
                this.set(x, 13, z, LIGHT);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int z : new int[]{-21, -16}) {
                this.set(s * 6, 8, z, LIGHT);
                this.set(s * 6, 9, z, SLATE);
            }
        }
        // the column that charges him
        for (int y = 1; y <= 12; y++) {
            this.set(0, y, -24, LIGHT);
            for (int s = -1; s <= 1; s += 2) {
                this.set(s, y, -24, y % 4 == 0 ? LIGHT : PILLAR);
                this.set(s * 3, y, -24, y % 3 == 0 ? HAZARD : PLATE);
                this.set(s * 2, y, -24, y % 4 == 2 ? BARS : SLATE);
            }
        }
        this.fill(-1, 1, -23, 1, 1, -23, SLATE);
        this.fill(-1, 2, -23, 1, 2, -23, (x, y, z) -> stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        // the platform he kneels on
        for (int x = -3; x <= 3; x++) {
            for (int z = -21; z <= -15; z++) {
                boolean edge = Math.abs(x) == 3 || z == -21 || z == -15;
                boolean corner = Math.abs(x) == 3 && (z == -21 || z == -15);
                this.set(x, 1, z, corner ? LIGHT : edge ? HAZARD : x == 0 || z == -18 ? SLATE : TILE);
            }
            this.set(x, 1, -14, Math.abs(x) == 3 ? AIR : stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        }
        // the roof: its vents smoke
        for (int s = -1; s <= 1; s += 2) {
            for (int z : new int[]{-23, -17}) {
                this.set(s * 11, 9, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    this.set(s * 11 + d.getStepX(), 9, z + d.getStepZ(), Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, d));
                }
            }
            this.set(s * 13, 10, -25, PILLAR);
            for (int y = 10; y <= 13; y++) {
                this.set(s * 13, y, -25, y == 13 ? Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP) : PILLAR);
            }
        }
    }

    /** A room beside the hall, with a door to it and one to the yard. */
    private void room(int s) {
        for (int x = 8; x <= 13; x++) {
            for (int z = -24; z <= -15; z++) {
                this.set(s * x, 0, z, (x + z) % 5 == 0 ? SLATE : TILE);
                for (int y = 1; y <= 5; y++) {
                    this.set(s * x, y, z, AIR);
                }
                this.set(s * x, 6, z, x == 10 && Math.floorMod(z, 4) == 1 ? LIGHT : SLATE);
            }
        }
        for (int z = -20; z <= -19; z++) {
            for (int x = 6; x <= 7; x++) {
                for (int y = 1; y <= 3; y++) {
                    this.set(s * x, y, z, AIR);
                }
                this.set(s * x, 0, z, SLATE);
                this.set(s * x, 4, z, LIGHT);
            }
        }
        for (int x = 9; x <= 10; x++) {
            for (int y = 1; y <= 3; y++) {
                this.set(s * x, y, -14, AIR);
                this.set(s * x, y, -13, AIR);
            }
            this.set(s * x, 4, -13, LIGHT);
            this.set(s * x, 5, -12, under(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
        }
        for (int y = 1; y <= 4; y++) {
            this.set(s * 8, y, -12, y == 4 ? SLAB.setValue(SlabBlock.TYPE, SlabType.TOP) : PILLAR);
            this.set(s * 11, y, -12, y == 4 ? SLAB.setValue(SlabBlock.TYPE, SlabType.TOP) : PILLAR);
        }
        // a window beside the door, one block wide and two high, and two in the long wall
        for (int y = 2; y <= 3; y++) {
            this.set(s * 13, y, -13, GLASS);
            this.set(s * 13, y, -14, GLASS);
            this.set(s * 14, y, -19, GLASS);
            this.set(s * 14, y, -23, GLASS);
        }
    }

    private void chest(int x, int y, int z, Direction facing, What what) {
        this.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        this.set(x, y + 1, z, AIR);
        this.marks.add(new Mark(new BlockPos(x, y, z), what));
    }

    private void workshop() {
        this.room(-1);
        this.chest(-13, 1, -21, Direction.EAST, What.CHEST);
        this.set(-13, 1, -24, PLATE);
        this.set(-12, 1, -24, HAZARD);
        this.set(-13, 2, -24, HAZARD);
        this.set(-11, 1, -24, Blocks.ANVIL.defaultBlockState());
        this.set(-10, 1, -24, Blocks.SMITHING_TABLE.defaultBlockState());
        this.set(-9, 1, -24, Blocks.BLAST_FURNACE.defaultBlockState());
        this.set(-9, 2, -24, HAZARD);
        this.set(-13, 1, -17, Blocks.BARREL.defaultBlockState());
        this.set(-13, 1, -16, Blocks.BARREL.defaultBlockState());
        this.set(-13, 2, -16, Blocks.BARREL.defaultBlockState());
        // an arm of steel left half made on the bench
        this.set(-10, 1, -21, SLATE);
        this.set(-10, 1, -20, SLATE);
        this.set(-10, 1, -19, SLATE);
        this.set(-10, 2, -21, lying(PILLAR, Direction.Axis.Z));
        this.set(-10, 2, -20, lying(PILLAR, Direction.Axis.Z));
        this.set(-10, 2, -19, LIGHT);
        for (int y = 5; y >= 4; y--) {
            this.set(-10, y, -20, CHAIN);
        }
    }

    private void control() {
        this.room(1);
        // screens along the wall, a desk before them
        for (int x = 8; x <= 10; x++) {
            this.set(x, 1, -24, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
            for (int y = 2; y <= 4; y++) {
                this.set(x, y, -25, x == 9 || y == 3 ? LIGHT : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        this.chest(8, 1, -16, Direction.EAST, What.CHEST);
        this.set(13, 1, -15, HAZARD);
        this.set(12, 1, -15, Blocks.BARREL.defaultBlockState());
    }

    private void lab() {
        // its shell, all of slate and plates
        this.fill(-10, -9, -25, 14, -1, -13, (x, y, z) -> y < -7 ? SLATE : this.skin(x, y + 12, z));
        for (int x = -9; x <= 9; x++) {
            for (int z = -24; z <= -14; z++) {
                this.set(x, -8, z, Math.floorMod(x, 5) == 0 || Math.floorMod(z, 5) == 0 ? SLATE : TILE);
                for (int y = -7; y <= -2; y++) {
                    this.set(x, y, z, AIR);
                }
                this.set(x, -1, z, (Math.floorMod(x, 6) == 3 || x == 0) && Math.floorMod(z, 4) == 2 ? LIGHT : SLATE);
            }
        }
        // the stair, from the control room
        for (int k = 0; k <= 6; k++) {
            for (int x = 12; x <= 13; x++) {
                int z = -24 + k;
                for (int y = -k; y <= 0; y++) {
                    this.set(x, y, z, AIR);
                }
                this.set(x, -1 - k, z, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH));
            }
            if (k % 2 == 1) {
                this.set(14, 1 - k, -24 + k, LIGHT);
                this.set(11, -k, -24 + k, k > 1 ? LIGHT : SLATE);
            }
            if (k > 0) {
                this.set(11, 1, -24 + k, BARS);
            }
        }
        this.fill(12, -7, -17, 13, -4, -15, AIR);
        this.fill(12, -8, -17, 13, -8, -15, TILE);
        this.fill(10, -7, -17, 11, -5, -16, AIR);
        this.fill(10, -8, -17, 11, -8, -16, HAZARD);
        this.set(13, -5, -15, LIGHT);
        // the reactor, from floor to roof
        for (int y = -7; y <= -2; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = dx != 0 && dz != 0;
                    this.set(dx, y, -19 + dz, dx == 0 && dz == 0 ? LIGHT : corner ? PILLAR : y == -7 || y == -2 ? HAZARD : BARS);
                }
            }
        }
        // the tanks: something with two eyes hangs in each; one has burst
        int[][] tanks = {{-6, -22}, {6, -22}, {-6, -16}, {6, -16}};
        int burst = Math.floorMod(this.salt, 4);
        for (int i = 0; i < 4; i++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = dx != 0 && dz != 0;
                    boolean middle = dx == 0 && dz == 0;
                    for (int y = -7; y <= -2; y++) {
                        BlockState s = y == -7 || y == -2 ? middle ? LIGHT : HAZARD : corner ? PILLAR : middle ? i == burst ? AIR : y == -4 ? Blocks.WITHER_SKELETON_SKULL.defaultBlockState() : Blocks.WATER.defaultBlockState() : GLASS;
                        if (i == burst && s == GLASS && this.hash(dx, y, dz, 90) < 0.6D) {
                            s = AIR;
                        }
                        this.set(tanks[i][0] + dx, y, tanks[i][1] + dz, s);
                    }
                }
            }
        }
        this.chest(-2, -7, -24, Direction.SOUTH, What.VAULT);
        this.chest(2, -7, -24, Direction.SOUTH, What.VAULT);
        this.set(0, -7, -24, HAZARD);
        this.set(0, -6, -24, LIGHT);
        for (int x : new int[]{-9, 9}) {
            for (int z = -20; z <= -18; z++) {
                this.set(x, -7, z, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, x > 0 ? Direction.EAST : Direction.WEST));
                this.set(x > 0 ? 10 : -10, -5, z, LIGHT);
            }
        }
        for (int x = -8; x <= 8; x += 4) {
            this.set(x, -4, -25, LIGHT);
            this.set(x, -4, -13, LIGHT);
        }
    }

    /** The dish on the hangar's roof, looking up to the south. */
    private void dish(int cx, int y, int cz) {
        this.fill(cx - 1, y - 1, cz - 1, cx + 1, y - 1, cz + 1, SLATE);
        for (int i = 0; i < 3; i++) {
            this.set(cx, y + i, cz, PILLAR);
        }
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -5; dy <= 5; dy++) {
                double r = Math.sqrt(dx * dx + dy * dy);
                if (r > 5.3D) {
                    continue;
                }
                int bowl = (int) Math.round(r * r / 11.0D + dy * -0.35D);
                BlockState s = r > 4.4D ? SLATE : this.hash(dx, dy, 0, 95) < 0.12D ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                this.set(cx + dx, y + 5 + dy, cz + 1 + bowl, s);
            }
        }
        for (int i = 1; i <= 4; i++) {
            this.set(cx, y + 5, cz + 1 + i, i == 4 ? LIGHT : lying(PILLAR, Direction.Axis.Z));
        }
    }
}
