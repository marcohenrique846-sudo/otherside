package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * The Surgery Table (since 1.42.0): an iron operating table with robotic arms around it (since 1.44.0 a ripperdoc's
 * reclined chair, padded, on a pedestal, with the arms on posts at its sides and a monitor). Right-clicking opens the
 * surgery (client): the camera zooms into the player's body, which turns to bones and nerves, and implants are put in or
 * taken out ({@link Cyber#install}, {@link Cyber#remove}).
 */
public class SurgeryTableBlock extends BaseEntityBlock {

    public static final MapCodec<SurgeryTableBlock> CODEC = simpleCodec(SurgeryTableBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Since 1.44.0 a reclined chair: the seat on its pedestal, and the backrest rising at the head (the facing side). */
    private static final VoxelShape SEAT = Shapes.or(Block.box(3.0D, 0.0D, 4.0D, 13.0D, 8.0D, 13.0D), Block.box(0.0D, 8.0D, 4.0D, 16.0D, 13.0D, 16.0D));
    private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(java.util.Map.of(
            Direction.NORTH, Shapes.or(SEAT, Block.box(1.0D, 8.0D, 0.0D, 15.0D, 20.0D, 7.0D)),
            Direction.SOUTH, Shapes.or(rotated(SEAT, 2), Block.box(1.0D, 8.0D, 9.0D, 15.0D, 20.0D, 16.0D)),
            Direction.EAST, Shapes.or(rotated(SEAT, 1), Block.box(9.0D, 8.0D, 1.0D, 16.0D, 20.0D, 15.0D)),
            Direction.WEST, Shapes.or(rotated(SEAT, 3), Block.box(0.0D, 8.0D, 1.0D, 7.0D, 20.0D, 15.0D))));

    /** {@code shape} turned {@code quarters} times clockwise (seen from above) round the block's middle. */
    private static VoxelShape rotated(VoxelShape shape, int quarters) {
        VoxelShape out = shape;
        for (int q = 0; q < quarters; q++) {
            VoxelShape[] turned = {Shapes.empty()};
            out.forAllBoxes((x0, y0, z0, x1, y1, z1) -> turned[0] = Shapes.or(turned[0], Shapes.box(1.0D - z1, y0, x0, 1.0D - z0, y1, x1)));
            out = turned[0];
        }
        return out;
    }

    /** Set by the client: opens the surgery at the table at this position. */
    public static Consumer<BlockPos> clientOpen = pos -> {
    };

    public SurgeryTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            clientOpen.accept(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SurgeryTableBlockEntity(pos, state);
    }

    /** The block entity only carries the arms' animation (client). */
    public static class SurgeryTableBlockEntity extends BlockEntity {

        /** Client: how busy the arms are (0 idle, 1 operating), eased. */
        public float busy;
        public long lastFrame;

        public SurgeryTableBlockEntity(BlockPos pos, BlockState state) {
            super(OtherSide.SURGERY_TABLE_ENTITY.get(), pos, state);
        }
    }
}
