package com.marco.otherside.hearth.tree;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import it.unimi.dsi.fastutil.longs.Long2ByteLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BushFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FancyFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.MegaPineFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.PineFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.treedecorators.LeaveVineDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.trunkplacers.FancyTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.GiantTrunkPlacer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.93.0: the trees of the Hearthlands. Its biomes are the Overworld's, and ask for the Overworld's trees; there each of
 * them comes up as one of its own kind ({@link HearthTree}) instead, of the same wood and leaves, with what the game's own
 * would have carried (bees, cocoa, podzol round it, propagules). The violet birches have their own kinds. Saplings planted there grow into them too. Asked by
 * {@code ConfiguredFeatureMixin}; trees of woods it does not know are left as they are.
 */
public final class HearthTrees {

    /** Placed without making the neighbours look again. */
    private static final int FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_ALL;

    private HearthTrees() {
    }

    public static boolean here(WorldGenLevel level) {
        return Hearthlands.in(level.getLevel());
    }

    /** What {@code config} is there, or null. */
    @Nullable
    public static HearthTree kind(TreeConfiguration config, RandomSource random, BlockPos pos) {
        Block log = config.trunkProvider.getState(random, pos).getBlock();
        Block leaf = config.foliageProvider.getState(random, pos).getBlock();
        boolean giant = config.trunkPlacer instanceof GiantTrunkPlacer; // (the great jungle's is one too)
        if (log == Blocks.OAK_LOG) {
            if (leaf == Blocks.AZALEA_LEAVES || leaf == Blocks.FLOWERING_AZALEA_LEAVES) {
                return HearthTree.AZALEA;
            }
            if (leaf != Blocks.OAK_LEAVES) {
                return null;
            }
            return config.trunkPlacer instanceof FancyTrunkPlacer ? HearthTree.GREAT_OAK
                    : config.decorators.stream().anyMatch(LeaveVineDecorator.class::isInstance) ? HearthTree.SWAMP_OAK : HearthTree.OAK;
        }
        if (log == Blocks.BIRCH_LOG && leaf == Blocks.BIRCH_LEAVES) {
            // (the tall birches' trunks may grow by six more)
            int high = 0;
            for (int i = 0; i < 6; i++) {
                high = Math.max(high, config.trunkPlacer.getTreeHeight(random));
            }
            return high > 7 ? HearthTree.TALL_BIRCH : HearthTree.BIRCH;
        }
        if (log == Blocks.BIRCH_LOG && (leaf == OtherSide.VIOLET_BIRCH_LEAVES.get() || leaf == OtherSide.GLOWING_VIOLET_BIRCH_LEAVES.get())) {
            // told apart by their crowns, as data/otherside/worldgen/configured_feature/violet_*.json give them
            return config.foliagePlacer instanceof BushFoliagePlacer ? HearthTree.BUSH
                    : !(config.foliagePlacer instanceof FancyFoliagePlacer) ? HearthTree.YOUNG_VIOLET
                    : config.foliagePlacer.foliageHeight(random, 16, config) > 5 ? HearthTree.GREAT_VIOLET : HearthTree.VIOLET;
        }
        if (log == Blocks.SPRUCE_LOG && leaf == Blocks.SPRUCE_LEAVES) {
            if (giant) {
                // the crown of a great pine is short
                return config.foliagePlacer instanceof MegaPineFoliagePlacer
                        && config.foliagePlacer.foliageHeight(random, 20, config) < 10 ? HearthTree.GREAT_PINE : HearthTree.GREAT_SPRUCE;
            }
            return config.foliagePlacer instanceof PineFoliagePlacer ? HearthTree.PINE : HearthTree.SPRUCE;
        }
        if (log == Blocks.JUNGLE_LOG) {
            return leaf == Blocks.OAK_LEAVES ? HearthTree.BUSH : leaf != Blocks.JUNGLE_LEAVES ? null : giant ? HearthTree.GREAT_JUNGLE : HearthTree.JUNGLE;
        }
        return log == Blocks.ACACIA_LOG && leaf == Blocks.ACACIA_LEAVES ? HearthTree.ACACIA
                : log == Blocks.DARK_OAK_LOG && leaf == Blocks.DARK_OAK_LEAVES ? HearthTree.DARK_OAK
                : log == Blocks.CHERRY_LOG && leaf == Blocks.CHERRY_LEAVES ? HearthTree.CHERRY
                : log == Blocks.MANGROVE_LOG && leaf == Blocks.MANGROVE_LEAVES ? HearthTree.MANGROVE : null;
    }

    /** Grows a tree of {@code kind} with its foot at {@code pos}; false where there is no room for it. */
    public static boolean grow(WorldGenLevel level, HearthTree kind, TreeConfiguration config, RandomSource from, BlockPos pos) {
        RandomSource random = RandomSource.create(from.nextLong());
        int height = kind.least + random.nextInt(kind.most - kind.least + 1);
        height = Math.min(height, room(level, kind, pos, height + 2) - 1);
        if (height < kind.least || pos.getY() + height + 5 >= level.getMaxBuildHeight() || pos.getY() <= level.getMinBuildHeight() + 6
                || crowded(level, kind, pos)) {
            return false;
        }
        TreeSketch sketch = kind.sketch(random, height);

        // what of it fits in the world
        Long2ByteLinkedOpenHashMap fits = new Long2ByteLinkedOpenHashMap();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        List<BlockPos> feet = new ArrayList<>();
        for (var cell : sketch.cells.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            int y = BlockPos.getY(cell.getLongKey());
            at.setWithOffset(pos, BlockPos.getX(cell.getLongKey()), y, BlockPos.getZ(cell.getLongKey()));
            BlockState there = level.getBlockState(at);
            if (part == TreeSketch.LEAF ? there.isAir() || there.is(BlockTags.REPLACEABLE_BY_TREES) && !there.is(BlockTags.LEAVES) && there.getFluidState().isEmpty()
                    : open(there) || part == TreeSketch.ROOT && (there.is(BlockTags.MANGROVE_ROOTS_CAN_GROW_THROUGH) || there.is(Blocks.MUD))) {
                fits.put(cell.getLongKey(), part);
                if (TreeSketch.wood(part) && y == 0 && part != TreeSketch.ROOT) {
                    feet.add(at.immutable());
                }
            }
        }
        var held = TreeSketch.held(fits);
        Set<BlockPos> logs = new LinkedHashSet<>();
        Set<BlockPos> leaves = new LinkedHashSet<>();
        Set<BlockPos> roots = new LinkedHashSet<>();
        for (var cell : fits.long2ByteEntrySet()) {
            byte part = cell.getByteValue();
            byte far = held.get(cell.getLongKey());
            if (part == TreeSketch.LEAF && far == 0) {
                continue;
            }
            BlockPos to = pos.offset(BlockPos.getX(cell.getLongKey()), BlockPos.getY(cell.getLongKey()), BlockPos.getZ(cell.getLongKey()));
            if (part == TreeSketch.LEAF) {
                BlockState leaf = config.foliageProvider.getState(random, to);
                level.setBlock(to, leaf.trySetValue(BlockStateProperties.DISTANCE, (int) far), FLAGS);
                leaves.add(to);
            } else if (part == TreeSketch.ROOT) {
                root(level, to);
                roots.add(to);
            } else {
                level.setBlock(to, wood(config, random, to, part), FLAGS);
                logs.add(to);
            }
        }
        // the feet go on down to the ground, and stand on earth
        for (BlockPos foot : feet) {
            at.set(foot).move(Direction.DOWN);
            for (int i = 0; i < 5 && open(level.getBlockState(at)); i++, at.move(Direction.DOWN)) {
                level.setBlock(at, wood(config, random, at, TreeSketch.LOG_Y), FLAGS);
            }
            BlockState ground = level.getBlockState(at);
            if (config.forceDirt || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MYCELIUM)) {
                if (ground.is(BlockTags.DIRT)) {
                    level.setBlock(at, config.dirtProvider.getState(random, at), FLAGS);
                }
            }
        }
        if (logs.isEmpty()) {
            return false;
        }
        TreeDecorator.Context context = new TreeDecorator.Context(level, (to, state) -> level.setBlock(to, state, FLAGS), random, logs, leaves, Set.of());
        for (TreeDecorator decorator : config.decorators) {
            // (one leaf in four with a vine is right for the game's small crowns; these get fewer and longer ones)
            if (decorator instanceof LeaveVineDecorator) {
                vines(level, random, leaves, kind == HearthTree.SWAMP_OAK ? 22 : kind == HearthTree.GREAT_JUNGLE ? 26 : 9);
            } else {
                decorator.place(context);
            }
        }
        return true;
    }

    private static boolean open(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }

    /** How many blocks up from {@code pos} the trunk has free before it, {@code most} at the most. */
    private static int room(WorldGenLevel level, HearthTree kind, BlockPos pos, int most) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < most; y++) {
            for (int i = 0; i < (kind.wide ? 4 : 1); i++) {
                BlockState there = level.getBlockState(at.setWithOffset(pos, i & 1, y, i >> 1));
                if (!open(there) && !there.is(BlockTags.SAPLINGS)) {
                    return y;
                }
            }
        }
        return most;
    }

    /** Whether another trunk stands too near for this kind. */
    private static boolean crowded(WorldGenLevel level, HearthTree kind, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int far = kind.apart;
        for (int x = -far; x <= far + (kind.wide ? 1 : 0); x++) {
            for (int z = -far; z <= far + (kind.wide ? 1 : 0); z++) {
                if (level.getBlockState(at.setWithOffset(pos, x, 2, z)).is(BlockTags.LOGS)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static BlockState wood(TreeConfiguration config, RandomSource random, BlockPos at, byte part) {
        BlockState log = config.trunkProvider.getState(random, at);
        if (part == TreeSketch.WOOD) {
            Block bark = log.is(Blocks.OAK_LOG) ? Blocks.OAK_WOOD : log.is(Blocks.BIRCH_LOG) ? Blocks.BIRCH_WOOD : log.is(Blocks.SPRUCE_LOG) ? Blocks.SPRUCE_WOOD
                    : log.is(Blocks.JUNGLE_LOG) ? Blocks.JUNGLE_WOOD : log.is(Blocks.ACACIA_LOG) ? Blocks.ACACIA_WOOD : log.is(Blocks.DARK_OAK_LOG) ? Blocks.DARK_OAK_WOOD
                    : log.is(Blocks.CHERRY_LOG) ? Blocks.CHERRY_WOOD : log.is(Blocks.MANGROVE_LOG) ? Blocks.MANGROVE_WOOD : null;
            if (bark != null) {
                return bark.defaultBlockState();
            }
        }
        return log.trySetValue(BlockStateProperties.AXIS, part == TreeSketch.LOG_X ? Direction.Axis.X : part == TreeSketch.LOG_Z ? Direction.Axis.Z : Direction.Axis.Y);
    }

    /** A mangrove's root: full of water in the water, of mud in the mud. */
    private static void root(WorldGenLevel level, BlockPos at) {
        BlockState there = level.getBlockState(at);
        if (there.is(Blocks.MUD) || there.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
            level.setBlock(at, Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState(), FLAGS);
        } else {
            level.setBlock(at, Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, there.getFluidState().is(FluidTags.WATER)), FLAGS);
        }
    }

    /** Long vines down from the edges of the crown. */
    private static void vines(WorldGenLevel level, RandomSource random, Set<BlockPos> leaves, int count) {
        List<BlockPos> all = new ArrayList<>(leaves);
        for (int i = 0; i < count * 4 && count > 0 && !all.isEmpty(); i++) {
            BlockPos leaf = all.get(random.nextInt(all.size()));
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos.MutableBlockPos at = leaf.mutable().move(side);
            if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.below())) {
                continue;
            }
            count--;
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side.getOpposite()), true);
            for (int n = 3 + random.nextInt(8); n > 0 && level.isEmptyBlock(at); n--, at.move(Direction.DOWN)) {
                level.setBlock(at, vine, FLAGS);
            }
        }
    }
}
