package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SafShutterBlock;
import com.marco.otherside.block.ServerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Saf's core, the boss of the round arena under her building: her big monitor hanging over the middle of a platform
 * ringed with lava. A player stepping onto the platform wakes her; she mocks them, shuts the arena's security shutters
 * and fires lasers from the ceiling, each marked on the floor for a moment before it strikes (three at a time once
 * she is down to half). She cannot be hurt directly. A laser striking next to one of her server racks overloads it:
 * the rack burns out, she takes the blow and drops down, dazed, where weapons can reach her for a few seconds. Beaten,
 * she does not die like a creature: she shuts down (her screen goes dark for good, as does the Saf upstairs), drops
 * her processor and opens the shutters. With nobody left in the arena she resets.
 */
public class SafCoreEntity extends SafEntity {

    public static final float MAX_HEALTH = 300.0F;
    /** What an overloaded server rack costs her. */
    public static final float OVERLOAD_DAMAGE = 30.0F;
    /** How high over the arena's floor she hangs while fighting. */
    public static final int HOVER = 10;
    /** The arena round her (platform and lava), and how far in a player must come to start the fight. */
    public static final double ARENA_RADIUS = 13.5D;
    public static final double START_RADIUS = 11.0D;
    /** How high over her the lasers come from (the ceiling). */
    public static final double CEILING = 7.5D;
    public static final int STUN_TICKS = 100;
    /** A laser is marked on the floor this long, then strikes for {@link #LASER_FIRE} ticks. */
    public static final int LASER_WARNING = 30;
    public static final int LASER_FIRE = 10;
    public static final float LASER_DAMAGE = 6.0F;
    public static final double LASER_RADIUS = 1.5D;
    /** A server rack this close (horizontally) to a strike burns out. */
    public static final double OVERLOAD_REACH = 2.0D;
    /** A burnt rack comes back after this long. */
    public static final int REBOOT_TICKS = 400;
    /** With nobody in the arena this long, the fight is over. */
    public static final int RESET_AFTER = 100;
    public static final int DYING_TICKS = 60;
    private static final int TAUNT_EVERY = 320;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.6F);

    /** The lasers on the way, for the client to draw: a list of {x, y, z, start} (start: the game time it was marked). */
    private static final EntityDataAccessor<CompoundTag> LASERS = SynchedEntityData.defineId(SafCoreEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            Component.translatable("entity.otherside.saf_core"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(true);

    @Nullable
    private Vec3 home;
    private float health = MAX_HEALTH;
    private boolean halfway;
    private int timer;
    private int attackTimer;
    private int tauntTimer;
    private int emptyTicks;
    private boolean checkedShutters;
    private final List<Laser> lasers = new ArrayList<>();
    private final Map<BlockPos, Integer> burnt = new HashMap<>();
    private final Set<UUID> fighters = new HashSet<>();

    private static final class Laser {
        final Vec3 at;
        final long start;
        int age;

        Laser(Vec3 at, long start) {
            this.at = at;
            this.start = start;
        }
    }

    public SafCoreEntity(EntityType<? extends SafCoreEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LASERS, new CompoundTag());
    }

    @Override
    public boolean isCore() {
        return true;
    }

    public float getHealth() {
        return this.health;
    }

    public boolean isFighting() {
        int state = this.getState();
        return state == STATE_BOOTING || state == STATE_FIGHT || state == STATE_STUNNED;
    }

    /** Where she hangs while fighting (her spot in the structure). */
    public Vec3 getHome() {
        if (this.home == null) {
            this.home = this.position();
        }
        return this.home;
    }

    /** The standing level of the arena's floor. */
    public double floorY() {
        return this.getHome().y - HOVER;
    }

    /** The lasers on the way (client): position on the floor and the game time each was marked. */
    public List<double[]> lasers() {
        List<double[]> out = new ArrayList<>();
        for (Tag t : this.entityData.get(LASERS).getList("L", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new double[]{c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), c.getLong("t")});
        }
        return out;
    }

    @Override
    protected AABB findArea(ServerLevel level) {
        Vec3 h = this.getHome();
        double r = ARENA_RADIUS + 1.5D;
        return new AABB(h.x - r, h.y - HOVER - 3.0D, h.z - r, h.x + r, h.y + CEILING + 1.0D, h.z + r);
    }

    /** Standing in the arena (round, over the platform and the lava) and able to fight. */
    public boolean inArena(Player player, double radius) {
        Vec3 h = this.getHome();
        double dx = player.getX() - h.x, dz = player.getZ() - h.z;
        return dx * dx + dz * dz <= radius * radius && player.getY() > this.floorY() - 3.0D && player.getY() < h.y + CEILING
                && player.isAlive() && !player.isSpectator() && !player.getAbilities().instabuild;
    }

    private List<ServerPlayer> playersIn(ServerLevel level, double radius) {
        return level.getEntitiesOfClass(ServerPlayer.class, this.getArea(), p -> this.inArena(p, radius));
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (!this.checkedShutters) {
            // back from the save (or new): whatever fight there was is over
            this.checkedShutters = true;
            this.setShutters(level, false);
        }
        this.tickLasers(level);
        this.tickBurnt(level);
        List<ServerPlayer> inside = this.playersIn(level, ARENA_RADIUS);
        if (this.tickCount % 10 == 0) {
            this.updateBossBar(level);
        }
        this.watchFighters(level, inside);
        int state = this.getState();
        if (state == STATE_OFF || state == STATE_ON) {
            this.moveToward(this.getHome(), 0.1D);
            if (!this.playersIn(level, START_RADIUS).isEmpty()) {
                this.start(level);
            }
            return;
        }
        if (state == STATE_DYING) {
            this.moveToward(this.getHome().subtract(0.0D, HOVER - 0.5D, 0.0D), 0.08D);
            if (this.tickCount % 3 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 6, 1.2D, 0.8D, 0.3D, 0.2D);
            }
            if (--this.timer <= 0) {
                this.finish(level);
            }
            return;
        }
        if (inside.isEmpty()) {
            if (++this.emptyTicks >= RESET_AFTER) {
                this.reset(level);
                return;
            }
        } else {
            this.emptyTicks = 0;
        }
        ServerPlayer target = this.nearest(inside);
        if (target != null) {
            this.face(target);
        }
        switch (state) {
            case STATE_BOOTING -> {
                this.moveToward(this.getHome(), 0.1D);
                if (--this.timer <= 0) {
                    this.setState(STATE_FIGHT);
                    this.say("boss_start");
                    this.setShutters(level, true);
                    this.attackTimer = 60;
                    this.tauntTimer = TAUNT_EVERY;
                }
            }
            case STATE_FIGHT -> {
                this.moveToward(this.getHome(), 0.12D);
                if (target != null && --this.attackTimer <= 0) {
                    this.attack(level, target);
                }
                if (--this.tauntTimer <= 0 && !this.isTalking()) {
                    this.tauntTimer = TAUNT_EVERY;
                    this.say("boss_taunt" + (1 + this.random.nextInt(4)));
                }
            }
            case STATE_STUNNED -> {
                // dazed: down to the platform, within reach of a sword
                this.moveToward(this.getHome().subtract(0.0D, HOVER - 1.0D, 0.0D), 0.35D);
                if (this.tickCount % 4 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 4, 1.2D, 0.8D, 0.3D, 0.15D);
                }
                if (--this.timer <= 0) {
                    this.setState(STATE_FIGHT);
                    this.say("boss_recover");
                    this.attackTimer = 50;
                    level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 1.2F);
                }
            }
            default -> {
            }
        }
    }

    public boolean isDying() {
        return this.getState() == STATE_DYING;
    }

    public void start(ServerLevel level) {
        this.setState(STATE_BOOTING);
        this.timer = BOOT_TICKS;
        this.health = MAX_HEALTH;
        this.halfway = false;
        this.emptyTicks = 0;
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 0.7F);
    }

    /** Fires at {@code target}: one laser on them, or (from half her health down) three, the other two close by. */
    private void attack(ServerLevel level, ServerPlayer target) {
        Vec3 at = new Vec3(target.getX(), this.floorY(), target.getZ());
        this.fireAt(level, at);
        if (this.halfway) {
            for (int i = 0; i < 2; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2.0D;
                double reach = 3.0D + this.random.nextDouble() * 3.0D;
                Vec3 side = at.add(Math.cos(angle) * reach, 0.0D, Math.sin(angle) * reach);
                Vec3 h = this.getHome();
                double dx = side.x - h.x, dz = side.z - h.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > ARENA_RADIUS - 1.0D) {
                    side = new Vec3(h.x + dx / d * (ARENA_RADIUS - 1.0D), side.y, h.z + dz / d * (ARENA_RADIUS - 1.0D));
                }
                this.fireAt(level, side);
            }
            this.attackTimer = 65;
        } else {
            this.attackTimer = 55;
        }
    }

    /** Marks a laser on the floor at {@code at}; it strikes {@link #LASER_WARNING} ticks later. */
    public void fireAt(ServerLevel level, Vec3 at) {
        this.lasers.add(new Laser(at, level.getGameTime()));
        this.syncLasers();
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.9F, 1.9F);
    }

    private void tickLasers(ServerLevel level) {
        boolean changed = false;
        for (Iterator<Laser> it = this.lasers.iterator(); it.hasNext(); ) {
            Laser laser = it.next();
            laser.age++;
            if (laser.age < LASER_WARNING && laser.age % 5 == 0) {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5.0D;
                    level.sendParticles(RED, laser.at.x + Math.cos(a) * LASER_RADIUS, laser.at.y + 0.1D, laser.at.z + Math.sin(a) * LASER_RADIUS, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (laser.age == LASER_WARNING) {
                this.strike(level, laser.at);
            }
            if (laser.age >= LASER_WARNING + LASER_FIRE) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            this.syncLasers();
        }
    }

    private void syncLasers() {
        ListTag list = new ListTag();
        for (Laser laser : this.lasers) {
            CompoundTag c = new CompoundTag();
            c.putDouble("x", laser.at.x);
            c.putDouble("y", laser.at.y);
            c.putDouble("z", laser.at.z);
            c.putLong("t", laser.start);
            list.add(c);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("L", list);
        this.entityData.set(LASERS, tag);
    }

    /** The laser hits the floor at {@code at}: whoever stands there is burnt, and a server rack next to it overloads. */
    public void strike(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.8F, 1.7F);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 0.3D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2D, at.z, 8, 0.5D, 0.1D, 0.5D, 0.0D);
        level.sendParticles(RED, at.x, at.y + 1.0D, at.z, 30, 0.6D, 1.0D, 0.6D, 0.0D);
        AABB hit = new AABB(at.x - LASER_RADIUS, at.y - 1.0D, at.z - LASER_RADIUS, at.x + LASER_RADIUS, at.y + 4.0D, at.z + LASER_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hit)) {
            double dx = victim.getX() - at.x, dz = victim.getZ() - at.z;
            if (dx * dx + dz * dz <= LASER_RADIUS * LASER_RADIUS) {
                victim.hurt(level.damageSources().indirectMagic(this, this), LASER_DAMAGE);
            }
        }
        // her own racks: the laser fries the ones next to it
        boolean overloaded = false;
        int reach = Mth.ceil(OVERLOAD_REACH);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = -1; y <= 4; y++) {
                    p.set(Mth.floor(at.x) + x, Mth.floor(at.y) + y, Mth.floor(at.z) + z);
                    double dx = p.getX() + 0.5D - at.x, dz = p.getZ() + 0.5D - at.z;
                    if (dx * dx + dz * dz > OVERLOAD_REACH * OVERLOAD_REACH) {
                        continue;
                    }
                    BlockState state = level.getBlockState(p);
                    if (state.getBlock() instanceof ServerBlock && !state.getValue(ServerBlock.BURNT)) {
                        level.setBlock(p, state.setValue(ServerBlock.BURNT, true), 3);
                        this.burnt.put(p.immutable(), REBOOT_TICKS);
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 12, 0.4D, 0.4D, 0.4D, 0.3D);
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + 0.5D, p.getY() + 1.0D, p.getZ() + 0.5D, 3, 0.2D, 0.1D, 0.2D, 0.02D);
                        overloaded = true;
                    }
                }
            }
        }
        if (overloaded && this.isFighting() && this.getState() != STATE_BOOTING) {
            this.overload(level);
        }
    }

    /** One of her racks burnt out: it hurts her, and she drops down dazed. */
    private void overload(ServerLevel level) {
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7F, 1.6F);
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 1.5F);
        boolean wasDazed = this.getState() == STATE_STUNNED;
        this.damage(level, OVERLOAD_DAMAGE);
        if (this.isFighting() && !wasDazed) {
            this.setState(STATE_STUNNED);
            this.timer = STUN_TICKS;
            this.say("boss_overload");
        }
    }

    private void tickBurnt(ServerLevel level) {
        for (Iterator<Map.Entry<BlockPos, Integer>> it = this.burnt.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left > 0) {
                entry.setValue(left);
                continue;
            }
            it.remove();
            this.reboot(level, entry.getKey());
        }
    }

    private void reboot(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ServerBlock && state.getValue(ServerBlock.BURNT)) {
            level.setBlock(pos, state.setValue(ServerBlock.BURNT, false), 3);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (source.getEntity() instanceof Player player && player.getAbilities().instabuild) {
            this.setShutters(level, false);
            this.bossEvent.removeAllPlayers();
            this.discard();
            return true;
        }
        if (this.getState() == STATE_STUNNED && source.getEntity() instanceof LivingEntity) {
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 0.6F, 1.6F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 8, 1.0D, 0.6D, 0.3D, 0.2D);
            this.damage(level, amount);
            return true;
        }
        if (this.getState() == STATE_FIGHT && source.getEntity() instanceof Player) {
            // her screen is out of reach and shielded: the hit glances off
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.4F);
            if (!this.isTalking() && this.random.nextInt(3) == 0) {
                this.say("boss_immune");
            }
        }
        return false;
    }

    private void damage(ServerLevel level, float amount) {
        this.health = Math.max(0.0F, this.health - amount);
        this.bossEvent.setProgress(this.health / MAX_HEALTH);
        if (this.health <= 0.0F) {
            this.die(level);
        } else if (!this.halfway && this.health <= MAX_HEALTH / 2.0F) {
            this.halfway = true;
            this.say("boss_halfway");
        }
    }

    /** Beaten: she glitches for a moment, then shuts down (see {@link #finish}). */
    private void die(ServerLevel level) {
        this.setState(STATE_DYING);
        this.timer = DYING_TICKS;
        this.lasers.clear();
        this.syncLasers();
        this.say("boss_shutdown");
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** Shut down for good: dark screen, her processor and experience dropped, shutters open, the Saf upstairs dark too. */
    private void finish(ServerLevel level) {
        this.bossEvent.removeAllPlayers();
        this.setShutters(level, false);
        this.shutDown(level);
        this.spawnAtLocation(new ItemStack(OtherSide.SAF_PROCESSOR.get()), 0.5F);
        ExperienceOrb.award(level, this.position().add(0.0D, 1.0D, 0.0D), 300);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.5D, this.getZ(), 20, 1.0D, 0.8D, 0.3D, 0.02D);
        for (SafEntity saf : level.getEntitiesOfClass(SafEntity.class, this.getBoundingBox().inflate(96.0D), s -> !s.isCore())) {
            saf.shutDown(level);
        }
    }

    /** Nobody left to fight: back to waiting, whole again, the shutters open and her racks rebooted. */
    private void reset(ServerLevel level) {
        this.setState(STATE_OFF);
        this.health = MAX_HEALTH;
        this.halfway = false;
        this.lasers.clear();
        this.syncLasers();
        this.bossEvent.removeAllPlayers();
        this.bossEvent.setProgress(1.0F);
        this.setShutters(level, false);
        for (BlockPos pos : this.burnt.keySet()) {
            this.reboot(level, pos);
        }
        this.burnt.clear();
        this.fighters.clear();
    }

    /** Closes (or opens) the security shutters round the arena. */
    public void setShutters(ServerLevel level, boolean closed) {
        AABB area = this.getArea().inflate(3.0D);
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(area.minX); x <= Mth.floor(area.maxX); x++) {
            for (int z = Mth.floor(area.minZ); z <= Mth.floor(area.maxZ); z++) {
                for (int y = Mth.floor(area.minY); y <= Mth.floor(area.maxY); y++) {
                    p.set(x, y, z);
                    if (!level.isLoaded(p)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(p);
                    if (state.getBlock() instanceof SafShutterBlock && state.getValue(SafShutterBlock.CLOSED) != closed) {
                        level.setBlock(p, state.setValue(SafShutterBlock.CLOSED, closed), 3);
                        any = true;
                    }
                }
            }
        }
        if (any) {
            Vec3 h = this.getHome();
            level.playSound(null, h.x, this.floorY() + 2.0D, h.z, closed ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.6F);
            if (closed) {
                level.playSound(null, h.x, this.floorY() + 2.0D, h.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8F, 0.5F);
            }
        }
    }

    /** Players who were fighting her and fell: she gloats. */
    private void watchFighters(ServerLevel level, List<ServerPlayer> inside) {
        for (ServerPlayer player : inside) {
            this.fighters.add(player.getUUID());
        }
        for (Iterator<UUID> it = this.fighters.iterator(); it.hasNext(); ) {
            Player player = level.getPlayerByUUID(it.next());
            if (player == null) {
                it.remove();
            } else if (player.isDeadOrDying()) {
                it.remove();
                if (this.isFighting()) {
                    this.say("boss_player_died");
                }
            }
        }
    }

    private void updateBossBar(ServerLevel level) {
        boolean show = this.isFighting() || this.isDying();
        for (ServerPlayer player : List.copyOf(this.bossEvent.getPlayers())) {
            if (!show || !this.getArea().inflate(4.0D).contains(player.position())) {
                this.bossEvent.removePlayer(player);
            }
        }
        if (show) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getArea())) {
                this.bossEvent.addPlayer(player);
            }
        }
    }

    @Nullable
    private ServerPlayer nearest(List<ServerPlayer> players) {
        ServerPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double d = player.distanceToSqr(this);
            if (d < bestD) {
                best = player;
                bestD = d;
            }
        }
        return best;
    }

    private void face(Player target) {
        double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 4.0F));
    }

    private void moveToward(Vec3 goal, double speed) {
        Vec3 to = goal.subtract(this.position());
        double length = to.length();
        if (length < 0.01D) {
            return;
        }
        Vec3 step = length <= speed ? to : to.scale(speed / length);
        this.setPos(this.position().add(step));
    }

    @Override
    public void sleep(ServerLevel level) {
        // the core never naps: she waits in the dark for the next challenger
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // her lasers reach all over the arena
        return this.getBoundingBox().inflate(ARENA_RADIUS + 2.0D, HOVER + 2.0D, ARENA_RADIUS + 2.0D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) {
            ListTag home = tag.getList("Home", Tag.TAG_DOUBLE);
            this.home = new Vec3(home.getDouble(0), home.getDouble(1), home.getDouble(2));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag home = new ListTag();
        Vec3 h = this.getHome();
        home.add(net.minecraft.nbt.DoubleTag.valueOf(h.x));
        home.add(net.minecraft.nbt.DoubleTag.valueOf(h.y));
        home.add(net.minecraft.nbt.DoubleTag.valueOf(h.z));
        tag.put("Home", home);
    }

    /** For tests: where she hangs, and the box of the arena round it. */
    public void setHome(Vec3 home) {
        this.home = home;
        this.setPos(home);
        this.setArea(this.findArea((ServerLevel) this.level()));
    }
}
