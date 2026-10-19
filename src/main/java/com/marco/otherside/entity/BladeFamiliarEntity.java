package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Ancient Sword as a companion: a small flying blade that hovers by its owner's shoulder like a loyal dog
 * and strikes whatever the owner hits: {@link #STRIKES_PER_HIT} strikes per hit of the owner, then it comes back.
 * It does not answer mobs that hurt the owner (or itself): it only follows the owner's lead.
 * Right-click: stay / follow. Sneak + right-click with an empty hand: put it back in the inventory.
 * <p>
 * Worn in the accessory panel's blade slot it also learns the <b>Ancestral Cyclone</b>: every
 * {@link #CYCLONE_COOLDOWN} ticks its next strike becomes a whirling slash that hits every enemy around it.
 */
public class BladeFamiliarEntity extends CompanionEntity {

    public static final int ATTACK_COOLDOWN = 18;
    public static final int ATTACK_ANIM_TICKS = 8;
    /** Strikes (a Cyclone counts as one) it deals to the mob its owner hit, before coming back. */
    public static final int STRIKES_PER_HIT = 5;
    /** It does not chase targets further than this from its owner. */
    private static final double MAX_CHASE_FROM_OWNER = 20.0D;
    private static final byte EVENT_STRIKE = 4;
    private static final byte EVENT_CYCLONE = 5;
    public static final int CYCLONE_COOLDOWN = 140;
    public static final int CYCLONE_ANIM_TICKS = 14;
    public static final double CYCLONE_RADIUS = 3.5D;
    private static final EntityDataAccessor<Boolean> FIGHTING = SynchedEntityData.defineId(BladeFamiliarEntity.class, EntityDataSerializers.BOOLEAN);

    private int attackCooldown;
    private int cycloneCooldown = 40;
    /** Owner's last hit / last hurt timestamps already handled (MIN_VALUE until first seen). */
    private int seenOwnerHit = Integer.MIN_VALUE;
    /** Strikes left at the current target. */
    private int strikesLeft;
    // Client-side swing animation timer
    private int attackAnim;
    private int cycloneAnim;

    public BladeFamiliarEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected ItemStack baseItem() {
        return new ItemStack(OtherSide.ANCIENT_SWORD.get());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FIGHTING, false);
    }

    /** Synced: the blade is chasing a target (drives the combat pose on the client). */
    public boolean isFighting() {
        return this.entityData.get(FIGHTING);
    }

    @Override
    protected void registerGoals() {
        // Movement is driven by customServerAiStep; its only targets are the ones its owner hits (followOwnersFight)
    }

    // ---------------------------------------------------------------------
    // Server AI: follow the owner, strike its targets
    // ---------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        if (this.cycloneCooldown > 0) {
            this.cycloneCooldown--;
        }
        super.customServerAiStep();
    }

    @Override
    protected void onResting(ServerLevel level) {
        this.entityData.set(FIGHTING, false);
    }

    @Override
    protected void tickFollowing(ServerLevel level, LivingEntity owner) {
        followOwnersFight(owner);
        LivingEntity target = this.getTarget();
        if (target != null && (this.strikesLeft <= 0 || !target.isAlive() || target.distanceToSqr(owner) > MAX_CHASE_FROM_OWNER * MAX_CHASE_FROM_OWNER
                || !this.wantsToAttack(target, owner))) {
            this.setTarget(null);
            target = null;
        }
        this.entityData.set(FIGHTING, target != null);
        if (target != null) {
            fight(level, target);
        } else {
            super.tickFollowing(level, owner);
        }
    }

    /** Goes after whatever the owner just hit, for {@link #STRIKES_PER_HIT} strikes (renewed by each new hit). */
    private void followOwnersFight(LivingEntity owner) {
        int hitTime = owner.getLastHurtMobTimestamp();
        if (this.seenOwnerHit == Integer.MIN_VALUE) {
            // First look at this owner (spawn or reload): ignore fights that happened before
            this.seenOwnerHit = hitTime;
            return;
        }
        if (hitTime != this.seenOwnerHit) {
            this.seenOwnerHit = hitTime;
            LivingEntity hit = owner.getLastHurtMob();
            if (hit != null && hit != this && hit.isAlive() && this.wantsToAttack(hit, owner)) {
                strikeAt(hit);
            }
        }
    }

    /** Goes after {@code target} for {@link #STRIKES_PER_HIT} strikes. */
    public void strikeAt(LivingEntity target) {
        this.setTarget(target);
        this.strikesLeft = STRIKES_PER_HIT;
    }

    /** Strikes left at the mob the owner last hit (0: not fighting). */
    public int getStrikesLeft() {
        return this.strikesLeft;
    }

    private void fight(ServerLevel level, LivingEntity target) {
        Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        double dist = aim.distanceTo(center);
        faceTowards(aim);
        if (this.attackCooldown > 0) {
            // Circle just out of reach between strikes
            Vec3 away = center.subtract(aim).multiply(1.0D, 0.0D, 1.0D);
            away = away.lengthSqr() > 1.0E-4D ? away.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            Vec3 spot = aim.add(away.yRot(0.6F).scale(2.2D)).subtract(0.0D, this.getBbHeight() * 0.5D, 0.0D);
            hoverAt(spot, 0.45D);
            return;
        }
        if (dist > 1.6D + target.getBbWidth() * 0.5D) {
            hoverAt(aim.subtract(0.0D, this.getBbHeight() * 0.5D, 0.0D), 0.8D);
            return;
        }
        if (this.isEquipped() && this.cycloneCooldown <= 0 && this.getOwner() != null) {
            cyclone(level, target, this.getOwner());
            return;
        }
        // Strike
        if (this.doHurtTarget(target)) {
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, aim.x, aim.y, aim.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.END_ROD, aim.x, aim.y, aim.z, 4, 0.2D, 0.3D, 0.2D, 0.02D);
        }
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.3F + this.random.nextFloat() * 0.2F);
        level.broadcastEntityEvent(this, EVENT_STRIKE);
        this.attackCooldown = ATTACK_COOLDOWN;
        this.strikesLeft--;
    }

    /** Ancestral Cyclone: a whirling slash around the blade that hits its target and every enemy nearby. */
    private void cyclone(ServerLevel level, LivingEntity target, LivingEntity owner) {
        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.3F;
        double r2 = CYCLONE_RADIUS * CYCLONE_RADIUS;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(CYCLONE_RADIUS),
                e -> e != this && e != owner && e.isAlive() && (e == target || e instanceof Enemy) && this.wantsToAttack(e, owner)
                        && e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).distanceToSqr(center) <= r2 + e.getBbWidth())) {
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
                victim.knockback(0.7D, this.getX() - victim.getX(), this.getZ() - victim.getZ());
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.2D);
            }
        }
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2.0D * i / 16.0D;
            double r = CYCLONE_RADIUS * 0.8D;
            level.sendParticles(i % 2 == 0 ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.END_ROD,
                    center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r, 1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
        this.playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.9F, 1.4F);
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
        level.broadcastEntityEvent(this, EVENT_CYCLONE);
        this.cycloneCooldown = CYCLONE_COOLDOWN;
        this.attackCooldown = ATTACK_COOLDOWN;
        this.strikesLeft--;
    }

    /** Ticks until the next Ancestral Cyclone (equipped only). */
    public int getCycloneCooldown() {
        return this.cycloneCooldown;
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target == owner || target instanceof ArmorStand) {
            return false;
        }
        if (target instanceof TamableAnimal pet && pet.isTame() && pet.getOwner() == owner) {
            return false;
        }
        if (target instanceof AbstractHorse horse && horse.isTamed()) {
            return false;
        }
        return !(target instanceof Player player && owner instanceof Player ownerPlayer && !ownerPlayer.canHarmPlayer(player));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && this.random.nextFloat() < 0.25F) {
            // Spectral cut, same as the boss reward used to have
            living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
        return hit;
    }

    @Override
    public boolean isPickable() {
        // While fighting it must not catch the owner's swings aimed at the mob behind it
        return !this.isFighting() && super.isPickable();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.CHAIN_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHAIN_BREAK;
    }

    // ---------------------------------------------------------------------
    // Client animation
    // ---------------------------------------------------------------------

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_STRIKE) {
            this.attackAnim = ATTACK_ANIM_TICKS;
        } else if (id == EVENT_CYCLONE) {
            this.cycloneAnim = CYCLONE_ANIM_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.attackAnim > 0) {
                this.attackAnim--;
            }
            if (this.cycloneAnim > 0) {
                this.cycloneAnim--;
            }
        }
    }

    /** Client: 1 at the start of a strike swing, falling to 0. */
    public float getStrikeProgress(float partialTick) {
        return this.attackAnim <= 0 ? 0.0F : Math.max(0.0F, (this.attackAnim - partialTick) / ATTACK_ANIM_TICKS);
    }

    /** Client: 0 when the Ancestral Cyclone starts, rising to 1 when it ends (0 when not spinning). */
    public float getCycloneProgress(float partialTick) {
        return this.cycloneAnim <= 0 ? 0.0F : Math.min(1.0F, 1.0F - (this.cycloneAnim - partialTick) / CYCLONE_ANIM_TICKS);
    }

    public boolean isSpinning() {
        return this.cycloneAnim > 0;
    }
}
