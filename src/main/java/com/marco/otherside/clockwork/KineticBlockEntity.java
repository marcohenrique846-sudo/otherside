package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** 1.94.0: anything of the clockwork: it knows whether it goes round, and how fast, and tells the players' games. */
public class KineticBlockEntity extends BlockEntity {

    /** How long it goes on turning after it was last moved (ticks). */
    private static final int COAST = 12;

    private float speed;
    private long until;
    private long changed;
    /** (The client's: the angle it stopped at.) */
    public float rest;

    public KineticBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** A plain shaft or gear. */
    public KineticBlockEntity(BlockPos pos, BlockState state) {
        this(Clockwork.SHAFT_ENTITY.get(), pos, state);
    }

    /** Degrees a tick (0: still). */
    public float speed() {
        return this.speed;
    }

    /** It is being turned, this fast. */
    public void turn(float speed) {
        if (this.level == null) {
            return;
        }
        long now = this.level.getGameTime();
        this.until = now + COAST;
        if (this.speed == 0.0F || Math.abs(this.speed - speed) > 0.2F && now - this.changed > 40L) {
            this.speed = speed;
            this.changed = now;
            this.sync();
        }
    }

    public void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    protected void serverTick() {
    }

    protected void clientTick() {
    }

    public static void tick(Level level, BlockPos pos, BlockState state, KineticBlockEntity self) {
        if (level.isClientSide) {
            self.clientTick();
            return;
        }
        self.serverTick();
        if (self.speed != 0.0F && level.getGameTime() > self.until) {
            self.speed = 0.0F;
            self.sync();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null) {
            ClockNet.changed(this.level);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null) {
            ClockNet.changed(this.level);
        }
        super.setRemoved();
    }

    /** What it holds, dropped when it is broken. */
    public void dropContents() {
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveCustomOnly(registries);
        tag.putFloat("Speed", this.speed);
        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Speed")) {
            this.speed = tag.getFloat("Speed"); // (only ever in what is sent to the players)
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
