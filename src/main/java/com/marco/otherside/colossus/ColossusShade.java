package com.marco.otherside.colossus;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * 1.79.0: the shade baked into the colossus's faces, from its own cells alone: each corner dimmed by the cells meeting at
 * it, each face by how shut in it is (nooks, the joints between the plates, under the shell), and what its own bulk stands
 * between and the light from above thrown into shadow. (The light is fixed to the colossus: its sky has no sun.)
 */
public final class ColossusShade {

    /** The way to the light, in a piece's own frame. */
    public static final double[] SUN = norm(0.36D, 0.86D, 0.36D);
    /** A corner's brightness by how open it is (0: shut in on both sides, 3: nothing touches it). */
    private static final double[] CORNERS = {0.46D, 0.63D, 0.81D, 1.0D};
    /** The brightness of what lies in a cast shadow. */
    public static final double SHADOW = 0.64D;
    private static final int FAR = 64;

    private static final double[][] AROUND = {{0, 1, 0}, {0.7, 0.7, 0}, {-0.7, 0.7, 0}, {0, 0.7, 0.7}, {0, 0.7, -0.7},
            {0.55, 0.45, 0.55}, {-0.55, 0.45, 0.55}, {0.55, 0.45, -0.55}, {-0.55, 0.45, -0.55}, {0.9, 0.3, 0}, {-0.9, 0.3, 0},
            {0, 0.3, 0.9}, {0, 0.3, -0.9}};
    private static final double[] STEPS = {1.2D, 2.6D, 4.5D, 7.0D, 10.5D};

    private ColossusShade() {
    }

    private static double[] norm(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / l, y / l, z / l};
    }

    /** A number from 0 to 1 of the cell, for a little difference between one block and the next. */
    public static double speckle(int x, int y, int z) {
        return ColossusSculpt.noise(x, y, z, 177);
    }

    /** Whether the cell shuts out the light: leaves, which let it through between them, do not (1.80.0: a crown was black). */
    private static boolean blocks(ColossusShape shape, int x, int y, int z) {
        ColossusMaterial m = shape.get(x, y, z);
        return m != null && m.solid() && m.shape != ColossusMaterial.Shape.LEAVES;
    }

    /** How much the cell dims the light passing through it (leaves a little, a solid not at all let through). */
    private static double dims(ColossusShape shape, int x, int y, int z) {
        ColossusMaterial m = shape.get(x, y, z);
        return m == null || !m.solid() ? 0.0D : m.shape == ColossusMaterial.Shape.LEAVES ? 0.22D : 1.0D;
    }

    /**
     * The dim of the corner ({@code cx}, {@code cy}, {@code cz}: each 0 or 1) of the face {@code d} of a cell, from the
     * two cells beside it and the one across, in the layer the face looks into.
     */
    public static double corner(ColossusShape shape, int x, int y, int z, Direction d, int cx, int cy, int cz) {
        int bx = x + d.getStepX();
        int by = y + d.getStepY();
        int bz = z + d.getStepZ();
        int sx = d.getAxis() == Direction.Axis.X ? 0 : cx * 2 - 1;
        int sy = d.getAxis() == Direction.Axis.Y ? 0 : cy * 2 - 1;
        int sz = d.getAxis() == Direction.Axis.Z ? 0 : cz * 2 - 1;
        boolean one;
        boolean two;
        if (d.getAxis() == Direction.Axis.X) {
            one = blocks(shape, bx, by + sy, bz);
            two = blocks(shape, bx, by, bz + sz);
        } else if (d.getAxis() == Direction.Axis.Y) {
            one = blocks(shape, bx + sx, by, bz);
            two = blocks(shape, bx, by, bz + sz);
        } else {
            one = blocks(shape, bx + sx, by, bz);
            two = blocks(shape, bx, by + sy, bz);
        }
        if (one && two) {
            return CORNERS[0];
        }
        boolean across = blocks(shape, bx + sx, by + sy, bz + sz);
        return CORNERS[3 - (one ? 1 : 0) - (two ? 1 : 0) - (across ? 1 : 0)];
    }

    /** How open the face is to what is round it (0.5: shut in .. 1: open). */
    public static double open(ColossusShape shape, int x, int y, int z, Direction d) {
        double cx = x + 0.5D + d.getStepX() * 0.6D;
        double cy = y + 0.5D + d.getStepY() * 0.6D;
        double cz = z + 0.5D + d.getStepZ() * 0.6D;
        double shut = 0.0D;
        for (double[] a : AROUND) {
            // the rays fan out about the face's own facing
            double dx;
            double dy;
            double dz;
            switch (d) {
                case UP -> {
                    dx = a[0];
                    dy = a[1];
                    dz = a[2];
                }
                case DOWN -> {
                    dx = a[0];
                    dy = -a[1];
                    dz = a[2];
                }
                case EAST, WEST -> {
                    dx = a[1] * d.getStepX();
                    dy = a[0];
                    dz = a[2];
                }
                default -> {
                    dx = a[0];
                    dy = a[2];
                    dz = a[1] * d.getStepZ();
                }
            }
            for (int i = 0; i < STEPS.length; i++) {
                double r = STEPS[i];
                if (blocks(shape, Mth.floor(cx + dx * r), Mth.floor(cy + dy * r), Mth.floor(cz + dz * r))) {
                    shut += 1.0D - i * 0.15D;
                    break;
                }
            }
        }
        double share = shut / AROUND.length;
        // (what looks down gets less of the sky's light besides)
        return (1.0D - 0.46D * share) * (d == Direction.DOWN ? 0.86D : 1.0D);
    }

    /** 1 where the corner of the face sees the light, {@link #SHADOW} where the colossus stands between. */
    public static double sun(ColossusShape shape, int x, int y, int z, Direction d, int cx, int cy, int cz) {
        if (d.getStepX() * SUN[0] + d.getStepY() * SUN[1] + d.getStepZ() * SUN[2] <= 0.0D) {
            return 0.82D;
        }
        // from a little in from the corner, just off the face
        double px = x + 0.5D + (cx - 0.5D) * 0.7D + d.getStepX() * (d.getAxis() == Direction.Axis.X ? 0.7D : 0.0D);
        double py = y + 0.5D + (cy - 0.5D) * 0.7D + d.getStepY() * (d.getAxis() == Direction.Axis.Y ? 0.7D : 0.0D);
        double pz = z + 0.5D + (cz - 0.5D) * 0.7D + d.getStepZ() * (d.getAxis() == Direction.Axis.Z ? 0.7D : 0.0D);
        double through = 1.0D;
        for (double r = 0.6D; r < FAR; r += r < 12.0D ? 0.8D : 1.6D) {
            int ax = Mth.floor(px + SUN[0] * r);
            int ay = Mth.floor(py + SUN[1] * r);
            int az = Mth.floor(pz + SUN[2] * r);
            if (ay > shape.maxY || ax > shape.maxX || az > shape.maxZ) {
                break;
            }
            double dim = dims(shape, ax, ay, az);
            if (dim > 0.0D && !(ax == x && ay == y && az == z)) {
                if (dim >= 1.0D) {
                    // a shadow's edge is softer the farther off what casts it
                    return Math.min(through, SHADOW + (1.0D - SHADOW) * Math.min(0.5D, r / FAR));
                }
                // a crown only dapples it
                through = Math.max(SHADOW, through - dim * (1.0D - SHADOW) * 0.5D);
            }
        }
        return through;
    }
}
