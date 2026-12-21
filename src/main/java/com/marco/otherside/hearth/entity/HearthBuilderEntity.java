package com.marco.otherside.hearth.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 1.87.0: a village's builder, hammer in hand. Whenever the village has work (a building to put up or raise to its
 * next tier, the roads, the wall) they walk to it and hammer away, and the work goes up while they do ({@link
 * Village#hammered}); without them it only creeps on.
 */
public class HearthBuilderEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> HAMMERING = SynchedEntityData.defineId(HearthBuilderEntity.class, EntityDataSerializers.BOOLEAN);
    /** One stroke of the hammer: raised slowly, brought down fast (see the model). */
    public static final int STROKE = 14;
    /** The tick of a stroke on which the hammer lands. */
    public static final int STRIKE = 10;

    private long village = Long.MIN_VALUE;
    private BlockPos center = BlockPos.ZERO;

    public HearthBuilderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 96.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HAMMERING, false);
    }

    public boolean hammering() {
        return entityData.get(HAMMERING);
    }

    public void setHammering(boolean on) {
        entityData.set(HAMMERING, on);
    }

    public void settle(Village v) {
        this.village = v.id;
        this.center = v.center;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(OtherSide.BUILDER_HAMMER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        restrictTo(center, VillagePlan.WALL);
    }

    public long villageId() {
        return village;
    }

    @Nullable
    private Village myVillage() {
        return level() instanceof ServerLevel server ? Villages.get(server).byId(village) : null;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 0.6D, 0.7D));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        this.goalSelector.addGoal(2, new HammerGoal());
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.55D));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.45D));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 0) {
            Village v = myVillage();
            if (v != null) {
                v.builderSeen = level().getGameTime();
            }
        }
        if (level().isClientSide && hammering() && tickCount % STROKE == STRIKE) {
            // the swing lands: the arm comes down (the model) and a little dust jumps
            Vec3 at = position().add(getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.9D)).add(0.0D, 0.6D, 0.0D);
            level().addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, 0.0D, 0.08D, 0.0D);
        }
    }

    /** Off to the work and at it: walks there, then strikes until the job is done. */
    private final class HammerGoal extends Goal {
        private BlockPos site;
        private int stuck;

        HammerGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Village v = myVillage();
            if (v == null || !v.ready || !v.busy() || level().isNight()) { // the builder rests at night
                return false;
            }
            site = v.builderSite((ServerLevel) level());
            return site != null;
        }

        @Override
        public boolean canContinueToUse() {
            Village v = myVillage();
            return v != null && v.busy() && site != null;
        }

        @Override
        public void start() {
            stuck = 0;
            getNavigation().moveTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D, 0.6D);
        }

        @Override
        public void stop() {
            setHammering(false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Village v = myVillage();
            if (v == null) {
                return;
            }
            ServerLevel level = (ServerLevel) level();
            if (tickCount % 40 == 0) {
                BlockPos now = v.builderSite(level);
                if (now != null && !now.equals(site)) {
                    site = now;
                    getNavigation().moveTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D, 0.6D);
                }
            }
            double d = distanceToSqr(Vec3.atBottomCenterOf(site));
            if (d > 9.0D) {
                setHammering(false);
                if (getNavigation().isDone()) {
                    if (++stuck > 6) {
                        // no way there: the builder takes the short way over
                        teleportTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D);
                        stuck = 0;
                    } else {
                        getNavigation().moveTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D, 0.6D);
                    }
                }
                return;
            }
            getNavigation().stop();
            BlockPos look = v.lastPlaced != null && v.lastPlaced.distSqr(blockPosition()) < 40 * 40 ? v.lastPlaced : v.jobSite();
            if (look != null) {
                getLookControl().setLookAt(look.getX() + 0.5D, look.getY() + 0.5D, look.getZ() + 0.5D, 30.0F, 30.0F);
            }
            setHammering(true);
            v.hammered = level.getGameTime();
            if (tickCount % STROKE == STRIKE) {
                Vec3 hit = position().add(getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.9D));
                BlockState below = level.getBlockState(BlockPos.containing(hit).below());
                level.playSound(null, getX(), getY(), getZ(), random.nextInt(3) == 0 ? SoundEvents.ANVIL_USE : SoundEvents.WOOD_HIT,
                        SoundSource.NEUTRAL, random.nextInt(3) == 0 ? 0.25F : 0.8F, 0.9F + random.nextFloat() * 0.3F);
                if (!below.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), hit.x, hit.y + 0.1D, hit.z, 6, 0.15D, 0.05D, 0.15D, 0.1D);
                }
                if (v.lastPlaced != null && random.nextInt(2) == 0) {
                    BlockPos p = v.lastPlaced;
                    level.sendParticles(ParticleTypes.WAX_ON, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 3, 0.4D, 0.4D, 0.4D, 0.0D);
                }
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
        restrictTo(center, VillagePlan.WALL);
    }
}
