package com.marco.otherside.client;

import com.marco.otherside.world.SpiritWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * The Soul Force on the client: while it blows (only in the Spirit Dimension), streaks of pale wisps (a bright head
 * and a fading tail, moving together) stream past the player along the wind, a few soul flames drift up from the ground, and a soft howl rises and falls with it. The server says when
 * a gust starts ({@link SpiritWeather.WindSync}); its strength is then counted down here.
 */
public final class SoulWindClient {

    private static int left;
    private static int total;
    private static float angle;
    private static WindSound sound;
    private static SpriteSet sprites;
    /** Wisps in a streak, head first. */
    private static final int TAIL = 6;

    private SoulWindClient() {
    }

    public static void init() {
        SpiritWeather.clientWind = payload -> {
            left = payload.left();
            total = payload.total();
            angle = payload.angle();
        };
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SpiritWeather.SOUL_WISP.get(), set -> {
            sprites = set;
            return new WispProvider(set);
        });
    }

    /** The way the wind blows (yaw, degrees). */
    public static float angle() {
        return angle;
    }

    /** 0..1 right now (0 outside the Spirit Dimension). */
    public static float strength() {
        return SpiritClient.inSpirit() ? SpiritWeather.strength(left, total) : 0.0F;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            left = 0;
            return;
        }
        if (left > 0 && !mc.isPaused()) {
            left--;
        }
        float strength = strength();
        if (strength <= 0.0F) {
            return;
        }
        if (sound == null || sound.isStopped()) {
            sound = new WindSound();
            mc.getSoundManager().play(sound);
        }
        if (mc.isPaused()) {
            return;
        }
        ClientLevel level = mc.level;
        Player player = mc.player;
        RandomSource random = level.random;
        double dx = -Mth.sin(angle * Mth.DEG_TO_RAD);
        double dz = Mth.cos(angle * Mth.DEG_TO_RAD);
        int streaks = sprites == null ? 0 : Math.round(strength * 4.0F + random.nextFloat());
        for (int i = 0; i < streaks; i++) {
            // upwind of the player, so the streaks cross the view
            double x = player.getX() - dx * 10.0D + (random.nextDouble() - 0.5D) * 26.0D;
            double y = player.getY() - 1.0D + random.nextDouble() * 7.0D;
            double z = player.getZ() - dz * 10.0D + (random.nextDouble() - 0.5D) * 26.0D;
            double speed = (0.45D + random.nextDouble() * 0.35D) * strength;
            double vy = (random.nextDouble() - 0.4D) * 0.03D;
            float size = 0.16F + random.nextFloat() * 0.12F;
            for (int k = 0; k < TAIL; k++) {
                double back = k * size * 0.55D;
                float fade = 1.0F - k / (float) TAIL;
                mc.particleEngine.add(new Wisp(level, x - dx * back, y - vy * back, z - dz * back, dx * speed, vy, dz * speed, sprites,
                        size * (0.45F + 0.55F * fade), 0.85F * fade));
            }
        }
        if (random.nextFloat() < strength * 0.25F) {
            double x = player.getX() + (random.nextDouble() - 0.5D) * 16.0D;
            double z = player.getZ() + (random.nextDouble() - 0.5D) * 16.0D;
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            level.addParticle(ParticleTypes.SOUL, x, y + 0.1D, z, dx * 0.05D, 0.03D, dz * 0.05D);
        }
        if (random.nextInt(160) == 0) {
            level.playLocalSound(player.getX() + dx * 6.0D, player.getY() + 2.0D, player.getZ() + dz * 6.0D, SoundEvents.SOUL_ESCAPE.value(),
                    SoundSource.WEATHER, 0.5F * strength, 0.6F + random.nextFloat() * 0.3F, false);
        }
    }

    /** The howl of the wind: follows the strength, stops when it is calm. */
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
            float strength = strength();
            if (strength <= 0.0F) {
                this.stop();
                return;
            }
            this.volume = 0.32F * strength;
            this.pitch = 0.45F + 0.15F * strength;
        }
    }

    /** A pale cyan wisp carried by the wind: fades in, streams along, fades out. */
    private static final class Wisp extends TextureSheetParticle {
        private final float brightness;

        Wisp(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            this(level, x, y, z, vx, vy, vz, sprites, 0.08F + level.random.nextFloat() * 0.1F, 0.7F);
        }

        Wisp(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, float size, float brightness) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.friction = 0.99F;
            this.gravity = 0.0F;
            this.hasPhysics = false;
            this.lifetime = 34 + this.random.nextInt(14);
            this.quadSize = size;
            this.brightness = brightness;
            this.setColor(0.75F + this.random.nextFloat() * 0.25F, 0.95F, 1.0F);
            this.alpha = 0.0F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = Math.min(1.0F, Math.min(t * 5.0F, (1.0F - t) * 3.0F)) * this.brightness;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return 0xF000F0;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    private record WispProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Wisp createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new Wisp(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
