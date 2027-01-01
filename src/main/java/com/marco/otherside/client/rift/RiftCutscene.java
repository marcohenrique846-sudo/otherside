package com.marco.otherside.client.rift;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.rift.Rift;
import com.marco.otherside.rift.RiftShape;
import com.marco.otherside.rift.RiftTravel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * 1.104.0: the two falls of the Crimson Rift, as they are seen ({@link RiftTravel} is what happens).
 *
 * <p><b>In</b> ({@link RiftTravel#FALL_TICKS}): the eye leaves the one who falls and stands over the rim behind them (0-9); their body
 * gives to the air, turns over and sinks slowly, then faster, towards the light, and the eye dives after it (9-30); they go under in a
 * flash of rose (34) and fall on through the tunnel of light ({@link RiftTunnel}), until its end has grown over everything (92).
 * {@link RiftScreen} keeps that white while the world changes.</p>
 *
 * <p><b>Out</b> ({@link RiftTravel#ARRIVE_TICKS}): out of the white, the hole in the bright sky, from below and aside, and a small body
 * dropping out of it ({@link #CUT_CLOSE}); close over their back, the red woods and the water coming nearer ({@link #CUT_GROUND}); from
 * the ground, they come down fast, are caught by a cushion of light, sink the last of it, and give at the knees as their feet touch
 * ({@link #TOUCH}); the eye goes home into theirs. The hole closes some seconds later.</p>
 *
 * <p>The player themselves stands still all the while, in the light or on the landing; the body seen falling is drawn by the scene. Others
 * near see the same body fall, without the camera.</p>
 */
public final class RiftCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "rift_cutscene");

    /** Going under the light; leaving the white behind it. */
    private static final float UNDER = 34.0F;
    private static final float CUT_CLOSE = 50.0F;
    private static final float CUT_GROUND = 96.0F;
    private static final float CUSHION = 107.0F;
    private static final float TOUCH = 117.0F;
    private static final float HOME = 123.0F;
    /** When the hole in the sky closes, and is gone. */
    private static final float CLOSING = 170.0F;
    private static final float CLOSED = 196.0F;
    private static final float SKY_RADIUS = 13.0F;
    /** How long sneak is held to skip, and how soon it may be. */
    private static final int HOLD = 8;
    private static final int SKIP_AFTER = 12;
    private static final int WHITEN = 7;

    private static final class Scene {
        final int id;
        final boolean out;
        final boolean toEden;
        final boolean mine;
        final ClientLevel level;
        /** The middle of the light's surface; where the body was; where it comes down. */
        final Vec3 pool;
        final Vec3 from;
        final Vec3 landing;
        final float yaw;
        float facing;
        int age;
        int skipped = -1;
        int held;
        boolean told;
        boolean done;

        Scene(int id, boolean out, boolean toEden, boolean mine, ClientLevel level, Vec3 pool, Vec3 from, Vec3 landing, float yaw) {
            this.id = id;
            this.out = out;
            this.toEden = toEden;
            this.mine = mine;
            this.level = level;
            this.pool = pool;
            this.from = from;
            this.landing = landing;
            this.yaw = yaw;
        }
    }

    /** Where the body is and how it lies: its middle, its turn round the line of the fall, how far over on its face, its limbs. */
    private record Body(Vec3 at, float turn, float pitch, float spread, float upright, float crouch) {
    }

    private static final Map<Integer, Scene> SCENES = new HashMap<>();
    @Nullable
    private static Scene mine;
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;
    private static float pendingFov;
    /** The white left over when a scene is cut short. */
    private static int fading;

    private RiftCutscene() {
    }

    // ------------------------------------------------------------------------------------------------------------------ its course

    static void fall(RiftTravel.Fall p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        boolean own = p.entityId() == mc.player.getId();
        Entity who = mc.level.getEntity(p.entityId());
        Scene scene = new Scene(p.entityId(), false, p.toEden(), own, mc.level, Vec3.atBottomCenterOf(p.heart()).add(0.0D, 0.86D, 0.0D), new Vec3(p.x(), p.y(), p.z()),
                RiftTravel.held(p.heart(), new Vec3(p.x(), p.y(), p.z())), who == null ? 0.0F : who.getYRot());
        SCENES.put(p.entityId(), scene);
        if (own) {
            mine = scene;
            fading = 0;
            mc.getSoundManager().play(new Wind(scene));
        }
    }

    static void arrive(RiftTravel.Arrive p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        boolean own = p.entityId() == mc.player.getId();
        Vec3 landing = Vec3.atBottomCenterOf(p.landing());
        Scene scene = new Scene(p.entityId(), true, p.toEden(), own, mc.level, landing.add(0.0D, RiftTravel.HEIGHT, 0.0D), landing, landing, 0.0F);
        scene.facing = Float.NaN;
        SCENES.put(p.entityId(), scene);
        if (own) {
            mine = scene;
            mc.getSoundManager().play(new Wind(scene));
        }
    }

    /** Whether this client's player is on the way from one world to the other: no "Loading terrain" then. */
    static boolean crossing() {
        return mine != null && !mine.out;
    }

    static boolean toEden() {
        return mine == null || mine.toEden;
    }

    public static boolean isActive() {
        return mine != null && !mine.done;
    }

    /** How many ticks of this client's own scene have passed, -1 without one (for the demo): the fall counts from 0, the coming down from 1000. */
    public static int age() {
        return !isActive() ? -1 : mine.out ? 1000 + mine.age : mine.age;
    }

    /** The loading screen is up: the scene waits for it. */
    private static boolean waiting(Minecraft mc) {
        return mc.screen instanceof ReceivingLevelScreen;
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            SCENES.clear();
            mine = null;
            fading = 0;
            return;
        }
        if (fading > 0 && !waiting(mc)) {
            fading--;
        }
        if (SCENES.isEmpty() || mc.isPaused()) {
            return;
        }
        var it = SCENES.values().iterator();
        while (it.hasNext()) {
            Scene s = it.next();
            Entity who = mc.level.getEntity(s.id);
            boolean elsewhere = s.level != mc.level;
            if (s.mine ? elsewhere && s.out : elsewhere || who == null) {
                it.remove();
                mine = mine == s ? null : mine;
                continue;
            }
            if (s.out && waiting(mc) && s.mine) {
                if (Float.isNaN(s.facing)) {
                    face(mc, s);
                }
                hold(mc.player, s);
                continue;
            }
            if (Float.isNaN(s.facing)) {
                face(mc, s);
            }
            s.age++;
            if (s.mine && !s.done && !elsewhere) {
                hold(mc.player, s);
                skip(mc, s);
            }
            if (s.out) {
                if (s.age == 2) {
                    sound(mc, s.pool.lerp(s.landing, 0.4D), Rift.OPEN.get(), 3.0F, 1.0F);
                } else if (s.age == (int) TOUCH - 1 && !s.done) {
                    sound(mc, s.landing, Rift.LAND.get(), 1.0F, 1.0F);
                } else if (s.age == (int) CLOSING) {
                    sound(mc, s.pool.lerp(s.landing, 0.5D), Rift.CLOSE.get(), 2.0F, 0.8F);
                }
                if (s.age >= RiftTravel.ARRIVE_TICKS && !s.done) {
                    finish(s);
                }
                if (s.age > CLOSED) {
                    it.remove();
                    mine = mine == s ? null : mine;
                }
            } else if (s.age > RiftTravel.FALL_TICKS + (s.mine ? 20 * 40 : 20)) {
                // (the server never let them through: back to their own eyes)
                it.remove();
                mine = mine == s ? null : mine;
            }
        }
    }

    private static void finish(Scene s) {
        s.done = true;
        if (s.mine && !s.told) {
            s.told = true;
            PacketDistributor.sendToServer(new RiftTravel.Seen(true));
        }
    }

    private static void sound(Minecraft mc, Vec3 at, net.minecraft.sounds.SoundEvent what, float volume, float pitch) {
        mc.level.playLocalSound(at.x, at.y, at.z, what, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** The player stands where the server holds them. */
    private static void hold(LocalPlayer player, Scene s) {
        Vec3 at = s.landing;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(at);
        player.xo = player.xOld = at.x;
        player.yo = player.yOld = at.y;
        player.zo = player.zOld = at.z;
        player.fallDistance = 0.0F;
        if (s.out) {
            player.setYRot(s.facing);
            player.yRotO = s.facing;
            player.setXRot(0.0F);
            player.xRotO = 0.0F;
            player.yBodyRot = player.yBodyRotO = player.yHeadRot = player.yHeadRotO = s.facing;
        }
    }

    private static void skip(Minecraft mc, Scene s) {
        if (s.skipped >= 0) {
            if (s.age - s.skipped >= WHITEN && !s.told) {
                if (s.out) {
                    s.age = RiftTravel.ARRIVE_TICKS;
                    fading = 14;
                    finish(s);
                } else {
                    s.told = true;
                    PacketDistributor.sendToServer(new RiftTravel.Seen(false));
                }
            }
            return;
        }
        s.held = mc.options.keyShift.isDown() ? s.held + 1 : 0;
        if (s.held >= HOLD && s.age > SKIP_AFTER && (s.out ? s.age < HOME : s.age < RiftTravel.FALL_TICKS - 14)) {
            s.skipped = s.age;
        }
    }

    /** Which way they face as they land: that which leaves the eye behind them the most room, so nothing comes before the picture. */
    private static void face(Minecraft mc, Scene s) {
        Vec3 chest = s.landing.add(0.0D, 1.2D, 0.0D);
        double best = -1.0D;
        for (int i = 0; i < 16; i++) {
            float yaw = i * 22.5F;
            Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-1.0D);
            double room = room(mc, chest, chest.add(back.scale(7.5D)).add(0.0D, 1.0D, 0.0D)) + 0.5D * room(mc, chest, chest.add(back.scale(16.0D)).add(0.0D, 12.0D, 0.0D))
                    + 0.35D * room(mc, chest, chest.subtract(back.scale(20.0D)).add(0.0D, 3.0D, 0.0D));
            if (room > best + 0.3D) {
                best = room;
                s.facing = yaw;
            }
        }
    }

    private static double room(Minecraft mc, Vec3 from, Vec3 to) {
        HitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, mc.player));
        return hit.getLocation().distanceTo(from);
    }

    // ------------------------------------------------------------------------------------------------------------------ the body's fall

    private static float smooth(float t) {
        return RiftGlow.smooth(t);
    }

    /** Past its mark a little, and back. */
    private static float over(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.7F * t * t * t + 1.7F * t * t;
    }

    private static Body body(Scene s, float t) {
        if (!s.out) {
            float k = Mth.clamp(t / UNDER, 0.0F, 1.0F);
            Vec3 from = s.from.add(0.0D, 0.95D, 0.0D);
            from = new Vec3(from.x, Math.max(from.y, s.pool.y + 10.0D), from.z); // (however far down they already were)
            // slowly at first, as in a held breath, then faster
            float down = 0.16F * k + 0.84F * (float) Math.pow(k, 2.3D);
            Vec3 to = s.pool.add(0.0D, -0.6D, 0.0D).lerp(new Vec3(from.x, s.pool.y - 0.6D, from.z), 0.35D);
            Vec3 at = new Vec3(Mth.lerp(smooth(k), from.x, to.x), Mth.lerp(down, from.y, to.y), Mth.lerp(smooth(k), from.z, to.z));
            return new Body(at, s.yaw + 2.2F * t + 0.03F * t * t, 84.0F * over((t - 3.0F) / 20.0F), smooth((t - 1.0F) / 9.0F), 0.0F, 0.0F);
        }
        float h = height(t);
        float right = over((t - 99.0F) / 11.0F); // comes upright
        float pitch = t < 99.0F ? 82.0F + 6.0F * Mth.sin(t * 0.13F) : 82.0F * (1.0F - right);
        float turn = t < 99.0F ? s.facing + 150.0F - (t - 99.0F) * -1.9F : Mth.lerp(smooth((t - 99.0F) / 12.0F), s.facing + 150.0F, s.facing + 360.0F);
        float crouch = smooth((t - TOUCH + 2.0F) / 4.0F) * (1.0F - smooth((t - TOUCH - 7.0F) / 11.0F));
        float up = t < 99.0F ? 0.0F : Mth.clamp(right, 0.0F, 1.0F) * (1.0F - smooth((t - TOUCH + 2.0F) / 5.0F));
        return new Body(s.landing.add(Mth.sin(t * 0.06F) * 0.5D * (1.0D - smooth((t - 90.0F) / 15.0F)), h + 0.95D, 0.0D), turn, pitch, 1.0F - smooth((t - 98.0F) / 9.0F), up, crouch);
    }

    /** How high over the ground the feet are. */
    private static float height(float t) {
        float top = RiftTravel.HEIGHT;
        if (t < CUT_CLOSE) {
            return top + 1.5F - 33.0F * (float) Math.pow(Math.max(0.0F, t - 6.0F) / 44.0F, 1.8D);
        }
        if (t < CUT_GROUND) {
            float u = (t - CUT_CLOSE) / (CUT_GROUND - CUT_CLOSE);
            return 58.0F - 36.0F * (0.55F * u + 0.45F * u * u);
        }
        if (t < CUSHION) {
            return 17.0F - 13.0F * (t - CUT_GROUND) / (CUSHION - CUT_GROUND);
        }
        return 4.0F * (float) Math.pow(1.0F - Mth.clamp((t - CUSHION) / 16.0F, 0.0F, 1.0F), 4.6D);
    }

    /** How tall the body stands as the ground takes it (1: as ever). */
    private static float give(float t) {
        float k = (t - TOUCH) / 20.0F;
        return k <= 0.0F || k >= 1.0F ? 1.0F : 1.0F - 0.15F * Mth.sin(k * Mth.PI * 2.5F) * (1.0F - k) * (1.0F - k);
    }

    // ------------------------------------------------------------------------------------------------------------------ the camera

    private static float partialOf(Scene s, double partial) {
        Minecraft mc = Minecraft.getInstance();
        return s.age + (waiting(mc) && s.out ? 0.0F : (float) partial);
    }

    static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        Scene s = mine;
        if (s == null || s.done || mc.player == null || s.level != mc.level) {
            return;
        }
        float t = partialOf(s, event.getPartialTick());
        Body body = body(s, t);
        Vec3 eye;
        Vec3 look;
        float blend = 1.0F;
        float roll = 0.0F;
        float shake = 0.0F;
        pendingFov = 1.0F;
        if (s.out && waiting(mc)) {
            // (behind the white: look down on the place, so that its land is the first to be drawn)
            pendingShot = s.landing.add(0.0D, 55.0D, 0.0D);
            pendingBlend = 1.0F;
            pendingFov = 1.35F;
            event.setYaw(s.facing);
            event.setPitch(88.0F);
            return;
        }
        if (!s.out) {
            Vec3 side = s.from.subtract(s.pool).multiply(1.0D, 0.0D, 1.0D);
            side = side.length() < 0.4D ? Vec3.directionFromRotation(0.0F, s.yaw).scale(-1.0D) : side.normalize();
            // over the rim behind them, then after them, faster and faster
            float dive = (float) Math.pow(Mth.clamp((t - 8.0F) / (UNDER - 6.0F), 0.0F, 1.0F), 2.0D);
            double top = s.pool.y + RiftShape.DEPTH + 4.2D;
            eye = s.pool.add(side.scale(Mth.lerp(dive, 3.0D, 1.4D))).add(0.0D, Mth.lerp(dive, top, s.pool.y + 4.6D) - s.pool.y, 0.0D);
            eye = clear(mc, body.at, eye);
            look = body.at.lerp(s.pool, 0.30D + 0.3D * dive);
            blend = smooth(t / 10.0F);
            roll = -7.0F * smooth((t - 6.0F) / 26.0F);
            pendingFov = 1.0F + 0.22F * dive;
            shake = 0.5F * dive;
        } else {
            Vec3 back = Vec3.directionFromRotation(0.0F, s.facing).scale(-1.0D);
            Vec3 across = new Vec3(-back.z, 0.0D, back.x);
            if (t < CUT_CLOSE) {
                // from below and aside; the eye sinks and turns with the small body, and finds the horizon
                float k = smooth(t / CUT_CLOSE);
                eye = s.landing.add(back.scale(Mth.lerp(k, 19.0D, 16.0D))).add(across.scale(Mth.lerp(k, 7.0D, 11.0D))).add(0.0D, Mth.lerp(k, 67.0D, 58.0D), 0.0D);
                Vec3 hole = s.pool.add(0.0D, -3.0D, 0.0D);
                look = hole.lerp(body.at, smooth((t - 8.0F) / 20.0F));
                pendingFov = Mth.lerp(k, 1.0F, 0.86F);
                roll = Mth.lerp(k, 5.0F, -2.0F);
            } else if (t < CUT_GROUND) {
                float k = (t - CUT_CLOSE) / (CUT_GROUND - CUT_CLOSE);
                float a = Mth.lerp(smooth(k), -0.5F, 0.35F);
                Vec3 out = back.scale(Mth.cos(a)).add(across.scale(Mth.sin(a)));
                eye = body.at.add(out.scale(Mth.lerp(smooth(k), 3.0D, 2.2D))).add(0.0D, Mth.lerp(smooth(k), 3.0D, 4.2D), 0.0D);
                eye = clear(mc, body.at, eye);
                look = body.at.add(out.scale(-Mth.lerp(smooth(k), 2.6D, 0.8D))).add(0.0D, -2.0D, 0.0D);
                pendingFov = Mth.lerp(k, 1.08F, 1.24F);
                shake = 0.25F + 0.45F * k;
                roll = 5.0F * Mth.sin(t * 0.07F);
            } else {
                // the eye follows a little late, and is not as quick as the body
                Body late = body(s, Math.max(CUT_GROUND, t - 1.6F));
                float home = smooth((t - HOME) / (RiftTravel.ARRIVE_TICKS - 1.0F - HOME));
                Vec3 chest = s.landing.add(0.0D, 1.3D, 0.0D);
                eye = clear(mc, chest, s.landing.add(back.scale(Mth.lerp(smooth((t - CUT_GROUND) / 26.0F), 6.9D, 5.6D))).add(across.scale(1.1D * (1.0F - home))).add(0.0D, 2.6D, 0.0D));
                look = new Vec3(late.at.x, late.at.y + 0.25D, late.at.z);
                blend = 1.0F - home;
                shake = 1.1F * Math.max(0.0F, 1.0F - Math.abs(t - TOUCH) / 7.0F);
                pendingFov = Mth.lerp(smooth((t - CUT_GROUND) / 14.0F), 1.12F, 0.98F);
            }
        }
        Vec3 to = look.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        pendingShot = eye;
        pendingBlend = blend;
        event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * blend + Mth.sin(t * 2.7F) * shake * blend);
        event.setPitch(Mth.lerp(blend, event.getPitch(), pitch) + Mth.cos(t * 3.1F) * shake * blend);
        event.setRoll(event.getRoll() + roll * blend);
    }

    /** {@code eye}, or as far towards it from {@code from} as nothing stands between. */
    private static Vec3 clear(Minecraft mc, Vec3 from, Vec3 eye) {
        HitResult hit = mc.level.clip(new ClipContext(from, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, mc.player));
        if (hit.getType() == HitResult.Type.MISS) {
            return eye;
        }
        double far = Math.max(0.6D, hit.getLocation().distanceTo(from) - 0.5D);
        return from.add(eye.subtract(from).normalize().scale(far));
    }

    static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            // (the one who falls in is already held down in the light: their eyes are where they were taken)
            Scene s = mine;
            Vec3 eyes = s != null && !s.out ? new Vec3(s.from.x, Math.max(s.from.y, s.pool.y + 9.0D) + 1.62D, s.from.z) : camera.getPosition();
            camera.setPosition(eyes.lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true;
            }
            event.setFOV(Math.min(130.0D, event.getFOV() * Mth.lerp(pendingBlend, 1.0D, pendingFov)));
            pendingShot = null;
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ in the world

    static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (RiftBody.drawing) {
            return;
        }
        Scene s = SCENES.get(event.getEntity().getId());
        if (s == null || s.done || s.level != event.getEntity().level()) {
            return;
        }
        // (they stand on the landing by then: their shadow may lie there)
        if (!(s.out && s.age > CUSHION && CinematicShader.irisShadowPass())) {
            event.setCanceled(true);
        }
    }

    static void onRenderLevel(RenderLevelStageEvent event) {
        boolean bodies = event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        if (SCENES.isEmpty() || !bodies && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || CinematicShader.irisShadowPass()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Scene s : SCENES.values()) {
            if (s.level != mc.level || Float.isNaN(s.facing)) {
                continue;
            }
            float t = partialOf(s, partial);
            if (bodies) {
                if (!s.done && mc.level.getEntity(s.id) instanceof AbstractClientPlayer player) {
                    body(s, t, player, partial, cam, pose, buffers);
                }
            } else if (s.out) {
                sky(s, t, cam, pose, buffers, event.getCamera());
                wind(s, t, cam, pose, buffers);
                cushion(s, t, cam, pose, buffers, event.getCamera());
            } else if (t < UNDER + 20.0F) {
                // the light opens where the body went under
                float k = (t - UNDER + 3.0F) / 20.0F;
                if (k > 0.0F && k < 1.0F) {
                    pose.pushPose();
                    pose.translate(s.pool.x - cam.x, s.pool.y + 0.25D - cam.y, s.pool.z - cam.z);
                    RiftGlow.ring(buffers.getBuffer(RenderType.lightning()), pose.last().pose(), 0.0F, 0.4F + 5.0F * (1.0F - (1.0F - k) * (1.0F - k)), 0.7F, 1.0F, 0.9F, 0.88F, 1.0F - k);
                    pose.popPose();
                }
            }
        }
        buffers.endBatch();
    }

    private static void body(Scene s, float t, AbstractClientPlayer player, float partial, Vec3 cam, PoseStack pose, MultiBufferSource buffers) {
        Body b = body(s, t);
        if (!s.out && t > UNDER || s.out && t < 5.0F || b.at.distanceToSqr(cam) < 2.2D) {
            return;
        }
        pose.pushPose();
        pose.translate(b.at.x - cam.x, b.at.y - cam.y, b.at.z - cam.z);
        // (round the line of the fall, then over on its face)
        pose.mulPose(Axis.YP.rotationDegrees(-b.turn));
        pose.mulPose(Axis.ZP.rotationDegrees(b.spread * 9.0F * Mth.sin(t * 0.10F)));
        pose.mulPose(Axis.XP.rotationDegrees(b.pitch));
        pose.translate(0.0F, -0.95F, 0.0F);
        float tall = give(t);
        if (s.out && tall != 1.0F) {
            pose.scale(1.0F / Mth.sqrt(tall), tall, 1.0F / Mth.sqrt(tall));
        }
        RiftBody.draw(player, pose, buffers, partial, s.out ? LightTexture.pack(t > CUSHION ? 10 : 4, 15) : LightTexture.pack(15, 8), b.spread, b.upright, b.crouch, t * 1.15F);
        pose.popPose();
    }

    /** The hole in the sky, with its light pouring out. */
    private static void sky(Scene s, float t, Vec3 cam, PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera) {
        float open = 1.0F - smooth((t - CLOSING) / (CLOSED - CLOSING - 2.0F));
        if (open < 0.01F) {
            return;
        }
        float flash = Math.max(0.0F, 1.0F - Math.abs(t - 8.0F) / 7.0F) + Math.max(0.0F, 1.0F - Math.abs(t - CLOSING - 16.0F) / 8.0F);
        float radius = SKY_RADIUS * open * (1.0F + 0.05F * flash);
        pose.pushPose();
        pose.translate(s.pool.x - cam.x, s.pool.y - cam.y, s.pool.z - cam.z);
        RiftGlow.pool(pose, buffers, radius, t * 1.4F + 300.0F, Math.min(1.0F, 0.92F + 0.3F * flash), true);
        buffers.endBatch(); // (the mist goes over it, never through it)
        // the sky torn open round it: cloud lit from within, turning
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(RiftGlow.CLOUD));
        for (int i = 0; i < 56; i++) {
            float a = Mth.TWO_PI * i / 56.0F + t * 0.010F * (i % 2 == 0 ? 1.0F : 0.7F);
            float r = radius * (0.94F + 0.30F * RiftGlow.seed(i, 20) + 0.05F * Mth.sin(i * 2.7F + t * 0.05F));
            float size = radius * (0.20F + 0.20F * RiftGlow.seed(i, 21)), rose = 0.12F * RiftGlow.seed(i, 22);
            RiftGlow.mist(glow, pose.last(), camera.rotation(), Mth.cos(a) * r, 0.5F * Mth.sin(i * 1.9F), Mth.sin(a) * r, size, 1.0F, 0.90F - rose, 0.90F - rose, 0.26F * open);
        }
        glow = buffers.getBuffer(RenderType.eyes(RiftGlow.GLOW));
        for (int i = 0; i < 16; i++) {
            float a = Mth.TWO_PI * i / 16.0F - t * 0.016F;
            RiftGlow.spot(glow, pose.last(), camera.rotation(), Mth.cos(a) * radius, 0.0F, Mth.sin(a) * radius, radius * 0.3F, 1.0F, 0.55F, 0.52F, 0.35F + 0.5F * flash);
        }
        RiftGlow.spot(glow, pose.last(), camera.rotation(), 0.0F, radius * 0.4F, 0.0F, radius * (0.75F + 0.3F * flash), 1.0F, 0.80F, 0.76F, 0.65F + 0.3F * flash);
        RiftGlow.shaft(pose, buffers, radius * 0.9F, -58.0F, t, open * (0.62F + 0.35F * flash), cam.x - s.pool.x, cam.z - s.pool.z);
        // petals that fell out with them
        int many = 24 + Math.round(40.0F * Math.min(1.0F, ParticleSettings.amount()));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(RiftGlow.PETAL));
        for (int i = 0; i < many; i++) {
            float since = t - 4.0F - 50.0F * RiftGlow.seed(i, 30);
            if (since > 0.0F && since < 90.0F) {
                float a = i * 2.4F + since * 0.03F, r = radius * 0.75F * Mth.sqrt(RiftGlow.seed(i, 31)) + 0.05F * since;
                RiftGlow.petal(out, pose, Mth.cos(a) * r, -since * (0.22F + 0.2F * RiftGlow.seed(i, 32)), Mth.sin(a) * r, since * 0.11F + i, 0.22F + 0.12F * RiftGlow.seed(i, 33), i & 3, LightTexture.FULL_BRIGHT,
                        smooth(since / 8.0F) * (1.0F - smooth((since - 70.0F) / 20.0F)));
            }
        }
        pose.popPose();
    }

    /** The air rushing up past the body: threads of light, and petals in its wake. */
    private static void wind(Scene s, float t, Vec3 cam, PoseStack pose, MultiBufferSource buffers) {
        float much = smooth((t - 14.0F) / 16.0F) * (1.0F - smooth((t - CUSHION) / 6.0F));
        if (much < 0.01F || s.done) {
            return;
        }
        Vec3 at = body(s, t).at;
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        var m = pose.last().pose();
        float ex = (float) (cam.x - at.x), ez = (float) (cam.z - at.z);
        for (int i = 0; i < 44; i++) {
            float k = Mth.frac(RiftGlow.seed(i, 41) + t * 0.045F * (1.0F + 0.6F * RiftGlow.seed(i, 42)));
            float a = i * 2.4F, r = 1.3F + 4.2F * RiftGlow.seed(i, 43);
            float x = Mth.cos(a) * r, z = Mth.sin(a) * r, y = -13.0F + 26.0F * k, w = 0.012F + 0.014F * RiftGlow.seed(i, 44);
            float near = RiftGlow.smooth(((float) Math.hypot(x - ex, z - ez) - 1.4F) / 1.6F); // (not across the eye)
            float alpha = much * near * 0.42F * Mth.sin(k * Mth.PI), tall = 1.2F + 2.6F * RiftGlow.seed(i, 45);
            for (int cross = 0; cross < 2; cross++) {
                float wx = cross == 0 ? w : 0.0F, wz = cross == 0 ? 0.0F : w;
                for (int c = 0; c < 8; c++) {
                    int n = c < 4 ? c : 7 - c;
                    float side = n < 2 ? -1.0F : 1.0F;
                    boolean top = n == 1 || n == 2;
                    out.addVertex(m, x + wx * side, y + (top ? tall : 0.0F), z + wz * side).setColor(1.0F, 0.9F, 0.9F, top ? 0.0F : alpha);
                }
            }
        }
        out = buffers.getBuffer(RenderType.entityTranslucent(RiftGlow.PETAL));
        for (int i = 0; i < 16; i++) {
            float k = Mth.frac(RiftGlow.seed(i, 51) + t * 0.028F);
            float a = i * 2.4F + t * 0.09F, r = 0.5F + 1.5F * k * (0.5F + RiftGlow.seed(i, 52));
            RiftGlow.petal(out, pose, Mth.cos(a) * r, -0.3F + 7.0F * k, Mth.sin(a) * r, t * 0.2F + i, 0.09F + 0.05F * RiftGlow.seed(i, 53), i & 3, LightTexture.FULL_BRIGHT, much * Mth.sin(k * Mth.PI));
        }
        pose.popPose();
    }

    /** What catches them: light gathering on the ground, rings that run out over it, and a burst of petals that settles. */
    private static void cushion(Scene s, float t, Vec3 cam, PoseStack pose, MultiBufferSource buffers, Camera camera) {
        float in = smooth((t - 98.0F) / 9.0F) * (1.0F - smooth((t - TOUCH - 8.0F) / 26.0F));
        float since = t - CUSHION - 3.0F;
        if (in < 0.01F && (since < 0.0F || since > 60.0F)) {
            return;
        }
        pose.pushPose();
        pose.translate(s.landing.x - cam.x, s.landing.y + 0.06D - cam.y, s.landing.z - cam.z);
        PoseStack.Pose at = pose.last();
        if (in > 0.01F) {
            VertexConsumer glow = buffers.getBuffer(RenderType.eyes(RiftGlow.GLOW));
            float size = 1.2F + 2.6F * in + 0.6F * smooth((t - TOUCH + 4.0F) / 6.0F);
            org.joml.Quaternionf flat = new org.joml.Quaternionf().rotationX(-Mth.HALF_PI);
            RiftGlow.spot(glow, at, flat, 0.0F, 0.0F, 0.0F, size, 1.0F, 0.56F, 0.56F, 0.85F * in);
            RiftGlow.spot(glow, at, flat, 0.0F, 0.02F, 0.0F, size * 0.5F, 1.0F, 0.84F, 0.80F, 0.75F * in);
            // the cushion itself, pressed flat as the body sinks into it
            float press = Mth.clamp(height(t) / 4.0F, 0.0F, 1.0F);
            RiftGlow.spot(glow, at, camera.rotation(), 0.0F, 0.25F + 0.9F * press, 0.0F, 0.9F + 1.1F * (1.0F - press), 1.0F, 0.70F, 0.68F, 0.42F * in);
        }
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        for (int i = 0; i < 2; i++) {
            float k = (since - i * 5.0F) / 24.0F;
            if (k > 0.0F && k < 1.0F) {
                float o = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
                RiftGlow.ring(light, at.pose(), 0.05F + 0.03F * i, 0.5F + 5.2F * o, 0.55F * (1.0F - k) + 0.08F, 1.0F, 0.78F, 0.76F, 0.7F * (1.0F - k));
            }
        }
        if (since > 0.0F && since < 60.0F) {
            int many = 34 + Math.round(40.0F * Math.min(1.0F, ParticleSettings.amount()));
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(RiftGlow.PETAL));
            for (int i = 0; i < many; i++) {
                float a = i * 2.39996F + 0.3F * RiftGlow.seed(i, 61), speed = 0.5F + 0.5F * RiftGlow.seed(i, 62);
                float r = 0.3F + 4.6F * speed * (1.0F - (float) Math.exp(-since * 0.11F));
                float rise = 2.1F * RiftGlow.seed(i, 63) + 0.3F;
                float y = Math.max(0.03F, rise * Mth.sin(Math.min(1.0F, since / (18.0F + 26.0F * RiftGlow.seed(i, 64))) * Mth.PI));
                float still = Math.min(since, 18.0F + 26.0F * RiftGlow.seed(i, 64));
                RiftGlow.petal(out, pose, Mth.cos(a + still * 0.012F) * r, y, Mth.sin(a + still * 0.012F) * r, still * 0.16F + i, 0.10F + 0.06F * RiftGlow.seed(i, 65), i & 3, LightTexture.FULL_BRIGHT,
                        smooth(since / 3.0F) * (1.0F - smooth((since - 44.0F) / 16.0F)));
            }
        }
        pose.popPose();
    }

    // ------------------------------------------------------------------------------------------------------------------ over the screen

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (waiting(mc)) {
            if (mine != null && !mine.done) { // (under the screen that waits: not one frame of the land half made)
                RiftTunnel.paper(g, 0.0F, 1.0F, toEden() ? RiftTunnel.WHITE : RiftTunnel.WHITE_HOME, toEden());
            }
            return;
        }
        float partial = mc.isPaused() ? 0.0F : delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth();
        int h = g.guiHeight();
        Scene s = mine;
        if (s != null && !s.done) {
            float t = partialOf(s, partial);
            float cut = s.skipped < 0 ? 0.0F : smooth((t - s.skipped) / (WHITEN - 1.0F));
            int paper = s.toEden ? RiftTunnel.WHITE : RiftTunnel.WHITE_HOME;
            float bars;
            if (!s.out) {
                bars = smooth(t / 10.0F);
                if (t < UNDER) {
                    streaks(g, smooth((t - 15.0F) / 18.0F), t);
                    float white = Math.max(cut, smooth((t - UNDER + 8.0F) / 7.0F));
                    if (white > 0.0F) {
                        RiftTunnel.paper(g, t, white, paper, s.toEden);
                    }
                } else {
                    float along = Mth.clamp((t - UNDER) / (RiftTravel.FALL_TICKS - UNDER), 0.0F, 1.0F);
                    float white = Math.max(cut, Math.max(1.0F - smooth((t - UNDER) / 9.0F), smooth((t - RiftTravel.FALL_TICKS + 13.0F) / 11.0F)));
                    RiftTunnel.draw(g, t - UNDER, along, white, s.toEden, mc.player, partial);
                    if (t > RiftTravel.FALL_TICKS) { // (the other world is still being made ready)
                        RiftTunnel.petals(g, 1.0F, s.toEden);
                    }
                    bars *= 1.0F - smooth((t - RiftTravel.FALL_TICKS + 11.0F) / 9.0F);
                }
            } else {
                bars = smooth((t - 2.0F) / 12.0F) * (1.0F - smooth((t - HOME) / (RiftTravel.ARRIVE_TICKS - 2.0F - HOME)));
                if (t > CUT_CLOSE && t < CUSHION) {
                    streaks(g, 0.55F * smooth((t - CUT_CLOSE - 6.0F) / 30.0F) * (1.0F - smooth((t - CUT_GROUND) / 8.0F)), t);
                }
                // a breath of light over each cut
                float veil = Math.max(1.0F - smooth(t / 14.0F), 0.75F * Math.max(Math.max(0.0F, 1.0F - Math.abs(t - CUT_CLOSE) / 4.0F), Math.max(0.0F, 1.0F - Math.abs(t - CUT_GROUND) / 4.0F)));
                veil = Math.max(Math.max(cut, veil), 0.28F * Math.max(0.0F, 1.0F - Math.abs(t - TOUCH) / 8.0F));
                if (veil > 0.0F) {
                    RiftTunnel.paper(g, t, veil, paper, s.toEden);
                    RiftTunnel.petals(g, 1.0F - smooth(t / 14.0F), s.toEden); // (those of the wait)
                }
            }
            int bar = Math.round(h * 0.11F * bars * (1.0F - cut));
            if (bar > 0) {
                g.fill(0, 0, w, bar, 0xFF000000);
                g.fill(0, h - bar, w, h, 0xFF000000);
                if (bar > 12 && s.age > SKIP_AFTER && s.skipped < 0 && !(s.out && s.age > HOME)) {
                    Component hint = Component.translatable("cutscene.otherside.rift.skip", mc.options.keyShift.getTranslatedKeyMessage());
                    int x = w - mc.font.width(hint) - 8, y = h - bar / 2 - 4;
                    g.drawString(mc.font, hint, x, y, 0x96AAAAAA);
                    if (s.held > 0) {
                        g.fill(x, y + 10, x + mc.font.width(hint) * Math.min(s.held, HOLD) / HOLD, y + 11, 0xFFFFC4BC);
                    }
                }
            }
        }
        if (fading > 0) {
            RiftTunnel.paper(g, fading, smooth((fading - partial) / 14.0F), toEden() ? RiftTunnel.WHITE : RiftTunnel.WHITE_HOME, toEden());
        }
    }

    /** Threads of light running out from the middle of the screen to its edges: how fast one goes. */
    private static void streaks(GuiGraphics g, float much, float t) {
        if (much < 0.01F) {
            return;
        }
        var m = g.pose().last().pose();
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        float cx = g.guiWidth() / 2.0F, cy = g.guiHeight() / 2.0F, far = (float) Math.hypot(cx, cy);
        for (int i = 0; i < 46; i++) {
            float k = Mth.frac(RiftGlow.seed(i, 71) + t * 0.075F);
            float a = Mth.TWO_PI * RiftGlow.seed(i + (int) (RiftGlow.seed(i, 71) + t * 0.075F) * 7, 72);
            float r0 = far * (0.42F + 0.6F * k * k), r1 = r0 + far * (0.05F + 0.22F * k) * much;
            float half = 0.3F + 0.9F * k;
            int alpha = Math.round(130.0F * much * Mth.sin(k * Mth.PI));
            float px = -Mth.sin(a) * half, py = Mth.cos(a) * half, c = Mth.cos(a), s = Mth.sin(a);
            out.addVertex(m, cx + c * r0 + px * 0.2F, cy + s * r0 + py * 0.2F, 0.0F).setColor(0x00FFE4E0);
            out.addVertex(m, cx + c * r1 + px, cy + s * r1 + py, 0.0F).setColor(alpha << 24 | 0xFFE4E0);
            out.addVertex(m, cx + c * r1 - px, cy + s * r1 - py, 0.0F).setColor(alpha << 24 | 0xFFE4E0);
            out.addVertex(m, cx + c * r0 - px * 0.2F, cy + s * r0 - py * 0.2F, 0.0F).setColor(0x00FFE4E0);
            // (and the other way round, whichever the game leaves out)
            out.addVertex(m, cx + c * r0 - px * 0.2F, cy + s * r0 - py * 0.2F, 0.0F).setColor(0x00FFE4E0);
            out.addVertex(m, cx + c * r1 - px, cy + s * r1 - py, 0.0F).setColor(alpha << 24 | 0xFFE4E0);
            out.addVertex(m, cx + c * r1 + px, cy + s * r1 + py, 0.0F).setColor(alpha << 24 | 0xFFE4E0);
            out.addVertex(m, cx + c * r0 + px * 0.2F, cy + s * r0 + py * 0.2F, 0.0F).setColor(0x00FFE4E0);
        }
        g.flush();
    }

    // ------------------------------------------------------------------------------------------------------------------ the wind's sound

    private static final class Wind extends AbstractTickableSoundInstance {
        private final Scene scene;

        Wind(Scene scene) {
            super(Rift.WIND.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.scene = scene;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.02F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            float t = this.scene.age;
            if (this.scene.done || mine != this.scene || this.scene.skipped >= 0) {
                this.volume -= 0.08F;
                if (this.volume <= 0.0F) {
                    this.stop();
                }
                return;
            }
            if (!this.scene.out) {
                float k = smooth(t / RiftTravel.FALL_TICKS);
                this.volume = 0.1F + 0.8F * k * (1.0F - smooth((t - RiftTravel.FALL_TICKS + 4.0F) / 16.0F));
                this.pitch = 0.7F + 0.9F * k;
            } else {
                this.volume = Math.max(0.001F, smooth(t / 12.0F) * (0.45F + 0.4F * smooth((t - 40.0F) / 40.0F)) * (1.0F - smooth((t - CUSHION) / 10.0F)));
                this.pitch = 0.9F + 0.35F * smooth((t - 30.0F) / 70.0F);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ nothing else meanwhile

    static void onMovementInput(MovementInputUpdateEvent event) {
        if (isActive()) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (isActive()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (isActive()) {
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    static void onRenderHand(RenderHandEvent event) {
        if (isActive()) {
            event.setCanceled(true);
        }
    }

    static void onScreen(ScreenEvent.Opening event) {
        if (isActive() && event.getNewScreen() instanceof AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (isActive() && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
