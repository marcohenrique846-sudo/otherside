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
import net.minecraft.world.damagesource.DamageTypes;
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
 *     <li>rings of fire spreading out from the middle, to be jumped too (two, three from half);</li>
 *     <li>her two mechanical arms (see {@link SafArmEntity}), hanging from the ceiling by their cables: a fist smashed
 *     into the floor where you stand (both fists, one after the other, from half), a clap of both hands across you, or
 *     a lunge that grabs you, lifts you and throws you (hit the arm to break free).</li>
 * </ul>
 * From half her health she also fires lasers at you while the beam or the rings are under way.
 * She cannot be hurt directly. Her server racks are shielded, except while her lasers are firing: a laser striking
 * next to an unshielded rack overloads it, she takes the blow and drops down, dazed, within reach, and she is hit
 * like any creature. A fist stuck in the floor after a smash can be hit too (it hurts her a little less). Beaten, she does not die like a creature: she shuts down (her screen goes dark for good, as does the Saf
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
    public static final int ATTACK_SMASH = 3;
    public static final int ATTACK_CLAP = 4;
    public static final int ATTACK_GRAB = 5;
    /** The arena's ceiling over her (where her arms' and her monitor's cables hang from). */
    public static final double ROOF = 13.0D;
    /** The smash: a fist follows you this long, rises (winding up) until this tick, then dives; stuck this long; the second fist this much later. */
    public static final int SMASH_AIM = 20;
    public static final int SMASH_RISE = 30;
    public static final int SMASH_STUCK = 50;
    public static final int SMASH_GAP = 22;
    public static final float SMASH_DAMAGE = 10.0F;
    public static final float SHOCK_DAMAGE = 5.0F;
    public static final double FIST_RADIUS = 1.6D;
    public static final double SHOCK_RADIUS = 4.0D;
    /** The clap: the hands spread round you this long, open wider until this tick, then rush together. */
    public static final int CLAP_AIM = 22;
    public static final int CLAP_RUSH = 32;
    public static final double CLAP_SPREAD = 6.5D;
    public static final float CLAP_DAMAGE = 9.0F;
    /** The grab: the arm winds back this long, then lunges; it holds you this long and throws you; this many blows free you. */
    public static final int GRAB_RUSH = 20;
    public static final int GRAB_HOLD = 40;
    public static final float GRAB_DAMAGE = 5.0F;
    public static final int GRAB_FREE_HITS = 3;
    /** A blow on her stuck fist hurts her this much of it. */
    public static final float ARM_SHARE = 0.6F;
    /** A blow this hard on her makes her complain. */
    public static final float BIG_HIT = 12.0F;
    /** With nobody in the arena this long, the fight is over. */
    public static final int RESET_AFTER = 100;
    public static final int DYING_TICKS = 60;
    /** The bridge falls in this long after the fight starts (after her opening taunt). */
    public static final int BRIDGE_DELAY = 50;
    /** A taunt now and then while she fights (1.44.0: far less often; she talked the whole fight). */
    private static final int TAUNT_EVERY = 900;
    /** Her lines that are only chatter (taunts, naming her attacks, gloating) wait this long after the last one. */
    private static final int CHATTER_GAP = 600;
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
    /** When she last chattered (tickCount), so she does not talk the whole fight. */
    private int lastChatter = -CHATTER_GAP;
    private int shieldTimer;
    private int volleyLeft;
    private int volleyTimer;
    private boolean checkedShutters;
    private final List<Laser> lasers = new ArrayList<>();
    private final Map<BlockPos, Integer> burnt = new HashMap<>();
    private final Set<UUID> fighters = new HashSet<>();
    /** Her arms: [0] her right one, [1] her left one; what each is doing in an arm attack. */
    private final SafArmEntity[] arms = new SafArmEntity[2];
    private final boolean[] armBusy = new boolean[2];
    private final Vec3[] armTarget = new Vec3[2];
    private final long[] armImpact = {-1L, -1L};
    private int armStep;
    /** The player her grab holds, and how many blows they landed on the arm. */
    @Nullable
    private UUID held;
    private int heldHits;
    private final Map<UUID, Long> lastHit = new HashMap<>();
    /** The bridge over the lava, taken away while she fights (to be put back), and its blocks still falling. */
    private final List<Map.Entry<BlockPos, BlockState>> bridge = new ArrayList<>();
    private int bridgeFallen;
    private int bridgeTimer;
    /** For the demo: she starts no attack of her own. */
    private boolean quiet;
    @Nullable
    private Vec3 demoAim;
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
        this.tickArms(level);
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
                if (--this.tauntTimer <= 0) {
                    this.tauntTimer = TAUNT_EVERY;
                    this.chatter("boss_taunt" + (1 + this.random.nextInt(4)));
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
                this.endArmAttack(level);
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
        // lasers, beam, an arm attack, lasers, ring, an arm attack...
        switch (this.attackStep++ % 6) {
            case 1 -> this.startSweep(level);
            case 4 -> this.startPulse(level);
            case 2, 5 -> {
                switch (this.armStep++ % 3) {
                    case 0 -> this.startSmash(level);
                    case 1 -> this.startClap(level);
                    default -> this.startGrab(level);
                }
            }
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
        this.chatter("boss_sweep");
        level.playSound(null, this.getX(), this.floorY() + 1.0D, this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 1.8F);
    }

    /** The ring of fire: she charges for a moment, then it spreads out from under her. */
    public void startPulse(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        attack.putInt("k", ATTACK_PULSE);
        attack.putLong("t", level.getGameTime());
        attack.putInt("n", this.halfway ? 3 : 2);
        this.entityData.set(ATTACK, attack);
        this.chatter("boss_pulse");
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.2F, 1.4F);
    }

    /** One tick of the beam or the ring; false once it is over. */
    private boolean tickAttack(ServerLevel level, CompoundTag attack, List<ServerPlayer> inside) {
        long age = level.getGameTime() - attack.getLong("t");
        Vec3 h = this.getHome();
        double floor = this.floorY();
        int n = attack.getInt("n");
        int kind = attack.getInt("k");
        if (kind == ATTACK_SMASH) {
            return this.tickSmash(level, attack, age);
        }
        if (kind == ATTACK_CLAP) {
            return this.tickClap(level, attack, age);
        }
        if (kind == ATTACK_GRAB) {
            return this.tickGrab(level, attack, age);
        }
        if (kind == ATTACK_SWEEP) {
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
            this.endArmAttack(level);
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
    // Her arms
    // ---------------------------------------------------------------------

    /** Her arms ([0] her right, [1] her left; either may be null until she makes them). */
    public SafArmEntity[] arms() {
        return this.arms;
    }

    /** The player her grab is holding, if any. */
    @Nullable
    public UUID held() {
        return this.held;
    }

    private static int sideOf(int index) {
        return index == 0 ? 1 : -1;
    }

    private Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    /** Her right, flat. */
    private Vec3 right() {
        Vec3 f = this.forward();
        return new Vec3(-f.z, 0.0D, f.x);
    }

    private static float yawOf(Vec3 dir) {
        return (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static float pitchOf(Vec3 dir) {
        return (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
    }

    /**
     * A line that is only chatter (a taunt, naming an attack, gloating): said only when she is quiet and has not
     * chattered for {@link #CHATTER_GAP} ticks. The lines that tell the fight's story (start, halfway, overload,
     * recovering, the bridge, shutting down) always play.
     */
    private void chatter(String node) {
        if (this.isTalking() || this.tickCount - this.lastChatter < CHATTER_GAP) {
            return;
        }
        this.lastChatter = this.tickCount;
        this.say(node);
    }

    /** Her arms are always there, hanging from the ceiling: made again when missing (they are not saved). */
    private void tickArms(ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            SafArmEntity arm = this.arms[i];
            if (arm == null || arm.isRemoved()) {
                if (this.tickCount % 10 != i || !level.isLoaded(this.blockPosition())) {
                    continue;
                }
                arm = OtherSide.SAF_ARM.get().create(level);
                if (arm == null) {
                    continue;
                }
                Rest rest = this.rest(sideOf(i));
                arm.snap(rest.at(), rest.yaw(), rest.pitch());
                arm.attach(this, sideOf(i));
                level.addFreshEntity(arm);
                this.arms[i] = arm;
                this.armBusy[i] = false;
            }
            if (!this.armBusy[i]) {
                Rest rest = this.rest(sideOf(i));
                arm.setArmPose(rest.pose());
                arm.steer(rest.at(), rest.yaw(), rest.pitch(), rest.stiffness(), rest.damping());
            }
        }
        // the player in her grip stays in it
        if (this.held != null) {
            Player found = level.getPlayerByUUID(this.held);
            SafArmEntity arm = null;
            for (SafArmEntity a : this.arms) {
                if (a != null && !a.isRemoved() && a.pose() == SafArmEntity.POSE_GRIP) {
                    arm = a;
                }
            }
            if (!(found instanceof ServerPlayer player) || !player.isAlive() || arm == null) {
                this.release(level, false);
            } else {
                Vec3 hold = arm.fist().subtract(0.0D, 0.9D, 0.0D);
                player.teleportTo(hold.x, hold.y, hold.z);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                player.hurtMarked = true;
            }
        }
    }

    private record Rest(Vec3 at, float yaw, float pitch, int pose, double stiffness, double damping) {
    }

    /** Where her arm on {@code side} rests now, by her state: hanging asleep, poised beside her screen, or dropped on the floor. */
    private Rest rest(int side) {
        float t = this.tickCount;
        // the two arms never move as one (no twinning): other speeds and phases
        float phase = side * 1.7F;
        Vec3 right = this.right().scale(side);
        Vec3 forward = this.forward();
        Vec3 floorMiddle = new Vec3(this.getHome().x, this.floorY(), this.getHome().z);
        float yaw = this.getYRot() - side * 10.0F;
        switch (this.getState()) {
            case STATE_FIGHT, STATE_BOOTING -> {
                double bob = Mth.sin(t * (0.07F + side * 0.012F) + phase) * 0.35D;
                double sway = Mth.sin(t * 0.05F + phase * 1.3F) * 0.3D;
                Vec3 at = this.position().add(right.scale(4.6D + sway)).add(forward.scale(1.8D)).add(0.0D, -1.8D + bob, 0.0D);
                int pose = this.halfway ? SafArmEntity.POSE_FIST : SafArmEntity.POSE_IDLE;
                return new Rest(at, yaw, 22.0F + Mth.sin(t * 0.06F + phase) * 5.0F, pose, 0.09D, 0.78D);
            }
            case STATE_STUNNED, STATE_DYING, STATE_DEAD -> {
                // dropped on the floor beside her, lying limp along it (its hand on the floor, bouncing a little as it lands)
                Vec3 at = floorMiddle.add(right.scale(5.0D)).add(forward.scale(2.2D));
                return new Rest(at, yaw + side * 20.0F, 24.0F, SafArmEntity.POSE_LIMP, 0.12D, 0.68D);
            }
            default -> {
                // asleep: hanging down by her sides, swaying slowly
                double sway = Mth.sin(t * 0.03F + phase) * 0.25D;
                Vec3 at = this.position().add(right.scale(4.3D)).add(forward.scale(0.6D + sway)).add(0.0D, -2.6D, 0.0D);
                return new Rest(at, yaw, 78.0F, SafArmEntity.POSE_LIMP, 0.04D, 0.86D);
            }
        }
    }

    /** Her arms go back to rest, letting go of whoever they held. */
    private void endArmAttack(ServerLevel level) {
        this.release(level, false);
        this.armBusy[0] = false;
        this.armBusy[1] = false;
        this.armImpact[0] = -1L;
        this.armImpact[1] = -1L;
    }

    private boolean armReady(int i) {
        return this.arms[i] != null && !this.arms[i].isRemoved();
    }

    @Nullable
    private ServerPlayer nearestIn(ServerLevel level) {
        return this.nearest(this.playersIn(level, ARENA_RADIUS));
    }

    /** Where her arms aim: the nearest player's feet (or, in the demo, a spot she is told). */
    @Nullable
    private Vec3 aim(ServerLevel level) {
        if (this.demoAim != null) {
            return this.demoAim;
        }
        ServerPlayer target = this.nearestIn(level);
        return target == null ? null : target.position();
    }

    /** For the demo: her arms aim at this spot instead of at a player (null: at players again). */
    public void setDemoAim(@Nullable Vec3 at) {
        this.demoAim = at;
    }

    private DamageSource armDamage(ServerLevel level, SafArmEntity arm) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK_NO_AGGRO), arm, this);
    }

    /** A ring of red marks on the floor: where a fist is coming down. */
    private void markFloor(ServerLevel level, Vec3 at, double radius, int points) {
        for (int p = 0; p < points; p++) {
            double a = p * Math.PI * 2.0D / points + level.getGameTime() * 0.05D;
            level.sendParticles(RED, at.x + Math.cos(a) * radius, at.y + 0.1D, at.z + Math.sin(a) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static boolean spared(LivingEntity victim) {
        return victim instanceof Player player && (player.getAbilities().instabuild || player.isSpectator());
    }

    // --- the smash ---

    /** A fist (two from half her health, one after the other) follows you from above, winds up and smashes into the floor. */
    public void startSmash(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        this.endArmAttack(level);
        attack.putInt("k", ATTACK_SMASH);
        attack.putLong("t", level.getGameTime());
        attack.putInt("n", this.halfway ? 2 : 1);
        attack.putInt("f", this.armStep / 3 % 2);
        this.entityData.set(ATTACK, attack);
        this.armImpact[0] = -1L;
        this.armImpact[1] = -1L;
        this.armTarget[0] = null;
        this.armTarget[1] = null;
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    private boolean tickSmash(ServerLevel level, CompoundTag attack, long age) {
        int n = attack.getInt("n");
        boolean going = false;
        for (int j = 0; j < n; j++) {
            int i = (attack.getInt("f") + j) % 2;
            long a = age - (long) j * SMASH_GAP;
            if (a < 0) {
                going = true;
                continue;
            }
            if (!this.armReady(i)) {
                continue;
            }
            SafArmEntity arm = this.arms[i];
            if (a < SMASH_AIM) {
                // anticipation, first part: the fist hangs over you and follows you
                Vec3 target = this.aim(level);
                if (target != null) {
                    this.armTarget[i] = this.clampToArena(new Vec3(target.x, this.floorY(), target.z));
                }
            }
            if (this.armTarget[i] == null) {
                this.armTarget[i] = new Vec3(this.getHome().x, this.floorY(), this.getHome().z);
            }
            Vec3 spot = this.armTarget[i];
            Vec3 out = new Vec3(spot.x - this.getX(), 0.0D, spot.z - this.getZ());
            float yaw = out.lengthSqr() < 0.01D ? this.getYRot() : yawOf(out);
            if (this.armImpact[i] < 0) {
                this.armBusy[i] = true;
                going = true;
                arm.setArmPose(SafArmEntity.POSE_FIST);
                if (a < SMASH_AIM) {
                    arm.steer(spot.add(0.0D, 6.5D, 0.0D), yaw, 80.0F, 0.14D, 0.7D);
                    if (a % 3 == 0) {
                        this.markFloor(level, spot, SHOCK_RADIUS, 16);
                    }
                } else if (a < SMASH_RISE) {
                    // anticipation, second part: it rises higher and cocks back, the marks brighten
                    Vec3 back = out.lengthSqr() < 0.01D ? Vec3.ZERO : out.normalize().scale(-0.8D);
                    arm.steer(spot.add(back).add(0.0D, 9.0D, 0.0D), yaw, 68.0F, 0.16D, 0.68D);
                    if (a == SMASH_AIM) {
                        level.playSound(null, spot.x, spot.y + 1.0D, spot.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 0.6F);
                    }
                    if (a % 2 == 0) {
                        this.markFloor(level, spot, SHOCK_RADIUS, 20);
                        this.markFloor(level, spot, FIST_RADIUS, 10);
                    }
                } else {
                    // down, faster and faster to the floor: no easing before the impact
                    arm.dive(spot, yaw, 86.0F, 0.3D);
                    if (arm.arrived() || a > SMASH_RISE + 30) {
                        this.smashImpact(level, arm, spot);
                        this.armImpact[i] = age;
                    }
                }
                continue;
            }
            long stuck = age - this.armImpact[i];
            if (stuck < SMASH_STUCK) {
                // stuck in the floor, tugging to pull out (open to blows)
                this.armBusy[i] = true;
                going = true;
                arm.setArmPose(SafArmEntity.POSE_STUCK);
                boolean tug = stuck % 12 < 3;
                arm.steer(spot.add(0.0D, tug ? 0.25D : 0.0D, 0.0D), yaw + (tug ? (this.random.nextFloat() - 0.5F) * 10.0F : 0.0F), 86.0F, 0.35D, 0.45D);
                if (stuck % 6 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y + 0.4D, spot.z, 4, 0.6D, 0.2D, 0.6D, 0.1D);
                }
                if (stuck % 12 == 0) {
                    level.playSound(null, spot.x, spot.y + 0.5D, spot.z, SoundEvents.PISTON_CONTRACT, SoundSource.HOSTILE, 0.7F, 0.6F);
                }
            } else if (this.armBusy[i]) {
                // it tears free: a kick up, then back to rest on the spring
                this.armBusy[i] = false;
                arm.impact(new Vec3(0.0D, 0.6D, 0.0D));
                BlockState floor = level.getBlockState(BlockPos.containing(spot.x, spot.y - 0.5D, spot.z));
                if (!floor.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), spot.x, spot.y + 0.2D, spot.z, 20, 0.6D, 0.2D, 0.6D, 0.1D);
                }
            }
        }
        return going;
    }

    /** The fist hits the floor: whoever is under it is crushed, the shock throws the ones standing round it. */
    private void smashImpact(ServerLevel level, SafArmEntity arm, Vec3 at) {
        arm.impact(new Vec3(0.0D, 0.12D, 0.0D));
        level.broadcastEntityEvent(arm, SafArmEntity.EVENT_IMPACT);
        level.playSound(null, at.x, at.y + 0.5D, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.5F);
        level.playSound(null, at.x, at.y + 0.5D, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 1.3F);
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.2D, at.z, 60, 1.6D, 0.2D, 1.6D, 0.3D);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12.0D;
            level.sendParticles(ParticleTypes.CLOUD, at.x + Math.cos(a), at.y + 0.2D, at.z + Math.sin(a), 0, Math.cos(a), 0.02D, Math.sin(a), 0.35D);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(SHOCK_RADIUS, 3.0D, SHOCK_RADIUS))) {
            if (spared(victim)) {
                continue;
            }
            double dx = victim.getX() - at.x, dz = victim.getZ() - at.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d <= FIST_RADIUS && victim.getY() - at.y < 2.2D) {
                victim.hurt(this.armDamage(level, arm), SMASH_DAMAGE);
            } else if (d <= SHOCK_RADIUS && victim.getY() - at.y < JUMP_CLEAR) {
                // the shock along the floor: jumped over, it does nothing
                if (victim.hurt(this.armDamage(level, arm), SHOCK_DAMAGE)) {
                    victim.push(dx / d * 0.8D, 0.45D, dz / d * 0.8D);
                    victim.hurtMarked = true;
                }
            }
        }
    }

    // --- the clap ---

    /** Both hands open on either side of you, wind out wider, then clap together across where you stand. */
    public void startClap(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        this.endArmAttack(level);
        attack.putInt("k", ATTACK_CLAP);
        attack.putLong("t", level.getGameTime());
        attack.putLong("c", -1L);
        this.entityData.set(ATTACK, attack);
        this.armTarget[0] = null;
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 1.5F, 0.7F);
    }

    private boolean tickClap(ServerLevel level, CompoundTag attack, long age) {
        if (!this.armReady(0) || !this.armReady(1)) {
            return false;
        }
        if (age < CLAP_AIM || this.armTarget[0] == null) {
            Vec3 target = this.aim(level);
            if (target != null || this.armTarget[0] == null) {
                Vec3 at = target != null ? new Vec3(target.x, this.floorY(), target.z) : new Vec3(this.getHome().x, this.floorY(), this.getHome().z);
                this.armTarget[0] = this.clampToArena(at);
            }
        }
        Vec3 spot = this.armTarget[0];
        Vec3 in = new Vec3(spot.x - this.getX(), 0.0D, spot.z - this.getZ());
        Vec3 dir = in.lengthSqr() < 0.01D ? this.forward() : in.normalize();
        Vec3 across = new Vec3(-dir.z, 0.0D, dir.x);
        long clapped = attack.getLong("c");
        for (int i = 0; i < 2; i++) {
            SafArmEntity arm = this.arms[i];
            int side = sideOf(i);
            this.armBusy[i] = true;
            float yaw = yawOf(across.scale(-side).add(dir.scale(0.4D)));
            // a hair apart in height and timing: not one movement mirrored
            double lift = 0.15D + i * 0.2D;
            if (clapped < 0) {
                arm.setArmPose(SafArmEntity.POSE_OPEN);
                if (age < CLAP_AIM) {
                    arm.steer(spot.add(across.scale(side * CLAP_SPREAD)).add(0.0D, lift, 0.0D), yaw, 12.0F, 0.12D, 0.72D);
                } else if (age < CLAP_RUSH + i) {
                    // anticipation: they open out wider before the clap
                    arm.steer(spot.add(across.scale(side * (CLAP_SPREAD + 1.8D))).add(0.0D, lift + 0.3D, 0.0D), yaw, 4.0F, 0.18D, 0.65D);
                } else {
                    arm.dive(spot.add(across.scale(side * 0.85D)).add(0.0D, lift, 0.0D), yaw, 8.0F, 0.5D);
                }
            } else if (age - clapped < 14) {
                // after the clap: they bounce apart a little and hold
                arm.setArmPose(SafArmEntity.POSE_OPEN);
                arm.steer(spot.add(across.scale(side * 1.6D)).add(0.0D, lift, 0.0D), yaw, 8.0F, 0.1D, 0.75D);
            } else {
                this.armBusy[i] = false;
            }
        }
        if (age < CLAP_RUSH && age % 2 == 0) {
            // the line they will close along
            Vec3 a = this.arms[0].fist(), b = this.arms[1].fist();
            for (int k = 0; k <= 12; k++) {
                Vec3 p = a.lerp(b, k / 12.0D);
                level.sendParticles(RED, p.x, this.floorY() + 0.1D, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (clapped < 0 && age >= CLAP_RUSH + 1 && (this.arms[0].arrived() && this.arms[1].arrived() || age > CLAP_RUSH + 16)) {
            CompoundTag next = attack.copy();
            next.putLong("c", age);
            this.entityData.set(ATTACK, next);
            this.clap(level, spot, across);
            return true;
        }
        return clapped < 0 || age - clapped < 24;
    }

    private void clap(ServerLevel level, Vec3 at, Vec3 across) {
        for (int i = 0; i < 2; i++) {
            this.arms[i].impact(across.scale(sideOf(i) * 0.35D));
        }
        level.broadcastEntityEvent(this.arms[0], SafArmEntity.EVENT_IMPACT);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5F, 0.8F);
        level.playSound(null, at.x, at.y + 1.0D, at.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 1.5F, 0.6F);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1.0D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 1.0D, at.z, 30, 0.3D, 0.8D, 0.3D, 0.5D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 1.0D, at.z, 20, 0.2D, 0.6D, 0.2D, 0.6D);
        AABB box = new AABB(at.x - 2.0D, at.y - 0.5D, at.z - 2.0D, at.x + 2.0D, at.y + 2.8D, at.z + 2.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (spared(victim)) {
                continue;
            }
            // only between the hands: on the line they closed along
            double off = Math.abs((victim.getX() - at.x) * -across.z + (victim.getZ() - at.z) * across.x);
            if (off <= 1.4D && victim.hurt(this.armDamage(level, this.arms[0]), CLAP_DAMAGE)) {
                victim.push(0.0D, 0.6D, 0.0D);
                victim.hurtMarked = true;
            }
        }
    }

    // --- the grab ---

    /** An arm pulls back, then lunges at you: caught, you are lifted, shaken and thrown ({@link #GRAB_FREE_HITS} blows on it free you). */
    public void startGrab(ServerLevel level) {
        CompoundTag attack = new CompoundTag();
        this.endArmAttack(level);
        attack.putInt("k", ATTACK_GRAB);
        attack.putLong("t", level.getGameTime());
        attack.putInt("f", this.armStep / 3 % 2);
        attack.putLong("c", -1L);
        attack.putLong("e", -1L);
        this.entityData.set(ATTACK, attack);
        this.armTarget[attack.getInt("f")] = null;
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    private boolean tickGrab(ServerLevel level, CompoundTag attack, long age) {
        int i = attack.getInt("f");
        if (!this.armReady(i)) {
            return false;
        }
        SafArmEntity arm = this.arms[i];
        int side = sideOf(i);
        this.armBusy[i] = true;
        long caught = attack.getLong("c"), ended = attack.getLong("e");
        if (ended >= 0) {
            // thrown (or missed, or broken free): back to rest
            if (age - ended > 18) {
                this.armBusy[i] = false;
                return false;
            }
            if (arm.pose() != SafArmEntity.POSE_GRIP) {
                arm.setArmPose(SafArmEntity.POSE_OPEN);
            }
            Rest rest = this.rest(side);
            arm.steer(rest.at(), rest.yaw(), rest.pitch(), 0.08D, 0.8D);
            return true;
        }
        if (caught >= 0) {
            long holding = age - caught;
            arm.setArmPose(SafArmEntity.POSE_GRIP);
            Vec3 lift = this.armTarget[i].add(0.0D, 5.0D, 0.0D);
            Vec3 out = new Vec3(lift.x - this.getX(), 0.0D, lift.z - this.getZ());
            // up, shaking you
            double shake = holding % 8 < 2 ? 0.3D : 0.0D;
            arm.steer(lift.add(0.0D, shake, 0.0D), out.lengthSqr() < 0.01D ? arm.getYRot() : yawOf(out), 20.0F, 0.05D, 0.82D);
            if (holding % 10 == 0) {
                Vec3 fist = arm.fist();
                level.playSound(null, fist.x, fist.y, fist.z, SoundEvents.PISTON_CONTRACT, SoundSource.HOSTILE, 0.8F, 0.8F);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, fist.x, fist.y, fist.z, 6, 0.5D, 0.5D, 0.5D, 0.1D);
            }
            if (this.held == null || holding >= GRAB_HOLD) {
                this.release(level, this.held != null);
                CompoundTag next = attack.copy();
                next.putLong("e", age);
                this.entityData.set(ATTACK, next);
            }
            return true;
        }
        if (age < GRAB_RUSH) {
            // anticipation: it draws back beside her, the open hand turned at you
            Vec3 target = this.aim(level);
            if (target != null) {
                this.armTarget[i] = target;
            } else if (this.armTarget[i] == null) {
                this.armTarget[i] = this.position().add(this.forward().scale(8.0D)).subtract(0.0D, HOVER - 1.0D, 0.0D);
            }
            Vec3 back = this.position().add(this.right().scale(side * 3.2D)).add(this.forward().scale(-1.5D)).add(0.0D, 1.5D, 0.0D);
            Vec3 at = this.armTarget[i].add(0.0D, 0.9D, 0.0D).subtract(back);
            arm.setArmPose(SafArmEntity.POSE_OPEN);
            arm.steer(back, yawOf(at), pitchOf(at), 0.13D, 0.7D);
            if (age % 4 == 0) {
                Vec3 fist = arm.fist();
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, fist.x, fist.y, fist.z, 3, 0.4D, 0.4D, 0.4D, 0.05D);
            }
            return true;
        }
        // the lunge: straight at where you were, faster and faster
        Vec3 spot = this.armTarget[i];
        Vec3 goal = new Vec3(spot.x, Math.max(spot.y, this.floorY()), spot.z);
        Vec3 dir = goal.subtract(arm.position());
        boolean still = dir.lengthSqr() < 0.01D;
        arm.dive(goal, still ? arm.getYRot() : yawOf(dir), still ? arm.getXRot() : pitchOf(dir), 0.55D);
        Vec3 fist = arm.fist();
        for (ServerPlayer player : this.playersIn(level, ARENA_RADIUS)) {
            if (player.position().add(0.0D, 0.9D, 0.0D).distanceTo(fist) <= FIST_RADIUS + 0.4D) {
                this.grab(level, arm, player);
                CompoundTag next = attack.copy();
                next.putLong("c", age);
                this.entityData.set(ATTACK, next);
                this.armTarget[i] = player.position();
                return true;
            }
        }
        if (arm.arrived() || age > GRAB_RUSH + 25) {
            // missed: it slams on and pulls back
            arm.impact(still ? Vec3.ZERO : dir.normalize().scale(-0.3D));
            level.playSound(null, fist.x, fist.y, fist.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.2F);
            CompoundTag next = attack.copy();
            next.putLong("e", age);
            this.entityData.set(ATTACK, next);
        }
        return true;
    }

    private void grab(ServerLevel level, SafArmEntity arm, ServerPlayer player) {
        this.held = player.getUUID();
        this.heldHits = 0;
        arm.setArmPose(SafArmEntity.POSE_GRIP);
        arm.impact(arm.velocity().scale(0.2D));
        level.broadcastEntityEvent(arm, SafArmEntity.EVENT_IMPACT);
        player.hurt(this.armDamage(level, arm), GRAB_DAMAGE);
        level.playSound(null, player.getX(), player.getY() + 1.0D, player.getZ(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 1.2F, 0.7F);
        if (this.random.nextInt(3) == 0) {
            this.chatter("boss_taunt" + (1 + this.random.nextInt(4)));
        }
    }

    /** Lets go of the player in her grip: thrown back toward the middle of the platform, or just dropped. */
    private void release(ServerLevel level, boolean thrown) {
        if (this.held == null) {
            return;
        }
        Player found = level.getPlayerByUUID(this.held);
        this.held = null;
        if (found == null) {
            return;
        }
        if (thrown) {
            Vec3 h = this.getHome();
            Vec3 toMiddle = new Vec3(h.x - found.getX(), 0.0D, h.z - found.getZ());
            Vec3 push = toMiddle.lengthSqr() < 1.0D ? this.forward() : toMiddle.normalize();
            found.setDeltaMovement(push.x * 0.9D, 0.5D, push.z * 0.9D);
            level.playSound(null, found.getX(), found.getY(), found.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.2F, 0.6F);
            for (SafArmEntity arm : this.arms) {
                if (arm != null && arm.pose() == SafArmEntity.POSE_GRIP) {
                    // follow-through: the arm swings on after the throw
                    arm.setArmPose(SafArmEntity.POSE_OPEN);
                    arm.impact(new Vec3(push.x * 0.6D, 0.4D, push.z * 0.6D));
                }
            }
        } else {
            found.setDeltaMovement(0.0D, 0.1D, 0.0D);
            for (SafArmEntity arm : this.arms) {
                if (arm != null && arm.pose() == SafArmEntity.POSE_GRIP) {
                    arm.setArmPose(SafArmEntity.POSE_OPEN);
                }
            }
        }
        found.hurtMarked = true;
    }

    /**
     * A blow on one of her arms: the one holding you lets go after {@link #GRAB_FREE_HITS}; a fist stuck in the floor, or
     * any arm while she is dazed, passes the blow on to her ({@link #ARM_SHARE} of it while she still fights); otherwise
     * it glances off the metal.
     */
    public boolean armHit(ServerLevel level, SafArmEntity arm, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker instanceof Player p && p.getAbilities().instabuild) {
            return false;
        }
        Vec3 fist = arm.fist();
        if (this.held != null && attacker.getUUID().equals(this.held) && arm.pose() == SafArmEntity.POSE_GRIP) {
            this.hitFeedback(level, fist, false);
            if (++this.heldHits >= GRAB_FREE_HITS) {
                this.release(level, false);
                arm.impact(new Vec3(0.0D, 0.5D, 0.0D));
                CompoundTag attack = this.attack().copy();
                if (attack.getInt("k") == ATTACK_GRAB) {
                    attack.putLong("e", level.getGameTime() - attack.getLong("t"));
                    this.entityData.set(ATTACK, attack);
                }
            }
            return true;
        }
        boolean stunned = this.getState() == STATE_STUNNED;
        if (stunned || this.getState() == STATE_FIGHT && arm.pose() == SafArmEntity.POSE_STUCK) {
            float dealt = stunned ? amount : amount * ARM_SHARE;
            this.hitFeedback(level, fist, dealt >= BIG_HIT);
            this.damage(level, dealt);
            return true;
        }
        level.playSound(null, fist.x, fist.y, fist.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.6F);
        return false;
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
            // dazed and within reach: hit like any creature (the weapon and the swing's charge, as Minecraft deals them)
            boolean big = amount >= BIG_HIT;
            this.hitFeedback(level, this.position().add(0.0D, 1.5D, 0.0D), big);
            if (big) {
                this.chatter("boss_crit");
            }
            this.damage(level, amount);
            return true;
        }
        if (this.getState() == STATE_FIGHT && source.getEntity() instanceof Player) {
            // her screen is out of reach and shielded: the hit glances off
            level.playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.4F);
            if (this.random.nextInt(4) == 0) {
                this.chatter("boss_immune");
            }
        }
        return false;
    }

    private void hitFeedback(ServerLevel level, Vec3 at, boolean big) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 0.6F, 1.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 1.0D, 0.6D, 0.3D, 0.2D);
        if (big) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.8F);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 30, 1.2D, 0.8D, 0.4D, 0.4D);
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
        this.endArmAttack(level);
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
        level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0D), p -> !p.isSpectator()).forEach(p -> com.marco.otherside.deeds.Deeds.grant(p, "saf"));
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
        this.endArmAttack(level);
        this.armStep = 0;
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
        if (this.level() instanceof ServerLevel level) {
            this.release(level, false);
        }
        for (SafArmEntity arm : this.arms) {
            if (arm != null) {
                arm.discard();
            }
        }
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
        return this.getBoundingBox().inflate(ARENA_RADIUS + 2.0D, Math.max(HOVER, ROOF) + 2.0D, ARENA_RADIUS + 2.0D);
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
