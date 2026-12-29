package com.marco.otherside.race;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** A player's race. A race no longer in the mod (the vampire, until 1.98.0) is read as human. */
public class RaceData implements INBTSerializable<CompoundTag> {

    Race race = Race.HUMAN;
    boolean dirty = true;

    public Race race() {
        return this.race;
    }

    public void setRace(Race race) {
        if (race != this.race) {
            this.race = race;
            this.dirty = true;
        }
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("race", this.race.key());
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        Race named = Race.named(tag.getString("race"));
        this.race = named == null ? Race.HUMAN : named;
        this.dirty = true;
    }
}
