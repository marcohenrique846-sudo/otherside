package com.marco.otherside.combat;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

import javax.annotation.Nullable;

/**
 * A player's combat mode: on or off, their Combat Points, the skills learned and the ones equipped (saved, kept through
 * death), and while they fight their stamina, their fury (the special's bar) and the blow under way (not saved).
 */
public class CombatData implements INBTSerializable<CompoundTag> {

    public static final float BASE_STAMINA = 10.0F;
    public static final float MAX_FURY = 100.0F;

    private boolean mode;
    private int points;
    private int learned = 1 << CombatSkill.ROLL.ordinal();
    private CombatSkill dodge = CombatSkill.ROLL;
    private final CombatSkill[] passives = new CombatSkill[CombatSkill.PASSIVE_SLOTS];

    float stamina = BASE_STAMINA;
    float fury;
    /** Ticks since stamina was last spent (it comes back after a moment). */
    int rested = 100;
    /** Ticks left of the dodge's invulnerability. */
    int dodging;
    final MoveState state = new MoveState();
    /** Something the client shows changed (sent within a few ticks). */
    boolean dirty = true;

    public boolean mode() {
        return this.mode;
    }

    public void setMode(boolean on) {
        if (this.mode != on) {
            this.mode = on;
            this.dirty = true;
        }
    }

    public int points() {
        return this.points;
    }

    public void addPoints(int n) {
        this.points = Math.max(0, this.points + n);
        this.dirty = true;
    }

    public boolean knows(CombatSkill skill) {
        return (this.learned & 1 << skill.ordinal()) != 0;
    }

    public int learnedMask() {
        return this.learned;
    }

    /** Buys {@code skill} with Combat Points (false: known already, or not enough). A passive learned goes into a free slot. */
    public boolean learn(CombatSkill skill) {
        if (this.knows(skill) || this.points < skill.cost) {
            return false;
        }
        this.points -= skill.cost;
        this.learned |= 1 << skill.ordinal();
        if (skill.slot == CombatSkill.Slot.PASSIVE) {
            for (int i = 0; i < this.passives.length; i++) {
                if (this.passives[i] == null) {
                    this.passives[i] = skill;
                    break;
                }
            }
        }
        this.dirty = true;
        return true;
    }

    /** Sets the Combat Points ({@code /ots combat points set}). */
    public void setPoints(int n) {
        this.points = Math.max(0, n);
        this.dirty = true;
    }

    /** Teaches {@code skill} for free ({@code /ots combat learn}); false if it was known already. */
    public boolean grant(CombatSkill skill) {
        if (this.knows(skill)) {
            return false;
        }
        this.points += skill.cost;
        return this.learn(skill);
    }

    /** Forgets every skill but the roll ({@code /ots combat forget}), the points spent on them given back. */
    public void forget() {
        for (CombatSkill skill : CombatSkill.values()) {
            if (skill != CombatSkill.ROLL && this.knows(skill)) {
                this.points += skill.cost;
            }
        }
        this.learned = 1 << CombatSkill.ROLL.ordinal();
        this.dodge = CombatSkill.ROLL;
        java.util.Arrays.fill(this.passives, null);
        this.dirty = true;
    }

    /** The stamina and the fury filled up ({@code /ots combat fill}). */
    public void fill() {
        this.stamina = this.maxStamina();
        this.fury = MAX_FURY;
        this.dirty = true;
    }

    public CombatSkill dodge() {
        return this.dodge;
    }

    @Nullable
    public CombatSkill passive(int slot) {
        return slot >= 0 && slot < this.passives.length ? this.passives[slot] : null;
    }

    public boolean has(CombatSkill skill) {
        return switch (skill.slot) {
            case DODGE -> this.dodge == skill;
            case MOVE -> this.knows(skill);
            case PASSIVE -> java.util.Arrays.asList(this.passives).contains(skill);
        };
    }

    /**
     * Equips a known skill: a dodge replaces the dodge; a passive goes into {@code slot} (taken out of the other slot if
     * it was there), or comes off if it already is in it. False if it is not known or not something to equip.
     */
    public boolean equip(CombatSkill skill, int slot) {
        if (!this.knows(skill)) {
            return false;
        }
        switch (skill.slot) {
            case DODGE -> this.dodge = skill;
            case PASSIVE -> {
                if (slot < 0 || slot >= this.passives.length) {
                    return false;
                }
                if (this.passives[slot] == skill) {
                    this.passives[slot] = null;
                } else {
                    for (int i = 0; i < this.passives.length; i++) {
                        if (this.passives[i] == skill) {
                            this.passives[i] = null;
                        }
                    }
                    this.passives[slot] = skill;
                }
            }
            default -> {
                return false;
            }
        }
        this.dirty = true;
        return true;
    }

    public float maxStamina() {
        return this.has(CombatSkill.ENDURANCE) ? BASE_STAMINA * 1.5F : BASE_STAMINA;
    }

    public float stamina() {
        return this.stamina;
    }

    public float fury() {
        return this.fury;
    }

    public MoveState state() {
        return this.state;
    }

    public boolean dodging() {
        return this.dodging > 0;
    }

    /** Spends stamina (false, and nothing spent, if there is not enough: a little debt is allowed for the last blow). */
    boolean spend(float amount) {
        if (this.stamina <= 0.0F) {
            return false;
        }
        this.stamina -= amount;
        this.rested = 0;
        this.dirty = true;
        return true;
    }

    void addFury(float amount) {
        this.fury = Math.min(MAX_FURY, this.fury + amount);
        this.dirty = true;
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("mode", this.mode);
        tag.putInt("points", this.points);
        tag.putInt("learned", this.learned);
        tag.putString("dodge", this.dodge.name());
        for (int i = 0; i < this.passives.length; i++) {
            tag.putString("passive" + i, this.passives[i] != null ? this.passives[i].name() : "");
        }
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.mode = tag.getBoolean("mode");
        this.points = tag.getInt("points");
        this.learned = tag.getInt("learned") | 1 << CombatSkill.ROLL.ordinal();
        this.dodge = parse(tag.getString("dodge"));
        if (this.dodge == null || this.dodge.slot != CombatSkill.Slot.DODGE || !this.knows(this.dodge)) {
            this.dodge = CombatSkill.ROLL;
        }
        for (int i = 0; i < this.passives.length; i++) {
            CombatSkill skill = parse(tag.getString("passive" + i));
            this.passives[i] = skill != null && skill.slot == CombatSkill.Slot.PASSIVE && this.knows(skill) ? skill : null;
        }
        this.dirty = true;
    }

    @Nullable
    private static CombatSkill parse(String name) {
        try {
            return name.isEmpty() ? null : CombatSkill.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
