package com.marco.otherside.cyber;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * A player's implants (attachment {@code otherside:cyber}, kept through death) and the Neural Accelerator's state: how
 * long it still runs and the wait before it can run again (both in ticks).
 */
public final class CyberData implements INBTSerializable<CompoundTag> {

    int implants;
    int active;
    int cooldown;
    boolean dirty = true;

    public boolean has(Implant implant) {
        return (this.implants & implant.bit()) != 0;
    }

    public int mask() {
        return this.implants;
    }

    public boolean any() {
        return this.implants != 0;
    }

    public int active() {
        return this.active;
    }

    public int cooldown() {
        return this.cooldown;
    }

    public void set(Implant implant, boolean in) {
        int now = in ? this.implants | implant.bit() : this.implants & ~implant.bit();
        if (now != this.implants) {
            this.implants = now;
            this.dirty = true;
        }
    }

    public void clear() {
        this.implants = 0;
        this.active = 0;
        this.cooldown = 0;
        this.dirty = true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("implants", this.implants);
        tag.putInt("cooldown", this.cooldown);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.implants = tag.getInt("implants") & ((1 << Implant.values().length) - 1);
        this.cooldown = Math.max(0, tag.getInt("cooldown"));
        this.active = 0;
        this.dirty = true;
    }
}
