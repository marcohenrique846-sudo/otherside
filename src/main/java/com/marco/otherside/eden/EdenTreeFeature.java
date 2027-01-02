package com.marco.otherside.eden;

import com.marco.otherside.hearth.tree.TreeSketch;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ByteLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/** 1.104.0: grows one of the Crimson Eden's trees ({@link EdenTree}), from a sapling or while the land is made. */
public class EdenTreeFeature extends Feature<EdenTreeFeature.Config> {

    /** Placed without making the neighbours look again. */
    private static final int FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_ALL;

    public record Pick(EdenTree kind, int weight) {
        public static final Codec<Pick> CODEC = RecordCodecBuilder.create(i -> i.group(
                EdenTree.CODEC.fieldOf("kind").forGetter(Pick::kind),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Pick::weight)
        ).apply(i, Pick::new));
    }

    /** {@code seek}: look for ground in the column (there may be land under land) instead of growing where it is told to. */
    public record Config(List<Pick> trees, boolean seek) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.nonEmptyList(Pick.CODEC.listOf()).fieldOf("trees").forGetter(Config::trees),
                Codec.BOOL.optionalFieldOf("seek", false).forGetter(Config::seek)
        ).apply(i, Config::new));
    }

    public EdenTreeFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        RandomSource random = context.random();
        Config config = context.config();
        int all = config.trees.stream().mapToInt(Pick::weight).sum();
        int roll = random.nextInt(all);
        EdenTree kind = config.trees.getFirst().kind;
        for (Pick pick : config.trees) {
            roll -= pick.weight;
            if (roll < 0) {
                kind = pick.kind;
                break;
            }
        }
        BlockPos pos = config.seek ? seek(context.level(), random, context.origin(), kind) : context.origin();
        return pos != null && grow(context.level(), kind, random, pos);
    }

    /** One of the floors of the column where {@code kind} could stand, the highest first more often than not. */
    private static BlockPos seek(WorldGenLevel level, RandomSource random, BlockPos origin, EdenTree kind) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(origin.getX(), EdenLand.TOP, origin.getZ());
        BlockPos found = null;
        boolean open = false;
        for (int y = EdenLand.TOP; y > 24; y--) {
            BlockState there = level.getBlockState(at.setY(y));
            if (open && soil(there, kind)) {
                found = new BlockPos(origin.getX(), y + 1, origin.getZ());
                if (random.nextInt(5) < 3) {
                    return found;
                }
            }
            open = open(there, kind);
            if (found != null && y < found.getY() - 60) {
                break;
            }
        }
        return found;
    }

    private static boolean soil(BlockState state, EdenTree kind) {
        return state.is(kind.golden() ? GardenBlocks.TURF : kind.ember() ? EmberBlocks.TURF : EdenBlocks.TURF) || kind.shore && (kind.ember() ? state.is(EmberBlocks.MUD) || state.is(EmberBlocks.VEINED_STONE) : state.is(BlockTags.SAND));
    }

    private static boolean open(BlockState state, EdenTree kind) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || kind.shore && state.is(Blocks.WATER);
    }

    /** Grows a tree of {@code kind} with its foot at {@code pos}; false where there is no room for it. */
    public static boolean grow(WorldGenLevel level, EdenTree kind, RandomSource from, BlockPos pos) {
        RandomSource random = RandomSource.create(from.nextLong());
        int height = kind.least + random.nextInt(kind.most - kind.least + 1);
        int above = kind == EdenTree.BUSH ? 2 : 5;
        height = Math.min(height, room(level, kind, pos, height + above) - above);
        BlockState ground = level.getBlockState(pos.below());
        if (height < kind.least || pos.getY() + height + 8 >= level.getMaxBuildHeight() || !ground.is(BlockTags.DIRT) && !soil(ground, kind)
                || kind.shore && pos.getY() < EdenLand.SEA - 3 && !level.getFluidState(pos).isEmpty() || crowded(level, kind, pos)) {
            return false;
        }
        TreeSketch sketch = kind.sketch(random, height);
        Long2ByteLinkedOpenHashMap fits = new Long2ByteLinkedOpenHashMap();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        List<BlockPos> feet = new ArrayList<>();
        for (var cell : sketch.cells.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            int y = BlockPos.getY(cell.getLongKey());
            at.setWithOffset(pos, BlockPos.getX(cell.getLongKey()), y, BlockPos.getZ(cell.getLongKey()));
            BlockState there = level.getBlockState(at);
            boolean wood = part != TreeSketch.LEAF && part < EdenTree.CAP;
            if (wood ? open(there, kind) : there.isAir() || there.is(BlockTags.REPLACEABLE_BY_TREES) && !there.is(BlockTags.LEAVES) && there.getFluidState().isEmpty()) {
                fits.put(cell.getLongKey(), part);
                if (wood && y == 0) {
                    feet.add(at.immutable());
                }
            }
        }
        var held = kind.mushroom() ? null : TreeSketch.held(fits);
        double turn = random.nextDouble() * 100.0D;
        boolean any = false;
        for (var cell : fits.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            int cx = BlockPos.getX(cell.getLongKey());
            int cy = BlockPos.getY(cell.getLongKey());
            int cz = BlockPos.getZ(cell.getLongKey());
            BlockPos to = pos.offset(cx, cy, cz);
            BlockState put;
            switch (part) {
                case TreeSketch.LEAF -> {
                    byte far = held == null ? 1 : held.get(cell.getLongKey());
                    if (far == 0) {
                        continue;
                    }
                    if (kind.golden()) {
                        put = GardenBlocks.LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, (int) far);
                        break;
                    }
                    if (kind.ember()) {
                        put = EmberBlocks.LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, (int) far);
                        break;
                    }
                    // the blossoms come in bunches, most of them on the outside of the crown
                    double bunch = Math.sin(cx * 0.9D + turn) + Math.sin(cy * 1.1D + turn * 1.7D) + Math.sin(cz * 0.9D - turn);
                    boolean bloom = bunch > 1.0D && fits.get(BlockPos.asLong(cx, cy + 1, cz)) == TreeSketch.NONE || random.nextInt(40) == 0;
                    put = (bloom ? EdenBlocks.FLOWERING_LEAVES : EdenBlocks.LEAVES).get().defaultBlockState().setValue(LeavesBlock.DISTANCE, (int) far);
                }
                case EdenTree.CAP -> put = EdenBlocks.CAP.get().defaultBlockState();
                case EdenTree.STEM -> put = EdenBlocks.STEM.get().defaultBlockState();
                case EdenTree.VEIL -> {
                    byte over = fits.get(BlockPos.asLong(cx, cy + 1, cz));
                    boolean below = fits.get(BlockPos.asLong(cx, cy - 1, cz)) == EdenTree.VEIL;
                    if (kind.golden()) {
                        if (over != EdenTree.VEIL && (over != TreeSketch.LEAF || held.get(BlockPos.asLong(cx, cy + 1, cz)) == 0)) {
                            continue;
                        }
                        put = (below ? GardenBlocks.VINE_PLANT : GardenBlocks.VINE).get().defaultBlockState();
                        break;
                    }
                    if (over != EdenTree.CAP && over != EdenTree.VEIL) {
                        continue;
                    }
                    put = (below ? EdenBlocks.VEIL_PLANT : EdenBlocks.VEIL_TIP).get().defaultBlockState();
                }
                case EdenTree.LUME -> {
                    if (fits.get(BlockPos.asLong(cx, cy + 1, cz)) != EdenTree.CAP) {
                        continue;
                    }
                    put = EdenBlocks.LUME.get().defaultBlockState().setValue(LanternBlock.HANGING, true);
                }
                case TreeSketch.WOOD -> put = (kind.golden() ? GardenBlocks.WOOD : kind.ember() ? EmberBlocks.WOOD : EdenBlocks.WOOD).get().defaultBlockState();
                default -> put = (kind.golden() ? GardenBlocks.LOG : kind.ember() ? EmberBlocks.LOG : EdenBlocks.LOG).get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        part == TreeSketch.LOG_X ? Direction.Axis.X : part == TreeSketch.LOG_Z ? Direction.Axis.Z : Direction.Axis.Y);
            }
            level.setBlock(to, put, FLAGS);
            any = true;
        }
        // the feet go on down to the ground
        BlockState down = (kind.mushroom() ? EdenBlocks.STEM : kind.golden() ? GardenBlocks.WOOD : kind.ember() ? EmberBlocks.WOOD : EdenBlocks.WOOD).get().defaultBlockState();
        for (BlockPos foot : feet) {
            at.set(foot).move(Direction.DOWN);
            for (int i = 0; i < 5 && open(level.getBlockState(at), kind); i++, at.move(Direction.DOWN)) {
                level.setBlock(at, down, FLAGS);
            }
        }
        if (any && !kind.mushroom() && !kind.ember() && !kind.golden() && kind != EdenTree.BUSH) {
            litter(level, random, pos, kind == EdenTree.GREAT ? 9 : 5);
            lumes(level, random, pos, fits, kind == EdenTree.GREAT ? 4 : random.nextInt(3));
        }
        return any;
    }

    /** Fallen petals round the foot, thicker under the crown. */
    private static void litter(WorldGenLevel level, RandomSource random, BlockPos pos, int far) {
        BlockState petals = EdenBlocks.PETALS.get().defaultBlockState();
        for (int i = 0; i < far * 7; i++) {
            BlockPos.MutableBlockPos at = pos.mutable().move(random.nextInt(far * 2 + 1) - far, 3, random.nextInt(far * 2 + 1) - far);
            for (int d = 0; d < 7 && level.isEmptyBlock(at.below()); d++) {
                at.move(Direction.DOWN);
            }
            if (level.isEmptyBlock(at) && level.getBlockState(at.below()).is(EdenBlocks.TURF)) {
                level.setBlock(at, petals.setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4)).setValue(PinkPetalsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), FLAGS);
            }
        }
    }

    /** Fruits of light under the crown. */
    private static void lumes(WorldGenLevel level, RandomSource random, BlockPos pos, Long2ByteLinkedOpenHashMap cells, int count) {
        long[] all = cells.keySet().toLongArray();
        for (int i = 0; i < 60 && count > 0; i++) {
            long cell = all[random.nextInt(all.length)];
            BlockPos at = pos.offset(BlockPos.getX(cell), BlockPos.getY(cell) - 1, BlockPos.getZ(cell));
            if (cells.get(cell) == TreeSketch.LEAF && level.getBlockState(at.above()).is(BlockTags.LEAVES) && level.isEmptyBlock(at) && level.isEmptyBlock(at.below(3))) {
                level.setBlock(at, EdenBlocks.LUME.get().defaultBlockState().setValue(LanternBlock.HANGING, true), FLAGS);
                count--;
            }
        }
    }

    /** How many blocks up from {@code pos} the trunk has free before it, {@code most} at the most. */
    private static int room(WorldGenLevel level, EdenTree kind, BlockPos pos, int most) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < most; y++) {
            for (int i = 0; i < (kind.wide ? 4 : 1); i++) {
                BlockState there = level.getBlockState(at.setWithOffset(pos, i & 1, y, i >> 1));
                if (!open(there, kind) && !there.is(BlockTags.SAPLINGS)) {
                    return y;
                }
            }
        }
        return most;
    }

    private static boolean crowded(WorldGenLevel level, EdenTree kind, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int far = kind.apart;
        for (int x = -far; x <= far + (kind.wide ? 1 : 0); x++) {
            for (int z = -far; z <= far + (kind.wide ? 1 : 0); z++) {
                for (int y = 1; y <= 3; y += 2) {
                    BlockState there = level.getBlockState(at.setWithOffset(pos, x, y, z));
                    if (there.is(BlockTags.LOGS) || there.is(EdenBlocks.STEM)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
