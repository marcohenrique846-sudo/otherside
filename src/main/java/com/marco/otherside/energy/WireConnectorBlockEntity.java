package com.marco.otherside.energy;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The wires strung from a {@link WireConnectorBlock Wire Connector}: the connectors at their other ends (each wire is
 * kept by both of its ends). Up to {@link #MAX_LINKS} wires each, at most {@link #MAX_LENGTH} blocks long, costing one
 * Low-Voltage Wire for every {@link #BLOCKS_PER_WIRE} blocks ({@link #cost}).
 */
public class WireConnectorBlockEntity extends BlockEntity {

    public static final int MAX_LINKS = 4;
    public static final double MAX_LENGTH = 24.0D;
    public static final double BLOCKS_PER_WIRE = 4.0D;

    private final List<BlockPos> links = new ArrayList<>();

    public WireConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(Energy.WIRE_CONNECTOR.get(), pos, state);
    }

    public List<BlockPos> links() {
        return Collections.unmodifiableList(this.links);
    }

    public static double length(BlockPos a, BlockPos b) {
        return Math.sqrt(a.distSqr(b));
    }

    /** How many Low-Voltage Wires a wire from {@code a} to {@code b} takes (and gives back once taken down). */
    public static int cost(BlockPos a, BlockPos b) {
        return Math.max(1, Mth.ceil(length(a, b) / BLOCKS_PER_WIRE));
    }

    public static boolean linked(Level level, BlockPos a, BlockPos b) {
        return level.getBlockEntity(a) instanceof WireConnectorBlockEntity connector && connector.links.contains(b);
    }

    /** Why a wire cannot go from {@code a} to {@code b} ("same", "gone", "too_far", "full"), or null if it can. */
    @Nullable
    public static String problem(Level level, BlockPos a, BlockPos b) {
        if (a.equals(b)) {
            return "same";
        }
        if (!(level.getBlockEntity(a) instanceof WireConnectorBlockEntity from) || !(level.getBlockEntity(b) instanceof WireConnectorBlockEntity to)) {
            return "gone";
        }
        if (length(a, b) > MAX_LENGTH) {
            return "too_far";
        }
        if (from.links.size() >= MAX_LINKS || to.links.size() >= MAX_LINKS) {
            return "full";
        }
        return null;
    }

    /** Strings a wire from {@code a} to {@code b} (see {@link #problem} first). */
    public static void link(Level level, BlockPos a, BlockPos b) {
        if (level.getBlockEntity(a) instanceof WireConnectorBlockEntity from && level.getBlockEntity(b) instanceof WireConnectorBlockEntity to
                && !from.links.contains(b)) {
            from.links.add(b.immutable());
            to.links.add(a.immutable());
            from.sync();
            to.sync();
        }
    }

    /** Takes the wire from {@code a} to {@code b} down (its wire is not given back here). */
    public static void unlink(Level level, BlockPos a, BlockPos b) {
        for (BlockPos[] ends : new BlockPos[][]{{a, b}, {b, a}}) {
            if (level.getBlockEntity(ends[0]) instanceof WireConnectorBlockEntity connector && connector.links.remove(ends[1])) {
                connector.sync();
            }
        }
    }

    /** Broken: all its wires come down, each dropping the Low-Voltage Wire it took. */
    public void dropLinks() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (BlockPos other : List.copyOf(this.links)) {
            unlink(this.level, this.worldPosition, other);
            Block.popResource(this.level, this.worldPosition, new ItemStack(OtherSide.LOW_VOLTAGE_WIRE_ITEM.get(), cost(this.worldPosition, other)));
        }
        this.links.clear();
    }

    private void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray("Links", this.links.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.links.clear();
        for (long link : tag.getLongArray("Links")) {
            this.links.add(BlockPos.of(link));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
