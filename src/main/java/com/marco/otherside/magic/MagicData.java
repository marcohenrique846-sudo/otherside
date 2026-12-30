package com.marco.otherside.magic;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

/**
 * A player's magic (attachment, kept on death): whether the Magic Book was read, the mana bar, the Magic XP and the
 * level of every spell.
 * <ul>
 *   <li><b>Mana</b> refills by itself and spells spend it. Its maximum grows with use: every
 *       {@link #MANA_PER_GROWTH} mana spent adds 1, from {@link #START_MAX_MANA} up to {@link #MAX_MAX_MANA}; the
 *       Magic Practice makes it refill faster ({@link #regenBoost}).</li>
 *   <li><b>Magic XP</b> is earned by casting (more when the spell hits a hostile mob) and spent in the magic screen
 *       to learn and train spells.</li>
 *   <li><b>Magic Practice</b> is bought with Magic XP in the magic screen ({@link #PRACTICE_COST} XP a point), up to
 *       level {@link #MAX_PRACTICE_LEVEL}; its levels open the spells for learning ({@link Spell#practice}) and for
 *       training ({@link Spell#practiceFor}), and every 50 of them shorten all the cooldowns a little
 *       ({@link Spell#cooldownAt}).</li>
 * </ul>
 */
public class MagicData implements INBTSerializable<CompoundTag> {

    public static final int START_MAX_MANA = 20;
    public static final int MAX_MAX_MANA = 3000;
    public static final float MANA_PER_GROWTH = 10.0F;
    /** Magic XP for one point of Magic Practice (a level takes 3 points at first, more later). */
    public static final int PRACTICE_COST = 10;
    /** The highest Magic Practice level. */
    public static final int MAX_PRACTICE_LEVEL = 10000;
    /** Magic Practice points at the highest level (no more can be bought). */
    public static final int MAX_PRACTICE_POINTS = pointsFor(MAX_PRACTICE_LEVEL);

    /** The spell the book itself teaches. */
    public static final Spell FIRST = Spell.LOCK;

    private boolean unlocked;
    private float mana;
    private int maxMana = START_MAX_MANA;
    /** Mana spent toward the next point of maximum mana. */
    private float growth;
    private int xp;
    /** Magic Practice points (bought with Magic XP). */
    private int practice;
    private final int[] levels = new int[Spell.count()];
    private int selected;
    /** Game time each spell is ready again (not saved: cooldowns are short). */
    private final long[] readyAt = new long[Spell.count()];
    /** No cooldowns at all (the {@code /magic cooldown off} command). */
    private boolean noCooldown;
    /** Flying by the Flight spell (not saved: the flight ends with the session, see {@link UtilitySpells}). */
    private boolean spellFlight;

    public boolean isUnlocked() {
        return this.unlocked;
    }

    /** Reads the book: magic unlocked, the first spell known and chosen, the mana bar full. */
    public void unlock() {
        this.unlocked = true;
        knowFirst();
        this.selected = FIRST.ordinal();
        this.mana = this.maxMana;
    }

    /** 1.102.0: the first spell, the Arcane Lock, belongs to all who have read the book (also those who read it before). */
    private void knowFirst() {
        this.levels[FIRST.ordinal()] = Math.max(1, this.levels[FIRST.ordinal()]);
    }

    public float getMana() {
        return this.mana;
    }

    public void setMana(float mana) {
        this.mana = Mth.clamp(mana, 0.0F, this.maxMana);
    }

    public int getMaxMana() {
        return this.maxMana;
    }

    public float getGrowth() {
        return this.growth;
    }

    /**
     * Mana refilled per tick: faster as the mana bar grows (about 1 a second at the start, 2.4 at 100, 7.8 at 1000, 20
     * at 3000, so a full bar takes two and a half minutes), and faster again with Magic Practice ({@link #regenBoost}).
     */
    public float regenPerTick() {
        return (0.04F + Math.min(this.maxMana, 100) * 0.0008F + Math.max(0, this.maxMana - 100) * 0.0003F) * regenBoost(practiceLevel());
    }

    /**
     * How many times faster the mana refills at Magic Practice {@code practiceLevel}: 1 with none, about 1.4 at 100,
     * 2.3 at 1000 and 5 at 10000.
     */
    public static float regenBoost(int practiceLevel) {
        return 1.0F + Mth.sqrt(Math.max(0, practiceLevel)) / 25.0F;
    }

    /** Spends {@code amount} mana; spending trains the mana bar. */
    public void spend(float amount) {
        this.mana = Math.max(0.0F, this.mana - amount);
        if (this.maxMana < MAX_MAX_MANA) {
            this.growth += amount;
            while (this.growth >= MANA_PER_GROWTH && this.maxMana < MAX_MAX_MANA) {
                this.growth -= MANA_PER_GROWTH;
                this.maxMana++;
            }
            if (this.maxMana >= MAX_MAX_MANA) {
                this.growth = 0.0F;
            }
        }
    }

    public int getXp() {
        return this.xp;
    }

    public void addXp(int amount) {
        this.xp = Math.max(0, this.xp + amount);
    }

    public int getPractice() {
        return this.practice;
    }

    public void addPractice(int points) {
        this.practice = Mth.clamp(this.practice + points, 0, MAX_PRACTICE_POINTS);
    }

    /** Buys up to {@code points} points of Magic Practice with Magic XP (never past the top level); returns how many were bought. */
    public int buyPractice(int points) {
        int bought = Math.max(0, Math.min(Math.min(points, this.xp / PRACTICE_COST), MAX_PRACTICE_POINTS - this.practice));
        this.xp -= bought * PRACTICE_COST;
        this.practice += bought;
        return bought;
    }

    /** Sets the Magic XP (a command). */
    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
    }

    /** Sets the mana; above the maximum, the maximum goes up with it (to {@link #MAX_MAX_MANA}). A command. */
    public void setManaRaising(int mana) {
        int value = Mth.clamp(mana, 0, MAX_MAX_MANA);
        if (value > this.maxMana) {
            this.maxMana = value;
            this.growth = 0.0F;
        }
        this.mana = value;
    }

    public int practiceLevel() {
        return practiceLevel(this.practice);
    }

    /** Points from practice level {@code level} to the next: 3, 3, 4, 4, 5, ... (level 10 at 50 points, 40 at 500). */
    public static int pointsToNext(int level) {
        return 3 + level / 2;
    }

    /** The practice level {@code points} make (at most {@link #MAX_PRACTICE_LEVEL}). */
    public static int practiceLevel(int points) {
        int low = 0;
        int high = MAX_PRACTICE_LEVEL;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (pointsFor(mid) <= points) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    /** Magic Practice points at the start of practice level {@code level}: 3 a level plus the half-levels already climbed. */
    public static int pointsFor(int level) {
        int l = Math.max(0, level);
        return 3 * l + (l / 2) * ((l - 1) / 2);
    }

    /** Sets the Magic Practice to the start of practice level {@code level} (the command; at most the top level). */
    public void setPracticeLevel(int level) {
        this.practice = pointsFor(Mth.clamp(level, 0, MAX_PRACTICE_LEVEL));
    }

    /** Points already made toward the next practice level (0 at the top level). */
    public static int practiceProgress(int points) {
        int level = practiceLevel(points);
        return level >= MAX_PRACTICE_LEVEL ? 0 : points - pointsFor(level);
    }

    /** Whether the Magic Practice is high enough to take {@code spell} to its next level. */
    public boolean practiced(Spell spell) {
        return practiceLevel() >= spell.practiceFor(level(spell) + 1);
    }

    public int level(Spell spell) {
        return this.levels[spell.ordinal()];
    }

    public void setLevel(Spell spell, int level) {
        this.levels[spell.ordinal()] = Mth.clamp(level, 0, Spell.MAX_LEVEL);
    }

    /** Learns the spell, or trains it one level up, paying Magic XP. Returns false if it cannot. */
    /** Whether the spell it grows from (in the tree) is known. */
    public boolean rooted(Spell spell) {
        Spell parent = spell.parent();
        return parent == null || level(parent) > 0;
    }

    public boolean train(Spell spell) {
        int level = level(spell);
        int cost = spell.costFrom(level);
        if (!this.unlocked || spell.merged() || level >= Spell.MAX_LEVEL || this.xp < cost || !practiced(spell) || !rooted(spell)) {
            return false;
        }
        this.xp -= cost;
        setLevel(spell, level + 1);
        return true;
    }

    public Spell getSelected() {
        return Spell.byIndex(this.selected);
    }

    public boolean select(Spell spell) {
        if (level(spell) <= 0 || spell.merged()) {
            return false;
        }
        this.selected = spell.ordinal();
        return true;
    }

    public long readyAt(Spell spell) {
        return this.readyAt[spell.ordinal()];
    }

    public void setReadyAt(Spell spell, long gameTime) {
        this.readyAt[spell.ordinal()] = gameTime;
    }

    public boolean noCooldown() {
        return this.noCooldown;
    }

    /** Turns the cooldowns off (or back on); off, the spells recharging now are ready at once. */
    public void setNoCooldown(boolean off) {
        this.noCooldown = off;
        if (off) {
            java.util.Arrays.fill(this.readyAt, 0L);
        }
    }

    public boolean spellFlight() {
        return this.spellFlight;
    }

    public void setSpellFlight(boolean on) {
        this.spellFlight = on;
    }

    /** Ticks {@code spell} recharges after a cast: shorter with Magic Practice, none with the cooldowns off. */
    public int cooldown(Spell spell) {
        return this.noCooldown ? 0 : spell.cooldownAt(practiceLevel());
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Unlocked", this.unlocked);
        tag.putFloat("Mana", this.mana);
        tag.putInt("MaxMana", this.maxMana);
        tag.putFloat("Growth", this.growth);
        tag.putInt("Xp", this.xp);
        tag.putInt("Practice", this.practice);
        tag.putIntArray("Levels", this.levels.clone());
        tag.putInt("Selected", this.selected);
        tag.putBoolean("NoCooldown", this.noCooldown);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.unlocked = tag.getBoolean("Unlocked");
        this.maxMana = Mth.clamp(tag.contains("MaxMana") ? tag.getInt("MaxMana") : START_MAX_MANA, START_MAX_MANA, MAX_MAX_MANA);
        this.mana = Mth.clamp(tag.getFloat("Mana"), 0.0F, this.maxMana);
        this.growth = Math.max(0.0F, tag.getFloat("Growth"));
        this.xp = Math.max(0, tag.getInt("Xp"));
        this.practice = Mth.clamp(tag.getInt("Practice"), 0, MAX_PRACTICE_POINTS);
        int[] saved = tag.getIntArray("Levels");
        for (int i = 0; i < this.levels.length; i++) {
            this.levels[i] = i < saved.length ? Mth.clamp(saved[i], 0, Spell.MAX_LEVEL) : 0;
        }
        this.selected = Mth.clamp(tag.getInt("Selected"), 0, Spell.count() - 1);
        this.noCooldown = tag.getBoolean("NoCooldown");
        if (this.unlocked) {
            knowFirst();
        }
        foldMerged();
    }

    /** 1.58.0: what was learned of Excavation, Swap or Flattening passes to Building, which now holds them as modes. */
    void foldMerged() {
        for (Spell spell : Spell.values()) {
            if (spell.merged() && this.levels[spell.ordinal()] > 0) {
                int build = Spell.BUILD.ordinal();
                this.levels[build] = Math.max(this.levels[build], this.levels[spell.ordinal()]);
                this.levels[spell.ordinal()] = 0;
            }
        }
        if (Spell.byIndex(this.selected).merged()) {
            this.selected = Spell.BUILD.ordinal();
        }
    }
}
