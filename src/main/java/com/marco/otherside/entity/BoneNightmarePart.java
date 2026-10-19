package com.marco.otherside.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;

import javax.annotation.Nullable;

/**
 * One skeletal hand of the {@link BoneNightmareEntity}: a hitbox that flies on its own, positioned by its parent every
 * tick. Hitting it does not hurt the boss (only the skull feels pain) but knocks the hand away and interrupts it.
 */
public class BoneNightmarePart extends PartEntity<BoneNightmareEntity> {

    public final int hand;
    private final EntityDimensions size;

    public BoneNightmarePart(BoneNightmareEntity parent, int hand) {
        super(parent);
        this.hand = hand;
        this.size = EntityDimensions.scalable(1.3F, 1.3F);
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && this.getParent().hurtHand(this, source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
