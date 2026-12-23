package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.renderer.MitOlderRenderer;
import com.marco.otherside.entity.MitOlderEntity;
import com.marco.otherside.world.AtlasRite;
import com.marco.otherside.world.OlderMitQuest;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/**
 * 1.91.0: the older Mit improving one's atlas, watched. She does the acting ({@code MitOlderRenderer}, {@link AtlasRite}); this
 * is the camera, the sounds and the light on the screen, for the one whose atlas it is:
 * both of them as the book leaves the player's hand; close on her hands as she looks it over; a slow climb round her as it
 * opens in the air and the great key comes over; down on the page and the key's bit as it turns; out through the flash; and
 * the Radiant Atlas offered back, before the camera returns to one's eyes. Space skips it.
 */
public final class AtlasRiteCutscene {
    private static final double GROWN = MitOlderEntity.GROWN;

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "atlas_rite_cutscene");

    /**
     * The camera's keys: the second, where it is and what it looks at (blocks to her right, up from her feet, before her), and
     * whether it is a cut (nothing eased from the key before).
     */
    private record Key(float t, double r, double u, double f, double lr, double lu, double lf, float fov, boolean cut) {
    }

    private static final Key[] KEYS = { // (as she was modelled: at() makes them as much bigger as she is)
            // both of them, from the side; the book crosses the picture
            new Key(0.0F, 2.9D, 1.75D, 2.7D, -0.1D, 1.25D, 1.2D, 58.0F, false),
            new Key(1.95F, 2.4D, 1.6D, 1.9D, 0.0D, 1.35D, 0.5D, 52.0F, false),
            // close: her face over the book
            new Key(1.96F, -0.85D, 1.85D, 1.55D, 0.02D, 1.50D, 0.28D, 46.0F, true),
            new Key(3.75F, -0.45D, 1.80D, 1.35D, 0.0D, 1.52D, 0.32D, 42.0F, false),
            // up and round as it opens and the key comes over
            new Key(4.6F, 0.9D, 1.75D, 2.3D, 0.0D, 1.62D, 0.4D, 54.0F, false),
            new Key(6.6F, 2.1D, 2.65D, 2.2D, 0.0D, 1.95D, 0.5D, 62.0F, false),
            // down on the page
            new Key(6.72F, 0.95D, 2.05D, 1.25D, 0.0D, 1.55D, 0.55D, 44.0F, true),
            new Key(7.75F, 0.72D, 1.92D, 1.10D, 0.0D, 1.53D, 0.55D, 36.0F, false),
            // out through the flash
            new Key(7.95F, 0.6D, 1.7D, 2.4D, 0.0D, 1.55D, 0.4D, 56.0F, true),
            new Key(9.3F, -0.5D, 1.75D, 3.3D, 0.0D, 1.40D, 0.3D, 60.0F, false),
            // the Radiant Atlas in her hands, offered
            new Key(10.4F, -0.75D, 1.72D, 1.75D, 0.0D, 1.42D, 0.35D, 48.0F, false),
            new Key(11.5F, -1.45D, 1.70D, 1.45D, 0.0D, 1.45D, 0.45D, 54.0F, false),
            // aside, so the book flies past on its way home
            new Key(12.4F, -1.35D, 1.68D, 1.95D, 0.0D, 1.45D, 0.55D, 62.0F, false),
            new Key(13.0F, 0.0D, 1.62D / GROWN, 2.8D / GROWN, 0.0D, 1.5D, 0.0D, 66.0F, false),
    };

    @Nullable
    private static MitOlderEntity mit;
    private static int age;
    private static boolean skipped;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private AtlasRiteCutscene() {
    }

    public static boolean isActive() {
        return mit != null;
    }

    /** Seconds into it. */
    public static float seconds(float partial) {
        return (age + partial) / 20.0F;
    }

    // ---------------------------------------------------------------------
    // Her side of it, each tick: sounds for whoever is near
    // ---------------------------------------------------------------------

    /** Called by the entity each tick of the rite, on the client. */
    public static void onRiteTick(MitOlderEntity her) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && her.riteFor() == mc.player.getId() && mit != her && her.riteTicks() < 20) {
            mit = her;
            skipped = false;
            if (mc.screen instanceof com.marco.otherside.client.MitDialogueScreen) {
                mc.setScreen(null);
            }
        }
        int tick = her.riteTicks();
        if (mit == her) {
            age = tick;
        }
        switch (tick) {
            case 2 -> play(her, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F, 0.8F);
            case 20 -> play(her, SoundEvents.BOOK_PAGE_TURN, 1.0F, 0.7F);
            case 36 -> play(her, SoundEvents.BOOK_PUT, 0.8F, 1.0F);
            case 70 -> play(her, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.7F);
            case 78 -> play(her, SoundEvents.BOOK_PAGE_TURN, 1.2F, 0.6F);
            case 92 -> play(her, SoundEvents.BEACON_AMBIENT, 1.2F, 1.2F);
            case 96 -> play(her, SoundEvents.TRIDENT_RETURN, 0.8F, 0.6F);
            case 110, 124 -> play(her, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.1F, tick == 110 ? 0.9F : 1.1F);
            case 136 -> play(her, SoundEvents.TRIDENT_THROW.value(), 0.6F, 0.7F);
            case 142 -> play(her, SoundEvents.VAULT_INSERT_ITEM, 1.2F, 0.8F);
            case 149 -> play(her, SoundEvents.VAULT_OPEN_SHUTTER, 1.4F, 1.1F);
            case 156 -> {
                play(her, SoundEvents.TOTEM_USE, 0.45F, 1.5F);
                play(her, SoundEvents.BEACON_ACTIVATE, 1.2F, 1.5F);
                play(her, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 0.7F);
            }
            case 160, 166, 172 -> play(her, SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F + (tick - 160) * 0.03F);
            case 170 -> play(her, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.3F);
            case 187 -> play(her, SoundEvents.BOOK_PUT, 1.1F, 0.9F);
            case 204 -> play(her, SoundEvents.TRIDENT_RETURN, 0.5F, 0.9F);
            case 232 -> play(her, SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 1.3F);
            case 247 -> play(her, SoundEvents.ITEM_PICKUP, 0.8F, 0.9F);
            default -> {
            }
        }
    }

    private static void play(MitOlderEntity her, SoundEvent sound, float volume, float pitch) {
        her.level().playLocalSound(her.getX(), her.getY() + 1.4D, her.getZ(), sound, SoundSource.NEUTRAL, volume, pitch, false);
    }

    /** A place {@code r} blocks to her right, {@code u} up and {@code f} before her. */
    private static Vec3 place(MitOlderEntity her, double r, double u, double f) {
        Vec3 before = Vec3.directionFromRotation(0.0F, MitOlderEntity.YAW);
        Vec3 right = new Vec3(-before.z, 0.0D, before.x);
        return her.position().add(before.scale(f * GROWN)).add(right.scale(r * GROWN)).add(0.0D, u * GROWN, 0.0D);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        if (mit == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mit.isRemoved() || !mit.inRite() || mit.level() != mc.level) {
            mit = null;
            return;
        }
        // held still, looking at her (so one's own eyes are where the camera comes back to)
        mc.player.setYRot(MitOlderEntity.YAW + 180.0F);
        mc.player.setXRot(0.0F);
        mc.player.setYHeadRot(MitOlderEntity.YAW + 180.0F);
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    private static float fov = 60.0F;

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (mit == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float t = seconds(partial);
        int i = 0;
        while (i < KEYS.length - 2 && t >= KEYS[i + 1].t()) {
            i++;
        }
        Key a = KEYS[i];
        Key b = KEYS[i + 1];
        float k = b.cut() ? 0.0F : AtlasRite.smooth((t - a.t()) / (b.t() - a.t()));
        Vec3 shot = place(mit, Mth.lerp(k, a.r(), b.r()), Mth.lerp(k, a.u(), b.u()), Mth.lerp(k, a.f(), b.f()));
        Vec3 look = place(mit, Mth.lerp(k, a.lr(), b.lr()), Mth.lerp(k, a.lu(), b.lu()), Mth.lerp(k, a.lf(), b.lf())).subtract(shot);
        fov = Mth.lerp(k, a.fov(), b.fov());
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        float blend = blend(t);
        // a breath of the hand that holds it; a jolt as the key strikes home, as it turns and at the flash
        float shake = jolt(t, 7.12F, 0.3F, 0.6F) + jolt(t, 7.45F, 0.3F, 0.5F) + jolt(t, AtlasRite.FLASH, 0.7F, 1.8F);
        yaw += Mth.sin(t * 0.9F) * 0.35F + Mth.sin(t * 62.0F) * shake;
        pitch += Mth.cos(t * 0.7F) * 0.25F + Mth.cos(t * 74.0F) * shake;
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch));
    }

    private static float jolt(float t, float at, float length, float strength) {
        float d = t - at;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length) * (1.0F - d / length);
    }

    private static float blend(float t) {
        return AtlasRite.smooth(t / 0.7F) * (1.0F - AtlasRite.smooth((t - 12.3F) / 0.65F));
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            camera.setPosition(camera.getPosition().lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true;
            }
            event.setFOV(Mth.lerp(pendingBlend, event.getFOV(), fov));
            pendingShot = null;
        }
    }

    /** One's own body stands between her and the camera once the book has left one's hand. */
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (mit != null && event.getEntity() == Minecraft.getInstance().player && seconds(0.0F) > AtlasRite.TAKE + 0.95F) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------------
    // The screen
    // ---------------------------------------------------------------------

    public static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta) {
        if (mit == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = seconds(delta.getGameTimeDeltaPartialTick(false));
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int bar = (int) (h * 0.11F * blend(t));
        graphics.fill(0, 0, w, bar, 0xFF000000);
        graphics.fill(0, h - bar, w, h, 0xFF000000);
        // gathering light, the flash, and its slow going
        float haze = AtlasRite.smooth((t - 7.0F) / 0.8F) * 0.22F;
        float flash = t < AtlasRite.FLASH - 0.12F ? 0.0F : t < AtlasRite.FLASH ? (t - AtlasRite.FLASH + 0.12F) / 0.12F : (float) Math.pow(Mth.clamp(1.0F - (t - AtlasRite.FLASH) / 1.0F, 0.0F, 1.0F), 1.6D);
        float a = t < AtlasRite.FLASH ? Math.max(haze, flash) : flash;
        if (a > 0.004F) {
            graphics.fill(0, 0, w, h, (int) (a * 255.0F) << 24 | (flash > 0.4F ? 0xFFFFFF : 0xD8F0FF));
        }
        // its new name, letters closing in as it comes
        float name = AtlasRite.window(t, 8.9F, 9.5F, 11.0F, 11.6F);
        int alpha = (int) (name * 255.0F);
        if (alpha > 8) {
            Component title = Component.translatable("cutscene.otherside.atlas_rite.name");
            String text = title.getString();
            float gap = 2.0F + 5.0F * (1.0F - AtlasRite.smooth((t - 8.9F) / 1.2F));
            float wide = 0.0F;
            for (int i = 0; i < text.length(); i++) {
                wide += mc.font.width(String.valueOf(text.charAt(i))) + gap;
            }
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2.0F, h - bar - 44.0F, 0.0F);
            graphics.pose().scale(1.6F, 1.6F, 1.0F);
            float x = -(wide - gap) / 2.0F;
            for (int i = 0; i < text.length(); i++) {
                String c = String.valueOf(text.charAt(i));
                graphics.drawString(mc.font, c, x, 0.0F, alpha << 24 | 0xFFE9B8, true);
                x += mc.font.width(c) + gap;
            }
            graphics.pose().popPose();
            graphics.drawCenteredString(mc.font, Component.translatable("cutscene.otherside.atlas_rite.under"), w / 2, h - bar - 24, alpha << 24 | 0xC8F2FF);
        }
        if (t > 1.0F && t < 12.0F && !skipped) {
            Component hint = Component.translatable("cutscene.otherside.atlas_rite.skip");
            graphics.drawString(mc.font, hint, w - mc.font.width(hint) - 8, h - Math.max(12, bar / 2 + 4), 0x80FFFFFF, false);
        }
    }

    // ---------------------------------------------------------------------
    // Locked controls and hidden HUD
    // ---------------------------------------------------------------------

    public static void onKey(InputEvent.Key event) {
        if (mit != null && !skipped && event.getAction() == GLFW.GLFW_PRESS && event.getKey() == GLFW.GLFW_KEY_SPACE && age > 20
                && Minecraft.getInstance().screen == null) {
            skipped = true;
            PacketDistributor.sendToServer(new OlderMitQuest.Ready(mit.getId(), true));
        }
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (mit != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (mit != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (mit != null) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (mit != null) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (mit != null && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
