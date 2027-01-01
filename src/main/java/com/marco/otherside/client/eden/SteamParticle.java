package com.marco.otherside.client.eden;

import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.eden.Boiling;
import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenLand;
import com.marco.otherside.eden.Steam;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

/** 1.105.0: a puff of steam: leaves the boiling water fast and small, slows, widens and is gone in the air. */
public class SteamParticle extends TextureSheetParticle {

    /**
     * Blended, hiding nothing behind it, and without the game's cut of whatever is fainter than a tenth, which would give it an edge. (A shader
     * pack draws particles with a program of its own and knows only the game's: there it is left.)
     */
    private static final ParticleRenderType MIST = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (CinematicShader.irisShaders()) {
                return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        }

        @Override
        public String toString() {
            return "OTHERSIDE_STEAM";
        }
    };

    private final float wide;
    private final float thick;
    private final float spin;
    private final double drift;

    protected SteamParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.xd = dx + (this.random.nextDouble() - 0.5D) * 0.012D;
        this.yd = dy + 0.05D + this.random.nextDouble() * 0.04D;
        this.zd = dz + (this.random.nextDouble() - 0.5D) * 0.012D;
        this.lifetime = 46 + this.random.nextInt(44);
        this.wide = 1.0F + this.random.nextFloat() * 1.1F;
        // (a pack blends as light does, in which white weighs more)
        this.thick = (0.42F + this.random.nextFloat() * 0.30F) * (CinematicShader.irisShaders() ? 0.45F : 1.0F);
        this.drift = this.random.nextDouble() * Math.PI * 2.0D;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.03F;
        this.hasPhysics = false;
        this.alpha = 0.0F;
        this.quadSize = 0.2F;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float t = this.age / (float) this.lifetime;
        this.roll += this.spin * (1.0F - t);
        this.xd += Math.cos(this.drift + this.age * 0.05D) * 0.0007D + 0.0003D;
        this.zd += Math.sin(this.drift + this.age * 0.05D) * 0.0007D;
        this.yd = Mth.lerp(0.035D, this.yd, 0.022D);
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.97D;
        this.zd *= 0.97D;
        // (it is there at once, and takes its time to go)
        this.alpha = this.thick * Mth.sin((float) Math.PI * (float) Math.pow(t, 0.45D))
                // (and does not stand before the eyes of who is in it)
                * (float) Mth.clamp((Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new net.minecraft.world.phys.Vec3(this.x, this.y, this.z)) - 2.2D) / 4.5D, 0.0D, 1.0D);
    }

    @Override
    public float getQuadSize(float partial) {
        float t = (this.age + partial) / this.lifetime;
        return this.wide * (0.28F + 0.72F * (1.0F - (1.0F - t) * (1.0F - t)));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return MIST;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public SteamParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            SteamParticle steam = new SteamParticle(level, x, y, z, dx, dy, dz);
            steam.pickSprite(this.sprites);
            return steam;
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ over the water

    private static final int FAR = 30;

    /** Each tick, over some of the boiling water that is open to the sky round whoever looks. */
    static void rise(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused() || level.dimension() != CrimsonEden.LEVEL || minecraft.getCameraEntity() == null) {
            return;
        }
        RandomSource random = level.random;
        BlockPos eye = BlockPos.containing(minecraft.gameRenderer.getMainCamera().getPosition());
        // (part of what the place is: with the mod's particles off there is still some of it)
        int tries = Math.round(90 * Math.max(0.5F, Math.min(1.2F, ParticleSettings.level().amount)));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            // more of it near by than far off
            double a = random.nextDouble() * Math.PI * 2.0D;
            double far = Math.pow(random.nextDouble(), 0.65D) * FAR;
            int x = eye.getX() + Mth.floor(Math.cos(a) * far);
            int z = eye.getZ() + Mth.floor(Math.sin(a) * far);
            at.set(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
            if (at.getY() > eye.getY() + FAR || !level.getFluidState(at).is(FluidTags.WATER)) {
                // (under a crown, or under a lily: look at the height of the ponds too)
                at.setY(EdenLand.SEA - 1);
                if (!level.getFluidState(at).is(FluidTags.WATER) || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                    continue;
                }
            }
            if (!Boiling.boils(level, at)) {
                continue;
            }
            double px = x + random.nextDouble();
            double pz = z + random.nextDouble();
            double py = at.getY() + level.getFluidState(at).getHeight(level, at);
            int roll = random.nextInt(10);
            if (roll < 4) {
                level.addParticle(Steam.STEAM.get(), px, py + 0.1D, pz, 0.0D, 0.0D, 0.0D);
            } else if (roll < 7 && far < 14.0D) {
                level.addParticle(ParticleTypes.BUBBLE_POP, px, py + 0.02D, pz, 0.0D, 0.01D, 0.0D);
            } else if (roll == 7 && random.nextInt(28) == 0 && far < 12.0D) {
                level.playLocalSound(px, py, pz, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.AMBIENT, 0.45F, 0.55F + random.nextFloat() * 0.25F, false);
            }
        }
    }
}
