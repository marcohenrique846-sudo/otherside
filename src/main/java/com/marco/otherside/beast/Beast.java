package com.marco.otherside.beast;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 1.101.0: what the beasts of this version share: a fight made of moves, each with its animation, the ticks at which it lands and how long it
 * holds the beast; between them it closes in and rests a little.
 */
public abstract class Beast extends Monster {

    /** A move: what tells the client of it, how long it is, and when in it something happens (ticks). */
    public record Move(int id, int total, int... at) {
    }

    private static final int EVENTS = 70;

    private final AnimationState[] states = {new AnimationState(), new AnimationState(), new AnimationState(), new AnimationState()};
    @Nullable
    private Move move;
    private int time;
    private int rest = 10;

    protected Beast(EntityType<? extends Beast> type, Level level) {
        super(type, level);
    }

    /** The next move against {@code target}, {@code far} blocks off, or null to come nearer. Only asked when it has rested. */
    @Nullable
    protected abstract Move choose(LivingEntity target, double far, boolean seen);

    /** The {@code n}th of {@code move}'s moments has come. */
    protected abstract void strike(Move move, int n, LivingEntity target);

    /** Each tick of {@code move}; false: it is over. */
    protected boolean during(Move move, int time, LivingEntity target) {
        return true;
    }

    /** How long it rests after {@code move}. */
    protected int restAfter(Move move) {
        return 8 + this.random.nextInt(8);
    }

    /** Whom its wide blows hurt besides the one it is after. */
    protected boolean foe(LivingEntity other) {
        return other instanceof Player;
    }

    protected double chaseSpeed() {
        return 1.15D;
    }

    public AnimationState state(int id) {
        return this.states[id];
    }

    @Nullable
    public Move move() {
        return this.move;
    }

    /** Begins {@code move} at once, whatever it was at. */
    public void begin(Move move) {
        this.move = move;
        this.time = 0;
        this.getNavigation().stop();
        this.level().broadcastEntityEvent(this, (byte) (EVENTS + move.id()));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FightGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 14.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= EVENTS && id < EVENTS + this.states.length) {
            this.states[id - EVENTS].start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Their arms, or antlers, reach further than a body's width. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(0.7D, 0.3D, 0.7D);
    }

    /** One blow at {@code target}, worth {@code part} of its strength, thrown {@code away} from it. */
    protected boolean hit(LivingEntity target, float part, double away, double up) {
        boolean hurt = target.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * part);
        if (hurt) {
            this.setLastHurtMob(target);
            target.knockback(away, this.getX() - target.getX(), this.getZ() - target.getZ());
            if (up > 0.0D) {
                target.push(0.0D, up * (1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0D);
                target.hurtMarked = true;
            }
        }
        return hurt;
    }

    /** All before it, within {@code reach} of its body: the one it is after and its foes. Returns how many were hurt. */
    protected int sweep(double reach, float part, double away, double up, boolean around, LivingEntity target) {
        int hurt = 0;
        Vec3 look = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        for (LivingEntity other : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 1.0D, reach),
                e -> e != this && e.isAlive() && (e == target || this.foe(e)) && this.canAttack(e))) {
            Vec3 to = other.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if ((around || to.lengthSqr() < 0.6D || to.normalize().dot(look) > 0.25D) && this.hasLineOfSight(other) && this.hit(other, part, away, up)) {
                hurt++;
            }
        }
        return hurt;
    }

    protected void voice(SoundEvent sound, float volume, float pitch) {
        this.playSound(sound, volume, pitch * (0.92F + this.random.nextFloat() * 0.16F));
    }

    protected void face(LivingEntity target, float most) {
        float yaw = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, most));
        this.yBodyRot = this.getYRot();
    }

    private class FightGoal extends Goal {

        FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = Beast.this.getTarget();
            return target != null && target.isAlive() && Beast.this.canAttack(target);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            Beast.this.setAggressive(true);
        }

        @Override
        public void stop() {
            Beast me = Beast.this;
            if (me.move != null) {
                me.ended(me.move);
                me.move = null;
            }
            me.setAggressive(false);
            me.getNavigation().stop();
        }

        @Override
        public void tick() {
            Beast me = Beast.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }
            me.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (me.move != null) {
                Move now = me.move;
                me.time++;
                boolean on = me.during(now, me.time, target);
                for (int n = 0; on && n < now.at().length; n++) {
                    if (now.at()[n] == me.time) {
                        me.strike(now, n, target);
                    }
                }
                if (!on || me.time >= now.total()) {
                    me.rest = me.restAfter(now);
                    me.ended(now);
                    me.move = null;
                }
                return;
            }
            me.rest--;
            boolean seen = me.getSensing().hasLineOfSight(target);
            Move next = me.rest > 0 ? null : me.choose(target, me.distanceTo(target), seen);
            if (next != null) {
                me.begin(next);
            } else if (me.getNavigation().isDone() || me.tickCount % 8 == 0) {
                me.getNavigation().moveTo(target, me.chaseSpeed());
            }
        }
    }

    /** {@code move} is over, or was broken off. */
    protected void ended(Move move) {
    }
}
