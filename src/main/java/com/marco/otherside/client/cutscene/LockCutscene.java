package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.VoidArena;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * The Void Seal's lock opening (1.47.0): the camera leaves the player's eyes for a close shot of the lock, the Void Key floats
 * in and slides into the keyhole, pulls back a hair and turns a quarter round with a click, then glows brighter and brighter
 * until it flashes and is gone, and the seal crumbles.
 *
 * <p>Key poses: out (t 0) → in the hole (0.3, eased out with a small overshoot) → counter-turn (0.38) → turned (0.5, with
 * overshoot and settle) → glowing (0.5–0.85, growing and pulsing) → gone in a flash (0.9).</p>
 */
public final class LockCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "void_lock_cutscene");

    @Nullable
    private static BlockPos lock;
    private static int duration;
    private static int age;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private LockCutscene() {
    }

    public static void start(VoidArena.LockScene scene) {
        Minecraft.getInstance().execute(() -> {
            lock = scene.pos();
            duration = Math.max(20, scene.ticks());
            age = 0;
        });
    }

    public static boolean isActive() {
        return lock != null;
    }

    private static float progress(float partial) {
        return Mth.clamp((age + partial) / duration, 0.0F, 1.0F);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (lock == null) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            lock = null;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        age++;
        float t = progress(0.0F);
        Vec3 hole = keyhole();
        if (t > 0.5F && t < 0.9F) {
            for (int n = 0; n < 1 + (int) (t * 6.0F); n++) {
                mc.level.addParticle(ParticleTypes.END_ROD, hole.x + (mc.level.random.nextDouble() - 0.5D) * 0.6D,
                        hole.y + (mc.level.random.nextDouble() - 0.5D) * 0.6D, hole.z + 0.05D,
                        (mc.level.random.nextDouble() - 0.5D) * 0.06D, (mc.level.random.nextDouble() - 0.5D) * 0.06D, 0.04D);
            }
        }
        if (age >= duration + 8) {
            lock = null;
        }
    }

    /** The front of the lock (the face toward the great hall). */
    private static Vec3 keyhole() {
        return new Vec3(lock.getX() + 0.5D, lock.getY() + 0.5D, lock.getZ() + 1.02D);
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (lock == null || mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float t = progress(partial);
        Vec3 hole = keyhole();
        // a slow push in, from a little to the side and above to straight on
        float k = BossCutscene.ease(t);
        Vec3 shot = hole.add(Mth.lerp(k, 1.1D, 0.35D), Mth.lerp(k, 0.55D, 0.15D), Mth.lerp(k, 2.6D, 1.5D));
        Vec3 look = hole.subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float blend = blend(t);
        // a jolt when the key clicks round, and when it flashes
        float now = age + partial;
        float shake = shakeAt(now, duration * 0.5F, 6.0F, 0.9F) + shakeAt(now, duration * 0.9F, 8.0F, 1.4F);
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend + Mth.sin(now * 3.1F) * shake * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch) + Mth.cos(now * 3.7F) * shake * blend);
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

    private static float blend(float t) {
        if (t < 0.12F) {
            return BossCutscene.ease(t / 0.12F);
        }
        if (t > 0.92F) {
            return 1.0F - BossCutscene.ease((t - 0.92F) / 0.08F);
        }
        return 1.0F;
    }

    private static float shakeAt(float now, float at, float length, float strength) {
        float d = now - at;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length);
    }

    // ---------------------------------------------------------------------
    // The key
    // ---------------------------------------------------------------------

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (lock == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = progress(partial);
        if (t >= 0.9F) {
            return; // gone in the flash
        }
        Vec3 cam = event.getCamera().getPosition();
        Vec3 hole = keyhole();
        // in: from 0.9 blocks out, eased out, a little past the hole and back
        float in = t < 0.3F ? 1.0F - overshoot(t / 0.3F) : 0.0F;
        // turn: a small counter-turn, then a quarter turn that overshoots and settles
        float turn;
        if (t < 0.32F) {
            turn = 0.0F;
        } else if (t < 0.38F) {
            turn = -12.0F * BossCutscene.ease((t - 0.32F) / 0.06F);
        } else if (t < 0.5F) {
            turn = Mth.lerp(overshoot((t - 0.38F) / 0.12F), -12.0F, 90.0F);
        } else {
            turn = 90.0F;
        }
        // glow: the key swells a little and pulses, faster toward the end
        float glow = t < 0.5F ? 0.0F : (t - 0.5F) / 0.4F;
        float pulse = 1.0F + glow * (0.08F + 0.06F * Mth.sin((age + partial) * (0.6F + glow * 1.6F)));
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hole.x - cam.x, hole.y - cam.y, hole.z - cam.z + in * 0.9D - 0.12D);
        // pointing into the lock (the key's blade along -z), turning about that axis
        pose.mulPose(Axis.ZP.rotationDegrees(turn - 45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.scale(0.55F * pulse, 0.55F * pulse, 0.55F * pulse);
        int light = glow > 0.0F ? 0xF000F0 : net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, lock.south());
        var buffers = mc.renderBuffers().bufferSource();
        mc.getItemRenderer().renderStatic(new ItemStack(OtherSide.VOID_KEY.get()), ItemDisplayContext.FIXED, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        buffers.endBatch();
        pose.popPose();
    }

    /** Ease out with a small overshoot past 1 and back. */
    private static float overshoot(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        float c = 1.6F;
        float y = x - 1.0F;
        return 1.0F + (c + 1.0F) * y * y * y + c * y * y;
    }

    // ---------------------------------------------------------------------
    // The light filling the screen at the end
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        if (lock == null) {
            return;
        }
        float t = progress(delta.getGameTimeDeltaPartialTick(false));
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        // letterbox bars
        float bars = blend(t);
        int bar = (int) (h * 0.1F * bars);
        graphics.fill(0, 0, w, bar, 0xFF000000);
        graphics.fill(0, h - bar, w, h, 0xFF000000);
        // the glow builds as a violet-white haze, then a white flash fading out
        float haze = t < 0.55F ? 0.0F : Math.min(1.0F, (t - 0.55F) / 0.35F) * 0.35F;
        float flash = t < 0.88F ? 0.0F : t < 0.92F ? (t - 0.88F) / 0.04F : Math.max(0.0F, 1.0F - (t - 0.92F) / 0.1F);
        float a = Math.max(haze, flash);
        if (a > 0.0F) {
            int alpha = (int) (a * 255.0F) << 24;
            graphics.fill(0, 0, w, h, alpha | (flash > haze ? 0xFFFFFF : 0xE6D8FF));
        }
    }

    // ---------------------------------------------------------------------
    // Locked controls and hidden HUD
    // ---------------------------------------------------------------------

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (lock != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (lock != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (lock != null) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (lock != null) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (lock != null && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
