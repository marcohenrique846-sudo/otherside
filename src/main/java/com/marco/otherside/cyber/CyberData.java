package com.marco.otherside.cyber;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * A player's implants (attachment {@code otherside:cyber}, kept through death) and the Neural Accelerator's state: how
 * long it still runs and the wait before it can run again (both in ticks), and whether its mark shows on the back.
 */
public final class CyberData implements INBTSerializable<CompoundTag> {

    int implants;
    int active;
    int cooldown;
    /** Since 1.44.0: the accelerator's mark shown on the back (the spine of metal), set at the Surgery Table. */
    boolean spine;
    boolean dirty = true;
    /** 1.83.0: ticks the little robot still has to last (0: in one's own body). */
    int robot;
    /** 1.102.0: ticks before the Rebirth Core can work again. */
    int rebirthWait;
    /** 1.83.0: the Scanner Eye's key held down. */
    boolean scanning;

    public int robot() {
        return this.robot;
    }

    public int rebirthWait() {
        return this.rebirthWait;
    }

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

    public boolean spine() {
        return this.spine;
    }

    public void setSpine(boolean spine) {
        if (this.spine != spine) {
            this.spine = spine;
            this.dirty = true;
        }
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
        this.spine = false;
        this.robot = 0;
        this.scanning = false;
        this.dirty = true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("implants", this.implants);
        tag.putInt("cooldown", this.cooldown);
        tag.putBoolean("spine", this.spine);
        tag.putInt("robot", this.robot);
        tag.putInt("rebirthWait", this.rebirthWait);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.implants = tag.getInt("implants") & ((1 << Implant.values().length) - 1);
        this.cooldown = Math.max(0, tag.getInt("cooldown"));
        this.spine = tag.getBoolean("spine");
        this.active = 0;
        this.robot = Math.max(0, tag.getInt("robot"));
        this.rebirthWait = Math.max(0, tag.getInt("rebirthWait"));
        this.dirty = true;
    }
}
