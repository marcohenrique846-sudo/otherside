package com.marco.otherside.hearth.tree;

import java.util.List;
import java.util.ArrayList;
import it.unimi.dsi.fastutil.longs.Long2ByteLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * 1.93.0: a tree of the Hearthlands as it is thought out, before any of it is in the world: which cells round its foot
 * (0, 0, 0) are wood and which are leaves. It is drawn with limbs (bent, thinning out) and clouds of leaves with ragged
 * edges. Knows nothing of the world, so that it can be looked at and tested by itself.
 */
public final class TreeSketch {

    public static final byte NONE = 0;
    public static final byte LOG_X = 1;
    public static final byte LOG_Y = 2;
    public static final byte LOG_Z = 3;
    /** Wood with bark on every side: roots, knots. */
    public static final byte WOOD = 4;
    /** A mangrove's roots in the open. */
    public static final byte ROOT = 5;
    public static final byte LEAF = 6;

    /** As far as a tree may reach from its foot: beyond it the chunks may not be there yet. */
    public static final int REACH = 15;
    /** Leaves farther than this from wood (through leaves) wither. */
    public static final int HOLD = 6;

    public final Long2ByteLinkedOpenHashMap cells = new Long2ByteLinkedOpenHashMap();
    public final RandomSource random;
    private final int seed;

    public TreeSketch(RandomSource random) {
        this.random = random;
        this.seed = random.nextInt();
        this.cells.defaultReturnValue(NONE);
    }

    public static boolean wood(byte part) {
        return part != NONE && part != LEAF;
    }

    public void put(int x, int y, int z, byte part) {
        if (Math.abs(x) > REACH || Math.abs(z) > REACH) {
            return;
        }
        long at = BlockPos.asLong(x, y, z);
        byte was = this.cells.get(at);
        if (was == NONE || was == LEAF && part != LEAF) {
            this.cells.put(at, part);
        }
    }

    public byte get(int x, int y, int z) {
        return this.cells.get(BlockPos.asLong(x, y, z));
    }

    public double between(double low, double high) {
        return low + this.random.nextDouble() * (high - low);
    }

    /** A point {@code far} from {@code from} that way (degrees) and {@code up} over it. */
    public static Vec3 out(Vec3 from, double angle, double far, double up) {
        double r = Math.toRadians(angle);
        return new Vec3(from.x + Math.cos(r) * far, from.y + up, from.z + Math.sin(r) * far);
    }

    /** A straight limb. */
    public void limb(Vec3 from, Vec3 to, double thick, double thin, byte part) {
        this.bough(from, from.add(to).scale(0.5D), to, thick, thin, part);
    }

    /**
     * A limb from {@code from} to {@code to}, drawn towards {@code by} on its way, its radius going from {@code thick} to
     * {@code thin} (up to 0.7: one block). {@code part}: {@link #LOG_Y} for logs lying as the limb goes, or another as it is.
     */
    public void bough(Vec3 from, Vec3 by, Vec3 to, double thick, double thin, byte part) {
        int steps = Math.max(1, Mth.ceil((from.distanceTo(by) + by.distanceTo(to)) * 2.5D));
        Vec3 before = from;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 at = from.scale((1 - t) * (1 - t)).add(by.scale(2 * t * (1 - t))).add(to.scale(t * t));
            Vec3 way = i == 0 ? by.subtract(from) : at.subtract(before);
            before = at;
            byte as = part;
            if (part == LOG_Y) {
                double ax = Math.abs(way.x);
                double az = Math.abs(way.z);
                as = Math.abs(way.y) >= Math.max(ax, az) * 0.9D ? LOG_Y : ax >= az ? LOG_X : LOG_Z;
            }
            this.knot(at, Mth.lerp(t, thick, thin), as);
        }
    }

    /** The cells within {@code radius} of {@code at} (at least the one it is in). */
    public void knot(Vec3 at, double radius, byte part) {
        if (radius <= 0.7D) {
            this.put(Mth.floor(at.x + 0.5D), Mth.floor(at.y + 0.5D), Mth.floor(at.z + 0.5D), part);
            return;
        }
        int r = Mth.ceil(radius);
        for (int x = Mth.floor(at.x) - r; x <= at.x + r + 1; x++) {
            for (int z = Mth.floor(at.z) - r; z <= at.z + r + 1; z++) {
                for (int y = Mth.floor(at.y + 0.5D); y <= at.y + 0.5D; y++) {
                    if (Mth.square(x - at.x) + Mth.square(z - at.z) <= radius * radius) {
                        this.put(x, y, z, part);
                    }
                }
            }
        }
    }

    /**
     * A cloud of leaves round {@code at}: {@code wide} to the sides, {@code high} up and {@code low} down, its edge ragged in
     * lumps. Small twigs inside hold the leaves of a wide one.
     */
    public void cloud(Vec3 at, double wide, double high, double low) {
        if (wide > 2.9D) {
            double turn = this.random.nextDouble() * 360.0D;
            int twigs = wide > 4.2D ? 6 : 4;
            for (int i = 0; i < twigs; i++) {
                this.limb(at, out(at, turn + i * 360.0D / twigs, wide * 0.6D, 0.0D), 0.5D, 0.5D, LOG_Y);
            }
        }
        int r = Mth.ceil(wide) + 1;
        for (int y = Mth.floor(at.y - low) - 1; y <= at.y + high + 1; y++) {
            double dy = y - at.y;
            double h = dy >= 0 ? dy / (high + 0.35D) : dy / (low + 0.35D);
            for (int x = Mth.floor(at.x) - r; x <= at.x + r; x++) {
                for (int z = Mth.floor(at.z) - r; z <= at.z + r; z++) {
                    double d = (Mth.square(x - at.x) + Mth.square(z - at.z)) / (wide * wide) + h * h;
                    double edge = 1.12D - 0.62D * this.noise(x / 2.3D, y / 1.7D, z / 2.3D);
                    if (d <= edge && !(d > 0.55D && this.hash(x, y, z) < 0.07D)) {
                        this.put(x, y, z, LEAF);
                    }
                }
            }
        }
    }

    /** One whorl of a fir's branches: {@code arms} boughs of needles out to {@code far}, hanging lower the farther out. */
    public void whorl(Vec3 at, double far, int arms, double turn, double droop) {
        int r = Mth.ceil(far) + 1;
        for (int x = Mth.floor(at.x) - r; x <= at.x + r + 1; x++) {
            for (int z = Mth.floor(at.z) - r; z <= at.z + r + 1; z++) {
                double dx = x - at.x;
                double dz = z - at.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                double a = Math.toDegrees(Math.atan2(dz, dx)) - turn;
                // between two boughs the needles reach less far
                double star = 0.74D + 0.26D * Math.cos(Math.toRadians(a * arms));
                double reach = far * star + (this.hash(x, Mth.floor(at.y), z) - 0.5D) * 0.7D;
                if (d > reach + 0.25D) {
                    continue;
                }
                int down = Mth.floor(droop * Math.pow(d / Math.max(1.0D, far), 1.6D) + 0.35D);
                int y = Mth.floor(at.y + 0.5D) - down;
                this.put(x, y, z, LEAF);
                if (d < reach * 0.8D) {
                    this.put(x, y + 1, z, LEAF);
                }
            }
        }
        if (far > 3.2D) {
            for (int i = 0; i < arms; i++) {
                double way = turn + i * 360.0D / arms;
                this.limb(at, out(at, way, far * 0.62D, -droop * 0.45D), 0.5D, 0.5D, LOG_Y);
            }
        }
    }

    /** Leaves over the boughs that would show bare on top of a crown. */
    public void cover() {
        for (long at : this.cells.keySet().toLongArray()) {
            byte part = this.cells.get(at);
            if (part == LEAF || part == WOOD || part == ROOT) {
                continue;
            }
            int x = BlockPos.getX(at);
            int y = BlockPos.getY(at);
            int z = BlockPos.getZ(at);
            int round = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    round += this.get(x + dx, y, z + dz) == LEAF || this.get(x + dx, y + 1, z + dz) == LEAF ? 1 : 0;
                }
            }
            if (round >= 3) {
                this.put(x, y + 1, z, LEAF);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (this.hash(x + side.getStepX(), y, z + side.getStepZ()) < 0.75D) {
                        this.put(x + side.getStepX(), y, z + side.getStepZ(), LEAF);
                    }
                }
            }
        }
    }

    /** Lets strands of leaves hang from the undersides: {@code share} of the open cells, up to {@code most} long. */
    public void strands(double share, int most) {
        long[] all = this.cells.keySet().toLongArray();
        for (long at : all) {
            if (this.cells.get(at) != LEAF) {
                continue;
            }
            int x = BlockPos.getX(at);
            int y = BlockPos.getY(at);
            int z = BlockPos.getZ(at);
            if (this.get(x, y - 1, z) == NONE && this.hash(x * 3, y, z * 5) < share) {
                int n = 1 + this.random.nextInt(most);
                for (int i = 1; i <= n && y - i > 2; i++) {
                    this.put(x, y - i, z, LEAF);
                }
            }
        }
    }

    /**
     * How far (1..{@link #HOLD}) each leaf is from wood, going from leaf to leaf; the leaves not in it would wither. Also drops
     * lone leaves that touch no other cell.
     */
    public static Long2ByteLinkedOpenHashMap held(Long2ByteLinkedOpenHashMap cells) {
        Long2ByteLinkedOpenHashMap far = new Long2ByteLinkedOpenHashMap();
        far.defaultReturnValue((byte) 0);
        LongArrayFIFOQueue next = new LongArrayFIFOQueue();
        for (var cell : cells.long2ByteEntrySet()) {
            // (a mangrove's roots do not hold leaves: they are no logs)
            if (wood(cell.getByteValue()) && cell.getByteValue() != ROOT) {
                next.enqueue(cell.getLongKey());
            }
        }
        while (!next.isEmpty()) {
            long at = next.dequeueLong();
            int d = far.get(at) + 1;
            if (d > HOLD) {
                continue;
            }
            for (Direction side : Direction.values()) {
                long to = BlockPos.offset(at, side);
                if (cells.get(to) == LEAF && far.get(to) == 0) {
                    far.put(to, (byte) d);
                    next.enqueue(to);
                }
            }
        }
        return far;
    }

    double hash(int x, int y, int z) {
        long h = this.seed ^ x * 73428767L ^ y * 912931L ^ z * 42317861L;
        h = (h ^ h >>> 15) * 0x2545F4914F6CDD1DL;
        h ^= h >>> 29;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private double noise(double x, double y, double z) {
        int i = Mth.floor(x);
        int j = Mth.floor(y);
        int k = Mth.floor(z);
        double u = Mth.smoothstep(x - i);
        double v = Mth.smoothstep(y - j);
        double w = Mth.smoothstep(z - k);
        double sum = 0.0D;
        for (int c = 0; c < 8; c++) {
            int a = c & 1;
            int b = c >> 1 & 1;
            int d = c >> 2;
            sum += this.hash(i + a, j + b, k + d) * (a == 0 ? 1 - u : u) * (b == 0 ? 1 - v : v) * (d == 0 ? 1 - w : w);
        }
        return sum;
    }

    /** Bark all round where a log would show its cut end: at the tips of the boughs and wherever one bends. */
    void bark() {
        List<Long> cut = new ArrayList<>();
        for (var cell : cells.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            Direction along = part == LOG_X ? Direction.EAST : part == LOG_Z ? Direction.SOUTH : part == LOG_Y ? Direction.UP : null;
            if (along == null) {
                continue;
            }
            long at = cell.getLongKey();
            boolean foot = part == LOG_Y && BlockPos.getY(at) <= 0;
            if (cells.get(BlockPos.offset(at, along)) != part || !foot && cells.get(BlockPos.offset(at, along.getOpposite())) != part) {
                cut.add(at);
            }
        }
        cut.forEach(at -> cells.put(at.longValue(), WOOD));
    }
}
