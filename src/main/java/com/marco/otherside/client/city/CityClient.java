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
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 1.83.0, the client's side: the Scanner Eye (R held: every creature in sight framed, the one nearest the middle of the
 * view read out), the Rebirth Core's little robot drawn in the player's place, and the city's shop window.
 */
public final class CityClient {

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
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "rebirth_blood"), CityClient::renderBlood));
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
            WERE_ROBOTS.clear();
            REFORMING.clear();
            viewBefore = null;
            return;
        }
        trackReforming(mc);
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
            renderReforming(event);
        }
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

    // --- the little robot: a mechanical heart (1.85.0) ---------------------------------------------------------------

    private static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        Integer left = REFORMING.get(player.getId());
        if (left != null && left > REFORM_TICKS * (1.0F - SHOWN_AT)) {
            event.setCanceled(true); // (the body is not whole yet)
            return;
        }
        if (!Rebirth.robot(player)) {
            return;
        }
        event.setCanceled(true);
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        float walk = player.walkAnimation.position(partial);
        float speed = Math.min(1.0F, player.walkAnimation.speed(partial));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot)));
        HeartModel.render(pose, event.getMultiBufferSource().getBuffer(HeartModel.type()), event.getPackedLight(), walk, speed,
                player.tickCount + partial);
        pose.popPose();
    }

    /** A box wearing one 16x16 tile of the 64x16 flesh sheet. */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, float x0, float y0, float z0, float x1, float y1, float z1,
                            int tile, int light) {
        quad(pose, buffer, tile, light, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, tile, light, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(pose, buffer, tile, light, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, tile, light, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, buffer, tile, light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, tile, light, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int tile, int light, float nx, float ny, float nz, float... v) {
        float u0 = tile * 0.25F;
        float[] uv = {u0, 0.0F, u0, 1.0F, u0 + 0.25F, 1.0F, u0 + 0.25F, 0.0F};
        for (int i = 0; i < 4; i++) {
            buffer.addVertex(pose, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(-1).setUv(uv[i * 2], uv[i * 2 + 1])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    // --- 1.85.0: the body grown back round the robot ------------------------------------------------------------------

    public static final int REFORM_TICKS = Rebirth.REGROW_TICKS;
    /** The part of it after which the player's own body is drawn, the loose flesh falling off. */
    private static final float SHOWN_AT = 0.82F;
    private static final ResourceLocation FLESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/rebirth_flesh.png");
    /** Players who are the robot now, and those whose bodies are coming back (ticks left). */
    private static final Set<Integer> WERE_ROBOTS = new HashSet<>();
    private static final Map<Integer, Integer> REFORMING = new HashMap<>();
    /** One's own view, set aside while one watches oneself being rebuilt. */
    private static CameraType viewBefore;

    /** A lump of the body being built: where it ends (blocks from the feet, x rightward) and what it is made of. */
    private record Lump(float x, float y, float z, float order) {
    }

    private static final List<Lump> BODY = body();

    /** The player's shape in lumps of two pixels, each ordered by how far it is from the heart. */
    private static List<Lump> body() {
        List<Lump> out = new ArrayList<>();
        float px = 1.8F / 32.0F;
        // each limb: x0, y0, z0, x1, y1, z1 in pixels
        int[][] limbs = {{-4, 12, -2, 4, 24, 2}, {-4, 24, -4, 4, 32, 4}, {-8, 12, -2, -4, 24, 2}, {4, 12, -2, 8, 24, 2},
                {-4, 0, -2, 0, 12, 2}, {0, 0, -2, 4, 12, 2}};
        float far = 0.0F;
        for (int[] l : limbs) {
            for (int x = l[0]; x < l[3]; x += 2) {
                for (int y = l[1]; y < l[4]; y += 2) {
                    for (int z = l[2]; z < l[5]; z += 2) {
                        if (x > l[0] && x < l[3] - 2 && y > l[1] && y < l[4] - 2 && z > l[2] && z < l[5] - 2) {
                            continue; // (hidden inside)
                        }
                        float d = (float) Math.sqrt((x + 1) * (x + 1) + (y + 1 - 19) * (y + 1 - 19));
                        far = Math.max(far, d);
                        out.add(new Lump((x + 1) * px, (y + 1) * px, (z + 1) * px, d));
                    }
                }
            }
        }
        float most = far;
        out.replaceAll(l -> new Lump(l.x(), l.y(), l.z(), l.order() / most));
        return out;
    }

    private static void trackReforming(Minecraft mc) {
        REFORMING.replaceAll((id, t) -> t - 1);
        REFORMING.values().removeIf(t -> t <= 0);
        for (Player p : mc.level.players()) {
            if (Rebirth.robot(p)) {
                WERE_ROBOTS.add(p.getId());
                if (p.tickCount % 7 == 0) {
                    // sparks at its seams and a little steam from its pipes
                    mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, p.getX() + (p.getRandom().nextDouble() - 0.5D) * 0.4D,
                            p.getY() + 0.3D, p.getZ() + (p.getRandom().nextDouble() - 0.5D) * 0.4D, 0.0D, 0.05D, 0.0D);
                    mc.level.addParticle(ParticleTypes.SMOKE, p.getX(), p.getY() + 0.62D, p.getZ(), 0.0D, 0.02D, 0.0D);
                }
            } else if (WERE_ROBOTS.remove(p.getId()) && p.isAlive()) {
                REFORMING.put(p.getId(), REFORM_TICKS);
                if (p == mc.player && mc.options.getCameraType().isFirstPerson()) {
                    viewBefore = mc.options.getCameraType();
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                }
            }
        }
        if (viewBefore != null && !REFORMING.containsKey(mc.player.getId())) {
            mc.options.setCameraType(viewBefore);
            viewBefore = null;
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /**
     * The robot trembles, rises to where the chest will be and shrinks into a heart; flesh and bone fly in and set round
     * it, outward from the chest; when the body is whole the spare flesh drops away.
     */
    private static void renderReforming(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (REFORMING.isEmpty() || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Vec3 view = event.getCamera().getPosition();
        for (var entry : REFORMING.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof Player p)) {
                continue;
            }
            float t = Mth.clamp((REFORM_TICKS - entry.getValue() + partial) / REFORM_TICKS, 0.0F, 1.0F);
            float time = t * REFORM_TICKS;
            Vec3 at = p.getPosition(partial);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + 1.0D, at.z));
            pose.pushPose();
            pose.translate(at.x - view.x, at.y - view.y, at.z - view.z);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)));
            if (t < SHOWN_AT) {
                float rise = smooth((t - 0.1F) / 0.25F);
                float shake = 0.015F * (1.0F - rise * 0.6F);
                pose.pushPose();
                pose.translate(Mth.sin(time * 3.7F) * shake, Mth.lerp(rise, 0.0F, 0.85F), Mth.cos(time * 4.3F) * shake);
                float small = Mth.lerp(smooth((t - 0.35F) / 0.35F), 1.0F, 0.55F);
                pose.scale(small, small, small);
                HeartModel.render(pose, buffers.getBuffer(HeartModel.type()), light, 0.0F, 0.0F, time * (1.0F + t));
                pose.popPose();
                buffers.endBatch(HeartModel.type());
            }
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(FLESH));
            Random r = new Random(p.getId() * 31L);
            for (int i = 0; i < BODY.size(); i++) {
                Lump lump = BODY.get(i);
                float angle = r.nextFloat() * Mth.TWO_PI;
                float far = 1.0F + r.nextFloat() * 1.5F;
                float jitter = r.nextFloat();
                float start = 0.14F + lump.order() * 0.45F + jitter * 0.06F;
                float k = Mth.clamp((t - start) / 0.17F, 0.0F, 1.0F);
                // before its turn a lump lies on the floor round about; the loose ones circle low
                if (t < start && i % 3 != 0) {
                    continue;
                }
                float ease = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
                float a = angle + (1.0F - ease) * (2.5F + time * 0.02F);
                float x = Mth.lerp(ease, Mth.cos(a) * far, lump.x());
                float y = Mth.lerp(ease, 0.04F + jitter * 0.12F, lump.y()) + Mth.sin(ease * Mth.PI) * 0.35F;
                float z = Mth.lerp(ease, Mth.sin(a) * far, lump.z());
                float size = 1.8F / 32.0F * (k >= 1.0F ? 1.04F + 0.12F * Mth.sin(time * 0.7F + i) * (1.0F - t) : 0.5F + jitter * 0.4F);
                // bone first, then muscle over it
                int tile = t < start + 0.24F && i % 4 == 0 ? 2 : i % 9 == 1 ? 3 : i & 1;
                if (t >= SHOWN_AT) {
                    // the spare flesh slides off the whole body
                    float fall = (t - SHOWN_AT - jitter * 0.06F) / (1.0F - SHOWN_AT);
                    if (i % 4 != 0 || fall >= 0.9F) {
                        continue;
                    }
                    fall = Math.max(0.0F, fall);
                    y = Math.max(0.03F, y - fall * fall * 2.2F);
                    x *= 1.0F + fall * 0.8F;
                    z *= 1.0F + fall * 0.8F;
                    size *= 0.8F * (1.0F - fall);
                }
                pose.pushPose();
                pose.translate(x, y, z);
                if (k < 1.0F) {
                    pose.mulPose(Axis.YP.rotation(a * 2.0F));
                    pose.mulPose(Axis.XP.rotation(i + time * 0.3F * (1.0F - ease)));
                }
                box(pose.last(), buffer, -size, -size, -size, size, size, size, tile, light);
                pose.popPose();
            }
            pose.popPose();
            buffers.endBatch(RenderType.entityCutoutNoCull(FLESH));
        }
    }

    /** A red veil over one's own view as the body comes back. */
    private static void renderBlood(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Integer left = mc.player == null ? null : REFORMING.get(mc.player.getId());
        if (left == null || mc.options.hideGui) {
            return;
        }
        float k = left / (float) REFORM_TICKS;
        k *= 0.6F + 0.4F * Math.abs(Mth.sin(left * 0.35F));
        int w = g.guiWidth();
        int h = g.guiHeight();
        int edge = (int) (180 * k) << 24 | 0x500004;
        g.fillGradient(0, 0, w, h / 3, edge, 0x00500004);
        g.fillGradient(0, h * 2 / 3, w, h, 0x00500004, edge);
        g.fill(0, 0, w, h, (int) (60 * k) << 24 | 0x700006);
    }
}
