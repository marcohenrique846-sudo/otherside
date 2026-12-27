package com.marco.otherside.nether;

import com.marco.otherside.OtherSide;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 1.95.0: the red dragon's ball of fire. A tame one's sets no block alight and passes its owner and the owner's other pets. */
public class DragonFireballEntity extends SmallFireball {

    public DragonFireballEntity(EntityType<? extends DragonFireballEntity> type, Level level) {
        super(type, level);
    }

    public DragonFireballEntity(Level level, LivingEntity owner, Vec3 from, Vec3 way) {
        super(OtherSide.DRAGON_FIREBALL.get(), level);
        this.setOwner(owner);
        this.moveTo(from.x, from.y, from.z, owner.getYRot(), owner.getXRot());
        this.reapplyPosition();
        this.setDeltaMovement(way.normalize().scale(0.55D));
        this.hasImpulse = true;
    }

    private TamableAnimal tame() {
        return this.getOwner() instanceof TamableAnimal pet && pet.isTame() ? pet : null;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        TamableAnimal pet = this.tame();
        if (pet != null && (target == pet.getOwner() || target instanceof TamableAnimal other && other.isTame() && pet.getOwnerUUID().equals(other.getOwnerUUID()))) {
            return false;
        }
        return super.canHitEntity(target);
    }

    /** For the tests. */
    public boolean canHit(Entity target) {
        return this.canHitEntity(target);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (this.tame() == null) {
            super.onHitBlock(hit);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 160 && !this.level().isClientSide) {
            this.discard();
        }
    }
}
