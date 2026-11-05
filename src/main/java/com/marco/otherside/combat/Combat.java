package com.marco.otherside.combat;

import com.marco.otherside.OtherSide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The combat mode, in the manner of Epic Fight: Z turns it on. Then a click no longer swings the vanilla way but strikes
 * the held weapon's combo ({@link Style}): each blow has its wind-up, strikes everything in its arc at its moment and
 * carries the player a little forward; clicking during a blow queues the next. The player has stamina (spent by the
 * blows, the dodges and the guard, back after a moment), dodges with R (a roll, or the Step: invulnerable for a few
 * ticks), guards with the use button holding one of the mod's weapons (from the front: most of the damage and some
 * stamina; at none the guard breaks) and fills a fury bar by landing blows, spent on the weapon's special with G.
 * Monsters defeated in the mode give Combat Points, which buy the {@link CombatSkill}s in the F6 screen. Some zombies and
 * skeletons are born holding one of the weapons and fight the same way ({@link FighterGoal}).
 */
public final class Combat {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<CombatData>> DATA = ATTACHMENTS.register("combat",
            () -> AttachmentType.serializable(CombatData::new).copyOnDeath().build());

    /** Ticks after a blow during which the next click still continues the combo. */
    public static final int COMBO_WINDOW = 14;
    /** Ticks into the guard during which a blow is parried (with the Parry skill). */
    public static final int PARRY_WINDOW = 6;
    /** Ticks of invulnerability of the roll and the step. */
    public static final int ROLL_IFRAMES = 9;
    public static final int STEP_IFRAMES = 7;
    /** Fury for each creature a blow lands on, and for a parry or a dodge just in time. */
    public static final float FURY_PER_HIT = 10.0F;
    /** The monsters' blows go this fast (their wind-up is longer: time to see them coming). */
    public static final float MOB_SPEED = 0.7F;
    /** The tag of a monster born holding a weapon, fighting in combos. */
    public static final String FIGHTER_TAG = "otherside_fighter";
    private static final String CHECKED_TAG = "otherside_fighter_checked";
    /** Game time a parried monster is staggered until. */
    static final String STAGGER_TAG = "otherside_stagger";

    public static Consumer<CombatPayloads.Sync> clientSync = p -> {
    };
    public static Consumer<CombatPayloads.Moved> clientMoved = p -> {
    };
    public static Consumer<CombatPayloads.Stance> clientStance = p -> {
    };
    public static Consumer<CombatPayloads.Clash> clientClash = p -> {
    };
    public static Consumer<CombatPayloads.Impact> clientImpact = p -> {
    };
    /** On the client: whether this player (the local one) is in the combat mode. */
    public static Predicate<Player> clientMode = p -> false;

    private Combat() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(Combat::registerPayloads);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!e.getEntity().level().isClientSide) {
                tick(e.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener(Combat::onIncomingDamage);
        Tactics.register();
        NeoForge.EVENT_BUS.addListener(Combat::onDeath);
        NeoForge.EVENT_BUS.addListener(Combat::onJoin);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> data(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> data(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> data(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof Player other && e.getEntity() instanceof ServerPlayer watcher && data(other).mode()) {
                send(watcher, new CombatPayloads.Stance(other.getId(), true));
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(CombatPayloads.Sync.TYPE, CombatPayloads.Sync.CODEC, (p, c) -> clientSync.accept(p));
        registrar.playToClient(CombatPayloads.Moved.TYPE, CombatPayloads.Moved.CODEC, (p, c) -> clientMoved.accept(p));
        registrar.playToClient(CombatPayloads.Stance.TYPE, CombatPayloads.Stance.CODEC, (p, c) -> clientStance.accept(p));
        registrar.playToClient(CombatPayloads.Clash.TYPE, CombatPayloads.Clash.CODEC, (p, c) -> clientClash.accept(p));
        registrar.playToClient(CombatPayloads.Impact.TYPE, CombatPayloads.Impact.CODEC, (p, c) -> clientImpact.accept(p));
        registrar.playToServer(CombatPayloads.Action.TYPE, CombatPayloads.Action.CODEC, Combat::handleAction);
    }

    /** Sends {@code payload} to {@code player}, if their client has the mod (the GameTests' players do not). */
    public static void send(ServerPlayer player, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Sends {@code payload} to the players who can see {@code entity} (and to it, if it is one). */
    public static void broadcast(Entity entity, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        if (entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player == entity || player.distanceToSqr(entity) < 128.0D * 128.0D) {
                    send(player, payload);
                }
            }
        }
    }

    public static CombatData data(Player player) {
        return player.getData(DATA);
    }

    /** Whether {@code player} is in the combat mode (on the client, known for the local player only). */
    public static boolean inMode(Player player) {
        return player.level().isClientSide ? clientMode.test(player) : data(player).mode();
    }

    private static void handleAction(CombatPayloads.Action action, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        switch (action.action()) {
            case CombatPayloads.Action.TOGGLE -> setMode(player, action.param() > 0.5F);
            case CombatPayloads.Action.ATTACK -> attack(player);
            case CombatPayloads.Action.DODGE -> dodge(player, action.param());
            case CombatPayloads.Action.SPECIAL -> special(player);
            case CombatPayloads.Action.LEARN -> {
                CombatSkill skill = CombatSkill.byIndex(action.skill());
                if (skill != null && data(player).learn(skill)) {
                    player.level().playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
                }
            }
            case CombatPayloads.Action.EQUIP -> {
                CombatSkill skill = CombatSkill.byIndex(action.skill());
                if (skill != null) {
                    data(player).equip(skill, (int) action.param());
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------------
    // The player's side
    // ---------------------------------------------------------------------

    public static void setMode(Player player, boolean on) {
        CombatData data = data(player);
        if (data.mode() == on) {
            return;
        }
        data.setMode(on);
        data.state.stop();
        data.state.combo = 0;
        if (!on && player.isUsingItem() && player.getUseItem().getItem() instanceof CombatWeaponItem) {
            player.stopUsingItem();
        }
        if (!player.level().isClientSide) {
            broadcast(player, new CombatPayloads.Stance(player.getId(), on));
            player.level().playSound(null, player, on ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.PLAYERS, 0.8F, on ? 1.2F : 0.9F);
        }
    }

    /** One server tick of a player: stamina coming back, the blow under way, the combo window, the client told. */
    public static void tick(Player player) {
        CombatData data = data(player);
        MoveState state = data.state;
        data.rested++;
        if (data.dodging > 0) {
            data.dodging--;
        }
        float max = data.maxStamina();
        if (data.stamina < max && data.rested > 12 && !state.busy()) {
            float rate = guarding(player) ? 0.03F : 0.12F;
            if (data.has(CombatSkill.ENDURANCE)) {
                rate *= 1.3F;
            }
            data.stamina = Math.min(max, data.stamina + rate);
            if (player.tickCount % 5 == 0 || data.stamina >= max) {
                data.dirty = true;
            }
        } else if (data.stamina > max) {
            data.stamina = max;
        }
        if (state.busy()) {
            tickMove(player, state, data);
        } else {
            state.sinceEnd++;
            if (state.sinceEnd > COMBO_WINDOW) {
                state.combo = 0;
            }
        }
        if (data.dirty && player instanceof ServerPlayer sp) {
            data.dirty = false;
            send(sp, sync(data));
        }
    }

    /** Tells {@code player}'s client their combat mode now (after a command changed it). */
    public static void syncNow(ServerPlayer player) {
        CombatData data = data(player);
        data.dirty = false;
        send(player, sync(data));
    }

    public static CombatPayloads.Sync sync(CombatData data) {
        CombatSkill p0 = data.passive(0);
        CombatSkill p1 = data.passive(1);
        return new CombatPayloads.Sync(data.mode(), data.points(), data.learnedMask(), data.dodge().ordinal(),
                p0 != null ? p0.ordinal() : -1, p1 != null ? p1.ordinal() : -1, data.stamina, data.maxStamina(), data.fury);
    }

    /** Whether {@code player} is holding up one of the mod's weapons to guard. */
    public static boolean guarding(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof CombatWeaponItem;
    }

    /** A click in the combat mode: the next blow of the combo (or, during one, queued for after it). */
    public static void attack(Player player) {
        CombatData data = data(player);
        if (!data.mode() || player.isSpectator()) {
            return;
        }
        MoveState state = data.state;
        if (state.busy()) {
            if (state.move != null && !state.move.dodge()) {
                state.queued = true;
            }
            return;
        }
        if (guarding(player)) {
            return;
        }
        Move move = nextMove(player, data);
        // the blows spend stamina too, but never stop for the lack of it
        data.stamina = Math.max(0.0F, data.stamina - move.stamina);
        data.rested = 0;
        data.dirty = true;
        startMove(player, state, move, 1.0F, player.getYRot());
    }

    /** The blow a click strikes now: from the air, running, or the next of the weapon's combo. */
    static Move nextMove(Player player, CombatData data) {
        MoveState state = data.state;
        if (data.has(CombatSkill.AIR_STRIKE) && !player.onGround() && player.fallDistance > 0.8F && !player.isInWater()) {
            state.combo = 0;
            return Move.AIR_STRIKE;
        }
        if (data.has(CombatSkill.DASH_STRIKE) && player.isSprinting() && state.combo == 0) {
            return Move.DASH_STRIKE;
        }
        java.util.List<Move> combo = combo(Style.of(player.getMainHandItem()), data.has(CombatSkill.EXTENDED_COMBO));
        Move move = combo.get(state.combo % combo.size());
        state.combo = (state.combo + 1) % combo.size();
        return move;
    }

    /** A style's combo, with the Extended Combo's last blow (a spin all around) at its end. */
    public static java.util.List<Move> combo(Style style, boolean extended) {
        if (!extended) {
            return style.combo;
        }
        java.util.List<Move> longer = new java.util.ArrayList<>(style.combo);
        longer.add(Move.FINISHER);
        return longer;
    }

    /** R in the combat mode: the dodge equipped toward {@code angle} (also cutting short a blow already struck). */
    public static boolean dodge(Player player, float angle) {
        CombatData data = data(player);
        MoveState state = data.state;
        if (!data.mode() || player.isSpectator()) {
            return false;
        }
        if (state.busy() && (state.move == null || state.move.dodge() || state.time < state.move.firstHit())) {
            return false;
        }
        Move move = data.dodge() == CombatSkill.STEP ? Move.STEP : Move.ROLL;
        float cost = move.stamina * (data.has(CombatSkill.LIGHT_FEET) ? 0.6F : 1.0F);
        if (data.stamina < cost) {
            data.dirty = true;
            return false;
        }
        if (guarding(player)) {
            player.stopUsingItem();
        }
        data.spend(cost);
        data.dodging = move == Move.STEP ? STEP_IFRAMES : ROLL_IFRAMES;
        state.combo = 0;
        startMove(player, state, move, 1.0F, angle);
        player.level().playSound(null, player, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 0.8F, 0.7F);
        return true;
    }

    /** G in the combat mode with the fury full: the held weapon's special. */
    public static boolean special(Player player) {
        CombatData data = data(player);
        if (!data.mode() || data.state.busy() || data.fury < CombatData.MAX_FURY || player.isSpectator()) {
            return false;
        }
        data.fury = 0.0F;
        data.dirty = true;
        data.state.combo = 0;
        startMove(player, data.state, Style.of(player.getMainHandItem()).special, 1.0F, player.getYRot());
        player.level().playSound(null, player, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.7F, 1.5F);
        return true;
    }

    // ---------------------------------------------------------------------
    // Blows, for players and monsters alike
    // ---------------------------------------------------------------------

    /** {@code entity} starts {@code move}: everyone around is told (to pose it), a monster leaps forward on its own. */
    static void startMove(LivingEntity entity, MoveState state, Move move, float speed, float angle) {
        state.start(move, speed, angle);
        if (!entity.level().isClientSide) {
            broadcast(entity, new CombatPayloads.Moved(entity.getId(), move.ordinal(), angle, speed));
            if (entity instanceof Player player) {
                Tactics.threat(player, move);
            }
        }
    }

    /** One tick of {@code entity}'s blow: it strikes on its ticks, and ends (a queued click starting the next). */
    static void tickMove(LivingEntity entity, MoveState state, @Nullable CombatData data) {
        Move move = state.move;
        if (move == null) {
            return;
        }
        float before = state.time;
        state.time += state.speed;
        if (!(entity instanceof Player) && move.lunge > 0.0F && !move.dodge()) {
            // a monster carries itself forward just before it strikes (a player's own client moves them)
            float at = Math.max(0, move.firstHit() - 3);
            if (before <= at && state.time > at) {
                Vec3 dir = Vec3.directionFromRotation(0.0F, entity.getYRot());
                entity.setDeltaMovement(entity.getDeltaMovement().add(dir.scale(move.lunge * 0.8F)));
                entity.hurtMarked = true;
            }
        }
        for (int hit : move.hits) {
            if (before < hit && state.time >= hit) {
                state.hit.clear();
                strike(entity, state, move, data);
                if (state.move != move) {
                    return; // the blow met another and was thrown back
                }
            }
        }
        if (state.time >= move.duration) {
            boolean queued = state.queued && entity instanceof Player;
            state.stop();
            if (queued) {
                attack((Player) entity);
            }
        }
    }

    /** How much a blow of {@code attacker} hurts before the move's multiplier (the weapon's damage, the Berserker's rage). */
    static float baseDamage(LivingEntity attacker, @Nullable CombatData data) {
        float damage = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (data != null && data.has(CombatSkill.BERSERKER) && attacker.getHealth() <= attacker.getMaxHealth() * 0.4F) {
            damage *= 1.35F;
        }
        return damage;
    }

    /** {@code move} strikes now: everything it can hurt within its reach and arc is hurt once and thrown back. */
    static void strike(LivingEntity attacker, MoveState state, Move move, @Nullable CombatData data) {
        if (!(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        float yaw = attacker.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 center = attacker.position().add(0.0D, attacker.getBbHeight() * 0.5D, 0.0D);
        ItemStack weapon = attacker.getMainHandItem();
        boolean landed = false;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(move.reach + 1.0D),
                t -> t != attacker && t.isAlive() && canHit(attacker, t))) {
            Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(center);
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            if (flat - target.getBbWidth() * 0.5D > move.reach || Math.abs(to.y) > move.reach * 0.6D + target.getBbHeight()) {
                continue;
            }
            if (move.arc < 360.0F && flat > 0.8D) {
                double cos = (to.x * forward.x + to.z * forward.z) / flat;
                if (cos < Math.cos(Math.toRadians(move.arc / 2.0F))) {
                    continue;
                }
            }
            if (!state.hit.add(target.getId())) {
                continue;
            }
            MoveState other = moveOf(target);
            if (other != null && clashes(attacker, target, other)) {
                clash(level, attacker, state, data, target, other, center);
                return;
            }
            DamageSource source = attacker instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(attacker);
            float damage = baseDamage(attacker, data) * move.damage;
            if (!weapon.isEmpty()) {
                damage = EnchantmentHelper.modifyDamage(level, weapon, target, source, damage);
            }
            if (!target.hurt(source, damage)) {
                continue;
            }
            landed = true;
            double dx = attacker.getX() - target.getX();
            double dz = attacker.getZ() - target.getZ();
            if (move.knockback > 0.0F && (dx * dx + dz * dz) > 1.0E-4D) {
                target.knockback(move.knockback, dx, dz);
            }
            if (move.anim == Move.Anim.UPPERCUT) {
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, move == Move.RISING_FIST ? 0.9D : 0.45D, 0.0D));
                target.hurtMarked = true;
            }
            EnchantmentHelper.doPostAttackEffects(level, target, source);
            if (attacker instanceof Player player) {
                player.setLastHurtMob(target);
                if (!weapon.isEmpty() && !player.getAbilities().instabuild) {
                    weapon.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                }
                if (data != null && move != Style.of(weapon).special) {
                    data.addFury(FURY_PER_HIT);
                }
            }
            level.sendParticles(move.anim == Move.Anim.THRUST || move.anim == Move.Anim.PUNCH || move.anim == Move.Anim.FLURRY ? ParticleTypes.CRIT : ParticleTypes.SWEEP_ATTACK,
                    target.getX(), target.getY(0.6D), target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.5D), target.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.1D);
            // where the blade met the body: the side of it facing the attacker, at the blow's height
            Vec3 mark = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D)
                    .add(center.subtract(target.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(target.getBbWidth() * 0.5D));
            broadcast(attacker, new CombatPayloads.Impact(attacker.getId(), target.getId(), (float) mark.x, (float) mark.y, (float) mark.z,
                    move.damage, CombatPayloads.Impact.kindOf(move), move.ordinal()));
        }
        if (move.anim == Move.Anim.SMASH) {
            shockwave(level, attacker, move.reach);
            broadcast(attacker, new CombatPayloads.Impact(attacker.getId(), -1, (float) attacker.getX(), (float) attacker.getY() + 0.05F, (float) attacker.getZ(),
                    move.reach, CombatPayloads.Impact.GROUND, move.ordinal()));
        }
        float pitch = 0.9F + attacker.getRandom().nextFloat() * 0.25F + (move.anim == Move.Anim.FLURRY ? 0.4F : 0.0F);
        level.playSound(null, attacker, move.anim == Move.Anim.PUNCH || move.anim == Move.Anim.UPPERCUT ? SoundEvents.PLAYER_ATTACK_WEAK : SoundEvents.PLAYER_ATTACK_SWEEP,
                attacker instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, 0.7F, pitch);
        if (landed) {
            level.playSound(null, attacker, move.damage >= 1.4F ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                    attacker instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, 0.8F, pitch);
        }
    }

    /** How close (in a move's ticks) the other's blow must be to striking for the two to clash. */
    public static final float CLASH_WINDOW = 1.5F;

    /** The blow under way of {@code entity}: a player in the combat mode, or an armed monster (null: none). */
    @Nullable
    public static MoveState moveOf(LivingEntity entity) {
        if (entity instanceof Player player) {
            CombatData data = data(player);
            return data.mode() ? data.state : null;
        }
        if (entity instanceof Mob mob) {
            for (var wrapped : mob.goalSelector.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof FighterGoal fighter) {
                    return fighter.state;
                }
            }
        }
        return null;
    }

    /**
     * Whether a blow of {@code attacker} landing on {@code target} meets {@code target}'s own blow: it is striking too,
     * within {@link #CLASH_WINDOW} of one of its hits, facing the attacker, who is within its reach and not hit by it yet.
     */
    static boolean clashes(LivingEntity attacker, LivingEntity target, MoveState other) {
        Move move = other.move;
        if (move == null || move.dodge() || move.hits.length == 0 || other.hit.contains(attacker.getId())) {
            return false;
        }
        boolean timed = false;
        for (int hit : move.hits) {
            if (Math.abs(other.time - hit) <= CLASH_WINDOW) {
                timed = true;
                break;
            }
        }
        if (!timed) {
            return false;
        }
        Vec3 to = attacker.position().subtract(target.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat - attacker.getBbWidth() * 0.5D > move.reach + 0.5D) {
            return false;
        }
        if (move.arc < 360.0F && flat > 0.5D) {
            Vec3 facing = Vec3.directionFromRotation(0.0F, target.getYRot());
            double cos = (to.x * facing.x + to.z * facing.z) / flat;
            return cos >= Math.cos(Math.toRadians(Math.max(90.0F, move.arc) / 2.0F));
        }
        return true;
    }

    /** Two blows met: neither hurts, both are thrown back with a burst of sparks between them, both fill some fury. */
    static void clash(ServerLevel level, LivingEntity attacker, MoveState state, @Nullable CombatData data, LivingEntity target, MoveState other, Vec3 center) {
        other.hit.add(attacker.getId());
        state.stop();
        other.stop();
        double dx = attacker.getX() - target.getX();
        double dz = attacker.getZ() - target.getZ();
        if (dx * dx + dz * dz > 1.0E-4D) {
            attacker.knockback(0.45D, -dx, -dz);
            target.knockback(0.45D, dx, dz);
            attacker.hurtMarked = true;
            target.hurtMarked = true;
        }
        if (data != null) {
            data.addFury(FURY_PER_HIT);
        }
        if (target instanceof Player player) {
            data(player).addFury(FURY_PER_HIT);
        }
        Vec3 at = center.add(target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D)).scale(0.5D).add(0.0D, 0.2D, 0.0D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.1D, 0.1D, 0.1D, 0.5D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 1.9F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.9F, 1.4F);
        broadcast(attacker, new CombatPayloads.Clash(at.x, at.y, at.z, CombatPayloads.Clash.CLASH, attacker.getId(), target.getId()));
    }

    /** A smash into the ground: a ring of the ground's bits flying up and a thud. */
    private static void shockwave(ServerLevel level, LivingEntity attacker, float radius) {
        BlockPos below = attacker.blockPosition().below();
        BlockState ground = level.getBlockState(below);
        if (!ground.isAir()) {
            BlockParticleOption bits = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            int n = (int) (radius * 10);
            for (int i = 0; i < n; i++) {
                double a = i * Mth.TWO_PI / n;
                double r = radius * (0.4D + 0.6D * attacker.getRandom().nextDouble());
                level.sendParticles(bits, attacker.getX() + Math.cos(a) * r, attacker.getY() + 0.1D, attacker.getZ() + Math.sin(a) * r, 2, 0.1D, 0.05D, 0.1D, 0.15D);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, attacker.getX(), attacker.getY() + 0.2D, attacker.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, attacker, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.35F, 1.4F);
    }

    /** Whether a blow of {@code attacker} may hurt {@code target}: players spare their pets and their friends; monsters hit only players and their prey. */
    static boolean canHit(LivingEntity attacker, LivingEntity target) {
        if (target instanceof ArmorStand || target.isAlliedTo(attacker) || target.isSpectator()) {
            return false;
        }
        if (attacker instanceof Player player) {
            if (target instanceof Player other) {
                return player.canHarmPlayer(other);
            }
            return !(target instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()));
        }
        if (attacker instanceof Mob mob && target == mob.getTarget()) {
            return true;
        }
        return target instanceof Player player && !player.isCreative();
    }

    // ---------------------------------------------------------------------
    // Damage taken, defeats, armed monsters
    // ---------------------------------------------------------------------

    /** A player in the combat mode: untouched while dodging; guarding from the front, most of the blow stopped (all of it, parried). */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        CombatData data = data(player);
        if (!data.mode()) {
            return;
        }
        DamageSource source = event.getSource();
        if (data.dodging > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            if (source.getEntity() != null) {
                data.addFury(5.0F);
            }
            return;
        }
        if (!guarding(player) || source.is(DamageTypeTags.BYPASSES_SHIELD) || source.getSourcePosition() == null) {
            return;
        }
        Vec3 from = source.getSourcePosition();
        Vec3 view = Vec3.directionFromRotation(0.0F, player.getYHeadRot());
        Vec3 to = new Vec3(from.x - player.getX(), 0.0D, from.z - player.getZ());
        if (to.lengthSqr() > 1.0E-4D && to.normalize().dot(view) < 0.0D) {
            return; // from behind: the guard does not cover it
        }
        float amount = event.getAmount();
        Vec3 at = player.getEyePosition().add(view.scale(0.6D)).subtract(0.0D, 0.3D, 0.0D);
        if (data.has(CombatSkill.PARRY) && player.getTicksUsingItem() <= PARRY_WINDOW) {
            event.setCanceled(true);
            data.addFury(30.0F);
            stagger(player, source.getEntity());
            player.level().playSound(null, player, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5F, 1.8F);
            broadcast(player, new CombatPayloads.Clash(at.x, at.y, at.z, CombatPayloads.Clash.PARRY, player.getId(), source.getEntity() != null ? source.getEntity().getId() : -1));
            return;
        }
        data.stamina -= amount * 0.5F;
        data.rested = 0;
        data.dirty = true;
        if (data.stamina <= 0.0F) {
            // the guard breaks: the blow comes through in part, the player reels
            data.stamina = 0.0F;
            Item item = player.getUseItem().getItem();
            player.stopUsingItem();
            player.getCooldowns().addCooldown(item, 40);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            event.setAmount(amount * 0.6F);
            player.level().playSound(null, player, SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
            broadcast(player, new CombatPayloads.Clash(at.x, at.y, at.z, CombatPayloads.Clash.BREAK, player.getId(), -1));
        } else {
            event.setAmount(amount * 0.25F);
            player.level().playSound(null, player, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9F, 1.3F);
        }
    }

    /** A parried attacker reels back: thrown back, slowed, its blow cut short (an armed monster waits before the next). */
    static void stagger(Player player, @Nullable Entity attacker) {
        if (!(attacker instanceof LivingEntity living) || attacker == player) {
            return;
        }
        living.knockback(0.8D, player.getX() - living.getX(), player.getZ() - living.getZ());
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
        living.getPersistentData().putLong(STAGGER_TAG, living.level().getGameTime() + 40L);
    }

    /** Monsters defeated in the combat mode give Combat Points: 1, 3 for an armed one, 10 for a boss. */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !(event.getEntity() instanceof Enemy)) {
            return;
        }
        CombatData data = data(player);
        if (!data.mode()) {
            return;
        }
        LivingEntity dead = event.getEntity();
        int points = com.marco.otherside.magic.Bestiary.isBoss(com.marco.otherside.magic.Bestiary.id(dead.getType())) ? 10
                : dead.getPersistentData().getBoolean(FIGHTER_TAG) ? 3 : 1;
        data.addPoints(points);
    }

    /** A monster born that may carry a weapon: some do (and fight in combos); the armed ones get their way of fighting back when loaded. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob) || armChance(mob) <= 0.0F) {
            return;
        }
        var tag = mob.getPersistentData();
        if (!event.loadedFromDisk() && !tag.getBoolean(CHECKED_TAG)) {
            tag.putBoolean(CHECKED_TAG, true);
            if (mob.getRandom().nextFloat() < armChance(mob)) {
                arm(mob, pickWeapon(mob));
                return;
            }
        }
        if (tag.getBoolean(FIGHTER_TAG)) {
            fight(mob);
        }
    }

    /** How likely a monster of this kind is born armed (0: never). */
    public static float armChance(Mob mob) {
        if (mob instanceof Drowned) {
            return 0.0F;
        }
        if (mob instanceof WitherSkeleton) {
            return 0.35F;
        }
        if (mob instanceof ZombifiedPiglin) {
            return 0.08F;
        }
        if (mob instanceof Zombie) {
            return 0.12F;
        }
        if (mob instanceof Skeleton) {
            return 0.06F;
        }
        return 0.0F;
    }

    /** A weapon of the mode for {@code mob} to be born with (the wither skeletons get the big ones). */
    public static ItemStack pickWeapon(Mob mob) {
        float r = mob.getRandom().nextFloat();
        if (mob instanceof WitherSkeleton) {
            return new ItemStack(r < 0.5F ? OtherSide.GREATSWORD.get() : OtherSide.LONGSWORD.get());
        }
        Item item = r < 0.3F ? OtherSide.LONGSWORD.get() : r < 0.5F ? OtherSide.GREATSWORD.get() : r < 0.75F ? OtherSide.SPEAR.get() : OtherSide.DAGGERS.get();
        return new ItemStack(item);
    }

    /** Puts {@code weapon} in {@code mob}'s hand and makes it fight in combos. */
    public static void arm(Mob mob, ItemStack weapon) {
        mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.1F);
        mob.getPersistentData().putBoolean(FIGHTER_TAG, true);
        mob.getPersistentData().putBoolean(CHECKED_TAG, true);
        fight(mob);
    }

    /** Starts {@code move} on an armed monster at once, whatever its AI is doing (GameTests). */
    public static boolean startMove(Mob mob, Move move) {
        MoveState state = moveOf(mob);
        if (state == null) {
            return false;
        }
        state.start(move, 1.0F, mob.getYRot());
        return true;
    }

    /** Moves an armed monster's blow under way one tick on (GameTests: their AI is off). */
    public static void stepMove(Mob mob) {
        MoveState state = moveOf(mob);
        if (state != null) {
            tickMove(mob, state, null);
        }
    }

    private static void fight(Mob mob) {
        mob.goalSelector.removeAllGoals(g -> g instanceof MeleeAttackGoal || g instanceof FighterGoal);
        mob.goalSelector.addGoal(0, new FighterGoal(mob));
    }
}
