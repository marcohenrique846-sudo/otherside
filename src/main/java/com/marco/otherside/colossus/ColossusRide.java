package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.78.0: standing on the colossus, as plain geometry: what of its island a body bumps into, whether a spot rides on it
 * and where that spot has been carried to a moment later, its climbing roots, and its feet pushing aside whoever is under
 * them. {@link ColossusIsle} lays it onto the world's entities.
 */
public final class ColossusRide {

    /** Half the width of the box each of the island's blocks has in the world (a little over half: they turn with it). */
    private static final double HALF = 0.6D;
    /** How far above the island's ground one still rides along (a jump, a fall from its tower). */
    private static final double HEADROOM = 16.0D;
    /** How near a climbing root (blocks, across) one catches hold of it. */
    public static final double ROOT_REACH = 1.5D;
    /** How far out a foot pushes a body from its middle, and how far above the ground that reaches. */
    public static final double FOOT_RADIUS = 7.5D;
    private static final double FOOT_HEIGHT = 9.0D;

    private ColossusRide() {
    }

    /** Whether {@code box} could touch the island at all, when the colossus is at {@code frame}. */
    public static boolean near(ColossusWalk.Frame frame, AABB box) {
        if (box.maxY < ColossusWalk.GROUND + ColossusIsland.MIN_Y || box.minY > ColossusWalk.GROUND + ColossusIsland.MAX_Y + 1) {
            return false;
        }
        double reach = 66.0D;
        return box.maxX > frame.x() - reach && box.minX < frame.x() + reach && box.maxZ > frame.z() - reach && box.minZ < frame.z() + reach;
    }

    /** The boxes of the island's blocks that {@code box} overlaps, in the world, when the colossus is at {@code frame}. */
    public static List<VoxelShape> shapes(ColossusWalk.Frame frame, AABB box) {
        if (!near(frame, box)) {
            return List.of();
        }
        // the box's corners in the colossus's frame: the cells it can reach
        double minU = Double.MAX_VALUE;
        double maxU = -Double.MAX_VALUE;
        double minV = Double.MAX_VALUE;
        double maxV = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            Vec3 c = frame.toLocal(new Vec3((i & 1) == 0 ? box.minX : box.maxX, box.minY, (i & 2) == 0 ? box.minZ : box.maxZ));
            minU = Math.min(minU, c.x);
            maxU = Math.max(maxU, c.x);
            minV = Math.min(minV, c.z);
            maxV = Math.max(maxV, c.z);
        }
        int u0 = Math.max(ColossusIsland.MIN_U, Mth.floor(minU - 1.0D));
        int u1 = Math.min(ColossusIsland.MAX_U, Mth.floor(maxU + 1.0D));
        int v0 = Math.max(ColossusIsland.MIN_V, Mth.floor(minV - 1.0D));
        int v1 = Math.min(ColossusIsland.MAX_V, Mth.floor(maxV + 1.0D));
        int y0 = Math.max(ColossusIsland.MIN_Y, Mth.floor(box.minY - ColossusWalk.GROUND));
        int y1 = Math.min(ColossusIsland.MAX_Y, Mth.floor(box.maxY - ColossusWalk.GROUND));
        if (u0 > u1 || v0 > v1 || y0 > y1) {
            return List.of();
        }
        List<VoxelShape> out = new ArrayList<>();
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                Vec3 middle = null;
                for (int y = y0; y <= y1; y++) {
                    if (!ColossusIsland.solid(u, y, v)) {
                        continue;
                    }
                    if (middle == null) {
                        middle = frame.toWorld(u + 0.5D, 0.0D, v + 0.5D);
                    }
                    AABB cell = new AABB(middle.x - HALF, ColossusWalk.GROUND + y, middle.z - HALF,
                            middle.x + HALF, ColossusWalk.GROUND + y + 1, middle.z + HALF);
                    if (cell.intersects(box)) {
                        out.add(Shapes.create(cell));
                    }
                }
            }
        }
        return out;
    }

    /** The climbing root a body at {@code at} (its feet) has hold of, or null. */
    @Nullable
    public static ColossusIsland.Root root(ColossusWalk.Frame frame, Vec3 at) {
        Vec3 local = frame.toLocal(at);
        for (ColossusIsland.Root root : ColossusIsland.ROOTS) {
            if (local.y > -1.0D && local.y < root.top() + 0.6D
                    && Mth.square(local.x - root.u()) + Mth.square(local.z - root.v()) < ROOT_REACH * ROOT_REACH) {
                return root;
            }
        }
        return null;
    }

    /** Whether a body with its feet at {@code at} goes along with the colossus: on its island (or just over it). */
    public static boolean riding(ColossusWalk.Frame frame, Vec3 at) {
        Vec3 local = frame.toLocal(at);
        int u = Mth.floor(local.x);
        int v = Mth.floor(local.z);
        if (u >= ColossusIsland.MIN_U - 1 && u <= ColossusIsland.MAX_U + 1 && v >= ColossusIsland.MIN_V - 1 && v <= ColossusIsland.MAX_V + 1) {
            // on the surface of this column or one beside it (a body is wider than a point), or inside the island
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    int top = ColossusIsland.top(u + du, v + dv);
                    if (top > 0 && local.y < top + HEADROOM && local.y > top - 0.6D) {
                        return true;
                    }
                }
            }
            // inside it (a room of the tower, under the shrine's dome, a ledge): the ground below it near by
            for (int y = Mth.floor(local.y + 0.1D); y > local.y - 4.0D; y--) {
                if (ColossusIsland.solid(u, y - 1, v)) {
                    return true;
                }
            }
        }
        return root(frame, at) != null;
    }

    /** Where the spot {@code at}, riding the colossus at the time {@code from}, is at the time {@code to}. */
    public static Vec3 carried(Vec3 at, double from, double to) {
        return ColossusWalk.frame(to).toWorld(ColossusWalk.frame(from).toLocal(at));
    }

    /** How far (degrees, as the game's yaw) the colossus turns between the two times. */
    public static float turned(double from, double to) {
        return (float) Mth.wrapDegrees(Math.toDegrees(ColossusWalk.frame(to).yaw() - ColossusWalk.frame(from).yaw()));
    }

    /** Where a body at {@code at} is pushed to by a foot standing or coming down on it, or null when none is near. */
    @Nullable
    public static Vec3 pushed(double time, Vec3 at) {
        if (at.y > ColossusWalk.GROUND + FOOT_HEIGHT || at.y < ColossusWalk.GROUND - 4.0D) {
            return null;
        }
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            Vec3 foot = ColossusWalk.foot(leg, time);
            if (at.y + 1.8D < foot.y || at.y > foot.y + FOOT_HEIGHT) {
                continue;
            }
            double dx = at.x - foot.x;
            double dz = at.z - foot.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < FOOT_RADIUS) {
                double k = d < 1.0E-3D ? 0.0D : FOOT_RADIUS / d;
                return d < 1.0E-3D ? at.add(FOOT_RADIUS, 0.0D, 0.0D) : new Vec3(foot.x + dx * k, at.y, foot.z + dz * k);
            }
        }
        return null;
    }
}
