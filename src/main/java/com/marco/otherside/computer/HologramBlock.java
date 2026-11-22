package com.marco.otherside.computer;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
 * The Holographic Projector: a base with its lens (since 1.42.0 only the base, with no posts or top cap; Saf stands 2.5
 * blocks tall on it). {@link #HALF} is kept for the worlds made before: an old top half is empty and the base takes it
 * away. Joined to a Data Server that is joined to a Computer running Saf's system ({@link HologramBlockEntity#linked}), it
 * lights up ({@link #ACTIVE}) and Saf appears on it as a hologram, in her everyday clothes; right-clicking talks to her.
 */
public class HologramBlock extends BaseEntityBlock {

    public static final MapCodec<HologramBlock> CODEC = simpleCodec(HologramBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final VoxelShape BASE = Shapes.or(Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D), Block.box(2.0D, 3.0D, 2.0D, 14.0D, 5.0D, 14.0D));

    /** Set by the client: opens the talk with the Saf of the projector at this position. */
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
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? BASE : Shapes.empty();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** An old top half (from before 1.42.0) goes away as soon as anything next to it changes. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            return InteractionResult.PASS;
        }
        if (!state.getValue(ACTIVE)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("block.otherside.holo_projector.offline").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            clientTalk.accept(pos);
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
                pos.getX() + 0.5D + Math.cos(a) * r, pos.getY() + 0.35D + random.nextDouble() * 2.4D, pos.getZ() + 0.5D + Math.sin(a) * r, 0.0D, 0.02D, 0.0D);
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

    /** Sets the projector at {@code base} on or off. */
    static void setActive(Level level, BlockPos base, boolean on) {
        BlockState state = level.getBlockState(base);
        if (state.getBlock() instanceof HologramBlock && state.getValue(ACTIVE) != on) {
            level.setBlock(base, state.setValue(ACTIVE, on), 3);
        }
    }

    /** Takes away an old top half (from before 1.42.0) above the base at {@code base}. */
    static void dropOldTop(Level level, BlockPos base) {
        BlockState above = level.getBlockState(base.above());
        if (above.getBlock() instanceof HologramBlock && above.getValue(HALF) == DoubleBlockHalf.UPPER) {
            level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
