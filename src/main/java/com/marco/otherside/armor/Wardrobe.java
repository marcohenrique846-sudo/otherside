package com.marco.otherside.armor;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.function.Consumer;

/**
 * A player's wardrobe (attachment {@code otherside:wardrobe}, see {@link Wardrobes}): four sub-armor slots (worn under
 * the armor: head, chest, legs, feet) and four cosmetic slots (what is shown in place of the armor), plus how each
 * part of the body is shown ({@link #COSMETIC}, {@link #REAL} or {@link #HIDDEN}).
 */
public class Wardrobe extends ItemStackHandler {

    public static final int SLOTS = 8;
    /** Show the cosmetic piece if there is one (else the armor). */
    public static final int COSMETIC = 0;
    /** Show the real armor, whatever the cosmetic slot holds. */
    public static final int REAL = 1;
    /** Show nothing on that part (no armor, no sub-armor). */
    public static final int HIDDEN = 2;
    /** The armor slots by row: head, chest, legs, feet. */
    public static final EquipmentSlot[] PARTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    final int[] modes = new int[PARTS.length];
    // What the trackers were last told
    final ItemStack[] sent = new ItemStack[SLOTS];
    int sentModes = -1;

    public Wardrobe() {
        super(SLOTS);
    }

    /** The row of {@code slot} (0 head .. 3 feet), or -1 for a hand. */
    public static int row(EquipmentSlot slot) {
        for (int i = 0; i < PARTS.length; i++) {
            if (PARTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    public static int subSlot(int row) {
        return row;
    }

    public static int cosmeticSlot(int row) {
        return PARTS.length + row;
    }

    public ItemStack sub(EquipmentSlot slot) {
        int row = row(slot);
        return row < 0 ? ItemStack.EMPTY : this.getStackInSlot(subSlot(row));
    }

    public ItemStack cosmetic(EquipmentSlot slot) {
        int row = row(slot);
        return row < 0 ? ItemStack.EMPTY : this.getStackInSlot(cosmeticSlot(row));
    }

    public int mode(EquipmentSlot slot) {
        int row = row(slot);
        return row < 0 ? COSMETIC : this.modes[row];
    }

    public void setMode(int row, int mode) {
        if (row >= 0 && row < PARTS.length) {
            this.modes[row] = Math.floorMod(mode, 3);
        }
    }

    public int packedModes() {
        int packed = 0;
        for (int i = 0; i < PARTS.length; i++) {
            packed |= this.modes[i] << i * 2;
        }
        return packed;
    }

    public void unpackModes(int packed) {
        for (int i = 0; i < PARTS.length; i++) {
            this.modes[i] = Math.floorMod(packed >> i * 2 & 3, 3);
        }
    }

    /** What is shown on {@code slot} of a player wearing {@code real} there. */
    public ItemStack shown(EquipmentSlot slot, ItemStack real) {
        return switch (this.mode(slot)) {
            case HIDDEN -> ItemStack.EMPTY;
            case REAL -> real;
            default -> {
                ItemStack cosmetic = this.cosmetic(slot);
                yield cosmetic.isEmpty() ? real : cosmetic;
            }
        };
    }

    /** The sub-armor shown on {@code slot} (none while that part is hidden). */
    public ItemStack shownSub(EquipmentSlot slot) {
        return this.mode(slot) == HIDDEN ? ItemStack.EMPTY : this.sub(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        int row = slot % PARTS.length;
        return slot < PARTS.length ? Wardrobes.fitsSub(PARTS[row], stack) : Wardrobes.fitsCosmetic(PARTS[row], stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    /**
     * The panel's click on {@code slot}: picks the piece up, puts the held one in (swapping with what was there) or,
     * with {@code quick}, sends the piece back to the inventory. Returns whether anything changed.
     */
    public boolean click(int slot, boolean quick, Player player, ItemStack carried, Consumer<ItemStack> setCarried) {
        if (slot < 0 || slot >= SLOTS) {
            return false;
        }
        ItemStack current = this.getStackInSlot(slot);
        if (quick || carried.isEmpty()) {
            if (current.isEmpty()) {
                return false;
            }
            this.setStackInSlot(slot, ItemStack.EMPTY);
            if (quick) {
                if (!player.getInventory().add(current)) {
                    player.drop(current, false);
                }
            } else {
                setCarried.accept(current);
            }
            return true;
        }
        if (!this.isItemValid(slot, carried) || !current.isEmpty() && carried.getCount() > 1) {
            return false;
        }
        this.setStackInSlot(slot, carried.copyWithCount(1));
        setCarried.accept(current.isEmpty() ? carried.copyWithCount(carried.getCount() - 1) : current);
        return true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = super.serializeNBT(provider);
        tag.putInt("Modes", this.packedModes());
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        super.deserializeNBT(provider, tag);
        if (this.stacks.size() != SLOTS) {
            net.minecraft.core.NonNullList<ItemStack> resized = net.minecraft.core.NonNullList.withSize(SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < Math.min(SLOTS, this.stacks.size()); i++) {
                resized.set(i, this.stacks.get(i));
            }
            this.stacks = resized;
        }
        this.unpackModes(tag.getInt("Modes"));
    }
}
