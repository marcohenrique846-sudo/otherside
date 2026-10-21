package com.marco.otherside.client;

import com.marco.otherside.client.magic.CataclysmRenderer;
import com.marco.otherside.entity.AncientBladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The Ancient Blade's arena (the ancestral prison) on the client: blue lights going round it. Rings on the floor (one
 * of dashes turning), three curtains of light sweeping round the edge, blue sparks and soul flames circling the arena
 * and rising round the dais. All turn faster and brighter once the blade is awake. Drawn round every blade within
 * {@link #RANGE} blocks (the middle is where it is planted: {@link AncientBladeEntity#getArenaCenter}).
 * <p>
 * The arena is the boss's own place, so it keeps its lights whatever the particle settings say; only the number of
 * particles goes down with them ({@link #amount}).
 */
public final class BladeArena {

    /** How far from the camera an arena is lit. */
    private static final double RANGE = 96.0D;
    /** The arena's round floor: the edge, the outer ring of columns, the inner one. */
    private static final float EDGE = 29.5F;
    private static final float OUTER = 27.5F;
    private static final float INNER = 20.0F;
    private static final float DAIS = 3.6F;
    private static final float RED = 0.3F;
    private static final float GREEN = 0.62F;
    private static final float BLUE = 1.0F;

    /** The arenas lit now, by blade id. */
    private static final Map<Integer, Arena> ARENAS = new HashMap<>();
    private static ClientLevel lastLevel;

    private BladeArena() {
    }

    private static final class Arena {
        Vec3 center;
        /** How far the lights have turned (radians), and last tick. */
        float angle;
        float angleO;
        /** 0 asleep .. 1 awake, eased. */
        float power;
        float powerO;
        boolean seen;

        float speed() {
            return 0.006F + 0.016F * this.power;
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            ARENAS.clear();
            lastLevel = level;
        }
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        for (Arena arena : ARENAS.values()) {
            arena.seen = false;
        }
        for (AncientBladeEntity blade : level.getEntitiesOfClass(AncientBladeEntity.class, mc.player.getBoundingBox().inflate(RANGE))) {
            Vec3 center = blade.getArenaCenter();
            if (center == null) {
                continue;
            }
            Arena arena = ARENAS.computeIfAbsent(blade.getId(), id -> new Arena());
            arena.seen = true;
            arena.center = center;
            arena.powerO = arena.power;
            arena.power = Mth.approach(arena.power, blade.isDormant() ? 0.0F : 1.0F, 0.02F);
            arena.angleO = arena.angle;
            arena.angle += arena.speed();
            particles(mc, level, arena);
        }
        for (Iterator<Arena> it = ARENAS.values().iterator(); it.hasNext(); ) {
            if (!it.next().seen) {
                it.remove();
            }
        }
    }

    /** How many particles to make: fewer with the game's or the mod's particle settings, but never none for "off". */
    static float amount(Minecraft mc) {
        ParticleStatus status = mc.options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return 0.0F;
        }
        return Math.max(0.4F, ParticleSettings.level().amount) * (status == ParticleStatus.DECREASED ? 0.5F : 1.0F);
    }

    private static void particles(Minecraft mc, ClientLevel level, Arena arena) {
        float amount = amount(mc);
        if (amount <= 0.0F) {
            return;
        }
        RandomSource random = level.random;
        TextureAtlas atlas = (TextureAtlas) mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        float spin = arena.speed() * 1.6F;
        float many = (4.0F + 4.0F * arena.power) * amount;
        int count = (int) many + (random.nextFloat() < many - (int) many ? 1 : 0);
        for (int i = 0; i < count; i++) {
            // round the arena: mostly by the edge, some between the rings of columns
            boolean outer = random.nextFloat() < 0.7F;
            double radius = outer ? 26.5D + random.nextDouble() * 3.5D : 17.0D + random.nextDouble() * 5.0D;
            double y = arena.center.y - 0.8D + random.nextDouble() * (outer ? 4.5D : 3.0D);
            boolean flame = random.nextFloat() < 0.35F;
            TextureAtlasSprite sprite = flame ? atlas.getSprite(ResourceLocation.withDefaultNamespace("soul_fire_flame"))
                    : atlas.getSprite(ResourceLocation.withDefaultNamespace("glitter_" + random.nextInt(8)));
            float size = flame ? 0.12F + random.nextFloat() * 0.08F : 0.08F + random.nextFloat() * 0.1F;
            float light = 0.8F + random.nextFloat() * 0.2F;
            mc.particleEngine.add(new Mote(level, arena.center.x, y, arena.center.z, radius, random.nextFloat() * Mth.TWO_PI,
                    spin * (0.8F + random.nextFloat() * 0.5F), sprite, size, flame ? 1.0F : RED + 0.25F, flame ? 1.0F : GREEN + 0.15F,
                    BLUE, light, 60 + random.nextInt(60), 0.006D + random.nextDouble() * 0.012D));
        }
        // a spiral of sparks rising round the dais
        if (random.nextFloat() < (0.6F + 0.4F * arena.power) * amount) {
            mc.particleEngine.add(new Mote(level, arena.center.x, arena.center.y - 0.5D, arena.center.z, DAIS - 0.8D,
                    arena.angle * 6.0F, 0.07F + 0.05F * arena.power, atlas.getSprite(ResourceLocation.withDefaultNamespace("glitter_" + random.nextInt(8))),
                    0.1F, RED + 0.3F, GREEN + 0.2F, BLUE, 1.0F, 80, 0.06D));
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || ARENAS.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() + partial;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        for (Arena arena : ARENAS.values()) {
            pose.pushPose();
            // on the floor: the dais stands one block up
            pose.translate(arena.center.x - camera.x, arena.center.y - 1.0D + 0.04D - camera.y, arena.center.z - camera.z);
            draw(pose.last().pose(), glow, Mth.lerp(partial, arena.angleO, arena.angle), Mth.lerp(partial, arena.powerO, arena.power), time);
            pose.popPose();
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(Matrix4f m, VertexConsumer glow, float angle, float power, float time) {
        float bright = 0.55F + 0.45F * power;
        float pulse = 0.85F + 0.15F * Mth.sin(time * 0.08F);
        // rings on the floor: the edge, dashes turning by the outer columns, the inner one turning back, round the dais
        CataclysmRenderer.ring(m, glow, EDGE, 0.22F, 0.45F * bright * pulse, RED, GREEN, BLUE, 0.0F, 1.0F);
        for (int i = 0; i < 18; i++) {
            CataclysmRenderer.ring(m, glow, OUTER, 0.35F, 0.5F * bright, RED, GREEN, BLUE, angle + i * Mth.TWO_PI / 18.0F, 1.0F / 54.0F);
        }
        for (int i = 0; i < 12; i++) {
            CataclysmRenderer.ring(m, glow, INNER, 0.28F, 0.4F * bright, RED, GREEN, BLUE, -angle * 1.4F + i * Mth.TWO_PI / 12.0F, 1.0F / 36.0F);
        }
        CataclysmRenderer.ring(m, glow, DAIS, 0.18F, 0.55F * bright * pulse, RED + 0.2F, GREEN + 0.2F, BLUE, 0.0F, 1.0F);
        // three curtains of light sweeping round the edge, fading at their ends and toward the top
        float height = 2.5F + 2.0F * power;
        int segments = 24;
        float arc = 0.9F;
        for (int c = 0; c < 3; c++) {
            float start = angle * 1.6F + c * Mth.TWO_PI / 3.0F;
            for (int k = 0; k < segments; k++) {
                float u0 = (float) k / segments;
                float u1 = (float) (k + 1) / segments;
                float a0 = start + u0 * arc;
                float a1 = start + u1 * arc;
                float f0 = Mth.sin(u0 * Mth.PI) * 0.35F * bright;
                float f1 = Mth.sin(u1 * Mth.PI) * 0.35F * bright;
                float x0 = Mth.cos(a0) * EDGE;
                float z0 = Mth.sin(a0) * EDGE;
                float x1 = Mth.cos(a1) * EDGE;
                float z1 = Mth.sin(a1) * EDGE;
                CataclysmRenderer.quad(m, glow, CataclysmRenderer.v(x0, 0.0F, z0, RED, GREEN, BLUE, f0),
                        CataclysmRenderer.v(x0, height, z0, RED, GREEN, BLUE, 0.0F),
                        CataclysmRenderer.v(x1, height, z1, RED, GREEN, BLUE, 0.0F),
                        CataclysmRenderer.v(x1, 0.0F, z1, RED, GREEN, BLUE, f1));
            }
        }
    }

    /** A blue spark or soul flame going round a middle, rising slowly; fades in and out. */
    static final class Mote extends TextureSheetParticle {
        private final double cx;
        private final double cz;
        private final double radius;
        private final double rise;
        private final float spin;
        private final float light;
        private float angle;

        Mote(ClientLevel level, double cx, double y, double cz, double radius, float angle, float spin, TextureAtlasSprite sprite,
             float size, float red, float green, float blue, float light, int lifetime, double rise) {
            super(level, cx + Mth.cos(angle) * radius, y, cz + Mth.sin(angle) * radius);
            this.cx = cx;
            this.cz = cz;
            this.radius = radius;
            this.angle = angle;
            this.spin = spin;
            this.rise = rise;
            this.light = light;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.lifetime = lifetime;
            this.quadSize = size;
            this.setSprite(sprite);
            this.setColor(red, green, blue);
            this.alpha = 0.0F;
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.angle += this.spin;
            this.setPos(this.cx + Mth.cos(this.angle) * this.radius, this.y + this.rise, this.cz + Mth.sin(this.angle) * this.radius);
            float t = (float) this.age / this.lifetime;
            this.alpha = Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 3.0F)) * this.light;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
