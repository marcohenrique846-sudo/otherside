package com.marco.otherside.hearth.village;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 1.86.0: the layout of a Hearthlands village, from its seed. A square plaza in the middle, four roads out of it to the
 * cardinal points, thirteen-block lots along both sides of each road (three deep), and fields and pens in the four
 * quarters between the roads. Walled villages close it all in a square wall {@link #WALL} blocks out, with a gate on
 * each road. Nothing here touches the world: the plan says what stands where at each level, {@link Village} builds it.
 *
 * <p>Coordinates are relative to the village's centre; "along" runs out along a road, "across" sideways from it.
 */
public final class VillagePlan {

    /** The highest level a village reaches. */
    public static final int MAX_LEVEL = 5;
    /** The days of growth each level needs. */
    public static final double[] LEVEL_DAYS = {0.0D, 1.0D, 3.0D, 6.0D, 10.0D, 15.0D};
    public static final int PLAZA = 8;
    public static final int ROAD_START = 9;
    public static final int WALL = 60;
    /**
     * 1.88.0: how far out the village reaches at its greatest: past the wall, the outskirts' lots run along the roads to
     * here (built at the last two levels).
     */
    public static final int REACH = 92;
    /** Where the outskirts' lots begin along each road (two rings, outside the wall). */
    public static final int[] OUTSKIRTS = {64, 79};
    public static final int LOT = 13;
    /** Where the lots begin across from a road's middle (the road and the lamps take the three blocks either side). */
    public static final int LOT_ACROSS = 4;
    public static final int[] LOT_ALONG = {12, 27, 42};
    /**
     * Along the east-west roads the lots start further out: the first lots of two crossing roads would otherwise share
     * the corner square by the plaza (the north-south lots there take it).
     */
    public static final int[] LOT_ALONG_X = {17, 30, 43};
    /** Where the street lamps stand along each road (in the gaps between lots), on both sides. */
    public static final int[] LAMPS = {11, 26, 41, 56, 71, 86};
    /** The roads' directions, in the order of the arms. */
    public static final Direction[] ARMS = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    public enum Kind {
        PLAZA(3), HOUSE(4), SMITH(3), MARKET(3), TAVERN(3), LIBRARY(3), CHAPEL(2), HALL(2), TOWER(2), FARM(3), PEN(2);

        public final int maxTier;

        Kind(int maxTier) {
            this.maxTier = maxTier;
        }
    }

    /**
     * A lot: the world rectangle {@code [x0, x0 + w) x [z0, z0 + d)} relative to the centre, the side its front (the road)
     * is on, the level it is first built at and a lag of upgrades behind the others ({@code 0} or {@code 1}).
     */
    public record Lot(int id, Kind kind, int x0, int z0, int w, int d, Direction front, int unlock, int lag) {

        /** Its tier at {@code level} (0: not built yet). */
        public int tier(int level) {
            if (kind == Kind.PLAZA) {
                return Math.min(3, 1 + level / 2);
            }
            if (level < unlock) {
                return 0;
            }
            int age = Math.max(0, level - unlock - lag);
            // 1.87.0: the last tier (a manor, a great tavern or library) comes a level later than the rest
            int tier = Math.min(3, 1 + age);
            return Math.min(kind.maxTier, age >= 4 ? 4 : tier);
        }

        /** Its width and depth as the building sees them (width along the front). */
        public int localW() {
            return front.getAxis() == Direction.Axis.Z ? w : d;
        }

        public int localD() {
            return front.getAxis() == Direction.Axis.Z ? d : w;
        }

        /** World x (relative) of the local column {@code (lx, lz)}: local z = 0 is the front, by the road. */
        public int worldX(int lx, int lz) {
            return switch (front) {
                case NORTH -> x0 + lx;
                case SOUTH -> x0 + (w - 1 - lx);
                case EAST -> x0 + (w - 1 - lz);
                default -> x0 + lz;
            };
        }

        public int worldZ(int lx, int lz) {
            return switch (front) {
                case NORTH -> z0 + lz;
                case SOUTH -> z0 + (d - 1 - lz);
                case EAST -> z0 + lx;
                default -> z0 + (d - 1 - lx);
            };
        }

        public net.minecraft.world.level.block.Rotation rotation() {
            return switch (front) {
                case EAST -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
                case SOUTH -> net.minecraft.world.level.block.Rotation.CLOCKWISE_180;
                case WEST -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
                default -> net.minecraft.world.level.block.Rotation.NONE;
            };
        }

        public int centerX() {
            return x0 + w / 2;
        }

        public int centerZ() {
            return z0 + d / 2;
        }

        public boolean contains(int x, int z) {
            return x >= x0 && x < x0 + w && z >= z0 && z < z0 + d;
        }
    }

    private VillagePlan() {
    }

    /** The level a village is at after {@code days} of growth. */
    public static int level(double days) {
        int level = 0;
        while (level < MAX_LEVEL && days >= LEVEL_DAYS[level + 1]) {
            level++;
        }
        return level;
    }

    /** How long a road reaches at {@code level}. */
    public static int roadLength(int level) {
        return level <= 0 ? 26 : level == 1 ? 41 : level < 4 ? 58 : level == 4 ? 76 : 91;
    }

    /** The paving and the lamps of the roads at {@code level}: 1 earth, 2 cobbles, 3 stone with curbs. */
    public static int roadTier(int level) {
        return level < 2 ? 1 : level < 4 ? 2 : 3;
    }

    /** How many villagers live there at {@code level}. */
    public static int villagers(int level) {
        return 4 + 3 * level;
    }

    /** 1.88.0: how many builders work there at {@code level} (each at a building of their own). */
    public static int builders(int level) {
        return 1 + level / 2;
    }

    /** How many guards keep it at {@code level}. */
    public static int guards(int level, boolean walled) {
        return Math.min(7, (walled ? 2 : 1) + level);
    }

    /** The world rectangle (relative) of a lot {@code along} a road arm, on side {@code side} (-1 or 1). */
    private static int[] armRect(Direction arm, int along, int side) {
        int a0 = along;
        int a1 = along + LOT - 1;
        int c0 = side > 0 ? LOT_ACROSS : -LOT_ACROSS - LOT + 1;
        int c1 = c0 + LOT - 1;
        return switch (arm) {
            case EAST -> new int[]{a0, c0, LOT, LOT};
            case WEST -> new int[]{-a1, c0, LOT, LOT};
            case SOUTH -> new int[]{c0, a0, LOT, LOT};
            default -> new int[]{c0, -a1, LOT, LOT};
        };
    }

    /** The side a lot beside a road faces: towards the road's middle line. */
    private static Direction faceRoad(Direction arm, int side) {
        Direction.Axis axis = arm.getAxis();
        if (axis == Direction.Axis.X) {
            return side > 0 ? Direction.NORTH : Direction.SOUTH;
        }
        return side > 0 ? Direction.WEST : Direction.EAST;
    }

    /** All the lots of a village laid out from {@code seed}, the plaza first. */
    public static List<Lot> lots(long seed) {
        RandomSource random = RandomSource.create(seed ^ 0x51ED5EEDL);
        List<Lot> lots = new ArrayList<>();
        lots.add(new Lot(0, Kind.PLAZA, -PLAZA, -PLAZA, 2 * PLAZA + 1, 2 * PLAZA + 1, Direction.SOUTH, 0, 0));
        // the kinds of the 24 lots beside the roads, ring by ring
        List<List<Kind>> rings = new ArrayList<>();
        rings.add(new ArrayList<>(List.of(Kind.SMITH, Kind.MARKET, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE)));
        rings.add(new ArrayList<>(List.of(Kind.TAVERN, Kind.HALL, Kind.LIBRARY, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE)));
        rings.add(new ArrayList<>(List.of(Kind.CHAPEL, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE, Kind.HOUSE)));
        for (List<Kind> ring : rings) {
            Collections.shuffle(ring, new java.util.Random(random.nextLong()));
        }
        // the two watchtowers stand at the far end of two opposite roads
        int towerArm = random.nextInt(2);
        int id = 1;
        for (int ring = 0; ring < 3; ring++) {
            int houses = 0;
            for (int slot = 0; slot < 8; slot++) {
                int arm = slot / 2;
                int side = slot % 2 == 0 ? 1 : -1;
                Kind kind = rings.get(ring).get(slot);
                if (ring == 2 && (arm == towerArm || arm == towerArm + 2) && side > 0) {
                    if (kind == Kind.CHAPEL) {
                        // keep the chapel: swap it to the other side
                        rings.get(ring).set(slot + 1, Kind.CHAPEL);
                    }
                    kind = Kind.TOWER;
                }
                int unlock = switch (kind) {
                    case SMITH -> 1;
                    case MARKET, TAVERN, TOWER -> 2;
                    case LIBRARY, CHAPEL -> 3;
                    case HALL -> 4;
                    default -> ring == 0 ? (houses++ < 4 ? 0 : 1) : ring == 1 ? 2 + (houses++ % 3 == 2 ? 1 : 0) : 3 + (houses++ % 2);
                };
                int[] r = armRect(ARMS[arm], (ARMS[arm].getAxis() == Direction.Axis.X ? LOT_ALONG_X : LOT_ALONG)[ring], side);
                lots.add(new Lot(id++, kind, r[0], r[1], r[2], r[3], faceRoad(ARMS[arm], side), unlock, random.nextInt(2)));
            }
        }
        // 1.88.0: the outskirts, houses along the roads outside the wall (with a few fields), the last levels' growth
        for (int ring = 0; ring < OUTSKIRTS.length; ring++) {
            for (int slot = 0; slot < 8; slot++) {
                int arm = slot / 2;
                int side = slot % 2 == 0 ? 1 : -1;
                Kind kind = (slot + ring * 3) % 7 == 3 ? Kind.FARM : Kind.HOUSE;
                int[] r = armRect(ARMS[arm], OUTSKIRTS[ring], side);
                lots.add(new Lot(id++, kind, r[0], r[1], r[2], r[3], faceRoad(ARMS[arm], side), 4 + ring, random.nextInt(2)));
            }
        }
        // the quarters: fields and pens, three to a quarter, facing the nearest road
        int[][] quarter = {{22, 22}, {40, 22}, {22, 40}};
        int[][] signs = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        int[] unlocks = {0, 1, 3, 2, 1, 4, 0, 2, 3, 3, 1, 4};
        int n = 0;
        for (int[] sign : signs) {
            for (int[] q : quarter) {
                int size = 15;
                int x0 = sign[0] > 0 ? q[0] : -q[0] - size + 1;
                int z0 = sign[1] > 0 ? q[1] : -q[1] - size + 1;
                Kind kind = n % 3 == 2 && n % 2 == 0 ? Kind.PEN : n == 5 || n == 11 ? Kind.PEN : Kind.FARM;
                Direction front = q[0] < q[1] ? (sign[0] > 0 ? Direction.WEST : Direction.EAST) : (sign[1] > 0 ? Direction.NORTH : Direction.SOUTH);
                lots.add(new Lot(id++, kind, x0, z0, size, size, front, unlocks[n], random.nextInt(2)));
                n++;
            }
        }
        return lots;
    }
}
