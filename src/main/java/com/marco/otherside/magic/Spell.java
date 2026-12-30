package com.marco.otherside.magic;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The spells of the Magic Book. Each is learned with Magic XP in the Adventure Book and trained up to
 * {@link #MAX_LEVEL}; casting it costs {@link #manaCost} mana and starts its cooldown. A spell can only be learned
 * once the Magic Practice reaches {@link #practice} (one new spell every 5 practice levels), and each further level
 * of it needs 5 practice levels more. The spells form a tree in the magic screen ({@link #parent()}, {@link #treeX},
 * {@link #treeY}): a spell can only be learned once the one it grows from is known. Each belongs to a
 * {@link SpellGroup}: basic or advanced, common or of the grimoire, or a utility one. The grimoire's spells (their own
 * branch, to the left) are only cast with a grimoire equipped and are stronger than the common ones of their rank;
 * {@link #MORPH} only with the Druid Gem Necklace worn. The utility spells (below the book) help rather than fight;
 * Building is the advanced one.
 */
public enum Spell {
    /** A bolt of arcane light at what the caster looks at. The first spell until 1.102.0, when {@link #LOCK} took its place. */
    ARCANE_BOLT("arcane_bolt", Items.AMETHYST_SHARD, 6, 12, 4, 1, 0x7FE8FF, 21, 3.4F, 0.0F, SpellGroup.BASIC),
    /** Absorption hearts for 10 seconds. */
    MANA_SHIELD("mana_shield", Items.SHIELD, 15, 60, 12, 5, 0x5FA8FF, 21, 3.4F, -1.3F, SpellGroup.BASIC),
    /** A short teleport forward, stopped by walls. */
    BLINK("blink", Items.ENDER_PEARL, 12, 40, 16, 10, 0xB07FFF, 21, 3.4F, 1.3F, SpellGroup.BASIC),
    /** Heals the caster. */
    HEAL("heal", Items.GLISTERING_MELON_SLICE, 18, 80, 20, 15, 0x7FFF9F, 1, 5.2F, -1.3F, SpellGroup.BASIC),
    /** Spirit roots grab every hostile mob around: damage and a strong slow. */
    SPIRIT_ROOTS("spirit_roots", Items.HANGING_ROOTS, 20, 100, 28, 20, 0x3FD8C8, 2, 5.2F, 1.3F, SpellGroup.ADVANCED),
    // The grimoire's basic spells: only cast with a grimoire equipped (the book's own branch, to the left), stronger
    // than the common basic ones
    /** A jet of arcane fire at what the caster looks at: damage and sets it alight. */
    FLAME("flame", Items.BLAZE_POWDER, 8, 30, 6, 0, 0xFF8A3F, -1, -1.8F, 0.0F, SpellGroup.GRIMOIRE_BASIC),
    /** A gust of wind in front of the caster: pushes every creature there away. */
    GUST("gust", Items.WIND_CHARGE, 9, 50, 8, 5, 0xD8F0FF, 5, -3.4F, -1.3F, SpellGroup.GRIMOIRE_BASIC),
    /** A frozen ray: damage, freezes and slows. */
    FROST("frost", Items.SNOWBALL, 9, 40, 8, 10, 0x8FD8FF, 5, -3.4F, 1.3F, SpellGroup.GRIMOIRE_BASIC),
    /**
     * Shapeshift: becomes a creature the caster has defeated, for some seconds (cast again to turn back). Needs the
     * Druid Gem Necklace worn (see {@link Morph}).
     */
    MORPH("morph", Items.RABBIT_FOOT, 24, 200, 40, 25, 0x5FE87A, 4, 7.0F, 1.3F, SpellGroup.ADVANCED),
    /**
     * Pentagram Cataclysm: a burning pentagram opens on the ground where the caster looks, charges for a moment and
     * bursts in a huge explosion that blows a crater in the ground. The strongest spell: Magic Practice 200 and 500 mana,
     * an advanced grimoire spell (it grows from Gust).
     */
    CATACLYSM("cataclysm", Items.NETHER_STAR, 500, 1200, 500, 200, 0xFF3050, 6, -5.2F, -1.3F, SpellGroup.GRIMOIRE_ADVANCED),
    // The utility spells (their own branch, below the book): they help rather than fight
    /**
     * Item Transfer: from one container to another. Cast at a container (a chest, a barrel...) to mark it, then at another:
     * everything that fits goes from the first into the second, flying across. The range grows with the level.
     */
    TRANSFER("transfer", Items.CHEST, 10, 40, 8, 5, 0xE8B85A, -1, 0.0F, 2.2F, SpellGroup.UTILITY),
    /**
     * Flight: slow flight, cast again to land. It spends mana every second spent flying (less at level 2, none at level 3)
     * and holds the mana back meanwhile (see {@link UtilitySpells}).
     */
    FLIGHT("flight", Items.FEATHER, 15, 20, 30, 30, 0xC8F0FF, 10, 1.8F, 2.2F, SpellGroup.UTILITY),
    /**
     * Celestial Judgment: held (the cast key kept down) for 3 seconds, yellow pentagrams open in the sky over where the
     * caster looks; then a yellow laser falls from them and blasts a crater 100 blocks across (see {@link Judgment}). The
     * grimoire's second advanced spell (it grows from the Cataclysm).
     */
    JUDGMENT("judgment", Items.BEACON, 800, 3600, 1000, 300, 0xFFE040, 9, -7.0F, -1.3F, SpellGroup.GRIMOIRE_ADVANCED),
    /**
     * Meteor: a burning rock falls from the sky onto where the caster looks and blows a crater, leaving a smouldering
     * meteorite in it; smaller ones fall around it at levels 2 and 3 (see {@link Meteor}). An advanced grimoire spell (it
     * grows from Frost).
     */
    METEOR("meteor", Items.MAGMA_BLOCK, 300, 1200, 400, 150, 0xFF7A2A, 7, -5.2F, 1.3F, SpellGroup.GRIMOIRE_ADVANCED),
    /**
     * Building: one spell (1.58.0), after the Effortless Building mod since 1.61.0: a shape picked on a wheel (hold the
     * cast key) and marked with taps of the cast key, built with the block in hand (or dug), with fills, replace options,
     * mirrors and an array, undone and redone (see {@link Building.Shape}, {@link BuildShapes}, {@link Building} and
     * {@link Shaping}). The advanced utility spell (it grows from Item Transfer).
     */
    BUILD("build", Items.BRICKS, 30, 40, 40, 15, 0x7FE0A0, 10, 0.0F, 3.8F, SpellGroup.UTILITY_ADVANCED),
    /**
     * Excavation (1.52.0): digs a cube into what the caster looks at, or a long tunnel (sneak and cast to switch); what it
     * digs goes into the inventory (see {@link Shaping}). A utility spell (it grows from Item Transfer).
     */
    EXCAVATE("excavate", Items.IRON_PICKAXE, 20, 40, 30, 15, 0xD8A860, 10, -1.8F, 2.2F, SpellGroup.UTILITY),
    /**
     * Swap (1.52.0): the surface of the blocks looked at turns into the block in hand, the old blocks into the inventory
     * (see {@link Shaping}). A utility spell (it grows from Excavation).
     */
    SWAP("swap", Items.BRUSH, 15, 30, 40, 25, 0x8FD0FF, 15, -1.8F, 3.8F, SpellGroup.UTILITY),
    /**
     * Flattening (1.52.0): levels the ground round the caster at their feet, clearing above and filling below (see
     * {@link Shaping}). The second advanced utility spell (it grows from Excavation).
     */
    FLATTEN("flatten", Items.IRON_SHOVEL, 60, 120, 140, 70, 0xB0D070, 15, -3.6F, 3.8F, SpellGroup.UTILITY_ADVANCED),
    /**
     * Arcane Tentacles (1.63.0): violet tentacles rise from the ground and hold the creature looked at (cast again to raise
     * and slam it), or, sneaking, one great tentacle lashes the spot (see {@link Tentacles}). An advanced spell (it grows
     * from Spirit Roots).
     */
    TENTACLE("tentacle", Items.GLOW_INK_SAC, 24, 80, 32, 30, 0xA05CFF, 4, 7.0F, 2.6F, SpellGroup.ADVANCED),
    /**
     * Magic Lasso (1.63.0): a loop of golden light thrown at a creature drags it to the caster and keeps it tied for a
     * while, following like on a lead (see {@link Lasso}). A utility spell (it grows from Item Transfer).
     */
    LASSO("lasso", Items.LEAD, 12, 30, 10, 10, 0xFFD36A, 10, 1.8F, 3.8F, SpellGroup.UTILITY),
    /** Arcane Barrier (1.83.0): a dome that takes every blow until it breaks, drinking mana while up (see {@link Barrier}). */
    BARRIER("barrier", Items.CONDUIT, 30, 300, 40, 25, 0x74A8FF, 1, 3.4F, -2.9F, SpellGroup.ADVANCED),
    /**
     * Arcane Lock (1.83.0): seals or unseals the Arcane Door looked at. Since 1.102.0 the first spell, known as soon as
     * the book is read: the common branch grows from it.
     */
    LOCK("lock", Items.TRIPWIRE_HOOK, 10, 20, 0, 0, 0xD58CFF, -1, 1.8F, 0.0F, SpellGroup.UTILITY),
    /**
     * Recruitment (1.102.0): the hostile creature looked at fights at the caster's side for a while (see {@link Recruits}).
     * A utility spell (it grows from the Magic Lasso).
     */
    RECRUIT("recruit", Items.WHITE_BANNER, 35, 400, 35, 20, 0xFF6FB0, 19, 3.6F, 3.8F, SpellGroup.UTILITY);

    public static final int MAX_LEVEL = 3;
    /** Every this many Magic Practice levels shorten all the cooldowns a little ({@link #COOLDOWN_STEP} more of a cut). */
    public static final int COOLDOWN_LEVELS = 50;
    public static final float COOLDOWN_STEP = 0.04F;
    private static final Spell[] VALUES = values();

    public final String id;
    public final Item icon;
    public final int manaCost;
    public final int cooldown;
    /** Magic XP to learn it (level 1). */
    public final int learnCost;
    /** Magic Practice level that unlocks it for learning. */
    public final int practice;
    public final int color;
    /** The spell it grows from in the tree (its ordinal; -1: from the book itself). */
    private final int parent;
    /** Where it sits in the magic screen's tree, in node steps from the book (x to the right, y down). */
    public final float treeX;
    public final float treeY;
    public final SpellGroup group;
    /** Only cast with a grimoire equipped (its group is the grimoire's). */
    public final boolean grimoire;

    Spell(String id, Item icon, int manaCost, int cooldown, int learnCost, int practice, int color, int parent, float treeX, float treeY,
          SpellGroup group) {
        this.id = id;
        this.icon = icon;
        this.manaCost = manaCost;
        this.cooldown = cooldown;
        this.learnCost = learnCost;
        this.practice = practice;
        this.color = color;
        this.parent = parent;
        this.treeX = treeX;
        this.treeY = treeY;
        this.group = group;
        this.grimoire = group.grimoire;
    }

    /**
     * Ticks it recharges for a caster of Magic Practice {@code practiceLevel}: each {@link #COOLDOWN_LEVELS} levels cut it
     * a little more (about 14% off at 200, half at 1250, about a ninth of it left at 10000); never under a tick.
     */
    public int cooldownAt(int practiceLevel) {
        return Math.max(1, Math.round(this.cooldown / cooldownDivisor(practiceLevel)));
    }

    /** How many times shorter the cooldowns are at {@code practiceLevel}. */
    public static float cooldownDivisor(int practiceLevel) {
        return 1.0F + COOLDOWN_STEP * (Math.max(0, practiceLevel) / COOLDOWN_LEVELS);
    }

    /** The spell that must be known before this one can be learned (null: none, it grows from the book). */
    @javax.annotation.Nullable
    public Spell parent() {
        return this.parent < 0 ? null : values()[this.parent];
    }

    /** Magic XP to go from {@code level} to the next level (learning it from 0). */
    public int costFrom(int level) {
        return level <= 0 ? this.learnCost : this.learnCost + 10 * level;
    }

    /** Magic Practice level needed to reach spell level {@code level} (1 = learning it). */
    public int practiceFor(int level) {
        return this.practice + 5 * Math.max(0, level - 1);
    }

    public String nameKey() {
        return "spell.otherside." + this.id;
    }

    public String descKey() {
        return "spell.otherside." + this.id + ".desc";
    }

    /** What the spell does at {@code level}, for the screen. */
    public String effectKey() {
        return "spell.otherside." + this.id + ".effect";
    }

    /** The number the effect line shows at {@code level} (damage, hearts, blocks, radius...). */
    public float power(int level) {
        int l = Math.max(1, Math.min(MAX_LEVEL, level));
        return switch (this) {
            case ARCANE_BOLT -> 2.0F + 2.0F * l;   // damage 4 / 6 / 8
            case MANA_SHIELD -> 4.0F * l;          // absorption 4 / 8 / 12
            case BLINK -> 3.0F + 3.0F * l;         // blocks 6 / 9 / 12
            case HEAL -> 2.0F + 2.0F * l;          // health 4 / 6 / 8
            case SPIRIT_ROOTS -> 2.5F + 1.5F * l;  // radius 4 / 5.5 / 7
            case FLAME -> 3.0F + 2.0F * l;         // damage 5 / 7 / 9 (and as many seconds on fire)
            case GUST -> 0.8F + 0.5F * l;          // push 1.3 / 1.8 / 2.3
            case FROST -> 3.0F + 2.0F * l;         // damage 5 / 7 / 9
            case MORPH -> 15.0F * (1 << l);        // seconds 30 / 60 / 120
            case CATACLYSM -> 9.0F + 3.0F * l;      // radius 12 / 15 / 18
            case TRANSFER -> 4.0F + 4.0F * l;      // range 8 / 12 / 16
            case FLIGHT -> 2.0F * (3 - l);         // mana a second 4 / 2 / 0
            case JUDGMENT -> 40.0F + 20.0F * l;    // damage 60 / 80 / 100 (the crater is always 100 blocks across)
            case METEOR -> 30.0F + 10.0F * l;      // damage 40 / 50 / 60 (and 0 / 2 / 4 smaller meteors around)
            case BUILD -> Building.maxBlocks(l);   // 1.61.0: the most blocks one cast may take (256 / 1024 / 2048)
            case EXCAVATE -> 2.0F + l;             // a cube of side 3 / 4 / 5 (a tunnel three times as long)
            case SWAP -> 1.0F + l;                 // radius 2 / 3 / 4
            case FLATTEN -> 1.0F + 2.0F * l;       // radius 3 / 5 / 7
            case TENTACLE -> 3.0F + 3.0F * l;      // slam damage 6 / 9 / 12 (the lash three quarters of it)
            case LASSO -> 6.0F + 6.0F * l;         // range 12 / 18 / 24
            case BARRIER -> 10.0F + 15.0F * l;     // damage it takes 25 / 40 / 55
            case LOCK -> l;                        // the seal's level
            case RECRUIT -> 15.0F + 15.0F * l;     // seconds 30 / 45 / 60
        };
    }

    /**
     * 1.58.0: Excavation, Swap and Flattening became modes of {@link #BUILD}. They stay in the enum so saved spell levels
     * keep their places, but are never learned, shown or cast (a saved level of theirs passes to Building when loaded).
     */
    public boolean merged() {
        return this == EXCAVATE || this == SWAP || this == FLATTEN;
    }

    /** Whether it is held (the cast key kept down while it charges) rather than cast at once. */
    public boolean held() {
        return this == JUDGMENT;
    }

    /** Whether a grimoire makes it stronger (not Flight: its number is what it spends; not the building helpers: theirs are sizes). */
    public boolean boosted() {
        return this != FLIGHT && this != LASSO && this != LOCK && this != RECRUIT && this != BUILD && this != EXCAVATE && this != SWAP && this != FLATTEN;
    }

    public static Spell byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : LOCK;
    }

    public static int count() {
        return VALUES.length;
    }
}
