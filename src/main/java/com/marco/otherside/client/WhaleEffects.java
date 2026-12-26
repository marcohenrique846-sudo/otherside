package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.whale.HumpbackWhaleEntity;
import com.marco.otherside.whale.WhaleBack;
import com.marco.otherside.whale.WhalePose;
import com.marco.otherside.world.WaterParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.92.0: the water about a whale. As each stretch of her back breaks the surface, from the head to the flukes, water is
 * thrown aside there and a ring of foam pushed off, and for some seconds it runs down her flanks (the sheets are drawn by
 * {@code renderer.WhaleWaterLayer}, from {@link #wet}) and drips off her edges. At the surface she blows a spout from her
 * blowhole at each breath and pushes a wake; her flukes splash as they go under.
 * <p>
 * This is part of the creature, so some of it is always there; the particle settings decide how much.
 */
public final class WhaleEffects {

    /** Along her back, from the front: the piece, z, the height of her back there and half her width (units). */
    private static final double[][] STATIONS = {
            {WhalePose.HEAD, -38.0D, 13.0D, 6.0D}, {WhalePose.HEAD, -31.0D, 14.0D, 6.0D}, {WhalePose.HEAD, -24.0D, 14.0D, 6.0D},
            {WhalePose.HEAD, -17.0D, 14.0D, 7.0D}, {WhalePose.TRUNK, -9.0D, 15.0D, 7.5D}, {WhalePose.TRUNK, 0.0D, 15.0D, 7.5D},
            {WhalePose.TRUNK, 9.0D, 15.0D, 7.5D}, {WhalePose.REAR, 20.0D, 14.0D, 5.5D}, {WhalePose.TAIL, 31.0D, 12.0D, 3.5D},
            {WhalePose.TIP, 38.0D, 12.0D, 2.5D}, {WhalePose.FLUKES, 44.0D, 8.2D, 9.0D}};
    /** How long (ticks) water runs off her after she comes up. */
    private static final float DRAIN = 130.0F;
    private static final int FAR = 112;
    /** For the demo's log. */
    public static int surfacings;
    public static int spouts;

    private static final class Water {
        final float[] wet = new float[STATIONS.length];
        final boolean[] out = new boolean[STATIONS.length];
        final double[] height = new double[STATIONS.length];
        boolean known;
        int breaths = -1;
        int spout;
        int quiet;
    }

    private static final Map<HumpbackWhaleEntity, Water> WATER = new WeakHashMap<>();
    private static SpriteSet mist;

    private WhaleEffects() {
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.WHALE_MIST.get(), set -> {
            mist = set;
            return (type, level, x, y, z, vx, vy, vz) -> new Mist(level, x, y, z, vx, vy, vz, set, 0.6F);
        });
    }

    /** How much water (0..1) still runs off her at {@code z} (units, along her at rest). */
    public static float wet(HumpbackWhaleEntity whale, double z) {
        Water water = WATER.get(whale);
        if (water == null) {
            return 0.0F;
        }
        int last = STATIONS.length - 1;
        if (z <= STATIONS[0][1]) {
            return water.wet[0];
        }
        for (int i = 0; i < last; i++) {
            if (z <= STATIONS[i + 1][1]) {
                return Mth.lerp((float) ((z - STATIONS[i][1]) / (STATIONS[i + 1][1] - STATIONS[i][1])), water.wet[i], water.wet[i + 1]);
            }
        }
        return water.wet[last];
    }

    /** The whale the player rides, and how she headed when the last frame was drawn. */
    private static HumpbackWhaleEntity ridden;
    private static float headed;

    /** Whoever stands on her looks round with her as she turns: going straight ahead stays going along her back. */
    public static void onFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) {
        var player = Minecraft.getInstance().player;
        if (player == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        HumpbackWhaleEntity whale = player.isSpectator() || player.isPassenger() || player.getAbilities().flying || WhaleBack.in(player.level()).isEmpty()
                ? null : WhaleBack.on(player);
        if (whale != null) {
            float heads = Mth.rotLerp(event.getPartialTick().getGameTimeDeltaPartialTick(true), whale.yRotO, whale.getYRot());
            if (whale == ridden) {
                float turn = Mth.wrapDegrees(heads - headed);
                if (Math.abs(turn) < 10.0F) {
                    player.setYRot(player.getYRot() + turn);
                    player.yRotO += turn;
                }
            }
            headed = heads;
        }
        ridden = whale;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || mist == null || WaterEffects.ripples() == null) {
            return;
        }
        float amount = Math.max(0.45F, ParticleSettings.amount());
        for (HumpbackWhaleEntity whale : WhaleBack.in(level)) {
            if (whale.isAlive() && whale.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) < FAR * FAR) {
                tick(mc, level, whale, WATER.computeIfAbsent(whale, w -> new Water()), amount);
            }
        }
    }

    /** The surface of the water over (or under) her, or NaN with none there. */
    private static double surface(ClientLevel level, Vec3 at) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(at.x, at.y - 1.5D, at.z);
        for (int i = 0; i < 4 && !level.getFluidState(pos).is(FluidTags.WATER); i++) {
            pos.move(0, -1, 0);
        }
        if (!level.getFluidState(pos).is(FluidTags.WATER)) {
            return Double.NaN;
        }
        for (int i = 0; i < 14 && level.getFluidState(pos.above()).is(FluidTags.WATER); i++) {
            pos.move(0, 1, 0);
        }
        return level.getBlockState(pos.above()).isAir() ? pos.getY() + level.getFluidState(pos).getHeight(level, pos) : Double.NaN;
    }

    private static void tick(Minecraft mc, ClientLevel level, HumpbackWhaleEntity whale, Water water, float amount) {
        RandomSource random = level.random;
        double surface = surface(level, whale.position().add(0.0D, 1.4D, 0.0D));
        WhalePose pose = whale.settled();
        Vec3 along = pose.at(WhalePose.TRUNK, 0.0D, 0.0D, -1.0D).subtract(pose.at(WhalePose.TRUNK, 0.0D, 0.0D, 0.0D)).normalize();
        Vec3 side = new Vec3(-along.z, 0.0D, along.x).normalize();
        double speed = Math.sqrt(Mth.square(whale.getX() - whale.xo) + Mth.square(whale.getZ() - whale.zo));
        if (water.quiet > 0) {
            water.quiet--;
        }
        for (int i = 0; i < STATIONS.length; i++) {
            double[] s = STATIONS[i];
            Vec3 top = pose.at((int) s[0], 0.0D, s[2], s[1]);
            double half = s[3] * WhalePose.UNIT;
            boolean out = !Double.isNaN(surface) && top.y > surface + 0.04D;
            double rise = top.y - water.height[i];
            water.height[i] = top.y;
            if (!water.known) {
                water.out[i] = out;
                continue;
            }
            if (out && !water.out[i]) {
                // this stretch of her breaks the surface
                boolean first = water.wet[i] < 0.35F;
                water.wet[i] = 1.0F;
                if (first && rise < 2.0D) {
                    float power = (float) Mth.clamp(rise * 7.0D, 0.25D, 1.0D);
                    burst(mc, level, random, top, along, side, half, surface, power, amount);
                    if (water.quiet == 0) {
                        water.quiet = 160;
                        surfacings++;
                        level.playLocalSound(top.x, surface, top.z, OtherSide.WHALE_SURFACE.get(), SoundSource.NEUTRAL, 3.0F, 0.92F + random.nextFloat() * 0.14F, false);
                    }
                }
            } else if (!out && water.out[i] && rise > -2.0D && i >= STATIONS.length - 2) {
                // her flukes go under
                burst(mc, level, random, new Vec3(top.x, surface, top.z), along, side, half * 0.8D, surface, 0.55F, amount);
                level.playLocalSound(top.x, surface, top.z, net.minecraft.sounds.SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.NEUTRAL, 1.6F, 0.55F, false);
            }
            water.out[i] = out;
            if (water.wet[i] > 0.0F) {
                water.wet[i] = Math.max(0.0F, water.wet[i] - 1.0F / DRAIN);
                if (out) {
                    drip(mc, level, random, pose, s, side, surface, water.wet[i], amount);
                }
            }
            if (out && speed > 0.015D && i < 8 && random.nextFloat() < amount * 0.55F) {
                wake(mc, level, random, top, along, side, half, surface, i == 0);
            }
        }
        water.known = true;
        if (whale.getBreaths() != water.breaths) {
            if (water.breaths >= 0) {
                water.spout = 16;
                spouts++;
            }
            water.breaths = whale.getBreaths();
        }
        if (water.spout > 0) {
            spout(mc, level, random, pose, along, side, water.spout--, amount);
        }
    }

    /** Water thrown aside, and foam pushed off, where a stretch of her back comes through the surface. */
    private static void burst(Minecraft mc, ClientLevel level, RandomSource random, Vec3 top, Vec3 along, Vec3 side, double half, double surface,
                              float power, float amount) {
        for (int i = 0; i < 2; i++) {
            mc.particleEngine.add(new WaterEffects.Ripple(level, top.x, surface + 0.02D + i * 0.004D, top.z, WaterEffects.ripples(),
                    (float) half * (1.7F + i * 0.9F + power * 0.5F), 26 + i * 10, 0.8F - i * 0.2F));
        }
        int drops = Math.round((14.0F + 26.0F * power) * amount);
        for (int i = 0; i < drops; i++) {
            double sign = random.nextBoolean() ? 1.0D : -1.0D;
            Vec3 at = top.add(side.scale(sign * half * (0.55D + random.nextDouble() * 0.5D))).add(along.scale((random.nextDouble() - 0.5D) * 1.5D));
            double out = 0.04D + random.nextDouble() * 0.13D * (0.5D + power);
            WaterEffects.Droplet drop = new WaterEffects.Droplet(level, at.x, surface + 0.1D, at.z, side.x * sign * out + along.x * 0.04D,
                    0.16D + random.nextDouble() * 0.34D * (0.4D + power), side.z * sign * out + along.z * 0.04D, WaterEffects.drops(),
                    0.07F + random.nextFloat() * 0.08F);
            mc.particleEngine.add(i % 3 == 0 ? drop : drop.noRipple());
        }
        int foam = Math.round((10.0F + 10.0F * power) * amount);
        for (int i = 0; i < foam; i++) {
            double sign = random.nextBoolean() ? 1.0D : -1.0D;
            Vec3 at = top.add(side.scale(sign * half * (1.0D + random.nextDouble() * 0.3D))).add(along.scale((random.nextDouble() - 0.5D) * 1.6D));
            if (!water(level, at, surface)) {
                continue;
            }
            double out = 0.03D + random.nextDouble() * 0.06D;
            mc.particleEngine.add(new WaterEffects.Foam(level, at.x, surface + 0.03D, at.z, side.x * sign * out, side.z * sign * out,
                    WaterEffects.foam(), 0.3F + random.nextFloat() * 0.35F));
        }
        for (int i = 0; i < 7 * amount * (0.5F + power); i++) {
            Vec3 at = top.add(side.scale((random.nextDouble() - 0.5D) * 2.4D * half)).add(along.scale((random.nextDouble() - 0.5D) * 1.4D));
            mc.particleEngine.add(new Mist(level, at.x, surface + 0.15D, at.z, (at.x - top.x) * 0.03D, 0.05D + random.nextDouble() * 0.07D, (at.z - top.z) * 0.03D,
                    mist, 0.3F + random.nextFloat() * 0.3F));
        }
    }

    private static boolean water(ClientLevel level, Vec3 at, double surface) {
        return level.getFluidState(BlockPos.containing(at.x, surface - 0.05D, at.z)).is(FluidTags.WATER);
    }

    /** Drops falling from the edges of her back while it drains. */
    private static void drip(Minecraft mc, ClientLevel level, RandomSource random, WhalePose pose, double[] s, Vec3 side, double surface, float wet, float amount) {
        if (random.nextFloat() > wet * amount * 1.1F) {
            return;
        }
        double sign = random.nextBoolean() ? 1.0D : -1.0D;
        Vec3 at = pose.at((int) s[0], sign * (s[3] + 0.4D), s[2] - random.nextDouble() * 1.5D, s[1] + (random.nextDouble() - 0.5D) * 7.0D);
        // (piece +x is her right when looking along her: the sign of the push is taken from where the drop is)
        Vec3 middle = pose.at((int) s[0], 0.0D, s[2], s[1]);
        double push = Math.signum(at.subtract(middle).dot(side));
        WaterEffects.Droplet drop = new WaterEffects.Droplet(level, at.x, at.y, at.z, side.x * push * 0.03D, 0.0D, side.z * push * 0.03D, WaterEffects.drops(),
                0.05F + random.nextFloat() * 0.06F);
        mc.particleEngine.add(drop);
    }

    /** Foam sliding off her flanks along the waterline as she swims. */
    private static void wake(Minecraft mc, ClientLevel level, RandomSource random, Vec3 top, Vec3 along, Vec3 side, double half, double surface, boolean bow) {
        double sign = random.nextBoolean() ? 1.0D : -1.0D;
        Vec3 at = top.add(side.scale(sign * (half + 0.05D + random.nextDouble() * 0.2D))).add(along.scale((random.nextDouble() - (bow ? 0.0D : 0.5D)) * 1.3D));
        if (!water(level, at, surface)) {
            return;
        }
        double out = 0.012D + random.nextDouble() * 0.02D;
        mc.particleEngine.add(new WaterEffects.Foam(level, at.x, surface + 0.024D, at.z, side.x * sign * out - along.x * 0.01D,
                side.z * sign * out - along.z * 0.01D, WaterEffects.foam(), 0.2F + random.nextFloat() * 0.22F));
        if (bow && random.nextInt(3) == 0) {
            mc.particleEngine.add(new WaterEffects.Ripple(level, at.x, surface + 0.02D, at.z, WaterEffects.ripples(), 1.5F, 24, 0.5F));
        }
    }

    /** Her breath: a burst of spray and mist out of the blowhole, strongest at its start. */
    private static void spout(Minecraft mc, ClientLevel level, RandomSource random, WhalePose pose, Vec3 along, Vec3 side, int left, float amount) {
        Vec3 at = pose.blowhole();
        double force = Mth.clamp(left / 11.0D, 0.25D, 1.0D);
        int drops = Math.round(9.0F * amount * (float) force) + 1;
        for (int i = 0; i < drops; i++) {
            double lean = (random.nextDouble() - 0.5D) * 0.16D;
            double fore = random.nextDouble() * 0.05D - 0.01D;
            WaterEffects.Droplet drop = new WaterEffects.Droplet(level, at.x, at.y, at.z, side.x * lean + along.x * fore,
                    (0.52D + random.nextDouble() * 0.3D) * force, side.z * lean + along.z * fore, WaterEffects.drops(), 0.05F + random.nextFloat() * 0.06F);
            mc.particleEngine.add(i % 4 == 0 ? drop : drop.noRipple());
        }
        int puffs = Math.round(8.0F * amount * (float) force) + 1;
        for (int i = 0; i < puffs; i++) {
            double lean = (random.nextDouble() - 0.5D) * 0.12D;
            double fore = (random.nextDouble() - 0.5D) * 0.05D;
            mc.particleEngine.add(new Mist(level, at.x, at.y + 0.1D, at.z, side.x * lean + along.x * fore, (0.3D + random.nextDouble() * 0.3D) * force,
                    side.z * lean + along.z * fore, mist, 0.3F + random.nextFloat() * 0.35F));
        }
        if (left == 16) {
            for (int i = 0; i < 8; i++) {
                level.addParticle(ParticleTypes.SPLASH, at.x + (random.nextDouble() - 0.5D) * 0.5D, at.y, at.z + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.1D, 0.0D);
            }
        }
    }

    /** A puff of fine spray: thrown up, spreading, slowing, thinning out. */
    static final class Mist extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float size;

        Mist(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, float size) {
            super(level, x, y, z);
            this.sprites = sprites;
            this.size = size;
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.gravity = 0.05F;
            this.friction = 0.88F;
            this.hasPhysics = false;
            this.lifetime = 24 + this.random.nextInt(16);
            this.roll = this.oRoll = this.random.nextInt(4) * Mth.HALF_PI;
            this.setColor(0.93F, 0.97F, 1.0F);
            this.alpha = 0.0F;
            this.quadSize = size * 0.4F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / this.lifetime;
            // (none right before one's eyes: up close a puff is only a big square)
            double near = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(this.x, this.y, this.z));
            this.alpha = 0.5F * Math.min(1.0F, t * 8.0F) * (1.0F - t) * (float) Mth.clamp((near - 2.0D) / 3.0D, 0.0D, 1.0D);
        }

        @Override
        public float getQuadSize(float partial) {
            float t = Mth.clamp((this.age + partial) / this.lifetime, 0.0F, 1.0F);
            return this.size * (0.35F + 0.85F * (1.0F - (1.0F - t) * (1.0F - t)));
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
