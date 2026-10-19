package com.marco.otherside.block;

import com.marco.otherside.world.SpiritDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * The open portal of the Portal Guardian's temple (lit with the Portal Key): walking into it takes a player to the
 * same place in the other world (Overworld <-> Spirit Dimension), where the temple's twin portal stands open too.
 * Like a Nether portal it is a thin glowing plane with no collision; it falls apart when its frame is broken.
 * A player has to step out of the portal they arrive in before it takes them back.
 */
public class SpiritPortalBlock extends Block {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_SHAPE = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape Z_SHAPE = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.45F, 0.95F, 1.0F), 1.0F);

    public SpiritPortalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_SHAPE : X_SHAPE;
    }

    /** Breaks (and the rest of the portal after it) when a block around it in its plane is gone. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        boolean inPlane = direction.getAxis() == Direction.Axis.Y || direction.getAxis() == state.getValue(AXIS);
        if (inPlane && neighbour.isAir()) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected void entityInside(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || player.isPassenger() || player.isVehicle()) {
            return;
        }
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown(); // still standing in the portal they came out of
            return;
        }
        SpiritDimension.travelByPortal(player);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(120) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS,
                    0.4F, 0.4F + random.nextFloat() * 0.3F, false);
        }
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            if (state.getValue(AXIS) == Direction.Axis.X) {
                z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.6D;
            } else {
                x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.6D;
            }
            level.addParticle(random.nextBoolean() ? CYAN : ParticleTypes.REVERSE_PORTAL, x, y, z, 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
