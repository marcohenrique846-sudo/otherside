package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.LittleAngelEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * 1.76.0: the cutscene of the Little Angel's fall: as one near is defeated the camera leaves the player and follows it through
 * its end ({@link AngelDeathPath}), between letterbox bars; the screen whitens as the light bursts it, its name and "fallen"
 * come in over the feathers, and the view returns just before everyone is brought down. Movement and looking are locked
 * while it plays; sneak skips it.
 */
public final class AngelDeathCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "angel_death_cutscene");
    private static final ResourceLocation TITLE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/angel_bar/title.png");
    private static final double RANGE = 72.0D;
    private static final int SKIP_AFTER = 20;
    /** The ticks it takes to leave the player's eyes, and to come back at the end. */
    private static final float BLEND_IN = 14.0F;
    private static final float BLEND_OUT = 14.0F;

    private static int angelId = -1;
    private static int age;
    private static int skipFade = -1;
    private static final Set<Integer> SEEN = new HashSet<>();
    /** Where it was last, should it be gone before the end. */
    private static Vec3 last = Vec3.ZERO;
    private static float facing;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private AngelDeathCutscene() {
    }

    public static boolean isActive() {
        return angelId >= 0;
    }

    public static int age() {
        return age;
    }

    private static void stop() {
        angelId = -1;
        age = 0;
        skipFade = -1;
        pendingShot = null;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stop();
            SEEN.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (angelId >= 0) {
            age++;
            if (mc.level.getEntity(angelId) instanceof LittleAngelEntity angel) {
                last = angel.position();
            }
            if (skipFade >= 0) {
                skipFade--;
            } else if (age > SKIP_AFTER && mc.options.keyShift.isDown()) {
                skipFade = 8;
            }
            if (age >= LittleAngelEntity.DEATH_DURATION || skipFade == 0) {
                stop();
            }
            return;
        }
        if (mc.player.isSpectator()) {
            return;
        }
        for (LittleAngelEntity angel : mc.level.getEntitiesOfClass(LittleAngelEntity.class, mc.player.getBoundingBox().inflate(RANGE))) {
            // (just defeated: one found half way through its fall is not watched)
            if (angel.deathTime > 0 && angel.deathTime < LittleAngelEntity.DEATH_FALL && SEEN.add(angel.getId())) {
                angelId = angel.getId();
                age = angel.deathTime;
                skipFade = -1;
                last = angel.position();
                // (before its face: the shots are measured from the way it is turned, which it keeps as it falls)
                facing = angel.yBodyRot;
                break;
            }
        }
    }

    private static float blend(float t) {
        float in = BossCutscene.ease(t / BLEND_IN);
        float out = BossCutscene.ease((LittleAngelEntity.DEATH_DURATION - t) / BLEND_OUT);
        float skip = skipFade < 0 ? 1.0F : Mth.clamp(skipFade / 8.0F, 0.0F, 1.0F);
        return Math.min(in, out) * skip;
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (angelId < 0 || mc.level == null || mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float t = age + partial;
        Vec3 at = mc.level.getEntity(angelId) instanceof LittleAngelEntity angel ? angel.getPosition(partial) : last;
        AngelDeathPath.Shot s = AngelDeathPath.at(t);
        Vec3 focus = at.add(0.0D, 2.9D, 0.0D);
        Vec3 shot = focus.add(Vec3.directionFromRotation(0.0F, facing + s.angle()).scale(s.distance())).add(0.0D, s.height(), 0.0D);
        var hit = mc.level.clip(new ClipContext(focus, shot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 back = focus.subtract(hit.getLocation());
            shot = hit.getLocation().add(back.normalize().scale(Math.min(0.4D, back.length())));
        }
        Vec3 look = focus.add(0.0D, s.lookUp(), 0.0D).subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float k = blend(t);
        // the ground shaking: the light tearing it, its knees striking, the burst
        float shake = shakeAt(t, 5.0F, 9.0F, 0.9F) + shakeAt(t, 22.0F, 9.0F, 1.1F)
                + shakeAt(t, LittleAngelEntity.DEATH_IMPACT, 12.0F, 1.8F) + shakeAt(t, LittleAngelEntity.DEATH_BURST, 20.0F, 2.6F)
                + 0.35F * Mth.clamp((t - LittleAngelEntity.DEATH_RISE) / 38.0F, 0.0F, 1.0F) * (t < LittleAngelEntity.DEATH_BURST ? 1.0F : 0.0F);
        pendingShot = shot;
        pendingBlend = k;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * k + Mth.sin(t * 2.9F) * shake * k);
        event.setPitch(Mth.lerp(k, event.getPitch(), pitch) + Mth.cos(t * 3.7F) * shake * k);
        event.setRoll(event.getRoll() + s.roll() * k);
    }

    private static float shakeAt(float now, float at, float length, float strength) {
        float d = now - at;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length);
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            camera.setPosition(camera.getPosition().lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true;
            }
            pendingShot = null;
        }
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        if (angelId < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = age + delta.getGameTimeDeltaPartialTick(true);
        float k = blend(t);
        int w = g.guiWidth();
        int h = g.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // white at the first blow and as the light bursts it
        float flash = Math.max(t < 8.0F ? 0.75F * (1.0F - t / 8.0F) : 0.0F,
                t < LittleAngelEntity.DEATH_BURST - 6 ? 0.0F : t < LittleAngelEntity.DEATH_BURST
                        ? (t - (LittleAngelEntity.DEATH_BURST - 6)) / 6.0F : 1.0F - (t - LittleAngelEntity.DEATH_BURST) / 18.0F);
        if (flash > 0.01F) {
            g.fill(0, 0, w, h, (int) (255.0F * Mth.clamp(flash, 0.0F, 1.0F) * k) << 24 | 0xFFF6DC);
        }
        int bar = Math.round(h * 0.12F * k);
        if (bar > 0) {
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
        }
        // its name over the falling feathers
        float title = Mth.clamp((t - (LittleAngelEntity.DEATH_BURST + 10)) / 10.0F, 0.0F, 1.0F) * k;
        if (title > 0.03F) {
            float in = BossCutscene.ease(title);
            int tw = Math.round(Math.min(w * 0.6F, 320.0F) * (1.18F - 0.18F * in));
            int th = Math.round(tw * 84 / 640.0F);
            int y = Math.round(h * 0.66F);
            g.fillGradient(0, y - 18, w, y + th / 2, 0, (int) (110 * title) << 24);
            g.fillGradient(0, y + th / 2, w, y + th + 26, (int) (110 * title) << 24, 0);
            g.setColor(1.0F, 1.0F, 1.0F, title);
            RenderSystem.enableBlend();
            g.blit(TITLE, (w - tw) / 2, y - th / 2, tw, th, 0.0F, 0.0F, 640, 84, 640, 84);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableBlend();
            int alpha = (int) (255.0F * title);
            int half = Math.round(Math.min(w * 0.26F, 120.0F) * in);
            g.fill(w / 2 - half, y + th / 2 + 3, w / 2 + half, y + th / 2 + 4, alpha << 24 | 0xE8B83A);
            if (alpha > 8) {
                g.drawCenteredString(mc.font, Component.translatable("cutscene.otherside.little_angel.fallen"), w / 2, y + th / 2 + 9,
                        alpha << 24 | 0xFFF0C8);
            }
        }
        if (age > SKIP_AFTER && bar > 12 && t < LittleAngelEntity.DEATH_BURST) {
            Component hint = Component.translatable("cutscene.otherside.skip", mc.options.keyShift.getTranslatedKeyMessage());
            g.drawString(mc.font, hint, w - mc.font.width(hint) - 8, h - bar / 2 - 4, 0x96AAAAAA);
        }
        RenderSystem.disableBlend();
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (angelId >= 0) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (angelId >= 0) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (angelId >= 0) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (angelId >= 0) {
            event.setCanceled(true);
        }
    }

    /** The player's own body is not drawn when the camera passes right by it. */
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (angelId >= 0 && event.getEntity() == mc.player
                && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(mc.player.getEyePosition()) < 7.0D * 7.0D) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (angelId >= 0 && !LAYER.equals(event.getName()) && !com.marco.otherside.client.AngelEffects.LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
