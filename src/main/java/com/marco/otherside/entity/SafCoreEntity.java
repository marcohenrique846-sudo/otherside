package com.marco.otherside.entity;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.SafShutterBlock;
import com.marco.otherside.block.ServerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Saf's core, the boss of the round arena under her building: her big monitor hanging over the middle of a platform
 * ringed with lava, turning to watch whoever she fights. A player stepping onto the platform wakes her; she mocks them,
 * shuts the arena's security shutters and drops the bridge into the lava, and from then on nobody can place or break a
 * block in there (see {@link SafFight}). She takes turns between her attacks:
 * <ul>
 *     <li>lasers from the ceiling, each marked on the floor for a moment before it strikes, four in a row (seven
 *     once she is down to half);</li>
 *     <li>a sweeping beam along the floor round the platform, to be jumped (three arms from half her health);</li>
 *     <li>rings of fire spreading out from the middle, to be jumped too (two, three from half).</li>
 * </ul>
 * From half her health she also fires lasers at you while the beam or the rings are under way.
 * She cannot be hurt directly. Her server racks are shielded, except while her lasers are firing: a laser striking
 * next to an unshielded rack overloads it, she takes the blow and drops down, dazed, within reach. Then each blow is
 * timed on a bar (as in Undertale, see the client's {@code SafFightClient}): the closer to the middle, the harder it
 * hits. Beaten, she does not die like a creature: she shuts down (her screen goes dark for good, as does the Saf
 * upstairs), drops her processor, opens the shutters and the bridge comes back. With nobody left she resets.
 */
public class SafCoreEntity extends SafEntity {

    public static final float MAX_HEALTH = 450.0F;
    /** What an overloaded server rack costs her. */
    public static final float OVERLOAD_DAMAGE = 30.0F;
    /** How high over the arena's floor she hangs while fighting. */
    public static final int HOVER = 10;
    /** The platform, the arena round her (platform and lava), and how far in a player must come to start the fight. */
    public static final double PLATFORM_RADIUS = 20.0D;
    public static final double ARENA_RADIUS = 27.0D;
    public static final double START_RADIUS = 19.0D;
    /** How high over her the lasers come from (the ceiling). */
    public static final double CEILING = 7.5D;
    public static final int STUN_TICKS = 110;
    /** A laser is marked on the floor this long, then strikes for {@link #LASER_FIRE} ticks. */
    public static final int LASER_WARNING = 24;
    public static final int LASER_FIRE = 10;
    public static final float LASER_DAMAGE = 8.0F;
    public static final double LASER_RADIUS = 1.5D;
    /** A volley: this many lasers this many ticks apart (and from half her health). */
    public static final int VOLLEY = 4;
    public static final int VOLLEY_GAP = 8;
    public static final int VOLLEY_HALF = 7;
    public static final int VOLLEY_GAP_HALF = 5;
    /** Her racks stay unshielded this long after a laser is marked. */
    public static final int SHIELD_DOWN = LASER_WARNING + LASER_FIRE + 30;
    /** A server rack this close (horizontally) to a strike burns out. */
    public static final double OVERLOAD_REACH = 2.0D;
    /** A burnt rack comes back after this long. */
    public static final int REBOOT_TICKS = 400;
    /** The sweeping beam: shown this long, then one turn in this long (and from half her health). */
    public static final int SWEEP_WARNING = 25;
    public static final int SWEEP_TICKS = 75;
    public static final int SWEEP_TICKS_HALF = 55;
    public static final float SWEEP_DAMAGE = 7.0F;
    /** The ring of fire: charged this long, then spreading this fast (blocks a tick); the second ring this much later. */
    public static final int PULSE_WARNING = 20;
    public static final double PULSE_SPEED = 0.3D;
    public static final int PULSE_GAP = 16;
    public static final float PULSE_DAMAGE = 7.0F;
    /** Above the floor by this much, the beam and the ring pass under you. */
    public static final double JUMP_CLEAR = 0.55D;
    /** From half her health she also fires a laser at you this often during the beam and the ring. */
    public static final int CROSSFIRE_EVERY = 30;
    /** Her rest between attacks (and from half her health). */
    public static final int REST = 25;
    public static final int REST_HALF = 12;
    public static final int ATTACK_NONE = 0;
    public static final int ATTACK_SWEEP = 1;
    public static final int ATTACK_PULSE = 2;
    /** With nobody in the arena this long, the fight is over. */
    public static final int RESET_AFTER = 100;
    public static final int DYING_TICKS = 60;
    /** The bridge falls in this long after the fight starts (after her opening taunt). */
    public static final int BRIDGE_DELAY = 50;
    /** Blows timed on the bar: one every this many ticks per player, from this close. */
    public static final int STRIKE_COOLDOWN = 10;
    public static final double STRIKE_REACH = 7.0D;
    private static final int TAUNT_EVERY = 320;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.6F);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.45F, 0.05F), 1.4F);

    /** The fights going on, for {@link SafFight} to lock the arenas' blocks. */
    private static final Set<SafCoreEntity> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());

    /** The lasers on the way, for the client to draw: a list of {x, y, z, start} (start: the game time it was marked). */
    private static final EntityDataAccessor<CompoundTag> LASERS = SynchedEntityData.defineId(SafCoreEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** The beam or ring under way: {k: kind, t: start, a: angle, n: arms or rings, s: turning way, d: length of a turn}. */
    private static final EntityDataAccessor<CompoundTag> ATTACK = SynchedEntityData.defineId(SafCoreEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Her racks (for the client to draw their shields), and whether the shields are up. */
    private static final EntityDataAccessor<CompoundTag> RACKS = SynchedEntityData.defineId(SafCoreEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> SHIELDS = SynchedEntityData.defineId(SafCoreEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            Component.translatable("entity.otherside.saf_core"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10
    ).setDarkenScreen(true);

    @Nullable
    private Vec3 home;
    private float health = MAX_HEALTH;
    private boolean halfway;
    private int timer;
    private int attackTimer;
    private int attackStep;
    private int tauntTimer;
    private int emptyTicks;
    private int shieldTimer;
    private int volleyLeft;
    private int volleyTimer;
    private boolean checkedShutters;
    private final List<Laser> lasers = new ArrayList<>();
    private final Map<BlockPos, Integer> burnt = new HashMap<>();
    private final Set<UUID> fighters = new HashSet<>();
    private final Map<UUID, Long> lastStrike = new HashMap<>();
    private final Map<UUID, Long> lastHit = new HashMap<>();
    /** The bridge over the lava, taken away while she fights (to be put back), and its blocks still falling. */
    private final List<Map.Entry<BlockPos, BlockState>> bridge = new ArrayList<>();
    private int bridgeFallen;
    private int bridgeTimer;
    /** For the demo: she starts no attack of her own. */
    private boolean quiet;
    private final List<FallingBlockEntity> falling = new ArrayList<>();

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
        builder.define(ATTACK, new CompoundTag());
        builder.define(RACKS, new CompoundTag());
        builder.define(SHIELDS, true);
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

    public boolean isHalfway() {
        return this.halfway;
    }

    /** Whether her racks are shielded (only her lasers take the shields down). */
    public boolean shieldsUp() {
        return this.entityData.get(SHIELDS);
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

    /** The beam or ring under way (client and server): see {@link #ATTACK}; empty when none. */
    public CompoundTag attack() {
        return this.entityData.get(ATTACK);
    }

    /** Her racks' blocks (client: for their shields). */
    public List<BlockPos> racks() {
        List<BlockPos> out = new ArrayList<>();
        for (long l : this.entityData.get(RACKS).getLongArray("R")) {
            out.add(BlockPos.of(l));
        }
        return out;
    }

    /** The angle of the sweeping beam's first arm {@code age} ticks into it (radians, round the middle from +x to +z). */
    public static double sweepAngle(CompoundTag attack, float age) {
        float turn = Math.max(0.0F, age - SWEEP_WARNING) / attack.getInt("d");
        return attack.getDouble("a") + attack.getInt("s") * turn * Math.PI * 2.0D;
    }

    /** The radius of ring {@code i} of the ring of fire {@code age} ticks into it (negative: not out yet). */
    public static double pulseRadius(float age, int i) {
        return 1.0D + PULSE_SPEED * (age - PULSE_WARNING - i * PULSE_GAP);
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

    /** Whether a fight of hers keeps {@code player} from building at {@code pos} (in the arena, or standing in it). */
    public static boolean locks(Level level, Player player, BlockPos pos) {
        if (player.getAbilities().instabuild) {
            return false;
        }
        for (SafCoreEntity core : List.copyOf(ACTIVE)) {
            if (core.level() == level && !core.isRemoved() && core.isFighting()
                    && (core.getArea().contains(Vec3.atCenterOf(pos)) || core.inArena(player, ARENA_RADIUS))) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (!this.checkedShutters) {
            // back from the save (or new): whatever fight there was is over
            this.checkedShutters = true;
            this.setShutters(level, false);
            this.restoreBridge(level);
            this.findRacks(level);
        }
        this.tickLasers(level);
        this.tickBurnt(level);
        this.tickBridge(level);
        if (this.shieldTimer > 0 && --this.shieldTimer == 0) {
            this.setShields(level, true);
        }
        List<ServerPlayer> inside = this.playersIn(level, ARENA_RADIUS);
        if (this.tickCount % 10 == 0) {
            this.updateBossBar(level);
        }
        this.watchFighters(level, inside);
        int state = this.getState();
        if (state == STATE_OFF || state == STATE_ON) {
            this.moveToward(this.getHome(), 0.1D);
            ServerPlayer near = this.nearest(this.playersIn(level, ARENA_RADIUS + 2.0D));
            if (near != null) {
                this.face(near, 3.0F);
            }
            if (!this.playersIn(level, START_RADIUS).isEmpty()) {
                this.start(level);
            }
            return;
        }
        if (state == STATE_DYING) {
            this.moveToward(this.getHome().subtract(0.0D, HOVER - 0.5D, 0.0D), 0.08D);
            this.setXRot(Mth.approach(this.getXRot(), 25.0F, 1.0F));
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
            // she watches you: turns and tilts her screen your way
            this.face(target, state == STATE_STUNNED ? 2.0F : 10.0F);
        }
        switch (state) {
            case STATE_BOOTING -> {
                this.moveToward(this.getHome(), 0.1D);
                if (--this.timer <= 0) {
                    this.setState(STATE_FIGHT);
                    this.say("boss_start");
                    this.setShutters(level, true);
                    this.bridgeTimer = BRIDGE_DELAY;
                    this.attackTimer = 60;
                    this.tauntTimer = TAUNT_EVERY;
                }
            }
            case STATE_FIGHT -> {
                this.moveToward(this.getHome(), 0.12D);
                if (this.bridgeTimer > 0 && --this.bridgeTimer == 0) {
                    this.collapseBridge(level);
                }
                this.fight(level, target, inside);
                if (--this.tauntTimer <= 0 && !this.isTalking()) {
                    this.tauntTimer = TAUNT_EVERY;
                    this.say("boss_taunt" + (1 + this.random.nextInt(4)));
                }
                if (this.tickCount % 5 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 2, 1.6D, 1.0D, 0.4D, 0.05D);
                }
            }
            case STATE_STUNNED -> {
                // dazed: down to the platform, within reach of a sword
                this.moveToward(this.getHome().subtract(0.0D, HOVER - 1.0D, 0.0D), 0.35D);
                if (this.tickCount % 4 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 4, 1.2D, 0.8D, 0.3D, 0.15D);
                    level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.6D, this.getZ(), 2, 1.0D, 0.1D, 0.3D, 0.02D);
                }
                if (--this.timer <= 0) {
                    this.setState(STATE_FIGHT);
                    this.say("boss_recover");
                    this.attackTimer = 40;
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
        this.attackStep = 0;
        this.bossEvent.setColor(BossEvent.BossBarColor.GREEN);
        this.findRacks(level);
        ACTIVE.add(this);
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 0.7F);
    }

    // ---------------------------------------------------------------------
    // Her attacks
    // ---------------------------------------------------------------------

    /** Her turn: carries on with the attack under way, or starts the next one (lasers, beam, lasers, ring...). */
    private void fight(ServerLevel level, @Nullable ServerPlayer target, List<ServerPlayer> inside) {
        CompoundTag attack = this.attack();
        if (!attack.isEmpty()) {
            long age = level.getGameTime() - attack.getLong("t");
            if (this.halfway && target != null && age > 0 && age % CROSSFIRE_EVERY == 0) {
                // crossfire: a laser at you while you are busy jumping
                this.fireAt(level, this.clampToArena(new Vec3(target.getX(), this.floorY(), target.getZ())));
            }
            if (!this.tickAttack(level, attack, inside)) {
                this.entityData.set(ATTACK, new CompoundTag());
                this.attackTimer = this.halfway ? REST_HALF : REST;
            }
            return;
        }
        if (this.volleyLeft > 0) {
            if (target != null && --this.volleyTimer <= 0) {
                this.volleyLeft--;
                this.volleyTimer = this.halfway ? VOLLEY_GAP_HALF : VOLLEY_GAP;
                // a little ahead of where they are going
                Vec3 lead = target.getDeltaMovement().multiply(6.0D, 0.0D, 6.0D);
                this.fireAt(level, this.clampToArena(new Vec3(target.getX() + lead.x, this.floorY(), target.getZ() + lead.z)));
                if (this.volleyLeft == 0) {
                    this.attackTimer = (this.halfway ? REST_HALF : REST) + LASER_WARNING;
                }
            }
            return;
        }
        if (target == null || --this.attackTimer > 0 || this.quiet) {
            return;
        }
        switch (this.attackStep++ % 4) {
            case 1 -> this.startSweep(level);
            case 3 -> this.startPulse(level);
            default -> {
                this.volleyLeft = this.halfway ? VOLLEY_HALF : VOLLEY;
                this.volleyTimer = 0;
            }
        }
    }

    private Vec3 clampToArena(Vec3 at) {
        Vec3 h = this.getHome();
        double dx = at.x - h.x, dz = at.z - h.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        double max = PLATFORM_RADIUS - 0.5D;
        return d <= max ? at : new Vec3(h.x + dx / d * max, at.y, h.z + dz / d * max);
    }

    /** The beam along the floor: starts (shown) pointing away from the doorway's side, then turns once round the platform. */
    public void startSweep(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        attack.putInt("k", ATTACK_SWEEP);
        attack.putLong("t", level.getGameTime());
        attack.putDouble("a", this.random.nextDouble() * Math.PI * 2.0D);
        attack.putInt("n", this.halfway ? 3 : 1);
        attack.putInt("s", this.random.nextBoolean() ? 1 : -1);
        attack.putInt("d", this.halfway ? SWEEP_TICKS_HALF : SWEEP_TICKS);
        this.entityData.set(ATTACK, attack);
        this.say("boss_sweep");
        level.playSound(null, this.getX(), this.floorY() + 1.0D, this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 1.8F);
    }

    /** The ring of fire: she charges for a moment, then it spreads out from under her. */
    public void startPulse(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        attack.putInt("k", ATTACK_PULSE);
        attack.putLong("t", level.getGameTime());
        attack.putInt("n", this.halfway ? 3 : 2);
        this.entityData.set(ATTACK, attack);
        this.say("boss_pulse");
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.2F, 1.4F);
    }

    /** One tick of the beam or the ring; false once it is over. */
    private boolean tickAttack(ServerLevel level, CompoundTag attack, List<ServerPlayer> inside) {
        long age = level.getGameTime() - attack.getLong("t");
        Vec3 h = this.getHome();
        double floor = this.floorY();
        int n = attack.getInt("n");
        if (attack.getInt("k") == ATTACK_SWEEP) {
            if (age >= SWEEP_WARNING + attack.getInt("d")) {
                return false;
            }
            if (age < SWEEP_WARNING) {
                return true;
            }
            if (age == SWEEP_WARNING) {
                level.playSound(null, h.x, floor + 1.0D, h.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.5F, 0.6F);
            }
            double now = sweepAngle(attack, age), before = sweepAngle(attack, age - 1);
            for (int arm = 0; arm < n; arm++) {
                double offset = arm * Math.PI * 2.0D / n;
                double a = now + offset;
                // sparks where it meets the floor's edge
                double r = PLATFORM_RADIUS * (0.3D + this.random.nextDouble() * 0.7D);
                level.sendParticles(ParticleTypes.LAVA, h.x + Math.cos(a) * r, floor + 0.2D, h.z + Math.sin(a) * r, 1, 0.1D, 0.0D, 0.1D, 0.0D);
                for (ServerPlayer player : inside) {
                    if (this.sweptOver(player, before + offset, a) && player.getY() - floor < JUMP_CLEAR) {
                        this.burn(level, player, SWEEP_DAMAGE);
                    }
                }
            }
            if (age % 4 == 0) {
                level.playSound(null, h.x, floor + 1.0D, h.z, SoundEvents.BLAZE_BURN, SoundSource.HOSTILE, 0.6F, 1.6F);
            }
            return true;
        }
        // the ring of fire
        if (age < PULSE_WARNING) {
            if (age % 2 == 0) {
                // the charge: sparks pulled in under her
                for (int i = 0; i < 6; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0D;
                    level.sendParticles(ORANGE, h.x + Math.cos(a) * 3.0D, floor + 0.3D, h.z + Math.sin(a) * 3.0D, 0,
                            -Math.cos(a), 0.0D, -Math.sin(a), 0.15D);
                }
            }
            return true;
        }
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double now = pulseRadius(age, i), before = pulseRadius(age - 1, i);
            if (now < 1.0D || before > PLATFORM_RADIUS + 1.0D) {
                any |= now < 1.0D;
                continue;
            }
            any = true;
            if (Math.abs(now - 1.0D) < PULSE_SPEED) {
                level.playSound(null, h.x, floor + 1.0D, h.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.8F, 1.7F);
            }
            if (age % 2 == 0) {
                int points = (int) (now * 5.0D) + 6;
                for (int p = 0; p < points; p++) {
                    double a = p * Math.PI * 2.0D / points;
                    level.sendParticles(ParticleTypes.FLAME, h.x + Math.cos(a) * now, floor + 0.3D, h.z + Math.sin(a) * now, 1, 0.0D, 0.15D, 0.0D, 0.01D);
                }
            }
            for (ServerPlayer player : inside) {
                double dx = player.getX() - h.x, dz = player.getZ() - h.z;
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r >= before - 0.35D && r <= now + 0.35D && player.getY() - floor < JUMP_CLEAR) {
                    this.burn(level, player, PULSE_DAMAGE);
                }
            }
        }
        return any;
    }

    /** Whether the beam turning from {@code before} to {@code now} passed over (or is on) the player. */
    private boolean sweptOver(Player player, double before, double now) {
        Vec3 h = this.getHome();
        double dx = player.getX() - h.x, dz = player.getZ() - h.z;
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > PLATFORM_RADIUS + 0.6D) {
            return false;
        }
        if (r < 0.6D) {
            return true; // right under her: the beam's root
        }
        double phi = Math.atan2(dz, dx);
        double step = Mth.wrapDegrees((now - before) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        double fromBefore = Mth.wrapDegrees((phi - before) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        double width = 0.4D / r;
        if (step >= 0.0D) {
            return fromBefore >= -width && fromBefore <= step + width;
        }
        return fromBefore <= width && fromBefore >= step - width;
    }

    private void burn(ServerLevel level, ServerPlayer player, float damage) {
        long now = level.getGameTime();
        Long last = this.lastHit.get(player.getUUID());
        if (last != null && now - last < 10L) {
            return;
        }
        this.lastHit.put(player.getUUID(), now);
        if (player.hurt(level.damageSources().indirectMagic(this, this), damage)) {
            player.setRemainingFireTicks(Math.max(player.getRemainingFireTicks(), 40));
            player.push(0.0D, 0.35D, 0.0D);
            player.hurtMarked = true;
        }
    }

    /** Marks a laser on the floor at {@code at}; it strikes {@link #LASER_WARNING} ticks later. Her racks' shields drop meanwhile. */
    public void fireAt(ServerLevel level, Vec3 at) {
        this.lasers.add(new Laser(at, level.getGameTime()));
        this.syncLasers();
        this.setShields(level, false);
        this.shieldTimer = SHIELD_DOWN;
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.9F, 1.9F);
    }

    private void setShields(ServerLevel level, boolean up) {
        if (this.shieldsUp() == up) {
            return;
        }
        this.entityData.set(SHIELDS, up);
        for (BlockPos rack : this.racks()) {
            level.sendParticles(up ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, rack.getX() + 0.5D, rack.getY() + 0.5D, rack.getZ() + 0.5D,
                    6, 0.45D, 0.45D, 0.45D, 0.02D);
        }
        Vec3 h = this.getHome();
        level.playSound(null, h.x, this.floorY() + 1.0D, h.z, up ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.8F, 2.0F);
    }

    /** Finds her racks on the platform (once), for the client to draw their shields. */
    private void findRacks(ServerLevel level) {
        Vec3 h = this.getHome();
        int reach = Mth.ceil(PLATFORM_RADIUS);
        int floor = Mth.floor(this.floorY());
        List<Long> found = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = 0; y < 4; y++) {
                    p.set(Mth.floor(h.x) + x, floor + y, Mth.floor(h.z) + z);
                    if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof ServerBlock) {
                        found.add(p.asLong());
                    }
                }
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.putLongArray("R", found);
        this.entityData.set(RACKS, tag);
    }

    private void tickLasers(ServerLevel level) {
        boolean changed = false;
        // strikes wait until the loop is done: one can beat her, and dying clears the list
        List<Vec3> strikes = new ArrayList<>();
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
                strikes.add(laser.at);
            }
            if (laser.age >= LASER_WARNING + LASER_FIRE) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            this.syncLasers();
        }
        for (Vec3 at : strikes) {
            if (this.getState() == STATE_DYING) {
                break;
            }
            this.strike(level, at);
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

    /** The laser hits the floor at {@code at}: whoever stands there is burnt, and an unshielded server rack next to it overloads. */
    public void strike(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.8F, 1.7F);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 0.3D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2D, at.z, 8, 0.5D, 0.1D, 0.5D, 0.0D);
        level.sendParticles(RED, at.x, at.y + 1.0D, at.z, 30, 0.6D, 1.0D, 0.6D, 0.0D);
        // a shock wave of embers along the floor
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0D;
            level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.15D, at.z, 0, Math.cos(a), 0.05D, Math.sin(a), 0.25D);
        }
        AABB hit = new AABB(at.x - LASER_RADIUS, at.y - 1.0D, at.z - LASER_RADIUS, at.x + LASER_RADIUS, at.y + 4.0D, at.z + LASER_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hit)) {
            double dx = victim.getX() - at.x, dz = victim.getZ() - at.z;
            if (dx * dx + dz * dz <= LASER_RADIUS * LASER_RADIUS) {
                victim.hurt(level.damageSources().indirectMagic(this, this), LASER_DAMAGE);
            }
        }
        // her own racks: the laser fries the ones next to it, unless they are shielded
        boolean overloaded = false;
        boolean shielded = false;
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
                    if (!(state.getBlock() instanceof ServerBlock) || state.getValue(ServerBlock.BURNT)) {
                        continue;
                    }
                    if (this.shieldsUp()) {
                        shielded = true;
                        continue;
                    }
                    level.setBlock(p, state.setValue(ServerBlock.BURNT, true), 3);
                    this.burnt.put(p.immutable(), REBOOT_TICKS);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 12, 0.4D, 0.4D, 0.4D, 0.3D);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + 0.5D, p.getY() + 1.0D, p.getZ() + 0.5D, 3, 0.2D, 0.1D, 0.2D, 0.02D);
                    overloaded = true;
                }
            }
        }
        if (shielded) {
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.5D, at.z, 10, 0.8D, 0.8D, 0.8D, 0.05D);
            level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        if (overloaded && this.isFighting() && this.getState() != STATE_BOOTING) {
            this.overload(level);
        }
    }

    /** One of her racks burnt out: it hurts her, and she drops down dazed (whatever she was doing stops). */
    private void overload(ServerLevel level) {
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7F, 1.6F);
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 1.5F);
        boolean wasDazed = this.getState() == STATE_STUNNED;
        this.damage(level, OVERLOAD_DAMAGE);
        if (this.isFighting() && !wasDazed) {
            this.setState(STATE_STUNNED);
            this.timer = STUN_TICKS;
            this.volleyLeft = 0;
            this.entityData.set(ATTACK, new CompoundTag());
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

    // ---------------------------------------------------------------------
    // The bridge
    // ---------------------------------------------------------------------

    /** The bridge over the lava (blocks at the platform's level with lava under them) cracks and falls in, from the doorway's end. */
    private void collapseBridge(ServerLevel level) {
        if (!this.bridge.isEmpty()) {
            return;
        }
        Vec3 h = this.getHome();
        int y = Mth.floor(this.floorY()) - 1;
        int reach = Mth.ceil(ARENA_RADIUS);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                p.set(Mth.floor(h.x) + x, y, Mth.floor(h.z) + z);
                double dx = p.getX() + 0.5D - h.x, dz = p.getZ() + 0.5D - h.z;
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r <= PLATFORM_RADIUS || r > ARENA_RADIUS + 0.5D || !level.isLoaded(p)) {
                    continue;
                }
                BlockState state = level.getBlockState(p);
                if (!state.isAir() && state.getFluidState().isEmpty() && level.getFluidState(p.below()).is(Fluids.LAVA)) {
                    this.bridge.add(Map.entry(p.immutable(), state));
                }
            }
        }
        // the far end first
        this.bridge.sort(Comparator.comparingDouble((Map.Entry<BlockPos, BlockState> e) -> -e.getKey().distToCenterSqr(h.x, e.getKey().getY() + 0.5D, h.z)));
        this.bridgeFallen = 0;
        if (!this.bridge.isEmpty()) {
            this.say("boss_bridge");
        }
    }

    private void tickBridge(ServerLevel level) {
        if (this.bridgeFallen < this.bridge.size() && this.getState() != STATE_OFF && this.tickCount % 3 == 0) {
            // three blocks at a time
            for (int i = 0; i < 3 && this.bridgeFallen < this.bridge.size(); i++) {
                BlockPos pos = this.bridge.get(this.bridgeFallen++).getKey();
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) {
                    continue;
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                        12, 0.3D, 0.2D, 0.3D, 0.1D);
                FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
                block.dropItem = false;
                this.falling.add(block);
                level.playSound(null, pos, SoundEvents.DEEPSLATE_BRICKS_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
        }
        for (Iterator<FallingBlockEntity> it = this.falling.iterator(); it.hasNext(); ) {
            FallingBlockEntity block = it.next();
            if (block.isRemoved()) {
                it.remove();
            } else if (block.getY() < this.floorY() - 1.25D || block.tickCount > 40) {
                // swallowed by the lava
                level.sendParticles(ParticleTypes.LAVA, block.getX(), block.getY() + 0.5D, block.getZ(), 6, 0.3D, 0.1D, 0.3D, 0.0D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, block.getX(), block.getY() + 0.8D, block.getZ(), 3, 0.3D, 0.1D, 0.3D, 0.02D);
                level.playSound(null, block.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
                block.discard();
                it.remove();
            }
        }
    }

    /** The bridge back as it was (the fight is over). */
    private void restoreBridge(ServerLevel level) {
        for (FallingBlockEntity block : this.falling) {
            block.discard();
        }
        this.falling.clear();
        boolean any = false;
        for (Map.Entry<BlockPos, BlockState> part : this.bridge) {
            if (level.isLoaded(part.getKey()) && level.getBlockState(part.getKey()).canBeReplaced()) {
                level.setBlock(part.getKey(), part.getValue(), 3);
                any = true;
            }
        }
        if (any) {
            BlockPos first = this.bridge.get(0).getKey();
            level.playSound(null, first, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5F, 0.8F);
        }
        this.bridge.clear();
        this.bridgeFallen = 0;
    }

    /** The bridge's blocks taken away (for tests). */
    public int bridgeSize() {
        return this.bridge.size();
    }

    // ---------------------------------------------------------------------
    // Getting hurt
    // ---------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (source.getEntity() instanceof Player player && player.getAbilities().instabuild) {
            this.setShutters(level, false);
            this.restoreBridge(level);
            this.bossEvent.removeAllPlayers();
            this.discard();
            return true;
        }
        if (this.getState() == STATE_STUNNED && source.getEntity() instanceof LivingEntity) {
            this.hitFeedback(level, false);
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

    /** How hard a blow timed on the bar hits, for an accuracy from 0 (the bar's ends) to 1 (its middle); below 0 is a miss. */
    public static float strikeMultiplier(float accuracy) {
        if (accuracy < 0.0F) {
            return 0.0F;
        }
        if (accuracy >= 0.92F) {
            return 3.0F; // critical
        }
        return 0.4F + 2.1F * accuracy * accuracy;
    }

    /** The base of a blow: the attacker's attack damage (their weapon's). */
    public static float strikeBase(Player player) {
        return Math.max(1.0F, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    /**
     * A blow timed on the bar (sent by the client): while she is dazed and the player is close, it hits for their attack
     * damage times {@link #strikeMultiplier}. Returns what it dealt (0: not allowed now, or a miss).
     */
    public float barStrike(ServerPlayer player, float accuracy) {
        if (this.getState() != STATE_STUNNED || player.distanceTo(this) > STRIKE_REACH || !player.isAlive()) {
            return 0.0F;
        }
        ServerLevel level = (ServerLevel) this.level();
        long now = level.getGameTime();
        Long last = this.lastStrike.get(player.getUUID());
        if (last != null && now - last < STRIKE_COOLDOWN) {
            return 0.0F;
        }
        this.lastStrike.put(player.getUUID(), now);
        float multiplier = strikeMultiplier(Mth.clamp(accuracy, -1.0F, 1.0F));
        player.swing(InteractionHand.MAIN_HAND, true);
        if (multiplier <= 0.0F) {
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1.0F, 1.0F);
            return 0.0F;
        }
        float dealt = strikeBase(player) * multiplier;
        boolean critical = multiplier >= 3.0F;
        this.hitFeedback(level, critical);
        if (critical && !this.isTalking()) {
            this.say("boss_crit");
        }
        this.damage(level, dealt);
        return dealt;
    }

    private void hitFeedback(ServerLevel level, boolean critical) {
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 0.6F, 1.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5D, this.getZ(), 8, 1.0D, 0.6D, 0.3D, 0.2D);
        if (critical) {
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.5F, 0.8F);
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.8F);
            level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 1.5D, this.getZ(), 30, 1.2D, 0.8D, 0.4D, 0.4D);
            level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void damage(ServerLevel level, float amount) {
        this.health = Math.max(0.0F, this.health - amount);
        this.bossEvent.setProgress(this.health / MAX_HEALTH);
        if (this.health <= 0.0F) {
            this.die(level);
        } else if (!this.halfway && this.health <= MAX_HEALTH / 2.0F) {
            this.halfway = true;
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.say("boss_halfway");
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.6F, 1.8F);
        }
    }

    /** Beaten: she glitches for a moment, then shuts down (see {@link #finish}). */
    private void die(ServerLevel level) {
        this.setState(STATE_DYING);
        this.timer = DYING_TICKS;
        this.lasers.clear();
        this.syncLasers();
        this.volleyLeft = 0;
        this.entityData.set(ATTACK, new CompoundTag());
        this.say("boss_shutdown");
        level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** Shut down for good: dark screen, her processor and experience dropped, shutters open, the bridge back, the Saf upstairs dark too. */
    private void finish(ServerLevel level) {
        ACTIVE.remove(this);
        this.bossEvent.removeAllPlayers();
        this.setShutters(level, false);
        this.restoreBridge(level);
        this.setShields(level, true);
        this.shutDown(level);
        this.spawnAtLocation(new ItemStack(OtherSide.SAF_PROCESSOR.get()), 0.5F);
        ExperienceOrb.award(level, this.position().add(0.0D, 1.0D, 0.0D), 300);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.5D, this.getZ(), 20, 1.0D, 0.8D, 0.3D, 0.02D);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.5D, this.getZ(), 3, 1.0D, 0.6D, 0.3D, 0.0D);
        for (SafEntity saf : level.getEntitiesOfClass(SafEntity.class, this.getBoundingBox().inflate(96.0D), s -> !s.isCore())) {
            saf.shutDown(level);
        }
    }

    /** Nobody left to fight: back to waiting, whole again, the shutters open, the bridge back and her racks rebooted. */
    private void reset(ServerLevel level) {
        ACTIVE.remove(this);
        this.setState(STATE_OFF);
        this.health = MAX_HEALTH;
        this.halfway = false;
        this.lasers.clear();
        this.syncLasers();
        this.volleyLeft = 0;
        this.entityData.set(ATTACK, new CompoundTag());
        this.bossEvent.removeAllPlayers();
        this.bossEvent.setProgress(1.0F);
        this.setShutters(level, false);
        this.restoreBridge(level);
        this.shieldTimer = 0;
        this.setShields(level, true);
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

    /** Turns her screen toward {@code target} (and tilts it up or down at their eyes), {@code speed} degrees a tick at most. */
    private void face(Player target, float speed) {
        double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
        double dy = target.getEyeY() - (this.getY() + SCREEN_HEIGHT);
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        this.setYRot(Mth.wrapDegrees(Mth.approachDegrees(this.getYRot(), yaw, speed)));
        this.setXRot(Mth.approach(this.getXRot(), Mth.clamp(pitch, -30.0F, 60.0F), speed));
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
        ACTIVE.remove(this);
        this.bossEvent.removeAllPlayers();
        if (reason.shouldDestroy() && this.level() instanceof ServerLevel level && this.isFighting()) {
            // gone mid-fight (unloaded, she puts it all back when she loads again): let nobody stay trapped
            this.setShutters(level, false);
            this.restoreBridge(level);
        }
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
        this.bridge.clear();
        for (Tag t : tag.getList("Bridge", Tag.TAG_COMPOUND)) {
            CompoundTag part = (CompoundTag) t;
            BlockState state = NbtUtils.readBlockState(this.level().holderLookup(Registries.BLOCK), part.getCompound("State"));
            this.bridge.add(Map.entry(BlockPos.of(part.getLong("Pos")), state));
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
        // the bridge she took away, to be put back when she loads again
        ListTag bridge = new ListTag();
        for (Map.Entry<BlockPos, BlockState> part : this.bridge) {
            CompoundTag c = new CompoundTag();
            c.putLong("Pos", part.getKey().asLong());
            c.put("State", NbtUtils.writeBlockState(part.getValue()));
            bridge.add(c);
        }
        tag.put("Bridge", bridge);
    }

    /** For the demo: she only attacks when told to. */
    public void setQuiet(boolean quiet) {
        this.quiet = quiet;
    }

    /** For tests: where she hangs, and the box of the arena round it. */
    public void setHome(Vec3 home) {
        this.home = home;
        this.setPos(home);
        this.setArea(this.findArea((ServerLevel) this.level()));
    }
}
