package com.marco.otherside.client.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The client side of the cyber-human: the implants as the server told them (the local player's and, for the
 * after-images, everyone's accelerator), the race key running the Neural Accelerator, and its looks: while it runs the
 * player leaves a trail of coloured after-images (green to yellow to magenta), the screen takes a green tint with
 * coloured edges, and the view widens a little. The Cyber Optics show the name and health of the creature looked at.
 */
public final class CyberClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "cyber");

    /** One after-image: where and how the player stood, and when it was left. */
    private record Ghost(Vec3 pos, float bodyYaw, float headYaw, float pitch, float limbPos, float limbSpeed, float attack,
                         float age, boolean crouching, int index, float born) {
    }

    private static final Map<Integer, Cyber.Sync> STATES = new HashMap<>();
    private static final Map<Integer, Deque<Ghost>> GHOSTS = new HashMap<>();
    private static final int[] TRAIL = {0x40FF90, 0x9CFF3A, 0xFFE83A, 0xFF7A3A, 0xFF3AA8, 0xB43AFF, 0x3AD8FF};
    private static final int GHOST_LIFE = 14;
    @Nullable
    private static Cyber.Sync local;
    /** Ticks the local accelerator has run (the flash and the HUD), and the counter of after-images left. */
    private static int localRun;
    private static int ghostCount;
    /** Ticks since the accelerator came back ready (the icon flashes), and whether it was waiting last tick. */
    private static int readyFor = 100;
    private static boolean wasWaiting;

    private CyberClient() {
    }

    public static void init() {
        Cyber.clientSync = sync -> {
            Minecraft mc = Minecraft.getInstance();
            STATES.put(sync.entity(), sync);
            if (mc.player != null && sync.entity() == mc.player.getId()) {
                if (sync.active() > 0 && (local == null || local.active() == 0)) {
                    localRun = 0;
                }
                local = sync;
            }
        };
        Cyber.clientImplants = player -> {
            Cyber.Sync sync = STATES.get(player.getId());
            return sync == null ? 0 : sync.implants();
        };
        Cyber.clientRunning = CyberClient::running;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CyberClient::onUse);
    }

    /**
     * 1.104.0: the Surgery Table is two blocks tall but only one block: a click on its back or headrest, up in the block above,
     * is passed on to it.
     */
    private static void onUse(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || mc.player == null || mc.level == null || mc.gameMode == null
                || mc.player.isSpectator()) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0F);
        double reach = mc.player.blockInteractionRange();
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            reach = Math.min(reach, mc.hitResult.getLocation().distanceTo(eye));
        }
        for (double d = 0.0D; d < reach; d += 0.05D) {
            Vec3 at = eye.add(look.scale(d));
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at).below();
            var state = mc.level.getBlockState(pos);
            if (!state.is(OtherSide.SURGERY_TABLE.get())) {
                continue;
            }
            for (AABB box : state.getShape(mc.level, pos).toAabbs()) {
                if (box.move(pos).contains(at)) {
                    mc.gameMode.useItemOn(mc.player, event.getHand(), new net.minecraft.world.phys.BlockHitResult(at, net.minecraft.core.Direction.UP, pos, false));
                    event.setSwingHand(true);
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    /** What the client knows of {@code player}'s implants (null: none told). */
    @Nullable
    public static Cyber.Sync stateOf(Player player) {
        return STATES.get(player.getId());
    }

    @Nullable
    public static Cyber.Sync state() {
        return local;
    }

    public static boolean has(Implant implant) {
        return local != null && local.has(implant);
    }

    /** The race key, for a cyber-human: the Neural Accelerator. */
    public static void accelerate() {
        PacketDistributor.sendToServer(new Cyber.Action(Cyber.Action.ACCELERATE, 0, net.minecraft.core.BlockPos.ZERO));
    }

    private static boolean running(Player player) {
        Cyber.Sync sync = STATES.get(player.getId());
        return sync != null && sync.active() > 0;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            STATES.clear();
            GHOSTS.clear();
            local = null;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        // the accelerators count down here between the server's syncs
        for (Map.Entry<Integer, Cyber.Sync> e : STATES.entrySet()) {
            Cyber.Sync s = e.getValue();
            if (s.active() > 0 || s.cooldown() > 0 || s.core() > 0) {
                e.setValue(new Cyber.Sync(s.entity(), s.implants(), Math.max(0, s.active() - 1), Math.max(0, s.cooldown() - 1), Math.max(0, s.core() - 1)));
            }
        }
        local = STATES.get(mc.player.getId());
        if (local != null && local.active() > 0) {
            localRun++;
        }
        boolean waiting = local != null && local.cooldown() > 0;
        readyFor = wasWaiting && !waiting ? 0 : readyFor + 1;
        wasWaiting = waiting;
        float now = mc.level.getGameTime();
        for (Player player : mc.level.players()) {
            if (running(player) && player.tickCount % 2 == 0 && !player.isInvisible()) {
                Deque<Ghost> trail = GHOSTS.computeIfAbsent(player.getId(), k -> new ArrayDeque<>());
                trail.addLast(new Ghost(player.position(), player.yBodyRot, player.yHeadRot, player.getXRot(), player.walkAnimation.position(),
                        player.walkAnimation.speed(), player.getAttackAnim(0.0F), player.tickCount, player.isCrouching(), ghostCount++, now));
            }
        }
        for (Iterator<Map.Entry<Integer, Deque<Ghost>>> it = GHOSTS.entrySet().iterator(); it.hasNext(); ) {
            Deque<Ghost> trail = it.next().getValue();
            while (!trail.isEmpty() && now - trail.peekFirst().born > GHOST_LIFE) {
                trail.pollFirst();
            }
            if (trail.isEmpty()) {
                it.remove();
            }
        }
    }

    /** The after-images, drawn after the entities: the player's own model, tinted and fading. */
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || GHOSTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float now = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Map.Entry<Integer, Deque<Ghost>> e : GHOSTS.entrySet()) {
            Entity entity = mc.level.getEntity(e.getKey());
            if (!(entity instanceof AbstractClientPlayer player)) {
                continue;
            }
            boolean self = player == mc.player && mc.options.getCameraType().isFirstPerson();
            if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
                continue;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            RenderType type = RenderType.entityTranslucentEmissive(player.getSkin().texture());
            for (Ghost ghost : e.getValue()) {
                float life = (now - ghost.born) / GHOST_LIFE;
                if (life >= 1.0F || self && ghost.pos.distanceToSqr(player.position()) < 1.2D) {
                    continue;
                }
                int alpha = (int) ((1.0F - life) * (1.0F - life) * 150.0F);
                if (alpha <= 4) {
                    continue;
                }
                int rgb = TRAIL[Math.floorMod(ghost.index, TRAIL.length)];
                pose.pushPose();
                pose.translate(ghost.pos.x - cam.x, ghost.pos.y - cam.y, ghost.pos.z - cam.z);
                pose.mulPose(Axis.YP.rotationDegrees(180.0F - ghost.bodyYaw));
                pose.scale(-1.0F, -1.0F, 1.0F);
                pose.scale(0.9375F, 0.9375F, 0.9375F);
                pose.translate(0.0F, -1.501F, 0.0F);
                model.attackTime = ghost.attack;
                model.crouching = ghost.crouching;
                model.riding = false;
                model.young = false;
                model.setupAnim(player, ghost.limbPos, ghost.limbSpeed, ghost.age, Mth.wrapDegrees(ghost.headYaw - ghost.bodyYaw), ghost.pitch);
                model.renderToBuffer(pose, buffers.getBuffer(type), 0xF000F0, OverlayTexture.NO_OVERLAY, alpha << 24 | rgb);
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    /** The view widens a little while the accelerator runs (most at its start). */
    public static void onFov(ComputeFovModifierEvent event) {
        if (local != null && local.active() > 0 && event.getPlayer() == Minecraft.getInstance().player) {
            float kick = Math.max(0.0F, 1.0F - localRun / 8.0F);
            event.setNewFovModifier(event.getNewFovModifier() * (1.06F + 0.1F * kick));
        }
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || local == null) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (local.active() > 0) {
            accelOverlay(g, w, h, local.active() - partial);
        }
        if (local.has(Implant.NEURAL_ACCELERATOR)) {
            accelIcon(g, mc, w, h, partial);
        }
        if (local.has(Implant.CYBER_OPTICS)) {
            optics(g, mc, w, h, partial);
        }
    }

    /** While the accelerator runs: a green tint, coloured bands along the edges, a flash at the start, the time left. */
    private static void accelOverlay(GuiGraphics g, int w, int h, float left) {
        float run = localRun;
        float in = Mth.clamp(run / 4.0F, 0.0F, 1.0F);
        float out = Mth.clamp(left / 10.0F, 0.0F, 1.0F);
        float k = in * out;
        g.fill(0, 0, w, h, (int) (28 * k) << 24 | 0x30FF80);
        // the chromatic edges: green and magenta bands pulled apart
        int band = Math.max(6, w / 40);
        for (int i = 0; i < band; i++) {
            int a = (int) ((1.0F - i / (float) band) * 90 * k);
            g.fill(i, 0, i + 1, h, a << 24 | 0x40FF90);
            g.fill(w - 1 - i, 0, w - i, h, a << 24 | 0xFF3AA8);
            g.fill(0, i, w, i + 1, (a / 2) << 24 | 0x3AD8FF);
            g.fill(0, h - 1 - i, w, h - i, (a / 2) << 24 | 0xFFE83A);
        }
        // scan lines drifting down
        int offset = (int) (run * 3.0F) % 6;
        for (int y = offset; y < h; y += 6) {
            g.fill(0, y, w, y + 1, (int) (10 * k) << 24 | 0xFFFFFF);
        }
        if (run < 6.0F) {
            int flash = (int) ((1.0F - run / 6.0F) * 140);
            g.fill(0, 0, w, h, flash << 24 | 0xC8FFD8);
        }
        // the time left, a thin bar at the top
        float frac = Mth.clamp(left / Cyber.ACCEL_TICKS, 0.0F, 1.0F);
        int bw = Math.min(160, w / 3);
        int bx = (w - bw) / 2;
        g.fill(bx - 1, 9, bx + bw + 1, 13, 0x80000000);
        g.fill(bx, 10, bx + Math.round(bw * frac), 12, 0xFF40FF90);
        Component label = Component.translatable("item.otherside.neural_accelerator");
        var font = Minecraft.getInstance().font;
        g.drawString(font, label, (w - font.width(label)) / 2, 15, (int) (230 * k + 20) << 24 | 0x80FFB0, true);
    }

    /**
     * The accelerator's icon in the bottom-right corner (1.44.0): running, it drains green from the top; recharging, it
     * is grey under a shadow that draws back as it fills, with the seconds left; ready, it lights up (with a flash and a
     * small bounce the moment it comes back) and shows its key.
     */
    private static void accelIcon(GuiGraphics g, Minecraft mc, int w, int h, float partial) {
        int size = 24;
        int x = w - size - 6;
        int y = h - size - 6;
        int active = local.active();
        int cooldown = local.cooldown();
        boolean ready = active == 0 && cooldown == 0;
        // the bounce when it comes back: up quickly, past its place and settling (ease out with overshoot)
        float t = (readyFor + partial) / 8.0F;
        float lift = t < 1.0F ? Mth.sin(t * Mth.PI) * 3.0F * (1.0F - t * 0.5F) : 0.0F;
        g.pose().pushPose();
        g.pose().translate(0.0F, -lift, 0.0F);
        g.fill(x, y, x + size, y + size, 0xC0080A0C);
        int edge = active > 0 ? 0xFF40FF90 : ready ? 0xFF3AD8FF : 0xFF3A4A50;
        g.renderOutline(x, y, size, size, edge);
        g.renderItem(new ItemStack(OtherSide.NEURAL_ACCELERATOR.get()), x + 4, y + 4);
        var font = mc.font;
        if (active > 0) {
            // running: what is left of it, a green bar draining down the frame
            float frac = Mth.clamp((active - partial) / Cyber.ACCEL_TICKS, 0.0F, 1.0F);
            int fill = Math.round((size - 2) * (1.0F - frac));
            g.fill(x + 1, y + 1, x + size - 1, y + 1 + fill, 0x80000000);
            g.fill(x + size - 3, y + 1 + fill, x + size - 1, y + size - 1, 0xFF40FF90);
        } else if (cooldown > 0) {
            // recharging: the shadow draws back from the bottom up as it fills
            float frac = Mth.clamp((cooldown - partial) / Cyber.ACCEL_COOLDOWN, 0.0F, 1.0F);
            int cover = Math.round((size - 2) * frac);
            g.fill(x + 1, y + 1, x + size - 1, y + 1 + cover, 0xB0000000);
            String secs = String.valueOf((cooldown + 19) / 20);
            g.drawString(font, secs, x + (size - font.width(secs)) / 2, y + (size - 8) / 2, 0xFFB8D8E0, true);
        } else {
            // ready: its key, and a flash the moment it came back
            String key = keyName();
            g.pose().pushPose();
            g.pose().translate(x + size - 2 - font.width(key) * 0.75F, y + size - 8, 200.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, key, 0, 0, 0xFF3AD8FF, true);
            g.pose().popPose();
            if (readyFor < 10) {
                int a = (int) ((1.0F - (readyFor + partial) / 10.0F) * 160.0F);
                g.fill(x - 2, y - 2, x + size + 2, y + size + 2, Math.max(0, a) << 24 | 0x80FFB0);
            }
        }
        g.pose().popPose();
    }

    /** The race key's name, as bound. */
    private static String keyName() {
        var mapping = com.marco.otherside.client.race.RaceClient.POWER_KEY;
        return mapping == null ? "B" : mapping.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
    }

    /** The Cyber Optics: the creature looked at (up to 32 blocks) with its name and health, in a small yellow frame. */
    private static void optics(GuiGraphics g, Minecraft mc, int w, int h, float partial) {
        Entity camera = mc.getCameraEntity();
        if (camera == null) {
            return;
        }
        Vec3 eye = camera.getEyePosition(partial);
        Vec3 look = camera.getViewVector(partial);
        double reach = 32.0D;
        HitResult block = camera.pick(reach, partial, false);
        double max = block.getType() == HitResult.Type.MISS ? reach : block.getLocation().distanceTo(eye);
        Vec3 end = eye.add(look.scale(max));
        AABB box = camera.getBoundingBox().expandTowards(look.scale(max)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, eye, end, box, e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), max * max);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity living)) {
            return;
        }
        var font = mc.font;
        int x = w / 2 + 14;
        int y = h / 2 - 22;
        Component name = living.getDisplayName();
        String hp = String.format(java.util.Locale.ROOT, "%.1f / %.0f", living.getHealth(), living.getMaxHealth());
        String dist = String.format(java.util.Locale.ROOT, "%.1fm", Math.sqrt(hit.getLocation().distanceToSqr(eye)));
        int bw = Math.max(70, Math.max(font.width(name), font.width(hp) + font.width(dist) + 10) + 10);
        g.fill(x, y, x + bw, y + 30, 0x90080A0C);
        g.fill(x, y, x + 2, y + 30, 0xFFFFE83A);
        g.fill(x, y, x + 8, y + 1, 0xFFFFE83A);
        g.fill(x, y + 29, x + 8, y + 30, 0xFFFFE83A);
        g.fill(x + bw - 6, y, x + bw, y + 1, 0xFF3AD8FF);
        g.fill(x + bw - 1, y, x + bw, y + 6, 0xFF3AD8FF);
        g.drawString(font, name, x + 5, y + 3, 0xFFFFF4C8, false);
        float frac = Mth.clamp(living.getHealth() / Math.max(1.0F, living.getMaxHealth()), 0.0F, 1.0F);
        g.fill(x + 5, y + 14, x + bw - 5, y + 17, 0xFF3A1010);
        g.fill(x + 5, y + 14, x + 5 + Math.round((bw - 10) * frac), y + 17, frac > 0.5F ? 0xFF40FF90 : frac > 0.25F ? 0xFFFFE83A : 0xFFFF4040);
        g.pose().pushPose();
        g.pose().translate(x + 5, y + 20, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, hp, 0, 0, 0xFFCFE8FF, false);
        g.drawString(font, dist, (int) ((bw - 10) / 0.75F) - font.width(dist), 0, 0xFF8FB8C8, false);
        g.pose().popPose();
    }
}
