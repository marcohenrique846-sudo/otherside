package com.marco.otherside.flesh;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 1.106.0: what the flesh bunker is made of and furnished with (textures and models: tools/bunker_1106_assets.py). */
public final class Bunker {

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.0F, 12.0F).sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<Block> BRICKS = OtherSide.BLOCKS.registerBlock("bunker_bricks", Block::new, stone());
    public static final DeferredBlock<StairBlock> BRICK_STAIRS = OtherSide.BLOCKS.register("bunker_brick_stairs", () -> new StairBlock(BRICKS.get().defaultBlockState(), stone()));
    public static final DeferredBlock<SlabBlock> BRICK_SLAB = OtherSide.BLOCKS.registerBlock("bunker_brick_slab", SlabBlock::new, stone());
    public static final DeferredBlock<Block> TILES = OtherSide.BLOCKS.registerBlock("lab_tiles", Block::new, stone().mapColor(MapColor.QUARTZ));
    /** The glass of the great tank: nothing but what is in it breaks it. */
    public static final DeferredBlock<TransparentBlock> TANK_GLASS = OtherSide.BLOCKS.registerBlock("tank_glass", TransparentBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
            .strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).noLootTable().noOcclusion().isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<Lamp> LAMP = OtherSide.BLOCKS.registerBlock("lab_lamp", Lamp::new, metal().strength(0.5F).lightLevel(s -> 15).noCollission());
    public static final DeferredBlock<Console> CONSOLE = OtherSide.BLOCKS.registerBlock("lab_console", Console::new, metal().lightLevel(s -> 5));
    public static final DeferredBlock<Panel> PANEL = OtherSide.BLOCKS.registerBlock("lab_panel", Panel::new, metal().lightLevel(s -> 3));
    public static final DeferredBlock<Prop> BARREL = OtherSide.BLOCKS.registerBlock("biohazard_barrel", p -> new Prop(p, Block.box(2, 0, 2, 14, 16, 14)), metal().mapColor(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Stain> STAIN = OtherSide.BLOCKS.registerBlock("blood_stain", Stain::new, BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).instabreak()
            .sound(SoundType.SLIME_BLOCK).noCollission().noOcclusion().replaceable().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<Block> HAZARD = OtherSide.BLOCKS.registerBlock("lab_hazard", Block::new, stone().mapColor(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Prop> CHAIR = OtherSide.BLOCKS.registerBlock("lab_chair", p -> new Prop(p, Block.box(3, 0, 3, 13, 10, 13)), metal().strength(0.8F).sound(SoundType.WOOL));
    public static final DeferredBlock<Prop> CYLINDER = OtherSide.BLOCKS.registerBlock("gas_cylinder", p -> new Prop(p, Block.box(4, 0, 4, 12, 24, 12)), metal());
    public static final DeferredBlock<Prop> ARM = OtherSide.BLOCKS.registerBlock("lab_arm", p -> new Prop(p, Block.box(5, 0, 5, 11, 16, 11)), metal().noCollission());
    public static final DeferredBlock<Prop> CABLES = OtherSide.BLOCKS.registerBlock("lab_cables", p -> new Prop(p, Block.box(1, 0, 0, 15, 3, 16)), metal().strength(0.4F).noCollission());
    public static final DeferredBlock<Prop> PUMP = OtherSide.BLOCKS.registerBlock("lab_pump", p -> new Prop(p, Block.box(1, 0, 4, 15, 14, 15)), metal());
    public static final DeferredBlock<Prop> CART = OtherSide.BLOCKS.registerBlock("lab_cart", p -> new Prop(p, Block.box(1, 0, 2, 15, 14, 14)), metal().strength(1.0F));

    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(item(BRICKS), item(BRICK_STAIRS), item(BRICK_SLAB), item(TILES), item(TANK_GLASS), item(LAMP), item(CONSOLE), item(PANEL), item(BARREL), item(CYLINDER), item(CHAIR), item(ARM), item(CART), item(PUMP), item(CABLES), item(HAZARD), item(STAIN));

    /** What is left of the Flesh Amalgam. */
    public static final DeferredItem<Item> FLESH_TENTACLE = OtherSide.ITEMS.registerSimpleItem("flesh_tentacle", new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant());

    private Bunker() {
    }

    private static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> block) {
        return OtherSide.ITEMS.registerSimpleBlockItem(block.getId().getPath(), (Supplier<? extends Block>) block);
    }

    /** Its part of the creative tab. */
    public static List<Supplier<net.minecraft.world.item.ItemStack>> tab() {
        List<Supplier<net.minecraft.world.item.ItemStack>> tab = new java.util.ArrayList<>();
        ITEMS.forEach(item -> tab.add(() -> new net.minecraft.world.item.ItemStack(item.get())));
        tab.add(() -> new net.minecraft.world.item.ItemStack(FLESH_TENTACLE.get()));
        return tab;
    }

    public static void init() {
    }

    /** A tube of light against a wall or, one of two ways, a ceiling. */
    public static class Lamp extends Block {

        public static final MapCodec<Lamp> CODEC = simpleCodec(Lamp::new);
        /** The way its light falls: away from what it hangs on. */
        public static final DirectionProperty FACING = BlockStateProperties.FACING;
        public static final BooleanProperty TURNED = BooleanProperty.create("turned");
        private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(Direction.DOWN, box(0, 12, 0, 16, 16, 16), Direction.UP, box(0, 0, 0, 16, 4, 16), Direction.NORTH, box(0, 5, 12, 16, 11, 16),
                Direction.SOUTH, box(0, 5, 0, 16, 11, 4), Direction.WEST, box(12, 5, 0, 16, 11, 16), Direction.EAST, box(0, 5, 0, 4, 11, 16)));

        public Lamp(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(TURNED, false));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, TURNED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(TURNED, context.getHorizontalDirection().getAxis() == Direction.Axis.X);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING));
        }

        @Override
        protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            boolean quarter = rotation == net.minecraft.world.level.block.Rotation.CLOCKWISE_90 || rotation == net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(TURNED, state.getValue(TURNED) ^ quarter);
        }
    }

    private abstract static class Facing extends HorizontalDirectionalBlock {

        Facing(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
    }

    /** A desk of switches and screens. */
    public static class Console extends Facing {

        public static final MapCodec<Console> CODEC = simpleCodec(Console::new);
        private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 11, 16));

        public Console(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Console> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** A box of fuses on a wall. */
    public static class Panel extends Facing {

        public static final MapCodec<Panel> CODEC = simpleCodec(Panel::new);

        public Panel(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Panel> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(FACING)) {
                case SOUTH -> box(2, 1, 0, 14, 15, 4);
                case EAST -> box(0, 1, 2, 4, 15, 14);
                case WEST -> box(12, 1, 2, 16, 15, 14);
                default -> box(2, 1, 12, 14, 15, 16);
            };
        }
    }

    /** A barrel, a chair, whatever only stands there. */
    public static class Prop extends Facing {

        private final VoxelShape shape;
        private final MapCodec<Prop> codec;

        public Prop(Properties properties, VoxelShape shape) {
            super(properties);
            this.shape = shape;
            this.codec = simpleCodec(p -> new Prop(p, shape));
        }

        @Override
        protected MapCodec<Prop> codec() {
            return this.codec;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return this.shape;
        }
    }

    /** Blood on the floor, dried. */
    public static class Stain extends Block {

        public static final MapCodec<Stain> CODEC = simpleCodec(Stain::new);
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 1, 16);

        public Stain(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Stain> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction way, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return way == Direction.DOWN && !this.canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, way, other, level, pos, otherPos);
        }
    }
}
