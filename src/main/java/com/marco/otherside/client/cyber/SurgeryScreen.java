package com.marco.otherside.client.cyber;

import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.ImplantItem;
import com.marco.otherside.client.race.RaceClient;
import com.marco.otherside.race.Race;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The surgery at the Surgery Table, in the style of a cyberpunk clinic. It opens on the player's body, which the view
 * zooms into; a scan line runs down it and turns it, above the line, into an X-ray of bones and nerves (the nerves carry
 * running pulses, the heart beats). Then the five parts of the body an implant goes in light up with their labels: a
 * click on a label (or on the body) picks the part, and the panel on the right lists the implants for it in the
 * inventory (put one in) or the one in place (take it out). Putting one in runs a short operation with sparks.
 */
public class SurgeryScreen extends Screen {

    private static final int CYAN = 0xFF3AD8FF;
    private static final int YELLOW = 0xFFFFE83A;
    private static final int RED = 0xFFFF4A5A;
    private static final int BONE = 0xFFE8F2F0;
    private static final int NERVE = 0xFFFFD23A;
    private static final long ZOOM_MS = 950L;
    private static final long SCAN_MS = 800L;
    private static final long OPERATION_MS = 1500L;

    /** Where each part's label sits (left or right column, row) and where on the body its line points (model pixels). */
    private static final Object[][] ANCHORS = {
            {Implant.Part.EYES, -1, 0, -1.8F, -4.6F},
            {Implant.Part.NERVES, 1, 0, 0.0F, 3.0F},
            {Implant.Part.ARMS, -1, 1, -6.0F, 8.0F},
            {Implant.Part.TORSO, 1, 1, 2.2F, 5.5F},
            {Implant.Part.LEGS, -1, 2, -2.0F, 17.0F},
            {Implant.Part.CHEST, 1, 2, 0.0F, 2.5F},
    };

    @Nullable
    private static BlockPos operating;

    private final BlockPos table;
    private final long openedAt = Util.getMillis();
    @Nullable
    private Implant.Part selected;
    @Nullable
    private Implant.Part operatingOn;
    private long operationAt;
    private int lastMask = -1;
    private long changedAt;

    // layout, set in init()
    private int cx;
    private int feet;
    private float scale;
    private float u;
    private int panelX;
    private int panelW;

    private record Hit(int x0, int y0, int x1, int y1, Runnable action) {
    }

    private final List<Hit> hits = new ArrayList<>();

    public SurgeryScreen(BlockPos table) {
        super(Component.translatable("cyber.otherside.surgery"));
        this.table = table.immutable();
        operating = this.table;
    }

    /** Whether the local player is operating at the table at {@code pos} (its arms move). */
    public static boolean operatingAt(BlockPos pos) {
        return operating != null && operating.equals(pos) && Minecraft.getInstance().screen instanceof SurgeryScreen;
    }

    @Override
    protected void init() {
        this.panelW = Mth.clamp((int) (this.width * 0.3F), 150, 220);
        this.panelX = this.width - this.panelW - 12;
        this.cx = (int) ((this.panelX - 8) * 0.5F);
        float bodyHeight = this.height * 0.7F;
        this.scale = bodyHeight / 1.875F;
        this.u = this.scale * 0.9375F / 16.0F;
        this.feet = (int) (this.height * 0.5F + bodyHeight * 0.5F) + 4;
    }

    @Override
    public void removed() {
        operating = null;
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------------
    // Body coordinates: model pixels (x across, y down from the neck; feet at 24) to the screen
    // ---------------------------------------------------------------------

    private float sx(float mx) {
        return this.cx + mx * this.u;
    }

    private float sy(float my) {
        return this.feet - (24.0F - my) * this.u;
    }

    private void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
        g.fill(Math.round(this.sx(x0)), Math.round(this.sy(y0)), Math.round(this.sx(x1)), Math.round(this.sy(y1)), color);
    }

    /** A line between two body points, {@code thick} screen pixels wide. */
    private void bone(GuiGraphics g, float x0, float y0, float x1, float y1, int thick, int color) {
        line(g, this.sx(x0), this.sy(y0), this.sx(x1), this.sy(y1), thick, color);
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, int thick, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        int half = thick / 2;
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(x0 + dx * i / steps);
            int y = Math.round(y0 + dy * i / steps);
            g.fill(x - half, y - half, x - half + thick, y - half + thick, color);
        }
    }

    // ---------------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long t = Util.getMillis() - this.openedAt;
        float dark = Mth.clamp(t / 400.0F, 0.0F, 1.0F);
        g.fill(0, 0, this.width, this.height, (int) (dark * 0xE8) << 24 | 0x04080C);
        // the clinic's grid, faint
        int grid = (int) (dark * 18) << 24 | 0x3AD8FF;
        for (int x = (int) ((t / 60L) % 24L); x < this.width; x += 24) {
            g.fill(x, 0, x + 1, this.height, grid);
        }
        for (int y = 0; y < this.height; y += 24) {
            g.fill(0, y, this.width, y + 1, grid);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // the background (no widgets)
        this.hits.clear();
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        long t = Util.getMillis() - this.openedAt;
        Cyber.Sync state = CyberClient.state();
        int mask = state != null ? state.implants() : 0;
        if (mask != this.lastMask) {
            if (this.lastMask != -1) {
                this.changedAt = Util.getMillis();
            }
            this.lastMask = mask;
        }

        float zoom = Mth.clamp(t / (float) ZOOM_MS, 0.0F, 1.0F);
        float ease = zoom * zoom * (3.0F - 2.0F * zoom);
        float scan = Mth.clamp((t - ZOOM_MS) / (float) SCAN_MS, 0.0F, 1.0F);
        int top = Math.round(this.sy(-8.5F));
        int bottom = Math.round(this.sy(24.5F));
        int scanY = Math.round(Mth.lerp(scan, top, bottom));

        // 1. the body as it is (below the scan line), zooming in from far away
        if (scan < 1.0F) {
            float s = Mth.lerp(ease, this.scale * 0.3F, this.scale);
            float y = Mth.lerp(ease, this.height * 0.7F, this.feet);
            g.enableScissor(0, scan > 0.0F ? scanY : 0, this.panelX - 4, this.height);
            this.body(g, player, this.cx, y, s);
            g.disableScissor();
        }
        // 2. the X-ray (above the scan line)
        if (scan > 0.0F) {
            g.enableScissor(0, 0, this.panelX - 4, scan < 1.0F ? scanY : this.height);
            this.xray(g, t, state, mouseX, mouseY);
            g.disableScissor();
        }
        if (scan > 0.0F && scan < 1.0F) {
            g.fill(0, scanY - 1, this.panelX - 4, scanY + 1, 0xFFB8FFFF);
            for (int i = 1; i < 14; i++) {
                g.fill(0, scanY - 1 - i, this.panelX - 4, scanY - i, (int) ((1.0F - i / 14.0F) * 90) << 24 | 0x3AD8FF);
            }
        }
        this.header(g, t, player);
        float ui = Mth.clamp((t - ZOOM_MS - SCAN_MS) / 350.0F, 0.0F, 1.0F);
        if (ui > 0.0F) {
            this.callouts(g, t, state, mouseX, mouseY);
            this.panel(g, player, state, mouseX, mouseY, t);
        }
        this.operation(g);
        if (Util.getMillis() - this.changedAt < 500L) {
            int a = (int) ((1.0F - (Util.getMillis() - this.changedAt) / 500.0F) * 120);
            g.fill(0, 0, this.width, this.height, a << 24 | 0xB8FFFF);
        }
    }

    /** The player's own model, facing the viewer, feet at ({@code x}, {@code feetY}). */
    private void body(GuiGraphics g, Player player, float x, float feetY, float scale) {
        float body = player.yBodyRot;
        float yRot = player.getYRot();
        float xRot = player.getXRot();
        float headO = player.yHeadRotO;
        float head = player.yHeadRot;
        player.yBodyRot = 180.0F;
        player.setYRot(180.0F);
        player.setXRot(0.0F);
        player.yHeadRot = 180.0F;
        player.yHeadRotO = 180.0F;
        InventoryScreen.renderEntityInInventory(g, x, feetY, scale, new Vector3f(), new Quaternionf().rotateZ((float) Math.PI), null, player);
        player.yBodyRot = body;
        player.setYRot(yRot);
        player.setXRot(xRot);
        player.yHeadRotO = headO;
        player.yHeadRot = head;
    }

    /** The X-ray: the body's outline, its bones, its nerves with running pulses, the beating heart, the implants. */
    private void xray(GuiGraphics g, long t, @Nullable Cyber.Sync state, int mouseX, int mouseY) {
        Implant.Part hover = this.partAt(mouseX, mouseY);
        // the outline of the body
        float[][] parts = {{-4, -8, 4, 0}, {-4, 0, 4, 12}, {-8, 0, -4, 12}, {4, 0, 8, 12}, {-4, 12, 0, 24}, {0, 12, 4, 24}};
        for (float[] p : parts) {
            this.rect(g, p[0], p[1], p[2], p[3], 0x1C3AD8FF);
            int x0 = Math.round(this.sx(p[0]));
            int y0 = Math.round(this.sy(p[1]));
            int x1 = Math.round(this.sx(p[2]));
            int y1 = Math.round(this.sy(p[3]));
            g.renderOutline(x0, y0, x1 - x0, y1 - y0, 0x703AD8FF);
        }
        // the part under the mouse or picked, lit
        Implant.Part lit = hover != null ? hover : this.selected;
        if (lit != null) {
            for (float[] r : regions(lit)) {
                this.rect(g, r[0], r[1], r[2], r[3], (int) (40 + 20 * Mth.sin(t / 150.0F)) << 24 | 0xFFE83A);
            }
        }
        int thick = Math.max(1, Math.round(this.u * 0.55F));
        int thin = Math.max(1, Math.round(this.u * 0.3F));
        // the skull
        this.rect(g, -3.0F, -7.6F, 3.0F, -2.0F, BONE);
        this.rect(g, -2.6F, -8.0F, 2.6F, -7.4F, BONE);
        this.rect(g, -2.3F, -5.6F, -0.6F, -4.0F, 0xFF101820);
        this.rect(g, 0.6F, -5.6F, 2.3F, -4.0F, 0xFF101820);
        this.rect(g, -0.4F, -3.8F, 0.4F, -2.9F, 0xFF101820);
        this.rect(g, -2.2F, -1.9F, 2.2F, -0.9F, BONE);
        for (float x = -1.8F; x <= 1.9F; x += 0.6F) {
            this.rect(g, x, -2.0F, x + 0.1F, -1.4F, 0xFF101820);
        }
        // the spine
        for (float y = -0.6F; y < 11.0F; y += 0.85F) {
            this.rect(g, -0.45F, y, 0.45F, y + 0.6F, BONE);
        }
        // the collarbones and the ribs
        this.bone(g, 0.0F, 0.4F, -4.2F, 0.2F, thick, BONE);
        this.bone(g, 0.0F, 0.4F, 4.2F, 0.2F, thick, BONE);
        for (int i = 0; i < 6; i++) {
            float y = 1.4F + i * 1.05F;
            float w = 3.4F - Math.max(0, i - 3) * 0.4F;
            for (int s = -1; s <= 1; s += 2) {
                this.bone(g, 0.0F, y, s * w * 0.7F, y + 0.2F, thin, BONE);
                this.bone(g, s * w * 0.7F, y + 0.2F, s * w, y + 0.9F, thin, BONE);
            }
        }
        this.rect(g, -0.35F, 1.2F, 0.35F, 5.6F, BONE); // the breastbone
        // the pelvis
        this.bone(g, -3.4F, 10.4F, -0.5F, 12.0F, thick, BONE);
        this.bone(g, 3.4F, 10.4F, 0.5F, 12.0F, thick, BONE);
        this.bone(g, -3.4F, 10.4F, -2.0F, 12.4F, thick, BONE);
        this.bone(g, 3.4F, 10.4F, 2.0F, 12.4F, thick, BONE);
        // the arms and hands
        for (int s = -1; s <= 1; s += 2) {
            this.bone(g, s * 4.4F, 0.6F, s * 6.0F, 6.0F, thick, BONE);
            this.bone(g, s * 5.6F, 6.4F, s * 5.5F, 11.0F, thin, BONE);
            this.bone(g, s * 6.4F, 6.4F, s * 6.5F, 11.0F, thin, BONE);
            for (int f = 0; f < 4; f++) {
                float fx = s * (5.1F + f * 0.55F);
                this.bone(g, fx, 11.3F, fx, 12.4F, thin, BONE);
            }
            // the legs and feet
            this.bone(g, s * 2.0F, 12.4F, s * 2.0F, 17.8F, thick, BONE);
            this.rect(g, s * 2.0F - 0.6F, 17.9F, s * 2.0F + 0.6F, 18.6F, BONE);
            this.bone(g, s * 1.6F, 18.8F, s * 1.6F, 23.2F, thick, BONE);
            this.bone(g, s * 2.6F, 18.8F, s * 2.6F, 23.2F, thin, BONE);
            this.bone(g, s * 1.0F, 23.6F, s * 3.4F, 23.6F, thick, BONE);
        }
        // the nerves and their pulses
        List<float[][]> nerves = nerves();
        for (int n = 0; n < nerves.size(); n++) {
            float[][] path = nerves.get(n);
            for (int i = 0; i + 1 < path.length; i++) {
                this.bone(g, path[i][0], path[i][1], path[i + 1][0], path[i + 1][1], thin, 0x90FFD23A);
            }
            float p = ((t + n * 377L) % 1400L) / 1400.0F;
            float[] at = along(path, p);
            int px = Math.round(this.sx(at[0]));
            int py = Math.round(this.sy(at[1]));
            int r = Math.max(1, Math.round(this.u * 0.5F));
            g.fill(px - r, py - r, px + r + 1, py + r + 1, NERVE);
            g.fill(px - r - 1, py - r - 1, px + r + 2, py + r + 2, 0x50FFD23A);
        }
        // the brain's tangle
        for (int i = 0; i < 7; i++) {
            float a = i * 0.9F + t / 900.0F;
            this.bone(g, Mth.cos(a) * 2.2F, -5.0F + Mth.sin(a) * 1.8F, Mth.cos(a + 2.1F) * 2.0F, -5.0F + Mth.sin(a + 2.1F) * 1.6F, thin, 0x60FFD23A);
        }
        // the heart
        float beat = (t % 857L) / 857.0F;
        float pump = beat < 0.15F ? beat / 0.15F : beat < 0.3F ? 1.0F - (beat - 0.15F) / 0.15F : 0.0F;
        float hr = 1.0F + pump * 0.35F;
        this.rect(g, 0.4F - hr * 0.8F, 3.4F - hr * 0.7F, 0.4F + hr * 0.8F, 3.4F + hr * 0.9F, 0xD0FF3A4A);
        this.rect(g, 0.4F - hr * 1.1F, 3.4F - hr * 1.0F, 0.4F + hr * 1.1F, 3.4F + hr * 1.2F, 0x40FF3A4A);
        // the implants in place
        if (state != null) {
            this.implants(g, t, state);
        }
    }

    /** The implants drawn on the X-ray. */
    private void implants(GuiGraphics g, long t, Cyber.Sync state) {
        int glow = (int) (180 + 70 * Mth.sin(t / 200.0F));
        if (state.has(Implant.CYBER_OPTICS)) {
            this.rect(g, -2.2F, -5.5F, -0.7F, -4.1F, glow << 24 | 0xFFE83A);
            this.rect(g, 0.7F, -5.5F, 2.2F, -4.1F, glow << 24 | 0xFFE83A);
            this.bone(g, -2.6F, -4.8F, -3.6F, -4.8F, 1, YELLOW);
            this.bone(g, 2.6F, -4.8F, 3.6F, -4.8F, 1, YELLOW);
        }
        if (state.has(Implant.NEURAL_ACCELERATOR)) {
            for (float y = -0.4F; y < 11.0F; y += 1.7F) {
                this.rect(g, -1.1F, y, 1.1F, y + 0.9F, 0xFF2A3A30);
                this.rect(g, -0.9F, y + 0.2F, 0.9F, y + 0.7F, glow << 24 | 0x40FF90);
            }
        }
        if (state.has(Implant.HYDRAULIC_ARMS)) {
            for (int s = -1; s <= 1; s += 2) {
                this.rect(g, s > 0 ? 4.6F : -7.4F, 6.6F, s > 0 ? 7.4F : -4.6F, 10.6F, 0xC0607080);
                this.bone(g, s * 5.0F, 7.0F, s * 5.0F, 10.2F, 1, CYAN);
                this.bone(g, s * 7.0F, 7.0F, s * 7.0F, 10.2F, 1, CYAN);
            }
        }
        if (state.has(Implant.SUBDERMAL_PLATING)) {
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 2; j++) {
                    float x = -3.4F + j * 3.6F;
                    float y = 1.0F + i * 3.0F;
                    this.rect(g, x, y, x + 3.2F, y + 2.6F, 0x5090A0B0);
                    int x0 = Math.round(this.sx(x));
                    int y0 = Math.round(this.sy(y));
                    g.renderOutline(x0, y0, Math.round(3.2F * this.u), Math.round(2.6F * this.u), 0xA03AD8FF);
                }
            }
        }
        if (state.has(Implant.REINFORCED_TENDONS)) {
            for (int s = -1; s <= 1; s += 2) {
                this.bone(g, s * 1.2F, 13.0F, s * 1.2F, 22.8F, 1, CYAN);
                this.bone(g, s * 3.0F, 13.0F, s * 3.0F, 22.8F, 1, CYAN);
                this.rect(g, s * 2.0F - 0.9F, 17.6F, s * 2.0F + 0.9F, 18.9F, glow << 24 | 0x3AD8FF);
            }
        }
    }

    /** The nerves, as paths in body pixels: the cord, then the branches to the arms and the legs. */
    private static List<float[][]> nerves() {
        List<float[][]> list = new ArrayList<>();
        list.add(new float[][]{{0, -3.5F}, {0, 0}, {0, 5}, {0, 10.6F}});
        for (int s = -1; s <= 1; s += 2) {
            list.add(new float[][]{{0, 0.8F}, {s * 3.0F, 1.0F}, {s * 5.2F, 2.0F}, {s * 5.2F, 7.0F}, {s * 5.8F, 11.2F}, {s * 6.6F, 12.0F}});
            list.add(new float[][]{{0, 10.6F}, {s * 1.4F, 12.2F}, {s * 2.8F, 15.0F}, {s * 2.2F, 18.4F}, {s * 2.0F, 23.0F}, {s * 3.0F, 23.6F}});
            list.add(new float[][]{{0, 4.0F}, {s * 2.0F, 4.6F}, {s * 3.2F, 6.2F}});
            list.add(new float[][]{{0, 7.4F}, {s * 2.2F, 8.0F}, {s * 3.0F, 9.6F}});
        }
        return list;
    }

    /** The point at {@code p} (0..1) along a path. */
    private static float[] along(float[][] path, float p) {
        float total = 0.0F;
        for (int i = 0; i + 1 < path.length; i++) {
            total += (float) Math.hypot(path[i + 1][0] - path[i][0], path[i + 1][1] - path[i][1]);
        }
        float want = p * total;
        for (int i = 0; i + 1 < path.length; i++) {
            float len = (float) Math.hypot(path[i + 1][0] - path[i][0], path[i + 1][1] - path[i][1]);
            if (want <= len) {
                float k = len == 0.0F ? 0.0F : want / len;
                return new float[]{Mth.lerp(k, path[i][0], path[i + 1][0]), Mth.lerp(k, path[i][1], path[i + 1][1])};
            }
            want -= len;
        }
        return path[path.length - 1];
    }

    /** The regions of the body (model pixels) where a part's implant goes. */
    private static float[][] regions(Implant.Part part) {
        return switch (part) {
            case EYES -> new float[][]{{-4, -8, 4, 0}};
            case NERVES -> new float[][]{{-1.2F, -1, 1.2F, 11.5F}};
            case ARMS -> new float[][]{{-8, 0, -4, 12}, {4, 0, 8, 12}};
            case TORSO -> new float[][]{{-4, 0, -1.2F, 12}, {1.2F, 0, 4, 12}};
            case LEGS -> new float[][]{{-4, 12, 0, 24}, {0, 12, 4, 24}};
            case CHEST -> new float[][]{{-1.6F, 1.2F, 1.6F, 5.0F}};
        };
    }

    @Nullable
    private Implant.Part partAt(double mouseX, double mouseY) {
        float mx = (float) ((mouseX - this.cx) / this.u);
        float my = (float) (24.0F - (this.feet - mouseY) / this.u);
        for (Implant.Part part : new Implant.Part[]{Implant.Part.EYES, Implant.Part.CHEST, Implant.Part.NERVES, Implant.Part.ARMS, Implant.Part.LEGS, Implant.Part.TORSO}) {
            for (float[] r : regions(part)) {
                if (mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]) {
                    return part;
                }
            }
        }
        return null;
    }

    /** The top band: the clinic's name, the scan's readouts. */
    private void header(GuiGraphics g, long t, Player player) {
        float a = Mth.clamp(t / 500.0F, 0.0F, 1.0F);
        int alpha = (int) (a * 255) << 24;
        g.fill(0, 0, this.width, 22, (int) (a * 0xC0) << 24 | 0x06101A);
        g.fill(0, 22, this.width, 23, (int) (a * 0xA0) << 24 | 0x3AD8FF);
        g.drawString(this.font, Component.translatable("cyber.otherside.surgery"), 12, 7, alpha | 0xFFE83A, false);
        String phase = Component.translatable(t < ZOOM_MS ? "cyber.otherside.phase.zoom" : t < ZOOM_MS + SCAN_MS ? "cyber.otherside.phase.scan"
                : "cyber.otherside.phase.ready").getString();
        int bpm = 68 + (int) (6 * Mth.sin(t / 2300.0F));
        String readout = phase + "  //  BPM " + bpm + "  //  SYNC " + Math.min(100, (int) (t / 18L)) + "%";
        g.drawString(this.font, readout, this.width - 12 - this.font.width(readout), 7, alpha | 0x3AD8FF, false);
        if (RaceClient.race() == Race.VAMPIRE) {
            Component warn = Component.translatable("cyber.otherside.vampire_rejects");
            g.fill(0, 23, this.width, 36, 0xB0400010);
            g.drawString(this.font, warn, (this.width - this.font.width(warn)) / 2, 26, 0xFFFF8090, false);
        }
    }

    /** Each part's label in its column, with a line to the body. */
    private void callouts(GuiGraphics g, long t, @Nullable Cyber.Sync state, int mouseX, int mouseY) {
        int boxW = Math.min(118, Math.max(80, this.cx - 70));
        int boxH = 30;
        Implant.Part hoverBody = this.partAt(mouseX, mouseY);
        for (int i = 0; i < ANCHORS.length; i++) {
            Object[] anchor = ANCHORS[i];
            Implant.Part part = (Implant.Part) anchor[0];
            int side = (int) anchor[1];
            int row = (int) anchor[2];
            float in = Mth.clamp((t - ZOOM_MS - SCAN_MS - i * 90L) / 260.0F, 0.0F, 1.0F);
            if (in <= 0.0F) {
                continue;
            }
            Implant implant = this.shownIn(part, state);
            boolean has = state != null && state.has(implant);
            int y = 46 + row * (this.height - 92) / 2 - boxH / 2 + (row == 0 ? 10 : row == 2 ? -10 : 0);
            y = Mth.clamp(y, 30, this.height - boxH - 8);
            int x = side < 0 ? 12 : Math.min(this.panelX - 16 - boxW, this.cx + Math.round(10.0F * this.u) + 30);
            if (side > 0) {
                x = Math.max(x, this.cx + Math.round(9.0F * this.u));
            }
            boolean over = mouseX >= x && mouseX < x + boxW && mouseY >= y && mouseY < y + boxH;
            boolean on = this.selected == part || over || hoverBody == part;
            int color = has ? 0xFF40FF90 : on ? YELLOW : CYAN;
            // the line: from the box to an elbow, then to the body
            float ax = this.sx((float) anchor[3]);
            float ay = this.sy((float) anchor[4]);
            float bx = side < 0 ? x + boxW : x;
            float by = y + boxH / 2.0F;
            float ex = Mth.lerp(0.5F, bx, ax);
            float k = in;
            line(g, bx, by, Mth.lerp(k, bx, ex), by, 1, color);
            if (k > 0.5F) {
                float k2 = (k - 0.5F) * 2.0F;
                line(g, ex, by, Mth.lerp(k2, ex, ax), Mth.lerp(k2, by, ay), 1, color);
            }
            if (k >= 1.0F) {
                int r = on ? 3 : 2;
                g.fill(Math.round(ax) - r, Math.round(ay) - r, Math.round(ax) + r + 1, Math.round(ay) + r + 1, color);
                if (has) {
                    int pr = 3 + (int) ((t / 90L) % 6L);
                    g.renderOutline(Math.round(ax) - pr, Math.round(ay) - pr, pr * 2 + 1, pr * 2 + 1, 0x8040FF90);
                }
            }
            // the box
            int a = (int) (in * 255);
            g.fill(x, y, x + boxW, y + boxH, (int) (in * (on ? 0xE0 : 0xB0)) << 24 | 0x081218);
            g.fill(side < 0 ? x : x + boxW - 2, y, side < 0 ? x + 2 : x + boxW, y + boxH, color);
            g.renderOutline(x, y, boxW, boxH, (on ? 0xC0 : 0x60) << 24 | (color & 0xFFFFFF));
            String where = Component.translatable("cyber.otherside.part." + part.key()).getString().toUpperCase(java.util.Locale.ROOT);
            float fit = Math.min(1.0F, (boxW - 11) / (float) Math.max(1, this.font.width(where)));
            g.pose().pushPose();
            g.pose().translate(x + 6, y + 8 - 4 * fit, 0.0F);
            g.pose().scale(fit, fit, 1.0F);
            g.drawString(this.font, where, 0, 0, Math.max(4, a) << 24 | (color & 0xFFFFFF), false);
            g.pose().popPose();
            String what = has ? Component.translatable("item.otherside." + implant.key()).getString() : Component.translatable("cyber.otherside.empty").getString();
            g.pose().pushPose();
            g.pose().translate(x + 6, y + 16, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(this.font, this.font.plainSubstrByWidth(what, (int) ((boxW - 12) / 0.75F)), 0, 0, has ? 0xFFC8FFD8 : 0xFF7A9AA8, false);
            g.pose().popPose();
            this.hits.add(new Hit(x, y, x + boxW, y + boxH, () -> this.pick(part)));
        }
    }

    /** The implant a part shows: the one in place, else one carried for it, else its first. */
    private Implant shownIn(Implant.Part part, @Nullable Cyber.Sync state) {
        for (Implant implant : Implant.values()) {
            if (implant.part == part && state != null && state.has(implant)) {
                return implant;
            }
        }
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                if (player.getInventory().getItem(slot).getItem() instanceof ImplantItem item && item.implant.part == part) {
                    return item.implant;
                }
            }
        }
        return Implant.of(part);
    }

    private void pick(Implant.Part part) {
        this.selected = part;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.4F));
    }

    /** The panel on the right: the part picked, its implant, and what can be put in. */
    private void panel(GuiGraphics g, Player player, @Nullable Cyber.Sync state, int mouseX, int mouseY, long t) {
        int x = this.panelX;
        int y = 32;
        int w = this.panelW;
        int h = this.height - y - 12;
        g.fill(x, y, x + w, y + h, 0xD0061018);
        g.renderOutline(x, y, w, h, 0x803AD8FF);
        g.fill(x, y, x + w, y + 2, CYAN);
        int ty = y + 8;
        if (this.selected == null) {
            for (FormattedCharSequence line : this.font.split(Component.translatable("cyber.otherside.pick_part"), w - 16)) {
                g.drawString(this.font, line, x + 8, ty, 0xFF9AC8D8, false);
                ty += 10;
            }
            ty += 8;
            for (FormattedCharSequence line : this.font.split(Component.translatable("cyber.otherside.surgery_hint"), w - 16)) {
                g.drawString(this.font, line, x + 8, ty, 0xFF6A8A98, false);
                ty += 10;
            }
            return;
        }
        Implant implant = this.shownIn(this.selected, state);
        boolean has = state != null && state.has(implant);
        g.drawString(this.font, Component.translatable("cyber.otherside.part." + this.selected.key()).getString().toUpperCase(java.util.Locale.ROOT), x + 8, ty, YELLOW, false);
        ty += 14;
        g.renderItem(new ItemStack(Cyber.item(implant)), x + 8, ty);
        g.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable("item.otherside." + implant.key()).getString(), w - 36), x + 28, ty + 4,
                has ? 0xFF40FF90 : 0xFFE0F4FF, false);
        ty += 20;
        for (FormattedCharSequence line : this.font.split(Component.translatable("cyber.otherside.implant." + implant.key() + ".desc"), w - 16)) {
            g.drawString(this.font, line, x + 8, ty, 0xFF9AB8C8, false);
            ty += 10;
        }
        ty += 8;
        boolean busy = this.operatingOn != null;
        // another implant for this part carried while one is in: it can be put in over it
        if (has) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                if (player.getInventory().getItem(slot).getItem() instanceof ImplantItem item && item.implant.part == this.selected && item.implant != implant) {
                    int s = slot;
                    g.renderItem(player.getInventory().getItem(slot), x + 8, y + h - 22);
                    this.button(g, x + 28, y + h - 20, w - 36, Component.translatable("cyber.otherside.install").getString(), 0xFF40FF90, mouseX, mouseY,
                            !busy, () -> this.send(Cyber.Action.INSTALL, s, this.selected));
                    break;
                }
            }
        }
        if (has) {
            g.drawString(this.font, Component.translatable("cyber.otherside.installed_here"), x + 8, ty, 0xFF40FF90, false);
            ty += 14;
            this.button(g, x + 8, ty, w - 16, Component.translatable("cyber.otherside.remove").getString(), RED, mouseX, mouseY, !busy,
                    () -> this.send(Cyber.Action.REMOVE, implant.ordinal(), null));
            if (implant == Implant.NEURAL_ACCELERATOR) {
                // since 1.44.0: its mark on the back (the spine of metal), shown or hidden
                boolean shown = state.spine();
                ty += 22;
                for (FormattedCharSequence line : this.font.split(Component.translatable("cyber.otherside.spine_mark.desc"), w - 16)) {
                    g.drawString(this.font, line, x + 8, ty, 0xFF7A9AA8, false);
                    ty += 10;
                }
                ty += 4;
                String label = Component.translatable(shown ? "cyber.otherside.spine_mark.hide" : "cyber.otherside.spine_mark.show").getString();
                this.button(g, x + 8, ty, w - 16, label, shown ? YELLOW : 0xFF40FF90, mouseX, mouseY, !busy,
                        () -> this.send(Cyber.Action.SPINE_MARK, shown ? 0 : 1, null));
            }
            return;
        }
        g.drawString(this.font, Component.translatable("cyber.otherside.in_inventory"), x + 8, ty, 0xFF7A9AA8, false);
        ty += 12;
        boolean any = false;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ImplantItem item && item.implant == implant) {
                any = true;
                int s = slot;
                g.renderItem(stack, x + 8, ty);
                this.button(g, x + 28, ty + 2, w - 36, Component.translatable("cyber.otherside.install").getString(), 0xFF40FF90, mouseX, mouseY,
                        !busy && RaceClient.race() != Race.VAMPIRE, () -> this.send(Cyber.Action.INSTALL, s, this.selected));
                ty += 20;
                break;
            }
        }
        if (!any) {
            for (FormattedCharSequence line : this.font.split(Component.translatable("cyber.otherside.none_in_inventory"), w - 16)) {
                g.drawString(this.font, line, x + 8, ty, 0xFF5A7A88, false);
                ty += 10;
            }
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, int color, int mouseX, int mouseY, boolean enabled, Runnable action) {
        boolean over = enabled && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 14;
        g.fill(x, y, x + w, y + 14, enabled ? (over ? 0x60 : 0x30) << 24 | (color & 0xFFFFFF) : 0x30202830);
        g.renderOutline(x, y, w, 14, enabled ? color : 0xFF404850);
        g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 3, enabled ? 0xFFFFFFFF : 0xFF606870, false);
        if (enabled) {
            this.hits.add(new Hit(x, y, x + w, y + 14, action));
        }
    }

    private void send(int action, int value, @Nullable Implant.Part operation) {
        PacketDistributor.sendToServer(new Cyber.Action(action, value, this.table));
        if (operation != null) {
            this.operatingOn = operation;
            this.operationAt = Util.getMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 1.4F, 0.6F));
        } else {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHAIN_BREAK, 1.2F, 0.6F));
        }
    }

    /** The short operation after "put in": sparks over the part, a progress bar. */
    private void operation(GuiGraphics g) {
        if (this.operatingOn == null) {
            return;
        }
        long since = Util.getMillis() - this.operationAt;
        if (since > OPERATION_MS) {
            this.operatingOn = null;
            return;
        }
        float p = since / (float) OPERATION_MS;
        for (float[] r : regions(this.operatingOn)) {
            float mx = (r[0] + r[2]) / 2.0F;
            float my = (r[1] + r[3]) / 2.0F;
            for (int i = 0; i < 10; i++) {
                float a = i * 0.63F + since / 70.0F;
                float d = ((since / 3L + i * 37L) % 60L) / 60.0F * 3.0F * this.u;
                int px = Math.round(this.sx(mx) + Mth.cos(a) * d);
                int py = Math.round(this.sy(my) + Mth.sin(a) * d);
                g.fill(px, py, px + 2, py + 2, i % 2 == 0 ? 0xFFFFF4A0 : 0xFF3AD8FF);
            }
        }
        int bw = Math.min(200, this.panelX - 40);
        int bx = this.cx - bw / 2;
        int by = this.height - 26;
        g.fill(bx - 2, by - 12, bx + bw + 2, by + 8, 0xC0061018);
        g.drawString(this.font, Component.translatable("cyber.otherside.operating", (int) (p * 100)), bx, by - 10, YELLOW, false);
        g.fill(bx, by, bx + bw, by + 4, 0xFF202830);
        g.fill(bx, by, bx + Math.round(bw * p), by + 4, YELLOW);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Hit hit : List.copyOf(this.hits)) {
                if (mouseX >= hit.x0 && mouseX < hit.x1 && mouseY >= hit.y0 && mouseY < hit.y1) {
                    hit.action.run();
                    return true;
                }
            }
            if (Util.getMillis() - this.openedAt > ZOOM_MS + SCAN_MS) {
                Implant.Part part = this.partAt(mouseX, mouseY);
                if (part != null) {
                    this.pick(part);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void tick() {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(this.table)) > Cyber.TABLE_REACH * Cyber.TABLE_REACH
                || !player.level().getBlockState(this.table).is(com.marco.otherside.OtherSide.SURGERY_TABLE.get())) {
            this.onClose();
        }
    }
}
