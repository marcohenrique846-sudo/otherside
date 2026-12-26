package com.marco.otherside.whale;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.92.0: walking on the whales. Their bodies are solid ({@link #shapes}, asked by the game's own collision through
 * {@code EntityGetterMixin}), cut into narrow upright columns so that a whale lying askew has no corners sticking out; and
 * after everything of a level has ticked, whoever stands on one is taken along with the piece of her under their feet
 * ({@link #settle}). A player is moved by their own client only, as anywhere else in the game.
 */
public final class WhaleBack {

    /** About how wide (units) a column of her body is. */
    private static final double COLUMN = 2.5D;
    /** How far (blocks) over her back a jump still goes along with her. */
    private static final double JUMP = 2.6D;
    /** How far (blocks) under her back feet are still set back onto it. */
    private static final double SUNK = 1.1D;

    private static final Map<Level, Set<HumpbackWhaleEntity>> WHALES = Collections.synchronizedMap(new WeakHashMap<>());

    private WhaleBack() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            for (HumpbackWhaleEntity whale : in(event.getLevel())) {
                settle(whale);
            }
        });
        // a player on the server has nothing under them there (their client holds them up): their own tick must not let them fall
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> {
            Player player = event.getEntity();
            if (!player.level().isClientSide && player.getDeltaMovement().y < -0.1D && !player.getAbilities().flying && on(player) != null) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, -0.1D, motion.z);
            }
        });
    }

    static void add(HumpbackWhaleEntity whale) {
        WHALES.computeIfAbsent(whale.level(), l -> ConcurrentHashMap.newKeySet()).add(whale);
    }

    static void remove(HumpbackWhaleEntity whale) {
        Set<HumpbackWhaleEntity> all = WHALES.get(whale.level());
        if (all != null) {
            all.remove(whale);
        }
    }

    public static Set<HumpbackWhaleEntity> in(Level level) {
        Set<HumpbackWhaleEntity> all = WHALES.get(level);
        return all == null ? Set.of() : all;
    }

    /** What of the whales {@code box} overlaps, for {@code entity} (null: anything). */
    public static List<VoxelShape> shapes(Level level, @Nullable Entity entity, AABB box) {
        Set<HumpbackWhaleEntity> whales = in(level);
        if (whales.isEmpty() || entity instanceof HumpbackWhaleEntity || entity instanceof PartEntity<?>) {
            return List.of();
        }
        // (a player on the server is moved as their client says)
        if (entity instanceof Player player && (!level.isClientSide || player.isSpectator())
                || entity != null && !level.isClientSide && entity.getControllingPassenger() instanceof Player) {
            return List.of();
        }
        List<VoxelShape> out = new ArrayList<>();
        for (HumpbackWhaleEntity whale : whales) {
            if (whale.isAlive() && whale.settled().bounds.intersects(box)) {
                columns(whale.settled(), box, out);
            }
        }
        return out;
    }

    /** The columns of a whale lying so that {@code box} overlaps. */
    public static void columns(WhalePose pose, AABB box, List<VoxelShape> out) {
        for (WhalePose.Box b : WhalePose.BODY) {
            if (!pose.bounds(b).intersects(box)) {
                continue;
            }
            int nx = Math.max(1, Mth.ceil((b.x1() - b.x0()) / COLUMN));
            int nz = Math.max(1, Mth.ceil((b.z1() - b.z0()) / COLUMN));
            double wx = (b.x1() - b.x0()) / nx;
            double wz = (b.z1() - b.z0()) / nz;
            // a column's half width in the world, turned as she is
            double yaw = Math.toRadians(pose.yaw);
            double half = Math.min(1.12D, Math.abs(Math.cos(yaw)) + Math.abs(Math.sin(yaw))) * 0.5D * Math.max(wx, wz) * WhalePose.UNIT;
            for (int i = 0; i < nx; i++) {
                for (int k = 0; k < nz; k++) {
                    double x = b.x0() + (i + 0.5D) * wx;
                    double z = b.z0() + (k + 0.5D) * wz;
                    Vec3 top = pose.at(b.piece(), x, b.y1(), z);
                    if (top.x + half <= box.minX || top.x - half >= box.maxX || top.z + half <= box.minZ || top.z - half >= box.maxZ
                            || top.y <= box.minY) {
                        continue;
                    }
                    double low = pose.at(b.piece(), x, b.y0(), z).y;
                    if (low < box.maxY && low < top.y) {
                        out.add(Shapes.create(new AABB(top.x - half, low, top.z - half, top.x + half, top.y, top.z + half)));
                    }
                }
            }
        }
    }

    /**
     * The box of her body under (or just over) feet at {@code at}: an index into {@link WhalePose#BODY}, or -1; no more than
     * {@code above} blocks over it.
     */
    public static int under(WhalePose pose, Vec3 at, double above) {
        int best = -1;
        double height = -Double.MAX_VALUE;
        double margin = 0.3D / WhalePose.UNIT;
        for (int i = 0; i < WhalePose.BODY.length; i++) {
            WhalePose.Box b = WhalePose.BODY[i];
            Vector3d p = pose.in(b.piece(), at);
            if (p.x < b.x0() - margin || p.x > b.x1() + margin || p.z < b.z0() - margin || p.z > b.z1() + margin) {
                continue;
            }
            double over = (p.y - b.y1()) * WhalePose.UNIT;
            if (over <= above && over >= -SUNK && b.y1() > height) {
                height = b.y1();
                best = i;
            }
        }
        return best;
    }

    /** The whale {@code entity} stands on (or has just jumped from), or null. */
    @Nullable
    public static HumpbackWhaleEntity on(Entity entity) {
        for (HumpbackWhaleEntity whale : in(entity.level())) {
            if (whale.isAlive() && whale.settled().bounds.inflate(JUMP).contains(entity.position())
                    && under(whale.settled(), entity.position(), entity.onGround() ? 0.6D : JUMP) >= 0) {
                return whale;
            }
        }
        return null;
    }

    private static boolean carries(HumpbackWhaleEntity whale, Entity entity) {
        if (entity == whale || entity instanceof PartEntity<?> || entity instanceof HumpbackWhaleEntity || entity.isPassenger() || !entity.isAlive()) {
            return false;
        }
        boolean thing = entity instanceof ItemEntity || entity instanceof ExperienceOrb;
        if (entity.noPhysics && !thing || entity instanceof Player player && (player.isSpectator() || player.getAbilities().flying)) {
            return false;
        }
        // on a client only what it moves itself; on the server everything but the players
        return whale.level().isClientSide ? thing || entity.isControlledByLocalInstance() : !(entity instanceof Player)
                && !(entity.getControllingPassenger() instanceof Player);
    }

    /** She has moved since the last tick's end: takes along those on her, lifts up those she came up under, and pushes others aside. */
    static void settle(HumpbackWhaleEntity whale) {
        WhalePose from = whale.settled();
        WhalePose to = whale.pose(1.0F);
        whale.settle(to);
        if (!whale.isAlive() || from.bounds.getCenter().distanceToSqr(to.bounds.getCenter()) > 64.0D) {
            return;
        }
        for (Entity entity : whale.level().getEntities(whale, to.bounds.minmax(from.bounds).inflate(0.5D, JUMP, 0.5D), e -> carries(whale, e))) {
            int box = under(from, entity.position(), JUMP);
            if (box >= 0) {
                WhalePose.Box b = WhalePose.BODY[box];
                Vector3d in = from.in(b.piece(), entity.position());
                boolean stands = (in.y - b.y1()) * WhalePose.UNIT < 0.3D && entity.getDeltaMovement().y <= 0.01D;
                Vec3 now = to.at(b.piece(), in.x, in.y, in.z);
                entity.setPos(now.x, stands ? now.y : entity.getY(), now.z);
                if (!(entity instanceof Player)) {
                    float turn = (float) Mth.wrapDegrees(to.yaw - from.yaw);
                    entity.setYRot(entity.getYRot() + turn);
                    if (entity instanceof LivingEntity living) {
                        living.yBodyRot += turn;
                        living.yHeadRot += turn;
                    }
                }
            }
            free(to, entity);
        }
    }

    /** Puts a body she has moved into out of her: up onto her back when near it, else to her side. */
    private static void free(WhalePose pose, Entity entity) {
        AABB body = entity.getBoundingBox();
        List<VoxelShape> in = new ArrayList<>();
        // (however little: a dropped item that overlaps anything at all is shoved out sideways by its own tick)
        columns(pose, body.deflate(1.0E-8D), in);
        if (in.isEmpty()) {
            return;
        }
        double top = -Double.MAX_VALUE;
        for (VoxelShape shape : in) {
            top = Math.max(top, shape.bounds().maxY);
        }
        double up = top - body.minY;
        if (up <= SUNK) {
            entity.setPos(entity.getX(), entity.getY() + up + 1.0E-4D, entity.getZ());
            entity.resetFallDistance();
            Vec3 motion = entity.getDeltaMovement();
            if (motion.y < 0.0D) {
                entity.setDeltaMovement(motion.x, 0.0D, motion.z);
            }
            return;
        }
        // (deep under her back: gently out to the nearer side)
        double yaw = Math.toRadians(pose.yaw);
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        Vec3 off = entity.position().subtract(pose.at(WhalePose.TRUNK, 0.0D, 0.0D, 0.0D));
        Vec3 way = right.scale(off.dot(right) >= 0.0D ? 0.12D : -0.12D);
        entity.setPos(entity.getX() + way.x, entity.getY(), entity.getZ() + way.z);
    }
}
