package com.marco.otherside.bench;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 1.102.0: a quarter of the {@link SoulBench}. Alone it is only a small table; the fourth of a square makes them one, each with a corner of
 * its own ({@link #FACING}: north is the north-west one, east the north-east, and so on round) and one of the four slots.
 */
public class SoulBenchBlock extends BaseEntityBlock {

    public static final MapCodec<SoulBenchBlock> CODEC = simpleCodec(SoulBenchBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How far from the middle of the bench still is its circle. */
    public static final double CIRCLE = 0.36D;

    private static final VoxelShape TOP = Block.box(0, 11, 0, 16, 16, 16);
    private static final VoxelShape ALONE = Shapes.or(TOP, Block.box(1, 0, 1, 4, 11, 4), Block.box(12, 0, 1, 15, 11, 4), Block.box(1, 0, 12, 4, 11, 15), Block.box(12, 0, 12, 15, 11, 15));
    /** (By {@link Direction#get2DDataValue}: south, west, north, east.) The top and the one leg at the bench's outer corner. */
    private static final VoxelShape[] CORNERS = {Shapes.or(TOP, Block.box(11, 0, 11, 15, 11, 15)), Shapes.or(TOP, Block.box(1, 0, 11, 5, 11, 15)),
            Shapes.or(TOP, Block.box(1, 0, 1, 5, 11, 5)), Shapes.or(TOP, Block.box(11, 0, 1, 15, 11, 5))};

    public SoulBenchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED, FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return !state.getValue(FORMED) ? ALONE : CORNERS[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulBenchBlockEntity(pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------------ the four as one

    /** The corner a quarter stands at from the north-west one: x and z, 0 or 1. */
    private static BlockPos offset(Direction corner) {
        return switch (corner) {
            case EAST -> new BlockPos(1, 0, 0);
            case SOUTH -> new BlockPos(1, 0, 1);
            case WEST -> new BlockPos(0, 0, 1);
            default -> BlockPos.ZERO;
        };
    }

    /** The north-west block of the bench {@code pos} is a quarter of. */
    public static BlockPos master(BlockPos pos, BlockState state) {
        return pos.subtract(offset(state.getValue(FACING)));
    }

    /** The four quarters' places, from the north-west one round. */
    public static BlockPos[] quarters(BlockPos master) {
        return new BlockPos[]{master, master.east(), master.offset(1, 0, 1), master.south()};
    }

    private static final Direction[] ROUND = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level.isClientSide || old.is(this) || state.getValue(FORMED)) {
            return;
        }
        for (Direction corner : ROUND) {
            BlockPos master = pos.subtract(offset(corner));
            boolean all = true;
            for (BlockPos at : quarters(master)) {
                BlockState one = level.getBlockState(at);
                all &= one.is(this) && !one.getValue(FORMED);
            }
            if (all) {
                BlockPos[] at = quarters(master);
                for (int i = 0; i < 4; i++) {
                    level.setBlock(at[i], state.setValue(FORMED, true).setValue(FACING, ROUND[i]), 3);
                }
                level.playSound(null, master.getX() + 1.0D, master.getY() + 1.0D, master.getZ() + 1.0D, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 0.7F);
                level.playSound(null, master.getX() + 1.0D, master.getY() + 1.0D, master.getZ() + 1.0D, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.2F, 0.9F);
                if (level instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, master.getX() + 1.0D, master.getY() + 1.1D, master.getZ() + 1.0D, 40, 0.6D, 0.05D, 0.6D, 0.02D);
                }
                return;
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) {
            if (level.getBlockEntity(pos) instanceof SoulBenchBlockEntity bench) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D, bench.item());
                bench.clear();
            }
            super.onRemove(state, level, pos, now, moving);
            if (state.getValue(FORMED) && !level.isClientSide) {
                // the rest are small tables again, and give back what lay on them
                for (BlockPos at : quarters(master(pos, state))) {
                    BlockState one = level.getBlockState(at);
                    if (one.is(this) && one.getValue(FORMED)) {
                        if (level.getBlockEntity(at) instanceof SoulBenchBlockEntity bench) {
                            Containers.dropItemStack(level, at.getX() + 0.5D, at.getY() + 1.1D, at.getZ() + 0.5D, bench.item());
                            bench.clear();
                        }
                        level.setBlock(at, this.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        // a mirror swaps the corners two by two
        Direction corner = state.getValue(FACING);
        int i = java.util.Arrays.asList(ROUND).indexOf(corner);
        return switch (mirror) {
            case FRONT_BACK -> state.setValue(FACING, ROUND[i ^ 1]);
            case LEFT_RIGHT -> state.setValue(FACING, ROUND[3 - i]);
            default -> state;
        };
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(SoulBench.ITEM.get());
    }

    // ------------------------------------------------------------------------------------------------------------------ the hand

    /** Whether the hit is on the circle in the middle of the bench. */
    private static boolean onCircle(BlockState state, BlockPos pos, BlockHitResult hit) {
        BlockPos master = master(pos, state);
        double dx = hit.getLocation().x - master.getX() - 1.0D;
        double dz = hit.getLocation().z - master.getZ() - 1.0D;
        return dx * dx + dz * dz < CIRCLE * CIRCLE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(FORMED)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isEmpty() || onCircle(state, pos, hit)) {
            return hand == InteractionHand.MAIN_HAND ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof SoulBenchBlockEntity bench)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            bench.lay(player, hand);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FORMED)) {
            if (!level.isClientSide) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.otherside.soul_bench.alone"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            if (onCircle(state, pos, hit)) {
                if (level.getBlockEntity(master(pos, state)) instanceof SoulBenchBlockEntity bench) {
                    bench.take(player);
                }
            } else if (level.getBlockEntity(pos) instanceof SoulBenchBlockEntity bench) {
                bench.pick(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
