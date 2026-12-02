package com.marco.otherside.colossus;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.80.0 (1.81.0: quiet, of the colossus's own stone): the parkour up one leg of the colossus (its left hind leg): rungs of
 * stone bricks that stand out of the side of the foot, the shin and the thigh, three blocks apart, each with a mossy grip on its
 * outer edge. One may stand on a rung, and one who is
 * slipping can hold a grip with the use key and hang there (the leg is moving all the while: the grips go along with it).
 * It climbs from the ground to the hip, where a little pier reaches out to meet it; ledges up the wall go on from there to the
 * hotel's door ({@link ColossusHotel}).
 */
public final class ColossusParkour {

    /** Which leg carries it. */
    public static final ColossusWalk.Leg LEG = ColossusWalk.Leg.LEFT_HIND;
    /** How far apart (blocks, along the bone) the rungs are. */
    private static final int GAP = 3;

    private static final List<List<int[]>> GRIPS = new ArrayList<>();

    private ColossusParkour() {
    }

    /** The piece indexes of the leg's thigh, shin and foot. */
    public static int thigh() {
        return ColossusParts.LEGS + LEG.ordinal() * 3;
    }

    /** Whether the piece is one of the parkour's. */
    public static boolean carries(int piece) {
        return piece >= thigh() && piece <= thigh() + 2;
    }

    /** When the leg is half-way through its stance: its shape as the rungs are laid out (they are laid on whatever faces up). */
    private static final double REFERENCE = (5.0D + LEG.phase + (1.0D + ColossusWalk.SWING) * 0.5D) * ColossusWalk.CYCLE;

    /** Which way a rung stands out of the limb, in its piece's own cells: {x, z} (one of them 0, the other +1 or -1). */
    public static int[] outward(int piece) {
        if (piece == thigh() + 2) {
            // the foot: out to the side
            return new int[]{1, 0};
        }
        // the one of the four sides that faces most nearly up when the leg stands half-way through its stride
        org.joml.Matrix4d local = ColossusParts.local(REFERENCE)[piece];
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[] best = sides[0];
        double up = -1.0E9D;
        for (int[] side : sides) {
            double y = local.transformDirection(new org.joml.Vector3d(side[0], 0.0D, side[1])).y;
            if (y > up) {
                up = y;
                best = side;
            }
        }
        return best;
    }

    /** The first empty cell going out along {@code axis} at height {@code y} and sideways {@code lateral}, from the bone's axis. */
    private static int surface(ColossusShape s, int[] axis, int y, int lateral) {
        int out = 0;
        while (out < 30 && s.filled(axis[0] * out + (axis[0] == 0 ? lateral : 0), y, axis[1] * out + (axis[1] == 0 ? lateral : 0))) {
            out++;
        }
        return out;
    }

    private static void put(ColossusShape s, int[] axis, int out, int lateral, int y, ColossusMaterial m) {
        s.set(axis[0] * out + (axis[0] == 0 ? lateral : 0), y, axis[1] * out + (axis[1] == 0 ? lateral : 0), m);
    }

    /** A rung out to {@code plane}: stone bricks from inside the limb out to it, and a mossy grip on its edge. */
    private static void rung(ColossusShape s, int[] axis, int y, int lateral, int plane) {
        int out = surface(s, axis, y, lateral);
        for (int d = -1; d <= 1; d++) {
            for (int o = out - 1; o <= plane; o++) {
                put(s, axis, o, lateral + d, y, ColossusMaterial.TUFF_BRICKS);
            }
            put(s, axis, plane + 1, lateral + d, y, ColossusMaterial.GRIP);
        }
    }

    /** One run of rungs up a piece, three blocks apart, all out to the same plane (so that each is a hop from the one below). */
    private static int run(ColossusShape s, int piece, int from, int to, int count) {
        int[] axis = outward(piece);
        List<Integer> heights = new ArrayList<>();
        int plane = 0;
        for (int y = from; y <= to; y += GAP) {
            plane = Math.max(plane, surface(s, axis, y, 0));
            plane = Math.max(plane, surface(s, axis, y, -3));
            plane = Math.max(plane, surface(s, axis, y, 3));
            heights.add(y);
        }
        int side = count;
        for (int y : heights) {
            rung(s, axis, y, side % 2 == 0 ? -2 : 2, plane);
            side++;
        }
        return side;
    }

    /**
     * Footholds up the thigh, from the frame position {@code from} (where the shin's rungs end) to {@code to} (the landing stage of
     * the hotel): each a shelf of stone laid on a face of the thigh (its top, or a side where it is steep), three cells across, a
     * hop or a hang-and-push from the last, with mossy grips on its outer edge. They are found as the leg stands half-way
     * through its stance; the thigh carries them from there.
     */
    private static int pads(ColossusShape s, Matrix4d m, Vector3d from, Vector3d to) {
        // {x, y, z, dx, dz (0, 0: the top), frame x, y, z of the shelf}
        List<double[]> faces = new ArrayList<>();
        int[][] sides = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int x = s.minX + 3; x <= s.maxX - 3; x++) {
            for (int y = s.minY; y <= s.maxY - 3; y++) {
                for (int z = s.minZ + 3; z <= s.maxZ - 3; z++) {
                    if (!s.solid(x, y, z) || nearClaw(s, x, y, z)) {
                        continue;
                    }
                    for (int[] side : sides) {
                        boolean top = side[0] == 0 && side[1] == 0;
                        boolean free;
                        if (top) {
                            free = !s.solid(x, y + 1, z) && !s.solid(x, y + 2, z);
                        } else {
                            free = true;
                            for (int out = 1; out <= 2; out++) {
                                free &= !s.solid(x + side[0] * out, y, z + side[1] * out) && !s.solid(x + side[0] * out, y + 1, z + side[1] * out)
                                        && !s.solid(x + side[0] * out, y + 2, z + side[1] * out);
                            }
                        }
                        if (free) {
                            Vector3d f = m.transformPosition(new Vector3d(x + 0.5D + side[0] * 1.5D, y + (top ? 1.0D : 1.0D), z + 0.5D + side[1] * 1.5D));
                            faces.add(new double[]{x, y, z, side[0], side[1], f.x, f.y, f.z});
                        }
                    }
                }
            }
        }
        Vector3d at = new Vector3d(from);
        int placed = 0;
        for (int guard = 0; guard < 60 && at.distance(to) > 3.4D; guard++) {
            double[] best = null;
            double score = -1.0E9D;
            for (double[] c : faces) {
                double d = at.distance(c[5], c[6], c[7]);
                double dy = c[6] - at.y;
                double across = Math.hypot(c[5] - at.x, c[7] - at.z);
                // (a hang from a grip and a push off it carries one four blocks up, and the way across is a few of them)
                if (d < 2.4D || d > 5.8D || across > 4.4D || dy < -0.6D || dy > 4.4D) {
                    continue;
                }
                double progress = at.distance(to) - new Vector3d(c[5], c[6], c[7]).distance(to);
                if (progress < 0.8D) {
                    continue;
                }
                // (a way that rises is worth more, and a shelf with a flat top (the thigh's own) most of all)
                double value = progress * 2.0D + (c[3] == 0.0D && c[4] == 0.0D ? 0.5D : 0.0D);
                if (value > score) {
                    score = value;
                    best = c;
                }
            }
            if (best == null) {
                break;
            }
            shelf(s, (int) best[0], (int) best[1], (int) best[2], (int) best[3], (int) best[4]);
            at.set(best[5], best[6], best[7]);
            placed++;
        }
        lastGap = at.distance(to);
        return placed;
    }

    /** Whether a claw is within a shelf's reach of the cell (a shelf over a claw would leave a jumble of bricks and white points). */
    private static boolean nearClaw(ColossusShape s, int x, int y, int z) {
        for (int a = -4; a <= 4; a++) {
            for (int b = -2; b <= 4; b++) {
                for (int c = -4; c <= 4; c++) {
                    if (s.get(x + a, y + b, z + c) == ColossusMaterial.CLAW) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** One shelf on the face of the cell (x, y, z) that looks {@code dx}, {@code dz} (0, 0: up). */
    private static void shelf(ColossusShape s, int x, int y, int z, int dx, int dz) {
        if (dx == 0 && dz == 0) {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    s.set(x + a, y, z + b, ColossusMaterial.TUFF_BRICKS);
                    if (a != 0 && b != 0) {
                        s.set(x + a, y + 1, z + b, ColossusMaterial.GRIP);
                    }
                }
            }
            return;
        }
        // out from the wall two cells, three wide along it
        int ax = dz != 0 ? 1 : 0;
        int az = dx != 0 ? 1 : 0;
        for (int w = -1; w <= 1; w++) {
            s.set(x, y, z, ColossusMaterial.TUFF_BRICKS);
            for (int out = 0; out <= 2; out++) {
                s.set(x + dx * out + ax * w, y, z + dz * out + az * w, ColossusMaterial.TUFF_BRICKS);
            }
            s.set(x + dx * 2 + ax * w, y, z + dz * 2 + az * w, ColossusMaterial.GRIP);
        }
    }

    /** How far the last shelf was from the landing stage when it was laid (blocks; for the tests). */
    public static double lastGap;

    /** Where the highest ({@code high}) or lowest of the grips of {@code shape} is in the frame (the piece standing as {@code m}). */
    private static Vector3d extreme(ColossusShape shape, Matrix4d m, boolean high) {
        Vector3d best = null;
        for (int x = shape.minX; x <= shape.maxX; x++) {
            for (int y = shape.minY; y <= shape.maxY; y++) {
                for (int z = shape.minZ; z <= shape.maxZ; z++) {
                    ColossusMaterial c = shape.get(x, y, z);
                    if (c != null && c.grips()) {
                        Vector3d f = m.transformPosition(new Vector3d(x + 0.5D, y + 0.5D, z + 0.5D));
                        if (best == null || (high ? f.y > best.y : f.y < best.y)) {
                            best = f;
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Adds the rungs to the leg's own pieces (made apart from the other legs', which are bare). */
    static void build(ColossusShape thigh, ColossusShape shin, ColossusShape foot) {
        int base = thigh();
        Matrix4d[] local = ColossusParts.local(REFERENCE);
        // the shin: rungs up its front; the foot: footholds from the ground before its toes up to the shin's first rung; the
        // thigh: footholds from the shin's last rung up its top to the landing stage of the hotel
        run(shin, base + 1, -41, 4, 0);
        Vector3d low = extreme(shin, local[base + 1], false);
        Vector3d high = extreme(shin, local[base + 1], true);
        // (the foothold starts on the ground beside the middle of the foot's outer side, clear of the toes' claws)
        int edge = foot.minX;
        for (int z = -4; z <= 4; z++) {
            for (int x = foot.maxX; x > edge; x--) {
                if (foot.solid(x, 1, z)) {
                    edge = x;
                    break;
                }
            }
        }
        Vector3d ground = local[base + 2].transformPosition(new Vector3d(edge + 4.5D, 0.5D, 0.0D));
        pads(foot, local[base + 2], ground, low);
        Vector3d target = new Vector3d(ColossusHotel.PIER_U1 - 1.5D, ColossusHotel.PIER_Y + 1.0D, ColossusHotel.DOOR_V + 0.5D);
        padsPlaced = pads(thigh, local[base], high, target);
    }

    /** How many pads were laid up the thigh (for the tests). */
    public static int padsPlaced;

    /** The cells of {@code shape} that may be hung from (found once), as {x, y, z}. */
    public static List<int[]> grips(ColossusShape shape, int index) {
        synchronized (GRIPS) {
            while (GRIPS.size() <= index) {
                GRIPS.add(null);
            }
            List<int[]> known = GRIPS.get(index);
            if (known == null) {
                known = new ArrayList<>();
                for (int x = shape.minX; x <= shape.maxX; x++) {
                    for (int y = shape.minY; y <= shape.maxY; y++) {
                        for (int z = shape.minZ; z <= shape.maxZ; z++) {
                            ColossusMaterial m = shape.get(x, y, z);
                            if (m != null && m.grips()) {
                                known.add(new int[]{x, y, z});
                            }
                        }
                    }
                }
                GRIPS.set(index, known);
            }
            return known;
        }
    }

    /** One grip, in the world at {@code time}. */
    public record Grip(int piece, int[] cell, Vec3 at) {
    }

    /** The grip of the leg nearest {@code hands} at {@code time} within {@code reach}, or null. */
    public static Grip nearest(double time, Vec3 hands, double reach) {
        Grip best = null;
        double least = reach * reach;
        for (int piece = thigh(); piece <= thigh() + 2; piece++) {
            ColossusParts.Posed posed = ColossusParts.posed(time).get(piece);
            if (!posed.bounds().inflate(reach).contains(hands)) {
                continue;
            }
            for (int[] cell : grips(posed.shape(), piece)) {
                Vec3 at = posed.toWorld(cell[0] + 0.5D, cell[1] + 0.5D, cell[2] + 0.5D);
                double d = at.distanceToSqr(hands);
                if (d < least) {
                    least = d;
                    best = new Grip(piece, cell, at);
                }
            }
        }
        return best;
    }
}
