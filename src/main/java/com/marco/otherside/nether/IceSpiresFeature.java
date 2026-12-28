package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 1.95.0: the spikes of the Frozen Spires, a chunk at a time: now and then a giant one (up to some seventy blocks, a ring of
 * lesser ones leaning out round its foot, light in its veins), others of middling height, many small ones, and icicles as big
 * as trees from the ceiling. Each is a cone with a few flat sides, leaning a little, blue where it is old.
 */
public class IceSpiresFeature extends Feature<NoneFeatureConfiguration> {

    private static final int REACH = 15;

    public IceSpiresFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos corner = new BlockPos(ctx.origin().getX() & ~15, 0, ctx.origin().getZ() & ~15);
        int made = 0;
        int bastion = bastion(level, corner);
        if (bastion == 0) {
            return false;
        }
        if (bastion > 1 && random.nextInt(5) < 2) {
            BlockPos foot = floor(level, random, corner.offset(5 + random.nextInt(6), 0, 5 + random.nextInt(6)));
            if (foot != null) {
                int room = room(level, foot, 1);
                int height = Math.min(34 + random.nextInt(38), Math.max(14, room + 6));
                double radius = Math.min(6.5D, 2.2D + height * 0.085D);
                double yaw = random.nextDouble() * Math.PI * 2.0D;
                spike(level, random, foot, height, radius, 0.02D + random.nextDouble() * 0.07D, yaw, 1, true);
                int ring = 4 + random.nextInt(3);
                for (int i = 0; i < ring; i++) {
                    double a = yaw + Math.PI * 2.0D * i / ring + random.nextDouble() * 0.5D;
                    double far = radius + 0.5D + random.nextDouble() * 1.5D;
                    BlockPos at = floorNear(level, foot.offset((int) Math.round(Math.cos(a) * far), 0, (int) Math.round(Math.sin(a) * far)));
                    if (at != null) {
                        int h = 6 + random.nextInt(10);
                        spike(level, random, at, h, 1.2D + h * 0.09D, 0.25D + random.nextDouble() * 0.25D, a, 1, false);
                    }
                }
                made++;
            }
        }
        for (int i = random.nextInt(3); i > 0; i--) {
            BlockPos foot = floor(level, random, corner.offset(random.nextInt(16), 0, random.nextInt(16)));
            if (foot != null) {
                int height = Math.min(12 + random.nextInt(16), Math.max(6, room(level, foot, 1) - 2));
                spike(level, random, foot, height, 1.3D + height * 0.095D, random.nextDouble() * 0.18D, random.nextDouble() * Math.PI * 2.0D, 1, height > 18);
                made++;
            }
        }
        for (int i = 3 + random.nextInt(5); i > 0; i--) {
            BlockPos foot = floor(level, random, corner.offset(random.nextInt(16), 0, random.nextInt(16)));
            if (foot != null) {
                int height = Math.min(3 + random.nextInt(6), room(level, foot, 1));
                spike(level, random, foot, height, 0.7D + height * 0.1D, random.nextDouble() * 0.35D, random.nextDouble() * Math.PI * 2.0D, 1, false);
                made++;
            }
        }
        for (int i = 3 + random.nextInt(5); i > 0; i--) {
            BlockPos root = ceiling(level, random, corner.offset(random.nextInt(16), 0, random.nextInt(16)));
            if (root != null) {
                int room = room(level, root, -1);
                int height = Math.min(random.nextInt(5) == 0 ? 14 + random.nextInt(18) : 4 + random.nextInt(9), room - 5);
                if (height >= 3) {
                    spike(level, random, root, height, 0.8D + height * 0.1D, random.nextDouble() * 0.08D, random.nextDouble() * Math.PI * 2.0D, -1, height > 16);
                    made++;
                }
            }
        }
        return made > 0;
    }

    /** How many chunks off the nearest Frozen Bastion is, at most two: nothing grows in it, and nothing great right beside it. */
    private static int bastion(WorldGenLevel level, BlockPos corner) {
        var structure = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "frozen_bastion"));
        int near = 2;
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                if (structure != null && !level.getChunk((corner.getX() >> 4) + i, (corner.getZ() >> 4) + k, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_REFERENCES).getReferencesForStructure(structure).isEmpty()) {
                    near = Math.min(near, i == 0 && k == 0 ? 0 : 1);
                }
            }
        }
        return near;
    }

    private static boolean icy(BlockState s) {
        return s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Blocks.SNOW_BLOCK) || s.is(OtherSide.FROZEN_NETHERRACK.get()) || s.is(OtherSide.GLOWING_ICE.get());
    }

    private static boolean empty(BlockState s) {
        return s.isAir() || s.is(Blocks.SNOW);
    }

    /** The first ground of the biome under a random height in this column (the block over it). */
    private static BlockPos floor(WorldGenLevel level, RandomSource random, BlockPos column) {
        BlockPos.MutableBlockPos p = column.mutable().setY(random.nextInt(3) == 0 ? 60 + random.nextInt(50) : 40 + random.nextInt(24));
        while (p.getY() > 24 && !empty(level.getBlockState(p))) {
            p.move(0, -1, 0);
        }
        while (p.getY() > 24 && empty(level.getBlockState(p))) {
            p.move(0, -1, 0);
        }
        return p.getY() > 24 && icy(level.getBlockState(p)) ? p.above().immutable() : null;
    }

    private static BlockPos floorNear(WorldGenLevel level, BlockPos at) {
        BlockPos.MutableBlockPos p = at.mutable().move(0, 5, 0);
        for (int i = 0; i < 14; i++) {
            if (icy(level.getBlockState(p)) && empty(level.getBlockState(p.above()))) {
                return p.above().immutable();
            }
            p.move(0, -1, 0);
        }
        return null;
    }

    private static BlockPos ceiling(WorldGenLevel level, RandomSource random, BlockPos column) {
        BlockPos.MutableBlockPos p = column.mutable().setY(45 + random.nextInt(50));
        while (p.getY() < 122 && !empty(level.getBlockState(p))) {
            p.move(0, 1, 0);
        }
        while (p.getY() < 122 && empty(level.getBlockState(p))) {
            p.move(0, 1, 0);
        }
        return p.getY() < 122 && icy(level.getBlockState(p)) ? p.below().immutable() : null;
    }

    /** How many blocks are free from here, upwards or downwards. */
    private static int room(WorldGenLevel level, BlockPos from, int way) {
        BlockPos.MutableBlockPos p = from.mutable();
        int n = 0;
        while (n < 90 && p.getY() > 4 && p.getY() < 126 && empty(level.getBlockState(p))) {
            p.move(0, way, 0);
            n++;
        }
        return n;
    }

    /**
     * One spike from {@code foot}, {@code height} long, {@code radius} at its foot, leaning towards {@code yaw}; {@code way} 1 up,
     * -1 hanging. With {@code lit}, some of its veins are glowing ice.
     */
    static void spike(WorldGenLevel level, RandomSource random, BlockPos foot, int height, double radius, double lean, double yaw, int way, boolean lit) {
        BlockState packed = Blocks.PACKED_ICE.defaultBlockState();
        BlockState blue = Blocks.BLUE_ICE.defaultBlockState();
        BlockState glow = OtherSide.GLOWING_ICE.get().defaultBlockState();
        int sides = 4 + random.nextInt(3);
        double turn = random.nextDouble() * Math.PI;
        int salt = random.nextInt(1000);
        int sunk = way > 0 ? 4 + (int) radius : 3;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int t = -sunk; t <= height; t++) {
            double k = Math.max(0, t) / (double) height;
            // wide at the foot, then nearly straight, sharp at the end
            double rad = radius * (0.82D * (1.0D - k) + 0.18D * Math.pow(1.0D - k, 5.0D)) + (t < 0 ? 0.3D : 0.0D);
            double ax = Math.cos(yaw) * lean * Math.max(0, t);
            double az = Math.sin(yaw) * lean * Math.max(0, t);
            int r = Mth.ceil(rad) + 1;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double dx = x;
                    double dz = z;
                    double far = Math.sqrt(dx * dx + dz * dz);
                    // a few flat sides
                    double half = Math.PI / sides;
                    double side = (Math.atan2(dz, dx) + turn + Math.PI * 4.0D) % (2.0D * half) - half;
                    if (far > rad * (0.4D + 0.6D * Math.cos(half) / Math.cos(side)) + 0.35D) {
                        continue;
                    }
                    p.set(foot.getX() + Mth.floor(ax + 0.5D) + x, foot.getY() + t * way, foot.getZ() + Mth.floor(az + 0.5D) + z);
                    if (p.getY() < 5 || p.getY() > 123 || Math.abs(p.getX() - foot.getX()) > REACH || Math.abs(p.getZ() - foot.getZ()) > REACH || !level.ensureCanWrite(p)) {
                        continue;
                    }
                    BlockState there = level.getBlockState(p);
                    if (!empty(there) && !icy(there) && !there.is(Blocks.LAVA) && !there.is(Blocks.OBSIDIAN)) {
                        continue;
                    }
                    // veins run up it, slanting
                    double vein = FrozenSpires.noise(p.getX() + t * 0.35D, p.getY() * 0.45D, p.getZ() - t * 0.2D, 2.6D, salt);
                    BlockState put = vein > 0.74D && lit ? glow : vein > 0.6D || k > 0.9D ? blue : packed;
                    level.setBlock(p, put, 2);
                }
            }
        }
        // snow lies on what is level round its foot
        if (way > 0 && radius > 2.0D) {
            BlockPos top = foot.offset(Mth.floor(Math.cos(yaw) * lean * height + 0.5D), height, Mth.floor(Math.sin(yaw) * lean * height + 0.5D));
            if (level.ensureCanWrite(top) && level.isEmptyBlock(top) && top.getY() < 122) {
                level.setBlock(top, blue, 2);
            }
        }
    }
}
