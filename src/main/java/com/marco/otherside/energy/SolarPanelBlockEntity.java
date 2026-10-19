package com.marco.otherside.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The Solar Panel's insides: a Battery Pack slot ({@link #BATTERY}) and three chip slots. Under the open sky it makes
 * {@link #BASE_RATE} energy a tick at full sun (less at dawn and dusk, under rain and thunder, none at night or under a
 * roof), plus {@link ChipItem#boost} times that for each Efficiency Chip. That energy is shared fairly between the pack
 * in it and the machines it powers: beside it or along cables ({@link EnergyNetwork}). A Creative Chip fills the pack
 * and the machines at once, whatever the sun.
 */
public class SolarPanelBlockEntity extends BlockEntity implements MenuProvider {

    public static final int BATTERY = 0;
    public static final int CHIPS = 3;
    public static final int SLOTS = 1 + CHIPS;
    /** Charge a tick at full sun, no chips (a pack fills in 75 s). */
    public static final float BASE_RATE = 4.0F;
    /** Synced to the screen: the pack's charge (-1: none), the rate (x100), the sun (%), a Creative Chip (1). */
    public static final int DATA_CHARGE = 0;
    public static final int DATA_RATE = 1;
    public static final int DATA_SUN = 2;
    public static final int DATA_CREATIVE = 3;
    /** Synced: machines powered (beside it or along its cables). */
    public static final int DATA_MACHINES = 4;
    public static final int DATA_COUNT = 5;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == BATTERY ? stack.getItem() instanceof BatteryPackItem : stack.getItem() instanceof ChipItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            SolarPanelBlockEntity.this.setChanged();
        }
    };
    private float buffer;
    private int rate;
    private int sun;
    private int machines;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ItemStack pack = SolarPanelBlockEntity.this.items.getStackInSlot(BATTERY);
            return switch (index) {
                case DATA_CHARGE -> pack.isEmpty() ? -1 : BatteryPackItem.charge(pack);
                case DATA_RATE -> SolarPanelBlockEntity.this.rate;
                case DATA_SUN -> SolarPanelBlockEntity.this.sun;
                case DATA_CREATIVE -> SolarPanelBlockEntity.this.hasCreativeChip() ? 1 : 0;
                case DATA_MACHINES -> SolarPanelBlockEntity.this.machines;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(Energy.SOLAR_PANEL.get(), pos, state);
    }

    public ItemStackHandler items() {
        return this.items;
    }

    /** 0..1: how much sun reaches a panel at {@code pos} now. */
    public static float sunlight(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasFixedTime() || !level.canSeeSky(pos.above())) {
            return 0.0F;
        }
        long time = Math.floorMod(level.getDayTime(), 24000L);
        // full from mid-morning to mid-afternoon, fading at dawn and dusk, none at night
        float day;
        if (time >= 13000L && time < 23000L) {
            day = 0.0F;
        } else {
            long fromDawn = time >= 23000L ? time - 23000L : time + 1000L; // 0 at dawn (23000) .. 14000 at nightfall
            day = Math.min(1.0F, Math.min(fromDawn / 3000.0F, (14000L - fromDawn) / 3000.0F));
        }
        if (level.isThundering()) {
            day *= 0.3F;
        } else if (level.isRaining()) {
            day *= 0.6F;
        }
        return Math.max(0.0F, day);
    }

    /** Charge a tick for {@code sun} (0..1) and the chips' total boost. */
    public static float rate(float sun, int boost) {
        return BASE_RATE * sun * (1 + boost);
    }

    public int chipBoost() {
        int boost = 0;
        for (int i = 1; i <= CHIPS; i++) {
            if (this.items.getStackInSlot(i).getItem() instanceof ChipItem chip) {
                boost += chip.boost;
            }
        }
        return boost;
    }

    public boolean hasCreativeChip() {
        for (int i = 1; i <= CHIPS; i++) {
            if (this.items.getStackInSlot(i).getItem() instanceof ChipItem chip && chip.creative) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity panel) {
        float sun = sunlight(level, pos);
        float rate = rate(sun, panel.chipBoost());
        panel.sun = Math.round(sun * 100.0F);
        panel.rate = Math.round(rate * 100.0F);
        List<BlockPos> cables = new ArrayList<>();
        List<EnergyNetwork.Consumer> takers = new ArrayList<>(EnergyNetwork.scan(level, pos, cables));
        // the cables glow while energy flows through them to a machine (looked at twice a second)
        if (level.getGameTime() % 10 == 0) {
            boolean flowing = panel.rate > 0 && takers.stream().anyMatch(t -> t.energySpace() > 0) || panel.hasCreativeChip() && !takers.isEmpty();
            for (BlockPos at : cables) {
                BlockState cable = level.getBlockState(at);
                if (cable.getBlock() instanceof CableBlock && cable.getValue(CableBlock.POWERED) != flowing) {
                    level.setBlock(at, cable.setValue(CableBlock.POWERED, flowing), 2);
                }
            }
        }
        panel.machines = takers.size();
        ItemStack pack = panel.items.getStackInSlot(BATTERY);
        if (!pack.isEmpty()) {
            takers.add(new PackTaker(pack));
        }
        if (panel.hasCreativeChip()) {
            for (EnergyNetwork.Consumer taker : takers) {
                taker.receiveEnergy(taker.energySpace());
            }
            panel.buffer = 0.0F;
            if (!takers.isEmpty()) {
                panel.setChanged();
            }
            return;
        }
        boolean anyNeeds = takers.stream().anyMatch(t -> t.energySpace() > 0);
        if (!anyNeeds) {
            panel.buffer = 0.0F;
            return;
        }
        panel.buffer += rate;
        int whole = (int) panel.buffer;
        if (whole > 0) {
            panel.buffer -= whole;
            int left = EnergyNetwork.share(whole, takers);
            panel.buffer = Math.min(panel.buffer + left, BASE_RATE * 8.0F);
            panel.setChanged();
        }
    }

    /** The Battery Pack in the panel, as one more taker of its energy. */
    private record PackTaker(ItemStack pack) implements EnergyNetwork.Consumer {
        @Override
        public int energySpace() {
            return BatteryPackItem.CAPACITY - BatteryPackItem.charge(this.pack);
        }

        @Override
        public void receiveEnergy(int amount) {
            BatteryPackItem.setCharge(this.pack, BatteryPackItem.charge(this.pack) + amount);
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < SLOTS; i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.items.getStackInSlot(i));
            this.items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.deserializeNBT(registries, tag.getCompound("Items"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.otherside.solar_panel");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SolarPanelMenu(id, inventory, this.items, this.data, ContainerLevelAccess.create(this.level, this.worldPosition));
    }
}
