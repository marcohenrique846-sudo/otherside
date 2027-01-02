package com.marco.otherside.client.flesh;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 1.106.0: blood on the screen: it strikes, hangs, runs down in drops and thins away. */
public final class BloodScreen {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "blood_screen");
    private static final ResourceLocation SPLATS = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/blood_splat.png");
    private static final float LIFE = 110.0F;
    private static final Random RANDOM = new Random();
    private static final List<Splat> ON = new ArrayList<>();

    private record Splat(float x, float y, float size, int kind, float since, float life) {
    }

    private BloodScreen() {
    }

    private static float clock(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0.0F : mc.level.getGameTime() % 1000000L + partial;
    }

    public static void splash(int many) {
        float now = clock(0.0F);
        for (int i = 0; i < many && ON.size() < 14; i++) {
            ON.add(new Splat(0.12F + 0.76F * RANDOM.nextFloat(), 0.08F + 0.62F * RANDOM.nextFloat(), 0.34F + 0.30F * RANDOM.nextFloat(), RANDOM.nextInt(4), now + i, LIFE * (0.75F + 0.5F * RANDOM.nextFloat())));
        }
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        if (ON.isEmpty()) {
            return;
        }
        float now = clock(delta.getGameTimeDeltaPartialTick(true));
        ON.removeIf(s -> now > s.since + s.life || now < s.since - 20.0F);
        int w = g.guiWidth();
        int h = g.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (Splat s : ON) {
            float t = now - s.since;
            if (t < 0.0F) {
                continue;
            }
            float k = t / s.life;
            float in = Math.min(1.0F, t / 2.5F);
            float size = s.size * h * (0.6F + 0.4F * in + 0.05F * k);
            float fall = h * 0.10F * k * k;
            float alpha = 0.92F * in * (1.0F - Mth.clamp((k - 0.45F) / 0.55F, 0.0F, 1.0F));
            float x = s.x * w - size / 2.0F;
            float y = s.y * h - size / 2.0F + fall;
            g.setColor(1.0F, 1.0F, 1.0F, alpha);
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(size / 64.0F, size / 64.0F * (1.0F + 0.35F * k), 1.0F);
            g.blit(SPLATS, 0, 0, 64 * (s.kind % 2), 64 * (s.kind / 2), 64, 64, 128, 128);
            g.pose().popPose();
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
