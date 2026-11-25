package com.marco.otherside.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.61.0: the geometry of Building's shapes, after the Effortless Building mod. The caster marks a shape with a few
 * taps of the cast key: the first on the block looked at, the next where the look meets a line or a plane through the
 * corner before (so a wall or a floor can be dragged out in the air), and for the shapes with a height a last one up or
 * down a vertical line. Pure maths shared by the client (the ghost preview) and the server (what is built), with the
 * options (filled, hollow, skeleton) and the modifiers (mirrors, radial mirror, array).
 */
public final class BuildShapes {

    /** How far a corner can be from the one before, on each axis. */
    public static final int MAX_SPAN = 64;
    /** How far from the caster's eyes a corner can be marked. */
    public static final double REACH = Building.RANGE;

    /** How a shape is filled. */
    public enum Fill {
        FULL("full"), HOLLOW("hollow"), SKELETON("skeleton");

        public final String id;

        Fill(String id) {
            this.id = id;
        }

        public String nameKey() {
            return "build.otherside.fill." + this.id;
        }

        public static Fill byIndex(int i) {
            return i >= 0 && i < values().length ? values()[i] : FULL;
        }
    }

    /** What the shape does: builds with the block in hand, or digs. */
    public enum Action {
        BUILD("build"), DIG("dig");

        public final String id;

        Action(String id) {
            this.id = id;
        }

        public String nameKey() {
            return "build.otherside.action." + this.id;
        }

        public static Action byIndex(int i) {
            return i >= 0 && i < values().length ? values()[i] : BUILD;
        }
    }

    /** What building may cover: only air (and plants), air and blocks, or only blocks (a swap). */
    public enum Replace {
        AIR("air"), ALL("all"), BLOCKS("blocks");

        public final String id;

        Replace(String id) {
            this.id = id;
        }

        public String nameKey() {
            return "build.otherside.replace." + this.id;
        }

        public static Replace byIndex(int i) {
            return i >= 0 && i < values().length ? values()[i] : AIR;
        }
    }

    /**
     * The modifiers, round {@code center}: a mirror across x and / or z (through the centre block), a radial mirror (four
     * copies a quarter turn apart) and an array ({@code array} copies in all, side by side along {@code arrayDir}).
     */
    public record Modifiers(boolean mirrorX, boolean mirrorZ, boolean radial, int array, BlockPos center, Direction arrayDir) {
        public static final Modifiers NONE = new Modifiers(false, false, false, 1, BlockPos.ZERO, Direction.NORTH);
        public static final int MAX_ARRAY = 4;

        public boolean any() {
            return this.mirrorX || this.mirrorZ || this.radial || this.array > 1;
        }

        public Modifiers {
            array = Mth.clamp(array, 1, MAX_ARRAY);
            if (arrayDir.getAxis().isVertical()) {
                arrayDir = Direction.NORTH;
            }
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeBoolean(this.mirrorX);
            buf.writeBoolean(this.mirrorZ);
            buf.writeBoolean(this.radial);
            buf.writeVarInt(this.array);
            buf.writeBlockPos(this.center);
            buf.writeVarInt(this.arrayDir.get3DDataValue());
        }

        public static Modifiers read(FriendlyByteBuf buf) {
            return new Modifiers(buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readBlockPos(),
                    Direction.from3DDataValue(buf.readVarInt()));
        }
    }

    private BuildShapes() {
    }

    // ---------------------------------------------------------------------
    // Marking the corners

    /**
     * The corner tap number {@code click} would mark for {@code shape} (null: none, the look meets nothing near enough).
     *
     * @param marked the corners marked so far ({@code click} of them)
     * @param hit    the block looked at (for the first tap), or null
     * @param dig    digging: the first corner is the block looked at, not the one against its face
     */
    @Nullable
    public static BlockPos pick(Building.Shape shape, int click, List<BlockPos> marked, Vec3 eye, Vec3 look, @Nullable BlockHitResult hit,
                                boolean dig, boolean replaceable) {
        if (click == 0) {
            if (hit == null) {
                return null;
            }
            return dig || replaceable ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        }
        BlockPos from = marked.get(click - 1);
        BlockPos p;
        if (click == 2) {
            p = onVertical(from, eye, look); // the height
        } else {
            p = switch (shape) {
                case LINE -> onAxis(from, eye, look);
                case WALL -> onWallPlane(from, eye, look);
                default -> onFloorPlane(from, eye, look);
            };
        }
        if (p == null) {
            return null;
        }
        // never too far from the corner before
        return new BlockPos(Mth.clamp(p.getX(), from.getX() - MAX_SPAN, from.getX() + MAX_SPAN),
                Mth.clamp(p.getY(), from.getY() - MAX_SPAN, from.getY() + MAX_SPAN),
                Mth.clamp(p.getZ(), from.getZ() - MAX_SPAN, from.getZ() + MAX_SPAN));
    }

    /** Where the look ray crosses the plane through {@code at}'s centre with normal {@code axis} (t: how far along). */
    @Nullable
    private static Vec3 plane(BlockPos at, Direction.Axis axis, Vec3 eye, Vec3 look) {
        double c = Vec3.atCenterOf(at).get(axis);
        double d = look.get(axis);
        if (Math.abs(d) < 1.0E-4D) {
            return null;
        }
        double t = (c - eye.get(axis)) / d;
        if (t <= 0.0D || t > REACH * 3.0D) {
            return null;
        }
        return eye.add(look.scale(t));
    }

    @Nullable
    private static BlockPos onFloorPlane(BlockPos from, Vec3 eye, Vec3 look) {
        Vec3 v = plane(from, Direction.Axis.Y, eye, look);
        return v == null ? null : new BlockPos(Mth.floor(v.x), from.getY(), Mth.floor(v.z));
    }

    /** A wall: the vertical plane (along x or along z) through the corner that the look meets nearest. */
    @Nullable
    private static BlockPos onWallPlane(BlockPos from, Vec3 eye, Vec3 look) {
        Vec3 a = plane(from, Direction.Axis.X, eye, look);
        Vec3 b = plane(from, Direction.Axis.Z, eye, look);
        Vec3 best = a == null ? b : b == null ? a : (a.distanceToSqr(eye) <= b.distanceToSqr(eye) ? a : b);
        if (best == null) {
            return null;
        }
        boolean alongZ = best == a; // on the plane x = const the wall runs along z
        return alongZ ? new BlockPos(from.getX(), Mth.floor(best.y), Mth.floor(best.z)) : new BlockPos(Mth.floor(best.x), Mth.floor(best.y), from.getZ());
    }

    /** A line: the axis through the corner (x, y or z) that passes nearest the look. */
    @Nullable
    private static BlockPos onAxis(BlockPos from, Vec3 eye, Vec3 look) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (Direction.Axis axis : Direction.Axis.values()) {
            Vec3 dir = new Vec3(axis == Direction.Axis.X ? 1 : 0, axis == Direction.Axis.Y ? 1 : 0, axis == Direction.Axis.Z ? 1 : 0);
            double[] st = closest(Vec3.atCenterOf(from), dir, eye, look);
            if (st == null) {
                continue;
            }
            Vec3 onLine = Vec3.atCenterOf(from).add(dir.scale(st[0]));
            double dist = onLine.distanceTo(eye.add(look.scale(st[1])));
            if (dist < bestDist) {
                bestDist = dist;
                best = BlockPos.containing(onLine);
            }
        }
        return best;
    }

    /** The height: up or down the vertical line through the corner, where it passes nearest the look. */
    @Nullable
    private static BlockPos onVertical(BlockPos from, Vec3 eye, Vec3 look) {
        double[] st = closest(Vec3.atCenterOf(from), new Vec3(0.0D, 1.0D, 0.0D), eye, look);
        if (st == null) {
            return null;
        }
        return new BlockPos(from.getX(), Mth.floor(Vec3.atCenterOf(from).y + st[0]), from.getZ());
    }

    /**
     * The closest points of the line {@code a + s u} and the ray {@code e + t d} (both directions unit length): {s, t},
     * or null when they run side by side or the nearest point is behind the eye.
     */
    @Nullable
    static double[] closest(Vec3 a, Vec3 u, Vec3 e, Vec3 d) {
        Vec3 w = a.subtract(e);
        double b = u.dot(d);
        double denom = 1.0D - b * b;
        if (denom < 1.0E-5D) {
            return null;
        }
        double du = u.dot(w);
        double dd = d.dot(w);
        double s = (b * dd - du) / denom;
        double t = (dd - b * du) / denom;
        if (t <= 0.0D) {
            return null;
        }
        return new double[]{s, t};
    }

    // ---------------------------------------------------------------------
    // The shapes

    /** The blocks of {@code shape} through {@code c} (all its corners), bottom first, nearest the first corner first. */
    public static List<BlockPos> positions(Building.Shape shape, Fill fill, List<BlockPos> c) {
        Set<BlockPos> out = new LinkedHashSet<>();
        if (c.size() < shape.clicks || c.isEmpty() || volume(shape, c) > MAX_VOLUME) {
            return new ArrayList<>();
        }
        BlockPos p0 = c.get(0);
        switch (shape) {
            case SINGLE -> out.add(p0);
            case LINE, WALL, FLOOR -> box(out, p0, c.get(1), shape == Building.Shape.LINE ? Fill.FULL : fill);
            case CUBE -> box(out, p0, top(c), fill);
            case DIAGONAL_LINE -> line(out, p0, top(c));
            case DIAGONAL_WALL -> {
                List<BlockPos> base = new ArrayList<>();
                BlockPos p1 = c.get(1);
                Set<BlockPos> flat = new LinkedHashSet<>();
                line(flat, p0, new BlockPos(p1.getX(), p0.getY(), p1.getZ()));
                base.addAll(flat);
                int y0 = Math.min(p0.getY(), c.get(2).getY());
                int y1 = Math.max(p0.getY(), c.get(2).getY());
                for (int y = y0; y <= y1; y++) {
                    for (BlockPos b : base) {
                        if (fill == Fill.FULL || y == y0 || y == y1 || b.equals(base.get(0)) || b.equals(base.get(base.size() - 1))) {
                            out.add(new BlockPos(b.getX(), y, b.getZ()));
                        }
                    }
                }
            }
            case SLOPE -> {
                BlockPos p1 = c.get(1);
                int h = c.get(2).getY() - p0.getY();
                boolean alongX = Math.abs(p1.getX() - p0.getX()) >= Math.abs(p1.getZ() - p0.getZ());
                int len = alongX ? Math.abs(p1.getX() - p0.getX()) : Math.abs(p1.getZ() - p0.getZ());
                for (int x = Math.min(p0.getX(), p1.getX()); x <= Math.max(p0.getX(), p1.getX()); x++) {
                    for (int z = Math.min(p0.getZ(), p1.getZ()); z <= Math.max(p0.getZ(), p1.getZ()); z++) {
                        int along = alongX ? Math.abs(x - p0.getX()) : Math.abs(z - p0.getZ());
                        int y = p0.getY() + (len == 0 ? h : Math.round(h * along / (float) len));
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
            case CIRCLE -> ellipse(out, p0, c.get(1), p0.getY(), p0.getY(), fill);
            case CYLINDER -> ellipse(out, p0, c.get(1), Math.min(p0.getY(), c.get(2).getY()), Math.max(p0.getY(), c.get(2).getY()), fill);
            case SPHERE -> sphere(out, p0, c.get(1), c.get(2), fill);
            default -> {
            }
        }
        List<BlockPos> list = new ArrayList<>(out);
        list.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(p -> p.distManhattan(p0)));
        return list;
    }

    /** The second corner moved to the height of the third (cube, diagonal line). */
    private static BlockPos top(List<BlockPos> c) {
        return new BlockPos(c.get(1).getX(), c.get(2).getY(), c.get(1).getZ());
    }

    /** A box: full, hollow (its outer faces; a frame for a flat one) or a skeleton (its edges). */
    static void box(Set<BlockPos> out, BlockPos a, BlockPos b, Fill fill) {
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int y0 = Math.min(a.getY(), b.getY()), y1 = Math.max(a.getY(), b.getY());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        int dims = (x1 > x0 ? 1 : 0) + (y1 > y0 ? 1 : 0) + (z1 > z0 ? 1 : 0);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    int edges = (x1 > x0 && (x == x0 || x == x1) ? 1 : 0) + (y1 > y0 && (y == y0 || y == y1) ? 1 : 0)
                            + (z1 > z0 && (z == z0 || z == z1) ? 1 : 0);
                    boolean keep = switch (fill) {
                        case FULL -> true;
                        case HOLLOW -> dims <= 1 || edges >= 1;
                        case SKELETON -> dims <= 1 || edges >= dims - 1;
                    };
                    if (keep) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
    }

    /** A straight line of blocks from {@code a} to {@code b}, both ends in. */
    static void line(Set<BlockPos> out, BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX(), dy = b.getY() - a.getY(), dz = b.getZ() - a.getZ();
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        for (int i = 0; i <= steps; i++) {
            double f = steps == 0 ? 0.0D : i / (double) steps;
            out.add(new BlockPos(a.getX() + (int) Math.round(dx * f), a.getY() + (int) Math.round(dy * f), a.getZ() + (int) Math.round(dz * f)));
        }
    }

    private static double[] radii(BlockPos center, BlockPos edge) {
        double rx = Math.abs(edge.getX() - center.getX());
        double rz = Math.abs(edge.getZ() - center.getZ());
        // dragged straight along one axis: a round circle
        if (rx == 0.0D || rz == 0.0D) {
            rx = rz = Math.max(rx, rz);
        }
        return new double[]{rx + 0.5D, rz + 0.5D};
    }

    private static boolean inEllipse(double dx, double dz, double[] r) {
        return (dx * dx) / (r[0] * r[0]) + (dz * dz) / (r[1] * r[1]) <= 1.0D;
    }

    /** A circle (an ellipse) round {@code center} out to {@code edge}, from y0 to y1; hollow: only its rim. */
    static void ellipse(Set<BlockPos> out, BlockPos center, BlockPos edge, int y0, int y1, Fill fill) {
        double[] r = radii(center, edge);
        int rx = (int) Math.ceil(r[0]), rz = (int) Math.ceil(r[1]);
        for (int y = y0; y <= y1; y++) {
            for (int dx = -rx; dx <= rx; dx++) {
                for (int dz = -rz; dz <= rz; dz++) {
                    if (!inEllipse(dx, dz, r)) {
                        continue;
                    }
                    boolean rim = !inEllipse(dx + 1, dz, r) || !inEllipse(dx - 1, dz, r) || !inEllipse(dx, dz + 1, r) || !inEllipse(dx, dz - 1, r);
                    if (fill == Fill.FULL || rim) {
                        out.add(new BlockPos(center.getX() + dx, y, center.getZ() + dz));
                    }
                }
            }
        }
    }

    /** A sphere (an ellipsoid) round {@code center}: as wide as the circle to {@code edge}, as tall as {@code height} is above or below. */
    static void sphere(Set<BlockPos> out, BlockPos center, BlockPos edge, BlockPos height, Fill fill) {
        double[] r = radii(center, edge);
        double ry = Math.abs(height.getY() - center.getY());
        ry = (ry == 0.0D ? Math.min(r[0], r[1]) - 0.5D : ry) + 0.5D;
        int rx = (int) Math.ceil(r[0]), rz = (int) Math.ceil(r[1]), iy = (int) Math.ceil(ry);
        for (int dy = -iy; dy <= iy; dy++) {
            for (int dx = -rx; dx <= rx; dx++) {
                for (int dz = -rz; dz <= rz; dz++) {
                    if (!inSphere(dx, dy, dz, r, ry)) {
                        continue;
                    }
                    boolean shell = !inSphere(dx + 1, dy, dz, r, ry) || !inSphere(dx - 1, dy, dz, r, ry) || !inSphere(dx, dy + 1, dz, r, ry)
                            || !inSphere(dx, dy - 1, dz, r, ry) || !inSphere(dx, dy, dz + 1, r, ry) || !inSphere(dx, dy, dz - 1, r, ry);
                    if (fill == Fill.FULL || shell) {
                        out.add(center.offset(dx, dy, dz));
                    }
                }
            }
        }
    }

    private static boolean inSphere(double dx, double dy, double dz, double[] r, double ry) {
        return (dx * dx) / (r[0] * r[0]) + (dy * dy) / (ry * ry) + (dz * dz) / (r[1] * r[1]) <= 1.0D;
    }

    // ---------------------------------------------------------------------
    // Modifiers

    /** {@code shape} with the modifiers: the array first, then the mirrors, then the radial mirror; no block twice. */
    public static List<BlockPos> apply(List<BlockPos> shape, Modifiers m) {
        if (!m.any() || shape.isEmpty()) {
            return shape;
        }
        List<BlockPos> all = new ArrayList<>(shape);
        if (m.array > 1) {
            Direction.Axis axis = m.arrayDir.getAxis();
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (BlockPos p : shape) {
                lo = Math.min(lo, p.get(axis));
                hi = Math.max(hi, p.get(axis));
            }
            int step = hi - lo + 1;
            List<BlockPos> copies = new ArrayList<>();
            for (int i = 1; i < m.array; i++) {
                for (BlockPos p : shape) {
                    copies.add(p.relative(m.arrayDir, step * i));
                }
            }
            all.addAll(copies);
        }
        BlockPos c = m.center;
        if (m.mirrorX) {
            int n = all.size();
            for (int i = 0; i < n; i++) {
                BlockPos p = all.get(i);
                all.add(new BlockPos(2 * c.getX() - p.getX(), p.getY(), p.getZ()));
            }
        }
        if (m.mirrorZ) {
            int n = all.size();
            for (int i = 0; i < n; i++) {
                BlockPos p = all.get(i);
                all.add(new BlockPos(p.getX(), p.getY(), 2 * c.getZ() - p.getZ()));
            }
        }
        if (m.radial) {
            int n = all.size();
            for (int i = 0; i < n; i++) {
                BlockPos p = all.get(i);
                int dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ();
                all.add(new BlockPos(c.getX() - dz, p.getY(), c.getZ() + dx));
                all.add(new BlockPos(c.getX() - dx, p.getY(), c.getZ() - dz));
                all.add(new BlockPos(c.getX() + dz, p.getY(), c.getZ() - dx));
            }
        }
        return new ArrayList<>(new LinkedHashSet<>(all));
    }

    /** The size of the box round {@code blocks}: {x, y, z}. */
    public static int[] size(List<BlockPos> blocks) {
        if (blocks.isEmpty()) {
            return new int[]{0, 0, 0};
        }
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (BlockPos p : blocks) {
            x0 = Math.min(x0, p.getX());
            y0 = Math.min(y0, p.getY());
            z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX());
            y1 = Math.max(y1, p.getY());
            z1 = Math.max(z1, p.getZ());
        }
        return new int[]{x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1};
    }

    /** The most room a shape may span (its box, before the modifiers): bigger ones are not even worked out. */
    public static final long MAX_VOLUME = 150_000L;

    /** The room {@code shape} through {@code c} spans (its box), to refuse a huge one before working its blocks out. */
    public static long volume(Building.Shape shape, List<BlockPos> c) {
        if (c.size() < shape.clicks || c.isEmpty()) {
            return 0L;
        }
        BlockPos p0 = c.get(0);
        return switch (shape) {
            case CIRCLE, CYLINDER, SPHERE -> {
                double[] r = radii(p0, c.get(1));
                long tall = shape == Building.Shape.CIRCLE ? 1L : Math.abs(c.get(2).getY() - p0.getY()) * (shape == Building.Shape.SPHERE ? 2L : 1L) + 1L;
                if (shape == Building.Shape.SPHERE && tall == 1L) {
                    tall = (long) (2.0D * Math.min(r[0], r[1])) + 1L;
                }
                yield (long) (2.0D * r[0] + 1.0D) * (long) (2.0D * r[1] + 1.0D) * tall;
            }
            default -> {
                int x0 = p0.getX(), x1 = x0, y0 = p0.getY(), y1 = y0, z0 = p0.getZ(), z1 = z0;
                for (BlockPos p : c) {
                    x0 = Math.min(x0, p.getX());
                    x1 = Math.max(x1, p.getX());
                    y0 = Math.min(y0, p.getY());
                    y1 = Math.max(y1, p.getY());
                    z0 = Math.min(z0, p.getZ());
                    z1 = Math.max(z1, p.getZ());
                }
                yield (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1);
            }
        };
    }
}
