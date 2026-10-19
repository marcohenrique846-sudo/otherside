package com.marco.otherside.block;

import com.marco.otherside.OtherSide;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Keycard reader of the Flesh Lab cages. Using a Lab Keycard on it opens (or closes) the cage door
 * made of {@link CageGlassBlock} door blocks touching the reader. Without a card it just beeps "access denied".
 */
public class KeycardReaderBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<KeycardReaderBlock> CODEC = simpleCodec(KeycardReaderBlock::new);
    public static final BooleanProperty UNLOCKED = BooleanProperty.create("unlocked");
    /** Safety cap for the flood fill over connected door blocks. */
    private static final int MAX_DOOR_BLOCKS = 24;

    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.2F, 1.0F, 0.3F), 0.8F);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 0.8F);

    public KeycardReaderBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UNLOCKED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNLOCKED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(OtherSide.LAB_KEYCARD.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            List<BlockPos> doors = findDoor(level, pos);
            if (doors.isEmpty()) {
                deny(level, pos, state, player, "message.otherside.keycard_no_door");
            } else {
                boolean open = !CageGlassBlock.isOpen(level.getBlockState(doors.get(0)));
                for (BlockPos door : doors) {
                    level.setBlock(door, level.getBlockState(door).setValue(CageGlassBlock.OPEN, open), Block.UPDATE_ALL);
                }
                level.setBlock(pos, state.setValue(UNLOCKED, open), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8F, 1.8F);
                level.playSound(null, doors.get(0), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                        SoundSource.BLOCKS, 1.0F, 0.8F);
                level.playSound(null, doors.get(0), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, open ? 1.4F : 1.0F);
                if (level instanceof ServerLevel serverLevel) {
                    Vec3 led = ledPosition(pos, state);
                    serverLevel.sendParticles(GREEN, led.x, led.y, led.z, 6, 0.08D, 0.08D, 0.08D, 0.0D);
                    for (BlockPos door : doors) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_OFF,
                                door.getX() + 0.5D, door.getY() + 0.5D, door.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.0D);
                    }
                }
                player.displayClientMessage(Component.translatable(open ? "message.otherside.keycard_open" : "message.otherside.keycard_close"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            deny(level, pos, state, player, "message.otherside.keycard_denied");
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void deny(Level level, BlockPos pos, BlockState state, Player player, String message) {
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.5F);
        if (level instanceof ServerLevel serverLevel) {
            Vec3 led = ledPosition(pos, state);
            serverLevel.sendParticles(RED, led.x, led.y, led.z, 6, 0.08D, 0.08D, 0.08D, 0.0D);
        }
        player.displayClientMessage(Component.translatable(message), true);
    }

    private static Vec3 ledPosition(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return Vec3.atCenterOf(pos).add(facing.getStepX() * 0.55D, 0.25D, facing.getStepZ() * 0.55D);
    }

    /** All cage door blocks connected to the reader (flood fill over adjacent door glass). */
    public static List<BlockPos> findDoor(Level level, BlockPos reader) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (Direction dir : Direction.values()) {
            queue.add(reader.relative(dir));
        }
        while (!queue.isEmpty() && found.size() < MAX_DOOR_BLOCKS) {
            BlockPos p = queue.poll();
            if (!seen.add(p)) {
                continue;
            }
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof CageGlassBlock && state.getValue(CageGlassBlock.DOOR)) {
                found.add(p);
                for (Direction dir : Direction.values()) {
                    queue.add(p.relative(dir));
                }
            }
        }
        return found;
    }
}
