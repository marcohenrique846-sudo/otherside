package com.marco.otherside.client;

import com.marco.otherside.hearth.Hearthlands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * 1.88.0: the aura of the Violet Birch Forest: soft globes of light, cyan, violet or white, that rise out of the
 * undergrowth, drift slowly among the trunks breathing in and out, and fade. Spawned round the player while they are in
 * the forest ({@link #onClientTick}), more of them at night.
 */
public final class VioletAura extends TextureSheetParticle {

    private final float size;
    private final float phase;
    private final float peak;

    private VioletAura(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.985F;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.lifetime = 110 + this.random.nextInt(90);
        this.size = 0.35F + this.random.nextFloat() * 0.75F;
        this.xd = (this.random.nextDouble() - 0.5D) * 0.012D;
        this.yd = 0.003D + this.random.nextDouble() * 0.008D;
        this.zd = (this.random.nextDouble() - 0.5D) * 0.012D;
        float tint = this.random.nextFloat();
        if (tint < 0.38F) {
            setColor(0.45F, 0.95F, 1.0F);        // cyan
        } else if (tint < 0.78F) {
            setColor(0.74F, 0.5F, 1.0F);         // violet
        } else {
            setColor(0.97F, 0.96F, 1.0F);        // white
        }
        this.peak = 0.22F + this.random.nextFloat() * 0.2F;
        this.quadSize = 0.0F;
        this.alpha = 0.0F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }
        float life = (float) this.age / this.lifetime;
        this.xd += Mth.sin(this.age * 0.03F + this.phase) * 0.0004D;
        this.zd += Mth.cos(this.age * 0.027F + this.phase) * 0.0004D;
        float breath = 0.75F + 0.25F * Mth.sin(this.age * 0.09F + this.phase);
        // slow in and slow out: a smoothstep up over the first third, down over the last third
        float in = Mth.clamp(life * 3.0F, 0.0F, 1.0F);
        float out = Mth.clamp((1.0F - life) * 3.0F, 0.0F, 1.0F);
        in = in * in * (3.0F - 2.0F * in);
        out = out * out * (3.0F - 2.0F * out);
        this.quadSize = this.size * (0.6F + 0.4F * in) * (0.9F + 0.1F * breath);
        this.alpha = this.peak * in * out * breath;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Hearthlands.VIOLET_AURA.get(), set -> (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, vx, vy, vz) ->
                new VioletAura(level, x, y, z, set));
    }

    private static boolean inForest;

    /** Lets the aura rise round the player while they are in the Violet Birch Forest. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Hearthlands.LEVEL
                || mc.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        if (mc.player.tickCount % 20 == 0) {
            inForest = level.getBiome(mc.player.blockPosition()).is(Hearthlands.VIOLET_BIRCH_FOREST);
        }
        if (!inForest) {
            return;
        }
        var random = level.random;
        int n = (level.isNight() ? 3 : 1) + (random.nextInt(3) == 0 ? 1 : 0);
        for (int i = 0; i < n; i++) {
            int x = mc.player.getBlockX() + random.nextInt(41) - 20;
            int z = mc.player.getBlockZ() + random.nextInt(41) - 20;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(top - mc.player.getBlockY()) > 16 || !level.getBiome(new BlockPos(x, top, z)).is(Hearthlands.VIOLET_BIRCH_FOREST)) {
                continue;
            }
            level.addParticle(Hearthlands.VIOLET_AURA.get(), x + random.nextDouble(), top + 0.3D + random.nextDouble() * 3.5D,
                    z + random.nextDouble(), 0.0D, 0.0D, 0.0D);
        }
    }
}
