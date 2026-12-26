package com.marco.otherside.client;

import com.marco.otherside.world.WaterParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/**
 * Water that reacts, on the client, around the player:
 * <ul>
 * <li>where the surface meets a block, foam gathers along the edge and drifts off it, and now and then a little wave
 * laps against it (a ring and a few drops);</li>
 * <li>a player or a mob falling into water throws up a splash: rings spreading out, a crown of drops and a column in
 * the middle, a ring of foam and bubbles below, all bigger the harder the fall and the bigger the creature, and kept
 * inside the pool (smaller in shallow or running water);</li>
 * <li>falling into lava: glowing orange rings and crust, heavy drops of lava that smoke where they land, embers,
 * smoke and flames, a pop;</li>
 * <li>along the edges of lava, a glowing crust that cools as it drifts off, smoke and now and then an ember;</li>
 * <li>rain makes small rings on the surface where it lands, and some drops jump back up;</li>
 * <li>wading leaves rings round the legs and kicks up drops at each step; swimming at the surface leaves a wake of
 * rings and foam and throws up drops with each stroke; a boat pushes foam aside at its bow, leaves a wake, and its
 * paddles splash.</li>
 * </ul>
 * Drops that fall back on the water leave a ring of their own. Nothing is sent by the server.
 */
public final class WaterEffects {

    /** How far from the player (blocks) the edges and the rain are looked at. */
    static final int EDGE_RANGE = 12;
    static final int RAIN_RANGE = 14;
    /** The fall (blocks a tick) that makes a splash, and the one that makes the biggest. */
    static final double SPLASH_FALL = 0.28D;
    static final double BIG_FALL = 1.2D;

    private static SpriteSet ripples;
    private static SpriteSet foam;
    private static SpriteSet drops;
    /** Creatures near, by id: in water ({@link #IN_WATER_BIT}) or lava ({@link #IN_LAVA}) last tick. */
    private static final Map<Integer, Integer> IN_FLUID = new HashMap<>();
    private static final int IN_WATER_BIT = 1;
    private static final int IN_LAVA = 2;
    /** How far from the player (blocks) creatures falling in are watched. */
    static final int FALL_RANGE = 48;
    private static ClientLevel lastLevel;
    /** Splashes made (for the demo's log). */
    public static int splashes;
    /** Wakes drawn (swimming, wading, boats; for the demo's log). */
    public static int wakes;

    private WaterEffects() {
    }

    static SpriteSet ripples() {
        return ripples;
    }

    static SpriteSet foam() {
        return foam;
    }

    static SpriteSet drops() {
        return drops;
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.RIPPLE.get(), set -> {
            ripples = set;
            return (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new Ripple(level, x, y, z, set, 0.6F, 14, 0.8F);
        });
        event.registerSpriteSet(WaterParticles.FOAM.get(), set -> {
            foam = set;
            return (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new Foam(level, x, y, z, vx, vz, set, 0.25F);
        });
        event.registerSpriteSet(WaterParticles.DROPLET.get(), set -> {
            drops = set;
            return (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new Droplet(level, x, y, z, vx, vy, vz, set, 0.06F);
        });
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || ripples == null || foam == null || drops == null) {
            return;
        }
        if (level != lastLevel) {
            IN_FLUID.clear();
            lastLevel = level;
        }
        // the player's particle settings (and the game's own)
        float amount = ParticleSettings.amount();
        if (amount <= 0.0F) {
            return;
        }
        RandomSource random = level.random;
        falls(mc, level);
        wakes(mc, level, random, amount);
        edges(mc, level, random, mc.player, amount);
        rain(mc, level, random, mc.player, amount);
    }

    // ---------------------------------------------------------------------
    // a fall into water or lava
    // ---------------------------------------------------------------------

    /** Every creature near the player (players too): a fall into water or lava makes a splash. */
    private static void falls(Minecraft mc, ClientLevel level) {
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(FALL_RANGE))) {
            int now = entity.isInLava() ? IN_LAVA : entity.isInWater() ? IN_WATER_BIT : 0;
            Integer was = IN_FLUID.put(entity.getId(), now);
            double fall = entity.getY() - entity.yo;
            if (was != null && now != 0 && (was & now) == 0 && !entity.isSpectator() && !entity.isInvisible() && fall < -SPLASH_FALL) {
                // bigger creatures, bigger splashes
                float size = Mth.clamp(entity.getBbWidth() / 0.6F, 0.5F, 2.2F);
                splash(mc, level, entity.getX(), entity.getY(), entity.getZ(), (float) Math.min(1.0D, -fall / BIG_FALL), size, now == IN_LAVA);
            }
        }
        if (level.getGameTime() % 100L == 0L) {
            IN_FLUID.keySet().removeIf(id -> level.getEntity(id) == null);
        }
    }

    /** The splash of something falling into the water at ({@code x}, {@code z}); {@code power} from 0 (a hop) to 1. */
    public static void splash(Minecraft mc, ClientLevel level, double x, double y, double z, float power) {
        splash(mc, level, x, y, z, power, 1.0F, false);
    }

    /**
     * The splash of something of {@code size} (1: a player) falling into water or lava at ({@code x}, {@code z}),
     * {@code power} from 0 (a hop) to 1. It stays inside the pool: the rings are no wider than the open surface around,
     * the foam only floats where there is liquid, and in shallow or running liquid it is smaller.
     */
    public static void splash(Minecraft mc, ClientLevel level, double x, double y, double z, float power, float size, boolean lava) {
        float less = ParticleSettings.amount();
        if (less <= 0.0F) {
            return;
        }
        TagKey<Fluid> tag = lava ? FluidTags.LAVA : FluidTags.WATER;
        BlockPos top = surfaceBlock(level, BlockPos.containing(x, y + 0.2D, z), tag);
        if (top == null) {
            // the creature only brushes the liquid at its side: the splash goes in the nearest liquid block under it
            top = nearbySurface(level, x, y, z, tag);
            if (top == null) {
                return;
            }
            x = Mth.clamp(x, top.getX() + 0.15D, top.getX() + 0.85D);
            z = Mth.clamp(z, top.getZ() + 0.15D, top.getZ() + 0.85D);
        }
        splashes++;
        FluidState fluid = level.getFluidState(top);
        double surface = top.getY() + fluid.getHeight(level, top);
        if (!fluid.isSource()) {
            power *= 0.6F; // running or shallow: smaller
        }
        RandomSource random = level.random;
        float room = room(level, top, tag);
        float grow = (0.6F + 0.7F * power) * size;
        float most = (room + 0.4F) / 0.9F;
        float many = Mth.sqrt(size) * less;
        // rings spreading out, the later ones wider and slower, none past the edge
        for (int i = 0; i < (less < 1.0F ? 2 : 3); i++) {
            float ring = Math.min((1.1F + i * 0.9F) * grow, most);
            Ripple ripple = new Ripple(level, x, surface + 0.02D + i * 0.003D, z, ripples, ring, 14 + i * 7, 0.95F - i * 0.18F);
            mc.particleEngine.add(lava ? ripple.lava() : ripple);
        }
        // a ring of foam (or, on lava, glowing crust) pushed outward, only where there is liquid under it
        int foamCount = Math.round((12 + power * 16.0F) * many);
        for (int i = 0; i < foamCount; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = (0.35D + random.nextDouble() * 0.6D) * Math.min(size, 1.5F);
            double fx = x + Math.cos(angle) * r;
            double fz = z + Math.sin(angle) * r;
            if (!level.getFluidState(BlockPos.containing(fx, top.getY(), fz)).is(tag)) {
                continue;
            }
            double out = (0.03D + random.nextDouble() * 0.05D) * (0.6D + power);
            Foam bit = new Foam(level, fx, surface + 0.025D, fz, Math.cos(angle) * out, Math.sin(angle) * out, foam, (0.22F + random.nextFloat() * 0.25F) * Math.min(size, 1.5F));
            mc.particleEngine.add(lava ? bit.lava() : bit);
        }
        // a crown of drops thrown up and out (lava: fewer, heavier)
        int crown = Math.round((lava ? 10 + power * 22.0F : 18 + power * 42.0F) * many);
        for (int i = 0; i < crown; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double out = (0.05D + random.nextDouble() * 0.12D) * (0.6D + power) * (lava ? 0.7D : 1.0D);
            double up = (0.22D + random.nextDouble() * 0.25D) * (0.5D + power) * (lava ? 0.8D : 1.0D);
            double r = 0.45D * size;
            Droplet drop = new Droplet(level, x + Math.cos(angle) * r, surface + 0.08D, z + Math.sin(angle) * r, Math.cos(angle) * out, up,
                    Math.sin(angle) * out, drops, (0.05F + random.nextFloat() * 0.05F) * (lava ? 1.3F : 1.0F));
            mc.particleEngine.add(lava ? drop.lava() : drop);
        }
        // a column in the middle
        int column = Math.round((4 + power * 10.0F) * many);
        for (int i = 0; i < column; i++) {
            Droplet drop = new Droplet(level, x + (random.nextDouble() - 0.5D) * 0.3D * size, surface + 0.1D, z + (random.nextDouble() - 0.5D) * 0.3D * size,
                    (random.nextDouble() - 0.5D) * 0.03D, (0.4D + random.nextDouble() * 0.35D) * (0.5D + power) * (lava ? 0.75D : 1.0D),
                    (random.nextDouble() - 0.5D) * 0.03D, drops, (0.07F + random.nextFloat() * 0.05F) * (lava ? 1.3F : 1.0F));
            mc.particleEngine.add(lava ? drop.lava() : drop);
        }
        if (lava) {
            // pops of embers, smoke and a puff of flame
            for (int i = 0; i < (6 + power * 10) * less; i++) {
                level.addParticle(ParticleTypes.LAVA, x + (random.nextDouble() - 0.5D) * size, surface, z + (random.nextDouble() - 0.5D) * size, 0.0D, 0.0D, 0.0D);
            }
            for (int i = 0; i < (8 + power * 12) * less; i++) {
                level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5D) * 1.2D * size,
                        surface + 0.1D, z + (random.nextDouble() - 0.5D) * 1.2D * size, 0.0D, 0.06D + random.nextDouble() * 0.06D, 0.0D);
            }
            for (int i = 0; i < 6 + power * 8; i++) {
                level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5D) * 0.8D * size, surface + 0.1D, z + (random.nextDouble() - 0.5D) * 0.8D * size,
                        (random.nextDouble() - 0.5D) * 0.05D, 0.05D + random.nextDouble() * 0.08D, (random.nextDouble() - 0.5D) * 0.05D);
            }
            level.playLocalSound(x, surface, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8F, 0.8F + random.nextFloat() * 0.3F, false);
        } else {
            // bubbles under it
            for (int i = 0; i < (10 + power * 14) * many; i++) {
                level.addParticle(ParticleTypes.BUBBLE, x + (random.nextDouble() - 0.5D) * 1.2D * size, surface - 0.3D - random.nextDouble() * 1.4D,
                        z + (random.nextDouble() - 0.5D) * 1.2D * size, 0.0D, 0.02D, 0.0D);
            }
        }
    }

    /** The top block of the liquid column at {@code pos} (with the surface open above it), or null when there is none. */
    @javax.annotation.Nullable
    static BlockPos surfaceBlock(ClientLevel level, BlockPos pos, TagKey<Fluid> tag) {
        BlockPos.MutableBlockPos at = pos.mutable();
        if (!level.getFluidState(at).is(tag)) {
            at.move(Direction.DOWN);
            if (!level.getFluidState(at).is(tag)) {
                return null;
            }
        }
        for (int i = 0; i < 4 && level.getFluidState(at.above()).is(tag); i++) {
            at.move(Direction.UP);
        }
        return at.immutable();
    }

    /** The liquid block nearest to ({@code x}, {@code z}) at the creature's feet or just under them, or null. */
    @javax.annotation.Nullable
    private static BlockPos nearbySurface(ClientLevel level, double x, double y, double z, TagKey<Fluid> tag) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos found = surfaceBlock(level, BlockPos.containing(x + dx, y + 0.2D, z + dz), tag);
                if (found != null) {
                    double d = Mth.square(found.getX() + 0.5D - x) + Mth.square(found.getZ() + 0.5D - z);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = found;
                    }
                }
            }
        }
        return best;
    }

    /** How far (blocks, 0 to 3) the open liquid surface reaches all round {@code top}. */
    static float room(ClientLevel level, BlockPos top, TagKey<Fluid> tag) {
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int r = 1; r <= 3; r++) {
            for (int[] d : around) {
                BlockPos at = top.offset(d[0] * r, 0, d[1] * r);
                if (!level.getFluidState(at).is(tag) || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                    return r - 1;
                }
            }
        }
        return 3;
    }

    /** The surface over {@code pos} of water (or {@code fallback} with no water there). */
    static double surface(ClientLevel level, BlockPos pos, double fallback) {
        BlockPos top = surfaceBlock(level, pos, FluidTags.WATER);
        return top == null ? fallback : top.getY() + level.getFluidState(top).getHeight(level, top);
    }

    /** The top liquid block of the column ({@code x}, {@code z}) with open air over it, or null. */
    private static BlockPos openFluid(ClientLevel level, int x, int z, TagKey<Fluid> tag) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
        if (!level.getFluidState(pos).is(tag) || !level.getFluidState(pos.above()).isEmpty() || !level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        return pos;
    }

    private static BlockPos openWater(ClientLevel level, int x, int z) {
        return openFluid(level, x, z, FluidTags.WATER);
    }

    // ---------------------------------------------------------------------
    // swimming, wading, boats
    // ---------------------------------------------------------------------

    /**
     * Creatures and boats moving at the surface: a creature wading (feet in the water) leaves small rings round its legs
     * and kicks up drops at each step; one swimming leaves a wake of rings and foam behind and throws up drops with each
     * stroke; a boat pushes foam aside at its bow, leaves a wake and foam behind, and its paddles splash as they dip.
     */
    private static void wakes(Minecraft mc, ClientLevel level, RandomSource random, float amount) {
        for (net.minecraft.world.entity.Entity entity : level.getEntities((net.minecraft.world.entity.Entity) null,
                mc.player.getBoundingBox().inflate(FALL_RANGE), e -> e instanceof LivingEntity || e instanceof net.minecraft.world.entity.vehicle.Boat)) {
            // (1.92.0: a whale has her own, WhaleEffects)
            if (entity instanceof com.marco.otherside.whale.HumpbackWhaleEntity || entity.isSpectator() || entity.isInvisible() && !(entity instanceof net.minecraft.world.entity.vehicle.Boat)
                    || entity instanceof LivingEntity && entity.getVehicle() != null) {
                continue;
            }
            double dx = entity.getX() - entity.xo;
            double dz = entity.getZ() - entity.zo;
            double speed = Math.sqrt(dx * dx + dz * dz);
            BlockPos top = surfaceBlock(level, BlockPos.containing(entity.getX(), entity.getY() + 0.1D, entity.getZ()), FluidTags.WATER);
            if (top == null) {
                continue;
            }
            double surface = top.getY() + level.getFluidState(top).getHeight(level, top);
            if (surface < entity.getY() - 0.05D || surface > entity.getY() + entity.getBbHeight()) {
                continue; // not at the surface (above it, or under water)
            }
            if (entity instanceof net.minecraft.world.entity.vehicle.Boat boat) {
                boat(mc, level, random, boat, surface, dx, dz, speed, amount);
            } else if (entity instanceof LivingEntity living) {
                boolean swimming = living.isSwimming() || !living.onGround() && surface > living.getY() + living.getBbHeight() * 0.45D;
                if (swimming) {
                    swim(mc, level, random, living, surface, dx, dz, speed, amount);
                } else {
                    wade(mc, level, random, living, surface, speed, amount);
                }
            }
        }
    }

    /** Whether there is water at ({@code x}, {@code z}) at the height of {@code top}. */
    private static boolean water(ClientLevel level, double x, int y, double z) {
        return level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    /** Wading: rings round the legs while moving, drops kicked up at each step. */
    private static void wade(Minecraft mc, ClientLevel level, RandomSource random, LivingEntity living, double surface, double speed, float amount) {
        if (speed < 0.02D) {
            // standing still: now and then a faint ring
            if (living.tickCount % 30 == 0) {
                mc.particleEngine.add(new Ripple(level, living.getX(), surface + 0.015D, living.getZ(), ripples, 0.5F + living.getBbWidth(), 24, 0.35F));
            }
            return;
        }
        wakes++;
        float width = living.getBbWidth();
        if (living.tickCount % 4 == 0) {
            mc.particleEngine.add(new Ripple(level, living.getX(), surface + 0.015D, living.getZ(), ripples, 0.45F + width * 1.1F, 16, 0.6F));
        }
        // a step: drops kicked up and forward, a bit of foam
        int step = (int) (living.walkDist * 1.6F);
        int before = (int) (living.walkDistO * 1.6F);
        if (step != before || random.nextFloat() < speed * 0.6F * amount) {
            double side = (step % 2 == 0 ? 1.0D : -1.0D) * width * 0.3D;
            double yaw = living.yBodyRot * Mth.DEG_TO_RAD;
            double fx = -Math.sin(yaw);
            double fz = Math.cos(yaw);
            double px = living.getX() + fz * side;
            double pz = living.getZ() - fx * side;
            for (int i = 0; i < 2 + random.nextInt(3); i++) {
                mc.particleEngine.add(new Droplet(level, px, surface + 0.05D, pz, fx * speed * 0.6D + (random.nextDouble() - 0.5D) * 0.06D,
                        0.12D + random.nextDouble() * 0.12D, fz * speed * 0.6D + (random.nextDouble() - 0.5D) * 0.06D, drops, 0.035F + random.nextFloat() * 0.03F));
            }
            if (water(level, px, Mth.floor(surface - 0.01D), pz)) {
                mc.particleEngine.add(new Foam(level, px, surface + 0.02D, pz, fx * 0.01D, fz * 0.01D, foam, 0.15F + random.nextFloat() * 0.12F));
            }
        }
    }

    /** Swimming at the surface: a wake of rings and foam behind, drops thrown up with each stroke. */
    private static void swim(Minecraft mc, ClientLevel level, RandomSource random, LivingEntity living, double surface, double dx, double dz, double speed,
                             float amount) {
        if (speed < 0.03D) {
            if (living.tickCount % 20 == 0) {
                mc.particleEngine.add(new Ripple(level, living.getX(), surface + 0.015D, living.getZ(), ripples, 0.7F + living.getBbWidth(), 22, 0.4F));
            }
            return;
        }
        wakes++;
        double nx = dx / speed;
        double nz = dz / speed;
        float width = Math.max(0.6F, living.getBbWidth());
        int y = Mth.floor(surface - 0.01D);
        // rings left behind, wider as they go
        if (living.tickCount % 3 == 0) {
            double bx = living.getX() - nx * width * 0.6D;
            double bz = living.getZ() - nz * width * 0.6D;
            if (water(level, bx, y, bz)) {
                mc.particleEngine.add(new Ripple(level, bx, surface + 0.016D, bz, ripples, 0.6F + width + (float) speed * 2.0F, 20, 0.65F));
            }
        }
        // foam streaming off both sides
        for (int i = 0; i < Math.round(2 * amount); i++) {
            double side = (random.nextBoolean() ? 1.0D : -1.0D) * width * (0.3D + random.nextDouble() * 0.3D);
            double px = living.getX() - nx * width * 0.4D + nz * side;
            double pz = living.getZ() - nz * width * 0.4D - nx * side;
            if (water(level, px, y, pz)) {
                mc.particleEngine.add(new Foam(level, px, surface + 0.022D, pz, nz * side * 0.03D - nx * 0.01D, -nx * side * 0.03D - nz * 0.01D, foam,
                        0.14F + random.nextFloat() * 0.14F));
            }
        }
        // a stroke every few ticks: drops thrown up on one side, then the other
        int stroke = 10;
        if (living.tickCount % stroke == 0) {
            double side = (living.tickCount / stroke % 2 == 0 ? 1.0D : -1.0D) * width * 0.55D;
            double px = living.getX() + nx * width * 0.3D + nz * side;
            double pz = living.getZ() + nz * width * 0.3D - nx * side;
            for (int i = 0; i < 3 + random.nextInt(4); i++) {
                mc.particleEngine.add(new Droplet(level, px, surface + 0.08D, pz, nx * 0.05D + (random.nextDouble() - 0.5D) * 0.08D,
                        0.15D + random.nextDouble() * 0.15D, nz * 0.05D + (random.nextDouble() - 0.5D) * 0.08D, drops, 0.04F + random.nextFloat() * 0.03F));
            }
            mc.particleEngine.add(new Ripple(level, px, surface + 0.017D, pz, ripples, 0.5F, 12, 0.55F));
        }
    }

    /** A boat: foam pushed aside at the bow, a wake and foam behind, splashes from the paddles. */
    private static void boat(Minecraft mc, ClientLevel level, RandomSource random, net.minecraft.world.entity.vehicle.Boat boat, double surface, double dx,
                             double dz, double speed, float amount) {
        double yaw = boat.getYRot() * Mth.DEG_TO_RAD;
        // the way the boat points (forward) and its right
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double rx = -fz;
        double rz = fx;
        int y = Mth.floor(surface - 0.01D);
        // the paddles: a splash as each dips in, drops as it comes out
        for (int side = 0; side < 2; side++) {
            if (!boat.getPaddleState(side)) {
                continue;
            }
            float phase = Mth.positiveModulo(boat.getRowingTime(side, 0.0F), Mth.TWO_PI);
            float before = Mth.positiveModulo(boat.getRowingTime(side, -1.0F), Mth.TWO_PI);
            double sign = side == 0 ? -1.0D : 1.0D; // 0: left, 1: right
            double px = boat.getX() + rx * sign * 1.0D - fx * 0.1D;
            double pz = boat.getZ() + rz * sign * 1.0D - fz * 0.1D;
            if (before < Mth.PI && phase >= Mth.PI || random.nextFloat() < 0.08F) {
                wakes++;
                mc.particleEngine.add(new Ripple(level, px, surface + 0.017D, pz, ripples, 0.55F, 14, 0.7F));
                for (int i = 0; i < 4 + random.nextInt(4); i++) {
                    mc.particleEngine.add(new Droplet(level, px, surface + 0.08D, pz, rx * sign * 0.04D - fx * 0.05D + (random.nextDouble() - 0.5D) * 0.05D,
                            0.16D + random.nextDouble() * 0.14D, rz * sign * 0.04D - fz * 0.05D + (random.nextDouble() - 0.5D) * 0.05D, drops,
                            0.04F + random.nextFloat() * 0.03F));
                }
            }
        }
        if (speed < 0.03D) {
            if (boat.tickCount % 25 == 0) {
                mc.particleEngine.add(new Ripple(level, boat.getX(), surface + 0.015D, boat.getZ(), ripples, 1.6F, 30, 0.3F));
            }
            return;
        }
        wakes++;
        boolean forward = dx * fx + dz * fz >= 0.0D;
        double front = forward ? 1.0D : -1.0D;
        // the bow wave: foam pushed out to both sides, more the faster it goes
        int bow = Math.round((1 + (float) speed * 8.0F) * amount);
        for (int i = 0; i < bow; i++) {
            double sign = random.nextBoolean() ? 1.0D : -1.0D;
            double px = boat.getX() + fx * front * 0.9D + rx * sign * 0.45D;
            double pz = boat.getZ() + fz * front * 0.9D + rz * sign * 0.45D;
            if (water(level, px, y, pz)) {
                double out = 0.03D + speed * 0.15D;
                mc.particleEngine.add(new Foam(level, px, surface + 0.024D, pz, rx * sign * out - fx * front * 0.01D, rz * sign * out - fz * front * 0.01D, foam,
                        0.16F + random.nextFloat() * 0.16F));
            }
        }
        if (speed > 0.15D && random.nextFloat() < speed * amount) {
            // spray off the bow
            double sign = random.nextBoolean() ? 1.0D : -1.0D;
            mc.particleEngine.add(new Droplet(level, boat.getX() + fx * front * 0.9D + rx * sign * 0.4D, surface + 0.1D, boat.getZ() + fz * front * 0.9D + rz * sign * 0.4D,
                    rx * sign * 0.08D + dx * 0.5D, 0.12D + random.nextDouble() * 0.1D, rz * sign * 0.08D + dz * 0.5D, drops, 0.04F + random.nextFloat() * 0.03F));
        }
        // the wake: rings and foam left behind the stern
        double bx = boat.getX() - fx * front * 1.1D;
        double bz = boat.getZ() - fz * front * 1.1D;
        if (boat.tickCount % 3 == 0 && water(level, bx, y, bz)) {
            mc.particleEngine.add(new Ripple(level, bx, surface + 0.016D, bz, ripples, 1.0F + (float) speed * 3.0F, 26, 0.6F));
        }
        for (int i = 0; i < Math.round(2 * amount); i++) {
            double px = bx + rx * (random.nextDouble() - 0.5D) * 0.9D;
            double pz = bz + rz * (random.nextDouble() - 0.5D) * 0.9D;
            if (water(level, px, y, pz)) {
                mc.particleEngine.add(new Foam(level, px, surface + 0.022D, pz, (random.nextDouble() - 0.5D) * 0.01D, (random.nextDouble() - 0.5D) * 0.01D, foam,
                        0.18F + random.nextFloat() * 0.18F));
            }
        }
    }

    // ---------------------------------------------------------------------
    // the edges
    // ---------------------------------------------------------------------

    /** Where water or lava meets a block: foam (on lava, a glowing crust and embers) and now and then a little wave. */
    private static void edges(Minecraft mc, ClientLevel level, RandomSource random, Player player, float amount) {
        int tries = Math.round(60 * amount);
        // 1.90.0: the Other Side shaders draw the water's own foam along the shore: two of them looked like white patches
        boolean packFoam = OtherSideShaderPack.inUse();
        for (int i = 0; i < tries; i++) {
            int x = Mth.floor(player.getX()) + random.nextInt(EDGE_RANGE * 2 + 1) - EDGE_RANGE;
            int z = Mth.floor(player.getZ()) + random.nextInt(EDGE_RANGE * 2 + 1) - EDGE_RANGE;
            boolean lava = false;
            BlockPos pos = openFluid(level, x, z, FluidTags.WATER);
            if (pos == null) {
                pos = openFluid(level, x, z, FluidTags.LAVA);
                lava = true;
                if (pos == null) {
                    continue;
                }
            }
            if (packFoam && !lava) {
                continue;
            }
            TagKey<Fluid> tag = lava ? FluidTags.LAVA : FluidTags.WATER;
            double surface = pos.getY() + level.getFluidState(pos).getHeight(level, pos);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!isWall(level, pos.relative(side), tag) || random.nextFloat() > 0.6F) {
                    continue;
                }
                double along = (random.nextDouble() - 0.5D) * 0.9D;
                double px = pos.getX() + 0.5D + side.getStepX() * 0.43D + (side.getStepX() == 0 ? along : 0.0D);
                double pz = pos.getZ() + 0.5D + side.getStepZ() * 0.43D + (side.getStepZ() == 0 ? along : 0.0D);
                double away = (0.006D + random.nextDouble() * 0.01D) * (lava ? 0.5D : 1.0D);
                Foam bit = new Foam(level, px, surface + 0.02D, pz, -side.getStepX() * away, -side.getStepZ() * away, foam,
                        (0.14F + random.nextFloat() * 0.16F) * (lava ? 1.5F : 1.0F));
                mc.particleEngine.add(lava ? bit.lava() : bit);
                if (lava) {
                    // the lava bubbles and smokes against the block, an ember pops now and then
                    if (random.nextFloat() < 0.15F) {
                        level.addParticle(ParticleTypes.SMOKE, px, surface + 0.05D, pz, 0.0D, 0.03D + random.nextDouble() * 0.03D, 0.0D);
                    }
                    if (random.nextFloat() < 0.04F) {
                        level.addParticle(ParticleTypes.LAVA, px, surface, pz, 0.0D, 0.0D, 0.0D);
                    }
                    if (random.nextFloat() < 0.06F) {
                        mc.particleEngine.add(new Ripple(level, px - side.getStepX() * 0.1D, surface + 0.018D, pz - side.getStepZ() * 0.1D, ripples,
                                0.3F + random.nextFloat() * 0.2F, 18, 0.7F).lava());
                    }
                } else if (random.nextFloat() < 0.12F) {
                    // a little wave laps against the block
                    mc.particleEngine.add(new Ripple(level, px - side.getStepX() * 0.1D, surface + 0.018D, pz - side.getStepZ() * 0.1D, ripples,
                            0.35F + random.nextFloat() * 0.25F, 12, 0.6F));
                    for (int k = 0; k < 2 + random.nextInt(3); k++) {
                        mc.particleEngine.add(new Droplet(level, px, surface + 0.05D, pz, -side.getStepX() * 0.03D + (random.nextDouble() - 0.5D) * 0.04D,
                                0.1D + random.nextDouble() * 0.1D, -side.getStepZ() * 0.03D + (random.nextDouble() - 0.5D) * 0.04D, drops,
                                0.035F + random.nextFloat() * 0.03F));
                    }
                }
            }
        }
    }

    /** A block the liquid runs up against: something solid that is not that liquid itself. */
    static boolean isWall(ClientLevel level, BlockPos pos, TagKey<Fluid> tag) {
        return !level.getFluidState(pos).is(tag) && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    // ---------------------------------------------------------------------
    // rain on the water
    // ---------------------------------------------------------------------

    private static void rain(Minecraft mc, ClientLevel level, RandomSource random, Player player, float amount) {
        float rain = level.getRainLevel(1.0F);
        if (rain < 0.2F) {
            return;
        }
        int tries = Math.round(rain * (level.getThunderLevel(1.0F) > 0.5F ? 46.0F : 30.0F) * amount);
        for (int i = 0; i < tries; i++) {
            int x = Mth.floor(player.getX()) + random.nextInt(RAIN_RANGE * 2 + 1) - RAIN_RANGE;
            int z = Mth.floor(player.getZ()) + random.nextInt(RAIN_RANGE * 2 + 1) - RAIN_RANGE;
            BlockPos pos = openWater(level, x, z);
            if (pos == null || !level.isRainingAt(pos.above())) {
                continue;
            }
            double surface = pos.getY() + level.getFluidState(pos).getHeight(level, pos);
            double px = x + 0.1D + random.nextDouble() * 0.8D;
            double pz = z + 0.1D + random.nextDouble() * 0.8D;
            mc.particleEngine.add(new Ripple(level, px, surface + 0.015D, pz, ripples, 0.22F + random.nextFloat() * 0.22F, 9 + random.nextInt(6), 0.7F));
            if (random.nextInt(4) == 0) {
                mc.particleEngine.add(new Droplet(level, px, surface + 0.04D, pz, (random.nextDouble() - 0.5D) * 0.03D, 0.08D + random.nextDouble() * 0.07D,
                        (random.nextDouble() - 0.5D) * 0.03D, drops, 0.025F + random.nextFloat() * 0.02F).noRipple());
            }
        }
    }

    // ---------------------------------------------------------------------
    // the particles
    // ---------------------------------------------------------------------

    /** A particle lying flat on the water (seen from above and below). */
    private abstract static class FlatParticle extends TextureSheetParticle {
        private static final Quaternionf UP = new Quaternionf().rotationX(-Mth.HALF_PI);
        private static final Quaternionf DOWN = new Quaternionf().rotationX(Mth.HALF_PI);

        /** Glowing (lava): drawn at full brightness. */
        boolean glow;

        FlatParticle(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            this.gravity = 0.0F;
            this.hasPhysics = false;
            this.xd = this.yd = this.zd = 0.0D;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return this.glow ? 0xF000F0 : super.getLightColor(partialTick);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
            // a little higher the farther off it is: there the water's own surface would show through it in stripes
            net.minecraft.world.phys.Vec3 eye = camera.getPosition();
            float x = (float) (Mth.lerp(partialTicks, this.xo, this.x) - eye.x);
            float y = (float) (Mth.lerp(partialTicks, this.yo, this.y) - eye.y);
            float z = (float) (Mth.lerp(partialTicks, this.zo, this.z) - eye.z);
            float lift = Math.min(0.08F, Mth.sqrt(x * x + y * y + z * z) * 0.0015F);
            this.renderRotatedQuad(buffer, y + lift >= 0.0F ? DOWN : UP, x, y + lift, z, partialTicks);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return WaterSheet.TYPE;
        }
    }

    /** A ring spreading on the surface and fading. */
    static final class Ripple extends FlatParticle {
        private final float size;
        private final float strength;

        Ripple(ClientLevel level, double x, double y, double z, SpriteSet sprites, float size, int lifetime, float strength) {
            super(level, x, y, z);
            this.size = size;
            this.strength = strength;
            this.lifetime = lifetime;
            this.setColor(0.86F, 0.95F, 1.0F);
            this.pickSprite(sprites);
            this.quadSize = size * 0.15F;
            this.alpha = strength;
        }

        @Override
        public float getQuadSize(float partialTicks) {
            float t = Mth.clamp((this.age + partialTicks) / this.lifetime, 0.0F, 1.0F);
            float out = 1.0F - (1.0F - t) * (1.0F - t);
            return this.size * (0.15F + 0.85F * out);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = this.strength * (1.0F - t) * (1.0F - t * 0.5F);
        }

        /** A ring on lava: orange, glowing, slower. */
        Ripple lava() {
            this.glow = true;
            this.setColor(1.0F, 0.95F, 0.6F);
            this.lifetime = this.lifetime * 3 / 2;
            return this;
        }
    }

    /** A patch of foam floating on the water: drifts, grows a little, fades. */
    static final class Foam extends FlatParticle {
        private final float size;

        Foam(ClientLevel level, double x, double y, double z, double vx, double vz, SpriteSet sprites, float size) {
            super(level, x, y, z);
            this.xd = vx;
            this.zd = vz;
            this.friction = 0.93F;
            this.size = size;
            this.quadSize = size;
            this.lifetime = 30 + this.random.nextInt(30);
            float shade = 0.92F + this.random.nextFloat() * 0.08F;
            this.setColor(shade, shade, 1.0F);
            this.alpha = 0.0F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = 0.85F * Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 2.5F));
            this.quadSize = this.size * (1.0F + 0.35F * t);
            if (this.glow) {
                // a crust cooling: white-hot yellow to dark, almost black red
                float cool = Math.min(1.0F, t * 1.8F);
                this.setColor(1.0F - 0.75F * cool, 0.95F - 0.87F * cool, 0.55F - 0.52F * cool);
            }
        }

        /** A bit of glowing crust on lava. */
        Foam lava() {
            this.glow = true;
            this.setColor(1.0F, 0.95F, 0.55F);
            this.lifetime += 30;
            return this;
        }
    }

    /**
     * A drop of water thrown up: falls back and, on the water, leaves a small ring. A drop of lava glows, and smokes
     * where it lands.
     */
    static final class Droplet extends TextureSheetParticle {
        private boolean ripple = true;
        private boolean lava;

        Droplet(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, float size) {
            super(level, x, y, z);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.gravity = 0.9F;
            this.friction = 0.98F;
            this.hasPhysics = true;
            this.lifetime = 50;
            this.quadSize = size;
            this.setColor(0.78F, 0.9F, 1.0F);
            this.alpha = 0.9F;
            this.pickSprite(sprites);
        }

        Droplet noRipple() {
            this.ripple = false;
            return this;
        }

        Droplet lava() {
            this.lava = true;
            this.setColor(1.0F, 0.55F + this.random.nextFloat() * 0.25F, 0.12F);
            this.alpha = 1.0F;
            return this;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return this.lava ? 0xF000F0 : super.getLightColor(partialTick);
        }

        @Override
        public void tick() {
            super.tick();
            if (this.removed) {
                return;
            }
            BlockPos at = BlockPos.containing(this.x, this.y, this.z);
            FluidState fluid = this.level.getFluidState(at);
            TagKey<Fluid> tag = this.lava ? FluidTags.LAVA : FluidTags.WATER;
            if (this.yd < 0.0D && fluid.is(tag) && this.y < at.getY() + fluid.getHeight(this.level, at)) {
                this.remove();
                if (this.ripple && ripples != null) {
                    Ripple ring = new Ripple(this.level, this.x, at.getY() + fluid.getHeight(this.level, at) + 0.016D, this.z, ripples,
                            0.18F + this.quadSize * 2.0F, 8, 0.5F);
                    Minecraft.getInstance().particleEngine.add(this.lava ? ring.lava() : ring);
                }
            } else if (this.onGround || this.lava && !fluid.isEmpty() && !fluid.is(tag)) {
                this.remove();
                if (this.lava) {
                    this.level.addParticle(ParticleTypes.SMOKE, this.x, this.y + 0.05D, this.z, 0.0D, 0.03D, 0.0D);
                }
            }
        }

        @Override
        public ParticleRenderType getRenderType() {
            return WaterSheet.TYPE;
        }
    }
}
