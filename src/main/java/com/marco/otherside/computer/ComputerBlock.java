package com.marco.otherside.computer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The Computer: a beige desktop with its monitor and keyboard. It runs on energy brought by a Low-Voltage Wire, and on
 * the processors in it ({@link ComputerBlockEntity}). Sneaking and right-clicking opens its case (the processor slots);
 * right-clicking switches it on and opens its system, which depends on the processor ({@link ComputerSystem}). The
 * monitor shows what it runs ({@link #SCREEN}).
 */
public class ComputerBlock extends BaseEntityBlock {

    public static final MapCodec<ComputerBlock> CODEC = simpleCodec(ComputerBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Screen> SCREEN = EnumProperty.create("screen", Screen.class);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1.0D, 0.0D, 4.0D, 15.0D, 3.0D, 15.0D),
            Block.box(2.0D, 3.0D, 5.0D, 14.0D, 14.0D, 14.0D), Block.box(3.0D, 0.0D, 0.0D, 13.0D, 1.0D, 3.5D));
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            SHAPES[direction.get2DDataValue()] = rotate(SHAPE, direction);
        }
    }

    public ComputerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SCREEN, Screen.OFF));
    }

    /** {@code shape} made facing north, turned to face {@code direction}. */
    private static VoxelShape rotate(VoxelShape shape, Direction direction) {
        VoxelShape[] out = {Shapes.empty()};
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> out[0] = Shapes.or(out[0], switch (direction) {
            case SOUTH -> Shapes.box(1.0D - x2, y1, 1.0D - z2, 1.0D - x1, y2, 1.0D - z1);
            case EAST -> Shapes.box(1.0D - z2, y1, x1, 1.0D - z1, y2, x2);
            case WEST -> Shapes.box(z1, y1, 1.0D - x2, z2, y2, 1.0D - x1);
            default -> Shapes.box(x1, y1, z1, x2, y2, z2);
        }));
        return out[0];
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SCREEN);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ComputerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Computers.COMPUTER.get(), ComputerBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            use(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A right-click on the computer at {@code pos}: sneaking, its case; otherwise it switches on and its system opens. */
    public static void use(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof ComputerBlockEntity computer)) {
            return;
        }
        if (player.isSecondaryUseActive()) {
            player.openMenu(computer, buf -> buf.writeBlockPos(pos));
            return;
        }
        boolean wasOn = computer.isOn();
        String problem = computer.turnOn();
        if (problem != null) {
            player.displayClientMessage(Component.translatable("computer.otherside." + problem), true);
            player.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6F, 0.5F);
            return;
        }
        Computers.open(player, computer, wasOn);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ComputerBlockEntity computer) {
            computer.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** On: a faint hum and the odd glint off the screen. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SCREEN) == Screen.OFF) {
            return;
        }
        if (random.nextInt(80) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.15F, 2.0F, false);
        }
        if (state.getValue(SCREEN) == Screen.SAF && random.nextInt(6) == 0) {
            Direction facing = state.getValue(FACING);
            double along = random.nextDouble() * 0.6D - 0.3D;
            level.addParticle(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D + facing.getStepX() * 0.32D + (facing.getAxis() == Direction.Axis.Z ? along : 0.0D),
                    pos.getY() + 0.5D + random.nextDouble() * 0.3D, pos.getZ() + 0.5D + facing.getStepZ() * 0.32D + (facing.getAxis() == Direction.Axis.X ? along : 0.0D),
                    0.0D, 0.0D, 0.0D);
        }
    }

    /** What the monitor shows. */
    public enum Screen implements StringRepresentable {
        OFF("off"),
        BASIC("basic"),
        SAF("saf");

        private final String name;

        Screen(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
