package com.marco.otherside.accessory;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * A player's accessory slots (see {@link Accessories}): saved with the player, kept on death only with keepInventory.
 * The companion links, the tentacle lift and the last synced snapshot are runtime state and are never saved.
 */
public class AccessoryInventory extends ItemStackHandler {

    /** UUID of the companion each slot has summoned (server). */
    final UUID[] companions = new UUID[Accessories.SLOTS];
    /** Tentacle pack raised (server: confirmed by {@link Accessories}; client: what the owner asked for). */
    boolean lifted;
    /** Gliding on the bat wings (server: confirmed by {@link Accessories}, which keeps the elytra flag on). */
    boolean gliding;
    /** In the Energy Form (server: confirmed by {@link ElectricForm}; clients: as last synced). */
    boolean electric;
    /** Server: the flying speed last set by the Energy Form, and ticks spent in it (its pack's experience). */
    float electricFlyingSpeed = 0.05F;
    int electricTicks;
    // What the trackers were last told
    final ItemStack[] sent = new ItemStack[Accessories.SLOTS];
    boolean sentLifted;
    boolean sentElectric;

    public AccessoryInventory() {
        super(Accessories.SLOTS);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return Accessories.fits(slot, stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    public boolean isLifted() {
        return this.lifted;
    }

    /**
     * The panel's click on {@code slot}: picks the accessory up, puts the held one in (swapping with what was there)
     * or, with {@code quick}, sends the accessory back to the inventory. Returns whether anything changed.
     */
    public boolean click(int slot, boolean quick, Player player, ItemStack carried, Consumer<ItemStack> setCarried) {
        if (slot < 0 || slot >= getSlots()) {
            return false;
        }
        ItemStack current = getStackInSlot(slot);
        if (quick || carried.isEmpty()) {
            if (current.isEmpty()) {
                return false;
            }
            setStackInSlot(slot, ItemStack.EMPTY);
            if (quick) {
                if (!player.getInventory().add(current)) {
                    player.drop(current, false);
                }
            } else {
                setCarried.accept(current);
            }
            return true;
        }
        if (!isItemValid(slot, carried) || !current.isEmpty() && carried.getCount() > 1) {
            return false; // wrong slot, or a stack in hand with nowhere to put the old accessory
        }
        setStackInSlot(slot, carried.copyWithCount(1));
        setCarried.accept(current.isEmpty() ? carried.copyWithCount(carried.getCount() - 1) : current);
        return true;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        super.deserializeNBT(provider, tag);
        if (this.stacks.size() != Accessories.SLOTS) {
            // Saved by a version with a different number of slots
            NonNullList<ItemStack> resized = NonNullList.withSize(Accessories.SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < Math.min(resized.size(), this.stacks.size()); i++) {
                resized.set(i, this.stacks.get(i));
            }
            this.stacks = resized;
        }
    }
}
