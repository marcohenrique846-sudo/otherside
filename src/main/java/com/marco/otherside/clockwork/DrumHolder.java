package com.marco.otherside.clockwork;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** 1.94.0: a block that has a place for a drum. */
public interface DrumHolder {

    ItemStack drum();

    /** Whether the drum there has done what it was put there for (a stand's is full, a machine's as good as run down). */
    boolean done();

    void setDrum(ItemStack drum);

    /** Puts a drum there: what is given back (nothing, or the one that was done), or null if there is no place for it. */
    @Nullable
    default ItemStack trade(ItemStack drum) {
        if (!(drum.getItem() instanceof DrumItem) || !this.drum().isEmpty() && !this.done()) {
            return null;
        }
        ItemStack old = this.drum();
        this.setDrum(drum.copyWithCount(1));
        return old;
    }

    /** Whether its turns have come down to where the bell rings. */
    default boolean low() {
        return !this.drum().isEmpty() && DrumItem.part(this.drum()) <= ClockConfig.of(ClockConfig.BELL_AT) + 1.0E-4F;
    }
}
