package com.marco.otherside.clockwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** 1.94.0: a machine moved by a spring: the sawmill, the grinder, the strap loom, the forge hammer and the spring press ({@link MachineKind}). */
public class ClockMachine extends KineticBlockEntity implements ClockNet.Pulsed, Controls.Cammed, DrumHolder, MenuProvider {

    public static class MachineBlock extends KineticBlock {

        public final MachineKind kind;

        public MachineBlock(MachineKind kind, Properties properties, VoxelShape shape) {
            super(properties, shape, ClockMachine::new);
            this.kind = kind;
        }

        @Override
        protected boolean ahead() {
            return false;
        }

        @Override
        public boolean joins(BlockState state, Direction side) {
            return side != Direction.UP && side != state.getValue(FACING);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof ClockMachine machine) {
                server.openMenu(machine, buf -> buf.writeBlockPos(pos).writeEnum(this.kind));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof ClockMachine machine ? Stores.signal(DrumItem.part(machine.drum())) : 0;
        }
    }

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int DRUM = 2;
    public static final int SLOTS = 3;

    /** Why it stands still, or that it does not. */
    public enum Status {
        WORKING, IDLE, NO_POWER, WEAK, FULL, BEAT, CAMS
    }

    private static final Direction[] SIDES = Direction.values();

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return fits(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == DRUM ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ClockMachine.this.dirty = true;
            ClockMachine.this.setChanged();
        }
    };
    private float stored;
    private boolean fed;
    private Status status = Status.IDLE;
    private float reaches;
    private boolean dirty = true;
    private int shown;
    private int seen;
    @Nullable
    private ClockRecipe recipe;
    /** (The client's: when it last struck.) */
    public long struckAt = -100L;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ClockMachine m = ClockMachine.this;
            return switch (index) {
                case 0 -> Math.round(Math.min(1.0F, m.stored / Math.max(0.001F, m.kind().energy())) * 100.0F);
                case 1 -> m.status.ordinal();
                case 2 -> Math.round(m.reaches * 10.0F);
                case 3 -> Math.round(m.kind().torque() * 10.0F);
                case 4 -> Math.round(m.kind().energy() * 10.0F);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public ClockMachine(BlockPos pos, BlockState state) {
        super(Clockwork.MACHINE_ENTITY.get(), pos, state);
    }

    public MachineKind kind() {
        return ((MachineBlock) this.getBlockState().getBlock()).kind;
    }

    private boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case DRUM -> stack.getItem() instanceof DrumItem;
            case INPUT -> this.level == null || find(this.level, this.kind(), stack) != null;
            default -> true;
        };
    }

    /** What the machine makes of {@code stack} (null: nothing). */
    @Nullable
    public static ClockRecipe find(Level level, MachineKind kind, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<ClockRecipe> holder : level.getRecipeManager().getAllRecipesFor(Clockwork.RECIPE_TYPE.get())) {
            if (holder.value().machine().equals(kind.id) && holder.value().ingredient().test(stack)) {
                return holder.value();
            }
        }
        return null;
    }

    public ItemStackHandler items() {
        return this.items;
    }

    public Status status() {
        return this.status;
    }

    @Override
    public ItemStack drum() {
        return this.items.getStackInSlot(DRUM);
    }

    @Override
    public boolean done() {
        return this.low();
    }

    @Override
    public void setDrum(ItemStack drum) {
        this.items.setStackInSlot(DRUM, drum);
        this.sync();
    }

    private boolean room() {
        ItemStack out = this.items.getStackInSlot(OUTPUT);
        return out.isEmpty() || ItemStack.isSameItemSameComponents(out, this.recipe.result()) && out.getCount() + this.recipe.result().getCount() <= out.getMaxStackSize();
    }

    /** Whether all it needs to do its work once is there. */
    private boolean ready() {
        return this.recipe != null && this.items.getStackInSlot(INPUT).getCount() >= this.recipe.count() && this.room();
    }

    @Override
    protected void serverTick() {
        if (this.dirty) {
            this.dirty = false;
            this.recipe = find(this.level, this.kind(), this.items.getStackInSlot(INPUT));
            int now = Stores.signal(DrumItem.part(this.drum()));
            if (now != this.shown) {
                this.shown = now;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
            // (what lies in it is drawn: the players are told when it is another thing)
            int look = 31 * (31 * net.minecraft.world.item.Item.getId(this.items.getStackInSlot(INPUT).getItem()) + net.minecraft.world.item.Item.getId(this.items.getStackInSlot(OUTPUT).getItem()))
                    + net.minecraft.world.item.Item.getId(this.drum().getItem());
            if (look != this.seen) {
                this.seen = look;
                this.sync();
            }
        }
        MachineKind kind = this.kind();
        float need = kind.energy();
        float own = this.drum().getItem() instanceof DrumItem item && DrumItem.energy(this.drum()) > 0.0F ? item.tier.torque() : 0.0F;
        if (this.level.getGameTime() % 5L == 0L || own > 0.0F) {
            this.reaches = Math.max(own, ClockNet.torque(this.level, this.worldPosition, SIDES));
        }
        if (this.recipe == null || this.items.getStackInSlot(INPUT).getCount() < this.recipe.count()) {
            this.status = Status.IDLE;
            this.fed = false;
            return;
        }
        if (!this.room()) {
            this.status = Status.FULL;
            return;
        }
        boolean cams = Controls.Cams.beside(this.level, this.worldPosition);
        boolean beaten = cams || ClockNet.beaten(this.level, this.worldPosition, SIDES);
        if (this.stored < need - 0.001F) {
            float want = Math.min(need - this.stored, need / (beaten ? 8.0F : Math.max(1, kind.ticks())));
            float got = 0.0F;
            if (own >= kind.torque() - 0.001F) {
                got = Math.min(want, DrumItem.energy(this.drum()));
                DrumItem.set(this.drum(), DrumItem.energy(this.drum()) - got);
                this.dirty = true;
            }
            if (got < want - 1.0E-4F) {
                got += ClockNet.draw(this.level, this.worldPosition, want - got, kind.torque(), SIDES);
            }
            this.stored += got;
            if (got > 0.0F) {
                this.turn(8.0F);
                this.setChanged();
            } else {
                this.status = this.reaches > 0.0F && this.reaches < kind.torque() - 0.001F ? Status.WEAK : Status.NO_POWER;
                return;
            }
        }
        this.status = cams ? Status.CAMS : beaten ? Status.BEAT : Status.WORKING;
        if (!beaten && this.stored >= need - 0.001F) {
            this.work();
        }
    }

    private boolean wound() {
        return this.stored >= this.kind().energy() - 0.001F;
    }

    /** The escapement's beat: once each, if no cylinder has it in hand. */
    @Override
    public void pulse() {
        if (this.ready() && this.wound() && !Controls.Cams.beside(this.level, this.worldPosition)) {
            this.work();
        }
    }

    /** Track 1 lays the next piece under the tool, track 2 strikes. */
    @Override
    public void cam(int track) {
        if (track == 0 && this.ready() && !this.fed) {
            this.fed = true;
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.4F, 0.8F);
        } else if (track == 1 && this.fed && this.ready() && this.wound()) {
            this.work();
            this.fed = false;
        }
    }

    private void work() {
        ItemStack from = this.items.getStackInSlot(INPUT).copyWithCount(1);
        this.stored -= this.kind().energy();
        this.items.extractItem(INPUT, this.recipe.count(), false);
        ItemStack out = this.items.getStackInSlot(OUTPUT);
        this.items.setStackInSlot(OUTPUT, out.isEmpty() ? this.recipe.result().copy() : out.copyWithCount(out.getCount() + this.recipe.result().getCount()));
        this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, 0);
        ServerLevel server = (ServerLevel) this.level;
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 0.8D;
        double z = this.worldPosition.getZ() + 0.5D;
        switch (this.kind()) {
            case SAWMILL -> {
                server.playSound(null, this.worldPosition, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.5F, 0.8F);
                server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, from), x, y, z, 8, 0.2D, 0.05D, 0.2D, 0.06D);
            }
            case GRINDER -> {
                server.playSound(null, this.worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.35F, 0.7F);
                server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, from), x, y, z, 8, 0.25D, 0.05D, 0.25D, 0.03D);
            }
            case LOOM -> server.playSound(null, this.worldPosition, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.6F, 1.0F);
            case HAMMER -> {
                server.playSound(null, this.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.22F, 1.5F);
                server.sendParticles(ParticleTypes.CRIT, x, y, z, 10, 0.15D, 0.05D, 0.15D, 0.25D);
            }
            case PRESS -> {
                server.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, 0.6F);
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.getBlockState()), x, y, z, 6, 0.2D, 0.05D, 0.2D, 0.05D);
            }
        }
        this.sync();
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        if (id == 1) {
            this.struckAt = this.level.getGameTime();
            return true;
        }
        return super.triggerEvent(id, data);
    }

    /** What belts, hoppers and arms see: a drum goes to its place, goods to theirs; what is made comes out, and the drum once it has run down. */
    public IItemHandler handler() {
        return new IItemHandler() {
            private final ItemStackHandler items = ClockMachine.this.items;

            @Override
            public int getSlots() {
                return SLOTS;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return this.items.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return this.isItemValid(slot, stack) ? this.items.insertItem(slot, stack, simulate) : stack;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == OUTPUT || slot == DRUM && DrumItem.energy(ClockMachine.this.drum()) <= 0.0F ? this.items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return this.items.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == DRUM ? DrumItem.energy(stack) > 0.0F : slot == INPUT && this.items.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new Menu(id, inventory, this.kind(), this.items, this.data, ContainerLevelAccess.create(this.level, this.worldPosition));
    }

    @Override
    public void dropContents() {
        for (int i = 0; i < SLOTS; i++) {
            Block.popResource(this.level, this.worldPosition, this.items.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
        tag.putFloat("Stored", this.stored);
        tag.putBoolean("Fed", this.fed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.deserializeNBT(registries, tag.getCompound("Items"));
        this.stored = tag.getFloat("Stored");
        this.fed = tag.getBoolean("Fed");
        this.dirty = true;
    }

    /** The machines' screen: what goes in, what comes out, the drum, and the player's things. */
    public static class Menu extends AbstractContainerMenu {

        public static final int INPUT_X = 44;
        public static final int OUTPUT_X = 116;
        public static final int ROW_Y = 28;
        public static final int DRUM_X = 14;
        public static final int DRUM_Y = 46;
        public final MachineKind kind;
        private final ContainerData data;
        private final ContainerLevelAccess access;

        public Menu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
            this(id, inventory, buf.readBlockPos(), buf.readEnum(MachineKind.class));
        }

        private Menu(int id, Inventory inventory, BlockPos pos, MachineKind kind) {
            this(id, inventory, kind, inventory.player.level().getBlockEntity(pos) instanceof ClockMachine machine ? machine.items : new ItemStackHandler(SLOTS),
                    new SimpleContainerData(5), ContainerLevelAccess.create(inventory.player.level(), pos));
        }

        Menu(int id, Inventory inventory, MachineKind kind, ItemStackHandler items, ContainerData data, ContainerLevelAccess access) {
            super(Clockwork.MACHINE_MENU.get(), id);
            this.kind = kind;
            this.data = data;
            this.access = access;
            this.addSlot(new SlotItemHandler(items, INPUT, INPUT_X, ROW_Y));
            this.addSlot(new SlotItemHandler(items, OUTPUT, OUTPUT_X, ROW_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
            this.addSlot(new SlotItemHandler(items, DRUM, DRUM_X, DRUM_Y));
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
            }
            this.addDataSlots(data);
        }

        /** How near the next operation is (0..1). */
        public float part() {
            return this.data.get(0) / 100.0F;
        }

        public Status status() {
            return Status.values()[Math.floorMod(this.data.get(1), Status.values().length)];
        }

        public float reaches() {
            return this.data.get(2) / 10.0F;
        }

        public float least() {
            return this.data.get(3) / 10.0F;
        }

        public float each() {
            return this.data.get(4) / 10.0F;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = this.slots.get(index);
            if (!slot.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();
            boolean moved;
            if (index < SLOTS) {
                moved = this.moveItemStackTo(stack, SLOTS, this.slots.size(), true);
            } else if (stack.getItem() instanceof DrumItem) {
                moved = this.moveItemStackTo(stack, DRUM, DRUM + 1, false);
            } else {
                moved = this.moveItemStackTo(stack, INPUT, INPUT + 1, false)
                        || (index < SLOTS + 27 ? this.moveItemStackTo(stack, SLOTS + 27, this.slots.size(), false) : this.moveItemStackTo(stack, SLOTS, SLOTS + 27, false));
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return copy;
        }

        @Override
        public boolean stillValid(Player player) {
            return this.access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof MachineBlock && player.canInteractWithBlock(pos, 4.0D), true);
        }
    }
}
