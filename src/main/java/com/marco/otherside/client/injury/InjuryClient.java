package com.marco.otherside.client.injury;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.client.combat.CombatClient;
import com.marco.otherside.injury.BandageItem;
import com.marco.otherside.injury.BodyPart;
import com.marco.otherside.injury.Injuries;
import com.marco.otherside.injury.InjuryData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * The client side of the wounds: what each player's wounds are (as last synced), drops of blood falling from the
 * badly wounded parts, the little body in the corner of the screen showing the local player's wounds (green to red,
 * white where a bandage is), and the bandage screen.
 */
public final class InjuryClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "injuries");
    private static final Map<Integer, Injuries.Sync> STATES = new HashMap<>();
    /** When the local player was last wounded (the little body flashes). */
    private static long woundedAt;

    private InjuryClient() {
    }

    public static void init() {
        Injuries.clientSync = sync -> {
            Minecraft mc = Minecraft.getInstance();
            Injuries.Sync old = STATES.put(sync.entityId(), sync);
            if (mc.player != null && sync.entityId() == mc.player.getId() && old != null) {
                for (BodyPart part : BodyPart.ALL) {
                    if (sync.level(part) > old.level(part)) {
                        woundedAt = net.minecraft.Util.getMillis();
                    }
                }
            }
        };
        BandageItem.clientOpen = () -> Minecraft.getInstance().setScreen(new BandageScreen());
    }

    @Nullable
    public static Injuries.Sync of(Player player) {
        return STATES.get(player.getId());
    }

    public static int level(Player player, BodyPart part) {
        Injuries.Sync s = of(player);
        return s == null ? 0 : s.level(part);
    }

    public static boolean bandaged(Player player, BodyPart part) {
        Injuries.Sync s = of(player);
        return s != null && s.bandaged(part);
    }

    /** Drops of blood from the parts wounded twice or more (every few ticks, fewer with the particles turned down). */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            STATES.clear();
            return;
        }
        if (mc.isPaused() || STATES.isEmpty()) {
            return;
        }
        float amount = Math.max(0.25F, ParticleSettings.amount());
        STATES.entrySet().removeIf(e -> !(mc.level.getEntity(e.getKey()) instanceof Player));
        for (var e : STATES.entrySet()) {
            if (!(mc.level.getEntity(e.getKey()) instanceof Player player) || player.isInvisible()
                    || player == mc.player && mc.options.getCameraType().isFirstPerson() && mc.level.random.nextInt(3) > 0) {
                continue;
            }
            for (BodyPart part : BodyPart.ALL) {
                int level = e.getValue().level(part);
                if (level >= 2 && mc.level.random.nextFloat() < 0.04F * level * amount) {
                    double y = player.getY() + player.getBbHeight() * Mth.lerp(mc.level.random.nextFloat(), part.low, part.high);
                    double spread = part == BodyPart.ARMS ? 0.4D : 0.2D;
                    mc.level.addParticle(new DustParticleOptions(new Vector3f(0.5F, 0.0F, 0.02F), 0.7F),
                            player.getX() + (mc.level.random.nextDouble() - 0.5D) * spread, y,
                            player.getZ() + (mc.level.random.nextDouble() - 0.5D) * spread, 0.0D, -0.05D, 0.0D);
                }
            }
        }
    }

    /** The little body in the bottom left corner: shown while wounded or in the combat mode. */
    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        Injuries.Sync s = of(mc.player);
        boolean any = s != null && (s.levels() != 0 || s.bandaged() != 0);
        if (!any && !CombatClient.mode()) {
            return;
        }
        int x = 6;
        int y = g.guiHeight() - 46;
        float flash = Mth.clamp(1.0F - (net.minecraft.Util.getMillis() - woundedAt) / 600.0F, 0.0F, 1.0F);
        g.fill(x - 3, y - 3, x + 19, y + 37, (int) (0x70 + 0x60 * flash) << 24 | (flash > 0.0F ? 0x400000 : 0x000000));
        drawBody(g, x, y, s, 1, -1, -1);
    }

    /**
     * A small body (16 wide, 34 tall at {@code scale} 1), each part coloured by its wound: grey-green whole, yellow,
     * orange, red; with a white stripe where a bandage is. {@code hovered} part (ordinal, -1: none) is outlined.
     */
    /** The body as the bandage's screen draws it, alive: its parts breathe, the one under the mouse lifts, a wound throbs, a bandage wraps itself on. */
    static void drawLiving(GuiGraphics g, int x, int y, @Nullable Injuries.Sync s, int scale, int hovered, float in) {
        float time = Motion.time();
        for (BodyPart part : BodyPart.ALL) {
            int level = s == null ? 0 : s.level(part);
            boolean bandage = s != null && s.bandaged(part);
            float come = Motion.back(in * 1.8F - part.ordinal() * 0.16F);
            if (come <= 0.02F) {
                continue;
            }
            float lit = Motion.hover("body." + part, part.ordinal() == hovered);
            float wrap = Motion.ease("wrap." + part, bandage ? 1.0F : 0.0F, bandage ? 1.0F : 0.0F, 5.0F);
            float hurt = Motion.ease("hurt." + part, level, level, 5.0F);
            float throb = hurt * Math.max(0.0F, Mth.sin(time * (2.5F + hurt * 1.6F) + part.ordinal())) * 0.035F;
            int low = Mth.floor(hurt);
            int color = Motion.mix(colour(low), colour(Math.min(low + 1, 3)), hurt - low);
            for (int[] r : rects(part)) {
                float w = r[2] * scale;
                float h = r[3] * scale;
                float cx = x + r[0] * scale + w / 2.0F;
                float cy = y + r[1] * scale + h / 2.0F + Mth.sin(time * 1.7F) * (part.ordinal() < 3 ? 0.9F : 0.2F);
                float size = come * (1.0F + 0.08F * lit + throb);
                g.pose().pushPose();
                g.pose().translate(cx, cy, 0.0F);
                g.pose().scale(size, size, 1.0F);
                if (hurt > 0.05F || lit > 0.02F) {
                    Motion.glow(g, 0.0F, 0.0F, w * 0.95F, h * 0.95F, Motion.alpha(0.18F * Math.min(1.0F, hurt) + 0.25F * lit, hurt > 0.05F ? color : 0xBFFFD8));
                }
                Motion.box(g, -w / 2, -h / 2, w / 2, h / 2, color);
                Motion.box(g, -w / 2, -h / 2, w / 2, -h / 2 + 2, 0x38FFFFFF);
                Motion.box(g, -w / 2, h / 2 - 2, w / 2, h / 2, 0x38000000);
                if (wrap > 0.02F) {
                    Motion.box(g, -w / 2, -scale, -w / 2 + w * wrap, scale, 0xFFF4F0E6);
                }
                if (lit > 0.02F) {
                    com.marco.otherside.client.gui.ScreenMotion.corners(g, -w / 2 - 2, -h / 2 - 2, w / 2 + 2, h / 2 + 2, 6.0F, Motion.alpha(lit, 0xFFFFFF));
                }
                g.pose().popPose();
            }
        }
    }

    static void drawBody(GuiGraphics g, int x, int y, @Nullable Injuries.Sync s, int scale, int hovered, int pulse) {
        for (BodyPart part : BodyPart.ALL) {
            int level = s == null ? 0 : s.level(part);
            boolean bandage = s != null && s.bandaged(part);
            int color = colour(level);
            for (int[] r : rects(part)) {
                int x0 = x + r[0] * scale;
                int y0 = y + r[1] * scale;
                int x1 = x0 + r[2] * scale;
                int y1 = y0 + r[3] * scale;
                g.fill(x0, y0, x1, y1, color);
                if (bandage) {
                    int mid = (y0 + y1) / 2;
                    g.fill(x0, mid - scale, x1, mid + scale, 0xFFF4F0E6);
                }
                if (level > 0 && part.ordinal() == pulse) {
                    g.fill(x0, y0, x1, y1, 0x50FFFFFF);
                }
                if (part.ordinal() == hovered) {
                    g.renderOutline(x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, 0xFFFFFFFF);
                }
            }
        }
    }

    static int colour(int level) {
        return switch (level) {
            case 0 -> 0xFF6E8C78;
            case 1 -> 0xFFE8C840;
            case 2 -> 0xFFE87A28;
            default -> 0xFFD01E28;
        };
    }

    /** Where each part is drawn in the little body (x, y, width, height at scale 1). */
    static int[][] rects(BodyPart part) {
        return switch (part) {
            case HEAD -> new int[][]{{4, 0, 8, 8}};
            case TORSO -> new int[][]{{4, 9, 8, 11}};
            case ARMS -> new int[][]{{0, 9, 3, 11}, {13, 9, 3, 11}};
            case LEGS -> new int[][]{{4, 21, 3, 9}, {9, 21, 3, 9}};
            case FEET -> new int[][]{{3, 31, 4, 3}, {9, 31, 4, 3}};
        };
    }

    /** The part of the little body (drawn at {@code x, y}, {@code scale}) under the mouse, or -1. */
    static int partAt(int x, int y, int scale, double mouseX, double mouseY) {
        for (BodyPart part : BodyPart.ALL) {
            for (int[] r : rects(part)) {
                int x0 = x + r[0] * scale;
                int y0 = y + r[1] * scale;
                if (mouseX >= x0 - 1 && mouseX < x0 + r[2] * scale + 1 && mouseY >= y0 - 1 && mouseY < y0 + r[3] * scale + 1) {
                    return part.ordinal();
                }
            }
        }
        return -1;
    }

    static int max() {
        return InjuryData.MAX;
    }
}
