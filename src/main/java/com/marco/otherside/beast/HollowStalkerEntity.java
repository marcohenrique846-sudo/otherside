package com.marco.otherside.beast;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 1.101.0: the monster of the Spirit Dimension's night (blockbench/hollow_stalker.bbmodel): claws, and a scream that darkens the eyes. */
public class HollowStalkerEntity extends HollowEntity {

    public static final Move CLAWS = new Move(0, 22, 9);
    public static final Move SCREAM = new Move(1, 44, 14);

    private int nextScream = 40;

    public HollowStalkerEntity(EntityType<? extends HollowStalkerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 18;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    @Override
    protected Move choose(LivingEntity target, double far, boolean seen) {
        if (seen && far > 3.5D && far < 12.0D && this.tickCount >= this.nextScream) {
            this.nextScream = this.tickCount + 340 + this.random.nextInt(160);
            return SCREAM;
        }
        return seen && this.isWithinMeleeAttackRange(target) ? CLAWS : null;
    }

    @Override
    protected int restAfter(Move move) {
        return move == SCREAM ? 4 : 12 + this.random.nextInt(10);
    }

    @Override
    protected boolean during(Move move, int time, LivingEntity target) {
        this.face(target, 12.0F);
        return true;
    }

    @Override
    protected void strike(Move move, int n, LivingEntity target) {
        if (move == CLAWS) {
            this.sweep(1.5D, 1.0F, 0.6D, 0.0D, false, target);
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.5F);
            return;
        }
        this.voice(OtherSide.HOLLOW_STALKER_SCREAM.get(), 2.4F, 1.0F);
        ServerLevel level = (ServerLevel) this.level();
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2.0D * i / 40.0D;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.6D, this.getZ(), 0, Math.cos(a), 0.02D, Math.sin(a), 0.55D);
        }
        for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(12.0D), p -> this.canAttack(p) && this.hasLineOfSight(p))) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0), this);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0), this);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return OtherSide.HOLLOW_STALKER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return OtherSide.HOLLOW_STALKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return OtherSide.HOLLOW_STALKER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SOUL_SAND_STEP, 0.6F, 0.6F);
    }
}
