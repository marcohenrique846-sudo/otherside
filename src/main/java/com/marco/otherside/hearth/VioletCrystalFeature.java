package com.marco.otherside.hearth;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * 1.88.0: a clump of giant dark violet crystals in the Violet Birch Forest: one great spire leaning a little out of
 * the ground (round in section, tapering to a point), with two to four smaller ones round it leaning further out, all
 * sunk a few blocks into the earth, and amethyst buds at their feet.
 */
public class VioletCrystalFeature extends Feature<NoneFeatureConfiguration> {

    public VioletCrystalFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos origin = ctx.origin();
        BlockState ground = level.getBlockState(origin.below());
        if (!ground.is(BlockTags.DIRT) && !ground.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return false;
        }
        double yaw = random.nextDouble() * Math.PI * 2.0D;
        int height = 13 + random.nextInt(10);
        spire(level, random, origin, height, 2.3D + random.nextDouble() * 0.6D, 0.12D + random.nextDouble() * 0.12D, yaw);
        int small = 2 + random.nextInt(3);
        for (int i = 0; i < small; i++) {
            double a = yaw + Math.PI * 2.0D * i / small + random.nextDouble() * 0.8D;
            int r = 2 + random.nextInt(2);
            BlockPos at = origin.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            at = new BlockPos(at.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ()), at.getZ());
            spire(level, random, at, 5 + random.nextInt(7), 1.1D + random.nextDouble() * 0.5D, 0.35D + random.nextDouble() * 0.3D, a);
        }
        // buds of amethyst round their feet
        for (int i = 0; i < 10; i++) {
            BlockPos p = origin.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            p = new BlockPos(p.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()), p.getZ());
            if (level.isEmptyBlock(p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                BlockState bud = (random.nextInt(3) == 0 ? Blocks.AMETHYST_CLUSTER : Blocks.MEDIUM_AMETHYST_BUD).defaultBlockState()
                        .setValue(AmethystClusterBlock.FACING, Direction.UP);
                level.setBlock(p, bud, 2);
            }
        }
        return true;
    }

    /** One spire: a cone of {@code height}, {@code radius} at its foot, its axis leaning {@code lean} out towards {@code yaw}. */
    private static void spire(WorldGenLevel level, RandomSource random, BlockPos foot, int height, double radius, double lean, double yaw) {
        Vec3 axis = new Vec3(Math.cos(yaw) * lean, 1.0D, Math.sin(yaw) * lean).normalize();
        BlockState crystal = OtherSide.VIOLET_CRYSTAL.get().defaultBlockState();
        BlockState core = OtherSide.GLOWING_VIOLET_CRYSTAL.get().defaultBlockState();
        int sunk = 3;
        int r = Mth.ceil(radius) + 1;
        for (double t = -sunk; t <= height; t += 0.5D) {
            double k = Math.max(0.0D, t) / height;
            double rad = radius * (1.0D - k) * (k > 0.8D ? 0.8D : 1.0D) + (t < 0 ? 0.4D : 0.0D);
            if (rad < 0.35D && t < height) {
                rad = 0.35D;
            }
            Vec3 c = Vec3.atBottomCenterOf(foot).add(axis.scale(t));
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > rad + 0.15D) {
                        continue;
                    }
                    BlockPos p = BlockPos.containing(c.x + dx, c.y, c.z + dz);
                    BlockState now = level.getBlockState(p);
                    if (now.is(Blocks.BEDROCK)) {
                        continue;
                    }
                    // the heart of the spire glows through its faces here and there
                    boolean heart = d < rad - 0.9D && t > 1 && random.nextInt(4) == 0;
                    level.setBlock(p, heart ? core : crystal, 2);
                }
            }
        }
    }
}
