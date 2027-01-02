package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.marco.otherside.entity.StoneSentinelEntity;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * Boss intro cutscene. When a nearby Agent B-75 stands up, the Ancient Blade is pulled from the stone, the Portal
 * Guardian comes to life or the Bone Nightmare rises from its altar, the camera
 * leaves the player for two cinematic shots of the boss (a low wide orbit, then a hard cut to a close push-in),
 * with letterbox bars, a white flash on the cut and the boss title card. Movement, attacks and mouse look are locked
 * while it plays (the server holds the boss's attacks for the same time, see {@code BossIntro}); sneak skips it.
 */
public final class BossCutscene {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "boss_cutscene");
    private static final double TRIGGER_RANGE = 40.0D;
    /** The tick at which the dark that opens the Dune Guardian's cutscene is whole, and the camera jumps to her. */
    static final float DUNE_DARK = 7.0F;
    private static final float BLEND_IN = 0.10F;
    /** Sneak may skip after this many ticks. */
    static final int SKIP_AFTER = 20;

    @Nullable
    private static CutsceneKind kind;
    private static int bossId = -1;
    private static int age;
    private static int skipFade = -1;
    /** Where the boss stood as it began. */
    private static Vec3 baseAt = Vec3.ZERO;
    private static Vec3 baseDir = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Int2IntMap LAST_STATE = new Int2IntOpenHashMap();
    private static int scanTimer;
    /** Shot computed in onCameraAngles, applied in onComputeFov once Camera.setup is done. */
    @Nullable
    private static Vec3 pendingShot;
    private static float pendingBlend;

    private BossCutscene() {
    }

    public static boolean isActive() {
        return kind != null;
    }

    @Nullable
    static CutsceneKind kind() {
        return kind;
    }

    /** Seconds-agnostic progress 0..1 with partial ticks. */
    static float progress(float partialTick) {
        if (kind == null) {
            return 1.0F;
        }
        return Mth.clamp((age + partialTick) / kind.duration, 0.0F, 1.0F);
    }

    static int age() {
        return age;
    }

    /** 0..1 fade of the whole presentation when skipped. */
    static float skipFade(float partialTick) {
        return skipFade < 0 ? 1.0F : Mth.clamp((skipFade - partialTick) / 8.0F, 0.0F, 1.0F);
    }

    // ---------------------------------------------------------------------
    // Ticking: detect boss awakenings, advance the cutscene
    // ---------------------------------------------------------------------

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stop();
            LAST_STATE.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (kind != null) {
            age++;
            Entity boss = mc.level.getEntity(bossId);
            if (skipFade >= 0) {
                skipFade--;
            }
            if (age >= kind.duration || skipFade == 0 || boss == null || !boss.isAlive()) {
                stop();
            } else {
                if (age == SKIP_AFTER / 2 || age == (int) (kind.duration * kind.cutAt)) {
                    play(mc, age == SKIP_AFTER / 2 ? kind.startSound : kind.titleSound, age == SKIP_AFTER / 2 ? 1.2F : 0.7F);
                }
                if (skipFade < 0 && age > SKIP_AFTER && mc.options.keyShift.isDown()) {
                    skipFade = 8;
                }
            }
        }
        if (++scanTimer >= 2) {
            scanTimer = 0;
            scan(mc);
        }
    }

    /** Watches boss states and starts the cutscene on the dormant -> waking transition. */
    private static void scan(Minecraft mc) {
        AABB area = mc.player.getBoundingBox().inflate(TRIGGER_RANGE);
        Int2IntMap seen = new Int2IntOpenHashMap();
        for (AncientBladeEntity blade : mc.level.getEntitiesOfClass(AncientBladeEntity.class, area)) {
            int state = blade.getAttackState();
            seen.put(blade.getId(), state);
            if (state == AncientBladeEntity.STATE_AWAKENING && justWoke(blade, AncientBladeEntity.STATE_DORMANT)) {
                start(mc, CutsceneKind.ANCIENT_BLADE, blade);
            }
        }
        for (AgentB75Entity agent : mc.level.getEntitiesOfClass(AgentB75Entity.class, area)) {
            int state = agent.getAttackState();
            seen.put(agent.getId(), state);
            if (state == AgentB75Entity.STATE_WAKING && justWoke(agent, AgentB75Entity.STATE_DORMANT)) {
                start(mc, CutsceneKind.AGENT_B75, agent);
            }
        }
        for (StoneSentinelEntity guardian : mc.level.getEntitiesOfClass(StoneSentinelEntity.class, area)) {
            int state = guardian.getAttackState();
            seen.put(guardian.getId(), state);
            if (state == StoneSentinelEntity.STATE_WAKING && justWoke(guardian, StoneSentinelEntity.STATE_DORMANT)) {
                start(mc, CutsceneKind.PORTAL_GUARDIAN, guardian);
            }
        }
        for (BoneNightmareEntity nightmare : mc.level.getEntitiesOfClass(BoneNightmareEntity.class, area)) {
            int state = nightmare.getAttackState();
            seen.put(nightmare.getId(), state);
            if (state == BoneNightmareEntity.STATE_WAKING && justWoke(nightmare, BoneNightmareEntity.STATE_DORMANT)) {
                start(mc, CutsceneKind.BONE_NIGHTMARE, nightmare);
            }
        }
        for (com.marco.otherside.entity.LittleAngelEntity angel : mc.level.getEntitiesOfClass(com.marco.otherside.entity.LittleAngelEntity.class, area)) {
            int state = angel.getAttackState();
            seen.put(angel.getId(), state);
            if (state == com.marco.otherside.entity.LittleAngelEntity.STATE_DESCENDING
                    && justWoke(angel, com.marco.otherside.entity.LittleAngelEntity.STATE_DORMANT)) {
                start(mc, CutsceneKind.LITTLE_ANGEL, angel);
            }
        }
        for (com.marco.otherside.entity.SilhouetteEntity shadow : mc.level.getEntitiesOfClass(com.marco.otherside.entity.SilhouetteEntity.class, area)) {
            int state = shadow.getAttackState();
            seen.put(shadow.getId(), state);
            // he has no sleep to wake from: the cutscene plays as he arrives
            if (state == com.marco.otherside.entity.SilhouetteEntity.STATE_ARRIVING && justWoke(shadow, Integer.MIN_VALUE)) {
                start(mc, CutsceneKind.SILHOUETTE, shadow);
            }
        }
        for (DuneGuardianEntity guardian : mc.level.getEntitiesOfClass(DuneGuardianEntity.class, area.inflate(16.0D))) {
            int state = guardian.getAttackState();
            seen.put(guardian.getId(), state);
            if (state == DuneGuardianEntity.STATE_DESCEND && justWoke(guardian, DuneGuardianEntity.STATE_THRONE)) {
                start(mc, CutsceneKind.DUNE_GUARDIAN, guardian);
            }
        }
        for (com.marco.otherside.flesh.FleshAmalgamEntity flesh : mc.level.getEntitiesOfClass(com.marco.otherside.flesh.FleshAmalgamEntity.class, area)) {
            int state = flesh.phase();
            seen.put(flesh.getId(), state);
            if (state == com.marco.otherside.flesh.FleshAmalgamEntity.FEEDING && justWoke(flesh, com.marco.otherside.flesh.FleshAmalgamEntity.TANK)) {
                start(mc, CutsceneKind.FLESH_AMALGAM, flesh);
            }
        }
        LAST_STATE.clear();
        LAST_STATE.putAll(seen);
    }

    /**
     * Seen going from dormant to waking, or first seen already waking but only just loaded on this client
     * (woken in the same instant it came into view).
     */
    private static boolean justWoke(Entity boss, int dormantState) {
        int previous = LAST_STATE.getOrDefault(boss.getId(), -1);
        return previous == dormantState || (previous == -1 && boss.tickCount < 20);
    }

    private static void start(Minecraft mc, CutsceneKind next, LivingEntity boss) {
        if (kind != null || mc.player.isSpectator()
                || com.marco.otherside.magic.Bestiary.recent(com.marco.otherside.magic.Bestiary.clientCutscenes.get(next.id), mc.level.getGameTime())) {
            return; // a boss's cutscene waits 20 minutes before playing again
        }
        kind = next;
        bossId = boss.getId();
        age = 0;
        skipFade = -1;
        Vec3 toPlayer = mc.player.position().subtract(boss.position()).multiply(1.0D, 0.0D, 1.0D);
        baseAt = boss.position();
        if (next == CutsceneKind.DUNE_GUARDIAN) {
            toPlayer = Vec3.directionFromRotation(0.0F, boss.getYRot());
        }
        baseDir = toPlayer.lengthSqr() > 1.0E-4D ? toPlayer.normalize() : Vec3.directionFromRotation(0.0F, boss.getYRot());
        play(mc, net.minecraft.sounds.SoundEvents.ELYTRA_FLYING, 1.6F);
    }

    private static void stop() {
        if (kind != null) {
            // watched (or skipped): not again for 20 minutes; the server stops holding the boss for it
            Minecraft mc = Minecraft.getInstance();
            com.marco.otherside.magic.Bestiary.clientCutscenes.put(kind.id, mc.level == null ? 0L : mc.level.getGameTime());
            if (mc.getConnection() != null) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.magic.Bestiary.Watched(kind.id));
            }
        }
        pendingShot = null;
        kind = null;
        bossId = -1;
        age = 0;
        skipFade = -1;
    }

    private static void play(Minecraft mc, net.minecraft.sounds.SoundEvent sound, float pitch) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
    }

    // ---------------------------------------------------------------------
    // Camera
    // ---------------------------------------------------------------------

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == null || mc.level == null || mc.player == null) {
            return;
        }
        Entity boss = mc.level.getEntity(bossId);
        if (boss == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float t = progress(partial);
        float eyeYaw = event.getYaw();
        float eyePitch = event.getPitch();

        Vec3 focus = boss.getPosition(partial).add(0.0D, boss.getBbHeight() * kind.focusHeight, 0.0D);
        Vec3 shot;
        float roll;
        if (kind == CutsceneKind.DUNE_GUARDIAN) {
            Vec3[] made = duneShot(age + partial, boss.getPosition(partial));
            focus = made[0];
            shot = made[1];
            roll = (float) made[2].x;
        } else if (kind == CutsceneKind.FLESH_AMALGAM) {
            Vec3[] made = fleshShot(age + partial, boss.getPosition(partial));
            focus = made[0];
            shot = made[1];
            roll = (float) made[2].x;
        } else if (t < kind.cutAt) {
            // Shot 1: low, wide, slowly orbiting: the boss towers over the frame
            float k = ease(t / kind.cutAt);
            shot = orbit(focus, Mth.lerp(k, 38.0F, 12.0F), Mth.lerp(k, 10.0F, 7.0F) * kind.cameraDistance, Mth.lerp(k, -1.2F, -0.5F));
            roll = Mth.lerp(k, -5.0F, -2.0F);
        } else {
            // Shot 2: hard cut to a close push-in from the other side, for the title card
            float k = ease((t - kind.cutAt) / (1.0F - kind.cutAt));
            shot = orbit(focus, Mth.lerp(k, -24.0F, -32.0F), Mth.lerp(k, 4.8F, 3.6F) * kind.cameraDistance, Mth.lerp(k, 0.4F, 0.6F));
            roll = Mth.lerp(k, 2.0F, 0.0F);
        }
        shot = unobstructed(mc, focus, shot);
        Vec3 look = focus.subtract(shot);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);

        // Blend from / back to the player's own eyes (and out early if skipped)
        float blend = 1.0F;
        if (kind == CutsceneKind.DUNE_GUARDIAN && t < kind.returnAt) {
            blend = age + partial < DUNE_DARK ? 0.0F : 1.0F;
        } else if (t < BLEND_IN) {
            blend = ease(t / BLEND_IN);
        } else if (t > kind.returnAt) {
            blend = 1.0F - ease((t - kind.returnAt) / (1.0F - kind.returnAt));
        }
        blend *= skipFade(partial);

        // Impact shake when the boss breaks free / stands up, and on the cut
        float shake = shakeAt(age + partial, kind.impactTick, 10.0F, 1.6F) + shakeAt(age + partial, kind.duration * kind.cutAt, 6.0F, 0.8F);
        if (kind == CutsceneKind.DUNE_GUARDIAN) {
            shake += shakeAt(age + partial, DuneGuardianEntity.DESCEND_LEAP, 7.0F, 0.7F) + shakeAt(age + partial, DuneGuardianEntity.DESCEND_ROAR, 16.0F, 1.3F);
        } else if (kind == CutsceneKind.FLESH_AMALGAM) {
            float now = age + partial;
            for (int bite : com.marco.otherside.flesh.FleshAmalgamEntity.BITES) {
                shake += shakeAt(now, bite, 5.0F, 0.6F);
            }
            int burst = com.marco.otherside.flesh.FleshAmalgamEntity.BURST;
            shake += now > 56.0F && now < burst ? 0.7F * (now - 56.0F) / (burst - 56.0F) : 0.0F;
            shake += shakeAt(now, burst, 22.0F, 2.2F) + shakeAt(now, burst + 46.0F, 20.0F, 1.2F);
        }
        float sx = Mth.sin((age + partial) * 2.9F) * shake;
        float sy = Mth.cos((age + partial) * 3.7F) * shake;

        // Position is applied in onComputeFov: this event fires at the very start of Camera.setup,
        // which then moves the camera back to the player's eyes
        pendingShot = shot;
        pendingBlend = blend;
        event.setYaw(eyeYaw + Mth.wrapDegrees(yaw - eyeYaw) * blend + sx * blend);
        event.setPitch(Mth.lerp(blend, eyePitch, pitch) + sy * blend);
        event.setRoll(event.getRoll() + roll * blend);
    }

    /**
     * Fired by GameRenderer right after Camera.setup and before frustum culling and level rendering:
     * the moment to move the camera away from the player's eyes for the cinematic shot.
     */
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pendingShot != null && event.usedConfiguredFov()) {
            Camera camera = event.getCamera();
            Vec3 eye = camera.getPosition();
            camera.setPosition(eye.lerp(pendingShot, pendingBlend));
            if (pendingBlend > 0.02F) {
                camera.detached = true; // render the player's own body while the camera is away
            }
            pendingShot = null;
        }
        if (kind != null && event.usedConfiguredFov()) {
            float t = progress((float) event.getPartialTick());
            float zoom = kind == CutsceneKind.FLESH_AMALGAM ? fleshZoom(age + (float) event.getPartialTick()) : kind == CutsceneKind.DUNE_GUARDIAN ? duneZoom(age + (float) event.getPartialTick()) : t < kind.cutAt ? 1.0F : Mth.lerp(ease((t - kind.cutAt) / (1.0F - kind.cutAt)), 0.92F, 0.82F);
            float blend = t > kind.returnAt ? 1.0F - ease((t - kind.returnAt) / (1.0F - kind.returnAt)) : 1.0F;
            event.setFOV(event.getFOV() * Mth.lerp(blend, 1.0F, zoom));
        }
    }

    // --- The Dune Guardian's four shots

    private static final float DUNE_RISE = 34.0F;
    private static final float DUNE_FLIGHT = 68.0F;
    private static final float DUNE_TITLE = 100.0F;

    /**
     * What is looked at, from where, and the roll (x), {@code t} ticks into it: (1) her face, close, drifting in as her eyes
     * open; (2) from the foot of the steps, looking up, as she rises and her wings spread; (3) from the side of the hall,
     * following her leap, a little late; (4) low, where she landed, drawing back before her roar.
     */
    static Vec3[] duneShot(float t, Vec3 now) {
        Vec3 f = baseDir;
        Vec3 r = new Vec3(-f.z, 0.0D, f.x);
        if (t < DUNE_RISE) {
            float k = ease((t - DUNE_DARK) / (DUNE_RISE + 6.0F - DUNE_DARK));
            Vec3 face = baseAt.add(f.scale(0.12D)).add(0.0D, Mth.lerp(k, 1.12F, 1.24F), 0.0D);
            return new Vec3[]{face, baseAt.add(f.scale(Mth.lerp(k, 2.3F, 1.45F))).add(r.scale(Mth.lerp(k, 0.75F, 0.35F))).add(0.0D, Mth.lerp(k, 1.0F, 1.2F), 0.0D), new Vec3(Mth.lerp(k, 3.0F, 0.0F), 0.0D, 0.0D)};
        }
        if (t < DUNE_FLIGHT) {
            float k = ease((t - DUNE_RISE + 4.0F) / (DUNE_FLIGHT - DUNE_RISE + 8.0F));
            return new Vec3[]{now.add(0.0D, Mth.lerp(k, 1.2F, 1.5F), 0.0D), baseAt.add(f.scale(Mth.lerp(k, 6.6F, 5.4F))).add(r.scale(Mth.lerp(k, -2.6F, -1.2F))).add(0.0D, Mth.lerp(k, -1.7F, -1.1F), 0.0D), new Vec3(-2.5D, 0.0D, 0.0D)};
        }
        if (t < DUNE_TITLE) {
            float k = (t - DUNE_FLIGHT) / (DUNE_TITLE - DUNE_FLIGHT);
            Vec3 at = baseAt.add(f.scale(Mth.lerp(k, 9.0F, 12.0F))).add(r.scale(Mth.lerp(k, 10.5F, 8.0F))).add(0.0D, Mth.lerp(k, 0.2F, -1.4F), 0.0D);
            return new Vec3[]{now.add(0.0D, 1.0D, 0.0D), at, new Vec3(1.5D, 0.0D, 0.0D)};
        }
        float k = ease((t - DUNE_TITLE) / 34.0F);
        // (drawing back as she spreads her wings)
        return new Vec3[]{now.add(0.0D, Mth.lerp(k, 0.75F, 1.0F), 0.0D), now.add(f.scale(Mth.lerp(k, 2.6F, 4.4F))).add(r.scale(Mth.lerp(k, -1.7F, -0.7F))).add(0.0D, Mth.lerp(k, 0.35F, 0.55F), 0.0D),
                new Vec3(Mth.lerp(k, -4.0F, 0.0F), 0.0D, 0.0D)};
    }

    private static float duneZoom(float t) {
        if (t < DUNE_DARK) {
            return 1.0F;
        }
        if (t < DUNE_RISE) {
            return 0.72F;
        }
        if (t < DUNE_FLIGHT) {
            return 0.95F;
        }
        return t < DUNE_TITLE ? Mth.lerp(ease((t - DUNE_FLIGHT) / 26.0F), 0.9F, 0.58F) : 0.9F;
    }

    // --- The Flesh Amalgam's four (1.106.0)

    private static final float FLESH_NEAR = 24.0F;
    private static final float FLESH_LOW = 79.0F;
    private static final float FLESH_TITLE = 140.0F;

    /**
     * (1) The whole tank from the hall's floor, as the first cow goes; (2) up against the glass, creeping in while the rat eats and swells;
     * (3) low and far on the other side as it bursts and the heap stands up; (4) close, from under its teeth, for its name.
     */
    static Vec3[] fleshShot(float t, Vec3 now) {
        Vec3 f = baseDir;
        Vec3 r = new Vec3(-f.z, 0.0D, f.x);
        if (t < FLESH_NEAR) {
            float k = ease(t / (FLESH_NEAR + 10.0F));
            return new Vec3[]{baseAt.add(0.0D, 3.9D, 0.0D), baseAt.add(f.scale(Mth.lerp(k, 15.5F, 13.0F))).add(r.scale(Mth.lerp(k, 5.0F, 3.0F))).add(0.0D, Mth.lerp(k, 0.6F, 1.6F), 0.0D), new Vec3(-2.0D, 0.0D, 0.0D)};
        }
        if (t < FLESH_LOW) {
            float k = ease((t - FLESH_NEAR) / (FLESH_LOW - FLESH_NEAR));
            return new Vec3[]{baseAt.add(0.0D, Mth.lerp(k, 3.1F, 3.7F), 0.0D), baseAt.add(f.scale(Mth.lerp(k, 9.6F, 7.9F))).add(r.scale(Mth.lerp(k, -3.4F, -1.0F))).add(0.0D, Mth.lerp(k, 2.2F, 3.3F), 0.0D), new Vec3(Mth.lerp(k, 3.0F, -4.0F), 0.0D, 0.0D)};
        }
        Vec3 floor = new Vec3(baseAt.x, now.y, baseAt.z);
        if (t < FLESH_TITLE) {
            float k = ease((t - FLESH_LOW) / (FLESH_TITLE - FLESH_LOW));
            return new Vec3[]{floor.add(0.0D, Mth.lerp(k, 2.4F, 3.6F), 0.0D), floor.add(f.scale(Mth.lerp(k, 14.0F, 11.0F))).add(r.scale(Mth.lerp(k, -7.0F, -4.0F))).add(0.0D, Mth.lerp(k, 2.6F, 0.9F), 0.0D), new Vec3(Mth.lerp(k, -5.0F, -2.0F), 0.0D, 0.0D)};
        }
        float k = ease((t - FLESH_TITLE) / 40.0F);
        return new Vec3[]{now.add(0.0D, Mth.lerp(k, 4.0F, 4.3F), 0.0D), now.add(f.scale(Mth.lerp(k, 10.2F, 8.6F))).add(r.scale(Mth.lerp(k, 3.4F, 1.6F))).add(0.0D, Mth.lerp(k, 2.0F, 2.6F), 0.0D), new Vec3(Mth.lerp(k, 4.0F, 0.0F), 0.0D, 0.0D)};
    }

    private static float fleshZoom(float t) {
        if (t < FLESH_NEAR) {
            return 1.0F;
        }
        if (t < FLESH_LOW) {
            return Mth.lerp(ease((t - FLESH_NEAR) / (FLESH_LOW - FLESH_NEAR)), 1.0F, 0.82F);
        }
        return t < FLESH_TITLE ? 1.05F : 0.95F;
    }

    private static Vec3 orbit(Vec3 focus, float angleDeg, double distance, double height) {
        Vec3 dir = baseDir.yRot(angleDeg * Mth.DEG_TO_RAD);
        return focus.add(dir.scale(distance)).add(0.0D, height, 0.0D);
    }

    /** Pulls the camera in front of any wall between it and the boss. */
    private static Vec3 unobstructed(Minecraft mc, Vec3 focus, Vec3 wanted) {
        var hit = mc.level.clip(new ClipContext(focus, wanted, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS) {
            return wanted;
        }
        Vec3 back = focus.subtract(hit.getLocation());
        return hit.getLocation().add(back.normalize().scale(Math.min(0.4D, back.length())));
    }

    private static float shakeAt(float now, float at, float length, float strength) {
        float d = now - at;
        return d < 0.0F || d > length ? 0.0F : strength * (1.0F - d / length);
    }

    static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    // ---------------------------------------------------------------------
    // Locked controls and hidden HUD
    // ---------------------------------------------------------------------

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (kind != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (kind != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    public static void onPlayerTurn(CalculatePlayerTurnEvent event) {
        if (kind != null) {
            // Vanilla maps sensitivity s to (0.6 s + 0.2)^3: -1/3 makes mouse look exactly zero
            event.setMouseSensitivity(-1.0D / 3.0D);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (kind != null) {
            event.setCanceled(true);
        }
    }

    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (kind != null && !LAYER.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}
