package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.79.0: the whole colossus as rigid pieces and where each is at a moment: its trunk (with the island), its head turning
 * on the neck, its swaying tail, four legs bent from hip to foot, and the rocks floating about it. All of it follows from
 * the world's clock, so what the client draws is exactly what both sides bump into: every piece of it is solid.
 */
public final class ColossusParts {

    public static final int BODY = 0;
    public static final int HEAD = 1;
    public static final int TAIL = 2;
    /** The first leg's thigh; each leg is three pieces in a row (thigh, shin, foot). */
    public static final int LEGS = 3;
    /** The first floating rock, and how many there are. */
    public static final int ROCKS = LEGS + 12;
    public static final int ROCK_COUNT = 12;
    /** (1.81.0) The two eyelids (the +x eye's, then the other's): plates that swing down over the eyes. */
    public static final int LIDS = ROCKS + ROCK_COUNT;
    public static final int COUNT = LIDS + 2;
    /** Ticks from one blink to the next, and how long each part of it lasts: slow, as a great beast's. */
    private static final double BLINK_EVERY = 260.0D;
    private static final double BLINK_CLOSING = 18.0D;
    private static final double BLINK_SHUT = 8.0D;
    private static final double BLINK_OPENING = 22.0D;

    /** Where the neck and the tail are rooted, in the colossus's frame. */
    public static final Vec3 NECK = new Vec3(0.0D, 92.0D, 74.0D);
    public static final Vec3 TAIL_ROOT = new Vec3(0.0D, 88.0D, -130.0D);
    /** The lengths of the two bones of a leg, and how high the ankle is over the sole. */
    public static final double THIGH = 42.0D;
    public static final double SHIN = 42.0D;
    public static final double ANKLE = 12.0D;

    /** One piece where it stands: {@code world} takes its own cells to the world, {@code inverse} the other way. */
    public record Posed(int index, ColossusShape shape, Matrix4d world, Matrix4d inverse, AABB bounds) {

        public Vec3 toWorld(double x, double y, double z) {
            Vector3d p = this.world.transformPosition(new Vector3d(x, y, z));
            return new Vec3(p.x, p.y, p.z);
        }

        public Vec3 toWorld(Vec3 local) {
            return this.toWorld(local.x, local.y, local.z);
        }

        public Vec3 toLocal(Vec3 at) {
            Vector3d p = this.inverse.transformPosition(new Vector3d(at.x, at.y, at.z));
            return new Vec3(p.x, p.y, p.z);
        }
    }

    private static ColossusShape[] shapes;
    private static final Map<Double, List<Posed>> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Double, List<Posed>> eldest) {
            return this.size() > 12;
        }
    };

    private ColossusParts() {
    }

    /** The shape of the piece {@code index} (sculpted once, the first time any is asked for). */
    public static ColossusShape shape(int index) {
        return shapes()[index];
    }

    private static synchronized ColossusShape[] shapes() {
        if (shapes == null) {
            ColossusShape[] made = new ColossusShape[COUNT];
            made[BODY] = ColossusIsland.shape();
            made[HEAD] = ColossusAnatomy.head();
            made[TAIL] = ColossusAnatomy.tail();
            ColossusShape thigh = ColossusAnatomy.thigh();
            ColossusShape shin = ColossusAnatomy.shin();
            ColossusShape foot = ColossusAnatomy.foot();
            for (int leg = 0; leg < 4; leg++) {
                made[LEGS + leg * 3] = thigh;
                made[LEGS + leg * 3 + 1] = shin;
                made[LEGS + leg * 3 + 2] = foot;
            }
            // (1.80.0) one leg is climbed: its pieces are its own, with the rungs of the parkour
            ColossusShape climbed = ColossusAnatomy.thigh();
            ColossusShape climbedShin = ColossusAnatomy.shin();
            ColossusShape climbedFoot = ColossusAnatomy.foot();
            ColossusParkour.build(climbed, climbedShin, climbedFoot);
            made[ColossusParkour.thigh()] = climbed;
            made[ColossusParkour.thigh() + 1] = climbedShin;
            made[ColossusParkour.thigh() + 2] = climbedFoot;
            ColossusShape[] rocks = {ColossusAnatomy.rock(5, 179_010L), ColossusAnatomy.rock(7, 179_011L), ColossusAnatomy.rock(9, 179_012L)};
            for (int i = 0; i < ROCK_COUNT; i++) {
                made[ROCKS + i] = rocks[i % rocks.length];
            }
            ColossusShape lid = ColossusAnatomy.lid();
            made[LIDS] = lid;
            made[LIDS + 1] = lid;
            shapes = made;
        }
        return shapes;
    }

    /** How shut the eyes are at {@code time}: 0 open, 1 shut (a slow blink every few seconds). */
    public static double blink(double time) {
        double t = Math.floorMod((long) Math.floor(time), (long) BLINK_EVERY) + (time - Math.floor(time));
        double closed;
        if (t < BLINK_CLOSING) {
            closed = t / BLINK_CLOSING;
        } else if (t < BLINK_CLOSING + BLINK_SHUT) {
            closed = 1.0D;
        } else if (t < BLINK_CLOSING + BLINK_SHUT + BLINK_OPENING) {
            closed = 1.0D - (t - BLINK_CLOSING - BLINK_SHUT) / BLINK_OPENING;
        } else {
            closed = 0.0D;
        }
        // (eased at both ends, as a lid is)
        return closed * closed * (3.0D - 2.0D * closed);
    }

    /** The eyes in the world at {@code time}. */
    public static Vec3[] eyes(double time) {
        Posed head = posed(time).get(HEAD);
        Vec3 eye = ColossusAnatomy.EYE;
        return new Vec3[]{head.toWorld(eye.x, eye.y, eye.z + 9.0D), head.toWorld(-eye.x, eye.y, eye.z + 9.0D)};
    }

    /** Where each piece is in the colossus's own frame at {@code time}. */
    public static Matrix4d[] local(double time) {
        Matrix4d[] out = new Matrix4d[COUNT];
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        out[BODY] = new Matrix4d();
        out[HEAD] = new Matrix4d().translation(NECK.x, NECK.y, NECK.z)
                .rotateY(Math.toRadians(Math.sin(time * 0.0045D) * 10.0D + Math.sin(time * 0.013D) * 2.5D))
                .rotateX(Math.toRadians(Math.sin(time * 0.0031D) * 3.5D));
        out[TAIL] = new Matrix4d().translation(TAIL_ROOT.x, TAIL_ROOT.y, TAIL_ROOT.z)
                .rotateY(Math.toRadians(Math.sin(time * 0.006D) * 7.0D))
                .rotateX(Math.toRadians(Math.sin(time * 0.0043D) * 2.5D));
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            Vec3 at = ColossusWalk.foot(leg, time);
            Vec3 foot = frame.toLocal(at);
            Vec3 hip = leg.hip();
            Vec3 ankle = foot.add(0.0D, ANKLE, 0.0D);
            Vec3 knee = ColossusWalk.knee(hip, ankle, THIGH, SHIN, new Vec3(leg.side * 0.75D, 0.0D, leg.fore * 0.65D));
            int i = LEGS + leg.ordinal() * 3;
            out[i] = bone(hip, knee, THIGH);
            out[i + 1] = bone(knee, ankle, SHIN);
            double lifted = Mth.clamp((at.y - ColossusWalk.GROUND) / ColossusWalk.LIFT, 0.0D, 1.0D);
            // planted, it does not turn with the body above it; the toes trail as it lifts
            out[i + 2] = new Matrix4d().translation(foot.x, foot.y, foot.z)
                    .rotateY(frame.yaw() - ColossusWalk.footYaw(leg, time))
                    .rotateX(Math.toRadians(lifted * 14.0D));
        }
        // each lid hangs from the top of its eye's pit and falls forward over it; open, it lies back along the pit's roof
        double swing = Math.toRadians(90.0D * (1.0D - blink(time)));
        for (int k = 0; k < 2; k++) {
            Vec3 eye = ColossusAnatomy.EYE;
            out[LIDS + k] = new Matrix4d(out[HEAD]).translate((k == 0 ? 1 : -1) * eye.x, eye.y + 6.3D, eye.z + 8.0D).rotateX(swing);
        }
        for (int n = 0; n < ROCK_COUNT; n++) {
            double a = n * Math.PI * 2.0D / ROCK_COUNT + time * 0.0006D;
            double u = Math.cos(a) * (140.0D + n % 3 * 14.0D);
            double v = -30.0D + Math.sin(a) * (176.0D + n % 3 * 12.0D);
            double y = 150.0D + n % 4 * 17.0D + Math.sin(time * 0.006D + n * 1.7D) * 5.0D;
            out[ROCKS + n] = new Matrix4d().translation(u, y, v).rotateY(time * 0.0016D * (n % 2 == 0 ? 1 : -1) + n);
        }
        return out;
    }

    /** A bone hanging down its own y from {@code from}, turned to reach {@code to}. */
    private static Matrix4d bone(Vec3 from, Vec3 to, double length) {
        Vec3 along = to.subtract(from);
        double stretch = Mth.clamp(along.length() / length, 0.85D, 1.2D);
        Vec3 d = along.normalize();
        return new Matrix4d().translation(from.x, from.y, from.z)
                .rotate(new Quaterniond().rotationTo(0.0D, -1.0D, 0.0D, d.x, d.y, d.z))
                .scale(1.0D, stretch, 1.0D);
    }

    /** The colossus's frame as a matrix: from its own coordinates to the world's. */
    public static Matrix4d frameMatrix(ColossusWalk.Frame frame) {
        return new Matrix4d().translation(frame.x(), ColossusWalk.GROUND, frame.z()).rotateY(-frame.yaw());
    }

    /** Every piece where it is in the world at {@code time}. */
    public static List<Posed> posed(double time) {
        synchronized (CACHE) {
            List<Posed> known = CACHE.get(time);
            if (known != null) {
                return known;
            }
        }
        Matrix4d frame = frameMatrix(ColossusWalk.frame(time));
        Matrix4d[] local = local(time);
        List<Posed> out = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            ColossusShape shape = shape(i);
            Matrix4d world = new Matrix4d(frame).mul(local[i]);
            double minX = Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;
            for (int c = 0; c < 8; c++) {
                // (the trunk's box reaches higher: blocks are set down above it)
                Vector3d p = world.transformPosition(new Vector3d((c & 1) == 0 ? shape.minX : shape.maxX + 1,
                        (c & 2) == 0 ? shape.minY : shape.maxY + 1 + (i == BODY ? 80 : 0), (c & 4) == 0 ? shape.minZ : shape.maxZ + 1));
                minX = Math.min(minX, p.x);
                minY = Math.min(minY, p.y);
                minZ = Math.min(minZ, p.z);
                maxX = Math.max(maxX, p.x);
                maxY = Math.max(maxY, p.y);
                maxZ = Math.max(maxZ, p.z);
            }
            out.add(new Posed(i, shape, world, new Matrix4d(world).invertAffine(), new AABB(minX, minY, minZ, maxX, maxY, maxZ)));
        }
        synchronized (CACHE) {
            CACHE.put(time, out);
        }
        return out;
    }
}
