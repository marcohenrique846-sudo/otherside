package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A block the Bone Nightmare tears out of the floor (a copy: the floor is left whole). It rises to circle the skull,
 * then is hurled at a target and shatters on whatever it hits. Moved by the server only; the client follows.
 */
public class ConjuredBlockEntity extends Entity {

    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(ConjuredBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Boolean> LAUNCHED = SynchedEntityData.defineId(ConjuredBlockEntity.class, EntityDataSerializers.BOOLEAN);

    /** Pull per tick on a hurled block (a shallow arc). */
    public static final double GRAVITY = 0.025D;

    @Nullable
    private BoneNightmareEntity owner;
    private int slot;
    private int count = 1;
    private float damage = 6.0F;
    private boolean falling;
    private int flightTicks;
    // Client smoothing
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    public ConjuredBlockEntity(EntityType<? extends ConjuredBlockEntity> type, Level level) {
        super(type, level);
    }

    public ConjuredBlockEntity(Level level, BoneNightmareEntity owner, BlockState state, int slot, int count, float damage) {
        this(OtherSide.CONJURED_BLOCK.get(), level);
        this.owner = owner;
        this.slot = slot;
        this.count = count;
        this.damage = damage;
        this.entityData.set(BLOCK, state);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        builder.define(LAUNCHED, false);
    }

    public BlockState getBlockState() {
        return this.entityData.get(BLOCK);
    }

    public boolean isLaunched() {
        return this.entityData.get(LAUNCHED);
    }

    /** Hurled at {@code target}, aimed where it will be when the block arrives. */
    public void launch(LivingEntity target, double speed) {
        Vec3 from = this.position().add(0.0D, 0.45D, 0.0D);
        Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        double ticks = Math.max(1.0D, Math.ceil(aim.distanceTo(from) / speed));
        aim = aim.add(target.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).scale(ticks * 0.8D));
        // Straight at the aim point, lifted just enough that the arc lands on it after {@code ticks}
        Vec3 v = aim.subtract(from).scale(1.0D / ticks).add(0.0D, GRAVITY * (ticks + 1.0D) * 0.5D, 0.0D);
        this.setDeltaMovement(v);
        this.entityData.set(LAUNCHED, true);
        this.flightTicks = 0;
    }

    /** Let go (its caster is gone or busy): it simply falls. */
    public void drop() {
        this.falling = true;
        this.entityData.set(LAUNCHED, true);
        this.setDeltaMovement(new Vec3(0.0D, -0.1D, 0.0D));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.lerpSteps > 0) {
                this.setPos(this.getX() + (this.lerpX - this.getX()) / this.lerpSteps, this.getY() + (this.lerpY - this.getY()) / this.lerpSteps,
                        this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps);
                this.lerpSteps--;
            }
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(this.isLaunched() ? new BlockParticleOption(ParticleTypes.FALLING_DUST, getBlockState()) : ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5D) * 0.6D, this.getY() + 0.2D, this.getZ() + (this.random.nextDouble() - 0.5D) * 0.6D,
                        0.0D, 0.0D, 0.0D);
            }
            return;
        }
        if (!this.isLaunched()) {
            BoneNightmareEntity caster = this.owner;
            if (caster == null || !caster.isAlive() || caster.getAttackState() != BoneNightmareEntity.STATE_BARRAGE) {
                drop();
                return;
            }
            // Rises from the floor and circles the skull
            Vec3 goal = caster.orbitPoint(this.slot, this.count);
            Vec3 d = goal.subtract(this.position());
            double len = d.length();
            Vec3 step = len > 0.9D ? d.scale(0.9D / len) : d.scale(0.5D);
            this.setDeltaMovement(step);
            this.setPos(this.position().add(step));
            return;
        }
        this.flightTicks++;
        Vec3 v = this.getDeltaMovement().add(0.0D, this.falling ? -0.06D : -GRAVITY, 0.0D);
        Vec3 from = this.position().add(0.0D, 0.45D, 0.0D);
        Vec3 to = from.add(v);
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            to = blockHit.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(this.level(), this, from, to, this.getBoundingBox().expandTowards(v).inflate(0.6D),
                e -> e instanceof LivingEntity living && living.isAlive() && e != this.owner && !(e instanceof BoneNightmareEntity) && !e.isSpectator()
                        && !(e instanceof net.minecraft.world.entity.player.Player p && p.isCreative()));
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity victim && !this.falling) {
            if (victim.hurt(this.damageSources().mobProjectile(this, this.owner), this.damage)) {
                Vec3 push = v.multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.7D);
                victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.35D, push.z));
                victim.hurtMarked = true;
            }
            shatter();
            return;
        }
        if (blockHit.getType() != HitResult.Type.MISS || this.flightTicks > 120) {
            this.setPos(to.subtract(0.0D, 0.45D, 0.0D));
            shatter();
            return;
        }
        this.setDeltaMovement(v);
        this.setPos(this.position().add(v));
    }

    private void shatter() {
        if (this.level() instanceof ServerLevel level) {
            BlockState state = getBlockState();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), this.getX(), this.getY() + 0.45D, this.getZ(), 40, 0.4D, 0.4D, 0.4D, 0.2D);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), state.getSoundType().getBreakSound(), this.getSoundSource(), 1.6F, 0.7F);
        }
        this.discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpSteps = 2;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
