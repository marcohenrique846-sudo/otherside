package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4d;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 1.78.0: standing on the colossus, as plain geometry. 1.79.0: the whole of it is solid (trunk, head, tail, legs, feet,
 * floating rocks, and whatever blocks have been set down on it): what of it a body bumps into, which piece bears a body
 * and where that spot has been carried a moment later, and the way out for a body a moving piece has run into.
 * {@link com.marco.otherside.world.ColossusIsle} lays it onto the world's entities.
 */
public final class ColossusRide {

    /** The most half a block's box reaches to a side in the world (a little over half: it turns with the colossus). */
    private static final double HALF = 0.6D;
    /** The deepest a body is caught in a box and still only nudged out of it. */
    private static final double SNUG = 0.45D;
    /** How far above the island's ground one still rides along (a jump, a fall from its tower). */
    private static final double HEADROOM = 26.0D;

    /** The blocks set down on it: the boxes (within the cell, 0..1) of the one in a cell of the trunk's frame, or null. */
    @FunctionalInterface
    public interface Built {
        @Nullable
        List<AABB> boxes(int u, int y, int v);

        Built NOTHING = (u, y, v) -> null;
    }

    private static final AABB CELL = new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);

    private ColossusRide() {
    }

    /** The world box of the part {@code box} of the cell (x, y, z) of a piece. */
    public static AABB cell(Matrix4d world, int x, int y, int z, AABB box) {
        Vector3d c = world.transformPosition(new Vector3d(x + (box.minX + box.maxX) * 0.5D, y + (box.minY + box.maxY) * 0.5D,
                z + (box.minZ + box.maxZ) * 0.5D));
        double hx = (box.maxX - box.minX) * 0.5D;
        double hy = (box.maxY - box.minY) * 0.5D;
        double hz = (box.maxZ - box.minZ) * 0.5D;
        double most = Math.max(hx, hz) * 2.0D * HALF;
        double wx = Math.min(most, Math.abs(world.m00()) * hx + Math.abs(world.m10()) * hy + Math.abs(world.m20()) * hz);
        double wy = Math.abs(world.m01()) * hx + Math.abs(world.m11()) * hy + Math.abs(world.m21()) * hz;
        double wz = Math.min(most, Math.abs(world.m02()) * hx + Math.abs(world.m12()) * hy + Math.abs(world.m22()) * hz);
        wy = Math.min(wy, Math.max(hy, HALF));
        return new AABB(c.x - wx, c.y - wy, c.z - wz, c.x + wx, c.y + wy, c.z + wz);
    }

    /** Gives {@code out} the boxes of one piece that {@code box} overlaps, until it answers false. */
    private static boolean visit(ColossusParts.Posed part, AABB box, Built built, Predicate<AABB> out) {
        if (!part.bounds().intersects(box)) {
            return true;
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        Vector3d p = new Vector3d();
        for (int c = 0; c < 8; c++) {
            part.inverse().transformPosition(p.set((c & 1) == 0 ? box.minX : box.maxX, (c & 2) == 0 ? box.minY : box.maxY,
                    (c & 4) == 0 ? box.minZ : box.maxZ));
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            minZ = Math.min(minZ, p.z);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
            maxZ = Math.max(maxZ, p.z);
        }
        ColossusShape shape = part.shape();
        boolean trunk = part.index() == ColossusParts.BODY;
        int x0 = Mth.floor(minX - 0.5D);
        int x1 = Mth.floor(maxX + 0.5D);
        int y0 = Mth.floor(minY - 0.5D);
        int y1 = Mth.floor(maxY + 0.5D);
        int z0 = Mth.floor(minZ - 0.5D);
        int z1 = Mth.floor(maxZ + 0.5D);
        if (!trunk) {
            x0 = Math.max(x0, shape.minX);
            x1 = Math.min(x1, shape.maxX);
            y0 = Math.max(y0, shape.minY);
            y1 = Math.min(y1, shape.maxY);
            z0 = Math.max(z0, shape.minZ);
            z1 = Math.min(z1, shape.maxZ);
        }
        // (a body is small; a box this great is no body's)
        if ((long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1) > 40_000L) {
            return true;
        }
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    if (shape.solid(x, y, z)) {
                        AABB cell = cell(part.world(), x, y, z, CELL);
                        if (cell.intersects(box) && !out.test(cell)) {
                            return false;
                        }
                    } else if (trunk) {
                        List<AABB> boxes = built.boxes(x, y, z);
                        if (boxes != null) {
                            for (AABB b : boxes) {
                                AABB cell = cell(part.world(), x, y, z, b);
                                if (cell.intersects(box) && !out.test(cell)) {
                                    return false;
                                }
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    /** The boxes of the colossus that {@code box} overlaps, in the world, at {@code time}. */
    public static List<VoxelShape> shapes(double time, AABB box, Built built) {
        List<VoxelShape> out = new ArrayList<>();
        for (ColossusParts.Posed part : ColossusParts.posed(time)) {
            visit(part, box, built, cell -> out.add(Shapes.create(cell)));
        }
        return out;
    }

    /** Whether {@code box} overlaps any of it at {@code time}; the piece it overlaps, or -1. */
    public static int collides(double time, AABB box, Built built) {
        for (ColossusParts.Posed part : ColossusParts.posed(time)) {
            if (!visit(part, box, built, cell -> false)) {
                return part.index();
            }
        }
        return -1;
    }

    /** Whether {@code box} overlaps the piece {@code index} of it at {@code time}. */
    public static boolean touches(double time, AABB box, Built built, int index) {
        return !visit(ColossusParts.posed(time).get(index), box, built, cell -> false);
    }

    /** The piece a body with its feet at {@code at} stands on at {@code time}, or -1. */
    public static int support(double time, Vec3 at, Built built) {
        AABB probe = new AABB(at.x - 0.32D, at.y - 0.75D, at.z - 0.32D, at.x + 0.32D, at.y + 0.08D, at.z + 0.32D);
        int[] best = {-1};
        double[] height = {-Double.MAX_VALUE};
        for (ColossusParts.Posed part : ColossusParts.posed(time)) {
            visit(part, probe, built, cell -> {
                if (cell.maxY <= at.y + 0.62D && cell.maxY > height[0]) {
                    height[0] = cell.maxY;
                    best[0] = part.index();
                }
                return true;
            });
        }
        return best[0];
    }

    /**
     * The piece a body with its feet at {@code at} goes along with: the one it stands on, or the trunk when it is just
     * above the island (jumping, falling onto it) or inside one of its rooms; -1 when it does not ride at all.
     */
    public static int riding(double time, Vec3 at, Built built) {
        int standing = support(time, at, built);
        if (standing >= 0) {
            return standing;
        }
        Vec3 local = ColossusWalk.frame(time).toLocal(at);
        ColossusShape trunk = ColossusParts.shape(ColossusParts.BODY);
        int u = Mth.floor(local.x);
        int v = Mth.floor(local.z);
        if (u < trunk.minX - 1 || u > trunk.maxX + 1 || v < trunk.minZ - 1 || v > trunk.maxZ + 1) {
            return -1;
        }
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                int top = ColossusIsland.top(u + du, v + dv);
                if (top > 0 && local.y < top + HEADROOM && local.y > top - 0.6D) {
                    return ColossusParts.BODY;
                }
            }
        }
        // inside it (a room of the tower, under the temple's dome, over something built): a floor close below
        for (int y = Mth.floor(local.y + 0.1D); y > local.y - 5.0D; y--) {
            if (trunk.solid(u, y - 1, v) || built.boxes(u, y - 1, v) != null) {
                return ColossusParts.BODY;
            }
        }
        return -1;
    }

    /** Where the spot {@code at}, going with the piece {@code part} at the time {@code from}, is at the time {@code to}. */
    public static Vec3 carried(Vec3 at, int part, double from, double to) {
        return ColossusParts.posed(to).get(part).toWorld(ColossusParts.posed(from).get(part).toLocal(at));
    }

    /** How far (degrees, as the game's yaw) the colossus turns between the two times. */
    public static float turned(double from, double to) {
        return (float) Mth.wrapDegrees(Math.toDegrees(ColossusWalk.frame(to).yaw() - ColossusWalk.frame(from).yaw()));
    }

    /**
     * The little way a body only just caught in the edge of a box (which turn with the colossus) is nudged clear of it, or
     * null when it is clear. Kept clear, the game's own collision holds it out; a body left overlapping a box could walk
     * on into it.
     */
    @Nullable
    public static Vec3 settle(double time, AABB box, Built built) {
        AABB at = box;
        for (int again = 0; again < 6; again++) {
            double[] best = null;
            double deepest = 0.0D;
            for (VoxelShape shape : shapes(time, at.deflate(1.0E-4D), built)) {
                AABB cell = shape.bounds();
                // the ways out of this box: to either side along x and z, or up onto it
                double[][] ways = {{cell.maxX - at.minX, 1, 0, 0}, {at.maxX - cell.minX, -1, 0, 0}, {cell.maxZ - at.minZ, 0, 0, 1},
                        {at.maxZ - cell.minZ, 0, 0, -1}, {cell.maxY - at.minY, 0, 1, 0}};
                double[] least = ways[0];
                for (double[] way : ways) {
                    if (way[0] < least[0]) {
                        least = way;
                    }
                }
                if (least[0] > deepest && least[0] <= SNUG) {
                    deepest = least[0];
                    best = least;
                }
            }
            if (best == null) {
                break;
            }
            double far = deepest + 2.0E-3D;
            at = at.move(best[1] * far, best[2] * far, best[3] * far);
        }
        return at == box ? null : new Vec3(at.minX - box.minX, at.minY - box.minY, at.minZ - box.minZ);
    }

    /** The body's box a little drawn in: touching is not being inside. */
    private static AABB core(AABB box) {
        return new AABB(box.minX + 0.1D, box.minY + 0.14D, box.minZ + 0.1D, box.maxX - 0.1D, box.maxY - 0.08D, box.maxZ - 0.1D);
    }

    /**
     * The piece the middle of a body (its {@code box}) is inside of at {@code time}, or -1. Measured in each piece's own
     * cells, so that merely touching a wall, whose boxes turn with the colossus and swell a little as they do, is not
     * being inside it.
     */
    public static int inside(double time, AABB box, Built built) {
        double tall = box.getYsize();
        double middle = (box.minX + box.maxX) * 0.5D;
        double across = (box.minZ + box.maxZ) * 0.5D;
        double[] heights = {box.minY + Math.min(0.45D, tall * 0.5D), box.minY + tall * 0.65D, box.maxY - Math.min(0.3D, tall * 0.3D)};
        Vector3d p = new Vector3d();
        for (ColossusParts.Posed part : ColossusParts.posed(time)) {
            if (!part.bounds().intersects(box)) {
                continue;
            }
            for (double y : heights) {
                part.inverse().transformPosition(p.set(middle, y, across));
                int cx = Mth.floor(p.x);
                int cy = Mth.floor(p.y);
                int cz = Mth.floor(p.z);
                if (part.shape().solid(cx, cy, cz)) {
                    return part.index();
                }
                if (part.index() == ColossusParts.BODY) {
                    List<AABB> boxes = built.boxes(cx, cy, cz);
                    if (boxes != null) {
                        for (AABB b : boxes) {
                            if (b.contains(p.x - cx, p.y - cy, p.z - cz)) {
                                return part.index();
                            }
                        }
                    }
                }
            }
        }
        return -1;
    }

    /**
     * The shortest way out for a body whose {@code box} a piece has moved into at {@code time}: a step up, or away from
     * that piece's middle; null when it is inside nothing.
     */
    @Nullable
    public static Vec3 escape(double time, AABB box, Built built) {
        int part = inside(time, box, built);
        if (part < 0) {
            return null;
        }
        AABB core = core(box);
        ColossusParts.Posed in = ColossusParts.posed(time).get(part);
        Vec3 middle = in.toWorld(0.0D, 0.0D, 0.0D);
        if (part == ColossusParts.BODY || part == ColossusParts.HEAD) {
            middle = ColossusParts.posed(time).get(part).bounds().getCenter();
        }
        Vec3 away = new Vec3(box.getCenter().x - middle.x, 0.0D, box.getCenter().z - middle.z);
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
        for (double d = 0.2D; d <= 90.0D; d += d < 3.0D ? 0.2D : 1.0D) {
            if (d <= 2.4D && collides(time, core.move(0.0D, d, 0.0D), built) < 0) {
                return new Vec3(0.0D, d, 0.0D);
            }
            for (double turn : new double[]{0.0D, 0.8D, -0.8D, 1.6D, -1.6D, 2.4D, -2.4D, Math.PI}) {
                Vec3 way = away.yRot((float) turn).scale(d);
                if (collides(time, core.move(way), built) < 0) {
                    return way;
                }
            }
            if (d > 2.4D && d <= 12.0D && collides(time, core.move(0.0D, d, 0.0D), built) < 0) {
                return new Vec3(0.0D, d, 0.0D);
            }
        }
        return new Vec3(0.0D, in.bounds().maxY - box.minY + 0.1D, 0.0D);
    }
}
