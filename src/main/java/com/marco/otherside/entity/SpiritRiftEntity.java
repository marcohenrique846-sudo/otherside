package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * A rift cut by the Otherside scissors: an upright tear in the air in front of whoever cut it. It opens like a cut (a
 * bright line drawn top to bottom, then it widens), and whoever walks into it comes out at the same place in the other
 * world (the Spirit Dimension from the Overworld, the Overworld from the Spirit Dimension), out of a smaller rift that
 * closes behind them. It closes after the first passage or after a while. Never saved.
 */
public class SpiritRiftEntity extends Entity {

    public static final int OPEN_TICKS = 14;
    public static final int CLOSE_TICKS = 16;
    public static final int LIFETIME = 12 * 20;
    /** The rift one steps out of: already open, it closes after two seconds. */
    public static final int EXIT_LIFETIME = 40;

    private static final EntityDataAccessor<Boolean> TO_SPIRIT = SynchedEntityData.defineId(SpiritRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(SpiritRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CLOSING_SINCE = SynchedEntityData.defineId(SpiritRiftEntity.class, EntityDataSerializers.INT);

    private UUID owner;

    public SpiritRiftEntity(EntityType<? extends SpiritRiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Cuts a rift two steps in front of {@code player}, facing them (their previous rift closes). */
    public static SpiritRiftEntity open(ServerLevel level, Player player) {
        for (SpiritRiftEntity old : level.getEntitiesOfClass(SpiritRiftEntity.class, player.getBoundingBox().inflate(64.0D),
                r -> player.getUUID().equals(r.owner) && !r.isClosing())) {
            old.startClosing();
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 at = player.position().add(look.scale(2.3D));
        SpiritRiftEntity rift = OtherSide.SPIRIT_RIFT.get().create(level);
        rift.moveTo(at.x, player.getY(), at.z, player.getYRot(), 0.0F);
        rift.owner = player.getUUID();
        rift.entityData.set(TO_SPIRIT, level.dimension() != SpiritDimension.SPIRIT);
        level.addFreshEntity(rift);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 0.55F);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.9F, 0.7F);
        return rift;
    }

    /** The rift a traveller steps out of, closing behind them. */
    public static void spawnExit(ServerLevel level, Vec3 at, float yaw, boolean inSpirit) {
        SpiritRiftEntity rift = OtherSide.SPIRIT_RIFT.get().create(level);
        rift.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        rift.entityData.set(TO_SPIRIT, inSpirit);
        rift.entityData.set(EXIT, true);
        level.addFreshEntity(rift);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TO_SPIRIT, true);
        builder.define(EXIT, false);
        builder.define(CLOSING_SINCE, -1);
    }

    /** Leads into the Spirit Dimension (violet), or back to the Overworld (gold). */
    public boolean leadsToSpirit() {
        return this.entityData.get(TO_SPIRIT);
    }

    public boolean isExit() {
        return this.entityData.get(EXIT);
    }

    public boolean isClosing() {
        return this.entityData.get(CLOSING_SINCE) >= 0;
    }

    private void startClosing() {
        if (!isClosing()) {
            this.entityData.set(CLOSING_SINCE, this.tickCount);
            this.playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F, 0.6F);
        }
    }

    /** How open the rift is, 0 (a closed cut) .. 1. */
    public float openness(float partialTick) {
        float age = this.tickCount + partialTick;
        float open = isExit() ? 1.0F : Mth.clamp(age / OPEN_TICKS, 0.0F, 1.0F);
        int since = this.entityData.get(CLOSING_SINCE);
        if (since >= 0) {
            open = Math.min(open, 1.0F - Mth.clamp((age - since) / CLOSE_TICKS, 0.0F, 1.0F));
        }
        return open;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            spawnParticles();
            return;
        }
        int since = this.entityData.get(CLOSING_SINCE);
        if (since >= 0) {
            if (this.tickCount - since >= CLOSE_TICKS) {
                this.discard();
            }
            return;
        }
        if (this.tickCount >= (isExit() ? EXIT_LIFETIME : LIFETIME)) {
            startClosing();
            return;
        }
        if (!isExit() && this.tickCount >= OPEN_TICKS) {
            var to = SpiritDimension.otherSide(this.level().dimension());
            if (to == null) {
                startClosing();
                return;
            }
            for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox())) {
                if (player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isOnPortalCooldown()
                        && SpiritDimension.travel(player, to)) {
                    startClosing();
                    return;
                }
            }
            if (this.tickCount % 40 == 0) {
                this.playSound(SoundEvents.PORTAL_AMBIENT, 0.25F, leadsToSpirit() ? 0.6F : 1.3F);
            }
        }
    }

    /** Client: motes drawn into the rift, sparks along the cut while it opens, a puff when it closes. */
    private void spawnParticles() {
        float open = openness(0.0F);
        if (open <= 0.0F) {
            return;
        }
        Vec3 c = this.position().add(0.0D, 1.2D, 0.0D);
        Vec3 side = Vec3.directionFromRotation(0.0F, this.getYRot() + 90.0F);
        if (!isExit() && this.tickCount < OPEN_TICKS / 2) {
            // the cut: sparks running down the line as it is drawn
            double y = 1.15D - 2.3D * this.tickCount / (OPEN_TICKS / 2.0D);
            this.level().addParticle(ParticleTypes.END_ROD, c.x, c.y + y, c.z, 0.0D, 0.0D, 0.0D);
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + y, c.z, side.x * 0.1D, 0.0D, side.z * 0.1D);
        }
        for (int i = 0; i < 2; i++) {
            double dx = (this.random.nextDouble() - 0.5D) * 2.4D;
            double dy = (this.random.nextDouble() - 0.5D) * 2.8D;
            this.level().addParticle(ParticleTypes.PORTAL, c.x, c.y, c.z, side.x * dx, dy, side.z * dx);
        }
        if (this.random.nextInt(3) == 0) {
            double t = this.random.nextDouble() * Math.PI * 2.0D;
            double ex = Math.sin(t) * 0.6D * open;
            this.level().addParticle(ParticleTypes.REVERSE_PORTAL, c.x + side.x * ex, c.y + Math.cos(t) * 1.1D, c.z + side.z * ex,
                    0.0D, 0.0D, 0.0D);
        }
        if (isClosing() && this.random.nextBoolean()) {
            this.level().addParticle(ParticleTypes.REVERSE_PORTAL, c.x, c.y + (this.random.nextDouble() - 0.5D) * 2.0D, c.z,
                    (this.random.nextDouble() - 0.5D) * 0.2D, 0.0D, (this.random.nextDouble() - 0.5D) * 0.2D);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
