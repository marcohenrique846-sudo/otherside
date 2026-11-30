package com.marco.otherside.client;

import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.world.AngelFx;
import com.marco.otherside.world.AngelParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 1.75.0: the Little Angel's spells drawn on the client ({@link AngelFx}, and the beam of light told by the entity itself):
 * lasers with a white heart in golden light, flying spears and feathers, circles that call beams from the sky, sweeping
 * walls of light, halos that fire, cracks that erupt, streaks where it vanishes, light drawn in and bursts. All of it is
 * added light ({@link RenderType#lightning}); the harm is the server's. It also drags the local player into the
 * singularity (a player's own game moves them).
 */
public final class AngelSpells {

    private static final float[] WHITE = {1.0F, 0.98F, 0.92F};
    private static final float[] GOLD = {1.0F, 0.78F, 0.28F};
    private static final float[] PALE = {1.0F, 0.92F, 0.6F};
    private static final float[] EMBER = {1.0F, 0.5F, 0.15F};
    private static final float[] SKY = {0.55F, 0.8F, 1.0F};

    /** A spell being drawn. */
    private static final class Spell {
        final AngelFx fx;
        final long seed;
        int age;
        int life;
        /** Spears and feathers: where they are, and whether they have struck. */
        Vec3 pos;
        Vec3 end;
        boolean struck;

        Spell(AngelFx fx, int life) {
            this.fx = fx;
            this.life = life;
            this.seed = RandomSource.create().nextLong();
            this.pos = fx.a();
        }
    }

    private static final List<Spell> SPELLS = new ArrayList<>();
    private static int ticks;

    private AngelSpells() {
    }

    public static void init() {
        AngelFx.client = fx -> Minecraft.getInstance().execute(() -> start(fx));
    }

    /** How many spells are being drawn (the demo and tests). */
    public static int active() {
        return SPELLS.size();
    }

    public static void start(AngelFx fx) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || SPELLS.size() > 256) {
            return;
        }
        int life = switch (fx.kind()) {
            case AngelFx.SPEAR, AngelFx.FEATHER -> fx.ticks() + 8;
            case AngelFx.STRIKE -> fx.ticks() + 14;
            case AngelFx.SWEEP -> fx.ticks() + 4;
            case AngelFx.RING -> (int) (fx.value() / 0.55F) + 4;
            case AngelFx.LANCE -> fx.ticks() + 10;
            case AngelFx.SIGIL -> fx.ticks() + 6;
            case AngelFx.FISSURE -> fx.ticks() + 16;
            case AngelFx.NOVA -> 24;
            default -> Math.max(1, fx.ticks());
        };
        Spell spell = new Spell(fx, life);
        if (fx.kind() == AngelFx.SPEAR || fx.kind() == AngelFx.FEATHER) {
            Vec3 far = fx.a().add(fx.b().scale(fx.ticks()));
            Entity camera = Minecraft.getInstance().getCameraEntity();
            if (camera != null) {
                var hit = level.clip(new ClipContext(fx.a(), far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, camera));
                spell.end = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
            } else {
                spell.end = far;
            }
        }
        SPELLS.add(spell);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SPELLS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        for (Iterator<Spell> it = SPELLS.iterator(); it.hasNext(); ) {
            Spell s = it.next();
            if (++s.age >= s.life) {
                it.remove();
                continue;
            }
            tick(mc.level, mc.player, s);
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LittleAngelEntity angel && angel.isBeaming() && angel.isAlive()) {
                Vec3 end = angel.getBeamEnd();
                RandomSource random = mc.level.getRandom();
                for (int i = 0; i < 3; i++) {
                    mc.level.addParticle(AngelParticles.HOLY_SPARK.get(), end.x, end.y + 0.1D, end.z, (random.nextDouble() - 0.5D) * 0.5D,
                            random.nextDouble() * 0.35D, (random.nextDouble() - 0.5D) * 0.5D);
                }
            }
        }
    }

    private static void tick(ClientLevel level, LocalPlayer player, Spell s) {
        AngelFx fx = s.fx;
        RandomSource random = level.getRandom();
        switch (fx.kind()) {
            case AngelFx.SPEAR, AngelFx.FEATHER -> {
                if (s.struck) {
                    return;
                }
                Vec3 next = s.pos.add(fx.b());
                boolean stop = s.end.subtract(fx.a()).lengthSqr() <= next.subtract(fx.a()).lengthSqr();
                if (stop) {
                    next = s.end;
                }
                if (player != null && !player.isSpectator()) {
                    AABB box = player.getBoundingBox().inflate(0.6D);
                    var hit = box.clip(s.pos, next);
                    if (hit.isPresent()) {
                        next = hit.get();
                        stop = true;
                    }
                }
                s.pos = next;
                if (fx.kind() == AngelFx.FEATHER && random.nextInt(3) == 0) {
                    level.addParticle(AngelParticles.ANGEL_FEATHER.get(), next.x, next.y, next.z, 0.0D, 0.0D, 0.0D);
                } else if (random.nextInt(2) == 0) {
                    level.addParticle(AngelParticles.HOLY_SPARK.get(), next.x, next.y, next.z, 0.0D, 0.0D, 0.0D);
                }
                if (stop) {
                    s.struck = true;
                    s.life = s.age + 8;
                    for (int i = 0; i < 12; i++) {
                        level.addParticle(AngelParticles.HOLY_SPARK.get(), next.x, next.y, next.z, (random.nextDouble() - 0.5D) * 0.6D,
                                (random.nextDouble() - 0.3D) * 0.5D, (random.nextDouble() - 0.5D) * 0.6D);
                    }
                }
            }
            case AngelFx.STRIKE -> {
                if (s.age == fx.ticks()) {
                    for (int i = 0; i < 18; i++) {
                        double a = random.nextDouble() * Math.PI * 2.0D;
                        level.addParticle(AngelParticles.HOLY_SPARK.get(), fx.a().x, fx.a().y + 0.2D, fx.a().z, Math.cos(a) * 0.35D,
                                random.nextDouble() * 0.4D, Math.sin(a) * 0.35D);
                    }
                } else if (s.age < fx.ticks() && s.age % 3 == 0) {
                    level.addParticle(AngelParticles.LIGHT_RUNE.get(), fx.a().x + (random.nextDouble() - 0.5D) * 2.4D, fx.a().y + 0.1D,
                            fx.a().z + (random.nextDouble() - 0.5D) * 2.4D, 0.0D, 0.05D, 0.0D);
                }
            }
            case AngelFx.FISSURE -> {
                if (s.age == fx.ticks()) {
                    double dx = Math.cos(fx.value());
                    double dz = Math.sin(fx.value());
                    for (double d = 1.5D; d <= fx.b().x; d += 1.1D) {
                        level.addParticle(AngelParticles.HOLY_SPARK.get(), fx.a().x + dx * d, fx.a().y + 0.2D, fx.a().z + dz * d,
                                (random.nextDouble() - 0.5D) * 0.15D, 0.25D + random.nextDouble() * 0.35D, (random.nextDouble() - 0.5D) * 0.15D);
                    }
                }
            }
            case AngelFx.PULL -> {
                float reach = Math.max(6.0F, fx.value());
                for (int i = 0; i < 4; i++) {
                    Vec3 from = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D).normalize()
                            .scale(reach * (0.35D + random.nextDouble() * 0.5D));
                    Vec3 v = from.scale(-0.085D);
                    level.addParticle(i == 0 ? AngelParticles.LIGHT_RUNE.get() : AngelParticles.HOLY_SPARK.get(), fx.a().x + from.x,
                            fx.a().y + from.y, fx.a().z + from.z, v.x, v.y, v.z);
                }
                // the drag, on this player's own movement (stronger the nearer the end)
                if (fx.value() > 0.0F && player != null && !player.isSpectator() && !player.getAbilities().instabuild) {
                    Vec3 to = fx.a().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
                    double d = to.length();
                    if (d > 2.5D && d < fx.value()) {
                        double force = 0.035D + 0.055D * s.age / s.life;
                        player.setDeltaMovement(player.getDeltaMovement().add(to.scale(force / d)));
                    }
                }
            }
            case AngelFx.NOVA -> {
                if (s.age == 1) {
                    for (int i = 0; i < 60; i++) {
                        Vec3 v = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D).normalize()
                                .scale(0.5D + random.nextDouble() * 0.7D);
                        level.addParticle(i % 3 == 0 ? AngelParticles.ANGEL_FEATHER.get() : AngelParticles.HOLY_SPARK.get(), fx.a().x, fx.a().y,
                                fx.a().z, v.x, v.y, v.z);
                    }
                }
            }
            default -> {
            }
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        List<LittleAngelEntity> beaming = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LittleAngelEntity angel && angel.isAlive()
                    && (angel.isBeaming() || angel.getAttackState() == LittleAngelEntity.STATE_RAY)) {
                beaming.add(angel);
            }
        }
        if (SPELLS.isEmpty() && beaming.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Brush b = new Brush(buffers.getBuffer(RenderType.lightning()), pose.last().pose(), camera,
                new Vec3(event.getCamera().getLeftVector()), new Vec3(event.getCamera().getUpVector()));
        for (LittleAngelEntity angel : beaming) {
            ray(b, angel, partial);
        }
        for (Spell s : SPELLS) {
            draw(b, s, s.age + partial);
        }
        buffers.endBatch(RenderType.lightning());
    }

    // ---------------------------------------------------------------------
    // The spells
    // ---------------------------------------------------------------------

    /** Its beam: light gathering before its chest, then the laser to where the server says it ends. */
    private static void ray(Brush b, LittleAngelEntity angel, float partial) {
        float age = angel.getStateAge(angel.tickCount + partial);
        Vec3 position = angel.getPosition(partial);
        Vec3 origin = angel.rayOrigin(position, Mth.rotLerp(partial, angel.yBodyRotO, angel.yBodyRot));
        float time = angel.tickCount + partial;
        if (!angel.isBeaming()) {
            if (age < LittleAngelEntity.RAY_FIRE) {
                float k = Mth.clamp(age / LittleAngelEntity.RAY_FIRE, 0.0F, 1.0F);
                b.glow(origin, 0.3F + 1.1F * k, PALE, 0.9F * k);
                b.glow(origin, 0.15F + 0.5F * k, WHITE, k);
                for (int i = 0; i < 3; i++) {
                    float r = (1.0F - ((time * 0.06F + i / 3.0F) % 1.0F)) * 3.2F;
                    Vec3 dir = Vec3.directionFromRotation(0.0F, angel.yBodyRot);
                    b.ring(origin, dir, r, 0.06F, GOLD, 0.7F * k * (1.0F - r / 3.4F), time * 0.1F);
                }
            }
            return;
        }
        Vec3 end = angel.getBeamEnd();
        float power = Mth.clamp((age - LittleAngelEntity.RAY_FIRE) / 3.0F, 0.0F, 1.0F)
                * Mth.clamp((LittleAngelEntity.RAY_END - age) / 4.0F, 0.0F, 1.0F);
        power = Math.max(power, 0.15F);
        float pulse = 1.0F + 0.12F * Mth.sin(time * 1.7F);
        float[] outer = angel.isWrathful() ? EMBER : GOLD;
        b.beam(origin, end, 1.25F * power * pulse, outer, 0.28F);
        b.beam(origin, end, 0.62F * power * pulse, outer, 0.62F);
        b.beam(origin, end, 0.26F * power, WHITE, 1.0F);
        // two threads of light winding round it, and rings running along it
        Vec3 along = end.subtract(origin);
        double length = along.length();
        if (length > 0.5D) {
            Vec3 dir = along.scale(1.0D / length);
            Vec3 u = side(dir);
            Vec3 v = dir.cross(u).normalize();
            for (int strand = 0; strand < 2; strand++) {
                Vec3 prev = null;
                for (double d = 0.0D; d <= length; d += 0.8D) {
                    double a = d * 0.9D - time * 0.8D + strand * Math.PI;
                    Vec3 p = origin.add(dir.scale(d)).add(u.scale(Math.cos(a) * 0.85D * power)).add(v.scale(Math.sin(a) * 0.85D * power));
                    if (prev != null) {
                        b.beam(prev, p, 0.07F, PALE, 0.7F);
                    }
                    prev = p;
                }
            }
            for (double d = (time * 1.4D) % 5.0D; d < length; d += 5.0D) {
                b.ring(origin.add(dir.scale(d)), dir, 1.0F * power, 0.05F, PALE, 0.55F, 0.0F);
            }
        }
        b.glow(origin, 1.5F * power * pulse, PALE, 0.85F);
        b.glow(end, 1.9F * power * pulse, outer, 0.8F);
        b.glow(end, 0.8F * power, WHITE, 1.0F);
    }

    private static void draw(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        switch (fx.kind()) {
            case AngelFx.SPEAR, AngelFx.FEATHER -> bolt(b, s, t);
            case AngelFx.STRIKE -> strike(b, s, t);
            case AngelFx.SWEEP -> sweep(b, s, t);
            case AngelFx.RING -> wall(b, fx, t);
            case AngelFx.LANCE -> lance(b, fx, t);
            case AngelFx.SIGIL -> sigil(b, fx, t, s.life);
            case AngelFx.FISSURE -> fissure(b, s, t);
            case AngelFx.DASH -> dash(b, s, t);
            case AngelFx.PULL -> pull(b, fx, t, s.life);
            case AngelFx.NOVA -> nova(b, s, t);
            default -> {
            }
        }
    }

    private static void bolt(Brush b, Spell s, float t) {
        boolean feather = s.fx.kind() == AngelFx.FEATHER;
        Vec3 v = s.fx.b();
        if (s.struck) {
            float k = Mth.clamp((s.life - t) / 8.0F, 0.0F, 1.0F);
            b.glow(s.pos, 0.4F + (1.0F - k) * 1.3F, feather ? SKY : GOLD, 0.8F * k);
            return;
        }
        // between the last tick's place and the next
        Vec3 head = s.pos.add(v.scale(t - s.age));
        if (head.distanceToSqr(s.fx.a()) > s.end.distanceToSqr(s.fx.a())) {
            head = s.end;
        }
        Vec3 dir = v.normalize();
        double back = Math.min(head.distanceTo(s.fx.a()), feather ? 3.0D : 5.5D);
        Vec3 tail = head.subtract(dir.scale(back));
        float[] c = feather ? SKY : GOLD;
        b.taper(tail, head, 0.0F, feather ? 0.28F : 0.22F, c, 0.0F, 0.75F);
        float length = feather ? 0.75F : 1.5F;
        float width = feather ? 0.3F : 0.17F;
        Vec3 tip = head.add(dir.scale(length * 0.6D));
        Vec3 base = head.subtract(dir.scale(length));
        b.diamond(base, head, tip, width * 2.2F, c, 0.5F);
        b.diamond(base, head, tip, width, WHITE, 1.0F);
        b.glow(head, feather ? 0.45F : 0.6F, c, 0.6F);
        if (!feather) {
            // the spear's cross-guard of light
            Vec3 u = side(dir);
            b.beam(head.subtract(u.scale(0.45D)).subtract(dir.scale(0.4D)), head.add(u.scale(0.45D)).subtract(dir.scale(0.4D)), 0.05F, PALE, 0.9F);
        }
    }

    private static void strike(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        Vec3 at = fx.a().add(0.0D, 0.06D, 0.0D);
        float warn = fx.ticks();
        if (t < warn) {
            float k = t / warn;
            Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
            b.ring(at, up, 1.6F, 0.07F, GOLD, 0.35F + 0.55F * k, t * 0.12F);
            b.ring(at, up, 1.6F * (1.0F - k) + 0.15F, 0.06F, PALE, 0.9F, -t * 0.2F);
            b.star(at, up, 1.35F, 4, t * 0.1F, 0.045F, PALE, 0.35F + 0.5F * k);
            b.beam(at, at.add(0.0D, 30.0D, 0.0D), 0.03F + 0.05F * k * k, PALE, 0.25F + 0.4F * k);
        } else {
            float k = Mth.clamp(1.0F - (t - warn) / 13.0F, 0.0F, 1.0F);
            Vec3 top = at.add(0.0D, 42.0D, 0.0D);
            b.beam(at, top, 1.7F * k, GOLD, 0.35F * k);
            b.beam(at, top, 0.85F * k, GOLD, 0.8F * k);
            b.beam(at, top, 0.32F * k, WHITE, k);
            b.ring(at, new Vec3(0.0D, 1.0D, 0.0D), 0.6F + (1.0F - k) * 3.0F, 0.25F * k, PALE, 0.9F * k, 0.0F);
            b.glow(at.add(0.0D, 0.3D, 0.0D), 2.2F * k, GOLD, 0.7F * k);
        }
    }

    private static void sweep(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        if (t > fx.ticks()) {
            return;
        }
        double reach = fx.b().x;
        boolean live = t >= LittleAngelEntity.JUDGMENT_START;
        float fade = Mth.clamp((fx.ticks() - t) / 6.0F, 0.0F, 1.0F);
        Vec3 center = fx.a();
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        b.ring(center.add(0.0D, 0.08D, 0.0D), up, 1.4F, 0.09F, GOLD, 0.8F * fade, t * 0.15F);
        b.star(center.add(0.0D, 0.09D, 0.0D), up, 1.25F, 6, -t * 0.1F, 0.04F, PALE, 0.7F * fade);
        b.beam(center, center.add(0.0D, 5.0D, 0.0D), 0.2F, PALE, 0.5F * fade);
        for (int beam = 0; beam < 2; beam++) {
            double a = LittleAngelEntity.beamAngle(fx.value(), t) + beam * Math.PI;
            Vec3 dir = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
            Vec3 from = center.add(dir.scale(1.0D)).add(0.0D, 0.4D, 0.0D);
            Vec3 to = center.add(dir.scale(reach)).add(0.0D, 0.4D, 0.0D);
            if (!live) {
                float k = t / LittleAngelEntity.JUDGMENT_START;
                b.beam(from, to, 0.04F + 0.05F * k, PALE, 0.3F + 0.4F * k);
                continue;
            }
            b.beam(from, to, 0.75F, GOLD, 0.4F * fade);
            b.beam(from, to, 0.34F, GOLD, 0.85F * fade);
            b.beam(from, to, 0.13F, WHITE, fade);
            // a low wall of light under the beam, and the afterglow of where it has just been
            b.quad(from.add(0.0D, -0.35D, 0.0D), to.add(0.0D, -0.35D, 0.0D), to.add(0.0D, 0.6D, 0.0D), from.add(0.0D, 0.6D, 0.0D), GOLD,
                    0.55F * fade, 0.55F * fade, 0.0F, 0.0F);
            double before = LittleAngelEntity.beamAngle(fx.value(), t - 5.0F) + beam * Math.PI;
            Vec3 old = center.add(Math.cos(before) * reach, 0.1D, Math.sin(before) * reach);
            Vec3 now = center.add(dir.scale(reach)).add(0.0D, 0.1D, 0.0D);
            b.quad(center.add(0.0D, 0.1D, 0.0D), now, old, center.add(0.0D, 0.1D, 0.0D), GOLD, 0.2F * fade, 0.24F * fade, 0.0F, 0.06F * fade);
            b.glow(to, 0.9F, PALE, 0.8F * fade);
        }
    }

    private static void wall(Brush b, AngelFx fx, float t) {
        float radius = 0.5F + 0.55F * t;
        if (radius > fx.value() + 0.5F) {
            return;
        }
        float fade = Mth.clamp((fx.value() - radius) / 5.0F, 0.0F, 1.0F);
        b.band(fx.a(), radius, 0.0F, 1.5F, GOLD, 0.8F * fade, 0.0F);
        b.band(fx.a(), radius - 0.35F, 0.0F, 0.8F, WHITE, 0.75F * fade, 0.0F);
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        b.ring(fx.a().add(0.0D, 0.1D, 0.0D), up, radius, 0.22F, PALE, 0.95F * fade, 0.0F);
        b.ring(fx.a().add(0.0D, 0.07D, 0.0D), up, Math.max(0.2F, radius - 1.4F), 0.12F, GOLD, 0.5F * fade, 0.0F);
    }

    private static void lance(Brush b, AngelFx fx, float t) {
        float warn = fx.ticks();
        if (t < warn) {
            float k = t / warn;
            float blink = t > warn - 5.0F ? 0.6F + 0.4F * Mth.sin(t * 3.0F) : 1.0F;
            b.beam(fx.a(), fx.b(), 0.025F + 0.04F * k, PALE, (0.25F + 0.5F * k) * blink);
            b.glow(fx.a(), 0.25F + 0.75F * k, GOLD, 0.9F * k);
        } else {
            float k = Mth.clamp(1.0F - (t - warn) / 9.0F, 0.0F, 1.0F);
            b.beam(fx.a(), fx.b(), 0.9F * k, GOLD, 0.4F * k);
            b.beam(fx.a(), fx.b(), 0.45F * k, GOLD, 0.85F * k);
            b.beam(fx.a(), fx.b(), 0.17F * k, WHITE, k);
            b.glow(fx.a(), 1.1F * k, PALE, k);
            b.glow(fx.b(), 1.4F * k, GOLD, 0.9F * k);
        }
    }

    private static void sigil(Brush b, AngelFx fx, float t, int life) {
        float open = backOut(Mth.clamp(t / 7.0F, 0.0F, 1.0F));
        float fade = Mth.clamp((life - t) / 8.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        Vec3 n = fx.b().normalize();
        float spin = t * 0.09F * (((int) fx.value()) % 2 == 0 ? 1.0F : -1.0F);
        float r = 1.15F * open;
        b.ring(fx.a(), n, r, 0.08F, GOLD, 0.95F * fade, spin);
        b.ring(fx.a(), n, r * 0.7F, 0.04F, PALE, 0.8F * fade, -spin);
        b.star(fx.a(), n, r * 0.68F, 3 + ((int) fx.value()) % 3 * 1, spin * 1.4F, 0.035F, PALE, 0.75F * fade);
        for (int i = 0; i < 12; i++) {
            float a = -spin * 1.6F + i * Mth.TWO_PI / 12.0F;
            Vec3 u = side(n);
            Vec3 v = n.cross(u).normalize();
            Vec3 d = u.scale(Mth.cos(a)).add(v.scale(Mth.sin(a)));
            b.beam(fx.a().add(d.scale(r * 1.1D)), fx.a().add(d.scale(r * 1.32D)), 0.035F, PALE, 0.8F * fade);
        }
        b.glow(fx.a(), 0.45F * open, WHITE, 0.55F * fade);
    }

    private static void fissure(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        double dx = Math.cos(fx.value());
        double dz = Math.sin(fx.value());
        double length = fx.b().x;
        Vec3 center = fx.a().add(0.0D, 0.08D, 0.0D);
        float warn = fx.ticks();
        // the crack runs out along the ground, jagged
        double reach = length * Mth.clamp(t / (warn * 0.75F), 0.0F, 1.0F);
        float after = Mth.clamp(1.0F - (t - warn) / 15.0F, 0.0F, 1.0F);
        RandomSource random = RandomSource.create(s.seed);
        Vec3 across = new Vec3(-dz, 0.0D, dx);
        Vec3 prev = center;
        for (double d = 1.0D; d <= length; d += 1.0D) {
            double jag = (random.nextDouble() - 0.5D) * 0.55D;
            if (d > reach) {
                break;
            }
            Vec3 next = center.add(dx * d, 0.0D, dz * d).add(across.scale(jag));
            b.flat(prev, next, 0.2F, GOLD, 0.85F * (t < warn ? 1.0F : after));
            b.flat(prev.add(0.0D, 0.01D, 0.0D), next.add(0.0D, 0.01D, 0.0D), 0.06F, WHITE, t < warn ? 1.0F : after);
            if (t >= warn && after > 0.0F) {
                // erupting: a blade of light standing up out of this length of the crack, the far ones a moment later
                float rise = Mth.clamp((t - warn - (float) d * 0.12F) / 2.0F, 0.0F, 1.0F);
                double height = (3.2D + random.nextDouble() * 1.8D) * rise * (0.4D + 0.6D * after);
                if (rise > 0.0F) {
                    b.quad(prev, next, next.add(0.0D, height, 0.0D), prev.add(0.0D, height * 0.8D, 0.0D), GOLD, 0.85F * after, 0.85F * after,
                            0.0F, 0.0F);
                    Vec3 mid = prev.add(next).scale(0.5D);
                    b.beam(mid, mid.add(0.0D, height * 0.85D, 0.0D), 0.2F * after, WHITE, 0.8F * after);
                }
            }
            prev = next;
        }
        if (t < warn) {
            b.flat(center, center.add(dx * length, 0.0D, dz * length), 0.75F, GOLD, 0.12F + 0.2F * t / warn);
        }
    }

    private static void dash(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        float k = Mth.clamp(1.0F - t / s.life, 0.0F, 1.0F);
        b.beam(fx.a(), fx.b(), 1.1F * k, GOLD, 0.45F * k);
        b.beam(fx.a(), fx.b(), 0.3F * k, WHITE, 0.9F * k);
        RandomSource random = RandomSource.create(s.seed);
        for (int i = 0; i < 14; i++) {
            Vec3 off = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D).scale(3.0D);
            double from = random.nextDouble() * 0.7D;
            Vec3 a = fx.a().lerp(fx.b(), from).add(off);
            Vec3 c = fx.a().lerp(fx.b(), from + 0.3D).add(off);
            b.beam(a, c, 0.04F, PALE, 0.8F * k);
        }
        b.glow(fx.a(), 2.0F * k, PALE, 0.7F * k);
        b.glow(fx.b(), 2.6F * (1.0F - k) + 0.4F, GOLD, 0.6F * k);
    }

    private static void pull(Brush b, AngelFx fx, float t, int life) {
        float k = Mth.clamp(t / life, 0.0F, 1.0F);
        float reach = Math.max(6.0F, fx.value());
        b.glow(fx.a(), 0.4F + 1.5F * k, PALE, 0.45F + 0.4F * k);
        b.glow(fx.a(), 0.2F + 0.55F * k, WHITE, 0.9F);
        for (int i = 0; i < 4; i++) {
            float p = (t * 0.05F + i * 0.25F) % 1.0F;
            float r = reach * (1.0F - p) * 0.8F + 0.4F;
            Vec3 n = new Vec3(Math.sin(i * 1.9D + t * 0.03D) * 0.5D, 1.0D, Math.cos(i * 1.3D + t * 0.02D) * 0.5D).normalize();
            b.ring(fx.a(), n, r, 0.05F + 0.06F * p, i % 2 == 0 ? GOLD : PALE, 0.65F * p, t * 0.08F);
            if (fx.value() > 0.0F) {
                // and over the ground, to show how far it reaches
                b.ring(fx.a().add(0.0D, -2.85D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), fx.value() * (1.0F - p) + 0.5F, 0.07F, GOLD, 0.5F * p, 0.0F);
            }
        }
    }

    private static void nova(Brush b, Spell s, float t) {
        AngelFx fx = s.fx;
        float k = Mth.clamp(t / 14.0F, 0.0F, 1.0F);
        float out = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
        float fade = Mth.clamp((s.life - t) / 14.0F, 0.0F, 1.0F);
        float r = fx.value() * out;
        b.glow(fx.a(), r * 0.75F, GOLD, 0.2F * fade * fade);
        b.glow(fx.a(), 1.6F + r * 0.1F, WHITE, 0.65F * fade * fade * (1.0F - k * 0.7F));
        Vec3[] normals = {new Vec3(0.0D, 1.0D, 0.0D), new Vec3(1.0D, 0.35D, 0.0D).normalize(), new Vec3(0.0D, 0.35D, 1.0D).normalize(),
                new Vec3(0.7D, 0.6D, -0.7D).normalize()};
        for (int i = 0; i < normals.length; i++) {
            b.ring(fx.a(), normals[i], r * (1.0F - i * 0.06F), 0.35F * fade + 0.03F, i % 2 == 0 ? PALE : GOLD, 0.85F * fade, t * 0.05F);
        }
        RandomSource random = RandomSource.create(s.seed);
        for (int i = 0; i < 40; i++) {
            Vec3 dir = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D).normalize();
            double far = r * (0.7D + random.nextDouble() * 0.5D);
            b.taper(fx.a().add(dir.scale(far * 0.55D)), fx.a().add(dir.scale(far)), 0.0F, 0.12F * fade, PALE, 0.0F, 0.85F * fade);
        }
    }

    private static Vec3 side(Vec3 dir) {
        Vec3 u = Math.abs(dir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
        return u.normalize();
    }

    /** Over its target and back: 0 → 1 → a little past → 1. */
    private static float backOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        float s = 1.7F;
        return x * x * ((s + 1.0F) * x + s) + 1.0F;
    }

    // ---------------------------------------------------------------------
    // Drawing: added light, seen from both sides; every place in the world, drawn relative to the camera
    // ---------------------------------------------------------------------

    private record Brush(VertexConsumer out, Matrix4f pose, Vec3 camera, Vec3 left, Vec3 up) {

        void vertex(Vec3 p, float[] c, float a) {
            this.out.addVertex(this.pose, (float) (p.x - this.camera.x), (float) (p.y - this.camera.y), (float) (p.z - this.camera.z))
                    .setColor(c[0], c[1], c[2], Mth.clamp(a, 0.0F, 1.0F));
        }

        /** Four corners, each with its own alpha. */
        void quad(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float[] c, float a0, float a1, float a2, float a3) {
            vertex(p0, c, a0);
            vertex(p1, c, a1);
            vertex(p2, c, a2);
            vertex(p3, c, a3);
            vertex(p3, c, a3);
            vertex(p2, c, a2);
            vertex(p1, c, a1);
            vertex(p0, c, a0);
        }

        /** A strip from {@code a} to {@code b} turned to the camera: bright along the middle, fading to its edges. */
        void beam(Vec3 a, Vec3 b, float width, float[] c, float alpha) {
            taper(a, b, width, width, c, alpha, alpha);
        }

        /** As a beam, but its width and light change from one end to the other. */
        void taper(Vec3 a, Vec3 b, float wa, float wb, float[] c, float aa, float ab) {
            Vec3 along = b.subtract(a);
            if (along.lengthSqr() < 1.0E-6D) {
                return;
            }
            // (turned to the camera from the point of the strip nearest it, so long beams keep their width)
            double k = Mth.clamp(this.camera.subtract(a).dot(along) / along.lengthSqr(), 0.0D, 1.0D);
            Vec3 side = along.cross(a.add(along.scale(k)).subtract(this.camera));
            if (side.lengthSqr() < 1.0E-8D) {
                return;
            }
            side = side.normalize();
            Vec3 sa = side.scale(wa);
            Vec3 sb = side.scale(wb);
            quad(a, b, b.add(sb), a.add(sa), c, aa, ab, 0.0F, 0.0F);
            quad(a, b, b.subtract(sb), a.subtract(sa), c, aa, ab, 0.0F, 0.0F);
        }

        /** A flat strip on a level surface. */
        void flat(Vec3 a, Vec3 b, float width, float[] c, float alpha) {
            Vec3 along = b.subtract(a);
            if (along.lengthSqr() < 1.0E-6D) {
                return;
            }
            Vec3 side = new Vec3(-along.z, 0.0D, along.x).normalize().scale(width);
            quad(a, b, b.add(side), a.add(side), c, alpha, alpha, 0.0F, 0.0F);
            quad(a, b, b.subtract(side), a.subtract(side), c, alpha, alpha, 0.0F, 0.0F);
        }

        /** A pointed shape from {@code base} through {@code middle} (its widest) to {@code tip}, turned to the camera. */
        void diamond(Vec3 base, Vec3 middle, Vec3 tip, float width, float[] c, float alpha) {
            Vec3 side = tip.subtract(base).cross(middle.subtract(this.camera));
            if (side.lengthSqr() < 1.0E-8D) {
                return;
            }
            side = side.normalize().scale(width);
            quad(base, middle.add(side), tip, middle, c, 0.0F, alpha * 0.4F, alpha, alpha);
            quad(base, middle.subtract(side), tip, middle, c, 0.0F, alpha * 0.4F, alpha, alpha);
        }

        /** A soft round light facing the camera. */
        void glow(Vec3 at, float radius, float[] c, float alpha) {
            if (radius <= 0.0F || alpha <= 0.0F) {
                return;
            }
            int sides = 16;
            for (int i = 0; i < sides; i++) {
                float a0 = Mth.TWO_PI * i / sides;
                float a1 = Mth.TWO_PI * (i + 1) / sides;
                Vec3 d0 = this.left.scale(Mth.cos(a0)).add(this.up.scale(Mth.sin(a0)));
                Vec3 d1 = this.left.scale(Mth.cos(a1)).add(this.up.scale(Mth.sin(a1)));
                Vec3 m0 = at.add(d0.scale(radius * 0.4D));
                Vec3 m1 = at.add(d1.scale(radius * 0.4D));
                quad(at, m0, m1, at, c, alpha, alpha * 0.5F, alpha * 0.5F, alpha);
                quad(m0, at.add(d0.scale(radius)), at.add(d1.scale(radius)), m1, c, alpha * 0.5F, 0.0F, 0.0F, alpha * 0.5F);
            }
        }

        /** A ring round {@code at}, facing along {@code normal}. */
        void ring(Vec3 at, Vec3 normal, float radius, float width, float[] c, float alpha, float spin) {
            if (radius <= 0.0F || alpha <= 0.0F) {
                return;
            }
            Vec3 u = side(normal);
            Vec3 v = normal.cross(u).normalize();
            int sides = Math.max(28, Math.min(96, (int) (radius * 9.0F)));
            for (int i = 0; i < sides; i++) {
                float a0 = spin + Mth.TWO_PI * i / sides;
                float a1 = spin + Mth.TWO_PI * (i + 1) / sides;
                Vec3 d0 = u.scale(Mth.cos(a0)).add(v.scale(Mth.sin(a0)));
                Vec3 d1 = u.scale(Mth.cos(a1)).add(v.scale(Mth.sin(a1)));
                Vec3 m0 = at.add(d0.scale(radius));
                Vec3 m1 = at.add(d1.scale(radius));
                quad(m0, at.add(d0.scale(radius + width)), at.add(d1.scale(radius + width)), m1, c, alpha, 0.0F, 0.0F, alpha);
                quad(m0, at.add(d0.scale(radius - width)), at.add(d1.scale(radius - width)), m1, c, alpha, 0.0F, 0.0F, alpha);
            }
        }

        /** A star of lines inside a circle, {@code points} twice over. */
        void star(Vec3 at, Vec3 normal, float radius, int points, float spin, float width, float[] c, float alpha) {
            Vec3 u = side(normal);
            Vec3 v = normal.cross(u).normalize();
            int n = points * 2;
            for (int i = 0; i < n; i++) {
                float a0 = spin + Mth.TWO_PI * i / n;
                float a1 = spin + Mth.TWO_PI * (i + Math.max(2, points - 1)) / n;
                Vec3 p = at.add(u.scale(Mth.cos(a0) * radius)).add(v.scale(Mth.sin(a0) * radius));
                Vec3 q = at.add(u.scale(Mth.cos(a1) * radius)).add(v.scale(Mth.sin(a1) * radius));
                Vec3 side = q.subtract(p).cross(normal);
                if (side.lengthSqr() < 1.0E-8D) {
                    continue;
                }
                side = side.normalize().scale(width);
                quad(p.add(side), q.add(side), q.subtract(side), p.subtract(side), c, alpha, alpha, alpha, alpha);
            }
        }

        /** An upright band of light round {@code at}, from {@code low} to {@code high} over it. */
        void band(Vec3 at, float radius, float low, float high, float[] c, float aLow, float aHigh) {
            if (radius <= 0.0F) {
                return;
            }
            int sides = Math.max(32, Math.min(96, (int) (radius * 7.0F)));
            for (int i = 0; i < sides; i++) {
                float a0 = Mth.TWO_PI * i / sides;
                float a1 = Mth.TWO_PI * (i + 1) / sides;
                Vec3 p0 = at.add(Mth.cos(a0) * radius, 0.0D, Mth.sin(a0) * radius);
                Vec3 p1 = at.add(Mth.cos(a1) * radius, 0.0D, Mth.sin(a1) * radius);
                quad(p0.add(0.0D, low, 0.0D), p1.add(0.0D, low, 0.0D), p1.add(0.0D, high, 0.0D), p0.add(0.0D, high, 0.0D), c, aLow, aLow,
                        aHigh, aHigh);
            }
        }
    }
}
