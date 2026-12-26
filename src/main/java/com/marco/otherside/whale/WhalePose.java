package com.marco.otherside.whale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * 1.92.0: how the humpback whale lies in the world at one moment, as plain geometry: the frame of each stiff piece of her
 * (head, trunk, rear, tail, flukes) and the boxes of her body in them. The model is bent by the same figures
 * ({@link #bend}), so what is drawn is what one stands on.
 * <p>
 * A piece's own space is Blockbench's (blockbench/humpback_whale.bbmodel): one unit a texel, the front at -z, the belly at y = 0.
 */
public final class WhalePose {

    /** How many times larger than its texels (sixteenths of a block) she is. */
    public static final float SCALE = 3.0F;
    /** Blocks a unit. */
    public static final double UNIT = SCALE / 16.0D;
    /** The height (units) she tilts about, in the middle of her trunk. */
    public static final double MIDDLE = 7.0D;
    /** Where her back is (units) above her position. */
    public static final double BACK = 15.0D;

    public static final int HEAD = 0;
    public static final int TRUNK = 1;
    public static final int REAR = 2;
    public static final int TAIL = 3;
    public static final int TIP = 4;
    public static final int FLUKES = 5;
    public static final int PIECES = 6;

    /** Of each piece: the piece it hangs on, its joint (y, z) and how it is turned at rest (degrees), as in Blockbench. */
    private static final int[] PARENT = {TRUNK, -1, TRUNK, REAR, TAIL, TIP};
    private static final double[][] JOINT = {{7.0D, -14.0D}, {7.0D, 0.0D}, {8.0D, 14.0D}, {8.0D, 27.0D}, {8.5D, 35.0D}, {7.5D, 40.0D}};
    private static final double[] REST = {0.0D, 0.0D, 0.0D, 5.0D, 3.0D, -3.0D};
    /** The swimming wave: how far (degrees) each piece swings, and how far behind the trunk it is. */
    private static final double[][] WAVE = {{1.6D, -0.7D}, {0.0D, 0.0D}, {4.0D, 0.9D}, {8.0D, 1.6D}, {9.0D, 2.1D}, {17.0D, 2.8D}};
    /** How much of a turn each piece takes up. */
    private static final double[] TURN = {-0.35D, 0.0D, 0.3D, 0.45D, 0.5D, 0.3D};
    /** The order that has every piece after the one it hangs on. */
    private static final int[] ORDER = {TRUNK, HEAD, REAR, TAIL, TIP, FLUKES};

    /** A box of her body, in units of its piece. */
    public record Box(int piece, double x0, double y0, double z0, double x1, double y1, double z1) {
    }

    /** What of her is solid (her flippers and the fin on her back are not). */
    public static final Box[] BODY = {
            new Box(HEAD, -6.5D, 4.0D, -40.0D, 6.5D, 12.0D, -22.0D),
            new Box(HEAD, -5.5D, 4.0D, -39.0D, 5.5D, 14.0D, -22.0D),
            new Box(HEAD, -7.0D, 0.0D, -22.0D, 7.0D, 14.0D, -14.0D),
            new Box(TRUNK, -7.5D, 0.0D, -14.0D, 7.5D, 15.0D, 14.0D),
            new Box(REAR, -5.5D, 2.0D, 14.0D, 5.5D, 14.0D, 27.0D),
            new Box(TAIL, -3.5D, 4.0D, 27.0D, 3.5D, 12.0D, 35.0D),
            new Box(TIP, -2.5D, 5.0D, 35.0D, 2.5D, 12.0D, 41.0D),
            new Box(FLUKES, -9.0D, 6.8D, 40.0D, 9.0D, 8.2D, 47.0D)};

    /** Piece space (units) to the world, and back. */
    public final Matrix4d[] world = new Matrix4d[PIECES];
    public final Matrix4d[] local = new Matrix4d[PIECES];
    /** All of her. */
    public final AABB bounds;
    public final double yaw;

    /**
     * @param yaw    the way she heads (degrees, the game's)
     * @param pitch  how far her head is up (degrees)
     * @param phase  where in her stroke she is (radians)
     * @param much   how hard she swims (0..1)
     * @param turn   how sharply she turns (degrees a tick)
     */
    public WhalePose(double x, double y, double z, double yaw, double pitch, double phase, double much, double turn) {
        this.yaw = yaw;
        Matrix4d root = new Matrix4d().translate(x, y, z).rotateY(Math.toRadians(180.0D - yaw)).scale(UNIT)
                .translate(0.0D, MIDDLE + bob(phase, much), 0.0D).rotateX(Math.toRadians(pitch)).translate(0.0D, -MIDDLE, 0.0D);
        for (int piece : ORDER) {
            Matrix4d m = new Matrix4d(PARENT[piece] < 0 ? root : this.world[PARENT[piece]]);
            if (PARENT[piece] >= 0) {
                m.translate(0.0D, JOINT[piece][0], JOINT[piece][1]).rotateY(Math.toRadians(sway(piece, turn)))
                        .rotateX(Math.toRadians(REST[piece] + bend(piece, phase, much))).translate(0.0D, -JOINT[piece][0], -JOINT[piece][1]);
            }
            this.world[piece] = m;
            this.local[piece] = new Matrix4d(m).invert();
        }
        AABB all = null;
        for (Box b : BODY) {
            AABB one = bounds(b);
            all = all == null ? one : all.minmax(one);
        }
        this.bounds = all;
    }

    /** How far (degrees, about x, as in Blockbench) the stroke bends a piece at its joint. */
    public static double bend(int piece, double phase, double much) {
        return Math.sin(phase - WAVE[piece][1]) * WAVE[piece][0] * much;
    }

    /** How far (degrees, about y, as in Blockbench) turning bends a piece at its joint. */
    public static double sway(int piece, double turn) {
        return Mth.clamp(turn * 12.0D, -14.0D, 14.0D) * TURN[piece];
    }

    /** How far (units) the stroke lifts all of her. */
    public static double bob(double phase, double much) {
        return Math.sin(phase) * 0.8D * much;
    }

    public Vec3 at(int piece, double x, double y, double z) {
        Vector3d p = this.world[piece].transformPosition(new Vector3d(x, y, z));
        return new Vec3(p.x, p.y, p.z);
    }

    public Vector3d in(int piece, Vec3 at) {
        return this.local[piece].transformPosition(new Vector3d(at.x, at.y, at.z));
    }

    public AABB bounds(Box b) {
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE;
        double x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (int c = 0; c < 8; c++) {
            Vec3 p = at(b.piece, (c & 1) == 0 ? b.x0 : b.x1, (c & 2) == 0 ? b.y0 : b.y1, (c & 4) == 0 ? b.z0 : b.z1);
            x0 = Math.min(x0, p.x);
            y0 = Math.min(y0, p.y);
            z0 = Math.min(z0, p.z);
            x1 = Math.max(x1, p.x);
            y1 = Math.max(y1, p.y);
            z1 = Math.max(z1, p.z);
        }
        return new AABB(x0, y0, z0, x1, y1, z1);
    }

    /** The blowhole. */
    public Vec3 blowhole() {
        return at(HEAD, 0.0D, 15.2D, -21.0D);
    }
}
