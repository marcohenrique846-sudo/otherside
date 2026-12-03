package com.marco.otherside.client.city;

import com.marco.otherside.OtherSide;
import com.marco.otherside.city.Bytecoins;
import com.marco.otherside.client.cyber.CyberClient;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.Rebirth;
import com.marco.otherside.cyber.Scanner;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.83.0, the client's side: the Scanner Eye (R held: every creature in sight framed, the one nearest the middle of the
 * view read out), the Rebirth Core's little robot drawn in the player's place, and the city's shop window.
 */
public final class CityClient {

    private static final ResourceLocation ROBOT = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/rebirth_robot.png");
    public static final KeyMapping SCAN_KEY = new KeyMapping("key.otherside.scan", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R,
            "key.categories.otherside");

    private static final int CYAN = 0xFF40E8FF;

    /** The demo holds the key for itself. */
    public static boolean forceScan;
    private static boolean scanning;
    private static float scanTime;
    /** The creatures in sight and the one read out. */
    private static final List<LivingEntity> SEEN = new ArrayList<>();
    private static LivingEntity picked;
    private static Scanner.Info info;
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;

    private CityClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(SCAN_KEY));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "scanner"), CityClient::renderScanner));
        Scanner.clientInfo = p -> info = p;
        Bytecoins.clientOpen = p -> Minecraft.getInstance().setScreen(new CityShopScreen(p.shop(), p.balance()));
        NeoForge.EVENT_BUS.addListener(CityClient::onTick);
        NeoForge.EVENT_BUS.addListener(CityClient::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(CityClient::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener((RenderHandEvent e) -> {
            Player player = Minecraft.getInstance().player;
            if (player != null && Rebirth.robot(player)) {
                e.setCanceled(true);
            }
        });
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            scanning = false;
            SEEN.clear();
            return;
        }
        boolean want = CyberClient.has(Implant.SCANNER_EYE) && mc.screen == null && (SCAN_KEY.isDown() || forceScan);
        if (want != scanning) {
            scanning = want;
            scanTime = 0.0F;
            info = null;
            PacketDistributor.sendToServer(new Cyber.Action(Cyber.Action.SCAN, want ? 1 : 0, BlockPos.ZERO));
            mc.player.playSound(want ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BEACON_DEACTIVATE, 0.5F, 2.0F);
        }
        SEEN.clear();
        if (!scanning) {
            picked = null;
            return;
        }
        scanTime++;
        Vec3 look = mc.player.getLookAngle();
        Vec3 eye = mc.player.getEyePosition();
        LivingEntity best = null;
        double bestDot = 0.9D;
        AABB box = mc.player.getBoundingBox().inflate(Scanner.RANGE);
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != mc.player && e.isAlive() && !e.isInvisible())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > Scanner.RANGE || !mc.player.hasLineOfSight(e)) {
                continue;
            }
            SEEN.add(e);
            double dot = to.normalize().dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = e;
            }
        }
        if (best != picked) {
            picked = best;
            info = null;
        }
        if (picked != null && (info == null || mc.player.tickCount % 5 == 0)) {
            PacketDistributor.sendToServer(new Scanner.Query(picked.getId()));
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            VIEW.set(event.getModelViewMatrix());
            PROJECTION.set(event.getProjectionMatrix());
            camera = event.getCamera().getPosition();
        }
    }

    /** Where a point of the world falls on the screen (null: behind the eye). */
    private static float[] project(Vec3 at, int w, int h) {
        Vector4f v = new Vector4f((float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z), 1.0F);
        VIEW.transform(v);
        PROJECTION.transform(v);
        if (v.w <= 0.05F) {
            return null;
        }
        return new float[]{(v.x / v.w * 0.5F + 0.5F) * w, (0.5F - v.y / v.w * 0.5F) * h};
    }

    private static void renderScanner(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!scanning || mc.player == null || mc.options.hideGui) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float in = Mth.clamp((scanTime + partial) / 6.0F, 0.0F, 1.0F);
        g.fill(0, 0, w, h, (int) (22 * in) << 24 | 0x40E8FF);
        int line = (int) ((scanTime + partial) * 4.0F) % h;
        g.fill(0, line, w, line + 1, 0x3040E8FF);
        g.drawString(mc.font, Component.translatable("scan.otherside.mode", SEEN.size()), 8, 8, CYAN, true);
        for (LivingEntity e : SEEN) {
            Vec3 pos = e.getPosition(partial);
            AABB box = e.getBoundingBox().move(pos.subtract(e.position()));
            float x0 = Float.MAX_VALUE;
            float y0 = Float.MAX_VALUE;
            float x1 = -Float.MAX_VALUE;
            float y1 = -Float.MAX_VALUE;
            boolean behind = false;
            for (int i = 0; i < 8 && !behind; i++) {
                float[] p = project(new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY,
                        (i & 4) == 0 ? box.minZ : box.maxZ), w, h);
                if (p == null) {
                    behind = true;
                } else {
                    x0 = Math.min(x0, p[0]);
                    y0 = Math.min(y0, p[1]);
                    x1 = Math.max(x1, p[0]);
                    y1 = Math.max(y1, p[1]);
                }
            }
            if (behind || x1 < 0 || y1 < 0 || x0 > w || y0 > h) {
                continue;
            }
            boolean on = e == picked;
            corners(g, (int) x0, (int) y0, (int) x1, (int) y1, on ? CYAN : 0x9040E8FF, on ? 2 : 1);
            if (on) {
                panel(g, mc, e, (int) x0, (int) y0, (int) x1, w, h);
            } else {
                g.drawString(mc.font, e.getDisplayName(), (int) x0, (int) y0 - 10, 0xA0C8F8FF, true);
            }
        }
    }

    /** The four corners of a frame. */
    private static void corners(GuiGraphics g, int x0, int y0, int x1, int y1, int color, int t) {
        int len = Math.max(4, Math.min(x1 - x0, y1 - y0) / 5);
        for (int sx = 0; sx < 2; sx++) {
            for (int sy = 0; sy < 2; sy++) {
                int x = sx == 0 ? x0 : x1;
                int y = sy == 0 ? y0 : y1;
                g.fill(sx == 0 ? x : x - len, sy == 0 ? y : y - t, sx == 0 ? x + len : x, sy == 0 ? y + t : y, color);
                g.fill(sx == 0 ? x : x - t, sy == 0 ? y : y - len, sx == 0 ? x + t : x, sy == 0 ? y + len : y, color);
            }
        }
    }

    /** The read-out beside the creature picked: its name, health as bars, and what the server told. */
    private static void panel(GuiGraphics g, Minecraft mc, LivingEntity e, int x0, int y0, int x1, int w, int h) {
        List<Component> lines = new ArrayList<>();
        if (info != null && info.entity() == e.getId()) {
            lines.addAll(info.lines());
        }
        int pw = Math.max(90, mc.font.width(e.getDisplayName()) + 12);
        for (Component c : lines) {
            pw = Math.max(pw, mc.font.width(c) + 12);
        }
        int ph = 22 + lines.size() * 10;
        int x = x1 + 12 + pw < w ? x1 + 12 : x0 - 12 - pw;
        x = Mth.clamp(x, 2, w - pw - 2);
        int y = Mth.clamp(y0, 20, Math.max(20, h - ph - 40));
        g.fill(x, y, x + pw, y + ph, 0x90041820);
        corners(g, x, y, x + pw, y + ph, CYAN, 1);
        g.fill(x1, y + 8, x, y + 9, 0x8040E8FF);
        g.drawString(mc.font, e.getDisplayName(), x + 6, y + 4, 0xFFFFFFFF, false);
        float health = Mth.clamp(e.getHealth() / Math.max(1.0F, e.getMaxHealth()), 0.0F, 1.0F);
        for (int i = 0; i < 20; i++) {
            int bx = x + 6 + i * (pw - 12) / 20;
            g.fill(bx, y + 15, bx + Math.max(1, (pw - 12) / 20 - 1), y + 18, i < health * 20 ? CYAN : 0x4040E8FF);
        }
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), x + 6, y + 22 + i * 10, 0xFFB8F4FF, false);
        }
    }

    // --- the little robot --------------------------------------------------------------------------------------------

    private static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!Rebirth.robot(player)) {
            return;
        }
        event.setCanceled(true);
        float partial = event.getPartialTick();
        float age = player.tickCount + partial;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (the pose is at the feet; the robot hovers a little and turns with the head)
        pose.translate(0.0D, 0.32D + Mth.sin(age * 0.25F) * 0.04D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot)));
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(ROBOT));
        sphere(pose.last(), buffer, 0.3F, event.getPackedLight());
        pose.popPose();
    }

    /** A ball of 16 by 10 faces wearing the texture round it (its eye at the middle of the sheet, facing -z). */
    private static void sphere(PoseStack.Pose pose, VertexConsumer buffer, float radius, int light) {
        int around = 16;
        int down = 10;
        for (int i = 0; i < around; i++) {
            for (int j = 0; j < down; j++) {
                int[][] quad = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int[] c : quad) {
                    float u = c[0] / (float) around;
                    float v = c[1] / (float) down;
                    float a = u * Mth.TWO_PI;
                    float b = v * Mth.PI;
                    float nx = Mth.sin(b) * Mth.sin(a);
                    float ny = Mth.cos(b);
                    float nz = Mth.sin(b) * Mth.cos(a);
                    buffer.addVertex(pose, nx * radius, ny * radius, nz * radius).setColor(-1).setUv(u, v)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                }
            }
        }
    }
}
