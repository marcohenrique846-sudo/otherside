package com.marco.otherside.cyber;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
 * The Surgery Table (since 1.42.0): since 1.104.0 the chair of Marco's sheet, padded in dark leather on a pedestal, with two
 * robotic arms at its shoulders (model: tools/clinic_1104_chair.py; the arms: SurgeryTableRenderer). Right-clicking sits the
 * player on it ({@link SurgerySeatEntity}) and opens the surgery (client), where implants are put in or taken out
 * ({@link Cyber#install}, {@link Cyber#remove}). The facing is the side its back is at, as it was in the tables before it.
 */
public class SurgeryTableBlock extends BaseEntityBlock {

    public static final MapCodec<SurgeryTableBlock> CODEC = simpleCodec(SurgeryTableBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** The foot, the pedestal, the seat with its armrests and the back, its back toward the north. */
    private static final VoxelShape CHAIR = Shapes.or(Block.box(2.0D, 0.0D, 2.0D, 14.0D, 4.0D, 14.0D), Block.box(5.0D, 4.0D, 5.0D, 11.0D, 10.3D, 11.0D),
            Block.box(1.4D, 10.3D, 1.2D, 14.6D, 15.6D, 15.3D), Block.box(-1.0D, 11.0D, 4.1D, 1.5D, 20.0D, 14.7D), Block.box(14.5D, 11.0D, 4.1D, 17.0D, 20.0D, 14.7D),
            Block.box(2.0D, 13.0D, -0.3D, 14.0D, 29.6D, 4.6D), Block.box(4.0D, 29.6D, -0.5D, 12.0D, 35.2D, 3.4D));
    private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(java.util.Map.of(
            Direction.NORTH, CHAIR, Direction.SOUTH, rotated(CHAIR, 2), Direction.EAST, rotated(CHAIR, 1), Direction.WEST, rotated(CHAIR, 3)));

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
        return RenderShape.ENTITYBLOCK_ANIMATED; // (SurgeryTableRenderer draws all of it)
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // its back away from the one who sets it down
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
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
        } else if (player instanceof ServerPlayer sitting) {
            SurgerySeatEntity.sit(sitting, pos, state); // (taken by another: they operate standing beside it)
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SurgeryTableBlockEntity(pos, state);
    }

    /** Event of {@link #triggerEvent}: the arms put an implant in or take one out; its value, the part of the body. */
    public static final int OPERATE = 1;

    /** The block entity only carries what the arms do (client). */
    public static class SurgeryTableBlockEntity extends BlockEntity {

        /** Client: the game time somebody was last seen on the chair, and the time the arms last began to operate, with the part. */
        public long seatedAt = -1000L;
        public long operatedAt = -1000L;
        public Implant.Part part = Implant.Part.CHEST;
        /** Client: what the renderer keeps between frames (how busy the arms are, where their claws are). */
        @Nullable
        public Object arms;

        public SurgeryTableBlockEntity(BlockPos pos, BlockState state) {
            super(OtherSide.SURGERY_TABLE_ENTITY.get(), pos, state);
        }

        @Override
        public boolean triggerEvent(int id, int value) {
            if (id != OPERATE) {
                return super.triggerEvent(id, value);
            }
            if (this.level != null) {
                this.operatedAt = this.level.getGameTime();
                this.part = Implant.Part.values()[Math.floorMod(value, Implant.Part.values().length)];
            }
            return true;
        }
    }
}
