package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** 1.94.0: something that makes turning. What it makes is there for a second to be taken; then it is lost. */
public abstract class GeneratorBlockEntity extends KineticBlockEntity implements ClockNet.Source {

    private float store;
    private long at = -1L;

    protected GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The energy a second it makes now. */
    public abstract float rate();

    /** Some of its energy was taken. */
    protected void spent(float energy) {
    }

    @Override
    public boolean gives(Direction side) {
        BlockState state = this.getBlockState();
        return state.getBlock() instanceof ClockNet.Part part && part.joins(state, side);
    }

    @Override
    public float left() {
        long now = this.level == null ? 0L : this.level.getGameTime();
        if (now != this.at) {
            float rate = this.rate();
            long ticks = this.at < 0L ? 1L : Math.min(20L, now - this.at);
            this.at = now;
            this.store = Math.min(rate, this.store + rate * ticks / 20.0F);
        }
        return this.store;
    }

    @Override
    public float take(float energy) {
        float took = Math.min(this.left(), Math.max(0.0F, energy));
        this.store -= took;
        if (took > 0.0F) {
            this.spent(took);
        }
        return took;
    }

    @Override
    protected void serverTick() {
        if (this.rate() > 0.0F) {
            this.turn(this.pace());
        }
    }
}
