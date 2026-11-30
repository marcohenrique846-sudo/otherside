package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.IslandTravel;
import com.marco.otherside.world.StarAtlas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;

/**
 * The title of an island of the Star Atlas on arriving there (1.72.0; the camera comes down in the beam of light of
 * {@link ArrivalCutscene} since 1.73.0). Once the beam has struck and starts to thin, the island's name comes in, its letters
 * spread wide and closing in, a gold line grows from the middle under it with a little overshoot, and its tagline follows;
 * it stays a moment after the view is handed back, then goes (faster than it came). One brought there with no beam (a
 * command, joining a world there) gets the title alone.
 */
public final class IslandIntro {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "island_intro");

    @Nullable
    private static ResourceKey<Level> lastDimension;
    @Nullable
    private static StarAtlas.Place pending;
    private static int waited;

    @Nullable
    private static StarAtlas.Place place;
    private static int age;

    private IslandIntro() {
    }

    public static boolean isActive() {
        return place != null;
    }

    private static float progress(float partial) {
        return Mth.clamp((age + partial) / IntroPath.TICKS, 0.0F, 1.0F);
    }

    /** Shows the title of {@code p} now. */
    public static void start(StarAtlas.Place p) {
        place = p;
        age = 0;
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
            pending = IslandTravel.isIsland(p) ? p : null;
            waited = 0;
            place = null;
        }
        if (pending != null && mc.screen == null && !mc.isPaused()) {
            // with the beam: once it has struck and thins; without it (no beam after three seconds): on its own
            boolean ready = ArrivalCutscene.isActive() ? ArrivalCutscene.progress() >= IntroPath.AFTER_BEAM : ++waited > 60;
            if (ready) {
                StarAtlas.Place p = pending;
                pending = null;
                start(p);
            }
        }
        if (place != null && !mc.isPaused()) {
            age++;
            if (age == 2) {
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.BELL_RESONATE, 0.5F, 1.4F));
            }
            if (age >= IntroPath.TICKS) {
                place = null;
            }
        }
    }

    // ---------------------------------------------------------------------
    // The screen: the island's name and tagline
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (place == null || mc.screen != null) {
            return;
        }
        float t = progress(delta.getGameTimeDeltaPartialTick(false));
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        float in = t / IntroPath.TITLE_IN;
        float out = (t - IntroPath.TITLE_OUT) / (1.0F - IntroPath.TITLE_OUT);
        float gone = Mth.clamp(IntroPath.easeIn(out), 0.0F, 1.0F);
        float show = Mth.clamp(in, 0.0F, 1.0F) * (1.0F - gone);
        int alpha = (int) (show * 255.0F);
        if (alpha < 8) {
            return;
        }
        Font font = mc.font;
        Component name = Component.translatable("atlas.otherside.place." + place.id());
        Component tagline = Component.translatable("intro.otherside." + place.id());
        int cy = (int) (h * 0.26F);
        // a soft shade behind it, so it reads over a bright sky or white walls
        int shade = (int) (show * 110.0F) << 24;
        graphics.fillGradient(0, cy - 34, w, cy + 4, 0, shade);
        graphics.fill(0, cy + 4, w, cy + 22, shade);
        graphics.fillGradient(0, cy + 22, w, cy + 52, shade, 0);
        // the name: its letters spread wide, closing in as it comes (and opening a little as it goes)
        String text = name.getString();
        float spread = Mth.lerp(IntroPath.ease(in), 7.0F, 1.0F) + Math.max(0.0F, out) * 2.0F;
        float scale = 2.4F;
        float total = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            total += font.width(String.valueOf(text.charAt(i))) + (i < text.length() - 1 ? spread : 0.0F);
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
        float line = IntroPath.easeOutBack((t - 0.06F) / 0.2F) * (1.0F - gone);
        int half = (int) (Math.min(w * 0.3F, total * scale * 0.6F + 30.0F) * Math.max(0.0F, line));
        if (half > 0) {
            int ly = cy + 16;
            graphics.fill(w / 2 - half, ly, w / 2 + half, ly + 1, alpha << 24 | 0xE8B83A);
            graphics.fill(w / 2 - 2, ly - 1, w / 2 + 2, ly + 2, alpha << 24 | 0xFFE08A);
        }
        // the tagline, after the name
        float sub = Mth.clamp((t - 0.14F) / 0.14F, 0.0F, 1.0F) * (1.0F - gone);
        int subAlpha = (int) (sub * 230.0F);
        if (subAlpha > 8) {
            graphics.drawCenteredString(font, tagline, w / 2, cy + 24 + (int) ((1.0F - sub) * 6.0F), subAlpha << 24 | 0xCFE6FF);
        }
    }
}
