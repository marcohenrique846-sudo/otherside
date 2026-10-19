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

import javax.annotation.Nullable;

/**
 * The Electric Furnace's screen: the input slot, the heater slot under it, the output slot (take only; taking from it
 * gives the experience), the three chip slots in a row, the player's inventory; the energy, progress, heat and the
 * heater's figures come through the furnace's data.
 */
public class ElectricFurnaceMenu extends AbstractContainerMenu {

    public static final int INPUT_X = 56;
    public static final int INPUT_Y = 20;
    public static final int HEATER_X = 56;
    public static final int HEATER_Y = 50;
    public static final int OUTPUT_X = 116;
    public static final int OUTPUT_Y = 34;
    public static final int CHIP_X = 80;
    public static final int CHIP_Y = 62;
    /** Where the player's inventory starts (the screen is 176 high). */
    public static final int INVENTORY_Y = 94;
    private static final int OWN = ElectricFurnaceBlockEntity.SLOTS;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** Client side: from the opening message. */
    public ElectricFurnaceMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new ItemStackHandler(ElectricFurnaceBlockEntity.SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return ElectricFurnaceBlockEntity.fits(slot, stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot >= ElectricFurnaceBlockEntity.HEATER ? 1 : 64;
            }
        }, new SimpleContainerData(ElectricFurnaceBlockEntity.DATA_COUNT), ContainerLevelAccess.NULL, null);
    }

    public ElectricFurnaceMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, ContainerLevelAccess access,
                               @Nullable ElectricFurnaceBlockEntity furnace) {
        super(Energy.ELECTRIC_FURNACE_MENU.get(), id);
        this.data = data;
        this.access = access;
        this.addSlot(new SlotItemHandler(items, ElectricFurnaceBlockEntity.INPUT, INPUT_X, INPUT_Y));
        this.addSlot(new SlotItemHandler(items, ElectricFurnaceBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (furnace != null) {
                    furnace.awardExperience(player);
                }
            }
        });
        this.addSlot(new SlotItemHandler(items, ElectricFurnaceBlockEntity.HEATER, HEATER_X, HEATER_Y));
        for (int i = 0; i < ElectricFurnaceBlockEntity.CHIPS; i++) {
            this.addSlot(new SlotItemHandler(items, ElectricFurnaceBlockEntity.CHIP + i, CHIP_X + i * 18, CHIP_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        this.addDataSlots(data);
    }

    public int energy() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_ENERGY);
    }

    public int progress() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_PROGRESS);
    }

    public int heat() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_HEAT);
    }

    public int coolers() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_COOLERS);
    }

    /** The heater's tier (0: none). */
    public int tier() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_TIER);
    }

    /** Work, energy and heat a tick with the chips (as plain numbers). */
    public float speed() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_SPEED) / 100.0F;
    }

    public float use() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_USE) / 100.0F;
    }

    public float heating() {
        return this.data.get(ElectricFurnaceBlockEntity.DATA_HEATING) / 100.0F;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int end = this.slots.size();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, end, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (stack.getItem() instanceof HeaterItem) {
            if (!this.moveItemStackTo(stack, 2, 3, false)) {
                return ItemStack.EMPTY;
            }
        } else if (ElectricFurnaceBlockEntity.fits(ElectricFurnaceBlockEntity.CHIP, stack)) {
            if (!this.moveItemStackTo(stack, 3, OWN, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            if (index < OWN + 27 ? !this.moveItemStackTo(stack, OWN + 27, end, false) : !this.moveItemStackTo(stack, OWN, OWN + 27, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, OtherSide.ELECTRIC_FURNACE.get());
    }
}
