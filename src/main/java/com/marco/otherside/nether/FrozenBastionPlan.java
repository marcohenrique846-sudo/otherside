package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.96.0: the Frozen Bastion as it is drawn, whole, from its seed. Its gate faces south (+z); y 0 is the floor, one walks at y 1.
 * <pre>
 *   ramparts   47 x 47, walk on top at y 10, a tower at each corner (19, 21, 25 and 27 high; the 25 one broken)
 *   gatehouse  in the south wall, with a room over the way through, and a broken bridge before it
 *   keep       15 x 19 against the north: the hall of the throne, over it the vault with the treasure, over that a crown of ice
 *   four houses against the east and west walls: barracks, armoury, the dragon's den (open to the sky) and library
 * </pre>
 * All is rectangles and circles: a dark, dirty foot, frozen bricks above, ice and snow on top; posts stand out of the walls and
 * the panels between them lie back. Great spikes of ice have grown through the ramparts.
 */
final class FrozenBastionPlan {

    static final int X0 = -30;
    static final int X1 = 30;
    static final int Y0 = -4;
    static final int Y1 = 46;
    static final int Z0 = -30;
    static final int Z1 = 42;

    enum What { CHEST, TREASURE, SPAWN_STRAY, SPAWN_ICE, ICE_MONSTER, STRAY, DRAGON }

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
    private final BlockState bricks = OtherSide.FROZEN_BRICKS.get().defaultBlockState();
    private final BlockState raw = OtherSide.FROZEN_NETHERRACK.get().defaultBlockState();
    private final BlockState glow = OtherSide.GLOWING_ICE.get().defaultBlockState();
    private static final BlockState POLISHED = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState PACKED = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState BLUE = Blocks.BLUE_ICE.defaultBlockState();
    private static final BlockState SNOW = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState LIGHT = Blocks.SOUL_LANTERN.defaultBlockState();

    FrozenBastionPlan(long seed) {
        this.salt = (int) (seed ^ seed >>> 32) & 0xFFFF;
        this.cave();
        this.ground();
        this.ramparts();
        this.gatehouse();
        this.tower(19, 19, 19, false, true);
        this.tower(-19, 19, 21, false, false);
        this.tower(-19, -19, 27, false, true);
        this.tower(19, -19, 25, true, false);
        this.keep();
        this.house(1, -12, -2, 7);
        this.house(1, 1, 11, 9);
        this.house(-1, -12, -2, 9);
        this.house(-1, 1, 11, 7);
        this.barracks();
        this.armoury();
        this.den();
        this.library();
        this.court();
        this.bridge();
        this.pierced();
        this.snowed();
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

    private void set(int x, int y, int z, BlockState state) {
        if (on(x, y, z)) {
            this.cells[index(x, y, z)] = state;
        }
    }

    private void set(int x, int y, int z, Block block) {
        this.set(x, y, z, block.defaultBlockState());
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
        this.marks.add(new Mark(new BlockPos(x, y, z), what));
    }

    private double noise(double x, double y, double z, double size, int more) {
        return FrozenSpires.noise(x, y, z, size, this.salt + more);
    }

    private double hash(int x, int y, int z, int more) {
        return FrozenSpires.hash(x, y, z, this.salt + more);
    }

    // ------------------------------------------------------------------ stuffs

    /** The walls: dark below, frozen bricks in the middle, ice on top, the bands running into one another; one odd block here and there. */
    BlockState rock(int x, int y, int z) {
        double t = y / 15.0D + (this.noise(x, y, z, 4.0D, 1) - 0.5D) * 0.42D;
        double odd = this.hash(x, y, z, 2);
        if (t < 0.13D) {
            return (odd < 0.12D ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : odd < 0.18D ? Blocks.BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
        }
        if (t < 0.4D) {
            return odd < 0.1D ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : odd < 0.18D ? this.raw : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        }
        if (t < 0.95D) {
            return odd < 0.1D ? this.raw : this.bricks;
        }
        return odd < 0.12D ? BLUE : odd < 0.3D ? this.bricks : PACKED;
    }

    /** The posts of the walls. */
    private BlockState post(int x, int y, int z) {
        return y + this.hash(x, y, z, 3) * 2.0D < 8.0D ? POLISHED : y < 15 ? TILES : BLUE;
    }

    private BlockState paving(int x, int y, int z) {
        double n = this.noise(x, 0, z, 5.0D, 4);
        double odd = this.hash(x, 0, z, 5);
        if (n > 0.66D) {
            return odd < 0.3D ? PACKED : SNOW;
        }
        return odd < 0.1D ? this.raw : odd < 0.2D ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : n < 0.42D ? TILES : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    }

    private BlockState ice(int x, int y, int z) {
        double n = this.noise(x, y * 0.5D, z, 3.0D, 6);
        return n > 0.6D ? BLUE : PACKED;
    }

    private static BlockState stair(Block block, Direction up) {
        return block.defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static BlockState upside(BlockState stair) {
        return stair.setValue(StairBlock.HALF, Half.TOP);
    }

    private void lantern(int x, int y, int z, int chain) {
        for (int i = 1; i <= chain; i++) {
            this.set(x, y + i, z, Blocks.CHAIN);
        }
        this.set(x, y, z, LIGHT.setValue(LanternBlock.HANGING, true));
    }

    private void chest(int x, int y, int z, Direction to, What what) {
        this.set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, to));
        this.mark(x, y, z, what);
    }

    /** A spike of ice standing at (x, y, z). */
    private void spike(double x, int y, double z, double radius, int height, double leanX, double leanZ, boolean bright, int keepOut) {
        for (int up = 0; up <= height; up++) {
            double t = up / (double) height;
            double r = radius * Math.pow(1.0D - t, 0.85D);
            double cx = x + leanX * up;
            double cz = z + leanZ * up;
            for (int i = Mth.floor(cx - r); i <= Mth.ceil(cx + r); i++) {
                for (int k = Mth.floor(cz - r); k <= Mth.ceil(cz + r); k++) {
                    double d = Math.max(Math.abs(i - cx), Math.max(Math.abs(k - cz), (Math.abs(i - cx) + Math.abs(k - cz)) * 0.74D));
                    if (d <= r && Math.max(Math.abs(i), Math.abs(k)) >= keepOut) {
                        this.set(i, y + up, k, bright && d < Math.max(0.6D, r * 0.35D) && up % 5 < 3 ? this.glow : this.ice(i, y + up, k));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ what it stands in

    /** The room it needs, with rough edges, so that it does not look cut out of the rock. */
    private void cave() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                double out = Math.max(Math.abs(x), z > 24 ? Math.max(24, Math.abs(x) + 14) : Math.abs(z)) - 24.0D;
                double high = 38.0D - Math.sqrt(x * x + (z + 6) * (z + 6)) * 0.62D + (this.noise(x, 0, z, 7.0D, 7) - 0.5D) * 9.0D - Math.max(0.0D, out) * 3.0D;
                double tower = Math.hypot(Math.abs(x) - 19, Math.abs(z) - 19);
                if (tower < 8.5D) {
                    high = Math.max(high, 36.0D - Math.max(0.0D, tower - 6.5D) * 4.0D); // (room on the decks of the towers)
                } else if (out > 5.0D * this.noise(x, 9, z, 6.0D, 8) + 2.0D) {
                    continue;
                }
                for (int y = 1; y <= Math.min(Y1, high); y++) {
                    this.set(x, y, z, AIR);
                }
            }
        }
    }

    private void ground() {
        for (int x = -23; x <= 23; x++) {
            for (int z = -23; z <= 23; z++) {
                this.fill(x, Y0, z, x, -1, z, this::rock);
                this.set(x, 0, z, this.paving(x, 0, z));
                int m = Math.max(Math.abs(x), Math.abs(z));
                this.stands[(x - X0) * NZ + z - Z0] = m >= 19 || Math.floorMod(x + 2, 9) < 4 && Math.floorMod(z + 2, 9) < 4;
            }
        }
    }

    // ------------------------------------------------------------------ the walls round it

    private void ramparts() {
        for (int side = 0; side < 4; side++) {
            for (int a = -23; a <= 23; a++) {
                int step = Math.floorMod(a, 6);
                for (int m = 20; m <= 24; m++) {
                    for (int y = Y0; y <= 13; y++) {
                        BlockState state = null;
                        if (m <= 22 && y <= 10) {
                            state = y == 10 ? (m == 21 ? TILES : POLISHED) : this.rock(a, y, side * 100 + m);
                        } else if (m == 23 && y <= 11 && (step == 0 || y <= 1 || y >= 10)) {
                            state = step == 0 ? this.post(a, y, m) : y >= 10 ? upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, inward(side))) : this.rock(a, y, side * 100 + m);
                            if (y == 11) {
                                state = this.rock(a, 15, m);
                            }
                        } else if (m == 24 && step == 0 && y <= 3) {
                            state = y == 3 ? stair(Blocks.POLISHED_DEEPSLATE_STAIRS, inward(side)) : POLISHED; // (buttresses)
                        } else if (m == 23 && y > 11 && Math.floorMod(a, 4) < 2 && this.hash(a, side, 0, 9) > 0.16D) {
                            state = y == 13 ? this.slab(a, side) : this.rock(a, 16, side * 100 + m);
                        }
                        if (state != null) {
                            this.wall(side, a, y, m, state);
                        }
                    }
                }
                // a light in every other panel, set back in the wall
                if (Math.floorMod(a, 12) == 3) {
                    this.wall(side, a, 5, 22, AIR);
                    this.wall(side, a, 6, 22, AIR);
                    this.wall(side, a, 4, 22, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, inward(side)));
                    this.wall(side, a, 5, 21, this.glow);
                    this.wall(side, a, 6, 21, this.glow);
                } else if (Math.floorMod(a, 12) == 9) {
                    this.wall(side, a, 5, 22, BARS);
                    this.wall(side, a, 6, 22, BARS);
                    this.wall(side, a, 5, 21, Blocks.BLACKSTONE.defaultBlockState());
                    this.wall(side, a, 6, 21, Blocks.BLACKSTONE.defaultBlockState());
                }
            }
        }
    }

    private BlockState slab(int a, int side) {
        return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    /** Sides: 0 south, 1 east, 2 north, 3 west; {@code a} along it, {@code m} outwards. */
    private void wall(int side, int a, int y, int m, BlockState state) {
        switch (side) {
            case 0 -> this.set(a, y, m, state);
            case 1 -> this.set(m, y, a, state);
            case 2 -> this.set(a, y, -m, state);
            default -> this.set(-m, y, a, state);
        }
    }

    private static Direction inward(int side) {
        return switch (side) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.SOUTH;
            default -> Direction.EAST;
        };
    }

    /** A round tower at a corner, {@code high} blocks to its top deck; a broken one is torn open above. */
    private void tower(int cx, int cz, int high, boolean broken, boolean spire) {
        int sx = Integer.signum(cx);
        int sz = Integer.signum(cz);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                double d = Math.sqrt(dx * dx + dz * dz);
                double angle = Math.atan2(dz, dx);
                boolean rib = Math.abs(Math.sin(angle * 4.0D)) < 0.3D;
                double torn = broken ? 13.0D + (dx * -sx + dz * -sz) * -0.9D + this.noise(x, 0, z, 2.5D, 11) * 5.0D : 99.0D;
                for (int y = Y0; y <= high + 2; y++) {
                    if (y > torn) {
                        if (d <= 5.4D && y > 10) {
                            this.set(x, y, z, AIR);
                        }
                        continue;
                    }
                    BlockState state = null;
                    if (d <= 4.3D) {
                        state = y <= 0 ? this.rock(x, y, z) : (y == 10 || y > 10 && y < high && (y - 10) % 6 == 0 || y == high) ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : y > high ? null : AIR;
                        if (y == 0 || y == high) {
                            state = this.paving(x, y, z);
                        }
                    } else if (d <= 5.4D) {
                        state = y > high ? null : (y == 5 || y == 11 || y == high - 5) && y > 0 ? TILES : this.rock(x, y - (high - 19) / 2, z);
                    } else if (d <= 6.3D) {
                        if (y <= 1 || y == high - 1) {
                            state = y <= 1 ? this.rock(x, y, z) : POLISHED;
                        } else if (rib && y < high) {
                            state = this.post(x, y, z);
                        } else if (y == high || y == high + 1 && Math.floorMod((int) Math.floor((angle + 7.0D) * 3.2D), 2) == 0) {
                            state = this.rock(x, 16, z);
                        }
                    }
                    if (state != null) {
                        this.set(x, y, z, state);
                    }
                }
                if (d <= 6.3D) {
                    this.stands[(x - X0) * NZ + z - Z0] = true;
                }
            }
        }
        // windows, narrow, turning round it as they go up
        for (int y = 4, i = 0; y < high - 2; y += 6, i++) {
            for (int q = 0; q < 4; q++) {
                int dx = q == 0 ? 5 : q == 1 ? -5 : 0;
                int dz = q == 2 ? 5 : q == 3 ? -5 : 0;
                if ((q + i) % 2 == 0 && !(dz * sz > 0) && this.get(cx + dx, y, cz + dz) != null && !this.get(cx + dx, y, cz + dz).isAir() && Math.max(Math.abs(cx + dx), Math.abs(cz + dz)) > 22 | y > 13) {
                    this.set(cx + dx, y, cz + dz, BARS);
                    this.set(cx + dx, y + 1, cz + dz, BARS);
                    this.set(cx + dx + Integer.signum(dx), y, cz + dz + Integer.signum(dz), AIR);
                    this.set(cx + dx + Integer.signum(dx), y + 1, cz + dz + Integer.signum(dz), AIR);
                }
            }
        }
        // ways in: from the court, and from the walks on both walls
        for (int y = 1; y <= 3; y++) {
            this.fill(cx - sx * 4, y, cz, cx - sx * 7, y, cz, AIR);
            this.fill(cx + sx * 2, y + 10, cz - sz * 3, cx + sx * 2, y + 10, cz - sz * 7, AIR);
            this.fill(cx - sx * 3, y + 10, cz + sz * 2, cx - sx * 7, y + 10, cz + sz * 2, AIR);
        }
        // the ladder, up to the deck
        int top = broken ? 10 : high;
        for (int y = 1; y <= top; y++) {
            this.set(cx, y, cz + sz * 5, this.rock(cx, y, cz + sz * 5));
            this.set(cx, y, cz + sz * 4, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, sz > 0 ? Direction.NORTH : Direction.SOUTH));
        }
        this.lantern(cx, 7, cz, 2);
        if (!broken) {
            this.lantern(cx, high - 3, cz, 2);
            if (spire) {
                // a roof of ice on four posts
                for (int q = 0; q < 4; q++) {
                    int px = cx + (q % 2 == 0 ? 3 : -3);
                    int pz = cz + (q / 2 == 0 ? 3 : -3);
                    this.fill(px, high + 1, pz, px, high + 4, pz, POLISHED);
                }
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d <= 5.4D) {
                            this.set(cx + dx, high + 5, cz + dz, d > 4.3D ? TILES : this.ice(cx + dx, high + 5, cz + dz));
                        }
                    }
                }
                this.spike(cx, high + 6, cz, 4.6D, Math.min(13, Y1 - high - 6), 0.0D, 0.0D, true, 0);
                this.lantern(cx, high + 4, cz, 0);
            } else {
                this.brazier(cx - sx * 2, high + 1, cz - sz * 2);
            }
        }
        this.mark(cx - sx, 11, cz - sz, What.STRAY);
    }

    private void brazier(int x, int y, int z) {
        this.set(x, y, z, Blocks.POLISHED_BLACKSTONE_WALL);
        this.set(x, y + 1, z, Blocks.SOUL_CAMPFIRE);
    }

    private void gatehouse() {
        for (int x = -8; x <= 8; x++) {
            for (int z = 17; z <= 26; z++) {
                boolean edge = x == -8 || x == 8 || z == 17 || z == 26;
                boolean skin = Math.abs(x) == 7 || z == 18 || z == 25;
                boolean postX = Math.abs(x) == 8 && (z == 17 || z == 21 || z == 26) || (z == 17 || z == 26) && (Math.abs(x) == 8 || Math.abs(x) == 4);
                this.stands[(x - X0) * NZ + z - Z0] = true;
                for (int y = Y0; y <= 19; y++) {
                    BlockState state = null;
                    if (edge) {
                        if (y <= 1 || y == 16) {
                            state = y == 16 ? POLISHED : this.rock(x, y, z);
                        } else if (postX && y < 16) {
                            state = this.post(x, y, z);
                        } else if (y == 17 || y == 18 && Math.floorMod(x + z, 3) != 0) {
                            state = this.rock(x, 16, z);
                        }
                    } else if (y <= 0) {
                        state = this.paving(x, y, z);
                    } else if (skin) {
                        state = y <= 16 ? (y == 9 ? TILES : this.rock(x, y, z)) : null;
                    } else {
                        state = y < 9 ? this.rock(x, y, z) : y == 9 || y == 10 || y == 16 ? (y == 10 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : TILES) : y < 16 ? AIR : null;
                    }
                    if (state != null) {
                        this.set(x, y, z, state);
                    }
                }
            }
        }
        // the way through, arched, its portcullis stuck half way
        for (int z = 17; z <= 26; z++) {
            this.fill(-2, 1, z, 2, 5, z, AIR);
            this.fill(-1, 6, z, 1, 6, z, AIR);
            this.set(-2, 6, z, upside(stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.WEST)));
            this.set(2, 6, z, upside(stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.EAST)));
        }
        for (int x = -2; x <= 2; x++) {
            for (int y = x == 1 ? 3 : 4; y <= 6; y++) {
                if (y < 6 || Math.abs(x) < 2) {
                    this.set(x, y, 24, BARS);
                }
            }
        }
        this.lantern(0, 5, 20, 1);
        // the room above: from walk to walk, looking out and in
        for (int s = -1; s <= 1; s += 2) {
            this.fill(s * 7, 11, 21, s * 8, 13, 21, AIR);
            for (int x = 2; x <= 6; x += 4) {
                for (int z : new int[]{18, 25}) {
                    this.set(s * x, 12, z, BARS);
                    this.set(s * x, 13, z, BARS);
                }
            }
        }
        this.lantern(0, 14, 21, 1);
        this.set(-5, 11, 24, Blocks.BARREL);
        this.set(-5, 12, 24, Blocks.BARREL);
        this.set(-4, 11, 24, Blocks.BARREL);
        this.set(0, 11, 24, Blocks.CHAIN);
        this.set(0, 12, 24, Blocks.CHAIN);
        this.chest(5, 11, 24, Direction.NORTH, What.CHEST);
        this.mark(-3, 11, 21, What.STRAY);
        this.brazier(-6, 1, 27);
        this.brazier(6, 1, 27);
    }

    private void bridge() {
        for (int z = 27; z <= Z1; z++) {
            for (int x = -4; x <= 4; x++) {
                double gone = z - 31.0D + this.noise(x, 0, z, 3.0D, 13) * 9.0D;
                if (gone > 12.0D || Math.abs(x) == 4 && gone > 8.0D) {
                    continue;
                }
                boolean pier = z % 7 < 2;
                this.fill(x, 1, z, x, 5, z, AIR);
                if (Math.abs(x) == 4) {
                    this.set(x, 0, z, POLISHED);
                    this.set(x, 1, z, z % 7 == 0 ? POLISHED : Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                    if (z % 7 == 0) {
                        this.set(x, 2, z, LIGHT);
                    }
                } else {
                    this.set(x, 0, z, this.paving(x, 0, z));
                }
                this.set(x, -1, z, this.rock(x, -1, z));
                if (pier) {
                    this.fill(x, Y0, z, x, -2, z, this::rock);
                    this.stands[(x - X0) * NZ + z - Z0] = true;
                } else if (z % 7 == 2 || z % 7 == 6) {
                    this.set(x, -2, z, this.rock(x, -2, z));
                }
            }
        }
        this.mark(0, 1, 28, What.ICE_MONSTER);
    }

    // ------------------------------------------------------------------ the keep

    private void keep() {
        int w = 7;
        int n = -16;
        int s = 2;
        for (int x = -w - 1; x <= w + 1; x++) {
            for (int z = n - 1; z <= s + 1; z++) {
                boolean outX = Math.abs(x) == w + 1;
                boolean outZ = z == n - 1 || z == s + 1;
                boolean wallX = Math.abs(x) == w && z >= n && z <= s;
                boolean wallZ = (z == n || z == s) && Math.abs(x) <= w;
                boolean post = outX && outZ || outX && Math.floorMod(z - n + 1, 5) == 0 || outZ && (Math.abs(x) == 4 || Math.abs(x) == w + 1);
                for (int y = 0; y <= 22; y++) {
                    BlockState state = null;
                    if (outX || outZ) {
                        if (post && y <= 18) {
                            state = this.post(x, y, z);
                        } else if (y <= 1 && y > 0) {
                            state = this.rock(x, y, z);
                        } else if (y == 18 || y == 9) {
                            state = y == 9 ? upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, outX ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH)) : POLISHED;
                        } else if (y == 19 || (y == 20 || y == 21) && Math.floorMod(x + z, 4) < 2) {
                            state = y == 21 ? this.slab(x, z) : this.rock(x, 16, z);
                        }
                    } else if (wallX || wallZ) {
                        state = y == 9 || y == 18 ? TILES : y < 18 ? this.rock(x, y, z) : null;
                    } else {
                        state = y == 0 ? this.floor(x, z) : y == 9 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : y == 18 ? this.paving(x, y, z) : y < 18 ? AIR : null;
                    }
                    if (state != null) {
                        this.set(x, y, z, state);
                    }
                }
            }
        }
        // windows, one wide and two high, two rows of them
        BlockState pane = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState();
        for (int z : new int[]{-14, -9, -4}) {
            for (int side = -1; side <= 1; side += 2) {
                for (int y : new int[]{4, 5, 12, 13, 14}) {
                    this.set(side * w, y, z, pane);
                }
                this.set(side * (w + 1), 3, z, upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, side > 0 ? Direction.WEST : Direction.EAST)));
                this.set(side * (w + 1), 6, z, upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, side > 0 ? Direction.WEST : Direction.EAST)));
            }
        }
        for (int x : new int[]{-5, 5}) {
            for (int y : new int[]{4, 5, 12, 13, 14}) {
                this.set(x, y, s, pane);
                this.set(x, y, n, pane);
            }
        }
        // the great door, two steps up from the court
        this.fill(-1, 1, s, 1, 5, s + 1, AIR);
        this.set(-1, 5, s, upside(stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.WEST)));
        this.set(1, 5, s, upside(stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.EAST)));
        for (int side = -1; side <= 1; side += 2) {
            this.fill(side * 2, 1, s + 1, side * 2, 6, s + 1, POLISHED);
            this.set(side * 2, 1, s + 2, POLISHED);
            this.set(side * 2, 2, s + 2, LIGHT);
        }
        this.fill(-2, 7, s + 1, 2, 7, s + 1, TILES);
        this.set(0, 7, s + 1, this.glow);
        this.set(0, 8, s + 1, TILES);
        this.fill(-1, 11, s, 1, 15, s, pane);
        this.set(-1, 15, s, TILES);
        this.set(1, 15, s, TILES);
        this.hall();
        this.vault();
        // the crown of ice that has grown over it
        this.spike(0, 19, -7, 5.2D, 26, 0.02D, 0.0D, true, 0);
        this.spike(-4.0D, 19, -13, 2.6D, 11, -0.12D, -0.12D, false, 0);
        this.spike(4.0D, 19, -12, 2.2D, 14, 0.14D, -0.1D, false, 0);
        this.spike(4.0D, 19, -2, 2.4D, 9, 0.12D, 0.14D, false, 0);
        this.spike(-4.0D, 19, -2, 2.2D, 12, -0.14D, 0.1D, false, 0);
    }

    private BlockState floor(int x, int z) {
        return Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? POLISHED : this.hash(x, 0, z, 15) < 0.12D ? PACKED : TILES;
    }

    /** Below: two rows of columns to a throne; the stairs up along the east wall. */
    private void hall() {
        for (int z : new int[]{-13, -9, -5, -1}) {
            for (int side = -1; side <= 1; side += 2) {
                this.fill(side * 3, 1, z, side * 3, 8, z, this::post);
                this.set(side * 3, 1, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
                this.set(side * 3, 8, z, Blocks.CHISELED_DEEPSLATE);
                this.set(side * 2, 8, z, upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, side > 0 ? Direction.EAST : Direction.WEST)));
            }
            if (z != -13) {
                this.lantern(0, 6, z, 2);
            }
        }
        for (int z = -11; z <= 1; z++) {
            this.set(0, 1, z, Blocks.LIGHT_BLUE_CARPET);
            if (this.hash(1, 0, z, 16) > 0.2D) {
                this.set(-1, 1, z, Blocks.CYAN_CARPET);
            }
            if (this.hash(2, 0, z, 16) > 0.2D) {
                this.set(1, 1, z, Blocks.CYAN_CARPET);
            }
        }
        // the throne, of ice
        for (int x = -2; x <= 2; x++) {
            this.set(x, 1, -12, stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
            this.fill(x, 1, -15, x, 1, -13, TILES);
        }
        this.set(0, 2, -14, stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.NORTH));
        this.set(-1, 2, -14, Blocks.POLISHED_BLACKSTONE_WALL);
        this.set(1, 2, -14, Blocks.POLISHED_BLACKSTONE_WALL);
        this.fill(-1, 2, -15, 1, 4, -15, BLUE);
        this.set(0, 5, -15, BLUE);
        this.set(0, 6, -15, this.glow);
        this.set(-2, 2, -15, PACKED);
        this.set(2, 2, -15, PACKED);
        this.set(-2, 3, -15, LIGHT);
        this.set(2, 3, -15, LIGHT);
        // up: two wide, nine steps
        for (int i = 0; i < 9; i++) {
            int z = -2 - i;
            for (int x = 5; x <= 6; x++) {
                this.set(x, 1 + i, z, stair(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH));
                this.fill(x, 1, z, x, i, z, this::rock);
                this.fill(x, 2 + i, z, x, Math.max(2 + i, Math.min(17, 5 + i)), z, AIR);
                if (i > 3 && i < 8) {
                    this.set(x, 9, z, i == 8 ? TILES : AIR);
                }
            }
        }
        for (int z = -9; z <= -5; z++) {
            this.set(4, 10, z, BARS); // (the rail round the stairwell)
        }
        this.fill(4, 10, -4, 6, 10, -4, BARS);
        this.mark(-2, 1, -8, What.ICE_MONSTER);
        this.mark(2, 1, -6, What.ICE_MONSTER);
        this.mark(-5, 1, -3, What.ICE_MONSTER);
        this.chest(-6, 1, -15, Direction.SOUTH, What.CHEST);
        this.set(-6, 1, -11, Blocks.SPAWNER);
        this.mark(-6, 1, -11, What.SPAWN_ICE);
    }

    /** Above: a guard room, and behind a wall of ice the vault. */
    private void vault() {
        for (int x = -6; x <= 6; x++) {
            this.fill(x, 10, -12, x, 17, -12, (a, y, b) -> Math.floorMod(a, 3) == 0 ? POLISHED : this.ice(a, y, b));
        }
        this.fill(-1, 10, -12, 1, 12, -12, AIR);
        this.fill(-1, 13, -12, 1, 13, -12, TILES);
        this.set(0, 14, -12, this.glow);
        // the treasure on its step, lit from below
        this.fill(-2, 10, -15, 2, 10, -14, TILES);
        this.set(-2, 10, -14, this.glow);
        this.set(2, 10, -14, this.glow);
        this.set(-1, 10, -13, stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
        this.set(0, 10, -13, stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
        this.set(1, 10, -13, stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
        this.chest(0, 11, -14, Direction.SOUTH, What.TREASURE);
        this.set(-2, 11, -15, Blocks.GOLD_BLOCK);
        this.set(2, 11, -15, Blocks.GOLD_BLOCK);
        this.set(2, 12, -15, LIGHT);
        this.set(-2, 12, -15, LIGHT);
        this.fill(-1, 11, -15, 1, 15, -15, BLUE);
        this.set(0, 14, -15, this.glow);
        this.chest(-5, 10, -15, Direction.SOUTH, What.CHEST);
        this.set(5, 10, -15, Blocks.RAW_GOLD_BLOCK);
        this.set(5, 10, -14, Blocks.GILDED_BLACKSTONE);
        this.lantern(-3, 14, -4, 3);
        this.lantern(1, 14, -4, 3);
        this.lantern(-3, 14, -9, 3);
        // the guards' things
        this.fill(-6, 10, -1, -6, 11, 1, Blocks.BOOKSHELF.defaultBlockState());
        this.set(-4, 10, 0, Blocks.CARTOGRAPHY_TABLE);
        this.set(-3, 10, 0, stair(Blocks.DARK_OAK_STAIRS, Direction.EAST));
        for (int x = -3; x <= 1; x++) {
            for (int z = -8; z <= -5; z++) {
                if (this.hash(x, 1, z, 17) > 0.12D) {
                    this.set(x, 10, z, Math.floorMod(x + z, 2) == 0 ? Blocks.BLUE_CARPET : Blocks.LIGHT_BLUE_CARPET);
                }
            }
        }
        this.mark(-3, 10, -10, What.ICE_MONSTER);
        this.mark(2, 10, -10, What.ICE_MONSTER);
        this.mark(-1, 10, -2, What.STRAY);
    }

    // ------------------------------------------------------------------ the houses along the walls

    /** A house against the east (side 1) or west (-1) wall, from z0 to z1, its eaves at {@code high}; its gable faces north and south. */
    private void house(int side, int z0, int z1, int high) {
        boolean open = side < 0 && z0 < 0; // (the den's roof has fallen in)
        int mid = (z0 + z1) / 2;
        for (int z = z0; z <= z1; z++) {
            for (int x = 12; x <= 19; x++) {
                boolean end = z == z0 || z == z1;
                boolean front = x == 12;
                for (int y = 1; y <= high; y++) {
                    BlockState state = front || end ? (front && end || front && Math.floorMod(z - z0, 5) == 0 ? this.post(x, y, z) : y == high ? TILES : this.rock(side * x, y + (high == 9 ? 0 : 1), z)) : y == high && !open ? null : AIR;
                    if (state != null) {
                        this.set(side * x, y, z, state);
                    } else {
                        this.set(side * x, y, z, AIR);
                    }
                }
                this.set(side * x, 0, z, front || end ? this.rock(x, 0, z) : this.floor(x, z));
                // the roof: steep, of tiles, snow on it
                int up = Math.min(x - 12, 19 - x);
                if (!open || this.noise(x, 3, z, 3.0D, 21) > 0.62D) {
                    Direction rise = (x < 16) == (side > 0) ? Direction.EAST : Direction.WEST;
                    this.set(side * x, high + up, z, stair(Blocks.DEEPSLATE_TILE_STAIRS, rise));
                    if (up == 3) {
                        this.set(side * x, high + 4, z, this.slab(x, z));
                    }
                }
                if (end && !open) {
                    for (int y = high + 1; y < high + up; y++) {
                        this.set(side * x, y, z, this.bricks);
                    }
                }
            }
            if (!open) {
                this.set(side * 11, high - 1, z, upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, side > 0 ? Direction.EAST : Direction.WEST)));
            }
        }
        // the door and the windows, one wide and two high, under little eaves
        for (int y = 1; y <= 3; y++) {
            this.set(side * 12, y, mid, AIR);
        }
        this.set(side * 12, 4, mid, Blocks.CHISELED_DEEPSLATE);
        for (int z : new int[]{mid - 3, mid + 3}) {
            this.set(side * 12, 2, z, BARS);
            this.set(side * 12, 3, z, BARS);
            this.set(side * 11, 4, z, upside(stair(Blocks.DEEPSLATE_TILE_STAIRS, side > 0 ? Direction.EAST : Direction.WEST)));
            this.set(side * 11, 1, z, Blocks.DEEPSLATE_TILE_WALL);
        }
        if (!open) {
            this.lantern(side * 16, high - 2, mid, 4);
            this.set(side * 14, 1, z0 + 2, LIGHT);
            this.set(side * 18, 1, z1 - 2, LIGHT);
            this.set(side * 15, high + 3, mid, TILES);
            this.set(side * 16, high + 3, mid, TILES);
        }
    }

    /** East, north: bunks, and a cage that still makes strays. */
    private void barracks() {
        for (int z : new int[]{-11, -9, -5, -3}) {
            this.set(19, 1, z, Blocks.LIGHT_BLUE_WOOL);
            this.set(18, 1, z, Blocks.WHITE_WOOL);
            this.set(17, 1, z, Blocks.DARK_OAK_SLAB);
            this.set(19, 3, z, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            this.set(18, 3, z, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        this.set(19, 1, -7, Blocks.SPAWNER);
        this.mark(19, 1, -7, What.SPAWN_STRAY);
        this.chest(13, 1, -11, Direction.SOUTH, What.CHEST);
        this.set(13, 1, -3, Blocks.BARREL);
        this.set(14, 1, -3, Blocks.CRAFTING_TABLE);
        this.mark(15, 1, -7, What.STRAY);
    }

    /** East, south: the armoury. */
    private void armoury() {
        this.set(19, 1, 4, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.WEST));
        this.set(19, 2, 4, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.WEST));
        this.set(19, 1, 3, Blocks.SMITHING_TABLE);
        this.set(19, 1, 5, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(17, 1, 6, Blocks.ANVIL);
        this.fill(19, 1, 8, 19, 3, 9, Blocks.IRON_BARS.defaultBlockState());
        this.set(19, 1, 7, Blocks.COPPER_BLOCK);
        this.set(19, 1, 10, Blocks.IRON_BLOCK);
        this.set(18, 1, 10, Blocks.BARREL);
        this.set(18, 2, 10, Blocks.BARREL);
        this.set(13, 1, 10, Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        this.chest(14, 1, 2, Direction.SOUTH, What.CHEST);
        this.mark(15, 1, 8, What.ICE_MONSTER);
    }

    /** West, north: open to the sky, where a snow dragon has made its bed. */
    private void den() {
        for (int x = 13; x <= 19; x++) {
            for (int z = -11; z <= -3; z++) {
                double d = Math.hypot(x - 16, z + 7);
                if (d < 3.6D) {
                    this.set(-x, 0, z, d < 2.0D ? Blocks.HAY_BLOCK.defaultBlockState() : SNOW);
                    if (d >= 2.4D && !(x < 15 && Math.abs(z + 7) < 2)) {
                        this.set(-x, 1, z, this.hash(x, 1, z, 25) < 0.4D ? SNOW : Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 5));
                    }
                }
            }
        }
        this.set(-19, 1, -11, Blocks.BONE_BLOCK);
        this.set(-18, 1, -11, Blocks.BONE_BLOCK);
        this.set(-19, 2, -11, Blocks.BONE_BLOCK);
        this.set(-19, 1, -3, Blocks.BONE_BLOCK);
        this.chest(-13, 1, -11, Direction.SOUTH, What.CHEST);
        this.mark(-16, 1, -7, What.DRAGON);
    }

    /** West, south: books under the frost. */
    private void library() {
        for (int z = 2; z <= 10; z++) {
            if (z != 6) {
                this.fill(-19, 1, z, -19, 4, z, this.hash(1, 0, z, 27) < 0.2D ? Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.EAST) : Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        for (int x = 14; x <= 17; x++) {
            this.fill(-x, 1, 2, -x, 3, 2, Blocks.BOOKSHELF.defaultBlockState());
            this.fill(-x, 1, 10, -x, 3, 10, Blocks.BOOKSHELF.defaultBlockState());
        }
        this.set(-19, 1, 6, Blocks.GILDED_BLACKSTONE);
        this.set(-19, 2, 6, LIGHT);
        this.set(-16, 1, 6, Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.EAST));
        this.set(-15, 1, 8, Blocks.DARK_OAK_FENCE);
        this.set(-15, 2, 8, Blocks.LIGHT_BLUE_CARPET);
        this.set(-18, 4, 2, Blocks.COBWEB);
        this.set(-13, 4, 10, Blocks.COBWEB);
        this.chest(-13, 1, 10, Direction.NORTH, What.CHEST);
        this.mark(-14, 1, 4, What.STRAY);
    }

    /** The court: a fountain that froze as it leapt, fires, what fell off the walls. */
    private void court() {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= 3.4D) {
                    this.set(dx, 0, 11 + dz, POLISHED);
                    this.set(dx, 1, 11 + dz, d > 2.5D ? POLISHED : this.ice(dx, 1, dz));
                } else if (d <= 4.5D) {
                    this.set(dx, 0, 11 + dz, TILES);
                }
            }
        }
        this.spike(0, 2, 11, 1.5D, 7, 0.0D, 0.0D, true, 0);
        for (int q = 0; q < 4; q++) {
            int x = q % 2 == 0 ? 1 : -1;
            int z = q / 2 == 0 ? 1 : -1;
            this.spike(x * 1.6D, 2, 11 + z * 1.6D, 0.7D, 3, x * 0.3D, z * 0.3D, false, 0);
            this.brazier(x * 7, 1, 11 + z * 4);
        }
        // rubble at the foot of the broken tower
        for (int x = 9; x <= 17; x++) {
            for (int z = -18; z <= -13; z++) {
                double heap = 2.6D - Math.hypot(x - 14.0D, z + 15.0D) * 0.55D + this.noise(x, 5, z, 2.0D, 31) * 1.4D;
                for (int y = 1; y <= heap; y++) {
                    if (this.get(x, y, z) != null && this.get(x, y, z).isAir() && !(z < -17)) {
                        this.set(x, y, z, this.rock(x, 6, z + y));
                    }
                }
            }
        }
        this.mark(-6, 1, 6, What.ICE_MONSTER);
        this.mark(5, 1, 15, What.ICE_MONSTER);
        this.mark(9, 1, 4, What.STRAY);
    }

    // ------------------------------------------------------------------ what the cold did to it

    /** Spikes grown up through the ramparts (never within them: the ways inside stay clear). */
    private void pierced() {
        this.spike(-25.0D, -2, -3, 4.2D, 27, 0.07D, 0.05D, true, 20);
        this.spike(-26.0D, -2, 3, 2.6D, 14, -0.12D, 0.12D, false, 20);
        this.spike(25.5D, -2, 6, 3.6D, 21, -0.05D, -0.06D, true, 20);
        this.spike(26.5D, -2, 0, 2.3D, 12, 0.12D, -0.1D, false, 20);
        this.spike(7.0D, -2, -25.5D, 3.8D, 24, 0.05D, 0.05D, true, 20);
        this.spike(1.0D, -2, -26.5D, 2.4D, 13, -0.1D, -0.1D, false, 20);
        this.spike(12.0D, -2, 26.0D, 2.8D, 15, 0.05D, 0.02D, false, 24);
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                BlockState foot = this.get(x, Y0, z);
                if (Math.max(Math.abs(x), Math.abs(z)) > 23 && foot != null && !foot.isAir()) {
                    this.stands[(x - X0) * NZ + z - Z0] = true;
                }
            }
        }
    }

    /** Snow on all that lies open to the sky. */
    private void snowed() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                int y = Y1 - 1;
                while (y > Y0 && (this.get(x, y, z) == null || this.get(x, y, z).isAir())) {
                    y--;
                }
                BlockState top = this.get(x, y, z);
                if (y <= Y0 || top == null || this.get(x, y + 1, z) == null && y < 10) {
                    continue;
                }
                double n = this.noise(x, 2, z, 4.0D, 41);
                if (top.is(Blocks.PACKED_ICE)) {
                    if (n > 0.55D) {
                        this.set(x, y, z, SNOW);
                    }
                } else if (n > 0.42D && top.canOcclude() && top.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                    this.set(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, n > 0.72D ? 3 : n > 0.58D ? 2 : 1));
                }
            }
        }
    }
}
