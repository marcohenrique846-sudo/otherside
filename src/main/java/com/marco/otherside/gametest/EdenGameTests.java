package com.marco.otherside.gametest;

import com.marco.otherside.OtherSide;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenBlocks;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.EdenTree;
import com.marco.otherside.eden.EdenTreeFeature;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What came in 1.104.0 with the Crimson Eden: its land, its trees, its blocks and what they are made of and good for. */
@GameTestHolder(OtherSide.MODID)
@PrefixGameTestTemplate(false)
public final class EdenGameTests {

    private EdenGameTests() {
    }

    /** Every block of it drops something, is dug with something, has a name's item; the tags and the recipes are there. */
    @GameTest(template = "flat17")
    public static void testEdenBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack shears = new ItemStack(Items.SHEARS);
        BlockPos at = helper.absolutePos(new BlockPos(5, 3, 5));
        int seen = 0;
        for (var stack : CrimsonEden.tab()) {
            if (stack.get().getItem() instanceof BlockItem item) {
                Block block = item.getBlock();
                BlockState state = block.defaultBlockState();
                seen++;
                if (block instanceof DoublePlantBlock) { // (it asks whether its other half is there)
                    level.setBlock(at.below(), EdenBlocks.TURF.get().defaultBlockState(), 2);
                    DoublePlantBlock.placeAt(level, state, at, 2);
                }
                helper.assertTrue(!Block.getDrops(state, level, at, null, null, shears).isEmpty(), "Drops something: " + block);
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                helper.assertTrue(level.getServer().reloadableRegistries().getKeys(Registries.LOOT_TABLE).contains(id.withPrefix("blocks/")), "Has a table: " + id);
            }
        }
        helper.assertTrue(seen > 30, "All of them: " + seen);
        helper.assertTrue(Block.getDrops(EdenBlocks.TURF.get().defaultBlockState(), level, at, null).getFirst().is(EdenBlocks.STONE.get().asItem()), "Under the turf lies the stone");
        helper.assertTrue(EdenBlocks.LOG.get().defaultBlockState().is(BlockTags.LOGS_THAT_BURN) && EdenBlocks.PLANKS.get().defaultBlockState().is(BlockTags.PLANKS), "Wood is wood");
        helper.assertTrue(EdenBlocks.LEAVES.get().defaultBlockState().is(BlockTags.LEAVES) && EdenBlocks.FLOWERING_LEAVES.get().defaultBlockState().is(BlockTags.LEAVES), "Leaves are leaves");
        helper.assertTrue(EdenBlocks.STONE.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) && EdenBlocks.SAND.get().defaultBlockState().is(BlockTags.SAND), "Stone and sand");
        helper.assertTrue(EdenBlocks.TURF.get().defaultBlockState().is(BlockTags.ANIMALS_SPAWNABLE_ON) && EdenBlocks.VEIL_TIP.get().defaultBlockState().is(BlockTags.CLIMBABLE), "Animals live on the turf, and veils are climbed");
        var recipes = level.getRecipeManager();
        for (String name : List.of("planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "button", "pressure_plate", "wood")) {
            helper.assertTrue(recipes.byKey(id("blushwood_" + name)).isPresent(), "A recipe for the " + name);
        }
        for (String name : List.of("dawnstone_bricks", "dawnstone_brick_stairs", "dawnstone_brick_slab", "dawnstone_brick_wall", "dawnstone_brick_slab_from_dawnstone_stonecutting", "blushwood_planks_from_veilcap_stem")) {
            helper.assertTrue(recipes.byKey(id(name)).isPresent(), "A recipe: " + name);
        }
        helper.succeed();
    }

    /** Its six biomes are there, with what grows in them, their animals and nothing hostile. */
    @GameTest(template = "flat17")
    public static void testEdenBiomes(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        for (ResourceKey<Biome> key : List.of(CrimsonEden.FOREST, CrimsonEden.GROVE, CrimsonEden.MEADOWS, CrimsonEden.SHALLOWS, CrimsonEden.EMBER, CrimsonEden.OCEAN)) {
            Biome biome = biomes.get(key);
            helper.assertTrue(biome != null, "There is " + key.location());
            helper.assertTrue(biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).isEmpty(), "No monsters in " + key.location());
            helper.assertTrue(key == CrimsonEden.OCEAN || !biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).isEmpty(), "Animals in " + key.location());
            helper.assertTrue(key != CrimsonEden.EMBER || biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().stream().anyMatch(e -> e.type == OtherSide.CRIMSON_CROCODILE.get()),
                    "The red crocodiles live in the fen");
            helper.assertTrue(biome.getGenerationSettings().features().stream().mapToLong(net.minecraft.core.HolderSet::size).sum() >= 3, "Things grow in " + key.location());
        }
        for (String name : List.of("blushwood", "blushwood_young", "blushwood_great", "veilcap_bell", "veilcap_broad", "emberwood", "emberwood_young", "goldwillow", "goldwillow_young")) {
            helper.assertTrue(access.registryOrThrow(Registries.CONFIGURED_FEATURE).containsKey(id(name)), "What the saplings grow into: " + name);
        }
        helper.succeed();
    }

    /** The land is land and sea both, of all its kinds, and leaves the sky open over itself. */
    @GameTest(template = "flat17")
    public static void testEdenLand(GameTestHelper helper) {
        EdenLand land = new EdenLand(20261231L);
        EnumSet<EdenLand.Kind> kinds = EnumSet.noneOf(EdenLand.Kind.class);
        int dry = 0;
        int highest = 0;
        for (int i = 0; i < 1600; i++) {
            int x = (i % 40 - 20) * 61;
            int z = (i / 40 - 20) * 61;
            int top = land.top(x, z);
            kinds.add(land.kindAt(x, z));
            dry += top > EdenLand.SEA ? 1 : 0;
            highest = Math.max(highest, top);
        }
        helper.assertTrue(kinds.size() == EdenLand.Kind.values().length, "All kinds of land: " + kinds);
        helper.assertTrue(dry > 1600 * 0.35 && dry < 1600 * 0.85, "Land and water both: " + dry);
        helper.assertTrue(highest < EdenLand.TOP && EdenLand.HEIGHT - highest > 100, "A high sky over the highest land: " + highest);
        helper.succeed();
    }

    /** One comes down on dry, firm ground under the open sky. */
    @GameTest(template = "flat17", timeoutTicks = 400)
    public static void testEdenLanding(GameTestHelper helper) {
        ServerLevel eden = helper.getLevel().getServer().getLevel(CrimsonEden.LEVEL);
        if (eden == null) { // (the tests' server has only the game's own dimensions)
            helper.succeed();
            return;
        }
        for (BlockPos near : List.of(new BlockPos(0, 64, 0), new BlockPos(3000, 64, -1200))) {
            BlockPos at = CrimsonEden.landing(eden, near);
            helper.assertTrue(eden.getBlockState(at.below()).isSolid(), "Firm: " + eden.getBlockState(at.below()));
            helper.assertTrue(eden.isEmptyBlock(at.above()) && eden.getFluidState(at).isEmpty(), "Dry and free");
            helper.assertTrue(eden.canSeeSky(at), "Under the sky");
            helper.assertTrue(Math.hypot(at.getX() - near.getX(), at.getZ() - near.getZ()) < 260.0D, "Not far: " + at);
        }
        helper.succeed();
    }

    /** Each kind grows on the turf; a tree's leaves hang on its wood, and none of them would wither. */
    @GameTest(template = "flat17", timeoutTicks = 200)
    public static void testEdenTrees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos foot = helper.absolutePos(new BlockPos(8, 1, 8)).above(120);
        int n = 0;
        for (EdenTree kind : EdenTree.values()) {
            BlockPos at = foot.above(n++ % 2 == 0 ? 0 : 1);
            clear(level, foot);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-9, -1, -9), at.offset(9, -1, 9))) {
                level.setBlock(p, (kind.golden() ? com.marco.otherside.eden.GardenBlocks.TURF : kind.ember() ? com.marco.otherside.eden.EmberBlocks.TURF : EdenBlocks.TURF).get().defaultBlockState(), 2);
            }
            helper.assertTrue(EdenTreeFeature.grow(level, kind, RandomSource.create(77L), at), "Grows: " + kind);
            int stem = 0;
            int crown = 0;
            int lost = 0;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-20, 0, -20), at.offset(20, 50, 20))) {
                BlockState state = level.getBlockState(p);
                if (state.is(BlockTags.LOGS) || state.is(EdenBlocks.STEM.get())) {
                    stem++;
                } else if (state.is(BlockTags.LEAVES)) {
                    crown++;
                    lost += state.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) >= 7 ? 1 : 0;
                } else if (state.is(EdenBlocks.CAP.get())) {
                    crown++;
                }
            }
            helper.assertTrue(stem > 0 && crown > 5, kind + " has wood and a crown: " + stem + ", " + crown);
            helper.assertTrue(lost == 0, kind + " keeps its leaves, not: " + lost + " of " + crown);
        }
        clear(level, foot);
        helper.succeed();
    }

    private static void clear(ServerLevel level, BlockPos foot) {
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-21, -2, -21), foot.offset(21, 52, 21))) {
            if (!level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }
}
