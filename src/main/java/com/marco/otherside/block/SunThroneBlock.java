package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * 1.99.0: the throne of the Dune Guardian, in the great hall of the Pyramid of the Sun. She sleeps on it until someone walks in
 * (there is no altar any more, nothing to press). When she has fallen, a Dune Core laid on it brings her back to it.
 */
public class SunThroneBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<SunThroneBlock> CODEC = simpleCodec(SunThroneBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // (as it looks to the south; the model is wider than its block, what one bumps into is not)
        double[][] boxes = {{0, 0, 0, 16, 7.5, 12}, {0, 7.5, 0, 2.5, 14, 12}, {13.5, 7.5, 0, 16, 14, 12}, {0, 7.5, 0, 16, 16, 1.5}};
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
                shape = Shapes.or(shape, switch (d) {
                    case NORTH -> Block.box(16 - x1, b[1], 16 - z1, 16 - x0, b[4], 16 - z0);
                    case EAST -> Block.box(z0, b[1], 16 - x1, z1, b[4], 16 - x0);
                    case WEST -> Block.box(16 - z1, b[1], x0, 16 - z0, b[4], x1);
                    default -> Block.box(x0, b[1], z0, x1, b[4], z1);
                });
            }
            SHAPES.put(d, shape.optimize());
        }
    }

    public SunThroneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(OtherSide.DUNE_CORE.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            if (walks(server, pos)) {
                player.displayClientMessage(Component.translatable("message.otherside.throne_busy"), true);
                return ItemInteractionResult.CONSUME;
            }
            stack.consume(1, player);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 120, 0.6D, 0.8D, 0.6D, 0.2D);
            server.playSound(null, pos, OtherSide.DUNE_BURST.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.6F, 0.8F);
            seat(server, pos, state.getValue(FACING), middle(server, pos, state.getValue(FACING)));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && !walks(server, pos)) {
            player.displayClientMessage(Component.translatable("message.otherside.throne_empty"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean walks(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(DuneGuardianEntity.class, new AABB(pos).inflate(64.0D), DuneGuardianEntity::isAlive).isEmpty();
    }

    /** She sits there, asleep. {@code home}: the block under the middle of her hall. */
    @Nullable
    public static DuneGuardianEntity seat(ServerLevelAccessor level, BlockPos pos, Direction facing, BlockPos home) {
        DuneGuardianEntity boss = OtherSide.DUNE_GUARDIAN.get().create(level.getLevel());
        if (boss != null) {
            boss.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, facing.toYRot(), 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            boss.sit(pos, facing.toYRot(), home);
            level.addFreshEntity(boss);
        }
        return boss;
    }

    /** The middle of the hall before a throne: as far as {@link com.marco.otherside.worldgen.pyramid.SunPyramidPlan#THRONE_WAY} ahead, where there is floor. */
    public static BlockPos middle(Level level, BlockPos pos, Direction facing) {
        for (int far = com.marco.otherside.worldgen.pyramid.SunPyramidPlan.THRONE_WAY; far > 3; far--) {
            BlockPos.MutableBlockPos p = pos.relative(facing, far).mutable();
            for (int down = 0; down < 6; down++, p.move(Direction.DOWN)) {
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                    return p.below().immutable();
                }
            }
        }
        return pos.relative(facing, 2).below();
    }
}
