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
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Quaternionf;

/**
 * Leaves falling from the trees around the player (client only): from the underside of leaf blocks, in the leaves' own
 * colour (the biome's tint, or the block's colour for untinted ones), a leaf drifts down swaying side to side and
 * turning; it settles flat on the ground or floats on water, lies there a while and fades. With rain a breeze blows
 * them sideways and more fall; with the wind ({@link WindClient}, which a rain brings too since 1.53.0) more fall and it
 * carries them along.
 */
public final class LeafEffects {

    /** How far around the player (blocks) leaves are looked for. */
    static final int RANGE = 14;

    private static SpriteSet sprites;

    /** The leaf sprites (null before the particles are loaded). */
    static SpriteSet sprites() {
        return sprites;
    }

    private LeafEffects() {
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.FALLING_LEAF.get(), set -> {
            sprites = set;
            return (ParticleProvider<SimpleParticleType>) (type, level, x, y, z, vx, vy, vz) -> new Leaf(level, x, y, z, set, 0x5AA02A, 0.0F, 0.0F);
        });
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null || mc.isPaused() || sprites == null) {
            return;
        }
        float amount = ParticleSettings.amount();
        if (amount <= 0.0F) {
            return;
        }
        RandomSource random = level.random;
        float rain = level.getRainLevel(1.0F);
        float wind = WindClient.strength(1.0F);
        int tries = Math.round(110 * amount * (1.0F + rain + 0.6F * wind));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            pos.set(Mth.floor(player.getX()) + random.nextInt(RANGE * 2 + 1) - RANGE, Mth.floor(player.getY()) + random.nextInt(18) - 5,
                    Mth.floor(player.getZ()) + random.nextInt(RANGE * 2 + 1) - RANGE);
            BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.LEAVES) || random.nextFloat() > 0.45F || !level.getBlockState(pos.below()).isAir()) {
                continue;
            }
            mc.particleEngine.add(new Leaf(level, pos.getX() + 0.1D + random.nextDouble() * 0.8D, pos.getY() - 0.05D,
                    pos.getZ() + 0.1D + random.nextDouble() * 0.8D, sprites, colour(mc, level, state, pos), rain, wind));
        }
    }

    /** The colour of the leaves at {@code pos}: the biome's tint, or the block's own colour. */
    static int colour(Minecraft mc, ClientLevel level, BlockState state, BlockPos pos) {
        int colour = mc.getBlockColors().getColor(state, level, pos, 0);
        if (colour == -1) {
            colour = state.getMapColor(level, pos).col;
        }
        return colour;
    }

    /** A leaf: sways and turns on its way down, then lies flat (on the ground or floating on water) and fades. */
    static final class Leaf extends TextureSheetParticle {
        private final float phase;
        private final float sway;
        private final float spin;
        private final double windX;
        private final double windZ;
        private final double fall;
        private int landedAt = -1;
        /** Carried by the wind: counted among its particles. */
        private boolean counted;
        private boolean floating;
        private float flatTurn;

        Leaf(ClientLevel level, double x, double y, double z, SpriteSet sprites, int colour, float rain, float wind) {
            super(level, x, y, z);
            this.pickSprite(sprites);
            float shade = 0.85F + this.random.nextFloat() * 0.25F;
            this.setColor(Math.min(1.0F, (colour >> 16 & 255) / 255.0F * shade), Math.min(1.0F, (colour >> 8 & 255) / 255.0F * shade),
                    Math.min(1.0F, (colour & 255) / 255.0F * shade));
            this.quadSize = 0.08F + this.random.nextFloat() * 0.05F;
            this.lifetime = 400;
            this.gravity = 0.0F;
            this.friction = 1.0F;
            this.hasPhysics = true;
            this.phase = this.random.nextFloat() * Mth.TWO_PI;
            this.sway = 0.08F + this.random.nextFloat() * 0.06F;
            this.spin = (this.random.nextBoolean() ? 1 : -1) * (0.06F + this.random.nextFloat() * 0.1F);
            // a breeze, stronger in the rain; with the wind (since 1.53.0 also the rain's own wind, harder the stronger it
            // rains), along it and floating longer
            double breeze = 0.008D + rain * 0.03D;
            double blow = wind * (0.12D + this.random.nextDouble() * 0.08D);
            this.windX = WindClient.dirX() * (breeze + blow);
            this.windZ = WindClient.dirZ() * (breeze + blow);
            this.fall = (0.025D + this.random.nextDouble() * 0.02D + rain * 0.02D) * (1.0D - 0.5D * wind);
            this.counted = wind > 0.0F;
            if (this.counted) {
                WindClient.alive++;
            }
            this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
            this.flatTurn = this.roll;
            this.xd = this.yd = this.zd = 0.0D;
        }

        @Override
        public void tick() {
            if (this.landedAt < 0) {
                float t = this.age * this.sway + this.phase;
                this.xd = Mth.sin(t) * 0.035D + this.windX;
                this.zd = Mth.cos(t * 0.7F) * 0.02D + this.windZ;
                this.yd = -this.fall * (0.7D + 0.3D * Math.abs(Mth.cos(t)));
                this.oRoll = this.roll;
                this.roll += this.spin * Mth.cos(t);
            } else {
                this.oRoll = this.roll;
                this.xd *= 0.9D;
                this.zd *= 0.9D;
                this.yd = 0.0D;
            }
            super.tick();
            if (this.removed) {
                return;
            }
            if (this.landedAt < 0) {
                BlockPos at = BlockPos.containing(this.x, this.y, this.z);
                FluidState water = this.level.getFluidState(at);
                if (water.is(FluidTags.WATER) && this.y < at.getY() + water.getHeight(this.level, at) + 0.02D) {
                    // floating on the water
                    this.land(at.getY() + water.getHeight(this.level, at) + 0.015D);
                    this.floating = true;
                    this.xd = this.windX * 0.5D;
                    this.zd = this.windZ * 0.5D;
                } else if (this.onGround) {
                    this.land(this.y + 0.02D);
                    this.xd = this.zd = 0.0D;
                } else if (this.age > 300) {
                    this.remove();
                }
            } else {
                int resting = this.age - this.landedAt;
                int stay = this.floating ? 120 : 80;
                if (resting > stay) {
                    this.alpha = Math.max(0.0F, 1.0F - (resting - stay) / 30.0F);
                    if (this.alpha <= 0.0F) {
                        this.remove();
                    }
                }
            }
        }

        @Override
        public void remove() {
            if (this.counted && !this.removed) {
                WindClient.alive = Math.max(0, WindClient.alive - 1);
            }
            super.remove();
        }

        private void land(double y) {
            this.landedAt = this.age;
            this.hasPhysics = false;
            this.setPos(this.x, y, this.z);
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.flatTurn = this.roll;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
            if (this.landedAt < 0) {
                super.render(buffer, camera, partialTicks);
                return;
            }
            // lying flat, seen from above and below
            this.renderRotatedQuad(buffer, camera, new Quaternionf().rotationY(this.flatTurn).rotateX(-Mth.HALF_PI), partialTicks);
            this.renderRotatedQuad(buffer, camera, new Quaternionf().rotationY(this.flatTurn).rotateX(Mth.HALF_PI), partialTicks);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
