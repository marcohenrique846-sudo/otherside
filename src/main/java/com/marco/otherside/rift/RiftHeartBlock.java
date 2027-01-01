package com.marco.otherside.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The middle of a rift's light: {@link RiftBlockEntity}. */
public class RiftHeartBlock extends RiftLightBlock implements EntityBlock {

    public RiftHeartBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RiftBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != Rift.ENTITY.get()) {
            return null;
        }
        BlockEntityTicker<RiftBlockEntity> ticker = level.isClientSide ? RiftBlockEntity::clientTick : RiftBlockEntity::serverTick;
        return (BlockEntityTicker<T>) ticker;
    }
}
