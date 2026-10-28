package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * An automatic sliding glass door, three blocks tall (Saf's castle entrance). It opens by itself when a player comes
 * near and closes once they are gone: the pane slides into the wall on its hinge side ({@code LEFT} slides towards
 * {@code facing.getClockWise()}), so two leaves side by side open apart. The bottom part watches for players.
 */
public class GlassDoorBlock extends BaseEntityBlock {

    public static final MapCodec<GlassDoorBlock> CODEC = simpleCodec(GlassDoorBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
    public static final int HEIGHT = 3;

    private static final VoxelShape PANE_X = Block.box(0.0D, 0.0D, 7.0D, 16.0D, 16.0D, 9.0D);
    private static final VoxelShape PANE_Z = Block.box(7.0D, 0.0D, 0.0D, 9.0D, 16.0D, 16.0D);

    public GlassDoorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0)
                .setValue(OPEN, false).setValue(HINGE, DoorHingeSide.LEFT));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OPEN, HINGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** The edge of the pane left showing when open, on the hinge side. */
    private static VoxelShape edge(BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction toward = state.getValue(HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
        return switch (toward) {
            case EAST -> Block.box(15.0D, 0.0D, 7.0D, 16.0D, 16.0D, 9.0D);
            case WEST -> Block.box(0.0D, 0.0D, 7.0D, 1.0D, 16.0D, 9.0D);
            case SOUTH -> Block.box(7.0D, 0.0D, 15.0D, 9.0D, 16.0D, 16.0D);
            default -> Block.box(7.0D, 0.0D, 0.0D, 9.0D, 16.0D, 1.0D);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(OPEN)) {
            return edge(state);
        }
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? PANE_X : PANE_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : this.getShape(state, level, pos, context);
    }

    /** Turned with the structure it is in (Saf's building generates in any of the four rotations). */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** Mirrored, the leaf slides the other way (as a door's hinge flips). */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        return state.rotate(mirror.getRotation(state.getValue(FACING)))
                .setValue(HINGE, state.getValue(HINGE) == DoorHingeSide.LEFT ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() + HEIGHT - 1 >= level.getMaxBuildHeight()) {
            return null;
        }
        for (int i = 1; i < HEIGHT; i++) {
            if (!level.getBlockState(pos.above(i)).canBeReplaced(context)) {
                return null;
            }
        }
        Direction facing = context.getHorizontalDirection();
        // a leaf placed next to another one slides the other way, so the two open apart
        boolean partnerOnLeft = level.getBlockState(pos.relative(facing.getClockWise())).is(this);
        return this.defaultBlockState().setValue(FACING, facing).setValue(HINGE, partnerOnLeft ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        for (int i = 1; i < HEIGHT; i++) {
            level.setBlock(pos.above(i), state.setValue(PART, i), 3);
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        int part = state.getValue(PART);
        return part == 0 || level.getBlockState(pos.below()).is(this);
    }

    /** A part whose neighbour above or below in the same door is gone goes too (one drop for the whole door). */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        int part = state.getValue(PART);
        boolean missing = (direction == Direction.UP && part < HEIGHT - 1 && !neighbor.is(this))
                || (direction == Direction.DOWN && part > 0 && !neighbor.is(this));
        return missing ? Blocks.AIR.defaultBlockState() : state;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new GlassDoorBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, OtherSide.GLASS_DOOR_ENTITY.get(), GlassDoorBlockEntity::serverTick);
    }

    /** Opens or closes the whole door standing on {@code bottom}. */
    public static void setOpen(Level level, BlockPos bottom, boolean open) {
        BlockState state = level.getBlockState(bottom);
        if (!(state.getBlock() instanceof GlassDoorBlock) || state.getValue(OPEN) == open) {
            return;
        }
        for (int i = 0; i < HEIGHT; i++) {
            BlockState part = level.getBlockState(bottom.above(i));
            if (part.getBlock() instanceof GlassDoorBlock) {
                level.setBlock(bottom.above(i), part.setValue(OPEN, open), 2);
            }
        }
        level.playSound(null, bottom.above(), open ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.25F, 1.8F);
    }
}
