package com.marco.otherside.flora;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

/**
 * 1.102.0: a drop of poison fallen from the shining berries of the Violet Lush Caves. It hangs for a moment, swelling, and falls; a player
 * under it is poisoned for {@link VioletCaves#DROP_POISON} ticks, anything else only wetted.
 */
public class PoisonDropEntity extends ThrowableProjectile {

    /** Ticks it swells on the berry before it lets go. */
    public static final int HANG = 16;
    public static final Vector3f COLOR = new Vector3f(0.36F, 1.0F, 0.78F);

    public PoisonDropEntity(EntityType<? extends PoisonDropEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected double getDefaultGravity() {
        return this.tickCount < HANG ? 0.0D : 0.045D;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && (this.tickCount > 300 || this.isInWater())) {
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof Player player && player.isAlive() && !player.isSpectator();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (hit.getEntity() instanceof Player player && !this.level().isClientSide) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, VioletCaves.DROP_POISON));
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(COLOR, 0.6F), hit.getLocation().x, hit.getLocation().y + 0.05D, hit.getLocation().z, 7, 0.12D, 0.02D, 0.12D, 0.0D);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, 0.7F, 1.5F);
            this.discard();
        }
    }
}
