package com.marco.otherside.eden;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 1.104.0: all the small growth of a chunk of the Crimson Eden in one go, on every floor of it, one over the other: grass and flowers in
 * drifts, petals, reeds along the water and lilies on it, weed under it, and from the ceilings veils and lumes. Which of them, and how
 * thick, is its biome's.
 */
public class EdenGrowthFeature extends Feature<NoneFeatureConfiguration> {

    public EdenGrowthFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!(context.chunkGenerator() instanceof EdenGenerator generator)) {
            return false;
        }
        EdenLand land = generator.land();
        RandomSource random = context.random();
        ChunkAccess chunk = level.getChunk(context.origin());
        int cx = chunk.getPos().getMinBlockX();
        int cz = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = cx; x < cx + 16; x++) {
            for (int z = cz; z < cz + 16; z++) {
                var biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z));
                EdenLand.Kind kind = biome.is(CrimsonEden.EMBER) ? EdenLand.Kind.EMBER : biome.is(CrimsonEden.GROVE) ? EdenLand.Kind.GROVE : biome.is(CrimsonEden.MEADOWS) ? EdenLand.Kind.MEADOW
                        : biome.is(CrimsonEden.OCEAN) ? EdenLand.Kind.OCEAN : biome.is(CrimsonEden.SHALLOWS) ? EdenLand.Kind.SHALLOWS : EdenLand.Kind.FOREST;
                int free = 99;
                BlockState above = Blocks.AIR.defaultBlockState();
                for (int y = EdenLand.TOP + 24; y > 1; y--) {
                    BlockState here = chunk.getBlockState(at.set(x, y, z));
                    if (here.isAir()) {
                        if (!above.isAir() && above.getFluidState().isEmpty()) {
                            if (above.is(EdenBlocks.STONE) || above.is(EdenBlocks.TURF) || above.is(Blocks.WHITE_TERRACOTTA)
                                    || above.is(EmberBlocks.STONE) || above.is(EmberBlocks.VEINED_STONE)) {
                                ceiling(chunk, random, x, y, z, kind, land);
                            }
                            free = 0;
                        }
                        free++;
                    } else if (here.is(EdenBlocks.TURF)) {
                        if (above.isAir() && free > 1) {
                            turf(chunk, random, x, y + 1, z, kind, land);
                        }
                        free = 0;
                    } else if (here.is(EmberBlocks.TURF)) {
                        if (above.isAir() && free > 1) {
                            scorched(chunk, random, x, y + 1, z, land);
                        }
                        free = 0;
                    } else if (here.is(EmberBlocks.VEINED_STONE) && above.is(Blocks.WATER)) {
                        bubbles(chunk, x, y + 1, z);
                        free = 0;
                    } else if (here.is(EdenBlocks.STONE) || here.is(Blocks.WHITE_TERRACOTTA) || here.is(EmberBlocks.STONE)) {
                        // the bare floor of a cave
                        if (above.isAir() && free > 2 && y < chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 6) {
                            crystal(chunk, random, x, y + 1, z, Direction.UP, land);
                        }
                        free = 0;
                    } else if (here.is(EdenBlocks.SAND)) {
                        if (above.isAir() && free > 1) {
                            sand(chunk, random, x, y + 1, z, land);
                        } else if (above.is(Blocks.WATER) && kind == EdenLand.Kind.OCEAN) {
                            deep(chunk, random, x, y + 1, z, land);
                        } else if (above.is(Blocks.WATER)) {
                            bed(chunk, random, x, y + 1, z, land);
                        }
                        free = 0;
                    } else if (here.is(Blocks.WATER) && here.getFluidState().isSource()) {
                        if (above.isAir() && free > 1) {
                            afloat(chunk, random, x, y + 1, z, land);
                        }
                        free = 0;
                    } else {
                        free = 0;
                    }
                    above = here;
                }
            }
        }
        return true;
    }

    private static void put(ChunkAccess chunk, int x, int y, int z, BlockState state) {
        chunk.setBlockState(new BlockPos(x, y, z), state, false);
    }

    private static boolean air(ChunkAccess chunk, int x, int y, int z) {
        return chunk.getBlockState(new BlockPos(x, y, z)).isAir();
    }

    private static void tall(ChunkAccess chunk, int x, int y, int z, BlockState state) {
        put(chunk, x, y, z, state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        put(chunk, x, y + 1, z, state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void petals(ChunkAccess chunk, RandomSource random, int x, int y, int z, int most) {
        put(chunk, x, y, z, EdenBlocks.PETALS.get().defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(most))
                .setValue(PinkPetalsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
    }

    private static void turf(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand.Kind kind, EdenLand land) {
        if (!air(chunk, x, y, z)) {
            return;
        }
        if (kind == EdenLand.Kind.EMBER) {
            kind = EdenLand.Kind.FOREST;
        }
        double drift = land.patch(x, z, 19.0D, 11.0D);
        double roll = random.nextDouble();
        boolean high = air(chunk, x, y + 1, z);
        // (thick in some places, bare in others)
        double thick = switch (kind) {
            case FOREST -> 0.30D;
            case GROVE -> 0.20D;
            case MEADOW -> 0.44D;
            case SHALLOWS, EMBER, OCEAN -> 0.26D;
        } * Mth.clamp(1.0D + drift * 2.6D, 0.12D, 2.0D);
        double star = land.patch(x, z, 13.0D, 29.0D);
        double bell = land.patch(x, z, 11.0D, 47.0D);
        double flowers = kind == EdenLand.Kind.MEADOW ? 0.26D : kind == EdenLand.Kind.GROVE ? 0.05D : 0.12D;
        if (star > 0.27D && random.nextDouble() < flowers * 2.2D) {
            put(chunk, x, y, z, EdenBlocks.CORAL_STAR.get().defaultBlockState());
        } else if (bell > 0.30D && random.nextDouble() < flowers * 2.0D) {
            put(chunk, x, y, z, EdenBlocks.DAWN_BELL.get().defaultBlockState());
        } else if (kind == EdenLand.Kind.GROVE && random.nextInt(46) == 0) {
            put(chunk, x, y, z, EdenBlocks.VEILCAP.get().defaultBlockState());
        } else if (roll < thick) {
            if (high && random.nextDouble() < (kind == EdenLand.Kind.MEADOW ? 0.16D : 0.10D) + Math.max(0.0D, drift) * 0.5D) {
                tall(chunk, x, y, z, EdenBlocks.TALL_GRASS.get().defaultBlockState());
            } else {
                put(chunk, x, y, z, EdenBlocks.GRASS.get().defaultBlockState());
            }
        } else if (kind != EdenLand.Kind.GROVE && land.patch(x, z, 15.0D, 71.0D) > 0.22D && random.nextInt(3) == 0) {
            petals(chunk, random, x, y, z, 3);
        }
    }

    /** What grows on the turf of the fens: stiff dark grass and flowers like live coals. */
    private static void scorched(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand land) {
        double drift = land.patch(x, z, 15.0D, 11.0D);
        if (land.patch(x, z, 10.0D, 29.0D) > 0.26D && random.nextInt(4) == 0) {
            put(chunk, x, y, z, EmberBlocks.BLOOM.get().defaultBlockState());
        } else if (random.nextDouble() < 0.30D * Mth.clamp(1.0D + drift * 2.8D, 0.1D, 2.2D)) {
            put(chunk, x, y, z, EmberBlocks.GRASS.get().defaultBlockState());
        }
    }

    /** Over a vein of fire at the bottom of the water: a column of bubbles up to its surface. */
    private static void bubbles(ChunkAccess chunk, int x, int y, int z) {
        for (int i = 0; i < 20 && chunk.getBlockState(new BlockPos(x, y + i, z)).is(Blocks.WATER); i++) {
            put(chunk, x, y + i, z, Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(net.minecraft.world.level.block.BubbleColumnBlock.DRAG_DOWN, false));
        }
    }

    /** Rose crystals, in nests: here and there a great one, and clusters round it. */
    private static void crystal(ChunkAccess chunk, RandomSource random, int x, int y, int z, Direction way, EdenLand land) {
        double nest = land.patch(x + y * 0.7D, z - y * 0.4D, 11.0D, 301.0D);
        if (nest < 0.30D || !air(chunk, x, y, z)) {
            return;
        }
        int roll = random.nextInt(10);
        if (nest > 0.42D && roll < 2) {
            int tall = 1 + random.nextInt(3);
            int i = 0;
            for (; i < tall && air(chunk, x, y + way.getStepY() * (i + 2), z); i++) {
                put(chunk, x, y + way.getStepY() * i, z, EmberBlocks.CRYSTAL.get().defaultBlockState());
            }
            if (i > 0) {
                put(chunk, x, y + way.getStepY() * i, z, EmberBlocks.CLUSTER.get().defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, way));
            }
        } else if (roll < 6) {
            put(chunk, x, y, z, EmberBlocks.CLUSTER.get().defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, way));
        }
    }

    private static void sand(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand land) {
        if (y <= EdenLand.SEA + 1 && air(chunk, x, y, z) && air(chunk, x, y + 1, z) && land.patch(x, z, 12.0D, 5.0D) > 0.16D && random.nextInt(4) == 0) {
            tall(chunk, x, y, z, EdenBlocks.REED.get().defaultBlockState());
        }
    }

    /** What grows on the floor of the water, its first free block being {@code y}. */
    private static void bed(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand land) {
        int deep = 0;
        while (deep < 30 && chunk.getBlockState(new BlockPos(x, y + deep, z)).is(Blocks.WATER)) {
            deep++;
        }
        boolean open = air(chunk, x, y + deep, z);
        double drift = land.patch(x, z, 12.0D, 5.0D);
        if (deep == 1 && open && air(chunk, x, y + 2, z) && drift > 0.02D && random.nextInt(3) == 0) {
            put(chunk, x, y, z, EdenBlocks.REED.get().defaultBlockState().setValue(EdenBlocks.Reed.WATERLOGGED, true));
            put(chunk, x, y + 1, z, EdenBlocks.REED.get().defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
            return;
        }
        double weed = land.patch(x, z, 21.0D, 83.0D);
        if (deep > 5 && open && weed > 0.22D && random.nextInt(4) == 0) {
            int n = Math.min(deep - 2, 3 + random.nextInt(9));
            for (int i = 0; i < n; i++) {
                put(chunk, x, y + i, z, i == n - 1 ? Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, 20 + random.nextInt(4)) : Blocks.KELP_PLANT.defaultBlockState());
            }
        } else if (deep > 2 && random.nextInt(5) == 0 && weed > -0.1D) {
            put(chunk, x, y, z, Blocks.TALL_SEAGRASS.defaultBlockState());
            put(chunk, x, y + 1, z, Blocks.TALL_SEAGRASS.defaultBlockState().setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER));
        } else if (deep > 1 && random.nextInt(5) == 0) {
            put(chunk, x, y, z, Blocks.SEAGRASS.defaultBlockState());
        } else if (deep > 1 && weed < -0.2D && random.nextInt(14) == 0) {
            // (lights on the sea's floor)
            put(chunk, x, y, z, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)));
        }
    }

    /** 1.107.0: the floor of the ocean: forests of rose kelp, reefs of two corals, meadows of blush seagrass, and lights in the deep between them. */
    private static void deep(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand land) {
        int deep = 0;
        while (deep < 40 && chunk.getBlockState(new BlockPos(x, y + deep, z)).is(Blocks.WATER)) {
            deep++;
        }
        boolean open = air(chunk, x, y + deep, z);
        double forest = land.patch(x, z, 34.0D, 407.0D);
        double reef = land.patch(x, z, 26.0D, 433.0D);
        if (deep > 5 && reef > 0.20D) {
            // a reef: heaps of coral, in lumps, with everything growing on them
            double lump = land.patch(x, z, 5.0D, 457.0D);
            int high = Math.min(deep - 4, (int) Math.round((reef - 0.20D) * 11.0D + lump * 4.5D));
            boolean amber = land.patch(x, z, 9.0D, 479.0D) > 0.06D;
            for (int i = 0; i < high; i++, y++, deep--) {
                put(chunk, x, y, z, (amber ? OceanBlocks.AMBER_CORAL_BLOCK : OceanBlocks.ROSE_CORAL_BLOCK).get().defaultBlockState());
            }
            int roll = random.nextInt(20);
            var plant = roll < 4 ? (amber ? OceanBlocks.AMBER_CORAL : OceanBlocks.ROSE_CORAL) : roll < 6 ? (amber ? OceanBlocks.ROSE_CORAL : OceanBlocks.AMBER_CORAL)
                    : roll < 8 ? OceanBlocks.FAN : roll < 10 ? OceanBlocks.ANEMONE : roll == 10 ? OceanBlocks.LUME : null;
            if (plant != null) {
                put(chunk, x, y, z, plant.get().defaultBlockState());
            }
        } else if (deep > 6 && open && forest > 0.14D && random.nextInt(5) == 0) {
            int n = Math.min(deep - 1, (int) (deep * (0.45D + 0.5D * random.nextDouble())) + 1);
            for (int i = 0; i < n; i++) {
                put(chunk, x, y + i, z, i == n - 1 ? OceanBlocks.KELP.get().defaultBlockState().setValue(KelpBlock.AGE, 20 + random.nextInt(4)) : OceanBlocks.KELP_PLANT.get().defaultBlockState());
            }
        } else if (random.nextInt(land.patch(x, z, 15.0D, 491.0D) > 0.26D ? 9 : 160) == 0) {
            put(chunk, x, y, z, OceanBlocks.LUME.get().defaultBlockState());
        } else if (random.nextDouble() < 0.10D + Math.max(0.0D, land.patch(x, z, 19.0D, 509.0D)) * 1.2D) {
            if (deep > 2 && random.nextInt(3) == 0) {
                put(chunk, x, y, z, OceanBlocks.TALL_SEAGRASS.get().defaultBlockState());
                put(chunk, x, y + 1, z, OceanBlocks.TALL_SEAGRASS.get().defaultBlockState().setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER));
            } else {
                put(chunk, x, y, z, OceanBlocks.SEAGRASS.get().defaultBlockState());
            }
        } else if (random.nextInt(70) == 0) {
            put(chunk, x, y, z, (random.nextBoolean() ? OceanBlocks.FAN : OceanBlocks.ANEMONE).get().defaultBlockState());
        }
    }

    private static void afloat(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand land) {
        BlockPos.MutableBlockPos down = new BlockPos.MutableBlockPos(x, y - 5, z);
        if (land.patch(x, z, 14.0D, 97.0D) > 0.24D && random.nextInt(4) == 0 && !chunk.getBlockState(down).is(Blocks.WATER)) {
            put(chunk, x, y, z, EdenBlocks.LILY.get().defaultBlockState());
        }
    }

    /** Under an overhang or the roof of a cave, {@code y} being the first free block. */
    private static void ceiling(ChunkAccess chunk, RandomSource random, int x, int y, int z, EdenLand.Kind kind, EdenLand land) {
        int room = 0;
        while (room < 24 && y - room > 1 && air(chunk, x, y - room, z)) {
            room++;
        }
        if (room < 4) {
            return;
        }
        if (y < chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 6) {
            crystal(chunk, random, x, y, z, Direction.DOWN, land);
            if (!air(chunk, x, y, z)) {
                return;
            }
        }
        double drift = land.patch(x, z, 9.0D, 61.0D);
        if (random.nextInt(kind == EdenLand.Kind.GROVE ? 60 : 90) == 0) {
            put(chunk, x, y, z, EdenBlocks.LUME.get().defaultBlockState().setValue(LanternBlock.HANGING, true));
        } else if (drift > (kind == EdenLand.Kind.GROVE ? 0.02D : 0.2D) && random.nextInt(5) < 2) {
            int n = Math.min(room - 2, 1 + random.nextInt(5) + random.nextInt(1 + (int) (Math.max(0.0D, drift) * 14.0D)));
            for (int i = 0; i < n; i++) {
                put(chunk, x, y - i, z, (i == n - 1 ? EdenBlocks.VEIL_TIP : EdenBlocks.VEIL_PLANT).get().defaultBlockState());
            }
        }
    }
}
