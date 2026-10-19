package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SandSealBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DuneGuardianEntity extends Monster {

    // Attack states (synced to the client to drive the model animations)
    public static final int STATE_IDLE = 0;
    public static final int STATE_SLAM = 1;
    public static final int STATE_CHARGE_WINDUP = 2;
    public static final int STATE_CHARGING = 3;
    public static final int STATE_STUNNED = 4;
    public static final int STATE_SUMMON = 5;
    public static final int STATE_VORTEX = 6;
    public static final int STATE_THROW = 7;
    public static final int STATE_ROAR = 8;
    public static final int STATE_ERUPTION = 9;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(DuneGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(DuneGuardianEntity.class, EntityDataSerializers.BOOLEAN);

    public static final String MINION_TAG = "otherside_sand_servant";
    private static final int MAX_MINIONS = 6;
    private static final double LEASH_RADIUS = 30.0D;
    private static final ParticleOptions SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    private static final ParticleOptions SAND_DUST = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            this.getDisplayName(),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(true);

    @Nullable
    private BlockPos homePos;
    private int stateTicks;
    private int attackCooldown = 60;
    private int summonCooldown = 200;
    private int noTargetTicks;
    private Vec3 chargeDirection = Vec3.ZERO;
    private final Set<Integer> hitThisAttack = new HashSet<>();

    // Client-side: tick on which the current state began, used by the model
    private int clientStateStart;

    public DuneGuardianEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.STEP_HEIGHT, 1.5D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, STATE_IDLE);
        builder.define(ENRAGED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GuardianMeleeGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Husk.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ---------------------------------------------------------------------
    // State accessors
    // ---------------------------------------------------------------------

    public int getAttackState() {
        return this.entityData.get(STATE);
    }

    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    public boolean isIdle() {
        return this.getAttackState() == STATE_IDLE;
    }

    /** Client-side: ticks (with partial tick) elapsed in the current attack state. */
    public float getStateAge(float ageInTicks) {
        return ageInTicks - this.clientStateStart;
    }

    public void setHomePos(BlockPos pos) {
        this.homePos = pos.immutable();
    }

    private void setState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
        this.hitThisAttack.clear();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.clientStateStart = this.tickCount;
        }
    }

    // ---------------------------------------------------------------------
    // Server AI
    // ---------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }

        // Phase 2 trigger at 50% HP
        if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && this.isIdle()) {
            this.setState(STATE_ROAR);
        }

        handleLeash(level);

        LivingEntity target = this.getTarget();
        boolean hasTarget = target != null && target.isAlive();

        if (!hasTarget) {
            this.noTargetTicks++;
            // Slowly regenerates when nobody is fighting it
            if (this.noTargetTicks > 200 && this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(2.0F);
            }
        } else {
            this.noTargetTicks = 0;
        }

        int state = this.getAttackState();
        if (state != STATE_IDLE) {
            this.stateTicks++;
            if (state != STATE_CHARGING) {
                this.getNavigation().stop();
            }
            if (hasTarget && state != STATE_CHARGING && state != STATE_STUNNED) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            tickState(level, state, hasTarget ? target : null);
            return;
        }

        if (!hasTarget) {
            return;
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }

        chooseAttack(target);
    }

    private void chooseAttack(LivingEntity target) {
        double dist = Math.sqrt(this.distanceToSqr(target));
        boolean unreachable = target.getY() - this.getY() > 3.5D || this.getNavigation().createPath(target, 0) == null;
        boolean enraged = this.isEnraged();
        boolean canSummon = this.summonCooldown <= 0 && countMinions() < MAX_MINIONS;

        int next;
        float roll = this.random.nextFloat();
        if (unreachable || dist > 16.0D) {
            next = roll < 0.55F ? STATE_THROW : (roll < 0.85F ? STATE_ERUPTION : STATE_CHARGE_WINDUP);
        } else if (dist < 6.0D) {
            if (canSummon && roll < 0.2F) {
                next = STATE_SUMMON;
            } else if (enraged && roll < 0.45F) {
                next = STATE_VORTEX;
            } else {
                next = STATE_SLAM;
            }
        } else {
            if (canSummon && roll < 0.15F) {
                next = STATE_SUMMON;
            } else if (enraged && roll < 0.35F) {
                next = STATE_VORTEX;
            } else if (roll < 0.7F) {
                next = STATE_CHARGE_WINDUP;
            } else {
                next = STATE_ERUPTION;
            }
        }

        this.setState(next);
        this.attackCooldown = enraged ? 40 : 70;
    }

    private void tickState(ServerLevel level, int state, @Nullable LivingEntity target) {
        int t = this.stateTicks;
        switch (state) {
            case STATE_SLAM -> tickSlam(level, t);
            case STATE_CHARGE_WINDUP -> tickChargeWindup(level, t, target);
            case STATE_CHARGING -> tickCharging(level, t);
            case STATE_STUNNED -> tickStunned(level, t);
            case STATE_SUMMON -> tickSummon(level, t);
            case STATE_VORTEX -> tickVortex(level, t);
            case STATE_THROW -> tickThrow(level, t, target);
            case STATE_ROAR -> tickRoar(level, t);
            case STATE_ERUPTION -> tickEruption(level, t, target);
            default -> this.setState(STATE_IDLE);
        }
    }

    // --- Seismic Slam: wind-up, then an expanding shockwave ring that can be jumped over
    public static final int SLAM_WINDUP = 20;

    private void tickSlam(ServerLevel level, int t) {
        if (t < SLAM_WINDUP) {
            if (t % 4 == 0) {
                level.sendParticles(SAND_DUST, this.getX(), this.getY() + 4.0D, this.getZ(), 6, 1.2D, 0.3D, 1.2D, 0.0D);
            }
            if (t == 1) {
                this.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.6F);
            }
            return;
        }
        if (t == SLAM_WINDUP) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 1.6F, 0.6F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, this.getSoundSource(), 1.5F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5D, this.getZ(), 3, 0.8D, 0.2D, 0.8D, 0.0D);
        }

        int waveTick = t - SLAM_WINDUP;
        double radius = 1.5D + waveTick * 0.9D;
        float damage = this.isEnraged() ? 13.0F : 10.0F;

        int points = (int) (radius * 7);
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0D) * i / points;
            level.sendParticles(SAND, this.getX() + Math.cos(angle) * radius, this.getY() + 0.2D, this.getZ() + Math.sin(angle) * radius, 2, 0.1D, 0.1D, 0.1D, 0.15D);
        }

        AABB area = this.getBoundingBox().inflate(radius + 1.0D, 1.5D, radius + 1.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            double dx = victim.getX() - this.getX();
            double dz = victim.getZ() - this.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            boolean grounded = victim.onGround() || victim.getY() - this.getY() < 0.6D;
            if (grounded && horizontal > radius - 1.4D && horizontal < radius + 0.6D && this.hitThisAttack.add(victim.getId())) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
                Vec3 push = new Vec3(dx, 0.0D, dz).normalize().scale(0.9D);
                launch(victim, push.x, 0.55D, push.z);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
            }
        }

        if (waveTick >= 12) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Dune Charge: crouch, then dash in a straight line. Hitting a wall stuns the Guardian.
    public static final int CHARGE_WINDUP = 25;

    private void tickChargeWindup(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (target != null) {
            Vec3 dir = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
            if (dir.lengthSqr() > 1.0E-4D) {
                this.chargeDirection = dir.normalize();
                float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F;
                this.setYRot(yaw);
                this.yBodyRot = yaw;
                this.yHeadRot = yaw;
            }
        }
        if (t % 3 == 0) {
            level.sendParticles(SAND, this.getX(), this.getY() + 0.1D, this.getZ(), 8, 0.8D, 0.0D, 0.8D, 0.1D);
            this.playSound(SoundEvents.SAND_STEP, 1.5F, 0.6F);
        }
        if (t == 1) {
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.9F);
        }
        if (t >= CHARGE_WINDUP) {
            if (this.chargeDirection.lengthSqr() < 1.0E-4D) {
                this.setState(STATE_IDLE);
            } else {
                this.setState(STATE_CHARGING);
            }
        }
    }

    private void tickCharging(ServerLevel level, int t) {
        double speed = this.isEnraged() ? 1.05D : 0.85D;
        float yaw = (float) (Mth.atan2(this.chargeDirection.z, this.chargeDirection.x) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setDeltaMovement(this.chargeDirection.x * speed, this.getDeltaMovement().y, this.chargeDirection.z * speed);

        level.sendParticles(SAND, this.getX(), this.getY() + 0.3D, this.getZ(), 10, 0.8D, 0.2D, 0.8D, 0.2D);

        float damage = this.isEnraged() ? 16.0F : 12.0F;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.6D), this::isValidVictim)) {
            if (this.hitThisAttack.add(victim.getId())) {
                victim.hurt(this.damageSources().mobAttack(this), damage);
                launch(victim, this.chargeDirection.x * 1.6D, 0.5D, this.chargeDirection.z * 1.6D);
                this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.5F, 0.7F);
            }
        }

        if (t > 2 && this.horizontalCollision) {
            // Slammed into a wall or pillar: stunned and vulnerable
            this.setDeltaMovement(Vec3.ZERO);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, this.getSoundSource(), 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 2.0D, this.getZ(), 2, 0.5D, 0.5D, 0.5D, 0.0D);
            this.setState(STATE_STUNNED);
            return;
        }
        if (t >= 30) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setState(STATE_IDLE);
        }
    }

    public static final int STUN_DURATION = 70;

    private void tickStunned(ServerLevel level, int t) {
        if (t % 5 == 0) {
            level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 4.2D, this.getZ(), 6, 0.6D, 0.2D, 0.6D, 0.05D);
        }
        if (t >= STUN_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Call of the Sands: summons Sand Servants (husks)
    private void tickSummon(ServerLevel level, int t) {
        if (t % 3 == 0) {
            level.sendParticles(SAND_DUST, this.getX(), this.getY() + 5.0D, this.getZ(), 10, 2.0D, 0.5D, 2.0D, 0.0D);
        }
        if (t == 15) {
            this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.6F);
            int amount = Math.min(MAX_MINIONS - countMinions(), this.isEnraged() ? 4 : 3);
            for (int i = 0; i < amount; i++) {
                spawnMinion(level, i, amount);
            }
            this.summonCooldown = 500;
        }
        if (t >= 30) {
            this.setState(STATE_IDLE);
        }
    }

    private void spawnMinion(ServerLevel level, int index, int total) {
        Husk husk = EntityType.HUSK.create(level);
        if (husk == null) {
            return;
        }
        double angle = (Math.PI * 2.0D) * index / total + this.random.nextDouble() * 0.5D;
        double x = this.getX() + Math.cos(angle) * 4.0D;
        double z = this.getZ() + Math.sin(angle) * 4.0D;
        BlockPos spawnPos = BlockPos.containing(x, this.getY(), z);
        if (!level.getBlockState(spawnPos).getCollisionShape(level, spawnPos).isEmpty()) {
            x = this.getX();
            z = this.getZ();
        }
        husk.moveTo(x, this.getY(), z, this.random.nextFloat() * 360.0F, 0.0F);
        husk.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null);
        husk.setCustomName(Component.translatable("entity.otherside.sand_servant"));
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        husk.setDropChance(EquipmentSlot.HEAD, 0.0F);
        husk.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        husk.addTag(MINION_TAG);
        husk.setTarget(this.getTarget());
        level.addFreshEntity(husk);
        level.sendParticles(SAND, x, this.getY() + 0.5D, z, 40, 0.4D, 0.8D, 0.4D, 0.1D);
    }

    private int countMinions() {
        return this.level().getEntitiesOfClass(Husk.class, this.getBoundingBox().inflate(40.0D),
                h -> h.isAlive() && h.getTags().contains(MINION_TAG)).size();
    }

    // --- Desert Vortex (phase 2): pulls everyone in, then chains into a fast slam
    private void tickVortex(ServerLevel level, int t) {
        double radius = 14.0D;
        if (t % 2 == 0) {
            for (int i = 0; i < 12; i++) {
                double angle = t * 0.3D + i * (Math.PI * 2.0D / 12.0D);
                double r = radius * ((i % 3) + 1) / 3.0D;
                level.sendParticles(SAND, this.getX() + Math.cos(angle) * r, this.getY() + 0.5D + (i % 4), this.getZ() + Math.sin(angle) * r, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (t % 10 == 0) {
            this.playSound(SoundEvents.ELYTRA_FLYING, 1.0F, 0.5F);
        }
        AABB area = this.getBoundingBox().inflate(radius, 4.0D, radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            if (victim instanceof Husk husk && husk.getTags().contains(MINION_TAG)) {
                continue;
            }
            Vec3 pull = this.position().subtract(victim.position()).multiply(1.0D, 0.0D, 1.0D);
            if (pull.lengthSqr() > 4.0D) {
                pull = pull.normalize().scale(0.13D);
                launch(victim, pull.x, 0.0D, pull.z);
            }
        }
        if (t >= 40) {
            this.setState(STATE_SLAM);
            this.stateTicks = SLAM_WINDUP - 6;
        }
    }

    // --- Sandstone Boulder: ranged answer to players who keep their distance or pillar up
    private void tickThrow(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 14 && target != null) {
            int count = this.isEnraged() ? 3 : 1;
            for (int i = 0; i < count; i++) {
                SandBoulderEntity boulder = new SandBoulderEntity(level, this);
                boulder.setPos(this.getX(), this.getY() + 4.2D, this.getZ());
                double dx = target.getX() - boulder.getX();
                double dz = target.getZ() - boulder.getZ();
                double dy = target.getY(0.5D) - boulder.getY();
                double horizontal = Math.sqrt(dx * dx + dz * dz);
                boulder.shoot(dx, dy + horizontal * 0.18D, dz, 1.3F, i == 0 ? 1.0F : 9.0F);
                level.addFreshEntity(boulder);
            }
            this.playSound(SoundEvents.WITHER_SHOOT, 1.5F, 0.5F);
        }
        if (t >= 24) {
            this.setState(STATE_IDLE);
        }
    }

    // --- Spike Eruption: lines of sand spikes (three lines when enraged)
    private void tickEruption(ServerLevel level, int t, @Nullable LivingEntity target) {
        if (t == 10 && target != null) {
            double baseAngle = Math.atan2(target.getZ() - this.getZ(), target.getX() - this.getX());
            double[] offsets = this.isEnraged() ? new double[]{-0.45D, 0.0D, 0.45D} : new double[]{0.0D};
            for (double offset : offsets) {
                spawnFangLine(level, baseAngle + offset, target.getY());
            }
            this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.5F, 0.6F);
        }
        if (t >= 20) {
            this.setState(STATE_IDLE);
        }
    }

    private void spawnFangLine(ServerLevel level, double angle, double y) {
        float yRot = (float) (angle * (180.0D / Math.PI)) - 90.0F;
        for (int i = 1; i <= 14; i++) {
            double d = 1.6D + i * 1.25D;
            double x = this.getX() + Math.cos(angle) * d;
            double z = this.getZ() + Math.sin(angle) * d;
            level.addFreshEntity(new EvokerFangs(level, x, findGroundY(level, x, y, z), z, yRot, i, this));
        }
    }

    private double findGroundY(ServerLevel level, double x, double startY, double z) {
        BlockPos pos = BlockPos.containing(x, startY + 2.0D, z);
        for (int i = 0; i < 6; i++) {
            BlockPos below = pos.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getY();
            }
            pos = below;
        }
        return startY;
    }

    // --- Phase transition: invulnerable roar, sandstorm burst and reinforcements
    public static final int ROAR_DURATION = 60;

    private void tickRoar(ServerLevel level, int t) {
        if (t == 1) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 0.6F);
            var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(0.32D);
            }
            var attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) {
                attack.setBaseValue(18.0D);
            }
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.guardian_enraged"), true);
            }
        }
        if (t % 2 == 0) {
            level.sendParticles(SAND, this.getX(), this.getY() + 2.0D, this.getZ(), 25, 3.0D, 2.0D, 3.0D, 0.3D);
        }
        if (t == 15) {
            AABB area = this.getBoundingBox().inflate(10.0D, 4.0D, 10.0D);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
                Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(1.8D);
                victim.hurt(this.damageSources().mobAttack(this), 6.0F);
                launch(victim, push.x, 0.6D, push.z);
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (t == 30) {
            this.summonCooldown = 0;
            int amount = Math.min(MAX_MINIONS - countMinions(), 4);
            for (int i = 0; i < amount; i++) {
                spawnMinion(level, i, amount);
            }
            this.summonCooldown = 500;
        }
        if (t >= ROAR_DURATION) {
            this.setState(STATE_IDLE);
        }
    }

    private void handleLeash(ServerLevel level) {
        if (this.homePos == null || this.tickCount % 20 != 0) {
            return;
        }
        Vec3 home = Vec3.atBottomCenterOf(this.homePos.above());
        double distSq = this.position().distanceToSqr(home);
        if (distSq > LEASH_RADIUS * LEASH_RADIUS) {
            // Lured too far from the sanctuary: dissolves into sand and reforms at the altar
            level.sendParticles(SAND, this.getX(), this.getY() + 2.0D, this.getZ(), 80, 1.0D, 1.5D, 1.0D, 0.2D);
            this.teleportTo(home.x, home.y, home.z);
            this.getNavigation().stop();
            level.sendParticles(SAND, home.x, home.y + 2.0D, home.z, 80, 1.0D, 1.5D, 1.0D, 0.2D);
            this.playSound(SoundEvents.SAND_BREAK, 2.0F, 0.5F);
        } else if (this.getTarget() == null && distSq > 64.0D && this.getNavigation().isDone()) {
            this.getNavigation().moveTo(home.x, home.y, home.z, 0.8D);
        }
    }

    private boolean isValidVictim(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return !(entity instanceof Husk husk && husk.getTags().contains(MINION_TAG));
    }

    private static void launch(LivingEntity victim, double x, double y, double z) {
        victim.setDeltaMovement(victim.getDeltaMovement().add(x, y, z));
        victim.hurtMarked = true;
    }

    // ---------------------------------------------------------------------
    // Damage handling
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.getAttackState() == STATE_ROAR && !source.is(DamageTypes.GENERIC_KILL)) {
            return false;
        }
        if (source.getEntity() instanceof Husk husk && husk.getTags().contains(MINION_TAG)) {
            return false;
        }
        if (this.getAttackState() == STATE_STUNNED) {
            amount *= 1.6F; // Vulnerable while stunned
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ---------------------------------------------------------------------
    // Death: crumbling animation, vault unsealing and loot
    // ---------------------------------------------------------------------

    public static final int DEATH_DURATION = 60;

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (!(this.level() instanceof ServerLevel level) || !this.dead) {
            return;
        }
        this.setState(STATE_IDLE);

        // Sand Servants crumble with their master
        for (Husk husk : level.getEntitiesOfClass(Husk.class, this.getBoundingBox().inflate(48.0D), h -> h.getTags().contains(MINION_TAG))) {
            level.sendParticles(SAND, husk.getX(), husk.getY() + 1.0D, husk.getZ(), 30, 0.3D, 0.6D, 0.3D, 0.1D);
            husk.discard();
        }

        unsealVault(level);
    }

    private void unsealVault(ServerLevel level) {
        BlockPos center = this.homePos != null ? this.homePos : this.blockPosition();
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-24, -6, -24), center.offset(24, 20, 24))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SandSealBlock) {
                SandSealBlock.dissolve(level, pos.immutable(), state);
                found++;
            }
        }
        if (found > 0) {
            level.playSound(null, center, SoundEvents.BEACON_DEACTIVATE, this.getSoundSource(), 2.0F, 0.6F);
            for (ServerPlayer player : this.bossEvent.getPlayers()) {
                player.displayClientMessage(Component.translatable("message.otherside.vault_unsealed"), false);
            }
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level) {
            if (this.deathTime % 2 == 0) {
                level.sendParticles(SAND, this.getX(), this.getY() + 2.0D, this.getZ(), 20, 1.0D, 1.5D, 1.0D, 0.1D);
                level.sendParticles(SAND_DUST, this.getX(), this.getY() + 4.0D, this.getZ(), 8, 1.0D, 0.5D, 1.0D, 0.0D);
            }
            if (this.deathTime % 10 == 0) {
                this.playSound(SoundEvents.SAND_BREAK, 2.0F, 0.5F);
            }
            if (this.deathTime >= DEATH_DURATION && !this.isRemoved()) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);

        this.spawnAtLocation(new ItemStack(OtherSide.DUNE_CORE.get()));
        this.spawnAtLocation(new ItemStack(Items.GOLD_INGOT, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.CHISELED_SANDSTONE, 4 + this.random.nextInt(6)));
        if (this.random.nextFloat() < 0.5F) {
            this.spawnAtLocation(new ItemStack(Items.DIAMOND, 1 + this.random.nextInt(2)));
        }
        if (this.random.nextFloat() < 0.35F) {
            this.spawnAtLocation(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        }
    }

    // ---------------------------------------------------------------------
    // Persistence & boss bar
    // ---------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", this.isEnraged());
        if (this.homePos != null) {
            tag.put("HomePos", NbtUtils.writeBlockPos(this.homePos));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Enraged")) {
            this.entityData.set(ENRAGED, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        }
        NbtUtils.readBlockPos(tag, "HomePos").ifPresent(pos -> this.homePos = pos);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // ---------------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HUSK_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.2F, 0.6F);
    }

    /** Melee only while not busy with a special attack. */
    private static class GuardianMeleeGoal extends MeleeAttackGoal {
        private final DuneGuardianEntity guardian;

        GuardianMeleeGoal(DuneGuardianEntity guardian) {
            super(guardian, 1.1D, true);
            this.guardian = guardian;
        }

        @Override
        public boolean canUse() {
            return this.guardian.isIdle() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.guardian.isIdle() && super.canContinueToUse();
        }
    }
}
