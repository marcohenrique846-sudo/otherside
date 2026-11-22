package com.marco.otherside.worldgen.castle;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The Void Castle's world (1.44.0; a warren of rooms on a cracked, spiked island since 1.45.0): nothing but the void, an island and its castle laid from {@link CastlePlan} (the
 * same plan for the same world seed), and the chests put in when the chunks are decorated.
 */
public class VoidCastleGenerator extends ChunkGenerator {

    public static final MapCodec<VoidCastleGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
    ).apply(i, i.stable(VoidCastleGenerator::new)));

    private static final ResourceLocation SEED = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_castle");

    public VoidCastleGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    /** The castle for a world: its plan comes from the world's seed. */
    public static CastlePlan plan(RandomState random) {
        return CastlePlan.of(random.getOrCreateRandomFactory(SEED).at(0, 0, 0).nextLong());
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        plan(random).fill(chunk);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkPos cp = chunk.getPos();
        CastlePlan plan = plan(level.getLevel().getChunkSource().randomState());
        for (CastlePlan.Chest chest : plan.chests()) {
            BlockPos pos = chest.pos();
            if (pos.getX() >> 4 != cp.x || pos.getZ() >> 4 != cp.z) {
                continue;
            }
            level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, chest.facing()), 2);
            RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos, chest.loot());
        }
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
                             ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() {
        return 320;
    }

    @Override
    public int getSeaLevel() {
        return -63;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return CastlePlan.F;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = plan(random).column(x, z, level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        for (int i = column.length - 1; i >= 0; i--) {
            if (column[i] != null && type.isOpaque().test(column[i])) {
                return level.getMinBuildHeight() + i + 1;
            }
        }
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = plan(random).column(x, z, level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        for (int i = 0; i < column.length; i++) {
            if (column[i] == null) {
                column[i] = Blocks.AIR.defaultBlockState();
            }
        }
        return new NoiseColumn(level.getMinBuildHeight(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        CastlePlan plan = plan(random);
        info.add("Void Castle: " + plan.rooms().size() + " rooms, " + plan.highest() + " storeys, " + plan.spikes() + " spikes");
    }
}
