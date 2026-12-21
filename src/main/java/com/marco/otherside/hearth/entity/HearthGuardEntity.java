package com.marco.otherside.hearth.entity;

import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.VillagePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * 1.86.0: a guard of a Hearthlands village: helmet, boots and a blue and gold tabard, a sword (diamond once the
 * village is great) and a shield. They keep near the plaza by day; at night they patrol the whole village and go for
 * every monster inside it (and anyone who strikes them).
 */
public class HearthGuardEntity extends PathfinderMob {

    private long village;
    private BlockPos center = BlockPos.ZERO;

    public HearthGuardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0D).add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.ARMOR, 6.0D).add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D);
    }

    /** Makes them a guard of {@code v}, armed as its level allows. */
    public void settle(Village v) {
        this.village = v.id;
        this.center = v.center;
        int lvl = v.level();
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(lvl >= 4 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
        if (lvl >= 2) {
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
        restrictTo(center, 20);
    }

    public long villageId() {
        return village;
    }

    /** Test helper: a guard keeping {@code at}. */
    public void keep(BlockPos at, int radius) {
        this.center = at;
        this.village = Long.MIN_VALUE;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        restrictTo(at, radius);
    }

    private boolean inside(LivingEntity target) {
        return Math.abs(target.getX() - center.getX()) <= VillagePlan.WALL + 10 && Math.abs(target.getZ() - center.getZ()) <= VillagePlan.WALL + 10;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.9D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, HearthGuardEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> e instanceof Enemy && inside(e)));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel server && tickCount % 40 == 0) {
            if (village != Long.MIN_VALUE) {
                restrictTo(center, server.isNight() ? VillagePlan.WALL - 4 : 22);
            }
            if (getTarget() == null && getHealth() < getMaxHealth()) {
                heal(1.0F);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Village", village);
        tag.putLong("Center", center.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        village = tag.getLong("Village");
        center = BlockPos.of(tag.getLong("Center"));
        restrictTo(center, 22);
    }
}
