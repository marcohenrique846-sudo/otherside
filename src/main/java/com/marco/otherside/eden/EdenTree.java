package com.marco.otherside.eden;

import com.marco.otherside.hearth.tree.TreeSketch;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.marco.otherside.hearth.tree.TreeSketch.LOG_X;
import static com.marco.otherside.hearth.tree.TreeSketch.LOG_Y;
import static com.marco.otherside.hearth.tree.TreeSketch.LOG_Z;
import static com.marco.otherside.hearth.tree.TreeSketch.WOOD;
import static com.marco.otherside.hearth.tree.TreeSketch.out;

/**
 * 1.104.0: the trees of the Crimson Eden and how each is drawn (as {@link com.marco.otherside.hearth.tree.HearthTree} draws those of the
 * Hearthlands): blushwoods, whose crowns are broad roofs of light red, and veilcaps, giant mushrooms with veils hanging from their rims.
 * {@code least} and {@code most}: how high the trunk is; {@code apart}: how near another may stand.
 */
public enum EdenTree implements StringRepresentable {
    /** The forest's own: a tall bare trunk that leans and bends, and a wide roof in several storeys over it. */
    BLUSHWOOD(11, 16, 3, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(1.0, 3.0), h);
            Vec3 bend = out(FOOT, lean + 165, s.between(0.8, 1.9), h * 0.5);
            s.bough(FOOT, bend, top, 1.0, 0.5, LOG_Y);
            roots(s, FOOT, 4 + s.random.nextInt(2), 2.4, 1.6);
            // one low arm that the crown has left behind
            if (s.random.nextInt(3) > 0) {
                Vec3 from = bend(FOOT, bend, top, s.between(0.38, 0.5));
                Vec3 tip = out(from, lean + 180 + s.between(-50, 50), s.between(2.8, 4.2), 1.8);
                s.bough(from, out(from, lean + 180, 2.0, 0.2), tip, 0.5, 0.5, LOG_Y);
                s.cloud(tip.add(0, 0.5, 0), s.between(1.7, 2.3), 1.1, 0.5);
            }
            arms(s, bend(FOOT, bend, top, 0.66), bend(FOOT, bend, top, 0.84), 5, 4.4, 6.6, 2.0, 2.7, 1.5);
            arms(s, bend(FOOT, bend, top, 0.88), top, 4, 2.2, 3.8, 1.6, 2.6, 1.7);
            s.cloud(top.add(0, 1.1, 0), 3.0, 2.1, 1.0);
            s.strands(0.10, 2);
        }
    },
    /** One of the old ones, over all the others: a trunk of four saplings on buttresses, a crown like a hill. */
    GREAT(19, 25, 6, false, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            double lean = s.between(0, 360);
            Vec3 top = out(foot, lean, s.between(0.8, 2.4), h);
            Vec3 bend = out(foot, lean + 170, s.between(1.0, 1.9), h * 0.5);
            s.bough(foot, bend, top, 1.7, 0.8, LOG_Y);
            roots(s, foot, 7, 4.6, 3.6);
            for (int i = 0; i < 2; i++) {
                Vec3 from = bend(foot, bend, top, 0.4 + 0.1 * i);
                double a = lean + 90 + i * 160 + s.between(-30, 30);
                Vec3 tip = out(from, a, s.between(5.0, 7.0), 2.4);
                s.bough(from, out(from, a, 3.5, 0.3), tip, 0.5, 0.5, LOG_Y);
                s.cloud(tip.add(0, 0.5, 0), s.between(2.2, 2.9), 1.3, 0.6);
            }
            arms(s, bend(foot, bend, top, 0.58), bend(foot, bend, top, 0.72), 6, 7.0, 9.6, 2.6, 3.4, 1.7);
            arms(s, bend(foot, bend, top, 0.78), bend(foot, bend, top, 0.90), 6, 4.6, 6.8, 2.4, 3.2, 1.9);
            arms(s, bend(foot, bend, top, 0.93), top, 4, 2.0, 3.6, 2.0, 2.9, 1.9);
            s.cloud(top.add(0, 1.6, 0), 3.4, 2.4, 1.2);
            s.strands(0.11, 3);
        }
    },
    YOUNG(6, 9, 2, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.5, 1.9), h);
            Vec3 bend = out(FOOT, lean + 150, 0.9, h * 0.5);
            s.bough(FOOT, bend, top, 0.5, 0.5, LOG_Y);
            roots(s, FOOT, 2 + s.random.nextInt(2), 1.2, 0.3);
            arms(s, bend(FOOT, bend, top, 0.62), bend(FOOT, bend, top, 0.92), 3, 1.8, 3.3, 1.1, 2.0, 1.2);
            s.cloud(top.add(0, 0.5, 0), 2.3, 1.5, 0.9);
            s.strands(0.07, 1);
        }
    },
    /** Of the open heights: bent by the wind, its flat crown all to one side. */
    WINDSWEPT(5, 8, 3, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double way = s.between(20, 70); // (the wind has always come from the same side)
            Vec3 top = out(FOOT, way, s.between(3.0, 4.6), h);
            s.bough(FOOT, out(FOOT, way + 180, 1.2, h * 0.62), top, 0.9, 0.5, LOG_Y);
            roots(s, FOOT, 4, 2.0, 0.9);
            for (int i = 0; i < 4; i++) {
                double a = way + (i - 1.5) * 42 + s.between(-10, 10);
                Vec3 tip = out(top, a, s.between(2.4, 4.4), s.between(-0.4, 1.0));
                s.limb(top, tip, 0.5, 0.5, LOG_Y);
                s.cloud(tip.add(0, 0.4, 0), s.between(1.9, 2.6), 0.9, 0.4);
            }
            s.cloud(top.add(0, 0.8, 0), 2.6, 1.1, 0.5);
        }
    },
    /** Of the shallows: low, standing in the water on arches of roots, strands of leaves hanging to it. */
    SHORE(5, 8, 3, true, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 hub = new Vec3(0, 3, 0);
            double way = s.between(0, 360);
            Vec3 top = out(hub, way, s.between(1.4, 3.0), h - 2);
            Vec3 bend = out(hub, way + 160, 0.8, (h - 2) * 0.5);
            s.bough(new Vec3(0, 1, 0), bend, top, 0.5, 0.5, LOG_Y);
            int legs = 5 + s.random.nextInt(3);
            for (int i = 0; i < legs; i++) {
                double a = way + i * 360.0 / legs + s.between(-14, 14);
                Vec3 from = hub.add(0, s.between(-1.0, 0.8), 0);
                double far = s.between(2.0, 3.6);
                s.bough(from, out(from, a, far * 0.95, 0.3), out(FOOT, a, far, -4), 0.5, 0.5, WOOD);
            }
            arms(s, bend(hub, bend, top, 0.5), top, 5, 3.0, 4.8, 1.0, 2.4, 1.0);
            s.cloud(top.add(0, 0.5, 0), 3.0, 1.5, 0.8);
            s.strands(0.30, 4);
        }
    },
    BUSH(1, 1, 1, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            s.limb(FOOT, new Vec3(0, 1, 0), 0.5, 0.5, LOG_Y);
            double a = s.between(0, 360);
            s.cloud(new Vec3(0, 0.8, 0), s.between(1.5, 2.1), 1.0, 1.0);
            s.cloud(out(FOOT, a, 1.6, 0.4), s.between(1.1, 1.5), 0.7, 0.6);
        }
    },
    /** A tall veilcap: a slender stem under a deep bell, long veils from its rim. */
    BELL(12, 19, 4, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.8, 2.6), h);
            Vec3 bend = out(FOOT, lean + 170, s.between(0.6, 1.6), h * 0.5);
            s.bough(FOOT, bend, top, 1.05, 1.0, STEM);
            foot(s, 1.9);
            double wide = s.between(3.8, 5.2);
            bell(s, top, wide, wide * s.between(1.0, 1.35), 0.75, 7);
            // a little one on its side
            if (s.random.nextBoolean()) {
                Vec3 from = bend(FOOT, bend, top, s.between(0.4, 0.55));
                Vec3 tip = out(from, lean + 180 + s.between(-60, 60), s.between(2.6, 3.4), 2.2);
                s.bough(from, out(from, lean + 180, 2.6, 0.2), tip, 0.5, 0.5, STEM);
                bell(s, tip, 2.0, 1.9, 0.3, 3);
            }
        }
    },
    /** A low broad one: a wide shallow parasol in two tiers. */
    BROAD(7, 12, 5, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.6, 1.6), h);
            Vec3 bend = out(FOOT, lean + 170, 1.0, h * 0.5);
            s.bough(FOOT, bend, top, 1.5, 1.05, STEM);
            foot(s, 2.6);
            double wide = s.between(6.0, 8.2);
            bell(s, top, wide, wide * 0.42, 0.55, 5);
            if (s.random.nextInt(3) > 0) {
                Vec3 on = out(top, s.between(0, 360), 1.0, wide * 0.42 - 0.5);
                s.bough(on, on.add(0, 1.5, 0), on.add(0, 3, 0), 0.5, 0.5, STEM);
                bell(s, on.add(0, 3, 0), wide * 0.48, wide * 0.24, 0.25, 3);
            }
        }
    },
    /** 1.105.0, of the Ember Fen: a black trunk that forks and forks again, and on each fork a flat parasol of scarlet, one over the other. */
    EMBERWOOD(9, 14, 4, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 fork = out(FOOT, lean, s.between(0.6, 1.8), h * s.between(0.42, 0.52));
            s.bough(FOOT, out(FOOT, lean + 170, 0.9, h * 0.25), fork, 1.05, 0.7, LOG_Y);
            roots(s, FOOT, 5, 2.8, 1.2);
            int arms = 3 + s.random.nextInt(2);
            double turn = s.between(0, 360);
            for (int i = 0; i < arms; i++) {
                double a = turn + i * 360.0 / arms + s.between(-22, 22);
                double far = s.between(3.0, 5.4);
                Vec3 tip = out(fork, a, far, h * s.between(0.36, 0.54) - i * 0.9);
                // (out first and then steeply up, as an elbow)
                s.bough(fork, out(fork, a, far * 0.95, 0.4), tip, 0.55, 0.5, LOG_Y);
                parasol(s, tip, s.between(3.0, 4.3));
            }
            Vec3 top = out(fork, lean + 180, 0.8, h * 0.56);
            s.bough(fork, out(fork, lean, 0.9, h * 0.3), top, 0.6, 0.5, LOG_Y);
            parasol(s, top, s.between(3.6, 4.8));
            s.strands(0.16, 3);
        }
    },
    /** An old one: four saplings thick, hollow-backed, its three storeys of parasols far over the fen. */
    PYRE(17, 23, 7, false, true) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 foot = new Vec3(0.5, 0, 0.5);
            double lean = s.between(0, 360);
            Vec3 top = out(foot, lean, s.between(1.5, 3.5), h);
            Vec3 bend = out(foot, lean + 180, s.between(2.0, 3.2), h * 0.55);
            s.bough(foot, bend, top, 1.75, 0.7, LOG_Y);
            roots(s, foot, 7, 5.2, 2.4);
            double turn = s.between(0, 360);
            for (int i = 0; i < 7; i++) {
                double t = 0.42 + i * 0.08;
                Vec3 from = bend(foot, bend, top, t);
                double a = turn + i * 137.5;
                double far = Mth.lerp(i / 6.0, 8.0, 4.4) * s.between(0.85, 1.1);
                Vec3 tip = out(from, a, far, s.between(2.2, 3.6));
                s.bough(from, out(from, a, far * 0.9, 0.2), tip, 0.6, 0.5, LOG_Y);
                parasol(s, tip, s.between(3.4, 4.8));
            }
            parasol(s, top, s.between(4.6, 5.6));
            s.strands(0.18, 4);
        }
    },
    /** In the boiling ponds: on stilts, out of the heat. */
    STILT(6, 10, 3, true, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 hub = new Vec3(0, 4, 0);
            double way = s.between(0, 360);
            int legs = 4 + s.random.nextInt(3);
            for (int i = 0; i < legs; i++) {
                double a = way + i * 360.0 / legs + s.between(-16, 16);
                double far = s.between(2.2, 3.8);
                s.bough(hub, out(hub, a, far * 0.9, 0.6), out(FOOT, a, far, -4), 0.5, 0.5, WOOD);
            }
            Vec3 top = out(hub, way, s.between(0.8, 2.6), h - 3);
            s.bough(hub, out(hub, way + 170, 1.2, (h - 3) * 0.5), top, 0.6, 0.5, LOG_Y);
            for (int i = 0; i < 2; i++) {
                Vec3 from = hub.lerp(top, 0.45 + 0.25 * i);
                double a = way + 90 + i * 170 + s.between(-25, 25);
                Vec3 tip = out(from, a, s.between(2.6, 3.8), 1.6);
                s.bough(from, out(from, a, 2.6, 0.1), tip, 0.5, 0.5, LOG_Y);
                parasol(s, tip, s.between(2.2, 3.0));
            }
            parasol(s, top, s.between(3.0, 3.9));
            s.strands(0.24, 3);
        }
    },
    /** A young one, a single parasol on a crooked stick. */
    SCION(4, 7, 2, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            double lean = s.between(0, 360);
            Vec3 top = out(FOOT, lean, s.between(0.6, 2.0), h);
            s.bough(FOOT, out(FOOT, lean + 180, 1.0, h * 0.55), top, 0.5, 0.5, LOG_Y);
            parasol(s, top, s.between(2.3, 3.1));
            s.strands(0.12, 2);
        }
    },
    /** 1.107.0, of the Secret Garden: a willow: arms that go up and over, and from all of its crown golden vines down to the ground. */
    GOLDWILLOW(8, 11, 4, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            willow(s, FOOT, h, 1.0, 6, 3.6, 5.6, 2.2, 7);
        }
    },
    /** The great willows, on the hill and over the terrace. */
    OLD_WILLOW(13, 16, 7, false, true) {
        @Override
        void draw(TreeSketch s, int h) {
            willow(s, new Vec3(0.5, 0, 0.5), h, 2.1, 9, 6.0, 9.6, 2.9, 12);
        }
    },
    GOLD_SCION(4, 6, 2, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 top = out(FOOT, s.between(0, 360), s.between(0.3, 1.2), h);
            s.bough(FOOT, new Vec3(0, h * 0.5, 0), top, 0.5, 0.5, LOG_Y);
            s.cloud(top.add(0, 0.3, 0), s.between(2.0, 2.7), 1.6, 1.0);
            curtain(s, 0.30, 3, 2);
        }
    },
    SPROUT(3, 6, 1, false, false) {
        @Override
        void draw(TreeSketch s, int h) {
            Vec3 top = out(FOOT, s.between(0, 360), s.between(0.2, 1.3), h);
            s.bough(FOOT, new Vec3(0, h * 0.5, 0), top, 0.5, 0.5, STEM);
            double wide = s.between(1.8, 2.9);
            bell(s, top, wide, wide * s.between(0.6, 1.0), 0.35, 3);
        }
    };

    public static final Codec<EdenTree> CODEC = StringRepresentable.fromEnum(EdenTree::values);

    /** Parts that only the veilcaps have, besides those of a {@link TreeSketch}. */
    public static final byte STEM = 8;
    public static final byte CAP = 9;
    public static final byte VEIL = 10;
    public static final byte LUME = 11;

    static final Vec3 FOOT = Vec3.ZERO;

    public final int least;
    public final int most;
    public final int apart;
    /** Grows in sand and shallow water. */
    public final boolean shore;
    /** Two blocks thick, its foot being the corner with the lowest x and z, as with four saplings. */
    public final boolean wide;

    EdenTree(int least, int most, int apart, boolean shore, boolean wide) {
        this.least = least;
        this.most = most;
        this.apart = apart;
        this.shore = shore;
        this.wide = wide;
    }

    abstract void draw(TreeSketch s, int h);

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Of the Ember Fen, and of its wood. */
    public boolean ember() {
        return this == EMBERWOOD || this == PYRE || this == STILT || this == SCION;
    }

    /** Of the Secret Garden, and of its wood. */
    public boolean golden() {
        return this == GOLDWILLOW || this == OLD_WILLOW || this == GOLD_SCION;
    }

    public boolean mushroom() {
        return this == BELL || this == BROAD || this == SPROUT;
    }

    public TreeSketch sketch(RandomSource random, int height) {
        TreeSketch sketch = new TreeSketch(random);
        this.draw(sketch, height);
        if (!this.mushroom()) {
            sketch.cover();
            bark(sketch);
        }
        return sketch;
    }

    // ------------------------------------------------------------------------------------------------------------------ what they are drawn with

    static Vec3 bend(Vec3 from, Vec3 by, Vec3 to, double t) {
        return from.scale((1 - t) * (1 - t)).add(by.scale(2 * t * (1 - t))).add(to.scale(t * t));
    }

    /** A flat roof of leaves, thin at its rim and with a low knob in the middle. */
    static void parasol(TreeSketch s, Vec3 top, double wide) {
        s.cloud(top.add(0, 0.5, 0), wide, 0.75, 0.3);
        s.cloud(top.add(0, 1.2, 0), wide * 0.55, 0.8, 0.3);
    }

    static void roots(TreeSketch s, Vec3 foot, int count, double far, double high) {
        double turn = s.between(0, 360);
        for (int i = 0; i < count; i++) {
            double a = turn + i * 360.0 / count + s.between(-16, 16);
            double reach = far * s.between(0.7, 1.15) + (foot.x > 0 ? 0.6 : 0.0);
            Vec3 from = foot.add(0, high * s.between(0.6, 1.15), 0);
            s.bough(from, out(foot, a, reach * 0.45, high * 0.3), out(foot, a, reach, 0), 0.5, 0.5, WOOD);
        }
    }

    /** Arms all round between two points of the trunk, reaching out low and up at their ends, each forked; on them flat clouds of leaves. */
    static void arms(TreeSketch s, Vec3 low, Vec3 high, int count, double near, double far, double rise, double wide, double thick) {
        double turn = s.between(0, 360);
        List<Vec3> clouds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 from = low.lerp(high, count == 1 ? 0.5 : i / (count - 1.0));
            double a = turn + i * 137.5 + s.between(-16, 16);
            double length = s.between(near, far);
            double up = rise * s.between(0.6, 1.5);
            Vec3 tip = out(from, a, length, up);
            s.bough(from, out(from, a, length * 0.7, up * 0.1), tip, 0.5, 0.5, LOG_Y);
            clouds.add(tip);
            if (length > 3.6) {
                Vec3 mid = out(from, a, length * 0.55, up * 0.3);
                Vec3 twig = out(mid, a + (s.random.nextBoolean() ? 1 : -1) * s.between(45, 75), length * 0.5, up * 0.8);
                s.limb(mid, twig, 0.5, 0.5, LOG_Y);
                clouds.add(twig);
            }
        }
        for (Vec3 at : clouds) {
            s.cloud(at.add(0, 0.4, 0), wide * s.between(0.82, 1.15), thick * s.between(0.85, 1.25), thick * 0.5);
        }
    }

    /** A trunk with {@code count} arms that rise, bend over and end low, a cloud of leaves on each, and vines hanging from all of it. */
    static void willow(TreeSketch s, Vec3 foot, int h, double thick, int count, double near, double far, double wide, int hang) {
        double lean = s.between(0, 360);
        Vec3 top = out(foot, lean, s.between(0.6, 1.0 + thick), h);
        Vec3 bend = out(foot, lean + 170, s.between(0.6, 1.4), h * 0.5);
        s.bough(foot, bend, top, thick, Math.max(0.5, thick * 0.55), LOG_Y);
        roots(s, foot, 3 + (int) (thick * 2), 1.4 + thick * 1.4, 0.6 + thick * 0.9);
        double turn = s.between(0, 360);
        for (int i = 0; i < count; i++) {
            Vec3 from = bend(foot, bend, top, 0.55 + 0.42 * i / (count - 1.0));
            double a = turn + i * 137.5 + s.between(-14, 14);
            double length = Mth.lerp(i / (count - 1.0), far, near) * s.between(0.88, 1.08);
            Vec3 over = out(from, a, length * 0.55, length * 0.62);
            Vec3 tip = out(from, a, length, length * 0.16);
            s.bough(from, over, tip, thick > 1.5 && i < 4 ? 0.9 : 0.5, 0.5, LOG_Y);
            s.cloud(tip.add(0, 0.5, 0), wide * s.between(0.85, 1.1), 1.5, 1.0);
            s.cloud(bend(from, over, tip, 0.55).add(0, 0.8, 0), wide * s.between(0.9, 1.15), 1.7, 0.7);
        }
        s.cloud(top.add(0, 1.2, 0), wide * 1.35, 2.2, 1.0);
        curtain(s, 0.42, hang, 1);
    }

    /** Vines from the undersides of the leaves, down to {@code clear} blocks over the foot at the lowest; longer towards the rim of the crown. */
    static void curtain(TreeSketch s, double share, int most, int clear) {
        double rim = 1.0;
        for (long at : s.cells.keySet().toLongArray()) {
            rim = Math.max(rim, Math.hypot(BlockPos.getX(at), BlockPos.getZ(at)));
        }
        for (long at : s.cells.keySet().toLongArray()) {
            if (s.cells.get(at) != TreeSketch.LEAF) {
                continue;
            }
            int x = BlockPos.getX(at);
            int y = BlockPos.getY(at);
            int z = BlockPos.getZ(at);
            double out = Math.hypot(x, z) / rim;
            if (s.get(x, y - 1, z) != TreeSketch.NONE || s.random.nextDouble() > share * (0.25 + out * 1.1)) {
                continue;
            }
            int n = 1 + (int) ((0.35 + 0.65 * s.random.nextDouble()) * most * (0.3 + 0.7 * out));
            for (int i = 1; i <= n && y - i > clear && s.get(x, y - i, z) == TreeSketch.NONE; i++) {
                s.put(x, y - i, z, VEIL);
            }
        }
    }

    /** The swollen foot of a stem. */
    static void foot(TreeSketch s, double wide) {
        for (int y = 0; y < 3; y++) {
            s.knot(new Vec3(0, y, 0), wide - y * 0.45, STEM);
        }
        double turn = s.between(0, 360);
        for (int i = 0; i < 4; i++) {
            Vec3 at = out(FOOT, turn + i * 90 + s.between(-20, 20), wide + 0.3, 0);
            s.limb(at, at, 0.5, 0.5, STEM);
        }
    }

    /**
     * A cap on a stem that ends at {@code top}: {@code wide} across its rim (a radius), {@code deep} from its crown to the rim, hollow
     * underneath, its rim uneven; from the rim hang veils of up to {@code most} blocks, {@code share} of it, and lumes shine up inside.
     */
    static void bell(TreeSketch s, Vec3 top, double wide, double deep, double share, int most) {
        double crown = top.y + Math.max(1.0, deep * 0.35);
        int low = Mth.floor(crown - deep);
        double turn = s.between(0, 6.28);
        int r = Mth.ceil(wide) + 1;
        for (int x = Mth.floor(top.x) - r; x <= top.x + r + 1; x++) {
            for (int z = Mth.floor(top.z) - r; z <= top.z + r + 1; z++) {
                double dx = x - top.x;
                double dz = z - top.z;
                double a = Math.atan2(dz, dx);
                double edge = wide * (1.0 + 0.07 * Math.sin(a * 3 + turn) + 0.05 * Math.sin(a * 5 - turn * 2));
                double d = Math.sqrt(dx * dx + dz * dz) / edge;
                if (d > 1.0) {
                    continue;
                }
                // (round on top, steeper towards the rim; the rim itself turns out a little)
                double here = crown - deep * (1.0 - Math.sqrt(Math.max(0.0, 1.0 - Math.pow(d, 2.2))));
                int up = Mth.floor(Math.max(here, low + (d > 0.86 ? 0 : 1)) + 0.3);
                double inner = Math.min(1.0, d + 1.15 / wide);
                double next = crown - deep * (1.0 - Math.sqrt(Math.max(0.0, 1.0 - Math.pow(inner, 2.2))));
                int down = Math.min(up, Mth.floor(Math.max(next, low) + 0.3) + (d > 0.8 ? 0 : 1));
                for (int y = down; y <= up; y++) {
                    s.put(x, y, z, CAP);
                }
                if (d < 0.45) {
                    s.put(x, down - 1, z, CAP);
                    down--;
                }
                boolean rim = d > 1.0 - 1.1 / wide;
                double roll = s.random.nextDouble();
                if (rim ? roll < share : roll < share * 0.10) {
                    int n = 1 + s.random.nextInt(most) + (rim && s.random.nextInt(4) == 0 ? most / 2 : 0);
                    for (int i = 1; i <= n && down - i > 1; i++) {
                        if (s.get(x, down - i, z) != TreeSketch.NONE) {
                            break;
                        }
                        s.put(x, down - i, z, VEIL);
                    }
                } else if (!rim && d > 0.4 && roll > 1.0 - 0.045) {
                    s.put(x, down - 1, z, LUME);
                }
            }
        }
    }

    /** Bark all round where a log would show its cut end: at the tips of the boughs and wherever one bends. */
    private static void bark(TreeSketch s) {
        List<Long> cut = new ArrayList<>();
        for (var cell : s.cells.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            Direction along = part == LOG_X ? Direction.EAST : part == LOG_Z ? Direction.SOUTH : part == LOG_Y ? Direction.UP : null;
            if (along == null) {
                continue;
            }
            long at = cell.getLongKey();
            boolean foot = part == LOG_Y && BlockPos.getY(at) <= 0;
            if (s.cells.get(BlockPos.offset(at, along)) != part || !foot && s.cells.get(BlockPos.offset(at, along.getOpposite())) != part) {
                cut.add(at);
            }
        }
        cut.forEach(at -> s.cells.put(at.longValue(), WOOD));
    }
}
