package com.marco.otherside.hearth.entity;

import com.marco.otherside.hearth.village.Personality;
import com.marco.otherside.hearth.village.Style;
import com.marco.otherside.hearth.village.Trades;
import com.marco.otherside.hearth.village.Village;
import com.marco.otherside.hearth.village.VillagePlan;
import com.marco.otherside.hearth.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 1.86.0: a villager of the Hearthlands. Each belongs to a village, has a job (and the vanilla look of it) and a
 * {@link Personality} that sets their prices; their wares get better as the village grows ({@link Trades}). By day they
 * wander the village and help put up its buildings; at night they keep to their homes.
 */
public class HearthVillagerEntity extends AbstractVillager {

    private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(HearthVillagerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(HearthVillagerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(HearthVillagerEntity.class, EntityDataSerializers.INT);
    /** 1.88.0: their name and how they feel (shown only in their panel, not over their head). */
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(HearthVillagerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FEELING = SynchedEntityData.defineId(HearthVillagerEntity.class, EntityDataSerializers.INT);

    private static final String[] NAMES = {"Ana", "Bento", "Caio", "Dora", "Elias", "Flora", "Gael", "Helena", "Iago", "Joana", "Lia",
            "Mateus", "Nina", "Otávio", "Paula", "Rui", "Sara", "Tomé", "Vera", "Zé", "Alma", "Brás", "Cecília", "Davi", "Estela",
            "Fausto", "Glória", "Heitor", "Inês", "Lauro"};

    private long village;
    private BlockPos center = BlockPos.ZERO;
    @Nullable
    private BlockPos home;
    private int offersLevel = -1;
    private long offersDay = -1;
    private long lastTrade = Long.MIN_VALUE / 2;

    public HearthVillagerEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 48.0D).add(Attributes.MAX_HEALTH, 20.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JOB, 0);
        builder.define(STYLE, 0);
        builder.define(MOOD, Personality.CALM.ordinal());
        builder.define(NAME, "");
        builder.define(FEELING, com.marco.otherside.hearth.village.Mood.CALM.ordinal());
    }

    /** Makes them one of {@code v}'s people. */
    public void settle(Village v, Trades.Job job, Personality personality, BlockPos home, RandomSource random) {
        this.village = v.id;
        this.center = v.center;
        this.home = home;
        this.entityData.set(JOB, job.ordinal());
        this.entityData.set(STYLE, v.style.ordinal());
        this.entityData.set(MOOD, personality.ordinal());
        this.entityData.set(NAME, NAMES[random.nextInt(NAMES.length)]);
        this.entityData.set(FEELING, com.marco.otherside.hearth.village.Mood.of(personality).ordinal());
        this.restrictTo(center, VillagePlan.WALL - 14);
    }

    public long villageId() {
        return village;
    }

    /** Their first name (shown in their panel). */
    public String villagerName() {
        String n = entityData.get(NAME);
        return n.isEmpty() ? NAMES[Math.floorMod(getUUID().hashCode(), NAMES.length)] : n;
    }

    public com.marco.otherside.hearth.village.Mood mood() {
        return com.marco.otherside.hearth.village.Mood.byId(entityData.get(FEELING));
    }

    /** How they feel now: afraid with a monster near or just hurt, sleepy at night, thrilled after a trade, else their nature. */
    private com.marco.otherside.hearth.village.Mood feel(ServerLevel server) {
        if (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 200
                || !server.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(10.0D), m -> m.isAlive()).isEmpty()) {
            return com.marco.otherside.hearth.village.Mood.SCARED;
        }
        if (server.getGameTime() - lastTrade < 1200) {
            return com.marco.otherside.hearth.village.Mood.THRILLED;
        }
        if (server.isNight()) {
            return com.marco.otherside.hearth.village.Mood.SLEEPY;
        }
        return com.marco.otherside.hearth.village.Mood.of(personality());
    }

    public Trades.Job job() {
        Trades.Job[] all = Trades.Job.values();
        return all[Math.floorMod(entityData.get(JOB), all.length)];
    }

    public Style style() {
        Style[] all = Style.values();
        return all[Math.floorMod(entityData.get(STYLE), all.length)];
    }

    public Personality personality() {
        Personality[] all = Personality.values();
        return all[Math.floorMod(entityData.get(MOOD), all.length)];
    }

    /** Test helper: a villager of no village with this job and nature. */
    public void setFor(Trades.Job job, Personality personality) {
        this.entityData.set(JOB, job.ordinal());
        this.entityData.set(MOOD, personality.ordinal());
        this.offers = null;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Monster.class, 10.0F, 0.6D, 0.75D));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new BuildGoal());
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.55D));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.45D));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Nullable
    private Village myVillage() {
        return level() instanceof ServerLevel server ? Villages.get(server).byId(village) : null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (tickCount % 20 == 0) {
            entityData.set(FEELING, feel(server).ordinal());
        }
        if (tickCount % 40 == 0) {
            // by day the whole village; at night home
            if (server.isNight() && home != null) {
                restrictTo(home, 2);
            } else {
                restrictTo(center, VillagePlan.WALL - 14);
            }
        }
        if (tickCount % 160 == 0 && random.nextInt(3) == 0 && !isTrading()) {
            Personality p = personality();
            var particle = p == Personality.CHEERFUL || p == Personality.FRIENDLY ? ParticleTypes.HAPPY_VILLAGER
                    : p == Personality.GRUMPY || p == Personality.STRESSED ? ParticleTypes.ANGRY_VILLAGER : null;
            if (particle != null) {
                server.sendParticles(particle, getX(), getY() + 2.1D, getZ(), 2, 0.25D, 0.1D, 0.25D, 0.0D);
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.isAlive() || this.isTrading() || this.isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            Village v = myVillage();
            int lvl = v == null ? 0 : v.level();
            long day = level().getDayTime() / 24000L;
            if (lvl != offersLevel || day != offersDay) {
                offersLevel = lvl;
                offersDay = day;
                this.offers = null;
            }
            if (this.getOffers().isEmpty()) {
                return InteractionResult.CONSUME;
            }
            // 1.88.0: what they say is in their panel (client), not the chat
            this.setTradingPlayer(player);
            this.openTradingScreen(player, Component.literal(villagerName()), Math.min(5, lvl + 1));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void updateTrades() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Village v = myVillage();
        int lvl = v == null ? Math.max(0, offersLevel) : v.level();
        long day = server.getDayTime() / 24000L;
        int sale = (int) Math.floorMod(day * 7L + getUUID().getLeastSignificantBits(), 97L);
        this.offers.addAll(Trades.offers(job(), personality(), lvl, random, server.registryAccess(), sale));
    }

    /** Test helper: the offers as if their village were at {@code level}. */
    public net.minecraft.world.item.trading.MerchantOffers offersAt(int level) {
        this.offersLevel = level;
        this.offers = null;
        return getOffers();
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), 3 + random.nextInt(4)));
        }
        if (level() instanceof ServerLevel server) {
            Villages.traded(server, village, Trades.emeralds(offer));
            lastTrade = server.getGameTime();
        }
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean yes) {
        return yes ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Village", village);
        tag.putLong("Center", center.asLong());
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
        tag.putInt("Job", entityData.get(JOB));
        tag.putInt("Style", entityData.get(STYLE));
        tag.putString("Personality", personality().key);
        tag.putString("Name", entityData.get(NAME));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        village = tag.getLong("Village");
        center = BlockPos.of(tag.getLong("Center"));
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
        entityData.set(JOB, tag.getInt("Job"));
        entityData.set(STYLE, tag.getInt("Style"));
        entityData.set(MOOD, Personality.byKey(tag.getString("Personality")).ordinal());
        String name = tag.getString("Name");
        if (name.isEmpty() && getCustomName() != null) {
            // from before 1.88.0: the name was over their head ("Ana · Alegre")
            name = getCustomName().getString().split(" · ")[0];
            setCustomName(null);
        }
        entityData.set(NAME, name);
        restrictTo(center, VillagePlan.WALL - 14);
    }

    /** By day, the builders among them go to where the village is putting a building up, and work at it. */
    private final class BuildGoal extends Goal {
        private BlockPos site;
        private int swing;

        BuildGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean builder() {
            return job() == Trades.Job.MASON || Math.floorMod(getUUID().getMostSignificantBits(), 3L) == 0;
        }

        @Override
        public boolean canUse() {
            if (level().isNight() || !builder() || !HearthBuilderEntity.due(tickCount, 20)) {
                return false;
            }
            Village v = myVillage();
            site = v == null || !v.busy() ? null : v.jobSite();
            return site != null && distanceToSqr(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D) > 4.0D;
        }

        @Override
        public boolean canContinueToUse() {
            Village v = myVillage();
            return site != null && v != null && v.busy() && !level().isNight();
        }

        @Override
        public void tick() {
            if (distanceToSqr(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D) > 20.0D) {
                if (getNavigation().isDone()) {
                    getNavigation().moveTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D, 0.55D);
                }
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(site.getX() + 0.5D, site.getY() + 2.0D, site.getZ() + 0.5D);
                if (++swing % 12 == 0) {
                    swing(InteractionHand.MAIN_HAND);
                }
            }
        }
    }
}
