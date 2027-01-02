package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * How strong magic is, from Magic Practice: whoever deals magic damage deals more the more they have practised, and
 * whoever takes it takes less. Players have their Magic Practice level ({@link MagicData#practiceLevel()}); creatures a
 * fixed one ({@link #MOBS}: the bosses and the spell-casting mobs), the common mobs a random one from 0 to 20, rolled
 * when they are born ({@link MobSpells#rollPractice}).
 * <p>
 * Bosses ({@link Bestiary#BOSSES}) are different: they shrug most magic off until the one casting it has practised as
 * much as they have ({@link #bossResistance}), and they adapt a little to a player who has practised more: hit by
 * them, their own practice climbs {@link #ADAPT} of the way to the player's ({@link #adapt}), which makes their magic
 * hit harder and lets them resist a little more ({@link #adaptResistance}). The bosses of other mods take no damage from
 * spells at all ({@link #immune}). The rare mobs that cast spells ({@link MobSpells}) have a little practice too.
 */
public final class MagicPower {

    /** The spells' damage (the mod's spells only: not potions or other mods' magic). */
    public static final ResourceKey<DamageType> SPELL = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell"));
    /** What counts as magic damage here: magic, indirect magic (potions, evoker fangs, guardians' beams…) and the spells. */
    public static final TagKey<DamageType> MAGIC = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "magic"));
    /** Creatures the spells cannot hurt: by default every boss ({@code c:bosses}) not of this mod or Minecraft. */
    public static final TagKey<EntityType<?>> SPELL_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spell_immune"));

    /** Each this many Practice levels add 100% to the magic damage dealt. */
    public static final float DAMAGE_PER = 400.0F;
    /** Practice level at which half the magic damage taken is resisted (it nears all, never reaches it). */
    public static final float RESIST_HALF = 400.0F;
    /** The most of a boss's magic damage resisted (when the caster has no practice at all). */
    public static final float BOSS_RESIST = 0.75F;
    /** How far a boss's practice climbs toward that of a player hitting it who has practised more. */
    public static final float ADAPT = 0.1F;
    /** Practice a boss must have adapted (above its own) to resist half of the magic damage taken (it nears all, slowly). */
    public static final float ADAPT_HALF = 1600.0F;
    /** Where a boss keeps the practice it adapted to (its persistent data). */
    private static final String ADAPTED = "OtherSideAdaptedPractice";

    /** The creatures' Magic Practice (those not here: 0). */
    public static final Map<ResourceLocation, Integer> MOBS = Map.ofEntries(
            Map.entry(id(OtherSide.MODID, "dune_guardian"), 40),
            Map.entry(id(OtherSide.MODID, "agent_b75"), 80),
            Map.entry(id(OtherSide.MODID, "ancient_blade"), 120),
            Map.entry(id(OtherSide.MODID, "stone_sentinel"), 160),
            Map.entry(id(OtherSide.MODID, "bone_nightmare"), 200),
            Map.entry(id(OtherSide.MODID, "flesh_amalgam"), 220),
            Map.entry(id(OtherSide.MODID, "little_angel"), 240),
            Map.entry(id(OtherSide.MODID, "silhouette"), 280),
            Map.entry(id(OtherSide.MODID, "fairy"), 20),
            Map.entry(id(OtherSide.MODID, "void_knight"), 30),
            Map.entry(id("minecraft", "elder_guardian"), 60),
            Map.entry(id("minecraft", "warden"), 100),
            Map.entry(id("minecraft", "wither"), 120),
            Map.entry(id("minecraft", "ender_dragon"), 150),
            Map.entry(id("minecraft", "witch"), 20),
            Map.entry(id("minecraft", "evoker"), 40),
            Map.entry(id("minecraft", "illusioner"), 40));

    private MagicPower() {
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MagicPower::onIncomingDamage);
    }

    /** {@code caster}'s spells' damage source. */
    public static DamageSource spell(Entity caster) {
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SPELL), caster, caster);
    }

    /**
     * {@code entity}'s Magic Practice level: a player's own; a creature's from {@link #MOBS} (a boss's as far as it has
     * adapted, see {@link #adapt}; a spell-casting mob's {@link MobSpells#PRACTICE}).
     */
    public static int practice(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return Magic.of(player).practiceLevel();
        }
        if (entity == null) {
            return 0;
        }
        int base = Math.max(practice(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())), MobSpells.commonPractice(entity));
        if (MobSpells.isCaster(entity)) {
            base = Math.max(base, MobSpells.PRACTICE);
        }
        return Math.max(base, entity.getPersistentData().getInt(ADAPTED));
    }

    /** The practice of {@code entity}'s kind, before any adapting. */
    public static int basePractice(Entity entity) {
        return practice(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /**
     * Boss {@code boss} adapts to player {@code player}, who hits it: if they have practised more than it, its practice
     * climbs {@link #ADAPT} of the way from its own to theirs (it never goes back down while it lives).
     */
    public static void adapt(LivingEntity boss, Player player) {
        int base = basePractice(boss);
        int theirs = practice(player);
        if (base <= 0 || theirs <= base) {
            return;
        }
        int adapted = base + Math.round(ADAPT * (theirs - base));
        if (adapted > boss.getPersistentData().getInt(ADAPTED)) {
            boss.getPersistentData().putInt(ADAPTED, adapted);
        }
    }

    /** The part of magic damage a boss resists for having adapted {@code extra} practice above its own. */
    public static float adaptResistance(int extra) {
        return Math.max(0, extra) / (Math.max(0, extra) + ADAPT_HALF);
    }

    public static int practice(ResourceLocation type) {
        return MOBS.getOrDefault(type, 0);
    }

    /** How much more magic damage someone with {@code practice} deals (1: as is). */
    public static float damageFactor(int practice) {
        return 1.0F + Math.max(0, practice) / DAMAGE_PER;
    }

    /** The part of magic damage someone with {@code practice} resists (0 to almost 1). */
    public static float resistance(int practice) {
        return Math.max(0, practice) / (Math.max(0, practice) + RESIST_HALF);
    }

    /** The part of magic damage a boss of practice {@code boss} resists from a caster of practice {@code caster}. */
    public static float bossResistance(int caster, int boss) {
        if (boss <= 0) {
            return 0.0F;
        }
        return BOSS_RESIST * Math.max(0.0F, 1.0F - Math.max(0, caster) / (float) boss);
    }

    public static boolean isBoss(LivingEntity entity) {
        return Bestiary.isBoss(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /** Whether the spells cannot hurt {@code entity}: another mod's boss. */
    public static boolean immune(Entity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        String namespace = id.getNamespace();
        return !namespace.equals(OtherSide.MODID) && !namespace.equals("minecraft") && entity.getType().is(SPELL_IMMUNE);
    }

    /** What {@code amount} of magic damage from {@code attacker} (null: nobody) to {@code victim} comes to. */
    public static float scale(@Nullable Entity attacker, LivingEntity victim, float amount) {
        int caster = practice(attacker);
        float dealt = amount * damageFactor(caster);
        if (isBoss(victim)) {
            int practice = practice(victim);
            return dealt * (1.0F - bossResistance(caster, practice)) * (1.0F - adaptResistance(practice - basePractice(victim)));
        }
        return dealt * (1.0F - resistance(practice(victim)));
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        if (source.is(SPELL) && immune(victim)) {
            event.setCanceled(true);
            return;
        }
        if (source.getEntity() instanceof Player player && isBoss(victim)) {
            adapt(victim, player);
        }
        if (source.is(MAGIC)) {
            event.setAmount(scale(source.getEntity(), victim, event.getAmount()));
        }
    }
}
