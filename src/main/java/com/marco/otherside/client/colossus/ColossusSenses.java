package com.marco.otherside.client.colossus;

import com.marco.otherside.OtherSide;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.world.ColossusIsle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 1.78.0: what one hears and feels of the colossus: each foot coming down with a very heavy step (a ring of dust, the view
 * shaking the nearer one is, within fifty blocks, and a little jump from the shock of it), a long deep rumble now and then,
 * and the isle's heavy grey fog.
 */
public final class ColossusSenses {

    /** Where the fog hides everything (blocks), and how far toward there it begins. */
    public static final float FOG_END = 420.0F;
    private static final float FOG_BEGINS = 0.3F;
    /** How near a step shakes the view, and how near its shock makes one jump. */
    private static final double SHAKE_RANGE = 50.0D;
    private static final double JUMP_RANGE = 40.0D;
    /** Ticks from one rumble to the next. */
    private static final int GROAN_EVERY = 700;

    private static final long[] LANDED = new long[ColossusWalk.Leg.values().length];
    private static boolean listening;
    private static long groaned = -1L;
    private static float shake;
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
        long groan = time / GROAN_EVERY;
        if (time % GROAN_EVERY < 10L && groan != groaned) {
            groaned = groan;
            play(ColossusParts.posed(time).get(ColossusParts.HEAD).toWorld(0.0D, 10.0D, 80.0D), "breath", 12.0F,
                    0.97F + random.nextFloat() * 0.06F, random);
        }
    }

    private static void step(Minecraft mc, LocalPlayer player, Vec3 foot, RandomSource random) {
        steps++;
        play(foot.add(0.0D, 4.0D, 0.0D), "step", 11.0F, 0.7F + random.nextFloat() * 0.16F, random);
        double away = Math.sqrt(player.distanceToSqr(foot));
        shake = Math.max(shake, (float) (Math.pow(Math.max(0.0D, 1.0D - away / SHAKE_RANGE), 1.5D) * 3.2D));
        // the shock of it lifts whoever stands on the ground near, a little
        if (away < JUMP_RANGE && player.onGround() && !player.getAbilities().flying && !player.isPassenger()) {
            double lift = 0.2D + 0.26D * (1.0D - away / JUMP_RANGE);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.max(motion.y, lift), motion.z);
            player.hasImpulse = true;
        }
        ColossusEffects.footfall(foot, random);
        // (only dust and smoke: the ground is not broken where it treads)
        for (int i = 0; i < 90; i++) {
            float a = random.nextFloat() * Mth.TWO_PI;
            double r = 14.0D + random.nextDouble() * 16.0D;
            double x = foot.x + Mth.cos(a) * r;
            double z = foot.z + Mth.sin(a) * r;
            mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, foot.y + 0.2D + random.nextDouble() * 4.0D,
                    z, Mth.cos(a) * 0.3D, 0.02D + random.nextDouble() * 0.1D, Mth.sin(a) * 0.3D);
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

    /** Whether the point is inside the hotel in the colossus's body (the weather does not reach there: no rain-fog indoors). */
    public static boolean indoors(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ColossusIsle.here(mc.level)) {
            return false;
        }
        Vec3 local = com.marco.otherside.colossus.ColossusWalk.frame(mc.level.getGameTime()).toLocal(at);
        return com.marco.otherside.colossus.ColossusHotel.lit(Mth.floor(local.x), Mth.floor(local.y), Mth.floor(local.z));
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
