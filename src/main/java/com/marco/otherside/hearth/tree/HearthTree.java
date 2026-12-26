package com.marco.otherside.hearth.tree;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.marco.otherside.hearth.tree.TreeSketch.LOG_Y;
import static com.marco.otherside.hearth.tree.TreeSketch.ROOT;
import static com.marco.otherside.hearth.tree.TreeSketch.WOOD;
import static com.marco.otherside.hearth.tree.TreeSketch.out;

/**
 * 1.93.0: the kinds of trees of the Hearthlands and how each is drawn. {@code least} and {@code most}: how high the
 * trunk is; {@code apart}: how near (blocks) another trunk may stand; {@code wide}: two blocks thick, its foot being the
 * corner with the lowest x and z, as with four saplings.
 */
public enum HearthTree {
    OAK(6, 9, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.6, 1.8), h);
            Vec3 bend = out(FOOT, lean + 150, 0.9, h * 0.5);
            s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3 + s.random.nextInt(2), 1.3, 0.6);
            boughs(s, bend(FOOT, bend, top, 0.58), bend(FOOT, bend, top, 0.9), 3 + s.random.nextInt(2), 2.6, 3.8, 1.6, 2.8, 1.8);
            s.cloud(top.add(0, 0.6, 0), 3.3, 2.4, 1.5);
            s.strands(0.05, 1);
        }
    },
    GREAT_OAK(11, 15, 4, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.5, 2.2), h);
            Vec3 bend = out(FOOT, lean + 170, 1.4, h * 0.5);
            s.bough(FOOT, bend, top, 1.05, 0.5, LOG_Y);
            roots(s, FOOT, 5, 2.6, 1.6);
            boughs(s, bend(FOOT, bend, top, 0.42), bend(FOOT, bend, top, 0.66), 4, 4.8, 6.6, 1.8, 3.1, 1.9);
            boughs(s, bend(FOOT, bend, top, 0.72), bend(FOOT, bend, top, 0.92), 4, 3.2, 4.6, 2.2, 3.0, 2.0);
            s.cloud(top.add(0, 0.8, 0), 3.7, 2.6, 1.6);
            s.strands(0.07, 2);
        }
    },
    /** A swamp's oak: thick below, wide and flat above, on roots that stand in the water. */
    SWAMP_OAK(7, 9, 3, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 top = out(FOOT, s.between(0, 360), 1.4, h);
            s.bough(FOOT, new Vec3(0, h * 0.6, 0), top, 1.05, 0.5, LOG_Y);
            roots(s, FOOT, 5 + s.random.nextInt(2), 3.0, 2.2);
            boughs(s, new Vec3(0, h * 0.66, 0), top, 5, 3.6, 5.0, 0.7, 2.8, 1.1);
            s.cloud(top.add(0, 0.4, 0), 3.4, 1.4, 0.8);
            s.strands(0.16, 3);
        }
    },
    AZALEA(5, 7, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double way = s.between(0, 360);
            Vec3 knee = out(FOOT, way, 1.6, h * 0.55);
            Vec3 top = out(knee, way + 115, 2.0, h * 0.45);
            s.bough(FOOT, new Vec3(0, h * 0.4, 0), knee, 0.5, 0.5, LOG_Y);
            s.bough(knee, knee.add(0, 1.2, 0), top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3, 1.4, 0.4);
            Vec3 other = out(knee, way - 60, 2.6, 1.3);
            s.limb(knee, other, 0.5, 0.5, LOG_Y);
            s.cloud(other, 2.4, 1.5, 0.8);
            s.cloud(top, 2.9, 1.9, 0.9);
            s.strands(0.14, 2);
        }
    },
    BIRCH(10, 14, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            slender(s, h, 1.7, 2.3);
        }
    },
    TALL_BIRCH(15, 21, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            slender(s, h, 1.8, 2.6);
        }
    },
    /** The Violet Birch Forest's: a clean white trunk under a spreading crown, violet hanging from its rim. */
    VIOLET(12, 16, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.4, 1.8), h);
            Vec3 bend = out(FOOT, lean + 180, 0.8, h * 0.5);
            s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3, 1.3, 0.5);
            boughs(s, bend(FOOT, bend, top, 0.6), bend(FOOT, bend, top, 0.92), 5, 2.2, 3.7, 1.5, 2.4, 1.4);
            s.cloud(top.add(0, 0.8, 0), 2.7, 2.2, 1.2);
            s.strands(0.22, 3);
        }
    },
    /** One of its old ones: roots, a trunk that is thick below, and a crown in two storeys over the others'. */
    GREAT_VIOLET(18, 23, 4, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.5, 2.2), h);
            Vec3 bend = out(FOOT, lean + 170, 1.2, h * 0.5);
            s.bough(FOOT, bend, top, 1.05, 0.5, LOG_Y);
            roots(s, FOOT, 5, 2.8, 2.0);
            boughs(s, bend(FOOT, bend, top, 0.54), bend(FOOT, bend, top, 0.68), 4, 4.4, 6.0, 2.0, 2.8, 1.4);
            boughs(s, bend(FOOT, bend, top, 0.78), bend(FOOT, bend, top, 0.94), 5, 3.0, 4.6, 2.0, 2.9, 1.6);
            s.cloud(top.add(0, 1.0, 0), 3.4, 2.6, 1.3);
            s.strands(0.22, 4);
        }
    },
    YOUNG_VIOLET(6, 9, 1, false) {
        @Override
        void draw(TreeSketch s, int h) {
            slender(s, h, 1.4, 2.0);
        }
    },
    /** A fir: whorl over whorl of hanging boughs, down almost to the ground. */
    SPRUCE(10, 15, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            s.limb(FOOT, new Vec3(0, h, 0), 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3, 1.1, 0.2);
            fir(s, 0, 0, 2.0 + s.random.nextInt(2), h, h * 0.24 + 1.1, 5, 1.6);
        }
    },
    /** A pine: a long bare trunk with the stubs of lost branches, and flat shelves of needles at its top. */
    PINE(13, 18, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 top = out(FOOT, s.between(0, 360), s.between(0, 1.6), h);
            Vec3 bend = new Vec3(0, h * 0.55, 0);
            s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3, 1.2, 0.3);
            for (int i = 0; i < 3; i++) {
                Vec3 at = bend(FOOT, bend, top, s.between(0.25, 0.55));
                s.limb(at, out(at, s.between(0, 360), 1.3, 0.3), 0.5, 0.5, LOG_Y);
            }
            shelves(s, FOOT, bend, top, 0.6, 5, 3.3, 2.3, 1.5);
            s.cloud(top.add(0, 0.6, 0), 2.1, 1.5, 0.6);
        }
    },
    /** An old fir, two blocks thick. */
    GREAT_SPRUCE(25, 32, 4, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            s.limb(foot, foot.add(0, h - 4, 0), 0.9, 0.75, LOG_Y);
            s.limb(new Vec3(0, h - 5, 0), new Vec3(0, h, 0), 0.5, 0.5, LOG_Y);
            roots(s, foot, 6, 2.8, 2.2);
            fir(s, 0.5, 0.5, 5 + s.random.nextInt(3), h, 6.8, 7, 2.6);
        }
    },
    /** An old pine: a bare column with a broken crown high up. */
    GREAT_PINE(26, 34, 4, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            Vec3 top = foot.add(0, h - 2, 0);
            s.limb(foot, top, 0.9, 0.75, LOG_Y);
            roots(s, foot, 6, 3.0, 2.4);
            Vec3 bend = foot.add(0, h * 0.5, 0);
            for (int i = 0; i < 5; i++) {
                Vec3 at = foot.add(0, s.between(0.25, 0.55) * h, 0);
                s.limb(at, out(at, s.between(0, 360), s.between(1.8, 2.8), 0.4), 0.5, 0.5, LOG_Y);
            }
            shelves(s, foot, bend, top, 0.58, 8, 5.4, 3.0, 1.6);
            s.cloud(top.add(0, 1.0, 0), 3.0, 2.2, 0.8);
        }
    },
    JUNGLE(10, 15, 2, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double way = s.between(0, 360);
            Vec3 bend = out(FOOT, way, 1.8, h * 0.45);
            Vec3 top = out(FOOT, way + s.between(-40, 40), s.between(0.4, 2.0), h);
            s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 3, 1.6, 1.0);
            boughs(s, bend(FOOT, bend, top, 0.8), bend(FOOT, bend, top, 0.95), 4, 2.8, 3.8, 1.3, 2.5, 1.0);
            Vec3 low = bend(FOOT, bend, top, 0.52);
            Vec3 side = out(low, way + 180, 2.4, 1.0);
            s.limb(low, side, 0.5, 0.5, LOG_Y);
            s.cloud(side, 1.9, 1.1, 0.5);
            s.cloud(top.add(0, 0.6, 0), 3.0, 1.5, 0.7);
            s.strands(0.12, 2);
        }
    },
    /** A giant of the jungle: walls of roots, a clean trunk, and storeys of flat crowns spread over the others'. */
    GREAT_JUNGLE(24, 34, 5, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            Vec3 top = out(foot, s.between(0, 360), 1.2, h);
            Vec3 bend = foot.add(0, h * 0.6, 0);
            s.bough(foot, bend, top, 0.95, 0.75, LOG_Y);
            roots(s, foot, 6, 4.2, 4.6);
            boughs(s, bend(foot, bend, top, 0.5), bend(foot, bend, top, 0.62), 3, 4.6, 6.2, 2.6, 3.0, 1.1);
            boughs(s, bend(foot, bend, top, 0.76), bend(foot, bend, top, 0.92), 6, 5.6, 8.2, 3.0, 3.8, 1.5);
            s.cloud(top.add(0, 1.2, 0), 5.0, 2.2, 0.9);
            s.strands(0.12, 3);
        }
    },
    BUSH(1, 2, 0, false) {
        @Override
        void draw(TreeSketch s, int h) {
            s.limb(FOOT, new Vec3(0, h, 0), 0.5, 0.5, LOG_Y);
            s.cloud(new Vec3(0, h * 0.6, 0), 2.5, 1.5, 0.9);
            Vec3 by = out(FOOT, s.between(0, 360), 1.8, 0.0);
            s.cloud(by, 1.7, 1.1, 0.4);
        }
    },
    /** Trunks that part low and lean away from each other, each under a wide flat shade. */
    ACACIA(7, 10, 3, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double way = s.between(0, 360);
            Vec3 fork = new Vec3(0, h * s.between(0.3, 0.42), 0);
            s.limb(FOOT, fork, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 4, 1.6, 0.7);
            int arms = 2 + s.random.nextInt(2);
            for (int i = 0; i < arms; i++) {
                double a = way + i * 360.0 / arms + s.between(-25, 25);
                double up = h * (i == 0 ? 1.0 : s.between(0.72, 0.9)) - fork.y;
                double far = i == 0 ? s.between(1.5, 2.5) : s.between(3.4, 5.0);
                Vec3 tip = out(fork, a, far, up);
                s.bough(fork, out(fork, a, far * 0.85, up * 0.35), tip, 0.5, 0.5, LOG_Y);
                double wide = i == 0 ? 4.7 : s.between(3.2, 3.9);
                shade(s, tip, wide);
            }
        }
    },
    /** Gnarled and heavy: a thick trunk on great roots, boughs like arms, one low dense roof. */
    DARK_OAK(8, 11, 4, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            Vec3 top = out(foot, s.between(0, 360), 1.0, h);
            Vec3 bend = foot.add(0, h * 0.5, 0);
            s.bough(foot, bend, top, 1.25, 0.75, LOG_Y);
            roots(s, foot, 6, 3.6, 2.4);
            boughs(s, bend(foot, bend, top, 0.55), bend(foot, bend, top, 0.88), 6, 4.2, 6.0, 1.5, 3.1, 1.5);
            s.cloud(top.add(0, 0.8, 0), 4.6, 2.1, 1.3);
            s.strands(0.12, 2);
        }
    },
    /** Arms sweeping out low and up again, great soft clouds, petals hanging in strands. */
    CHERRY(7, 9, 4, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double way = s.between(0, 360);
            Vec3 fork = out(FOOT, way + 90, 0.8, h * 0.42);
            s.bough(FOOT, new Vec3(0, h * 0.3, 0), fork, 0.9, 0.5, LOG_Y);
            roots(s, FOOT, 4, 1.8, 0.8);
            int arms = 3 + s.random.nextInt(2);
            for (int i = 0; i < arms; i++) {
                double a = way + i * 360.0 / arms + s.between(-20, 20);
                double far = s.between(4.0, 5.6);
                Vec3 tip = out(fork, a, far, h * s.between(0.42, 0.62));
                s.bough(fork, out(fork, a, far * 0.8, 0.3), tip, 0.5, 0.5, LOG_Y);
                s.cloud(tip.add(0, 0.7, 0), s.between(3.2, 3.8), 2.2, 1.2);
            }
            Vec3 top = out(fork, way + 40, 1.0, h * 0.62);
            s.limb(fork, top, 0.5, 0.5, LOG_Y);
            s.cloud(top.add(0, 0.8, 0), 3.9, 2.4, 1.0);
            s.strands(0.24, 3);
        }
    },
    /** Standing on arches of roots over the water. */
    MANGROVE(7, 11, 3, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 hub = new Vec3(0, 4, 0);
            int legs = 7 + s.random.nextInt(3);
            double way = s.between(0, 360);
            Vec3 top = out(hub, way, s.between(0.6, 1.8), h - 1);
            Vec3 bend = hub.add(0, h * 0.5, 0);
            // the trunk first: the roots join it, and do not take its place
            s.bough(new Vec3(0, 2, 0), bend, top, 0.5, 0.5, LOG_Y);
            for (int i = 0; i < legs; i++) {
                double a = way + i * 360.0 / legs + s.between(-12, 12);
                double far = s.between(2.6, 4.6);
                Vec3 down = out(FOOT, a, far, -3);
                Vec3 from = hub.add(0, s.between(-1.2, 1.4), 0);
                s.bough(from, out(from, a, far * 0.95, 0.4), down, 0.5, 0.5, ROOT);
            }
            boughs(s, bend(hub, bend, top, 0.45), bend(hub, bend, top, 0.85), 5, 2.8, 4.6, 1.5, 2.6, 1.4);
            s.cloud(top.add(0, 0.6, 0), 3.2, 1.9, 1.0);
            s.strands(0.12, 2);
        }
    };

    static final Vec3 FOOT = Vec3.ZERO;

    public final int least;
    public final int most;
    public final int apart;
    public final boolean wide;

    HearthTree(int least, int most, int apart, boolean wide) {
        this.least = least;
        this.most = most;
        this.apart = apart;
        this.wide = wide;
    }

    abstract void draw(TreeSketch s, int h);

    /** One of this kind, its trunk {@code height} high. */
    public TreeSketch sketch(RandomSource random, int height) {
        TreeSketch sketch = new TreeSketch(random);
        this.draw(sketch, height);
        sketch.cover();
        sketch.bark();
        return sketch;
    }

    /** A point on a trunk bent that way, {@code t} of the way up. */
    static Vec3 bend(Vec3 from, Vec3 by, Vec3 to, double t) {
        return from.scale((1 - t) * (1 - t)).add(by.scale(2 * t * (1 - t))).add(to.scale(t * t));
    }

    /** Roots spreading from the foot, {@code far} out and {@code high} up the trunk; they go on down where the ground falls away. */
    static void roots(TreeSketch s, Vec3 foot, int count, double far, double high) {
        double turn = s.between(0, 360);
        for (int i = 0; i < count; i++) {
            double a = turn + i * 360.0 / count + s.between(-16, 16);
            double reach = far * s.between(0.75, 1.15) + (foot.x > 0 ? 0.6 : 0.0);
            Vec3 from = foot.add(0, high * s.between(0.7, 1.1), 0);
            s.bough(from, out(foot, a, reach * 0.45, high * 0.35), out(foot, a, reach, 0), 0.5, 0.5, WOOD);
        }
    }

    /** Boughs all round between two points of the trunk, each forked once and ending in clouds of leaves. */
    static void boughs(TreeSketch s, Vec3 low, Vec3 high, int count, double near, double far, double rise, double wide, double thick) {
        double turn = s.between(0, 360);
        List<Vec3> clouds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 from = low.lerp(high, count == 1 ? 0.5 : i / (count - 1.0));
            double a = turn + i * 137.5 + s.between(-14, 14);
            double length = s.between(near, far);
            double up = rise * s.between(0.7, 1.4);
            Vec3 tip = out(from, a, length, up);
            s.bough(from, out(from, a, length * 0.6, up * 0.15), tip, 0.5, 0.5, LOG_Y);
            clouds.add(tip);
            if (length > 4.0) {
                Vec3 mid = out(from, a, length * 0.55, up * 0.35);
                Vec3 twig = out(mid, a + (s.random.nextBoolean() ? 62 : -62), length * 0.45, up * 0.7);
                s.limb(mid, twig, 0.5, 0.5, LOG_Y);
                clouds.add(twig);
            }
        }
        for (Vec3 at : clouds) {
            double size = wide * s.between(0.85, 1.12);
            s.cloud(at.add(0, 0.4, 0), size, thick * s.between(0.9, 1.2), thick * 0.6);
        }
    }

    /** A slender tree in small hanging clouds along its upper two thirds, widest in the middle of them. */
    static void slender(TreeSketch s, int h, double small, double big) {
        double lean = s.between(0, 360);
        Vec3 top = out(FOOT, lean, s.between(0.4, 1.7), h);
        Vec3 bend = out(FOOT, lean + 180, 0.7, h * 0.5);
        s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
        roots(s, FOOT, 2 + s.random.nextInt(2), 1.1, 0.2);
        int count = Math.max(5, h * 2 / 3);
        double turn = s.between(0, 360);
        for (int i = 0; i < count; i++) {
            double t = 0.4 + 0.56 * i / (count - 1.0);
            double full = Math.sin((t - 0.36) / 0.66 * Math.PI);
            Vec3 from = bend(FOOT, bend, top, t);
            Vec3 tip = out(from, turn + i * 137.5, 1.0 + 1.3 * full, 0.8);
            s.limb(from, tip, 0.5, 0.5, LOG_Y);
            s.cloud(tip, Mth.lerp(full, small, big), 1.1, 0.9);
        }
        s.cloud(top.add(0, 0.5, 0), 1.6, 1.9, 1.2);
        s.strands(0.16, 2);
    }

    /** A fir's crown round the axis (x, z), from {@code from} up to {@code h}: whorls, each a little shorter than the one under it. */
    static void fir(TreeSketch s, double x, double z, double from, int h, double wide, int arms, double droop) {
        double y = from + droop;
        double turn = s.between(0, 360);
        while (y < h - 1.5) {
            double t = (y - from) / (h - from);
            double far = wide * Math.pow(1 - t, 0.82) * s.between(0.88, 1.08) + 0.7;
            s.whorl(new Vec3(x, y, z), far, far < 2.5 ? 4 : arms, turn, Math.min(droop, far * 0.45));
            turn += 360.0 / arms * 0.5 + s.between(-8, 8);
            y += far > 3.5 ? 2.0 : 1.5;
        }
        Vec3 tip = new Vec3(Math.floor(x), h, Math.floor(z));
        s.whorl(tip.add(0, -1, 0), 1.3, 4, 0, 0.0);
        s.put((int) tip.x, h, (int) tip.z, TreeSketch.LEAF);
        s.put((int) tip.x, h + 1, (int) tip.z, TreeSketch.LEAF);
        s.put((int) tip.x, h + 2, (int) tip.z, TreeSketch.LEAF);
    }

    /** Flat shelves of needles on single boughs, all round, from {@code t} of the way up the trunk. */
    static void shelves(TreeSketch s, Vec3 foot, Vec3 bend, Vec3 top, double t, int count, double far, double wide, double thick) {
        double turn = s.between(0, 360);
        for (int i = 0; i < count; i++) {
            double u = i / (count - 1.0);
            Vec3 from = bend(foot, bend, top, Mth.lerp(u, t, 0.96));
            double length = far * (1.0 - 0.45 * u) * s.between(0.8, 1.15);
            Vec3 tip = out(from, turn + i * 137.5, length, s.between(0.2, 1.1));
            s.limb(from, tip, 0.5, 0.5, LOG_Y);
            s.cloud(tip, wide * (1.0 - 0.2 * u), thick * 0.75, 0.3);
        }
    }

    /** An acacia's shade: a wide thin roof with a smaller one on it, hollow under its rim. */
    static void shade(TreeSketch s, Vec3 at, double wide) {
        s.cloud(at.add(0, 0.2, 0), wide, 0.7, 0.2);
        s.cloud(at.add(0, 1.2, 0), wide * 0.62, 0.6, 0.2);
        double turn = s.between(0, 360);
        for (int i = 0; i < 5; i++) {
            Vec3 rim = out(at, turn + i * 72, wide * 0.78, -0.2);
            s.cloud(rim, 1.5, 0.4, 0.3);
        }
    }
}
