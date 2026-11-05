package com.marco.otherside.race;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.EnumSet;
import java.util.Set;

/** A player's race (attachment {@code otherside:race}, kept through death): the race, its Blood, the gifts unlocked. */
public final class RaceData implements INBTSerializable<CompoundTag> {

    Race race = Race.HUMAN;
    int blood;
    final Set<RaceSkill> learned = EnumSet.noneOf(RaceSkill.class);
    /** Ticks before the bat form can be taken again. */
    int batCooldown;
    boolean dirty = true;

    public Race race() {
        return this.race;
    }

    public int blood() {
        return this.blood;
    }

    public int batCooldown() {
        return this.batCooldown;
    }

    /** Whether the gift works now: its race is this one, and it is innate or unlocked. */
    public boolean has(RaceSkill skill) {
        return skill.race == this.race && (skill.innate || this.learned.contains(skill));
    }

    public boolean knows(RaceSkill skill) {
        return skill.innate ? skill.race == this.race : this.learned.contains(skill);
    }

    public void setRace(Race race) {
        if (race != this.race) {
            this.race = race;
            if (race == Race.HUMAN) {
                this.learned.clear();
                this.blood = 0;
            }
            this.dirty = true;
        }
    }

    public void setBlood(int blood) {
        this.blood = Math.max(0, blood);
        this.dirty = true;
    }

    public void addBlood(int amount) {
        this.setBlood(this.blood + amount);
    }

    /** Unlocks {@code skill} for free (the command). */
    public void grant(RaceSkill skill) {
        if (!skill.innate && this.learned.add(skill)) {
            this.dirty = true;
        }
    }

    /** Buys {@code skill} with Blood: false if it is of another race, known, or too dear. */
    public boolean learn(RaceSkill skill) {
        if (skill.race != this.race || skill.innate || this.learned.contains(skill) || this.blood < skill.cost) {
            return false;
        }
        this.blood -= skill.cost;
        this.learned.add(skill);
        this.dirty = true;
        return true;
    }

    public int learnedMask() {
        int mask = 0;
        for (RaceSkill skill : this.learned) {
            mask |= 1 << skill.ordinal();
        }
        return mask;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("race", this.race.key());
        tag.putInt("blood", this.blood);
        tag.putInt("learned", this.learnedMask());
        tag.putInt("bat_cooldown", this.batCooldown);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        Race named = Race.named(tag.getString("race"));
        this.race = named == null ? Race.HUMAN : named;
        this.blood = tag.getInt("blood");
        this.learned.clear();
        int mask = tag.getInt("learned");
        for (RaceSkill skill : RaceSkill.values()) {
            if ((mask & 1 << skill.ordinal()) != 0) {
                this.learned.add(skill);
            }
        }
        this.batCooldown = tag.getInt("bat_cooldown");
        this.dirty = true;
    }
}
