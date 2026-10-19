package com.marco.otherside.energy;

import com.marco.otherside.OtherSide;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Solar Panel's screen: the Battery Pack slot on the left, the three chip slots on the right, the player's
 * inventory below; the panel's charge, rate and sun come through {@link SolarPanelBlockEntity}'s data.
 */
public class SolarPanelMenu extends AbstractContainerMenu {

    public static final int BATTERY_X = 44;
    public static final int BATTERY_Y = 35;
    public static final int CHIP_X = 134;
    public static final int CHIP_Y = 17;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** Client side: from the opening message. */
    public SolarPanelMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new ItemStackHandler(SolarPanelBlockEntity.SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == SolarPanelBlockEntity.BATTERY ? stack.getItem() instanceof BatteryPackItem : stack.getItem() instanceof ChipItem;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }
        }, new SimpleContainerData(SolarPanelBlockEntity.DATA_COUNT), ContainerLevelAccess.NULL);
    }

    public SolarPanelMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, ContainerLevelAccess access) {
        super(Energy.SOLAR_PANEL_MENU.get(), id);
        this.data = data;
        this.access = access;
        this.addSlot(new SlotItemHandler(items, SolarPanelBlockEntity.BATTERY, BATTERY_X, BATTERY_Y));
        for (int i = 0; i < SolarPanelBlockEntity.CHIPS; i++) {
            this.addSlot(new SlotItemHandler(items, 1 + i, CHIP_X, CHIP_Y + i * 18));
        }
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

    public int charge() {
        return this.data.get(SolarPanelBlockEntity.DATA_CHARGE);
    }

    /** Charge a tick, x100. */
    public int rate() {
        return this.data.get(SolarPanelBlockEntity.DATA_RATE);
    }

    public int sun() {
        return this.data.get(SolarPanelBlockEntity.DATA_SUN);
    }

    public boolean creative() {
        return this.data.get(SolarPanelBlockEntity.DATA_CREATIVE) != 0;
    }

    public int machines() {
        return this.data.get(SolarPanelBlockEntity.DATA_MACHINES);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int panel = SolarPanelBlockEntity.SLOTS;
        int end = this.slots.size();
        if (index < panel) {
            if (!this.moveItemStackTo(stack, panel, end, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof BatteryPackItem) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof ChipItem) {
            if (!this.moveItemStackTo(stack, 1, panel, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < panel + 27) {
            if (!this.moveItemStackTo(stack, panel + 27, end, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, panel, panel + 27, false)) {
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
        return stillValid(this.access, player, OtherSide.SOLAR_PANEL.get());
    }
}
