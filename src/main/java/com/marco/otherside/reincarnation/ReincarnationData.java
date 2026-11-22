package com.marco.otherside.reincarnation;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.HashSet;
import java.util.Set;

/**
 * A player's reincarnation in this world (attachment {@code otherside:reincarnation}, kept through death): the points
 * earned here, the bosses already counted, the creatures defeated towards the next point, and whether the soul's memories
 * were already awakened here.
 */
public final class ReincarnationData implements INBTSerializable<CompoundTag> {

    int points;
    int kills;
    boolean awakened;
    final Set<String> bosses = new HashSet<>();
    boolean dirty = true;

    public int points() {
        return this.points;
    }

    public int kills() {
        return this.kills;
    }

    public boolean awakened() {
        return this.awakened;
    }

    public void setPoints(int points) {
        this.points = Math.max(0, points);
        this.dirty = true;
    }

    public void addPoints(int amount) {
        this.setPoints(this.points + amount);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("points", this.points);
        tag.putInt("kills", this.kills);
        tag.putBoolean("awakened", this.awakened);
        ListTag list = new ListTag();
        for (String boss : this.bosses) {
            list.add(StringTag.valueOf(boss));
        }
        tag.put("bosses", list);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.points = Math.max(0, tag.getInt("points"));
        this.kills = Math.max(0, tag.getInt("kills"));
        this.awakened = tag.getBoolean("awakened");
        this.bosses.clear();
        for (Tag boss : tag.getList("bosses", Tag.TAG_STRING)) {
            this.bosses.add(boss.getAsString());
        }
        this.dirty = true;
    }
}
