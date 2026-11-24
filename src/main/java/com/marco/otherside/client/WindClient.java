package com.marco.otherside.client;

import com.marco.otherside.world.WaterParticles;
import com.marco.otherside.world.WindWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The wind ({@link WindWeather}) on the client (at most {@link #MAX_ALIVE} of its particles at once; snow and grass are
 * only looked for while some lie near, {@link #scanGround}): a few faint streaks of air and bits of grass and leaf carried along
 * past the player, snow blown off snowy ground ({@link #snow}), more leaves falling from the trees ({@link LeafEffects}), a soft sound, and the grass and flowers
 * swaying (the cutout terrain shader, {@code shaders/core/rendertype_cutout.vsh} in the built-in pack
 * {@code resourcepacks/plant_sway}, bends the tops of plants by the {@code OthersideWind} uniform set here every frame;
 * the pack is only added without Sodium / Iris / Embeddium: {@link #swayAvailable}).
 */
public final class WindClient {

    private static int left;
    private static int total;
    private static float angle;
    /** 1.53.0: the way the air moves as shown: turns toward {@link #angle} a little each tick (a new rain veers the wind round). */
    private static float shownAngle;
    private static boolean angleKnown;
    private static float shown;
    private static float shownO;
    private static SpriteSet sprites;
    private static WindSound sound;
    /** Development aid (the demo): the wind as if it blew this hard, whatever the weather (negative: off). */
    public static float forced = -1.0F;
    /** Streak of wisps, head first. */
    private static final int TAIL = 3;
    /** The wind's own particles alive now (streaks, snow, blown bits), and the most there may be. */
    static int alive;
    static final int MAX_ALIVE = 220;
    /** The most there may be with the player's particle settings. */
    private static int limit = MAX_ALIVE;
    /** Whether snow / grass lies near the player (looked for every {@link #SCAN_TICKS} on a coarse grid). */
    private static boolean snowNear;
    private static boolean grassNear;
    private static int scan;
    private static final int SCAN_TICKS = 40;
    private static ClientLevel lastLevel;

    private WindClient() {
    }

    public static void init() {
        WindWeather.clientWind = payload -> {
            left = payload.left();
            total = payload.total();
            angle = payload.angle();
            if (!angleKnown) {
                angleKnown = true;
                shownAngle = angle;
            }
        };
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.WIND_WISP.get(), set -> {
            sprites = set;
            return (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new Wisp(level, x, y, z, vx, vy, vz, set, 0.1F, 0.3F);
        });
    }

    /**
     * Whether the plants can sway: the swaying is done in the vanilla terrain shader, which Sodium, Iris and Embeddium
     * replace (Sodium reports a mod that changes it as an error), so with them the shader is left alone.
     */
    private static final boolean SWAY = swayAvailable();

    public static boolean swayAvailable() {
        var mods = net.neoforged.fml.ModList.get();
        return !mods.isLoaded("sodium") && !mods.isLoaded("iris") && !mods.isLoaded("embeddium") && !mods.isLoaded("oculus");
    }

    /** 0..1 right now (smoothed). */
    public static float strength(float partialTick) {
        return Mth.lerp(partialTick, shownO, shown);
    }

    /** The way the wind blows, as a unit vector (x, z). */
    public static float dirX() {
        return -Mth.sin(shownAngle * Mth.DEG_TO_RAD);
    }

    public static float dirZ() {
        return Mth.cos(shownAngle * Mth.DEG_TO_RAD);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            left = 0;
            shown = shownO = 0.0F;
            return;
        }
        if (level != lastLevel) {
            lastLevel = level;
            alive = 0;
        }
        if (mc.isPaused()) {
            return;
        }
        if (left > 0) {
            left--;
        }
        // the wind veers round to its new way at up to 1.5 degrees a tick, the shorter way
        shownAngle += Mth.clamp(Mth.wrapDegrees(angle - shownAngle), -1.5F, 1.5F);
        // 1.53.0: a rain brings its own wind (the stronger the rain, the harder), so the wind blows at least that hard
        float target = forced >= 0.0F ? forced : Math.max(WindWeather.strength(left, total), RainClient.wind());
        shownO = shown;
        shown += Mth.clamp(target - shown, -0.02F, 0.02F);
        float strength = shown;
        if (strength <= 0.01F) {
            return;
        }
        if (sound == null || sound.isStopped()) {
            sound = new WindSound();
            mc.getSoundManager().play(sound);
        }
        float amount = ParticleSettings.amount();
        if (amount <= 0.0F || sprites == null) {
            return;
        }
        limit = Math.round(MAX_ALIVE * amount);
        RandomSource random = level.random;
        Player player = mc.player;
        double dx = dirX();
        double dz = dirZ();
        if (--scan <= 0) {
            scan = SCAN_TICKS;
            scanGround(level, player);
        }
        // faint streaks of air
        int streaks = (int) (strength * 1.2F * amount + random.nextFloat());
        for (int i = 0; i < streaks && alive < limit; i++) {
            double x = player.getX() - dx * 9.0D + (random.nextDouble() - 0.5D) * 24.0D;
            double z = player.getZ() - dz * 9.0D + (random.nextDouble() - 0.5D) * 24.0D;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            double y = Math.max(ground + 0.3D, player.getY() - 1.0D) + random.nextDouble() * 4.0D;
            double speed = (0.25D + random.nextDouble() * 0.2D) * strength;
            float size = 0.07F + random.nextFloat() * 0.05F;
            for (int k = 0; k < TAIL; k++) {
                double back = k * size * 0.6D;
                float fade = 1.0F - k / (float) TAIL;
                mc.particleEngine.add(new Wisp(level, x - dx * back, y, z - dz * back, dx * speed, 0.0D, dz * speed, sprites,
                        size * (0.5F + 0.5F * fade), 0.28F * fade * strength));
            }
        }
        if (snowNear) {
            snow(mc, level, random, player, strength, amount);
        }
        // a few bits of grass and leaf lifted from the ground and carried along
        int bits = LeafEffects.sprites() == null || !grassNear ? 0 : (int) (strength * 1.5F * amount + random.nextFloat());
        for (int i = 0; i < bits && alive < limit; i++) {
            int x = Mth.floor(player.getX()) + random.nextInt(25) - 12;
            int z = Mth.floor(player.getZ()) + random.nextInt(25) - 12;
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            BlockState state = level.getBlockState(top);
            // grass, flowers and leaves only: never water (it is "replaceable by trees" too, and would give blue bits)
            boolean plant = state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.LEAVES);
            if (!state.getFluidState().isEmpty() || !plant && !state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                continue;
            }
            int colour = LeafEffects.colour(mc, level, state, top);
            mc.particleEngine.add(new LeafEffects.Leaf(level, x + random.nextDouble(), top.getY() + 1.1D + random.nextDouble() * 0.4D, z + random.nextDouble(),
                    LeafEffects.sprites(), colour, 0.0F, strength));
        }
    }

    /**
     * Snow blown along: where the ground is snow (snow layers, snow blocks, powder snow), the wind lifts puffs of it
     * that fly low along the ground, swirling, and fade.
     */
    private static void snow(Minecraft mc, ClientLevel level, RandomSource random, Player player, float strength, float amount) {
        double dx = dirX();
        double dz = dirZ();
        int tries = Math.round(strength * 20.0F * amount);
        for (int i = 0; i < tries && alive < limit; i++) {
            int x = Mth.floor(player.getX()) + random.nextInt(33) - 16;
            int z = Mth.floor(player.getZ()) + random.nextInt(33) - 16;
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
            BlockState state = level.getBlockState(top);
            if (!state.is(BlockTags.SNOW)) {
                continue;
            }
            double ground = top.getY() + state.getShape(level, top).max(net.minecraft.core.Direction.Axis.Y);
            // a little gust of snow: a few puffs together
            int puffs = 1 + random.nextInt(3);
            double bx = x + random.nextDouble();
            double bz = z + random.nextDouble();
            for (int k = 0; k < puffs; k++) {
                double speed = (0.18D + random.nextDouble() * 0.22D) * strength;
                mc.particleEngine.add(new SnowPuff(level, bx + (random.nextDouble() - 0.5D) * 0.6D, ground + 0.3D + random.nextDouble() * 0.7D,
                        bz + (random.nextDouble() - 0.5D) * 0.6D, dx * speed, 0.03D + random.nextDouble() * 0.05D, dz * speed, sprites));
            }
        }
    }

    /** Looks on a coarse grid (every 4 blocks, 32 across) round the player for snow and for grass. */
    private static void scanGround(ClientLevel level, Player player) {
        snowNear = false;
        grassNear = false;
        int px = Mth.floor(player.getX());
        int pz = Mth.floor(player.getZ());
        for (int x = -16; x <= 16 && !(snowNear && grassNear); x += 4) {
            for (int z = -16; z <= 16; z += 4) {
                BlockPos top = new BlockPos(px + x, level.getHeight(Heightmap.Types.WORLD_SURFACE, px + x, pz + z) - 1, pz + z);
                BlockState state = level.getBlockState(top);
                if (state.is(BlockTags.SNOW)) {
                    snowNear = true;
                } else if (state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || state.is(BlockTags.REPLACEABLE_BY_TREES)
                        && state.getFluidState().isEmpty() || state.is(BlockTags.FLOWERS)) {
                    grassNear = true;
                }
            }
        }
    }

    /** A puff of blown snow: flies along low, swirling up and down, and is gone as soon as it touches a block. */
    static final class SnowPuff extends TextureSheetParticle {
        private final float phase;

        SnowPuff(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.friction = 0.99F;
            this.gravity = 0.02F;
            this.hasPhysics = true;
            this.lifetime = 40 + this.random.nextInt(40);
            this.quadSize = 0.05F + this.random.nextFloat() * 0.07F;
            this.phase = this.random.nextFloat() * Mth.TWO_PI;
            this.setColor(1.0F, 1.0F, 1.0F);
            alive++;
            this.alpha = 0.0F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            // swirling: a little up and down as it goes
            this.yd += Mth.sin(this.age * 0.35F + this.phase) * 0.006D;
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = 0.9F * Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 2.5F));
        }

        /** Touching a block (any side) ends it. */
        @Override
        public void move(double x, double y, double z) {
            double ox = this.x;
            double oy = this.y;
            double oz = this.z;
            super.move(x, y, z);
            if (Math.abs(this.x - ox - x) > 1.0E-6D || Math.abs(this.y - oy - y) > 1.0E-6D || Math.abs(this.z - oz - z) > 1.0E-6D) {
                this.remove();
            }
        }

        @Override
        public void remove() {
            if (!this.removed) {
                alive = Math.max(0, alive - 1);
            }
            super.remove();
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    /**
     * Every frame, before the terrain: how far the plants bend (a light breeze always, {@link PlantSway#BREEZE}, more in
     * the wind), which way, and the time (seconds) for their swaying; for the vanilla shader and for Sodium's.
     */
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float seconds = ((mc.level.getGameTime() % 72000L) + partialTick) / 20.0F;
        // the player's particle settings: no swaying when off, less when optimized
        ParticleSettings.Level setting = ParticleSettings.level();
        float sway = setting == ParticleSettings.Level.OFF ? 0.0F : setting == ParticleSettings.Level.OPTIMIZED ? 0.6F : 1.0F;
        float bend = Math.max(PlantSway.BREEZE, strength(partialTick)) * sway;
        PlantSway.set(bend, dirX(), dirZ(), seconds);
        ShaderInstance shader = GameRenderer.getRendertypeCutoutShader();
        if (shader != null && SWAY) {
            shader.safeGetUniform("OthersideWind").set(bend, dirX(), dirZ(), seconds);
        }
    }

    /** The soft sound of the wind: follows its strength, stops when it is calm. */
    private static final class WindSound extends AbstractTickableSoundInstance {
        WindSound() {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.volume = 0.01F;
            this.pitch = 0.5F;
        }

        @Override
        public void tick() {
            if (shown <= 0.01F) {
                this.stop();
                return;
            }
            this.volume = 0.07F * shown;
            this.pitch = 0.45F + 0.1F * shown;
        }
    }

    /** A faint streak of air: fades in, goes along with the wind, fades out. */
    static final class Wisp extends TextureSheetParticle {
        private final float brightness;

        Wisp(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, float size, float brightness) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.friction = 1.0F;
            this.gravity = 0.0F;
            this.hasPhysics = false;
            this.lifetime = 30 + this.random.nextInt(15);
            this.quadSize = size;
            this.brightness = brightness;
            this.setColor(0.95F, 0.98F, 1.0F);
            this.alpha = 0.0F;
            this.pickSprite(sprites);
            alive++;
        }

        @Override
        public void remove() {
            if (!this.removed) {
                alive = Math.max(0, alive - 1);
            }
            super.remove();
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = Math.min(1.0F, Math.min(t * 5.0F, (1.0F - t) * 3.0F)) * this.brightness;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
