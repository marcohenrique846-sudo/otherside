package com.marco.otherside.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What travels inside an Item Cable. Each stack goes in from a side, glides to the middle ({@link #SPEED} of a block a
 * tick), and there picks its way out: the first step on the shortest way, through the cables, to the nearest
 * container that will take it (never the one it came from, nor a hopper that feeds the cables). On reaching the side it passes into the next cable or into
 * the container; what the container cannot take turns back to the middle and looks for another. With nowhere to go it
 * waits in the middle. At most {@link #MAX_ITEMS} stacks in a cable (a hopper above a full one waits). The clients get
 * every change and glide the stacks themselves in between, drawn through the glass (client/energy/ItemCableRenderer).
 */
public class ItemCableBlockEntity extends BlockEntity {

    public static final float SPEED = 0.125F;
    public static final int MAX_ITEMS = 6;
    /** Cables looked through for a way out. */
    private static final int SEARCH = 128;

    /** A stack in the cable: came in from {@code from}, leaves by {@code to} (null: not chosen / nowhere yet). */
    public static final class Traveler {
        public ItemStack stack;
        public Direction from;
        @Nullable
        public Direction to;
        public float progress;
        /** The container it came from (not taken back there). */
        @Nullable
        public BlockPos origin;
        int wait;

        Traveler(ItemStack stack, Direction from, @Nullable BlockPos origin) {
            this.stack = stack;
            this.from = from;
            this.origin = origin;
        }

        /** Where it is in the cable (0..1 in each axis) at {@code progress}. */
        public Vec3 position(float progress) {
            Vec3 center = new Vec3(0.5D, 0.5D, 0.5D);
            if (progress < 0.5F) {
                return center.add(Vec3.atLowerCornerOf(this.from.getNormal()).scale(0.5D - progress));
            }
            return this.to == null ? center : center.add(Vec3.atLowerCornerOf(this.to.getNormal()).scale(progress - 0.5D));
        }
    }

    private final List<Traveler> travelers = new ArrayList<>();

    public ItemCableBlockEntity(BlockPos pos, BlockState state) {
        super(Energy.ITEM_CABLE.get(), pos, state);
    }

    public List<Traveler> travelers() {
        return this.travelers;
    }

    /** Takes {@code stack} in from {@code from} (the side it enters by). Returns what it could not take. */
    public ItemStack accept(ItemStack stack, Direction from, @Nullable BlockPos origin, boolean simulate) {
        if (stack.isEmpty() || this.travelers.size() >= MAX_ITEMS) {
            return stack;
        }
        if (!simulate) {
            this.travelers.add(new Traveler(stack.copy(), from, origin));
            this.changed();
        }
        return ItemStack.EMPTY;
    }

    /** The cable as a container, seen from {@code side}: items go in (from that side), nothing comes out. */
    public IItemHandler handler(@Nullable Direction side) {
        Direction from = side == null ? Direction.UP : side;
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return ItemCableBlockEntity.this.accept(stack, from, ItemCableBlockEntity.this.worldPosition.relative(from), simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return true;
            }
        };
    }

    private void changed() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ItemCableBlockEntity cable) {
        if (level.isClientSide) {
            cable.clientTick(level, pos);
            return;
        }
        boolean changed = false;
        for (int i = cable.travelers.size() - 1; i >= 0; i--) {
            Traveler t = cable.travelers.get(i);
            if (t.progress < 0.5F) {
                t.progress = Math.min(0.5F, t.progress + SPEED);
                continue;
            }
            if (t.to == null) {
                // in the middle: look for a way out (again every half second while there is none)
                if (t.wait-- > 0) {
                    continue;
                }
                t.to = route(level, pos, t.stack, t.origin);
                t.wait = 10;
                if (t.to != null) {
                    changed = true;
                }
                continue;
            }
            t.progress += SPEED;
            if (t.progress < 1.0F) {
                continue;
            }
            ItemStack left = cable.deliver(level, pos, t);
            changed = true;
            if (left.isEmpty()) {
                cable.travelers.remove(i);
            } else {
                // could not go on: back to the middle to look again
                t.stack = left;
                t.from = t.to;
                t.to = null;
                t.progress = 0.5F;
                t.wait = 10;
            }
        }
        if (changed) {
            cable.changed();
        }
    }

    /** At the side: into the next cable, or the container there. Returns what did not go. */
    private ItemStack deliver(Level level, BlockPos pos, Traveler t) {
        BlockPos next = pos.relative(t.to);
        if (level.getBlockEntity(next) instanceof ItemCableBlockEntity other) {
            return other.accept(t.stack, t.to.getOpposite(), t.origin, false);
        }
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, next, t.to.getOpposite());
        return handler == null ? t.stack : ItemHandlerHelper.insertItem(handler, t.stack, false);
    }

    /**
     * The way out of the cable at {@code start} toward the nearest container (through the cables) that would take
     * {@code stack}, not {@code origin}; null if none.
     */
    @Nullable
    public static Direction route(Level level, BlockPos start, ItemStack stack, @Nullable BlockPos origin) {
        Map<BlockPos, Direction> firstStep = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        firstStep.put(start, null);
        queue.add(start);
        int seen = 0;
        while (!queue.isEmpty() && seen++ < SEARCH) {
            BlockPos at = queue.poll();
            Direction first = firstStep.get(at);
            for (Direction direction : Direction.values()) {
                BlockPos next = at.relative(direction);
                if (firstStep.containsKey(next) || !level.isLoaded(next)) {
                    continue;
                }
                Direction step = first == null ? direction : first;
                if (level.getBlockEntity(next) instanceof ItemCableBlockEntity) {
                    firstStep.put(next, step);
                    queue.add(next);
                } else if (!next.equals(origin) && !feeds(level, next, direction.getOpposite())) {
                    IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, next, direction.getOpposite());
                    if (handler != null && ItemHandlerHelper.insertItem(handler, stack, true).getCount() < stack.getCount()) {
                        return step;
                    }
                }
            }
        }
        return null;
    }

    /** A hopper at {@code pos} turned toward {@code facing}: it feeds the cables, so nothing is sent back into it. */
    private static boolean feeds(Level level, BlockPos pos, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(net.minecraft.world.level.block.HopperBlock.FACING) && state.getValue(net.minecraft.world.level.block.HopperBlock.FACING) == facing;
    }

    /** Client: the stacks glide on between the server's updates; now and then a glint follows one. */
    private void clientTick(Level level, BlockPos pos) {
        for (Traveler t : this.travelers) {
            float max = t.to == null ? 0.5F : 1.0F;
            t.progress = Math.min(max, t.progress + SPEED);
            if (level.random.nextInt(6) == 0) {
                Vec3 at = t.position(t.progress).add(pos.getX(), pos.getY(), pos.getZ());
                level.addParticle(ParticleTypes.END_ROD, at.x + (level.random.nextDouble() - 0.5D) * 0.3D, at.y + (level.random.nextDouble() - 0.5D) * 0.3D,
                        at.z + (level.random.nextDouble() - 0.5D) * 0.3D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (Traveler t : this.travelers) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, t.stack);
        }
        this.travelers.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (Traveler t : this.travelers) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", t.stack.save(registries));
            entry.putInt("From", t.from.get3DDataValue());
            entry.putInt("To", t.to == null ? -1 : t.to.get3DDataValue());
            entry.putFloat("Progress", t.progress);
            if (t.origin != null) {
                entry.putLong("Origin", t.origin.asLong());
            }
            list.add(entry);
        }
        tag.put("Travelers", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.travelers.clear();
        for (Tag raw : tag.getList("Travelers", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (stack.isEmpty()) {
                continue;
            }
            Traveler t = new Traveler(stack, Direction.from3DDataValue(entry.getInt("From")),
                    entry.contains("Origin") ? BlockPos.of(entry.getLong("Origin")) : null);
            int to = entry.getInt("To");
            t.to = to < 0 ? null : Direction.from3DDataValue(to);
            t.progress = entry.getFloat("Progress");
            this.travelers.add(t);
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
