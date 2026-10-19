package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Sandstone boulder hurled by the Dune Guardian. Shatters on impact, damaging everything nearby. */
public class SandBoulderEntity extends ThrowableItemProjectile {

    public SandBoulderEntity(EntityType<? extends SandBoulderEntity> entityType, Level level) {
        super(entityType, level);
    }

    public SandBoulderEntity(Level level, LivingEntity shooter) {
        super(OtherSide.SAND_BOULDER.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.CHISELED_SANDSTONE;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                    this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        }
        if (this.tickCount > 200) {
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Entity owner = this.getOwner();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SANDSTONE.defaultBlockState()),
                this.getX(), this.getY(), this.getZ(), 60, 0.8D, 0.8D, 0.8D, 0.2D);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.STONE_BREAK, this.getSoundSource(), 2.0F, 0.6F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 0.8F, 1.2F);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(3.0D),
                e -> e.isAlive() && e != owner && !(e instanceof Husk h && h.getTags().contains(DuneGuardianEntity.MINION_TAG)))) {
            float damage = (float) (10.0D - victim.distanceTo(this) * 2.0D);
            if (damage > 0.0F) {
                victim.hurt(this.damageSources().thrown(this, owner), damage);
                Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.6D);
                victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.3D, push.z));
                victim.hurtMarked = true;
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
        }
        this.discard();
    }
}
