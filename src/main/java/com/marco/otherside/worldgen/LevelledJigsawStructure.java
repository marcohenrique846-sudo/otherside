package com.marco.otherside.worldgen;

import com.marco.otherside.OtherSide;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A wide, flat jigsaw structure (the Ancient Blade's arena) that the ground adapts to. Its floor is not put at the height
 * of the ground at its middle but at the median height of the ground under the whole of it, so the hills are cut and
 * the dips filled as little as can be (the {@code beard_box} terrain adaptation then shapes the ground to it); a site
 * whose ground rises or drops too far from that height, or that is mostly water, is skipped. Once placed, any column of
 * the floor still left over a hole is filled down to the ground, as woodland mansions do. An optional {@code basement}
 * template is placed under it (Saf's castle and its arena), out of the terrain adaptation's reach.
 */
public class LevelledJigsawStructure extends Structure {

    public static final MapCodec<LevelledJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            Codec.intRange(1, 64).fieldOf("radius").forGetter(s -> s.radius),
            Codec.intRange(0, 64).fieldOf("max_rise").forGetter(s -> s.maxRise),
            Codec.intRange(0, 64).fieldOf("max_drop").forGetter(s -> s.maxDrop),
            ResourceLocation.CODEC.optionalFieldOf("basement").forGetter(s -> s.basement),
            Codec.intRange(1, 64).optionalFieldOf("basement_depth", 1).forGetter(s -> s.basementDepth),
            BlockPos.CODEC.optionalFieldOf("basement_offset", BlockPos.ZERO).forGetter(s -> s.basementOffset),
            Codec.intRange(0, 96).optionalFieldOf("basement_reach", 0).forGetter(s -> s.basementReach)
    ).apply(i, LevelledJigsawStructure::new));

    /** Points checked on each ring. */
    private static final int SAMPLES_PER_RING = 16;
    /** Rings checked, from the middle out to the radius. */
    private static final int RINGS = 3;
    /** Most of the points checked that may be water. */
    private static final double MAX_WET = 0.25D;

    private final Holder<StructureTemplatePool> startPool;
    private final int radius;
    private final int maxRise;
    private final int maxDrop;
    /** A template placed under each piece (same turn), {@code basementDepth} blocks lower: Saf's castle's basement. */
    private final Optional<ResourceLocation> basement;
    private final int basementDepth;
    /** Where the piece's corner is in the basement template (the basement reaching past the piece to the west and north). */
    private final BlockPos basementOffset;
    /** How far the basement reaches past the pieces, sideways: the chunks it is placed in. */
    private final int basementReach;
    private final JigsawStructure jigsaw;

    public LevelledJigsawStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, int radius, int maxRise, int maxDrop) {
        this(settings, startPool, radius, maxRise, maxDrop, Optional.empty(), 1, BlockPos.ZERO, 0);
    }

    public LevelledJigsawStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, int radius, int maxRise, int maxDrop,
                                   Optional<ResourceLocation> basement, int basementDepth, BlockPos basementOffset, int basementReach) {
        super(settings);
        this.basement = basement;
        this.basementDepth = basementDepth;
        this.basementOffset = basementOffset;
        this.basementReach = basementReach;
        this.startPool = startPool;
        this.radius = radius;
        this.maxRise = maxRise;
        this.maxDrop = maxDrop;
        // placed at y 0 and moved to the ground's height afterwards
        this.jigsaw = new JigsawStructure(settings, startPool, Optional.empty(), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false,
                Optional.empty(), 80, List.of(), JigsawStructure.DEFAULT_DIMENSION_PADDING, LiquidSettings.APPLY_WATERLOGGING);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Optional<GenerationStub> found = this.jigsaw.findGenerationPoint(context);
        if (found.isEmpty()) {
            return found;
        }
        BlockPos center = found.get().position();
        int points = 1 + RINGS * SAMPLES_PER_RING;
        int[] tops = new int[points];
        boolean[] wet = new boolean[points];
        for (int n = 0; n < points; n++) {
            int x = center.getX();
            int z = center.getZ();
            if (n > 0) {
                int ring = (n - 1) / SAMPLES_PER_RING + 1;
                int k = (n - 1) % SAMPLES_PER_RING;
                double a = Math.PI * 2.0D * (k + 0.5D * (ring & 1)) / SAMPLES_PER_RING;
                double r = this.radius * ring / (double) RINGS;
                x += (int) Math.round(Math.cos(a) * r);
                z += (int) Math.round(Math.sin(a) * r);
            }
            int[] t = top(context, x, z);
            tops[n] = t[0];
            wet[n] = t[1] != 0;
        }
        OptionalInt ground = groundFor(tops, wet, this.maxRise, this.maxDrop);
        if (ground.isEmpty()) {
            return Optional.empty();
        }
        StructurePiecesBuilder pieces = found.get().getPiecesBuilder();
        // the floor (the template's bottom layer) takes the place of the ground's top block
        pieces.offsetPiecesVertically(ground.getAsInt() - 1 - pieces.getBoundingBox().minY());
        return Optional.of(new GenerationStub(new BlockPos(center.getX(), ground.getAsInt(), center.getZ()), Either.right(pieces)));
    }

    /**
     * The height of the floor's top for the ground heights {@code tops} (first free block of each column): their median,
     * or nothing when more than a quarter of the columns are water, the middle one ({@code tops[0]}) is, or any column's ground lies above {@code median + maxRise} or below {@code median - maxDrop}.
     */
    public static OptionalInt groundFor(int[] tops, boolean[] wet, int maxRise, int maxDrop) {
        int wetCount = 0;
        for (boolean w : wet) {
            if (w) {
                wetCount++;
            }
        }
        if (wet[0] || wetCount > tops.length * MAX_WET) {
            return OptionalInt.empty();
        }
        int[] sorted = tops.clone();
        Arrays.sort(sorted);
        int median = sorted[sorted.length / 2];
        if (sorted[sorted.length - 1] > median + maxRise || sorted[0] < median - maxDrop) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(median);
    }

    /** First free block above the noise surface of a column, and 1 if that surface is a fluid (0 if solid). */
    private static int[] top(GenerationContext context, int x, int z) {
        NoiseColumn column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int min = context.heightAccessor().getMinBuildHeight();
        for (int y = context.heightAccessor().getMaxBuildHeight() - 1; y >= min; y--) {
            BlockState state = column.getBlock(y);
            if (!state.isAir()) {
                return new int[]{y + 1, state.getFluidState().isEmpty() ? 0 : 1};
            }
        }
        return new int[]{min, 0};
    }

    public Optional<ResourceLocation> getBasement() {
        return this.basement;
    }

    public int getBasementDepth() {
        return this.basementDepth;
    }

    public BlockPos getBasementOffset() {
        return this.basementOffset;
    }

    /** With a basement, the structure takes in the chunks the basement reaches (so it is placed there too). */
    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        BoundingBox adjusted = super.adjustBoundingBox(box);
        if (this.basement.isEmpty()) {
            return adjusted;
        }
        return new BoundingBox(adjusted.minX() - this.basementReach, Math.min(adjusted.minY(), box.minY() - this.basementDepth),
                adjusted.minZ() - this.basementReach, adjusted.maxX() + this.basementReach, adjusted.maxY(), adjusted.maxZ() + this.basementReach);
    }

    /** Fills any hole left under the floor down to the ground, then places the basement (if any) under the pieces. */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
                           BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bottom = level.getMinBuildHeight();
        BoundingBox box = pieces.calculateBoundingBox();
        int floor = box.minY();
        for (int x = chunkBox.minX(); x <= chunkBox.maxX(); x++) {
            for (int z = chunkBox.minZ(); z <= chunkBox.maxZ(); z++) {
                p.set(x, floor, z);
                if (level.isEmptyBlock(p) || !box.isInside(p) || !pieces.isInsidePiece(p)) {
                    continue;
                }
                for (int y = floor - 1; y > bottom; y--) {
                    p.setY(y);
                    BlockState state = level.getBlockState(p);
                    if (!state.isAir() && !state.liquid() && !state.canBeReplaced()) {
                        break;
                    }
                    level.setBlock(p, (floor - y <= 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), 2);
                }
            }
        }
        if (this.basement.isPresent()) {
            Optional<StructureTemplate> template = level.getLevel().getStructureManager().get(this.basement.get());
            for (StructurePiece piece : pieces.pieces()) {
                if (template.isPresent() && piece instanceof PoolElementStructurePiece pool) {
                    placeBasement(level, template.get(), pool.getPosition(), pool.getRotation(), this.basementDepth, this.basementOffset, chunkBox, random);
                }
            }
        }
    }

    /**
     * Places {@code basement} {@code depth} blocks under a piece standing at {@code piecePos} turned by {@code rotation}
     * (turned the same way round the same corner, so it lines up), only inside {@code box}. The piece's corner is at
     * {@code offset} in the basement template.
     */
    public static void placeBasement(ServerLevelAccessor level, StructureTemplate basement, BlockPos piecePos, Rotation rotation, int depth,
                                     BlockPos offset, BoundingBox box, RandomSource random) {
        BlockPos at = piecePos.below(depth).subtract(offset.rotate(rotation));
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setBoundingBox(box)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        basement.placeInWorld(level, at, at, settings, random, 2);
    }

    @Override
    public StructureType<?> type() {
        return OtherSide.LEVELLED_JIGSAW.get();
    }
}
