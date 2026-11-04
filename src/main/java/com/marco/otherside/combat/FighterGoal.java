package com.marco.otherside.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.List;

/**
 * How an armed monster fights: it closes in on its target and, within reach, strikes a combo of its weapon's blows (two
 * or three, each wound up slower than a player's: {@link Combat#MOB_SPEED}), then backs off a little before the next.
 * A parry staggers it: its blow is cut short and it waits.
 */
public class FighterGoal extends Goal {

    private final Mob mob;
    final MoveState state = new MoveState();
    private int cooldown;
    /** How many blows this combo has, and how many are struck. */
    private int length;
    private int struck;

    public FighterGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public MoveState state() {
        return this.state;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        return target != null && target.isAlive() && !this.mob.getMainHandItem().isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse() || this.state.busy();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.mob.setAggressive(true);
        this.cooldown = 10;
    }

    @Override
    public void stop() {
        this.mob.setAggressive(false);
        this.state.stop();
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        long staggered = this.mob.getPersistentData().getLong(Combat.STAGGER_TAG);
        if (staggered > this.mob.level().getGameTime()) {
            // parried: the blow is cut short, it reels and waits
            this.state.stop();
            this.mob.getNavigation().stop();
            this.cooldown = Math.max(this.cooldown, 20);
            return;
        }
        Style style = Style.of(this.mob.getMainHandItem());
        if (this.state.busy()) {
            this.mob.getNavigation().stop();
            if (target != null && this.state.time() < this.state.move().firstHit()) {
                // aims while winding up, then the blow is committed
                this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
                this.mob.setYRot(this.mob.getYHeadRot());
                this.mob.yBodyRot = this.mob.getYRot();
            }
            Combat.tickMove(this.mob, this.state, null);
            if (!this.state.busy()) {
                this.struck++;
                double reach = style.combo.get(0).reach;
                if (this.struck < this.length && target != null && this.mob.distanceTo(target) < reach + 1.0D) {
                    this.strike(style.combo.get(this.struck % style.combo.size()));
                } else {
                    this.cooldown = 25 + this.mob.getRandom().nextInt(20);
                }
            }
            return;
        }
        if (target == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double reach = style.combo.get(0).reach;
        double distance = this.mob.distanceTo(target);
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        if (distance > reach * 0.8D) {
            this.mob.getNavigation().moveTo(target, 1.0D);
        } else {
            this.mob.getNavigation().stop();
        }
        if (this.cooldown <= 0 && distance <= reach * 0.9D && this.mob.getSensing().hasLineOfSight(target)) {
            List<Move> combo = style.combo;
            this.length = Math.min(combo.size(), 2 + this.mob.getRandom().nextInt(2));
            this.struck = 0;
            this.mob.setYRot(this.mob.getYHeadRot());
            this.mob.yBodyRot = this.mob.getYRot();
            this.strike(combo.get(0));
        }
    }

    private void strike(Move move) {
        Combat.startMove(this.mob, this.state, move, Combat.MOB_SPEED, this.mob.getYRot());
    }
}
