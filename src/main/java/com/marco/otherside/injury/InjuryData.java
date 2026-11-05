package com.marco.otherside.injury;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * A player's wounds (attachment {@code otherside:injuries}; gone on death): how badly each part of the body is hurt
 * (0 to {@link #MAX}), and for how long each part still shows a fresh bandage.
 */
public final class InjuryData implements INBTSerializable<CompoundTag> {

    public static final int MAX = 3;

    final int[] levels = new int[BodyPart.ALL.length];
    final int[] bandaged = new int[BodyPart.ALL.length];
    /** Ticks to the next drop of blood lost (bleeding) and to the next dizzy spell (a wounded head). */
    int bleedIn = Injuries.BLEED_EVERY;
    int dizzyIn = Injuries.DIZZY_EVERY;
    boolean dirty = true;

    public int level(BodyPart part) {
        return this.levels[part.ordinal()];
    }

    public boolean bandaged(BodyPart part) {
        return this.bandaged[part.ordinal()] > 0;
    }

    public boolean any() {
        for (int level : this.levels) {
            if (level > 0) {
                return true;
            }
        }
        return false;
    }

    /** The worst wound, 0 if none. */
    public int worst() {
        int worst = 0;
        for (int level : this.levels) {
            worst = Math.max(worst, level);
        }
        return worst;
    }

    public void set(BodyPart part, int level) {
        int clamped = Math.max(0, Math.min(MAX, level));
        if (this.levels[part.ordinal()] != clamped) {
            this.levels[part.ordinal()] = clamped;
            this.dirty = true;
        }
    }

    public void wound(BodyPart part, int amount) {
        this.set(part, this.level(part) + amount);
        if (this.bandaged[part.ordinal()] > 0) {
            this.bandaged[part.ordinal()] = 0; // the bandage is torn off
            this.dirty = true;
        }
    }

    /** Heals {@code part} with a bandage (shown on it for {@code ticks}). */
    public void bandage(BodyPart part, int ticks) {
        this.set(part, 0);
        this.bandaged[part.ordinal()] = ticks;
        this.dirty = true;
    }

    public void clear() {
        for (BodyPart part : BodyPart.ALL) {
            this.levels[part.ordinal()] = 0;
            this.bandaged[part.ordinal()] = 0;
        }
        this.dirty = true;
    }

    /** The levels packed two bits a part (for the network). */
    public int packedLevels() {
        int packed = 0;
        for (BodyPart part : BodyPart.ALL) {
            packed |= this.levels[part.ordinal()] << part.ordinal() * 2;
        }
        return packed;
    }

    public int bandageMask() {
        int mask = 0;
        for (BodyPart part : BodyPart.ALL) {
            if (this.bandaged[part.ordinal()] > 0) {
                mask |= 1 << part.ordinal();
            }
        }
        return mask;
    }

    public static int unpack(int packed, BodyPart part) {
        return packed >> part.ordinal() * 2 & 3;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("levels", this.levels.clone());
        tag.putIntArray("bandaged", this.bandaged.clone());
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        int[] levels = tag.getIntArray("levels");
        int[] bandaged = tag.getIntArray("bandaged");
        for (int i = 0; i < this.levels.length; i++) {
            this.levels[i] = i < levels.length ? Math.max(0, Math.min(MAX, levels[i])) : 0;
            this.bandaged[i] = i < bandaged.length ? Math.max(0, bandaged[i]) : 0;
        }
        this.dirty = true;
    }
}
