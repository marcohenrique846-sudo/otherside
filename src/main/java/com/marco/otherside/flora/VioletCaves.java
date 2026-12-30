package com.marco.otherside.flora;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.SmallDripleafBlock;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Optional;

/**
 * 1.102.0: the Violet Lush Caves, a variation of the lush caves whose every plant is violet, and what is found only there: vines whose
 * shining berries poison whoever eats them and now and then let a drop of their poison fall ({@link PoisonDropEntity}), and the Vesperite,
 * a violet gem as rare as the diamond. Where they lie: {@link com.marco.otherside.hearth.HearthBiomeSource}. The plants wear the game's
 * own textures through a palette of violets (an atlas source); that, the models, loot, tags and features: {@code tools/violet_1102_assets.py}.
 */
public final class VioletCaves {

    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, id("violet_lush_caves"));
    /** How long a drop poisons (2.5 s), and a berry eaten. */
    public static final int DROP_POISON = 50;
    public static final int BERRY_POISON = 100;
    /** One random tick of a berry in so many lets a drop fall (each block gets one a minute or so). */
    private static final int DRIP = 5;

    private static final TreeGrower AZALEA = new TreeGrower("otherside:violet_azalea", Optional.empty(), Optional.of(feature("violet_azalea_tree")), Optional.empty());
    private static final ResourceKey<ConfiguredFeature<?, ?>> MOSS_PATCH = feature("violet_moss_patch_bonemeal");

    public static final DeferredBlock<Moss> MOSS = OtherSide.BLOCKS.registerBlock("violet_moss_block", Moss::new, copy(Blocks.MOSS_BLOCK));
    public static final DeferredBlock<CarpetBlock> CARPET = OtherSide.BLOCKS.registerBlock("violet_moss_carpet", CarpetBlock::new, copy(Blocks.MOSS_CARPET));
    public static final DeferredBlock<Azalea> AZALEA_BUSH = OtherSide.BLOCKS.registerBlock("violet_azalea", Azalea::new, copy(Blocks.AZALEA));
    public static final DeferredBlock<Azalea> FLOWERING_AZALEA = OtherSide.BLOCKS.registerBlock("flowering_violet_azalea", Azalea::new, copy(Blocks.FLOWERING_AZALEA));
    public static final DeferredBlock<LeavesBlock> LEAVES = OtherSide.BLOCKS.registerBlock("violet_azalea_leaves", LeavesBlock::new, copy(Blocks.AZALEA_LEAVES));
    public static final DeferredBlock<LeavesBlock> FLOWERING_LEAVES = OtherSide.BLOCKS.registerBlock("flowering_violet_azalea_leaves", LeavesBlock::new,
            copy(Blocks.FLOWERING_AZALEA_LEAVES));
    public static final DeferredBlock<Vines> VINES = OtherSide.BLOCKS.registerBlock("violet_cave_vines", Vines::new, copy(Blocks.CAVE_VINES));
    public static final DeferredBlock<VinesPlant> VINES_PLANT = OtherSide.BLOCKS.registerBlock("violet_cave_vines_plant", VinesPlant::new,
            copy(Blocks.CAVE_VINES_PLANT).randomTicks());
    public static final DeferredBlock<Blossom> BLOSSOM = OtherSide.BLOCKS.registerBlock("violet_spore_blossom", Blossom::new, copy(Blocks.SPORE_BLOSSOM));
    public static final DeferredBlock<BigLeaf> BIG_DRIPLEAF = OtherSide.BLOCKS.registerBlock("violet_big_dripleaf", BigLeaf::new, copy(Blocks.BIG_DRIPLEAF));
    public static final DeferredBlock<BigStem> BIG_DRIPLEAF_STEM = OtherSide.BLOCKS.registerBlock("violet_big_dripleaf_stem", BigStem::new, copy(Blocks.BIG_DRIPLEAF_STEM));
    public static final DeferredBlock<SmallLeaf> SMALL_DRIPLEAF = OtherSide.BLOCKS.registerBlock("violet_small_dripleaf", SmallLeaf::new, copy(Blocks.SMALL_DRIPLEAF));

    public static final DeferredItem<BlockItem> MOSS_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(MOSS);
    public static final DeferredItem<BlockItem> CARPET_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(CARPET);
    public static final DeferredItem<BlockItem> AZALEA_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(AZALEA_BUSH);
    public static final DeferredItem<BlockItem> FLOWERING_AZALEA_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(FLOWERING_AZALEA);
    public static final DeferredItem<BlockItem> LEAVES_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(LEAVES);
    public static final DeferredItem<BlockItem> FLOWERING_LEAVES_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(FLOWERING_LEAVES);
    public static final DeferredItem<BlockItem> BLOSSOM_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(BLOSSOM);
    public static final DeferredItem<BlockItem> BIG_DRIPLEAF_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(BIG_DRIPLEAF);
    public static final DeferredItem<DoubleHighBlockItem> SMALL_DRIPLEAF_ITEM = OtherSide.ITEMS.register("violet_small_dripleaf",
            () -> new DoubleHighBlockItem(SMALL_DRIPLEAF.get(), new Item.Properties()));
    /** Eaten they feed as the glow berries do, and poison; on a ceiling they are planted. */
    public static final DeferredItem<ItemNameBlockItem> BERRIES = OtherSide.ITEMS.register("violet_glow_berries", () -> new ItemNameBlockItem(VINES.get(),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.POISON, BERRY_POISON), 1.0F).build())));

    public static final DeferredBlock<DropExperienceBlock> ORE = OtherSide.BLOCKS.registerBlock("vesperite_ore", p -> new DropExperienceBlock(UniformInt.of(3, 7), p),
            copy(Blocks.DIAMOND_ORE).lightLevel(s -> 3));
    public static final DeferredBlock<DropExperienceBlock> DEEP_ORE = OtherSide.BLOCKS.registerBlock("deepslate_vesperite_ore", p -> new DropExperienceBlock(UniformInt.of(3, 7), p),
            copy(Blocks.DEEPSLATE_DIAMOND_ORE).lightLevel(s -> 3));
    public static final DeferredItem<BlockItem> ORE_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(ORE);
    public static final DeferredItem<BlockItem> DEEP_ORE_ITEM = OtherSide.ITEMS.registerSimpleBlockItem(DEEP_ORE);
    /** As the ore gives it; a furnace makes the bar of it. */
    public static final DeferredItem<Item> RAW_VESPERITE = OtherSide.ITEMS.registerSimpleItem("raw_vesperite", new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    /** The bar. */
    public static final DeferredItem<Item> VESPERITE = OtherSide.ITEMS.registerSimpleItem("vesperite", new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));

    public static final DeferredHolder<EntityType<?>, EntityType<PoisonDropEntity>> POISON_DROP = OtherSide.ENTITY_TYPES.register("poison_drop",
            () -> EntityType.Builder.<PoisonDropEntity>of(PoisonDropEntity::new, MobCategory.MISC).sized(0.15F, 0.15F).noSave().noSummon().clientTrackingRange(4).updateInterval(10)
                    .build("poison_drop"));

    private VioletCaves() {
    }

    /** Loads the class, so that all of it is registered. */
    public static void register() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> feature(String path) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, id(path));
    }

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block).mapColor(MapColor.COLOR_PURPLE);
    }

    // ------------------------------------------------------------------------------------------------------------------ the moss and the azalea

    public static class Moss extends MossBlock {
        public Moss(Properties properties) {
            super(properties);
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            level.registryAccess().registry(Registries.CONFIGURED_FEATURE).flatMap(r -> r.getHolder(MOSS_PATCH))
                    .ifPresent(f -> f.value().place(level, level.getChunkSource().getGenerator(), random, pos.above()));
        }
    }

    public static class Azalea extends AzaleaBlock {
        public Azalea(Properties properties) {
            super(properties);
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            AZALEA.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the vines and their poison

    private static InteractionResult pick(Player player, BlockState state, Level level, BlockPos pos) {
        if (!state.getValue(CaveVines.BERRIES)) {
            return InteractionResult.PASS;
        }
        Block.popResource(level, pos, new ItemStack(BERRIES.get()));
        level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, Mth.randomBetween(level.random, 0.6F, 0.9F));
        BlockState bare = state.setValue(CaveVines.BERRIES, false);
        level.setBlock(pos, bare, 2);
        level.gameEvent(net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, pos, net.minecraft.world.level.gameevent.GameEvent.Context.of(player, bare));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Now and then, where there are berries and nothing right under them, a drop falls. */
    private static void drip(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CaveVines.BERRIES) && random.nextInt(DRIP) == 0) {
            BlockPos under = pos.below();
            BlockState below = level.getBlockState(under);
            if (below.getCollisionShape(level, under).isEmpty() && below.getFluidState().isEmpty()) {
                fall(level, pos);
            }
        }
    }

    /** A drop let go from the berries at {@code pos}. */
    public static PoisonDropEntity fall(ServerLevel level, BlockPos pos) {
        PoisonDropEntity drop = new PoisonDropEntity(POISON_DROP.get(), level);
        drop.setPos(pos.getX() + 0.3D + level.random.nextDouble() * 0.4D, pos.getY() + 0.1D, pos.getZ() + 0.3D + level.random.nextDouble() * 0.4D);
        level.addFreshEntity(drop);
        return drop;
    }

    public static class Vines extends CaveVinesBlock {
        public Vines(Properties properties) {
            super(properties);
        }

        @Override
        protected Block getBodyBlock() {
            return VINES_PLANT.get();
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (super.isRandomlyTicking(state)) {
                super.randomTick(state, level, pos, random);
            }
            drip(state, level, pos, random);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(VioletCaves.BERRIES.get());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return pick(player, state, level, pos);
        }
    }

    public static class VinesPlant extends CaveVinesPlantBlock {
        public VinesPlant(Properties properties) {
            super(properties);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return VINES.get();
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return state.getValue(BERRIES);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            drip(state, level, pos, random);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(VioletCaves.BERRIES.get());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return pick(player, state, level, pos);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the blossom

    /** Motes of violet light instead of green spores. */
    public static class Blossom extends SporeBlossomBlock {
        public Blossom(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 5; i++) {
                at.set(pos.getX() + Mth.nextInt(random, -8, 8), pos.getY() - random.nextInt(9), pos.getZ() + Mth.nextInt(random, -8, 8));
                if (!level.getBlockState(at).isCollisionShapeFullBlock(level, at)) {
                    level.addParticle(Hearthlands.VIOLET_MOTE.get(), at.getX() + random.nextDouble(), at.getY() + random.nextDouble(), at.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the dripleaves

    private static BlockState still(Block block, FluidState fluid, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, fluid.isSourceOfType(Fluids.WATER)).setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    private static boolean free(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !level.isOutsideBuildHeight(pos) && (state.isAir() || state.is(Blocks.WATER) || state.is(SMALL_DRIPLEAF.get()));
    }

    /** One block taller: what was the leaf at {@code pos} a stem, a leaf over it. */
    private static void taller(LevelAccessor level, BlockPos pos, Direction facing) {
        BlockPos up = pos.above();
        if (free(level, up)) {
            FluidState wet = level.getFluidState(up);
            level.setBlock(pos, still(BIG_DRIPLEAF_STEM.get(), level.getFluidState(pos), facing), 3);
            level.setBlock(up, still(BIG_DRIPLEAF.get(), wet, facing), 3);
        }
    }

    public static class BigLeaf extends BigDripleafBlock {
        public BigLeaf(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) || below.is(BIG_DRIPLEAF_STEM.get()) || below.is(BlockTags.BIG_DRIPLEAF_PLACEABLE);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos at) {
            if (direction == Direction.UP && neighbour.is(this)) {
                return BIG_DRIPLEAF_STEM.get().withPropertiesOf(state);
            }
            return super.updateShape(state, direction, neighbour, level, pos, at);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return free(level, pos.above());
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            taller(level, pos, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
            BlockState state = super.getStateForPlacement(context);
            return below.is(this) || below.is(BIG_DRIPLEAF_STEM.get())
                    ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, below.getValue(BlockStateProperties.HORIZONTAL_FACING)) : state;
        }
    }

    public static class BigStem extends BigDripleafStemBlock {
        public BigStem(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockState below = level.getBlockState(pos.below());
            BlockState above = level.getBlockState(pos.above());
            return (below.is(this) || below.is(BlockTags.BIG_DRIPLEAF_PLACEABLE)) && (above.is(this) || above.is(BIG_DRIPLEAF.get()));
        }

        private Optional<BlockPos> top(LevelReader level, BlockPos pos) {
            return net.minecraft.BlockUtil.getTopConnectedBlock(level, pos, this, Direction.UP, BIG_DRIPLEAF.get());
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return this.top(level, pos).filter(p -> free(level, p.above())).isPresent();
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            this.top(level, pos).ifPresent(p -> taller(level, p, state.getValue(FACING)));
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(BIG_DRIPLEAF.get());
        }
    }

    public static class SmallLeaf extends SmallDripleafBlock {
        public SmallLeaf(Properties properties) {
            super(properties);
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockPos foot = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            if (!level.getBlockState(foot).is(this)) {
                return;
            }
            Direction facing = state.getValue(FACING);
            BlockPos up = foot.above();
            level.setBlock(up, level.getFluidState(up).createLegacyBlock(), 18);
            int high = Mth.nextInt(random, 2, 5);
            BlockPos at = foot;
            while (at.getY() - foot.getY() < high - 1 && free(level, at.above())) {
                level.setBlock(at, still(BIG_DRIPLEAF_STEM.get(), level.getFluidState(at), facing), 18);
                at = at.above();
            }
            level.setBlock(at, still(BIG_DRIPLEAF.get(), level.getFluidState(at), facing), 3);
        }
    }
}
