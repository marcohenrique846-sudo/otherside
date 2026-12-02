package com.marco.otherside.colossus;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * 1.79.0: the colossus's moving pieces, each sculpted about the joint it turns on: the head on its long neck (a mask of
 * stone with no mouth, two white eyes with no pupils, heavy brows, horns), the tail with its ridge of spikes, a thigh, a
 * shin and a clawed foot (every leg is made of the same three), and the rocks that float about it.
 */
final class ColossusAnatomy {

    /** Where the eyes are, in the head's own frame (the one to the +x side; the other mirrors it). */
    static final Vec3 EYE = new Vec3(14.5D, 18.0D, 91.5D);

    private ColossusAnatomy() {
    }

    static ColossusShape head() {
        ColossusShape s = new ColossusShape(-46, -30, -14, 46, 66, 122);
        ColossusMaterial skin = ColossusMaterial.SKIN;
        ColossusSculpt.limb(s, new Vec3(0.0D, -4.0D, 0.0D), new Vec3(0.0D, 6.0D, 32.0D), 22.0D, 18.0D, 0.1D, skin, 40);
        ColossusSculpt.limb(s, new Vec3(0.0D, 6.0D, 32.0D), new Vec3(0.0D, 12.0D, 62.0D), 18.0D, 16.0D, 0.1D, skin, 41);
        // collars of rock round the neck
        for (int i = 0; i < 4; i++) {
            double z = 8.0D + i * 15.0D;
            double y = -1.0D + i * 3.4D;
            ColossusSculpt.ellipsoid(s, 0.0D, y, z, 22.5D - i * 1.4D, 22.5D - i * 1.4D, 3.6D, 0.12D, skin, 42);
        }
        ColossusSculpt.ellipsoid(s, 0.0D, 16.0D, 79.0D, 23.0D, 19.0D, 25.0D, 0.06D, skin, 43);
        ColossusSculpt.ellipsoid(s, 0.0D, 8.0D, 97.0D, 17.0D, 16.0D, 14.0D, 0.05D, skin, 44);
        ColossusSculpt.ellipsoid(s, 0.0D, -3.0D, 91.0D, 14.0D, 9.0D, 16.0D, 0.1D, skin, 45);
        ColossusSculpt.limb(s, new Vec3(0.0D, 28.0D, 98.0D), new Vec3(0.0D, 6.0D, 111.0D), 4.6D, 2.6D, 0.0D, skin, 46);
        for (int side = -1; side <= 1; side += 2) {
            ColossusSculpt.ellipsoid(s, side * 20.0D, 7.0D, 83.0D, 8.0D, 13.0D, 18.0D, 0.15D, skin, 47);
            // the heavy brow over each eye
            ColossusSculpt.limb(s, new Vec3(side * 3.0D, 27.0D, 101.0D), new Vec3(side * 25.0D, 25.0D, 88.0D), 6.2D, 4.4D, 0.1D, skin, 48);
            // plates of the jaw's side, going back
            ColossusSculpt.limb(s, new Vec3(side * 15.0D, -2.0D, 96.0D), new Vec3(side * 24.0D, 4.0D, 62.0D), 4.5D, 7.0D, 0.15D, skin, 49);
        }
        ColossusSculpt.plates(s, skin, 8.5D, 0.68D, 0.34D, 50);
        for (int side = -1; side <= 1; side += 2) {
            // the horns, swept back and up
            Vec3 root = new Vec3(side * 15.0D, 28.0D, 78.0D);
            Vec3 bend = new Vec3(side * 29.0D, 43.0D, 60.0D);
            Vec3 tip = new Vec3(side * 34.0D, 56.0D, 36.0D);
            ColossusSculpt.limb(s, root, bend, 7.0D, 4.8D, 0.15D, ColossusMaterial.BASALT, 51);
            ColossusSculpt.limb(s, bend, tip, 4.8D, 1.2D, 0.0D, ColossusMaterial.BASALT, 51);
            ColossusSculpt.limb(s, bend.lerp(tip, 0.7D), tip.add(side * 1.0D, 3.0D, -3.0D), 1.8D, 0.5D, 0.0D, ColossusMaterial.CALCITE, 51);
            ColossusSculpt.limb(s, new Vec3(side * 22.0D, 16.0D, 70.0D), new Vec3(side * 36.0D, 20.0D, 44.0D), 4.5D, 0.8D, 0.1D,
                    ColossusMaterial.BASALT, 52);
        }
        ColossusSculpt.limb(s, new Vec3(0.0D, 32.0D, 76.0D), new Vec3(0.0D, 45.0D, 58.0D), 5.0D, 0.9D, 0.1D, ColossusMaterial.BASALT, 53);
        ColossusSculpt.limb(s, new Vec3(0.0D, 28.0D, 58.0D), new Vec3(0.0D, 40.0D, 38.0D), 4.5D, 0.8D, 0.1D, ColossusMaterial.BASALT, 53);
        ColossusSculpt.limb(s, new Vec3(0.0D, 24.0D, 34.0D), new Vec3(0.0D, 34.0D, 16.0D), 4.0D, 0.8D, 0.1D, ColossusMaterial.BASALT, 53);
        forehead(s);
        eyes(s);
        return s;
    }

    /** A great rune cut into the brow: a diamond with a line through it, laid on whatever stands foremost there. */
    private static void forehead(ColossusShape s) {
        for (int x = -7; x <= 6; x++) {
            for (int y = 28; y <= 41; y++) {
                double d = Math.abs(x + 0.5D) + Math.abs(y - 34.0D);
                if (!(d > 4.5D && d <= 6.5D) && !(Math.abs(x + 0.5D) < 1.0D && d <= 3.0D)) {
                    continue;
                }
                for (int z = s.maxZ; z >= 60; z--) {
                    if (s.filled(x, y, z)) {
                        s.set(x, y, z, ColossusMaterial.RUNE);
                        break;
                    }
                }
            }
        }
    }

    /** Deep dark sockets, cut far into the head, and at the bottom of each a white shining eye with no pupil. */
    private static void eyes(ColossusShape s) {
        for (int side = -1; side <= 1; side += 2) {
            double cx = side * EYE.x;
            for (int x = Mth.floor(cx - 16); x <= Mth.floor(cx + 16); x++) {
                for (int y = 2; y <= 36; y++) {
                    for (int z = 82; z <= 120; z++) {
                        // a pit that widens toward the face, its wall ringed in black stone
                        double flare = 1.0D + Math.min(0.28D, Math.max(0.0D, z - 96.0D) * 0.02D);
                        double dx = (x + 0.5D - cx) / (7.6D * flare);
                        double dy = (y + 0.5D - EYE.y) / (6.6D * flare);
                        double d = dx * dx + dy * dy;
                        if (d <= 1.0D && z >= 86) {
                            s.set(x, y, z, null);
                        } else if (d <= 1.55D && z >= 80 && s.filled(x, y, z)) {
                            s.set(x, y, z, ColossusMaterial.SOCKET);
                        } else if (z < 86 && z >= 84 && d <= 1.0D) {
                            s.set(x, y, z, ColossusMaterial.SOCKET);
                        }
                    }
                }
            }
            // the eye itself, a good way down
            ColossusSculpt.ellipsoid(s, cx, EYE.y, EYE.z, 5.4D, 4.8D, 5.4D, 0.0D, ColossusMaterial.EYE, 54);
        }
    }

    /** An eyelid: a plate of stone shaped to the pit of an eye, hung from its top edge (the origin), two cells thick. */
    static ColossusShape lid() {
        ColossusShape s = new ColossusShape(-9, -14, -3, 8, 1, 1);
        for (int x = -9; x <= 8; x++) {
            for (int y = -14; y <= 0; y++) {
                double dx = (x + 0.5D) / 7.6D;
                double dy = (y + 0.5D + 6.6D) / 6.9D;
                double d = dx * dx + dy * dy;
                if (d <= 1.0D) {
                    for (int z = -2; z <= -1; z++) {
                        s.set(x, y, z, d > 0.62D ? ColossusMaterial.BASALT : ColossusMaterial.SKIN);
                    }
                }
            }
        }
        return s;
    }

    static ColossusShape tail() {
        ColossusShape s = new ColossusShape(-32, -56, -100, 32, 36, 14);
        ColossusMaterial skin = ColossusMaterial.SKIN;
        Vec3[] spine = {new Vec3(0.0D, 2.0D, 6.0D), new Vec3(0.0D, -5.0D, -28.0D), new Vec3(0.0D, -18.0D, -54.0D),
                new Vec3(0.0D, -31.0D, -74.0D), new Vec3(0.0D, -37.0D, -88.0D)};
        double[] thick = {22.0D, 16.5D, 11.0D, 6.0D, 2.4D};
        for (int i = 0; i < spine.length - 1; i++) {
            ColossusSculpt.limb(s, spine[i], spine[i + 1], thick[i], thick[i + 1], 0.16D, skin, 60 + i);
        }
        ColossusSculpt.plates(s, skin, 8.5D, 0.6D, 0.3D, 61);
        for (int i = 0; i < spine.length - 1; i++) {
            for (double k = 0.15D; k < 1.0D; k += 0.42D) {
                Vec3 at = spine[i].lerp(spine[i + 1], k);
                double r = Mth.lerp(k, thick[i], thick[i + 1]);
                ColossusSculpt.limb(s, at.add(0.0D, r - 2.0D, 0.0D), at.add(0.0D, r + 3.0D + r * 0.45D, -5.0D), 2.0D + r * 0.16D, 0.5D,
                        0.1D, ColossusMaterial.BASALT, 62);
            }
        }
        return s;
    }

    static ColossusShape thigh() {
        ColossusShape s = new ColossusShape(-28, -62, -28, 28, 28, 28);
        ColossusMaterial skin = ColossusMaterial.SKIN;
        ColossusSculpt.limb(s, new Vec3(0.0D, 2.0D, 0.0D), new Vec3(0.0D, -22.0D, 0.0D), 20.0D, 15.5D, 0.16D, skin, 70);
        ColossusSculpt.limb(s, new Vec3(0.0D, -22.0D, 0.0D), new Vec3(0.0D, -42.0D, 0.0D), 15.5D, 13.0D, 0.16D, skin, 71);
        ColossusSculpt.ellipsoid(s, 0.0D, -42.0D, 0.0D, 17.0D, 12.0D, 17.0D, 0.15D, skin, 72);
        ColossusSculpt.plates(s, skin, 9.5D, 0.62D, 0.36D, 73);
        band(s, -15.0D, 20.0D);
        return s;
    }

    static ColossusShape shin() {
        ColossusShape s = new ColossusShape(-24, -60, -24, 24, 20, 28);
        ColossusMaterial skin = ColossusMaterial.SKIN;
        ColossusSculpt.limb(s, new Vec3(0.0D, 0.0D, 0.0D), new Vec3(0.0D, -20.0D, 0.0D), 13.0D, 12.5D, 0.14D, skin, 75);
        ColossusSculpt.limb(s, new Vec3(0.0D, -20.0D, 0.0D), new Vec3(0.0D, -42.0D, 0.0D), 12.5D, 15.0D, 0.14D, skin, 76);
        ColossusSculpt.ellipsoid(s, 0.0D, -3.0D, 10.0D, 10.0D, 12.0D, 8.0D, 0.12D, skin, 77);
        ColossusSculpt.plates(s, skin, 8.5D, 0.7D, 0.36D, 78);
        band(s, -24.0D, 15.5D);
        // rock hanging round the ankle
        RandomSource r = RandomSource.create(179_001L);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6.0D;
            Vec3 from = new Vec3(Math.cos(a) * 14.0D, -32.0D, Math.sin(a) * 14.0D);
            ColossusSculpt.limb(s, from, from.add(Math.cos(a) * 4.0D, -7.0D - r.nextDouble() * 7.0D, Math.sin(a) * 4.0D), 3.4D, 0.6D, 0.1D,
                    i % 2 == 0 ? ColossusMaterial.BASALT : ColossusMaterial.TUFF, 79);
        }
        return s;
    }

    /** A ring of cut stone about a limb at the height {@code y}, with runes round it. */
    private static void band(ColossusShape s, double y, double radius) {
        for (int x = -28; x <= 27; x++) {
            for (int z = -28; z <= 27; z++) {
                double d = Math.hypot(x + 0.5D, z + 0.5D);
                if (d > radius + 0.4D || d < radius - 4.0D) {
                    continue;
                }
                double around = Math.atan2(z + 0.5D, x + 0.5D) * radius;
                for (int dy = -3; dy <= 3; dy++) {
                    boolean mark = dy == 0 && Math.floorMod((int) Math.floor(around / 2.0D), 4) < 2 && d > radius - 1.4D;
                    s.set(x, (int) y + dy, z, Math.abs(dy) == 3 ? ColossusMaterial.CHISELED_TUFF
                            : mark ? ColossusMaterial.RUNE : ColossusMaterial.TUFF_BRICKS);
                }
            }
        }
    }

    static ColossusShape foot() {
        ColossusShape s = new ColossusShape(-34, 0, -30, 34, 30, 36);
        ColossusMaterial skin = ColossusMaterial.SKIN;
        ColossusSculpt.ellipsoid(s, 0.0D, 4.0D, 0.0D, 20.0D, 11.0D, 20.0D, 0.14D, skin, 80);
        ColossusSculpt.ellipsoid(s, 0.0D, 13.0D, 0.0D, 15.0D, 12.0D, 15.0D, 0.12D, skin, 81);
        double[] toes = {-0.72D, 0.0D, 0.72D, 2.55D, -2.55D};
        for (int i = 0; i < toes.length; i++) {
            double reach = i < 3 ? 25.0D : 21.0D;
            ColossusSculpt.limb(s, new Vec3(Math.sin(toes[i]) * 10.0D, 7.0D, Math.cos(toes[i]) * 10.0D),
                    new Vec3(Math.sin(toes[i]) * reach, 3.5D, Math.cos(toes[i]) * reach), 7.4D, 4.8D, 0.1D, skin, 82);
        }
        ColossusSculpt.plates(s, skin, 8.0D, 0.7D, 0.18D, 83);
        for (int i = 0; i < toes.length; i++) {
            double reach = i < 3 ? 25.0D : 21.0D;
            // (slim claws, the rear toes' shorter still: thick short ones came out as heaps of white steps)
            double tip = i < 3 ? 9.0D : 5.5D;
            ColossusSculpt.limb(s, new Vec3(Math.sin(toes[i]) * (reach + 1.0D), 4.0D, Math.cos(toes[i]) * (reach + 1.0D)),
                    new Vec3(Math.sin(toes[i]) * (reach + tip), 0.6D, Math.cos(toes[i]) * (reach + tip)), i < 3 ? 2.5D : 2.0D, 0.4D, 0.0D,
                    ColossusMaterial.CLAW, 84);
        }
        return s;
    }

    /** One of the rocks floating about it, {@code size} blocks from its middle to its side. */
    static ColossusShape rock(int size, long seed) {
        int reach = size * 2;
        ColossusShape s = new ColossusShape(-reach, -reach, -reach, reach, reach, reach);
        RandomSource r = RandomSource.create(seed);
        // a broken slab of land: a cluster of boulders spread wide and low, jagged points of rock under it
        ColossusSculpt.boulder(s, r, 0.0D, 0.0D, 0.0D, size * 0.8D, true);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 0.4D + r.nextDouble();
            ColossusSculpt.boulder(s, r, Math.cos(a) * size * 0.75D, r.nextDouble() * size * 0.4D - size * 0.15D,
                    Math.sin(a) * size * 0.75D, size * (0.38D + r.nextDouble() * 0.22D), true);
        }
        for (int i = 0; i < 5; i++) {
            double x = r.nextDouble() * size * 1.6D - size * 0.8D;
            double z = r.nextDouble() * size * 1.6D - size * 0.8D;
            ColossusSculpt.limb(s, new Vec3(x, -size * 0.15D, z), new Vec3(x * 1.15D, -size * (0.55D + r.nextDouble() * 0.65D), z * 1.15D),
                    size * (0.2D + r.nextDouble() * 0.14D), 0.4D, 0.25D, ColossusMaterial.TUFF, 85);
        }
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (s.filled(x, -1, z) && !s.buried(x, -1, z) && ColossusSculpt.noise(x, 0, z, 86) < 0.5D) {
                    s.set(x, -1, z, ColossusMaterial.RUNE);
                }
            }
        }
        return s;
    }
}
