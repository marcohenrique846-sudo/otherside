package com.marco.otherside.computer;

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

/** The Computer's open case: its two processor slots and the player's inventory; the energy comes through its data. */
public class ComputerMenu extends AbstractContainerMenu {

    public static final int SLOT_X = 62;
    public static final int SLOT_Y = 30;
    public static final int SLOT_GAP = 36;
    public static final int INVENTORY_Y = 84;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** Client side: from the opening message. */
    public ComputerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new ItemStackHandler(ComputerBlockEntity.SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getItem() instanceof Processor;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }
        }, new SimpleContainerData(ComputerBlockEntity.DATA_COUNT), ContainerLevelAccess.NULL);
    }

    public ComputerMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, ContainerLevelAccess access) {
        super(Computers.COMPUTER_MENU.get(), id);
        this.data = data;
        this.access = access;
        for (int i = 0; i < ComputerBlockEntity.SLOTS; i++) {
            this.addSlot(new SlotItemHandler(items, i, SLOT_X + i * SLOT_GAP, SLOT_Y));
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
        return this.data.get(ComputerBlockEntity.DATA_ENERGY);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int own = ComputerBlockEntity.SLOTS;
        if (index < own) {
            if (!this.moveItemStackTo(stack, own, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!(stack.getItem() instanceof Processor) || !this.moveItemStackTo(stack, 0, own, false)) {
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
        return stillValid(this.access, player, OtherSide.COMPUTER.get());
    }
}
