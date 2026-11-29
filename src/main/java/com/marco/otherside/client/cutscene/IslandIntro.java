package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import com.marco.otherside.worldgen.sanctuary.SanctuaryPlan;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * 1.72.0: arriving on an island of the Star Atlas. On the Sky Sanctuary and the Fountain Island the camera starts high over the
 * island, looking at its heart (the temple, the fountain), drifts back a touch and sweeps down an arc onto the traveller's eyes,
 * turning to look where they look, while letterbox bars come in and the island's name spreads out under a gold line that grows
 * from its middle, its tagline after it; then the bars and the title go (faster than they came) and the view is handed back.
 * On the Void Castle (which has its own arrival, the beam of light) only the title comes, once the beam has gone.
 */
public final class IslandIntro {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "island_intro");

    @Nullable
    private static ResourceKey<Level> lastDimension;
    @Nullable
    private static StarAtlas.Place pending;
    private static int waited;
    private static boolean sawBeam;

    @Nullable
    private static StarAtlas.Place place;
    private static boolean titleOnly;
    private static int age;
    private static Vec3 from = Vec3.ZERO;
    private static Vec3 bend = Vec3.ZERO;
    private static Vec3 landmark = Vec3.ZERO;
    private static float endYaw;
    private static float endPitch;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private IslandIntro() {
    }

    public static boolean isActive() {
        return place != null;
    }

    private static float progress(float partial) {
        return Mth.clamp((age + partial) / IntroPath.TICKS, 0.0F, 1.0F);
    }

    /** Plays the entry animation of {@code p} now (also used by the demos). */
    public static void start(StarAtlas.Place p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        place = p;
        age = 0;
        titleOnly = p == StarAtlas.Place.VOID_CASTLE;
        Vec3 at = mc.player.position();
        if (p == StarAtlas.Place.FOUNTAIN_PLAZA) {
            landmark = new Vec3(0.5D, PlazaPlan.G + 9.0D, 0.5D);
            from = IntroPath.start(landmark, at, 92.0D, 40.0D);
        } else {
            landmark = Vec3.atCenterOf(SanctuaryPlan.HALL);
            from = IntroPath.start(landmark, at, 58.0D, 28.0D);
        }
        bend = IntroPath.bend(landmark, at);
        endYaw = mc.player.getYRot();
        endPitch = mc.player.getXRot();
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F, 0.9F));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            lastDimension = null;
            pending = null;
            place = null;
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        if (dim != lastDimension) {
            lastDimension = dim;
            StarAtlas.Place p = StarAtlas.Place.of(dim);
            pending = p == null || p == StarAtlas.Place.OVERWORLD ? null : p;
            waited = 0;
            sawBeam = false;
            place = null;
        }
        if (pending != null && mc.screen == null && !mc.isPaused()) {
            waited++;
            if (ArrivalCutscene.isActive()) {
                sawBeam = true;
            }
            // after the loading screen; on the castle, once its beam of light has gone
            boolean ready = pending == StarAtlas.Place.VOID_CASTLE ? !ArrivalCutscene.isActive() && (sawBeam || waited > 60) : waited > 4;
            if (ready) {
                StarAtlas.Place p = pending;
                pending = null;
                start(p);
            }
        }
        if (place != null && !mc.isPaused()) {
            age++;
            if (age == (int) (IntroPath.TICKS * IntroPath.TITLE_IN)) {
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.BELL_RESONATE, 0.5F, 1.4F));
            }
            if (age >= IntroPath.TICKS) {
                place = null;
            }
        }
    }

    private static boolean sweeping() {
        return place != null && !titleOnly;
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!sweeping() || mc.player == null) {
            return;
        }
        float t = progress((float) event.getPartialTick());
        Vec3 eye = mc.player.getEyePosition((float) event.getPartialTick());
        Vec3 shot = IntroPath.arc(from, bend, eye, IntroPath.along(t));
        // looking at the island's heart, then turning to look where the traveller looks
        Vec3 ahead = eye.add(Vec3.directionFromRotation(endPitch, endYaw).scale(20.0D));
        float turn = IntroPath.ease((t - 0.45F) / 0.35F);
        Vec3 target = landmark.lerp(ahead, turn);
        Vec3 look = target.subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float blend = IntroPath.blend(t);
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch));
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            camera.setPosition(camera.getPosition().lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F && camera.getPosition().distanceToSqr(Minecraft.getInstance().player.getEyePosition()) > 0.04D) {
                camera.detached = true;
            }
            pendingShot = null;
        }
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (sweeping() && progress(0.0F) < IntroPath.LANDED) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (sweeping() && progress(0.0F) < IntroPath.LANDED) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (place != null && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------------
    // The screen: letterbox bars, the island's name and tagline
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        if (place == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = progress(delta.getGameTimeDeltaPartialTick(false));
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        // the bars: in with a little overshoot, out faster
        float bars = t < 0.85F ? IntroPath.easeOutBack(t / 0.1F) : 1.0F - IntroPath.easeIn((t - 0.85F) / 0.15F);
        int bar = (int) (h * 0.11F * bars);
        graphics.fill(0, 0, w, bar, 0xFF000000);
        graphics.fill(0, h - bar, w, h, 0xFF000000);
        if (!titleOnly && t < 0.07F) {
            // the light of the journey fading
            graphics.fill(0, 0, w, h, (int) ((1.0F - t / 0.07F) * 0.9F * 255.0F) << 24 | 0xEAF6FF);
        }
        float in = (t - IntroPath.TITLE_IN) / 0.16F;
        float out = (t - (IntroPath.TITLE_OUT - 0.1F)) / 0.1F;
        if (in <= 0.0F || out >= 1.0F) {
            return;
        }
        float show = Mth.clamp(in, 0.0F, 1.0F) * (1.0F - Mth.clamp(IntroPath.easeIn(out), 0.0F, 1.0F));
        Font font = mc.font;
        Component name = Component.translatable("atlas.otherside.place." + place.id());
        Component tagline = Component.translatable("intro.otherside." + place.id());
        int cy = (int) (h * 0.30F);
        // the name: its letters spread wide, closing in as it comes (and opening a little as it goes)
        String text = name.getString();
        float spread = Mth.lerp(IntroPath.ease(in), 7.0F, 1.0F) + Math.max(0.0F, out) * 2.0F;
        float scale = 2.4F;
        float total = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            total += font.width(String.valueOf(text.charAt(i))) + (i < text.length() - 1 ? spread : 0.0F);
        }
        int alpha = (int) (Mth.clamp(show, 0.0F, 1.0F) * 255.0F);
        if (alpha < 8) {
            return;
        }
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(w / 2.0F, cy, 0.0F);
        pose.scale(scale, scale, 1.0F);
        float x = -total / 2.0F;
        int color = alpha << 24 | 0xFFF4D8;
        for (int i = 0; i < text.length(); i++) {
            String c = String.valueOf(text.charAt(i));
            graphics.drawString(font, c, (int) x, -4, color, true);
            x += font.width(c) + spread;
        }
        pose.popPose();
        // the gold line, growing out from the middle with a little overshoot
        float line = IntroPath.easeOutBack((t - IntroPath.TITLE_IN - 0.05F) / 0.18F) * (1.0F - Mth.clamp(IntroPath.easeIn(out), 0.0F, 1.0F));
        int half = (int) (Math.min(w * 0.3F, total * scale * 0.6F + 30.0F) * Math.max(0.0F, line));
        if (half > 0) {
            int ly = cy + 16;
            graphics.fill(w / 2 - half, ly, w / 2 + half, ly + 1, alpha << 24 | 0xE8B83A);
            graphics.fill(w / 2 - 2, ly - 1, w / 2 + 2, ly + 2, alpha << 24 | 0xFFE08A);
        }
        // the tagline, after the name
        float sub = Mth.clamp((t - IntroPath.TITLE_IN - 0.12F) / 0.12F, 0.0F, 1.0F) * (1.0F - Mth.clamp(IntroPath.easeIn(out), 0.0F, 1.0F));
        int subAlpha = (int) (sub * 230.0F);
        if (subAlpha > 8) {
            graphics.drawCenteredString(font, tagline, w / 2, cy + 24 + (int) ((1.0F - sub) * 6.0F), subAlpha << 24 | 0xCFE6FF);
        }
    }
}
