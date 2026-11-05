package com.marco.otherside.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * How an armed monster fights (tactics since 1.41.0):
 * <ul>
 *   <li><b>surround:</b> monsters after the same target spread around it (each takes its own side) instead of queueing
 *       in front, and at most {@link #MAX_ATTACKERS} strike at once while the others circle;</li>
 *   <li><b>circle:</b> after a combo it backs off and strafes around the target, waiting for an opening;</li>
 *   <li><b>punish:</b> it strikes at once when the target is open: recovering from a blow of its own, or turned away;</li>
 *   <li><b>flank:</b> a target guarding (combat mode, right button) is circled round to its side or back, and now and
 *       then broken with the combo's heavy last blow;</li>
 *   <li><b>back off:</b> hurt below a third, it keeps away for a while (strafing, never turning its back) before going in again;</li>
 *   <li><b>dodge:</b> it may sidestep or leap out of a blow ({@link Tactics}) and strikes back straight after.</li>
 * </ul>
 * Its combos are two or three of its weapon's blows, each wound up slower than a player's ({@link Combat#MOB_SPEED}).
 * A parry staggers it: its blow is cut short and it waits.
 */
public class FighterGoal extends Goal {

    public static final int MAX_ATTACKERS = 2;

    public enum Tactic {
        APPROACH, CIRCLE, RETREAT
    }

    private final Mob mob;
    final MoveState state = new MoveState();
    private int cooldown;
    /** How many blows this combo has, and how many are struck. */
    private int length;
    private int struck;
    Tactic tactic = Tactic.APPROACH;
    private int tacticTicks;
    private float strafe = 1.0F;
    /** It just dodged a blow: it strikes back as soon as the dodge ends. */
    boolean countered;
    /** Ticks hurt below a third it has spent backing off (it goes in again after a while). */
    private int retreated;

    public FighterGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public MoveState state() {
        return this.state;
    }

    public Tactic tactic() {
        return this.tactic;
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
        this.tactic = Tactic.APPROACH;
    }

    @Override
    public void stop() {
        this.mob.setAggressive(false);
        this.state.stop();
        this.mob.getNavigation().stop();
        this.mob.getMoveControl().strafe(0.0F, 0.0F);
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
        double reach = style.combo.get(0).reach;
        if (this.state.busy()) {
            this.busyTick(target, style, reach);
            return;
        }
        if (target == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double distance = this.mob.distanceTo(target);
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        if (this.tacticTicks > 0) {
            this.tacticTicks--;
        }
        boolean hurt = this.mob.getHealth() < this.mob.getMaxHealth() / 3.0F;
        if (hurt && this.retreated < 80 && this.tactic != Tactic.RETREAT && distance < reach + 2.0D) {
            this.setTactic(Tactic.RETREAT, 40 + this.mob.getRandom().nextInt(30));
        }
        boolean open = opening(target, this.mob);
        boolean guarded = target instanceof Player player && Combat.guarding(player) && facing(target, this.mob, 70.0F);
        // the strike: off cooldown (or at once on an opening), in reach, seen, and few enough striking together
        if ((this.cooldown <= 0 || open || this.countered) && distance <= reach * 0.9D && this.mob.getSensing().hasLineOfSight(target)
                && (this.tactic != Tactic.RETREAT || open) && attackers(target) < MAX_ATTACKERS) {
            List<Move> combo = style.combo;
            boolean breakGuard = guarded && !open && this.mob.getRandom().nextFloat() < 0.35F;
            if (!guarded || open || breakGuard || this.countered) {
                this.length = breakGuard ? 1 : Math.min(combo.size(), 2 + this.mob.getRandom().nextInt(2));
                this.struck = 0;
                this.countered = false;
                this.mob.getMoveControl().strafe(0.0F, 0.0F);
                this.mob.setYRot(this.mob.getYHeadRot());
                this.mob.yBodyRot = this.mob.getYRot();
                this.strike(breakGuard ? combo.get(combo.size() - 1) : combo.get(0));
                return;
            }
            // guarded: go round to its side
            this.setTactic(Tactic.CIRCLE, 20 + this.mob.getRandom().nextInt(20));
        }
        this.countered = false;
        switch (this.tactic) {
            case RETREAT -> {
                this.retreated++;
                this.mob.getNavigation().stop();
                this.mob.getMoveControl().strafe(distance < reach + 3.0D ? -0.7F : 0.0F, this.strafe * 0.5F);
                if (this.tacticTicks <= 0) {
                    this.setTactic(Tactic.APPROACH, 0);
                }
            }
            case CIRCLE -> {
                this.mob.getNavigation().stop();
                float forward = distance > reach * 1.4D ? 0.5F : distance < reach * 0.7D ? -0.5F : 0.0F;
                this.mob.getMoveControl().strafe(forward, this.strafe * 0.6F);
                if (this.mob.horizontalCollision || this.mob.getRandom().nextInt(60) == 0) {
                    this.strafe = -this.strafe;
                }
                if (this.tacticTicks <= 0) {
                    this.setTactic(Tactic.APPROACH, 0);
                }
            }
            case APPROACH -> {
                if (attackers(target) >= MAX_ATTACKERS && distance < reach * 2.0D) {
                    this.setTactic(Tactic.CIRCLE, 20 + this.mob.getRandom().nextInt(25));
                    return;
                }
                Vec3 spot = this.spot(target, reach);
                if (distance > reach * 0.8D || spot.distanceToSqr(this.mob.position()) > 1.5D) {
                    this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
                } else {
                    this.mob.getNavigation().stop();
                }
            }
        }
        if (!hurt) {
            this.retreated = 0;
        }
    }

    /** A blow (or a dodge) under way: aims while winding up; ends the combo or chains the next blow. */
    private void busyTick(LivingEntity target, Style style, double reach) {
        this.mob.getNavigation().stop();
        Move move = this.state.move;
        if (target != null && move != null && !move.dodge() && this.state.time() < move.firstHit()) {
            // aims while winding up, then the blow is committed
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.mob.setYRot(this.mob.getYHeadRot());
            this.mob.yBodyRot = this.mob.getYRot();
        }
        Combat.tickMove(this.mob, this.state, null);
        if (this.state.busy()) {
            return;
        }
        if (move != null && move.dodge()) {
            this.cooldown = 0; // the counter: the next tick strikes if in reach
            return;
        }
        this.struck++;
        if (this.struck < this.length && target != null && this.mob.distanceTo(target) < reach + 1.0D) {
            this.strike(style.combo.get(this.struck % style.combo.size()));
        } else {
            this.cooldown = 25 + this.mob.getRandom().nextInt(20);
            // after a combo: back off and circle, waiting for the next opening
            this.strafe = this.mob.getRandom().nextBoolean() ? 1.0F : -1.0F;
            this.setTactic(Tactic.CIRCLE, 20 + this.mob.getRandom().nextInt(25));
        }
    }

    private void setTactic(Tactic tactic, int ticks) {
        this.tactic = tactic;
        this.tacticTicks = ticks;
        if (tactic != Tactic.APPROACH) {
            this.strafe = this.mob.getRandom().nextBoolean() ? 1.0F : -1.0F;
        } else {
            this.mob.getMoveControl().strafe(0.0F, 0.0F);
        }
    }

    /** Whether {@code target} is open to a blow: recovering from one of its own, or turned away. */
    static boolean opening(LivingEntity target, Mob mob) {
        MoveState other = Combat.moveOf(target);
        if (other != null && other.move != null && !other.move.dodge() && other.move.hits.length > 0
                && other.time > other.move.hits[other.move.hits.length - 1] + 1.0F) {
            return true;
        }
        return target instanceof Player && !facing(target, mob, 200.0F);
    }

    /** Whether {@code who} looks toward {@code at} within {@code arc} degrees. */
    private static boolean facing(LivingEntity who, LivingEntity at, float arc) {
        return angleTo(who, at) <= arc * 0.5F;
    }

    private static float angleTo(LivingEntity who, LivingEntity at) {
        Vec3 view = Vec3.directionFromRotation(0.0F, who.getYHeadRot());
        Vec3 to = new Vec3(at.getX() - who.getX(), 0.0D, at.getZ() - who.getZ());
        if (to.lengthSqr() < 1.0E-4D) {
            return 0.0F;
        }
        return (float) Math.toDegrees(Math.acos(Mth.clamp(to.normalize().dot(view), -1.0D, 1.0D)));
    }

    /** The other armed monsters after {@code target} nearby (this one included), by id. */
    private List<Mob> pack(LivingEntity target) {
        return this.mob.level().getEntitiesOfClass(Mob.class, new AABB(target.blockPosition()).inflate(12.0D),
                m -> m.isAlive() && m.getTarget() == target && Combat.moveOf(m) != null).stream()
                .sorted(java.util.Comparator.comparingInt(Mob::getId)).toList();
    }

    /** How many others of the pack are striking {@code target} now. */
    private int attackers(LivingEntity target) {
        int n = 0;
        for (Mob other : this.pack(target)) {
            MoveState s = other == this.mob ? null : Combat.moveOf(other);
            if (s != null && s.busy() && s.move != null && !s.move.dodge()) {
                n++;
            }
        }
        return n;
    }

    /** Where this monster wants to stand: its own side of the target (the pack spread evenly around it), in reach. */
    private Vec3 spot(LivingEntity target, double reach) {
        List<Mob> pack = this.pack(target);
        if (pack.size() <= 1) {
            return target.position();
        }
        int i = Math.max(0, pack.indexOf(this.mob));
        float angle = target.getYRot() + 180.0F + i * 360.0F / pack.size();
        Vec3 dir = Vec3.directionFromRotation(0.0F, angle);
        return target.position().add(dir.scale(reach * 0.75D));
    }

    private void strike(Move move) {
        Combat.startMove(this.mob, this.state, move, Combat.MOB_SPEED, this.mob.getYRot());
    }
}
