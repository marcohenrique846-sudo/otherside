package com.marco.otherside.client;

import com.marco.otherside.world.RainWeather;
import com.marco.otherside.world.RainWeather.Strength;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The rain's strength on the client (1.52.0, {@link RainWeather}).
 * <ul>
 * <li>Light: a drizzle (1.54.0): the rain shown at under half (fewer splashes, the sky only a little grey), the game's
 * long streaks almost hidden and fine, short drops falling slowly in their place.</li>
 * <li>Medium: the game's own rain.</li>
 * <li>Heavy: a second, denser curtain of rain falling faster and slanting with the wind, drawn between the game's own
 * columns; the air thickens (the fog closes in, greyer); more splashes on the ground (as many as the player's particle
 * settings allow) and the louder drumming of the rain round the player.</li>
 * </ul>
 */
public final class RainClient {

    private static final ResourceLocation RAIN = ResourceLocation.withDefaultNamespace("textures/environment/rain.png");
    /** 1.54.0: fine, short drops, far apart (a drizzle's). */
    private static final ResourceLocation DRIZZLE = ResourceLocation.fromNamespaceAndPath("otherside", "textures/environment/drizzle.png");
    /** 1.54.0: how much of the game's own rain streaks a drizzle keeps (its fine drops are drawn instead). */
    public static final float DRIZZLE_STREAKS = 0.25F;
    /** How much of the rain a light rain shows. */
    public static final float LIGHT = 0.45F;
    /** How far the fog closes in a downpour (blocks). */
    public static final float HEAVY_FOG = 52.0F;

    private static Strength strength = Strength.MEDIUM;
    /** Set by the dev demos: shows this strength whatever the server says (null: the server's). */
    public static Strength forced;
    /** The server's own rain level, and what was last written over it. */
    private static float serverRain;
    private static float written = -1.0F;
    private static float shownScale = 1.0F;
    private static float heavy;
    private static float heavyO;
    /** 1.54.0: how much of a drizzle there is (0..1, its strength coming and going smoothly). */
    private static float light;
    private static float lightO;
    /** 1.53.0: the wind of the rain now (0..1, smoothed). */
    private static float wind;
    /** How far the rain slants per block it falls, at the strongest wind. */
    public static final float MAX_SLANT = 0.65F;

    private RainClient() {
    }

    public static void init() {
        RainWeather.clientRain = payload -> strength = Strength.of(payload.strength());
    }

    public static Strength strength() {
        return forced != null ? forced : strength;
    }

    /** 0..1: how much of a downpour there is now (its strength times the rain's). */
    public static float heavy(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, heavyO, heavy) * mc.level.getRainLevel(partialTick);
    }

    /** 1.54.0: 0..1, how much of a drizzle there is now (its strength times the rain's). */
    public static float drizzle(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, lightO, light) * Math.min(1.0F, mc.level.getRainLevel(partialTick) / LIGHT);
    }

    /**
     * 1.54.0: how much of the game's own rain streaks show (their alpha is multiplied by this): in a drizzle only a trace of
     * them, its fine drops drawn instead.
     */
    public static float streaks(float partialTick) {
        return 1.0F - (1.0F - DRIZZLE_STREAKS) * Mth.lerp(partialTick, lightO, light);
    }

    /** 1.53.0: how hard the rain's own wind blows now (0..1); the wind ({@link WindClient}) blows at least this hard. */
    public static float wind() {
        return wind;
    }

    /**
     * 1.53.0: how far the rain and snow columns lean (x and z), per block above the camera: the harder the wind blows (the
     * rain's own or a windy spell's), the more they slant. The tops lean into the wind (1.54.0: the sign was the other way
     * round, so the drops travelled against the wind the leaves blew with), so a drop falling down the column is carried
     * along the wind.
     */
    public static float slantX(float partialTick) {
        return -WindClient.dirX() * MAX_SLANT * WindClient.strength(partialTick);
    }

    public static float slantZ(float partialTick) {
        return -WindClient.dirZ() * MAX_SLANT * WindClient.strength(partialTick);
    }

    /**
     * 1.72.0: every frame, before it is drawn. The server sends the rain level every tick while a rain starts or stops, and the
     * game takes it in before the ticks of a frame; but most frames run no tick, so between a level coming in and the next tick
     * (which scales it for a drizzle, or puts the Fountain Island's own back) whole frames were drawn with the server's
     * level: the rain, the sky and a shader pack's light flickered between the two as the rain stopped. Now the level is
     * put right as soon as it comes in.
     */
    public static void onRenderFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || written < 0.0F) {
            return;
        }
        float current = level.getRainLevel(1.0F);
        if (Math.abs(current - written) <= 1.0E-4F) {
            return;
        }
        if (!com.marco.otherside.world.FountainPlaza.inPlaza(level)) {
            serverRain = current;
            written = serverRain * shownScale;
        }
        level.setRainLevel(written);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            written = -1.0F;
            heavy = heavyO = 0.0F;
            light = lightO = 0.0F;
            wind = 0.0F;
            shownScale = 1.0F;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        // 1.72.0: the Fountain Island has its own weather (a drizzle now and then), whatever the Overworld's
        boolean plaza = com.marco.otherside.world.FountainPlaza.inPlaza(level);
        Strength now = plaza ? Strength.LIGHT : strength();
        boolean overworld = level.dimension() == Level.OVERWORLD || plaza;
        // the server sends the rain level only when it changes: anything other than what was written last is its
        float current = level.getRainLevel(1.0F);
        if (plaza) {
            serverRain = com.marco.otherside.world.PlazaRain.demoLevel >= 0.0F ? com.marco.otherside.world.PlazaRain.demoLevel
                    : com.marco.otherside.world.PlazaRain.level(level.getGameTime());
        } else if (Math.abs(current - written) > 1.0E-4F) {
            serverRain = current;
        }
        float scaleTarget = overworld && now == Strength.LIGHT ? LIGHT : 1.0F;
        shownScale += Mth.clamp(scaleTarget - shownScale, -0.01F, 0.01F);
        if (plaza || shownScale < 0.999F || written >= 0.0F && Math.abs(written - serverRain) > 1.0E-4F) {
            written = serverRain * shownScale;
            level.setRainLevel(written);
        }
        heavyO = heavy;
        heavy += Mth.clamp((overworld && now == Strength.HEAVY ? 1.0F : 0.0F) - heavy, -0.01F, 0.01F);
        lightO = light;
        light += Mth.clamp((overworld && now == Strength.LIGHT ? 1.0F : 0.0F) - light, -0.01F, 0.01F);
        // the stronger the rain, the more wind it brings (as the rain comes and goes, so does its wind)
        float windTarget = serverRain * (overworld ? now : Strength.MEDIUM).wind;
        wind += Mth.clamp(windTarget - wind, -0.005F, 0.005F);
        float h = heavy * level.getRainLevel(1.0F);
        if (h > 0.05F) {
            splash(mc, level, mc.player, h);
        }
    }

    /** More splashes on the ground round the player and the drumming of the rain. */
    private static void splash(Minecraft mc, ClientLevel level, Player player, float h) {
        RandomSource random = level.random;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int count = (int) (45.0F * h * ParticleSettings.amount());
        boolean drum = random.nextInt(4) == 0;
        int tries = Math.max(count, drum ? 6 : 0);
        for (int i = 0; i < tries; i++) {
            int x = Mth.floor(player.getX()) + random.nextInt(21) - 10;
            int z = Mth.floor(player.getZ()) + random.nextInt(21) - 10;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(top - player.getY()) > 12) {
                continue;
            }
            pos.set(x, top, z);
            if (level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.RAIN) {
                continue;
            }
            if (drum) {
                drum = false;
                boolean above = top > player.getY() + 1.0D;
                level.playLocalSound(pos, above ? SoundEvents.WEATHER_RAIN_ABOVE : SoundEvents.WEATHER_RAIN, SoundSource.WEATHER,
                        (above ? 0.12F : 0.3F) * h, 0.6F + random.nextFloat() * 0.25F, false);
            }
            if (i < count) {
                boolean water = !level.getFluidState(pos.below()).isEmpty();
                level.addParticle(water && random.nextInt(3) == 0 ? ParticleTypes.SPLASH : ParticleTypes.RAIN,
                        x + random.nextDouble(), top + 0.1D, z + random.nextDouble(), 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /**
     * After the game's rain (camera-relative, like it): the second curtain of a downpour between the game's columns, and
     * (1.54.0) the fine, slow drops of a drizzle on the game's columns, whose own streaks are then almost hidden.
     */
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float h = heavy(partialTick);
        if (h > 0.01F) {
            // 1.54.0: under a shader pack (which lights the particles its own way) greyer and fainter, like the game's rain there
            boolean pack = CinematicShader.irisShaders();
            sheets(mc, event, partialTick, RAIN, 1.0D, Minecraft.useFancyGraphics() ? 9 : 5, 5.0F, 0.55F, 0.25F, pack ? h * 0.5F : h,
                    pack ? 0.62F : 0.85F, pack ? 0.66F : 0.9F, pack ? 0.72F : 1.0F);
        }
        float d = drizzle(partialTick);
        if (d > 0.01F) {
            sheets(mc, event, partialTick, DRIZZLE, 0.5D, Minecraft.useFancyGraphics() ? 10 : 6, 1.6F, 0.5F, 0.35F, d, 0.9F, 0.94F, 1.0F);
        }
    }

    /**
     * Sheets of falling rain on the columns round the camera ({@code offset} 1: on the corners of the blocks, between the
     * game's own columns; 0.5: on them), turned to face it and leaning with the wind like the game's rain.
     */
    private static void sheets(Minecraft mc, RenderLevelStageEvent event, float partialTick, ResourceLocation texture, double offset,
                               int radius, float speedBase, float edgeAlpha, float baseAlpha, float amount, float r, float g, float b) {
        ClientLevel level = mc.level;
        Camera camera = event.getCamera();
        double camX = camera.getPosition().x;
        double camY = camera.getPosition().y;
        double camZ = camera.getPosition().z;
        int cx = Mth.floor(camX);
        int cy = Mth.floor(camY);
        int cz = Mth.floor(camZ);
        // slanting with the wind, like the game's own rain (the camera-relative shear of {@code LevelRendererRainMixin})
        float slantX = slantX(partialTick);
        float slantZ = slantZ(partialTick);
        float time = event.getRenderTick() + partialTick;

        mc.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(Minecraft.useShaderTransparency());
        RenderSystem.setShader(GameRenderer::getParticleShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int z = cz - radius; z <= cz + radius; z++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                pos.set(x, camY, z);
                Biome biome = level.getBiome(pos).value();
                if (!biome.hasPrecipitation()) {
                    continue;
                }
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                int bottom = Math.max(cy - radius, ground);
                int top = Math.max(cy + radius, ground);
                if (bottom == top) {
                    continue;
                }
                pos.set(x, bottom, z);
                if (biome.getPrecipitationAt(pos) != Biome.Precipitation.RAIN) {
                    continue;
                }
                double px = x + offset - camX;
                double pz = z + offset - camZ;
                double len = Math.sqrt(px * px + pz * pz);
                if (len < 0.3D) {
                    continue;
                }
                // a sheet turned to face the camera
                float sx = (float) (-pz / len) * 0.5F;
                float sz = (float) (px / len) * 0.5F;
                int seed = x * x * 3121 + x * 45238971 + z * z * 418711 + z * 13761;
                float speed = speedBase + (seed & 15) / 16.0F;
                float scroll = -((time + (seed >>> 8 & 255)) / 32.0F * speed) % 32.0F;
                float fade = (float) len / radius;
                float alpha = ((1.0F - fade * fade) * edgeAlpha + baseAlpha) * amount;
                if (alpha <= 0.0F) {
                    continue;
                }
                pos.set(x, Math.max(ground, cy), z);
                int light = LevelRenderer.getLightColor(level, pos);
                float y0 = (float) (bottom - camY);
                float y1 = (float) (top - camY);
                // leaning by the height above the camera, as the game's rain columns are made to (one sheet of rain)
                float bx = (float) px + slantX * y0;
                float bz = (float) pz + slantZ * y0;
                float tx = slantX * (y1 - y0);
                float tz = slantZ * (y1 - y0);
                buf.addVertex(bx - sx + tx, y1, bz - sz + tz).setUv(0.0F, bottom * 0.25F + scroll).setColor(r, g, b, alpha).setLight(light);
                buf.addVertex(bx + sx + tx, y1, bz + sz + tz).setUv(1.0F, bottom * 0.25F + scroll).setColor(r, g, b, alpha).setLight(light);
                buf.addVertex(bx + sx, y0, bz + sz).setUv(1.0F, top * 0.25F + scroll).setColor(r, g, b, alpha).setLight(light);
                buf.addVertex(bx - sx, y0, bz - sz).setUv(0.0F, top * 0.25F + scroll).setColor(r, g, b, alpha).setLight(light);
                any = true;
            }
        }
        MeshData mesh = buf.build();
        if (any && mesh != null) {
            BufferUploader.drawWithShader(mesh);
        } else if (mesh != null) {
            mesh.close();
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        mc.gameRenderer.lightTexture().turnOffLightLayer();
    }

    /** A downpour thickens the air: the fog closes in. */
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        float h = heavy((float) event.getPartialTick());
        if (h <= 0.01F || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getCamera().getFluidInCamera() != FogType.NONE
                || com.marco.otherside.client.colossus.ColossusSenses.indoors(event.getCamera().getPosition())) {
            return;
        }
        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        event.setFarPlaneDistance(Mth.lerp(h, far, Math.min(far, HEAVY_FOG)));
        event.setNearPlaneDistance(Mth.lerp(h, near, Math.min(near, 2.0F)));
        event.setCanceled(true);
    }

    /** ...and greyer. */
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float h = heavy((float) event.getPartialTick());
        if (h <= 0.01F || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float r = event.getRed();
        float g = event.getGreen();
        float b = event.getBlue();
        float grey = (0.3F * r + 0.59F * g + 0.11F * b) * 0.85F;
        float k = 0.45F * h;
        event.setRed(Mth.lerp(k, r, grey * 0.95F));
        event.setGreen(Mth.lerp(k, g, grey));
        event.setBlue(Mth.lerp(k, b, grey * 1.08F));
    }
}
