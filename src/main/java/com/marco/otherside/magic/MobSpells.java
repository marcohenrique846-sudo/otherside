package com.marco.otherside.magic;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The rare monsters that cast spells: about one in {@link #ONE_IN} hostile mobs (Minecraft's or this mod's, not the
 * bosses nor those that already cast, like the witch) is born knowing a weak spell, and casts it at what it fights every
 * few seconds: an arcane bolt, a frost ray or a jet of flame, much weaker than a player's. A faint swirl of the spell's
 * colour gives them away. They have a little Magic Practice ({@link #PRACTICE}). Which spell (if any) is kept in the
 * mob's persistent data, so it stays a caster after the world is saved.
 * <p>
 * Every common mob (any creature but the players, the bosses and those with a practice of their own in
 * {@link MagicPower#MOBS}) is also born with a random Magic Practice from 0 to {@link #MAX_COMMON_PRACTICE}, rolled
 * once and kept the same way: a little resistance to magic, and a little more strength to their own.
 */
public final class MobSpells {

    /** About one in this many monsters is a caster. */
    public static final int ONE_IN = 30;
    /** The casters' Magic Practice. */
    public static final int PRACTICE = 15;
    /** The spells a mob can know. */
    public static final Spell[] SPELLS = {Spell.ARCANE_BOLT, Spell.FROST, Spell.FLAME};
    /** Their damage (before practice): weak. */
    public static final float DAMAGE = 2.0F;
    public static final double RANGE = 14.0D;
    /** The spell known (its index in {@link #SPELLS} plus 1; 0: none), and whether the dice were rolled. */
    private static final String SPELL = "OtherSideMobSpell";
    private static final String ROLLED = "OtherSideMobSpellRolled";
    /** The most Magic Practice a common mob is born with (from 0). */
    public static final int MAX_COMMON_PRACTICE = 20;
    /** A common mob's own Magic Practice (its persistent data; absent: not rolled yet). */
    private static final String PRACTICE_KEY = "OtherSideMobPractice";

    private MobSpells() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MobSpells::onJoin);
    }

    /** Whether {@code entity} may be born a caster: a monster of Minecraft or this mod, not a boss, not one that casts already. */
    public static boolean canCast(Entity entity) {
        if (!(entity instanceof Monster)) {
            return false;
        }
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return (id.getNamespace().equals("minecraft") || id.getNamespace().equals(OtherSide.MODID)) && !Bestiary.isBoss(id)
                && MagicPower.practice(id) == 0;
    }

    public static boolean isCaster(Entity entity) {
        return spell(entity) != null;
    }

    /** The spell {@code entity} casts (null: none). */
    @Nullable
    public static Spell spell(Entity entity) {
        int i = entity instanceof Monster ? entity.getPersistentData().getInt(SPELL) : 0;
        return i > 0 && i <= SPELLS.length ? SPELLS[i - 1] : null;
    }

    /** Makes {@code mob} a caster of {@code spell} (one of {@link #SPELLS}), and gives it the goal to cast. */
    public static void makeCaster(Monster mob, Spell spell) {
        int i = java.util.Arrays.asList(SPELLS).indexOf(spell);
        boolean was = isCaster(mob);
        mob.getPersistentData().putInt(SPELL, Math.max(0, i) + 1);
        mob.getPersistentData().putBoolean(ROLLED, true);
        if (!was) {
            mob.goalSelector.addGoal(2, new CastGoal(mob));
        }
    }

    /** Whether {@code entity} is a common mob, born with a random Magic Practice: not a player, a boss, or one with its own. */
    public static boolean common(Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.Mob)) {
            return false;
        }
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return !Bestiary.isBoss(id) && MagicPower.practice(id) == 0;
    }

    /** {@code entity}'s own Magic Practice, rolled when it was born (0: none, or not a common mob). */
    public static int commonPractice(Entity entity) {
        return entity instanceof net.minecraft.world.entity.Mob ? entity.getPersistentData().getInt(PRACTICE_KEY) : 0;
    }

    /** Gives common mob {@code mob} its Magic Practice, from 0 to {@link #MAX_COMMON_PRACTICE}, unless it has one already. */
    public static void rollPractice(net.minecraft.world.entity.Mob mob) {
        if (common(mob) && !mob.getPersistentData().contains(PRACTICE_KEY)) {
            mob.getPersistentData().putInt(PRACTICE_KEY, mob.getRandom().nextInt(MAX_COMMON_PRACTICE + 1));
        }
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof net.minecraft.world.entity.Mob entity)) {
            return;
        }
        // no dice in the GameTests: their mobs must behave the same every run (a test makes its casters itself)
        boolean testing = entity.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
        if (!testing) {
            rollPractice(entity);
        }
        if (!(entity instanceof Monster mob) || !canCast(mob)) {
            return;
        }
        var data = mob.getPersistentData();
        if (!data.getBoolean(ROLLED) && !testing) {
            data.putBoolean(ROLLED, true);
            if (mob.getRandom().nextInt(ONE_IN) == 0) {
                data.putInt(SPELL, 1 + mob.getRandom().nextInt(SPELLS.length));
            }
        }
        if (isCaster(mob)) {
            mob.goalSelector.addGoal(2, new CastGoal(mob));
        }
    }

    /** Casts {@code mob}'s spell at {@code target}. Returns false if it knows none. */
    public static boolean cast(Monster mob, LivingEntity target) {
        Spell spell = spell(mob);
        if (spell == null || !(mob.level() instanceof ServerLevel world)) {
            return false;
        }
        Vec3 from = mob.getEyePosition().subtract(0.0D, 0.2D, 0.0D);
        Vec3 to = target.getBoundingBox().getCenter();
        ParticleOptions trail = switch (spell) {
            case FROST -> ParticleTypes.SNOWFLAKE;
            case FLAME -> ParticleTypes.FLAME;
            default -> dust(spell.color);
        };
        Vec3 dir = to.subtract(from);
        double length = dir.length();
        dir = dir.normalize();
        for (double d = 0.4D; d < length; d += 0.4D) {
            Vec3 p = from.add(dir.scale(d));
            world.sendParticles(trail, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        target.hurt(MagicPower.spell(mob), DAMAGE);
        switch (spell) {
            case FROST -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, true), mob);
                world.playSound(null, mob.blockPosition(), SoundEvents.POWDER_SNOW_PLACE, SoundSource.HOSTILE, 0.8F, 1.4F);
            }
            case FLAME -> {
                if (!MagicPower.immune(target)) {
                    target.igniteForSeconds(2.0F);
                }
                world.playSound(null, mob.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.6F, 1.4F);
            }
            default -> world.playSound(null, mob.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, 1.2F);
        }
        world.playSound(null, mob.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.4F, 1.6F);
        return true;
    }

    private static DustParticleOptions dust(int rgb) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F), 0.8F);
    }

    /**
     * The caster's goal: always running and blocking nothing (the mob still walks and fights as it would), it shows the
     * swirl and, every 3 to 5 seconds, casts at the target it can see within {@link #RANGE}.
     */
    private static final class CastGoal extends Goal {
        private final Monster mob;
        private int wait = 40;

        CastGoal(Monster mob) {
            this.mob = mob;
            this.setFlags(EnumSet.noneOf(Goal.Flag.class));
        }

        @Override
        public boolean canUse() {
            return this.mob.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(this.mob.level() instanceof ServerLevel world)) {
                return;
            }
            Spell spell = spell(this.mob);
            if (spell == null) {
                return;
            }
            if (this.mob.tickCount % 12 == 0) {
                world.sendParticles(dust(spell.color), this.mob.getX(), this.mob.getY() + this.mob.getBbHeight() * 0.6D, this.mob.getZ(), 2,
                        0.3D, 0.4D, 0.3D, 0.0D);
            }
            if (this.wait > 0) {
                this.wait--;
                return;
            }
            LivingEntity target = this.mob.getTarget();
            if (target == null || !target.isAlive() || this.mob.distanceToSqr(target) > RANGE * RANGE || !this.mob.hasLineOfSight(target)) {
                return;
            }
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            cast(this.mob, target);
            this.wait = 60 + this.mob.getRandom().nextInt(41);
        }
    }
}
