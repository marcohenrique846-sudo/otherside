package com.marco.otherside.client.book;

import com.marco.otherside.OtherSide;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=sketch}): photographs every creature by itself, turned
 * three quarters, on black and on white (what differs is how much one sees through it), into {@code run/sketch}. From
 * those {@code tools/book_199_sketches.py} makes the ink drawings of the Adventure Book.
 */
public class SketchPress extends Screen {

    private final List<LivingEntity> models = new ArrayList<>();
    private TextureTarget target;
    private int at;
    private int warm;

    public SketchPress() {
        super(Component.literal("sketch"));
    }

    @Override
    protected void init() {
        if (!this.models.isEmpty()) {
            return;
        }
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            try {
                if (type.create(this.minecraft.level) instanceof LivingEntity living && !(living instanceof Player) && !(living instanceof ArmorStand)) {
                    this.models.add(living);
                }
            } catch (RuntimeException e) {
                OtherSide.LOGGER.warn("[sketch] {} cannot be made", type, e);
            }
        }
        OtherSide.LOGGER.info("[sketch] {} creatures", this.models.size());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (this.at >= this.models.size()) {
            OtherSide.LOGGER.info("[sketch] done");
            this.minecraft.stop();
            return;
        }
        if (this.warm++ < 20) {
            return; // (the first frames of a menu may come out empty)
        }
        LivingEntity model = this.models.get(this.at++);
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(model.getType());
        try {
            this.photograph(g, model, this.minecraft.gameDirectory.toPath().resolve("sketch").resolve(id.getNamespace()).resolve(id.getPath() + ".png"));
        } catch (Exception e) {
            OtherSide.LOGGER.warn("[sketch] {} could not be drawn", id, e);
        }
        this.minecraft.getMainRenderTarget().bindWrite(true);
    }

    private void photograph(GuiGraphics g, LivingEntity model, Path to) throws java.io.IOException {
        float turn = 145.0F;
        model.yBodyRot = model.yBodyRotO = turn;
        model.setYRot(turn);
        model.yRotO = turn;
        model.yHeadRot = model.yHeadRotO = turn;
        model.setXRot(0.0F);
        model.xRotO = 0.0F;
        model.tickCount = 40;
        float size = Math.max(model.getBbHeight(), model.getBbWidth());
        float scale = this.height * 0.40F / Math.max(0.2F, size);
        float dx = 0.0F;
        float dy = 0.0F;
        int[] seen = null;
        for (int tries = 0; tries < 9; tries++) {
            NativeImage black = this.shot(g, model, scale, dx, dy, 0.0F);
            seen = bounds(black);
            black.close();
            if (seen == null) {
                scale *= 1.8F; // (not a trace of it)
                continue;
            }
            float gui = this.target.height / (float) this.height;
            float w = (seen[2] - seen[0]) / gui;
            float h = (seen[3] - seen[1]) / gui;
            boolean cut = seen[0] <= 1 || seen[1] <= 1 || seen[2] >= this.target.width - 2 || seen[3] >= this.target.height - 2;
            dx += this.width / 2.0F - (seen[0] + seen[2]) / 2.0F / gui;
            dy += this.height / 2.0F - (seen[1] + seen[3]) / 2.0F / gui;
            float fit = cut ? 0.45F : this.height * 0.92F / Math.max(w, h);
            if (!cut && fit > 0.97F && fit < 1.04F) {
                break;
            }
            scale *= fit;
            dx *= fit;
            dy *= fit;
        }
        NativeImage black = this.shot(g, model, scale, dx, dy, 0.0F);
        NativeImage white = this.shot(g, model, scale, dx, dy, 1.0F);
        int side = this.target.height;
        int x0 = (this.target.width - side) / 2;
        NativeImage out = new NativeImage(side, side, true);
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                int b = black.getPixelRGBA(x0 + x, y);
                int w = white.getPixelRGBA(x0 + x, y);
                int gone = 0;
                for (int c = 0; c < 24; c += 8) {
                    gone = Math.max(gone, (w >> c & 255) - (b >> c & 255));
                }
                int a = 255 - Math.max(0, gone);
                int rgba = a << 24;
                for (int c = 0; c < 24 && a > 0; c += 8) {
                    rgba |= Math.min(255, (b >> c & 255) * 255 / a) << c;
                }
                out.setPixelRGBA(x, y, a == 0 ? 0 : rgba);
            }
        }
        Files.createDirectories(to.getParent());
        out.writeToFile(to);
        out.close();
        black.close();
        white.close();
    }

    private static int[] bounds(NativeImage img) {
        int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, -1, -1};
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getPixelRGBA(x, y) & 0xFFFFFF) != 0) {
                    b[0] = Math.min(b[0], x);
                    b[1] = Math.min(b[1], y);
                    b[2] = Math.max(b[2], x);
                    b[3] = Math.max(b[3], y);
                }
            }
        }
        return b[2] < 0 ? null : b;
    }

    private NativeImage shot(GuiGraphics g, LivingEntity model, float scale, float dx, float dy, float back) {
        var window = this.minecraft.getWindow();
        if (this.target == null) {
            this.target = new TextureTarget(window.getWidth(), window.getHeight(), true, Minecraft.ON_OSX);
        }
        g.flush();
        this.target.setClearColor(back, back, back, 1.0F);
        this.target.clear(Minecraft.ON_OSX);
        this.target.bindWrite(true);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(-0.21F);
        pose.mul(camera);
        InventoryScreen.renderEntityInInventory(g, this.width / 2.0F + dx, this.height / 2.0F + dy, scale,
                new Vector3f(0.0F, model.getBbHeight() / 2.0F, 0.0F), pose, camera, model);
        g.flush();
        NativeImage image = new NativeImage(this.target.width, this.target.height, false);
        RenderSystem.bindTexture(this.target.getColorTextureId());
        image.downloadTexture(0, true);
        image.flipY();
        return image;
    }
}
