package com.marco.otherside.combat;

import com.marco.otherside.magic.Bestiary;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * How the armed monsters and the bosses read a fight (1.41.0): when a player winds up a blow at them (in the combat mode)
 * or swings at them (outside it), they may sidestep or leap back out of it, untouchable for a moment, and an armed one
 * strikes back right after. A monster dodges at most every {@link #DODGE_COOLDOWN} ticks, and more often when hurt.
 * The rest of their tactics (surrounding, circling, punishing openings, backing off) is in {@link FighterGoal}.
 */
public final class Tactics {

    /** Persistent data: the game time until which a dodging monster cannot be hit, and when it may dodge again. */
    public static final String DODGE_TAG = "otherside_dodge_until";
    public static final String DODGE_READY_TAG = "otherside_dodge_ready";
    public static final int DODGE_TICKS = 7;
    public static final int DODGE_COOLDOWN = 50;
    /** Chances to dodge: an armed monster, a boss (more when hurt below 40%). */
    public static final float FIGHTER_CHANCE = 0.3F;
    public static final float BOSS_CHANCE = 0.18F;

    private Tactics() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Tactics::onAttack);
        NeoForge.EVENT_BUS.addListener(Tactics::onIncomingDamage);
    }

    /** Whether {@code entity} is in the middle of a dodge (no blow reaches it). */
    public static boolean dodging(LivingEntity entity) {
        return entity.getPersistentData().getLong(DODGE_TAG) > entity.level().getGameTime();
    }

    /** {@code player} started {@code move} (combat mode): the armed monsters and bosses in its way may get out of it. */
    static void threat(Player player, Move move) {
        if (move.dodge() || move.hits.length == 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        double reach = move.reach + 1.0D;
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(reach), m -> m.isAlive() && m.getTarget() == player)) {
            Vec3 to = mob.position().subtract(player.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            if (flat.length() > reach) {
                continue;
            }
            if (move.arc < 360.0F && flat.lengthSqr() > 1.0E-4D
                    && Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(forward), -1.0D, 1.0D))) > move.arc * 0.5F + 20.0F) {
                continue; // not in the blow's way
            }
            tryDodge(mob, player, move);
        }
    }

    /** A vanilla swing at a monster (a player outside the combat mode): it may slip it, the swing then missing. */
    private static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !(event.getTarget() instanceof Mob mob) || Combat.inMode(player)) {
            return;
        }
        if (mob.getTarget() == player && tryDodge(mob, player, null)) {
            event.setCanceled(true);
        }
    }

    /** No blow reaches a monster mid-dodge. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        if (!(hurt instanceof Player) && !hurt.level().isClientSide && event.getSource().getEntity() != null && dodging(hurt)) {
            event.setCanceled(true);
        }
    }

    /** Whether {@code mob} can dodge at all: armed (fighting in combos) or a boss, on its feet, with its AI on. */
    public static boolean canDodge(Mob mob) {
        return (Combat.moveOf(mob) != null || Bestiary.isBoss(Bestiary.id(mob.getType())))
                && mob.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0D && !mob.isPassenger() && !mob.isNoAi();
    }

    /** {@code mob} tries to get out of {@code attacker}'s blow ({@code move}; null: a vanilla swing). */
    static boolean tryDodge(Mob mob, LivingEntity attacker, @javax.annotation.Nullable Move move) {
        if (!canDodge(mob) || !mob.onGround()) {
            return false;
        }
        long now = mob.level().getGameTime();
        if (mob.getPersistentData().getLong(DODGE_READY_TAG) > now) {
            return false;
        }
        MoveState own = Combat.moveOf(mob);
        if (own != null && own.busy() && own.move != null && own.time >= own.move.firstHit()) {
            return false; // committed to its own blow
        }
        boolean boss = own == null;
        float chance = boss ? BOSS_CHANCE : FIGHTER_CHANCE;
        if (mob.getHealth() < mob.getMaxHealth() * 0.4F) {
            chance += 0.15F;
        }
        if (mob.getRandom().nextFloat() >= chance) {
            return false;
        }
        dodge(mob, attacker, move);
        return true;
    }

    /**
     * {@code mob} dodges {@code attacker}: sideways out of a thrust (or at random), back out of a cut or a smash;
     * untouchable for {@link #DODGE_TICKS}; an armed one then strikes back (see {@link FighterGoal#countered}).
     */
    public static void dodge(Mob mob, LivingEntity attacker, @javax.annotation.Nullable Move move) {
        long now = mob.level().getGameTime();
        mob.getPersistentData().putLong(DODGE_TAG, now + DODGE_TICKS);
        mob.getPersistentData().putLong(DODGE_READY_TAG, now + DODGE_COOLDOWN);
        Vec3 away = mob.position().subtract(attacker.position());
        away = new Vec3(away.x, 0.0D, away.z);
        away = away.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, mob.getYRot()).reverse() : away.normalize();
        boolean sideways = move != null && move.anim == Move.Anim.THRUST || mob.getRandom().nextBoolean();
        Vec3 dir = sideways ? new Vec3(-away.z, 0.0D, away.x).scale(mob.getRandom().nextBoolean() ? 1.0D : -1.0D).add(away.scale(0.3D)).normalize() : away;
        double strength = Bestiary.isBoss(Bestiary.id(mob.getType())) ? 0.7D : 0.55D;
        mob.setDeltaMovement(dir.x * strength, 0.22D, dir.z * strength);
        mob.hurtMarked = true;
        MoveState own = Combat.moveOf(mob);
        if (own != null) {
            float angle = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            own.stop();
            Combat.startMove(mob, own, Move.STEP, 1.0F, angle);
        }
        for (var wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof FighterGoal fighter) {
                fighter.countered = true;
            }
        }
        if (mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 0.1D, mob.getZ(), 8, 0.3D, 0.05D, 0.3D, 0.02D);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, mob.getX(), mob.getY(0.6D), mob.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, mob, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE, 0.9F, 0.6F);
        }
    }
}
