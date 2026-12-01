package com.marco.otherside.client.colossus;

import com.marco.otherside.OtherSide;
import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusRide;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.world.ColossusIsle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 1.78.0: what one hears and feels of the colossus: each foot coming down with a very heavy step (dust and stones thrown
 * up, the view shaking the nearer one is), a long deep groan now and then, its streams splashing, the isle's heavy grey fog,
 * and a word on how to climb when one comes up to a root.
 */
public final class ColossusSenses {

    /** Where the fog hides everything (blocks), and how far toward there it begins. */
    public static final float FOG_END = 260.0F;
    private static final float FOG_BEGINS = 0.34F;
    /** How near a step shakes the view. */
    private static final double SHAKE_RANGE = 120.0D;

    private static final long[] LANDED = new long[ColossusWalk.Leg.values().length];
    private static boolean listening;
    private static long groaned = -1L;
    private static float shake;
    private static boolean onRoot;
    /** How many steps have been heard (for the demo). */
    public static int steps;

    private ColossusSenses() {
    }

    private static ResourceLocation sound(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "colossus." + name);
    }

    private static void play(Vec3 at, String name, float volume, float pitch, RandomSource random) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound(name), SoundSource.HOSTILE, volume, pitch,
                random, false, 0, SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null || !ColossusIsle.here(mc.level)) {
            listening = false;
            shake = 0.0F;
            onRoot = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        shake *= 0.86F;
        long time = mc.level.getGameTime();
        RandomSource random = mc.level.random;
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            long landed = ColossusWalk.landings(leg, time);
            long before = LANDED[leg.ordinal()];
            LANDED[leg.ordinal()] = landed;
            if (listening && landed == before + 1L) {
                step(mc, player, ColossusWalk.foot(leg, time), random);
            }
        }
        listening = true;
        long groan = time / ColossusRenderer.GROAN_EVERY;
        if (time % ColossusRenderer.GROAN_EVERY < 10L && groan != groaned) {
            groaned = groan;
            ColossusWalk.Frame frame = ColossusWalk.frame(time);
            play(frame.toWorld(0.0D, 36.0D, 55.0D), "groan", 7.0F, 0.9F + random.nextFloat() * 0.15F, random);
        }
        splash(mc, player, time, random);
        ColossusIsland.Root root = ColossusRide.root(ColossusWalk.frame(time), player.position());
        if (root != null && !onRoot && player.getY() < ColossusWalk.GROUND + 12.0D) {
            player.displayClientMessage(Component.translatable("message.otherside.colossus.climb",
                    mc.options.keyJump.getTranslatedKeyMessage(), mc.options.keyUp.getTranslatedKeyMessage()), true);
        }
        onRoot = root != null;
    }

    private static void step(Minecraft mc, LocalPlayer player, Vec3 foot, RandomSource random) {
        steps++;
        play(foot.add(0.0D, 2.0D, 0.0D), "step", 6.0F, 0.85F + random.nextFloat() * 0.2F, random);
        double away = Math.sqrt(player.distanceToSqr(foot));
        shake = Math.max(shake, (float) (Math.pow(Math.max(0.0D, 1.0D - away / SHAKE_RANGE), 1.4D) * 2.6D));
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        BlockParticleOption gravel = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState());
        for (int i = 0; i < 70; i++) {
            float a = random.nextFloat() * Mth.TWO_PI;
            double r = 5.0D + random.nextDouble() * 4.0D;
            double x = foot.x + Mth.cos(a) * r;
            double z = foot.z + Mth.sin(a) * r;
            mc.level.addAlwaysVisibleParticle(i % 2 == 0 ? dirt : gravel, true, x, foot.y + 0.3D, z, Mth.cos(a) * 0.5D,
                    0.4D + random.nextDouble() * 0.6D, Mth.sin(a) * 0.5D);
            if (i % 2 == 0) {
                mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, foot.y + 0.2D + random.nextDouble(), z,
                        Mth.cos(a) * 0.12D, 0.02D + random.nextDouble() * 0.05D, Mth.sin(a) * 0.12D);
            }
        }
    }

    /** The streams falling from its sides, breaking into spray. */
    private static void splash(Minecraft mc, LocalPlayer player, long time, RandomSource random) {
        ColossusWalk.Frame frame = ColossusWalk.frame(time);
        double dx = player.getX() - frame.x();
        double dz = player.getZ() - frame.z();
        if (dx * dx + dz * dz > 150.0D * 150.0D) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            int u = side > 0 ? ColossusIsland.MAX_U : ColossusIsland.MIN_U;
            int v = side > 0 ? 3 : -7;
            // the outermost water of the fall on this side
            while (u != 0 && (ColossusIsland.get(u, 20, v) == null || !ColossusIsland.get(u, 20, v).is(Blocks.WATER))) {
                u -= side;
            }
            if (u != 0) {
                for (int i = 0; i < 2; i++) {
                    Vec3 at = frame.toWorld(u + random.nextDouble(), 5.0D + random.nextDouble() * 3.0D, v + random.nextDouble() * 2.0D);
                    mc.level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0.0D, -0.12D, 0.0D);
                }
            }
        }
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake < 0.03F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = (mc.level == null ? 0.0F : mc.level.getGameTime() % 24000L) + (float) event.getPartialTick();
        event.setPitch(event.getPitch() + Mth.sin(t * 2.9F) * shake * 0.8F);
        event.setYaw(event.getYaw() + Mth.sin(t * 2.1F + 1.0F) * shake * 0.35F);
        event.setRoll(event.getRoll() + Mth.sin(t * 3.7F + 2.0F) * shake * 0.45F);
    }

    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ColossusIsle.here(mc.level) || event.getCamera().getFluidInCamera() != FogType.NONE
                || event.isCanceled()) {
            return;
        }
        float far = Math.min(event.getFarPlaneDistance(), FOG_END);
        event.setNearPlaneDistance(far * FOG_BEGINS);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }
}
