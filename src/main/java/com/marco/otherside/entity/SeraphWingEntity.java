package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The Seraph Wing (1.57.0): a pair of wings of violet light that the Little Angel calls up once his fight begins. It floats
 * beside him, out of reach (it cannot be hurt), and every few seconds turns one of its powers on his target:
 * <ul>
 *     <li><b>feather storm</b>: it sweeps back, then flings three fans of glowing feathers;</li>
 *     <li><b>crescents</b>: two great wing cuts, a white one and a violet one, that fly out as crescents of light;</li>
 *     <li><b>abyss</b>: a magic circle under the target, a dark violet vortex that drags everything to its middle and then
 *     bursts into a ring of feathers;</li>
 *     <li><b>wing beat</b>: it rises, folds, and slams down: a white flash and a shockwave that throws everyone back.</li>
 * </ul>
 * It fades away when the angel is gone (beaten, leaving, or removed).
 */
public class SeraphWingEntity extends Entity {

    public static final int STATE_IDLE = 0;
    public static final int STATE_FEATHERS = 1;
    public static final int STATE_CRESCENTS = 2;
    public static final int STATE_ABYSS = 3;
    public static final int STATE_BEAT = 4;
    public static final int STATE_GONE = 5;

    public static final int ENTRANCE = 30;
    public static final int FEATHERS_DURATION = 50;
    public static final int[] FEATHER_WAVES = {16, 26, 36};
    public static final int CRESCENTS_DURATION = 50;
    public static final int[] CRESCENT_CUTS = {18, 32};
    public static final int ABYSS_DURATION = 84;
    public static final int ABYSS_BURST = 62;
    public static final int BEAT_DURATION = 48;
    public static final int BEAT_SLAM = 20;
    public static final int FADE = 20;
    /** Ticks between its powers (and before the first). */
    public static final int COOLDOWN = 110;
    public static final int FIRST_COOLDOWN = 80;
    /** How far its shockwave reaches (blocks). */
    public static final double BEAT_RADIUS = 10.0D;
    public static final double ABYSS_RADIUS = 6.0D;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SeraphWingEntity.class, EntityDataSerializers.INT);
    private static final ParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55F, 0.35F, 1.0F), 1.5F);
    private static final ParticleOptions DEEP = new DustParticleOptions(new Vector3f(0.22F, 0.06F, 0.42F), 2.2F);
    private static final ParticleOptions PALE = new DustParticleOptions(new Vector3f(0.85F, 0.92F, 1.0F), 1.3F);
    private static final ParticleOptions FADE_TRAIL = new DustColorTransitionOptions(new Vector3f(0.95F, 0.95F, 1.0F), new Vector3f(0.45F, 0.25F, 1.0F), 1.4F);

    @Nullable
    private UUID owner;
    private int stateTicks;
    private int cooldown = FIRST_COOLDOWN;
    private int next = STATE_FEATHERS;
    /** Where the abyss opens (under the target as it was when the circle was drawn). */
    @Nullable
    private Vec3 abyssAt;
    private final List<Shot> shots = new ArrayList<>();

    public SeraphWingEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Calls a wing up beside {@code angel}. */
    public static SeraphWingEntity summon(ServerLevel level, LivingEntity angel) {
        SeraphWingEntity wing = OtherSide.SERAPH_WING.get().create(level);
        Vec3 at = angel.position().add(0.0D, angel.getBbHeight() + 2.5D, 0.0D);
        wing.moveTo(at.x, at.y, at.z, angel.getYRot(), 0.0F);
        wing.owner = angel.getUUID();
        level.addFreshEntity(wing);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.5F, 0.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2.0F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 1.5D, 0.8D, 1.5D, 0.12D);
        level.sendParticles(VIOLET, at.x, at.y, at.z, 30, 2.0D, 0.6D, 2.0D, 0.0D);
        return wing;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, STATE_IDLE);
    }

    public int getWingState() {
        return this.entityData.get(STATE);
    }

    /** Ticks since its current power began (counted on both sides). */
    public int getStateTicks() {
        return this.stateTicks;
    }

    /** Starts a power now (tests, demos). */
    public void forcePower(int state) {
        this.setWingState(state);
        this.cooldown = COOLDOWN;
    }

    private void setWingState(int state) {
        this.entityData.set(STATE, state);
        this.stateTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.stateTicks = 0;
        }
    }

    @Nullable
    public UUID getOwnerId() {
        return this.owner;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.owner = tag.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.stateTicks++;
        if (this.level().isClientSide) {
            this.clientTick();
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        this.tickShots(level);
        int state = this.getWingState();
        if (state == STATE_GONE) {
            this.setDeltaMovement(0.0D, 0.04D, 0.0D);
            this.move();
            if (this.stateTicks >= FADE) {
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 30, 1.5D, 0.6D, 1.5D, 0.08D);
                this.discard();
            }
            return;
        }
        LittleAngelEntity angel = this.owner == null ? null : level.getEntity(this.owner) instanceof LittleAngelEntity a ? a : null;
        if (angel == null || !angel.isAlive() || !angel.isAwake()) {
            this.setWingState(STATE_GONE);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.5F, 0.7F);
            return;
        }
        LivingEntity target = angel.getTarget();
        if (target != null && (!target.isAlive() || target.level() != level || !this.canHurt(target))) {
            target = null;
        }
        this.follow(angel, target);
        if (state == STATE_IDLE) {
            if (target != null && this.tickCount > ENTRANCE && --this.cooldown <= 0) {
                this.setWingState(this.next);
                // round the four powers in turn, sometimes skipping one
                this.next = this.next % 4 + 1;
                if (this.random.nextInt(4) == 0) {
                    this.next = this.next % 4 + 1;
                }
                this.cooldown = COOLDOWN;
            }
            return;
        }
        int t = this.stateTicks;
        switch (state) {
            case STATE_FEATHERS -> this.tickFeathers(level, t, angel, target);
            case STATE_CRESCENTS -> this.tickCrescents(level, t, angel, target);
            case STATE_ABYSS -> this.tickAbyss(level, t, angel, target);
            case STATE_BEAT -> this.tickBeat(level, t, angel);
            default -> this.setWingState(STATE_IDLE);
        }
    }

    /** It hangs above and to one side of the angel, turned toward his target, bobbing as it beats. */
    private void follow(LittleAngelEntity angel, @Nullable LivingEntity target) {
        Vec3 face = target != null ? target.position() : angel.position().add(angel.getLookAngle().scale(4.0D));
        Vec3 toFace = face.subtract(angel.position()).multiply(1.0D, 0.0D, 1.0D);
        Vec3 fwd = toFace.lengthSqr() > 1.0E-4D ? toFace.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 side = new Vec3(-fwd.z, 0.0D, fwd.x);
        double bob = Math.sin(this.tickCount * 0.12D) * 0.35D;
        // during the wing beat it rises higher before it slams
        double lift = this.getWingState() == STATE_BEAT && this.stateTicks < BEAT_SLAM ? this.stateTicks * 0.08D : 0.0D;
        Vec3 want = angel.position().add(side.scale(3.5D)).add(fwd.scale(-2.0D)).add(0.0D, angel.getBbHeight() + 2.2D + bob + lift, 0.0D);
        Vec3 to = want.subtract(this.position());
        this.setDeltaMovement(to.scale(0.12D));
        this.move();
        Vec3 look = face.add(0.0D, 1.0D, 0.0D).subtract(this.position());
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.rotLerp(0.25F, this.getYRot(), yaw));
    }

    private void move() {
        Vec3 v = this.getDeltaMovement();
        this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
    }

    // --- Feather storm: it sweeps back, then flings three fans of feathers
    private void tickFeathers(ServerLevel level, int t, LittleAngelEntity angel, @Nullable LivingEntity target) {
        if (t == 1) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 0.8F, 1.8F);
        }
        for (int wave = 0; wave < FEATHER_WAVES.length; wave++) {
            if (t == FEATHER_WAVES[wave] && target != null) {
                Vec3 from = this.position();
                Vec3 aim = target.getEyePosition().subtract(0.0D, 0.4D, 0.0D).subtract(from).normalize();
                int n = 7;
                for (int i = 0; i < n; i++) {
                    float spread = (i - (n - 1) / 2.0F) * 0.16F + (wave - 1) * 0.06F;
                    Vec3 start = from.add(aim.yRot(Mth.HALF_PI).scale((i - 3) * 0.55D));
                    this.shots.add(new Shot(start, aim.yRot(spread).scale(1.15D), 5.0F, Shot.FEATHER));
                }
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.6F, 1.5F + wave * 0.1F);
                level.sendParticles(PALE, this.getX(), this.getY(), this.getZ(), 14, 1.6D, 0.4D, 1.6D, 0.0D);
            }
        }
        if (t >= FEATHERS_DURATION) {
            this.setWingState(STATE_IDLE);
        }
    }

    // --- Crescents: two great cuts of the wing that fly out as crescents of light (white, then violet)
    private void tickCrescents(ServerLevel level, int t, LittleAngelEntity angel, @Nullable LivingEntity target) {
        for (int cut = 0; cut < CRESCENT_CUTS.length; cut++) {
            if (t == CRESCENT_CUTS[cut] - 8) {
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.0F, 0.5F);
            }
            if (t == CRESCENT_CUTS[cut] && target != null) {
                Vec3 from = this.position().add(0.0D, -0.6D, 0.0D);
                Vec3 aim = target.position().add(0.0D, 0.9D, 0.0D).subtract(from).normalize();
                this.shots.add(new Shot(from, aim.scale(0.95D), 9.0F, cut == 0 ? Shot.CRESCENT_WHITE : Shot.CRESCENT_VIOLET));
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.6F);
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.0F, 1.6F);
            }
        }
        if (t >= CRESCENTS_DURATION) {
            this.setWingState(STATE_IDLE);
        }
    }

    // --- Abyss: a magic circle, a vortex of dark light that drags everything in, a burst of feathers
    private void tickAbyss(ServerLevel level, int t, LittleAngelEntity angel, @Nullable LivingEntity target) {
        if (t == 1) {
            this.abyssAt = target != null ? target.position() : angel.position().add(angel.getLookAngle().scale(5.0D));
            level.playSound(null, this.abyssAt.x, this.abyssAt.y, this.abyssAt.z, SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        Vec3 c = this.abyssAt;
        if (c == null) {
            this.setWingState(STATE_IDLE);
            return;
        }
        double spin = t * 0.09D;
        if (t < ABYSS_BURST) {
            // the circle: two rings turning opposite ways, runes rising off them
            int dots = 28;
            if (t % 2 == 0) {
                for (int i = 0; i < dots; i++) {
                    double a = Math.PI * 2.0D * i / dots;
                    level.sendParticles(VIOLET, c.x + Math.cos(a + spin) * ABYSS_RADIUS, c.y + 0.1D, c.z + Math.sin(a + spin) * ABYSS_RADIUS, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    if (i % 2 == 0) {
                        level.sendParticles(PALE, c.x + Math.cos(-a - spin) * ABYSS_RADIUS * 0.62D, c.y + 0.1D, c.z + Math.sin(-a - spin) * ABYSS_RADIUS * 0.62D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    }
                }
                // a star drawn across it
                for (int k = 0; k < 5; k++) {
                    double a0 = spin * 0.5D + Math.PI * 2.0D * k / 5.0D;
                    double a1 = spin * 0.5D + Math.PI * 2.0D * (k + 2) / 5.0D;
                    double f = (t % 10) / 10.0D;
                    level.sendParticles(VIOLET, c.x + Mth.lerp(f, Math.cos(a0), Math.cos(a1)) * ABYSS_RADIUS, c.y + 0.1D,
                            c.z + Mth.lerp(f, Math.sin(a0), Math.sin(a1)) * ABYSS_RADIUS, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                level.sendParticles(ParticleTypes.ENCHANT, c.x, c.y + 0.6D, c.z, 6, ABYSS_RADIUS * 0.5D, 0.2D, ABYSS_RADIUS * 0.5D, 0.6D);
            }
            if (t >= 20) {
                // the vortex: a dark funnel turning ever faster, drawing in
                float grow = Math.min(1.0F, (t - 20) / 20.0F);
                for (int k = 0; k < 6; k++) {
                    double h = this.random.nextDouble() * 3.5D;
                    double r = (0.6D + h * 0.7D) * grow;
                    double a = spin * 3.0D + k * Math.PI / 3.0D + h;
                    level.sendParticles(k % 3 == 0 ? ParticleTypes.REVERSE_PORTAL : DEEP, c.x + Math.cos(a) * r, c.y + h, c.z + Math.sin(a) * r, 0,
                            -Math.sin(a) * 0.4D, 0.05D, Math.cos(a) * 0.4D, 1.0D);
                }
                if (t % 12 == 0) {
                    level.playSound(null, c.x, c.y, c.z, SoundEvents.PORTAL_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.5F + grow);
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(ABYSS_RADIUS, 3.0D, ABYSS_RADIUS), this::canHurt)) {
                    Vec3 in = c.subtract(e.position()).multiply(1.0D, 0.0D, 1.0D);
                    double d = in.length();
                    if (d < ABYSS_RADIUS && d > 0.3D) {
                        Vec3 pull = in.scale(1.0D / d).scale(0.09D * grow).add(new Vec3(-in.z, 0.0D, in.x).scale(0.04D * grow / d));
                        e.setDeltaMovement(e.getDeltaMovement().add(pull));
                        e.hurtMarked = true;
                    }
                }
            }
        } else if (t == ABYSS_BURST) {
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.0D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1.0D, c.z, 80, 0.5D, 1.0D, 0.5D, 0.6D);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 1.3F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 2.5F, 0.6F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.0D, 3.0D, 3.0D), this::canHurt)) {
                e.hurt(this.damage(angel), 10.0F);
                Vec3 out = e.position().subtract(c).multiply(1.0D, 0.0D, 1.0D);
                Vec3 dir = out.lengthSqr() > 1.0E-3D ? out.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 0.9D, 0.7D, dir.z * 0.9D));
                e.hurtMarked = true;
            }
            // and the feathers it was made of fly out every way
            int n = 16;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2.0D * i / n;
                Vec3 dir = new Vec3(Math.cos(a), 0.12D, Math.sin(a));
                this.shots.add(new Shot(c.add(0.0D, 1.0D, 0.0D).add(dir.scale(0.6D)), dir.scale(0.8D), 4.0F, Shot.FEATHER));
            }
        }
        if (t >= ABYSS_DURATION) {
            this.abyssAt = null;
            this.setWingState(STATE_IDLE);
        }
    }

    // --- Wing beat: it rises and folds, then slams down: a flash, and a shockwave rolling out over the ground
    private void tickBeat(ServerLevel level, int t, LittleAngelEntity angel) {
        if (t == 2) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.4F, 1.4F);
        }
        if (t < BEAT_SLAM && t % 3 == 0) {
            level.sendParticles(PALE, this.getX(), this.getY(), this.getZ(), 6, 2.0D, 1.0D, 2.0D, 0.02D);
        }
        if (t == BEAT_SLAM) {
            level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 3.0F, 0.6F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 2.5F, 0.5F);
        }
        if (t > BEAT_SLAM) {
            // the ring rolls out over the ground under the angel
            double r0 = (t - 1 - BEAT_SLAM) * 0.9D;
            double r1 = (t - BEAT_SLAM) * 0.9D;
            if (r0 < BEAT_RADIUS) {
                Vec3 c = angel.position();
                int n = (int) (12 + r1 * 5);
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2.0D * i / n;
                    level.sendParticles(i % 3 == 0 ? ParticleTypes.CLOUD : PALE, c.x + Math.cos(a) * r1, c.y + 0.2D, c.z + Math.sin(a) * r1, 1,
                            0.0D, 0.05D, 0.0D, 0.0D);
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r1 + 1.0D, 4.0D, r1 + 1.0D), this::canHurt)) {
                    Vec3 out = e.position().subtract(c).multiply(1.0D, 0.0D, 1.0D);
                    double d = out.length();
                    if (d >= r0 - 0.6D && d < r1 + 0.6D && Math.abs(e.getY() - c.y) < 3.5D) {
                        e.hurt(this.damage(angel), 7.0F);
                        Vec3 dir = d > 1.0E-3D ? out.scale(1.0D / d) : new Vec3(1.0D, 0.0D, 0.0D);
                        e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 1.3D, 0.5D, dir.z * 1.3D));
                        e.hurtMarked = true;
                    }
                }
            }
        }
        if (t >= BEAT_DURATION) {
            this.setWingState(STATE_IDLE);
        }
    }

    // --- Its feathers and crescents, flying straight until they hit something
    private void tickShots(ServerLevel level) {
        Iterator<Shot> it = this.shots.iterator();
        while (it.hasNext()) {
            Shot s = it.next();
            Vec3 next = s.pos.add(s.vel);
            var hit = level.clip(new ClipContext(s.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            boolean blocked = hit.getType() != HitResult.Type.MISS;
            if (blocked) {
                next = hit.getLocation();
            }
            boolean crescent = s.kind != Shot.FEATHER;
            if (crescent) {
                this.drawCrescent(level, s, next);
            } else {
                for (int i = 0; i < 2; i++) {
                    Vec3 p = s.pos.add(next.subtract(s.pos).scale(i / 2.0D));
                    level.sendParticles(FADE_TRAIL, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                level.sendParticles(ParticleTypes.END_ROD, next.x, next.y, next.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            double reach = crescent ? 1.8D : 0.6D;
            AABB sweep = new AABB(s.pos, next).inflate(reach, crescent ? 1.0D : reach, reach);
            boolean struck = false;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, sweep, this::canHurt)) {
                if (s.struck.contains(victim.getUUID())) {
                    continue;
                }
                s.struck.add(victim.getUUID());
                victim.hurt(this.damage(null), s.damage);
                if (crescent) {
                    Vec3 push = s.vel.normalize();
                    victim.setDeltaMovement(victim.getDeltaMovement().add(push.x * 0.6D, 0.25D, push.z * 0.6D));
                    victim.hurtMarked = true;
                } else {
                    struck = true;
                    break;
                }
            }
            s.pos = next;
            if (struck || blocked || --s.life <= 0) {
                level.sendParticles(crescent ? VIOLET : PALE, next.x, next.y, next.z, crescent ? 16 : 5, 0.4D, 0.4D, 0.4D, 0.0D);
                it.remove();
            }
        }
    }

    /** A crescent of light standing across the way it flies, its horns trailing back. */
    private void drawCrescent(ServerLevel level, Shot s, Vec3 at) {
        Vec3 fwd = s.vel.normalize();
        Vec3 side = new Vec3(-fwd.z, 0.0D, fwd.x).normalize();
        ParticleOptions edge = s.kind == Shot.CRESCENT_WHITE ? PALE : VIOLET;
        int n = 13;
        for (int i = 0; i < n; i++) {
            double u = (i / (double) (n - 1)) * 2.0D - 1.0D; // -1..1 along the arc
            double back = (1.0D - Math.sqrt(1.0D - u * u)) * 1.4D;
            Vec3 p = at.add(side.scale(u * 2.2D)).subtract(fwd.scale(back)).add(0.0D, u * 0.35D, 0.0D);
            level.sendParticles(edge, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            if (i % 3 == 0) {
                level.sendParticles(s.kind == Shot.CRESCENT_WHITE ? ParticleTypes.END_ROD : ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private DamageSource damage(@Nullable LittleAngelEntity angel) {
        Entity owner = angel;
        if (owner == null && this.owner != null && this.level() instanceof ServerLevel level) {
            owner = level.getEntity(this.owner);
        }
        return this.damageSources().indirectMagic(this, owner);
    }

    private boolean canHurt(LivingEntity e) {
        if (!e.isAlive() || e instanceof LittleAngelEntity || (this.owner != null && this.owner.equals(e.getUUID()))) {
            return false;
        }
        // (the abilities, not isCreative: the GameTests' stand-in players always call themselves creative)
        return !(e instanceof Player p && (p.getAbilities().instabuild || p.isSpectator()));
    }

    /** Its glow: motes of light drifting off the feathers. */
    private void clientTick() {
        Level level = this.level();
        int state = this.getWingState();
        if (state == STATE_GONE) {
            return;
        }
        if (this.random.nextInt(2) == 0) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 0.5D + this.random.nextDouble() * 2.6D;
            level.addParticle(this.random.nextInt(3) == 0 ? ParticleTypes.END_ROD : VIOLET,
                    this.getX() + Math.cos(a) * r, this.getY() - this.random.nextDouble() * 1.4D, this.getZ() + Math.sin(a) * r * 0.3D,
                    0.0D, -0.02D, 0.0D);
        }
        if (this.tickCount < ENTRANCE && this.tickCount % 2 == 0) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(),
                        (this.random.nextDouble() - 0.5D) * 0.4D, (this.random.nextDouble() - 0.3D) * 0.3D, (this.random.nextDouble() - 0.5D) * 0.4D);
            }
        }
        if (state == STATE_ABYSS && this.stateTicks < ABYSS_BURST) {
            level.addParticle(ParticleTypes.WITCH, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    /** A feather or a crescent of light. */
    private static final class Shot {
        static final int FEATHER = 0;
        static final int CRESCENT_WHITE = 1;
        static final int CRESCENT_VIOLET = 2;
        Vec3 pos;
        final Vec3 vel;
        final float damage;
        final int kind;
        final List<UUID> struck = new ArrayList<>();
        int life;

        Shot(Vec3 pos, Vec3 vel, float damage, int kind) {
            this.pos = pos;
            this.vel = vel;
            this.damage = damage;
            this.kind = kind;
            this.life = kind == FEATHER ? 36 : 28;
        }
    }
}
