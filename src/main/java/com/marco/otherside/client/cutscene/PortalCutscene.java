package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.GuardianTemple;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * 1.65.0: the Guardian's portal opening, watched. The idea in one line: <i>the gate wakes</i>. The camera leaves the
 * player's eyes for a low shot in front of the gate (on the player's side), a little off to one side, and pushes in slowly
 * while the frame gathers soul light; the portal then spreads from its middle to its edges, sparks running round its rim;
 * when the last block is in, a jolt and a cyan-white flash, and the camera eases back to the player.
 *
 * <p>Timing follows the server ({@link GuardianTemple#CHARGE_TICKS}, {@link GuardianTemple#FILLED_TICK},
 * {@link GuardianTemple#OPEN_TICKS}). Every move is eased in and out; only the flash's jolt is sudden (the impact).</p>
 */
public final class PortalCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "portal_open_cutscene");

    @Nullable
    private static GuardianTemple.PortalScene scene;
    /** The side of the gate the camera stands (+1 or -1 along its normal), chosen once: the player's side. */
    private static double facing = 1.0D;
    private static int age;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private PortalCutscene() {
    }

    public static void start(GuardianTemple.PortalScene s) {
        Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            scene = s;
            age = 0;
            facing = 1.0D;
            if (mc.player != null) {
                double side = s.alongX() ? mc.player.getZ() - s.z() : mc.player.getX() - s.x();
                facing = side >= 0.0D ? 1.0D : -1.0D;
            }
        });
    }

    public static boolean isActive() {
        return scene != null;
    }

    private static float progress(float partial) {
        return scene == null ? 0.0F : Mth.clamp((age + partial) / scene.ticks(), 0.0F, 1.0F);
    }

    private static float tick(float fraction) {
        return fraction * GuardianTemple.OPEN_TICKS;
    }

    private static Vec3 centre() {
        return new Vec3(scene.x(), scene.y(), scene.z());
    }

    /** Out of the gate's face, toward the camera's side. */
    private static Vec3 normal() {
        return scene.alongX() ? new Vec3(0.0D, 0.0D, facing) : new Vec3(facing, 0.0D, 0.0D);
    }

    /** Along the gate's face. */
    private static Vec3 across() {
        return scene.alongX() ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 0.0D, 1.0D);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (scene == null) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            scene = null;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        age++;
        float t = tick(progress(0.0F));
        Vec3 c = centre();
        Vec3 n = normal();
        Vec3 a = across();
        var random = mc.level.random;
        if (t >= GuardianTemple.CHARGE_TICKS && t < GuardianTemple.FILLED_TICK + 2) {
            // sparks running round the rim of the spreading portal
            float k = Mth.clamp((t - GuardianTemple.CHARGE_TICKS) / (GuardianTemple.FILLED_TICK - GuardianTemple.CHARGE_TICKS), 0.0F, 1.0F);
            float eased = k * k * (3.0F - 2.0F * k);
            double rim = 0.6D + eased * 3.8D;
            for (int i = 0; i < 6; i++) {
                double ang = random.nextDouble() * Math.PI * 2.0D;
                double sx = Math.cos(ang) * Math.min(rim, 2.5D);
                double sy = Math.sin(ang) * rim;
                Vec3 p = c.add(a.scale(sx)).add(0.0D, sy, 0.0D).add(n.scale(0.4D));
                mc.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, n.x * 0.02D, 0.01D, n.z * 0.02D);
            }
        }
        if (t < GuardianTemple.CHARGE_TICKS) {
            // a faint glow gathering in the middle
            mc.level.addParticle(ParticleTypes.SOUL, c.x + (random.nextDouble() - 0.5D) * 0.6D, c.y + (random.nextDouble() - 0.5D) * 0.6D,
                    c.z + (random.nextDouble() - 0.5D) * 0.6D, 0.0D, 0.02D, 0.0D);
        }
        if (age >= scene.ticks() + 6) {
            scene = null;
        }
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    /** Where the camera stands at fraction {@code f}: from 16 blocks out, low and a little to the side, to 11 blocks, rising. */
    private static Vec3 shot(float f) {
        float k = BossCutscene.ease(Mth.clamp(f / 0.8F, 0.0F, 1.0F));
        double out = Mth.lerp(k, 16.0D, 11.0D);
        double side = Mth.lerp(k, 3.5D, 1.2D);
        double up = Mth.lerp(k, -1.2D, 0.3D);
        return centre().add(normal().scale(out)).add(across().scale(side)).add(0.0D, up, 0.0D);
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (scene == null || mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float f = progress(partial);
        Vec3 shot = shot(f);
        // look at the middle of the gate, the aim lifting a little as the portal grows
        Vec3 target = centre().add(0.0D, Mth.lerp(BossCutscene.ease(f), -0.3D, 0.4D), 0.0D);
        Vec3 look = target.subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float blend = blend(f);
        float now = age + partial;
        // a faint tremble while the light gathers, the jolt of the flash when the last block is in
        float filled = GuardianTemple.FILLED_TICK * scene.ticks() / (float) GuardianTemple.OPEN_TICKS;
        float gather = now < filled ? 0.12F * Mth.clamp(now / filled, 0.0F, 1.0F) : 0.0F;
        float shake = gather + shakeAt(now, filled, 10.0F, 1.6F);
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend + Mth.sin(now * 2.9F) * shake * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch) + Mth.cos(now * 3.3F) * shake * blend);
        event.setRoll(Mth.sin(now * 1.7F) * shake * 0.5F * blend);
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            camera.setPosition(camera.getPosition().lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true;
            }
            // the lens narrows a touch as it pushes in
            event.setFOV(event.getFOV() * Mth.lerp(pendingBlend, 1.0D, 0.92D));
            pendingShot = null;
        }
    }

    /** Into the shot over the first 15%, out of it over the last 12%. */
    private static float blend(float f) {
        if (f < 0.15F) {
            return BossCutscene.ease(f / 0.15F);
        }
        if (f > 0.88F) {
            return 1.0F - BossCutscene.ease((f - 0.88F) / 0.12F);
        }
        return 1.0F;
    }

    private static float shakeAt(float now, float at, float length, float strength) {
        float d = now - at;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length) * (1.0F - d / length);
    }

    // ---------------------------------------------------------------------
    // Letterbox, the haze and the flash
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        if (scene == null) {
            return;
        }
        float f = progress(delta.getGameTimeDeltaPartialTick(false));
        float t = tick(f);
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int bar = (int) (h * 0.11F * blend(f));
        graphics.fill(0, 0, w, bar, 0xFF000000);
        graphics.fill(0, h - bar, w, h, 0xFF000000);
        // a cyan haze building with the portal, then a flash fading out
        float haze = t < GuardianTemple.CHARGE_TICKS ? 0.0F
                : Mth.clamp((t - GuardianTemple.CHARGE_TICKS) / (GuardianTemple.FILLED_TICK - GuardianTemple.CHARGE_TICKS), 0.0F, 1.0F) * 0.18F;
        float since = t - GuardianTemple.FILLED_TICK;
        float flash = since < 0.0F ? 0.0F : Math.max(0.0F, 1.0F - since / 12.0F) * 0.85F;
        float a = Math.max(haze, flash);
        if (a > 0.0F) {
            int alpha = (int) (a * 255.0F) << 24;
            graphics.fill(0, 0, w, h, alpha | (flash > haze ? 0xE8FFFF : 0x7FE8FF));
        }
    }

    // ---------------------------------------------------------------------
    // Locked controls and hidden HUD
    // ---------------------------------------------------------------------

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (scene != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (scene != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (scene != null) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (scene != null) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (scene != null && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
