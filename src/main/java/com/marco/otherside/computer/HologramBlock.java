package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * The Holographic Projector, two blocks tall: a base with its lens and, a block and a half above it, the emitter ring.
 * Joined to a Data Server that is joined to a Computer running Saf's system ({@link HologramBlockEntity#linked}), it lights
 * up ({@link #ACTIVE}) and Saf appears in it as a hologram, in her everyday clothes; right-clicking talks to her.
 */
public class HologramBlock extends BaseEntityBlock {

    public static final MapCodec<HologramBlock> CODEC = simpleCodec(HologramBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final VoxelShape LOWER = Shapes.or(Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D), Block.box(2.0D, 3.0D, 2.0D, 14.0D, 5.0D, 14.0D),
            posts(3.0D, 16.0D));
    private static final VoxelShape UPPER = Shapes.or(Block.box(0.0D, 13.0D, 0.0D, 16.0D, 16.0D, 16.0D), posts(0.0D, 13.0D));

    /** The four posts at the corners (2x4, as in the model), from {@code y0} to {@code y1}. */
    private static VoxelShape posts(double y0, double y1) {
        return Shapes.or(Block.box(0.0D, y0, 0.0D, 2.0D, y1, 4.0D), Block.box(14.0D, y0, 0.0D, 16.0D, y1, 4.0D),
                Block.box(0.0D, y0, 12.0D, 2.0D, y1, 16.0D), Block.box(14.0D, y0, 12.0D, 16.0D, y1, 16.0D));
    }

    /** Set by the client: opens the talk with the Saf of the projector at this (lower) position. */
    public static Consumer<BlockPos> clientTalk = pos -> {
    };

    public HologramBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, FACING, ACTIVE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context)) {
            return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        return true;
    }

    /** The two halves go together: one without the other turns to air. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            boolean paired = neighbor.is(this) && neighbor.getValue(HALF) != half;
            return paired ? state.setValue(ACTIVE, neighbor.getValue(ACTIVE)).setValue(FACING, neighbor.getValue(FACING)) : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** Breaking the top in creative takes the base too, without dropping it (the base is the one that drops). */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState base = level.getBlockState(below);
            if (base.is(this) && base.getValue(HALF) == DoubleBlockHalf.LOWER) {
                if (!player.isCreative()) {
                    Block.dropResources(base, level, below, level.getBlockEntity(below), player, player.getMainHandItem());
                }
                level.setBlock(below, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, below, Block.getId(base));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos base = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (!state.getValue(ACTIVE)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("block.otherside.holo_projector.offline").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            clientTalk.accept(base);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Lit, specks of cyan light drift up in the projection. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!state.getValue(ACTIVE) || state.getValue(HALF) != DoubleBlockHalf.LOWER || random.nextInt(3) != 0) {
            return;
        }
        double a = random.nextDouble() * Math.PI * 2.0D;
        double r = 0.15D + random.nextDouble() * 0.3D;
        level.addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.45F, 0.95F, 1.0F), 0.5F),
                pos.getX() + 0.5D + Math.cos(a) * r, pos.getY() + 0.35D + random.nextDouble() * 1.3D, pos.getZ() + 0.5D + Math.sin(a) * r, 0.0D, 0.02D, 0.0D);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new HologramBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || state.getValue(HALF) != DoubleBlockHalf.LOWER ? null
                : createTickerHelper(type, OtherSide.HOLO_PROJECTOR_ENTITY.get(), HologramBlockEntity::serverTick);
    }

    /** Sets both halves of the projector at {@code base} on or off. */
    static void setActive(Level level, BlockPos base, boolean on) {
        BlockState lower = level.getBlockState(base);
        BlockState upper = level.getBlockState(base.above());
        if (lower.getBlock() instanceof HologramBlock && lower.getValue(ACTIVE) != on) {
            level.setBlock(base, lower.setValue(ACTIVE, on), 3);
            if (upper.getBlock() instanceof HologramBlock) {
                level.setBlock(base.above(), upper.setValue(ACTIVE, on), 3);
            }
        }
    }
}
