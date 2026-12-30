package com.marco.otherside.beast;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.event.level.LevelEvent;

import javax.annotation.Nullable;

/**
 * 1.101.0: the two that come out in the Spirit Dimension's night, under its open sky; those the night brought go with it.
 * Since 1.102.0 they are its only monsters while it lasts.
 */
public abstract class HollowEntity extends Beast {

    /** How often each comes, against the other. */
    private static final int STALKERS = 130;
    private static final int DEER = 170;
    /** Alone in the night, they must not fill it: at most so many within {@link #APART} blocks, and one try in four. */
    private static final int AROUND = 3;
    private static final double APART = 44.0D;

    @Nullable
    private static java.util.List<MobSpawnSettings.SpawnerData> spawns;

    private boolean ofTheNight;
    private int inDaylight;

    protected HollowEntity(EntityType<? extends HollowEntity> type, Level level) {
        super(type, level);
    }

    /** Where and when they may come by themselves. */
    public static boolean theirHour(ResourceKey<Level> dimension, boolean night) {
        return night && dimension == SpiritDimension.SPIRIT;
    }

    /** Always the very same entries: the game picks one, asks for the list anew and refuses what is not in it, by identity. */
    public static java.util.List<MobSpawnSettings.SpawnerData> spawns() {
        if (spawns == null) {
            spawns = java.util.List.of(new MobSpawnSettings.SpawnerData(OtherSide.HOLLOW_STALKER.get(), STALKERS, 1, 1),
                    new MobSpawnSettings.SpawnerData(OtherSide.HOLLOW_DEER.get(), DEER, 1, 2));
        }
        return spawns;
    }

    /** They take the place of all the monsters of the night there, and of no other world. */
    public static void addSpawns(LevelEvent.PotentialSpawns event) {
        LevelAccessor level = event.getLevel();
        if (event.getMobCategory() == MobCategory.MONSTER && level instanceof ServerLevel server && theirHour(server.dimension(), server.isNight())) {
            java.util.List.copyOf(event.getSpawnerDataList()).forEach(event::removeSpawnerData);
            spawns().forEach(event::addSpawnerData);
        }
    }

    public static boolean checkHollowSpawnRules(EntityType<? extends HollowEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !checkMobSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        return reason == MobSpawnType.SPAWNER || theirHour(level.getLevel().dimension(), level.getLevel().isNight()) && level.canSeeSky(pos)
                && Monster.isDarkEnoughToSpawn(level, pos, random) && (reason != MobSpawnType.NATURAL || random.nextInt(4) == 0
                && level.getEntitiesOfClass(HollowEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(APART)).size() < AROUND);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, HollowEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        this.ofTheNight = reason == MobSpawnType.NATURAL;
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("OfTheNight", this.ofTheNight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.ofTheNight = tag.getBoolean("OfTheNight");
    }

    /** Whether the day is undoing it: only those the night brought, unless named or otherwise kept. */
    public boolean fades() {
        return this.ofTheNight && !this.isPersistenceRequired() && this.level().isDay();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.fades()) {
            // the day undoes it, each at its own time
            if (++this.inDaylight > 60 + this.getId() % 7 * 40) {
                ServerLevel level = (ServerLevel) this.level();
                level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.5D), this.getZ(), 40, 0.5D, 0.8D, 0.5D, 0.02D);
                level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(0.6D), this.getZ(), 10, 0.4D, 0.6D, 0.4D, 0.04D);
                this.playSound(SoundEvents.SOUL_ESCAPE.value(), 1.5F, 0.6F);
                this.discard();
            }
        } else {
            this.inDaylight = 0;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(9) == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.01D, 0.0D);
        }
    }
}
