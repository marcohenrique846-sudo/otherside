package com.marco.otherside.worldgen;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.List;
import java.util.Optional;

/**
 * A jigsaw structure sunk into the ground (the Nightmare Pit) that only generates on dry, level ground. Before any block
 * is placed, the noise columns around the rim are checked: no water may stand there (a lake or river beside the pit
 * would pour in over the rim) and the terrain may neither rise over the rim (a hillside would hang over the pit) nor
 * drop far below it (the wall would stand bare). Otherwise it is a plain {@code minecraft:jigsaw}.
 */
public class SunkenJigsawStructure extends Structure {

    public static final MapCodec<SunkenJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
            Heightmap.Types.CODEC.fieldOf("project_start_to_heightmap").forGetter(s -> s.heightmap),
            Codec.intRange(1, 64).fieldOf("inner_radius").forGetter(s -> s.innerRadius),
            Codec.intRange(1, 64).fieldOf("outer_radius").forGetter(s -> s.outerRadius),
            Codec.intRange(0, 32).fieldOf("max_rise").forGetter(s -> s.maxRise),
            Codec.intRange(0, 64).fieldOf("max_drop").forGetter(s -> s.maxDrop)
    ).apply(i, SunkenJigsawStructure::new));

    /** Points checked on each ring around the pit. */
    private static final int SAMPLES_PER_RING = 16;
    /** Blocks between the rings checked, from the inner to the outer radius. */
    private static final int RING_STEP = 3;

    private final Holder<StructureTemplatePool> startPool;
    private final HeightProvider startHeight;
    private final Heightmap.Types heightmap;
    private final int innerRadius;
    private final int outerRadius;
    private final int maxRise;
    private final int maxDrop;
    private final JigsawStructure jigsaw;

    public SunkenJigsawStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, HeightProvider startHeight,
                                 Heightmap.Types heightmap, int innerRadius, int outerRadius, int maxRise, int maxDrop) {
        super(settings);
        this.startPool = startPool;
        this.startHeight = startHeight;
        this.heightmap = heightmap;
        this.innerRadius = innerRadius;
        this.outerRadius = outerRadius;
        this.maxRise = maxRise;
        this.maxDrop = maxDrop;
        // Ignore waterlogging: a candle or lantern placed where the noise left water would become a water source inside the pit
        this.jigsaw = new JigsawStructure(settings, startPool, Optional.empty(), 1, startHeight, false, Optional.of(heightmap), 80,
                List.of(), JigsawStructure.DEFAULT_DIMENSION_PADDING, LiquidSettings.IGNORE_WATERLOGGING);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return this.jigsaw.findGenerationPoint(context).filter(stub -> this.isDryLevelGround(context, stub.position()));
    }

    /** The jigsaw projects the piece onto the ground at its centre column: the rings around that column are checked. */
    private boolean isDryLevelGround(GenerationContext context, BlockPos center) {
        int[] ground = top(context, center.getX(), center.getZ());
        int rings = (this.outerRadius - this.innerRadius) / RING_STEP + 1;
        int[] tops = new int[rings * SAMPLES_PER_RING];
        boolean[] wet = new boolean[tops.length];
        for (int ring = 0; ring < rings; ring++) {
            int r = this.innerRadius + ring * RING_STEP;
            for (int k = 0; k < SAMPLES_PER_RING; k++) {
                double a = Math.PI * 2.0D * (k + 0.5D * (ring & 1)) / SAMPLES_PER_RING;
                int[] t = top(context, center.getX() + (int) Math.round(Math.cos(a) * r), center.getZ() + (int) Math.round(Math.sin(a) * r));
                tops[ring * SAMPLES_PER_RING + k] = t[0];
                wet[ring * SAMPLES_PER_RING + k] = t[1] != 0;
            }
        }
        return isSiteOk(ground[0], ground[1] != 0, tops, wet, this.maxRise, this.maxDrop);
    }

    /**
     * Whether a pit dug at a column whose ground is at {@code ground} (first free block above the surface) fits among the
     * columns around it: none of them (nor the centre) is water, and each one's ground lies within
     * {@code ground - maxDrop .. ground + maxRise}.
     */
    public static boolean isSiteOk(int ground, boolean centerWet, int[] tops, boolean[] wet, int maxRise, int maxDrop) {
        if (centerWet) {
            return false;
        }
        for (int i = 0; i < tops.length; i++) {
            if (wet[i] || tops[i] > ground + maxRise || tops[i] < ground - maxDrop) {
                return false;
            }
        }
        return true;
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

    @Override
    public StructureType<?> type() {
        return OtherSide.SUNKEN_JIGSAW.get();
    }
}
