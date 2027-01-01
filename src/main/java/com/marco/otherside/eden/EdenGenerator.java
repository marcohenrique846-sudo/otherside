package com.marco.otherside.eden;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 1.104.0: makes the Crimson Eden's land ({@link EdenLand}): its rock, the water up to {@link EdenLand#SEA}, turf on whatever lies open and
 * sand by the water. What grows on it is its biomes' ({@code data/otherside/worldgen}).
 */
public class EdenGenerator extends ChunkGenerator {

    public static final MapCodec<EdenGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
    ).apply(i, i.stable(EdenGenerator::new)));

    private volatile EdenLand land = new EdenLand(0L);

    public EdenGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    public EdenLand land() {
        return this.land;
    }

    /** Called once when the level is made, with its seed, before any chunk of it. */
    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        this.land = new EdenLand(seed);
        if (this.biomeSource instanceof EdenBiomeSource source) {
            source.land = this.land;
        }
        return super.createState(sets, random, seed);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("eden_fill", () -> this.fill(chunk)), Util.backgroundExecutor());
    }

    private ChunkAccess fill(ChunkAccess chunk) {
        ChunkPos at = chunk.getPos();
        byte[] rock = new byte[256 * EdenLand.TOP];
        this.land.fill(at.x, at.z, rock);
        EdenGround ground = new EdenGround(this.land);
        BlockState[] column = new BlockState[EdenLand.TOP];
        BlockState[] all = new BlockState[256 * EdenLand.TOP];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int from = (x * 16 + z) * EdenLand.TOP;
                ground.dress(at.getMinBlockX() + x, at.getMinBlockZ() + z, rock, from, column);
                System.arraycopy(column, 0, all, from, EdenLand.TOP);
            }
        }
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        for (int s = 0; s * 16 < EdenLand.TOP; s++) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(s * 16));
            section.acquire();
            try {
                for (int y = s * 16; y < Math.min(EdenLand.TOP, s * 16 + 16); y++) {
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            BlockState state = all[(x * 16 + z) * EdenLand.TOP + y];
                            if (state != null) {
                                section.setBlockState(x, y & 15, z, state, false);
                                floor.update(x, y, z, state);
                                surface.update(x, y, z, state);
                            }
                        }
                    }
                }
            } finally {
                section.release();
            }
        }
        return chunk;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
                             GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        ChunkPos at = level.getCenter();
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed()));
        random.setDecorationSeed(level.getSeed(), at.getMinBlockX(), at.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(level, level.getBiome(at.getWorldPosition().atY(EdenLand.TOP)), at, random);
    }

    @Override
    public int getGenDepth() {
        return EdenLand.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return EdenLand.SEA;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    private static BlockState plain(byte[] rock, int y) {
        return y < EdenLand.TOP && rock[y] == EdenLand.ROCK ? Blocks.STONE.defaultBlockState() : y < EdenLand.SEA && rock[y] == EdenLand.OPEN ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        byte[] rock = this.land.column(x, z);
        for (int y = EdenLand.TOP - 1; y >= 0; y--) {
            if (type.isOpaque().test(plain(rock, y))) {
                return y + 1;
            }
        }
        return 0;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        byte[] rock = this.land.column(x, z);
        BlockState[] column = new BlockState[EdenLand.TOP];
        for (int y = 0; y < column.length; y++) {
            column[y] = plain(rock, y);
        }
        return new NoiseColumn(0, column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Eden: " + this.land.kindAt(pos.getX(), pos.getZ()) + String.format(java.util.Locale.ROOT, " inland %.2f", this.land.inland(pos.getX(), pos.getZ())));
    }
}
