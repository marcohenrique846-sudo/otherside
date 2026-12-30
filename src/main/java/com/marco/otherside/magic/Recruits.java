package com.marco.otherside.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

/**
 * Recruitment ({@link Spell#RECRUIT}, 1.102.0), a utility spell: the hostile creature the caster looks at (within
 * {@link #RANGE} blocks) becomes an ally for {@link Spell#power} seconds (30 / 45 / 60). It walks with the caster, falls on
 * whoever they strike or who strikes them, and otherwise on the nearest hostile creature; it neither hurts the caster
 * nor is hurt by them. Up to {@link #MOST} at a time; no bosses. When its time is up it is hostile again. The oath is kept
 * in the creature's own data, so it outlives a save.
 */
public final class Recruits {

    public static final double RANGE = 16.0D;
    public static final int MOST = 3;
    /** How far from it (and from the caster) a recruit looks for a fight by itself. */
    private static final double WATCH = 14.0D;
    private static final double LEASH = 26.0D;
    private static final String KEY = "otherside_recruit";
    private static final DustParticleOptions ROSE = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.72F), 1.1F);

    private Recruits() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Recruits::onTick);
        bus.addListener(Recruits::onTarget);
        bus.addListener(Recruits::onHurt);
        bus.addListener(Recruits::onJoin);
    }

    /** Whose ally {@code entity} is now (null: nobody's). */
    @Nullable
    public static UUID owner(@Nullable Entity entity) {
        if (!(entity instanceof Mob) || !(entity instanceof Enemy) || !entity.getPersistentData().contains(KEY)) {
            return null;
        }
        return entity.getPersistentData().getCompound(KEY).getUUID("Owner");
    }

    /** Whether the spell can turn {@code entity}: hostile, no boss, nobody's already. */
    public static boolean takes(Entity entity) {
        return entity instanceof Mob mob && entity instanceof Enemy && !MagicPower.isBoss(mob) && !MagicPower.immune(entity)
                && !(entity instanceof OwnableEntity own && own.getOwnerUUID() != null) && owner(entity) == null;
    }

    public static int ticks(int level) {
        return Math.round(Spell.RECRUIT.power(level) * 20.0F);
    }

    /** Cast by {@code player}: false (nothing spent) when nothing in sight can be recruited. */
    public static boolean cast(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(RANGE));
        HitResult block = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation();
        }
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(world, player, from, to,
                new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.5F);
        if (hit == null || !(hit.getEntity() instanceof Enemy)) {
            return refuse(player, Component.translatable("message.otherside.recruit.none", Math.round(RANGE)));
        }
        if (!takes(hit.getEntity())) {
            return refuse(player, Component.translatable(owner(hit.getEntity()) != null ? "message.otherside.recruit.already" : "message.otherside.recruit.too_strong"));
        }
        if (of(player).size() >= MOST) {
            return refuse(player, Component.translatable("message.otherside.recruit.enough", MOST));
        }
        Mob mob = (Mob) hit.getEntity();
        recruit(mob, player, ticks(level));
        // a thread of light from the hand to it
        Vec3 a = Magic.castOrigin(player);
        Vec3 b = mob.getBoundingBox().getCenter();
        int steps = Mth.ceil(a.distanceTo(b) * 3.0D);
        for (int i = 1; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            world.sendParticles(ROSE, p.x, p.y + Math.sin(Math.PI * i / steps) * 0.5D, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.5F);
        player.displayClientMessage(Component.translatable("message.otherside.recruit.done", mob.getDisplayName(), ticks(level) / 20).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static boolean refuse(ServerPlayer player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
        return false;
    }

    /** {@code mob} sworn to {@code owner} for {@code ticks}. */
    public static void recruit(Mob mob, ServerPlayer owner, int ticks) {
        CompoundTag oath = new CompoundTag();
        oath.putUUID("Owner", owner.getUUID());
        oath.putInt("Left", ticks);
        mob.getPersistentData().put(KEY, oath);
        turn(mob, null);
        mob.setLastHurtByMob(null);
        ServerLevel level = (ServerLevel) mob.level();
        double w = mob.getBbWidth() * 0.5D + 0.35D;
        for (int i = 0; i < 28; i++) {
            double t = Math.PI * 4.0D * i / 28.0D;
            level.sendParticles(ROSE, mob.getX() + Math.cos(t) * w, mob.getY() + mob.getBbHeight() * i / 26.0D, mob.getZ() + Math.sin(t) * w, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.4D, mob.getZ(), 3, 0.3D, 0.1D, 0.3D, 0.0D);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    /** Its time over: no one's again. */
    public static void release(Mob mob) {
        mob.getPersistentData().remove(KEY);
        turn(mob, null);
        if (mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.2D, mob.getZ(), 10, 0.25D, 0.15D, 0.25D, 0.01D);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 0.6F);
        }
    }

    /** The recruits of {@code player} near them. */
    public static java.util.List<Mob> of(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0D), m -> player.getUUID().equals(owner(m)));
    }

    /** Whether {@code recruit}, sworn to {@code owner}, must leave {@code other} alone: the owner, their pets and their other recruits. */
    public static boolean friend(UUID owner, @Nullable Entity other) {
        return other != null && (other.getUUID().equals(owner) || owner.equals(owner(other)) || other instanceof OwnableEntity own && owner.equals(own.getOwnerUUID()));
    }

    /** Points {@code mob} at {@code target} (null: at nothing), whether it thinks by goals or by a brain. */
    private static void turn(Mob mob, @Nullable LivingEntity target) {
        mob.setTarget(target);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            if (target == null) {
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            } else {
                mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
            }
        }
    }

    private static boolean worth(Mob mob, UUID owner, @Nullable LivingEntity target) {
        return target != null && target.isAlive() && target != mob && target.level() == mob.level() && !friend(owner, target) && mob.canAttack(target);
    }

    private static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = owner(mob);
        if (id == null) {
            return;
        }
        CompoundTag oath = mob.getPersistentData().getCompound(KEY);
        int left = oath.getInt("Left") - 1;
        oath.putInt("Left", left);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(id);
        if (left <= 0 || owner == null || !owner.isAlive()) {
            release(mob);
            return;
        }
        if (mob.tickCount % 8 == 0) {
            // the mark of the oath over its head, blinking as the time runs out
            if (left > 100 || mob.tickCount % 16 == 0) {
                double a = mob.tickCount * 0.35D;
                level.sendParticles(ROSE, mob.getX() + Math.cos(a) * 0.28D, mob.getY() + mob.getBbHeight() + 0.35D, mob.getZ() + Math.sin(a) * 0.28D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (mob.tickCount % 10 != 0 || owner.level() != level) {
            return;
        }
        LivingEntity now = mob.getTarget();
        boolean far = mob.distanceToSqr(owner) > LEASH * LEASH;
        if (!worth(mob, id, now) || far) {
            LivingEntity next = far ? null : choose(mob, id, owner);
            if (next != now) {
                turn(mob, next);
            }
            if (next == null && mob.distanceToSqr(owner) > 16.0D) {
                mob.getNavigation().moveTo(owner, 1.15D);
            }
        }
    }

    /** Whoever the owner struck, whoever struck them, or the nearest hostile creature. */
    @Nullable
    private static LivingEntity choose(Mob mob, UUID id, ServerPlayer owner) {
        LivingEntity struck = owner.getLastHurtMob();
        if (worth(mob, id, struck) && owner.tickCount - owner.getLastHurtMobTimestamp() < 200 && struck.distanceToSqr(owner) < LEASH * LEASH) {
            return struck;
        }
        LivingEntity striker = owner.getLastHurtByMob();
        if (worth(mob, id, striker) && striker.distanceToSqr(owner) < LEASH * LEASH) {
            return striker;
        }
        return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(WATCH, 6.0D, WATCH), m -> m instanceof Enemy && worth(mob, id, m) && mob.hasLineOfSight(m))
                .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private static void onTarget(LivingChangeTargetEvent event) {
        UUID id = owner(event.getEntity());
        if (id != null && friend(id, event.getNewAboutToBeSetTarget())) {
            event.setCanceled(true);
        }
    }

    /** Neither does it hurt its own, nor do they hurt it. */
    private static void onHurt(LivingIncomingDamageEvent event) {
        Entity by = event.getSource().getEntity();
        UUID sworn = owner(by);
        UUID hurt = owner(event.getEntity());
        if (sworn != null && friend(sworn, event.getEntity()) || hurt != null && by != null && friend(hurt, by)) {
            event.setCanceled(true);
        }
    }

    /** One that comes back from a save without its owner in the world is let go at its first tick; its old target is forgotten. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && owner(event.getEntity()) != null) {
            ((Mob) event.getEntity()).setTarget(null);
        }
    }
}
