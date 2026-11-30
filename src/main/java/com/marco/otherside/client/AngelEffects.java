package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.AngelBurst;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.74.0: the Little Angel's wind and golden light ({@link AngelBurst}): rings running out over the ground and through the
 * air, streaks of wind flung outward, a column of light, a yellow flash over the screen and a shake of the camera, as
 * strong as the moment (its arrival most of all).
 */
public final class AngelEffects {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "angel_flash");

    /** How one kind of burst looks: ticks, how far the rings run, how many streaks, the column's height, flash and shake. */
    public record Look(int ticks, float reach, int rings, int streaks, float column, float flash, float shake) {
    }

    public static Look look(int kind) {
        return switch (kind) {
            case AngelBurst.ARRIVAL -> new Look(34, 24.0F, 4, 150, 46.0F, 0.55F, 2.6F);
            case AngelBurst.SLAM -> new Look(20, 16.0F, 2, 60, 14.0F, 0.2F, 1.8F);
            case AngelBurst.GUST -> new Look(22, 13.0F, 2, 70, 0.0F, 0.08F, 0.9F);
            case AngelBurst.DEATH -> new Look(40, 26.0F, 4, 110, 56.0F, 0.6F, 2.0F);
            default -> new Look(9, 6.0F, 1, 18, 0.0F, 0.0F, 0.5F);
        };
    }

    private static final class Active {
        final Vec3 pos;
        final Look look;
        final long seed;
        int age;

        Active(Vec3 pos, Look look, long seed) {
            this.pos = pos;
            this.look = look;
            this.seed = seed;
        }
    }

    private static final List<Active> ACTIVE = new ArrayList<>();

    private AngelEffects() {
    }

    public static void start(AngelBurst burst) {
        ACTIVE.add(new Active(burst.pos(), look(burst.kind()), RandomSource.create().nextLong()));
    }

    public static boolean isActive() {
        return !ACTIVE.isEmpty();
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE.clear();
        } else if (!mc.isPaused()) {
            ACTIVE.removeIf(a -> ++a.age >= a.look.ticks());
        }
    }

    /** How much of a burst one at {@code from} feels: all of it within 12 blocks, none past 56. */
    private static float felt(Active a, Vec3 from) {
        return Mth.clamp((56.0F - (float) from.distanceTo(a.pos)) / 44.0F, 0.0F, 1.0F);
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        float partial = (float) event.getPartialTick();
        Vec3 eye = event.getCamera().getPosition();
        for (Active a : ACTIVE) {
            float t = a.age + partial;
            float k = Math.max(0.0F, 1.0F - t / 14.0F);
            float strength = a.look.shake() * k * k * felt(a, eye);
            event.setYaw(event.getYaw() + Mth.sin(t * 3.1F) * strength);
            event.setPitch(event.getPitch() + Mth.cos(t * 4.3F) * strength * 0.8F);
            event.setRoll(event.getRoll() + Mth.sin(t * 2.3F) * strength * 0.5F);
        }
    }

    /** The yellow flash over the screen. */
    public static void renderFlash(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (ACTIVE.isEmpty() || mc.player == null) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float flash = 0.0F;
        for (Active a : ACTIVE) {
            float t = a.age + partial;
            float k = Math.max(0.0F, 1.0F - t / 16.0F) * Mth.clamp(t / 1.5F, 0.0F, 1.0F);
            flash = Math.max(flash, a.look.flash() * k * k * felt(a, mc.gameRenderer.getMainCamera().getPosition()));
        }
        if (flash > 0.01F) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (int) (flash * 255.0F) << 24 | 0xFFDD7A);
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack stack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        for (Active a : ACTIVE) {
            stack.pushPose();
            stack.translate(a.pos.x - camera.x, a.pos.y - camera.y, a.pos.z - camera.z);
            draw(out, stack.last().pose(), a.look, a.age + partial, a.seed);
            stack.popPose();
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(VertexConsumer out, Matrix4f pose, Look look, float t, long seed) {
        float life = Mth.clamp(t / look.ticks(), 0.0F, 1.0F);
        // the rings: fast out, slowing, each a little behind the one before, over the ground and one or two in the air
        for (int ring = 0; ring < look.rings(); ring++) {
            float k = (t - ring * 3.0F) / (look.ticks() - ring * 3.0F);
            if (k <= 0.0F || k >= 1.0F) {
                continue;
            }
            float out3 = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
            float radius = look.reach() * out3 * (1.0F - ring * 0.12F);
            float width = 0.5F + look.reach() * 0.09F * (1.0F - k);
            float y = ring % 2 == 0 ? 0.25F + ring * 0.2F : 2.2F + ring * 0.6F;
            float alpha = 0.65F * (1.0F - k) * (1.0F - k);
            int sides = 56;
            for (int i = 0; i < sides; i++) {
                float a0 = Mth.TWO_PI * i / sides;
                float a1 = Mth.TWO_PI * (i + 1) / sides;
                quad(out, pose, Mth.cos(a0) * (radius - width), y, Mth.sin(a0) * (radius - width), 0.0F,
                        Mth.cos(a0) * radius, y + 0.15F, Mth.sin(a0) * radius, alpha,
                        Mth.cos(a1) * radius, y + 0.15F, Mth.sin(a1) * radius, alpha,
                        Mth.cos(a1) * (radius - width), y, Mth.sin(a1) * (radius - width), 0.0F, 1.0F, 0.84F, 0.36F);
            }
        }
        // the wind: thin streaks flung outward at every height, curving a little round
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < look.streaks(); i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float height = 0.3F + random.nextFloat() * random.nextFloat() * 9.0F;
            float speed = 0.55F + random.nextFloat() * 0.75F;
            float delay = random.nextFloat() * 6.0F;
            float length = 1.2F + random.nextFloat() * 3.4F;
            float k = (t - delay) / (look.ticks() - delay);
            if (k <= 0.0F || k >= 1.0F) {
                continue;
            }
            float head = 1.0F + look.reach() * speed * (1.0F - (1.0F - k) * (1.0F - k));
            float tail = Math.max(0.5F, head - length * (1.0F - k * 0.6F));
            float swirl = 0.5F * k;
            float x0 = Mth.cos(angle + swirl * 0.6F) * tail, z0 = Mth.sin(angle + swirl * 0.6F) * tail;
            float x1 = Mth.cos(angle + swirl) * head, z1 = Mth.sin(angle + swirl) * head;
            float thick = 0.05F + random.nextFloat() * 0.09F;
            float alpha = 0.7F * (1.0F - k);
            quad(out, pose, x0, height - thick * 0.3F, z0, 0.0F, x1, height - thick, z1, alpha,
                    x1, height + thick, z1, alpha, x0, height + thick * 0.3F, z0, 0.0F, 1.0F, 0.94F, 0.72F);
        }
        // the column of light
        if (look.column() > 0.0F) {
            float fade = (1.0F - life) * (1.0F - life);
            for (int shell = 0; shell < 2; shell++) {
                float radius = (1.2F + shell * 2.4F) + life * (3.0F + shell * 4.0F);
                float alpha = fade * (shell == 0 ? 0.55F : 0.22F);
                int sides = 20;
                for (int i = 0; i < sides; i++) {
                    float a0 = Mth.TWO_PI * i / sides + t * 0.06F;
                    float a1 = a0 + Mth.TWO_PI / sides;
                    quad(out, pose, Mth.cos(a0) * radius, 0.0F, Mth.sin(a0) * radius, alpha,
                            Mth.cos(a1) * radius, 0.0F, Mth.sin(a1) * radius, alpha,
                            Mth.cos(a1) * radius * 0.7F, look.column(), Mth.sin(a1) * radius * 0.7F, 0.0F,
                            Mth.cos(a0) * radius * 0.7F, look.column(), Mth.sin(a0) * radius * 0.7F, 0.0F, 1.0F, 0.82F, 0.34F);
                }
            }
        }
    }

    /** A quad with an alpha per corner, seen from both sides. */
    private static void quad(VertexConsumer out, Matrix4f pose, float ax, float ay, float az, float aa, float bx, float by,
                             float bz, float ba, float cx, float cy, float cz, float ca, float dx, float dy, float dz, float da,
                             float r, float g, float b) {
        out.addVertex(pose, ax, ay, az).setColor(r, g, b, aa);
        out.addVertex(pose, bx, by, bz).setColor(r, g, b, ba);
        out.addVertex(pose, cx, cy, cz).setColor(r, g, b, ca);
        out.addVertex(pose, dx, dy, dz).setColor(r, g, b, da);
        out.addVertex(pose, dx, dy, dz).setColor(r, g, b, da);
        out.addVertex(pose, cx, cy, cz).setColor(r, g, b, ca);
        out.addVertex(pose, bx, by, bz).setColor(r, g, b, ba);
        out.addVertex(pose, ax, ay, az).setColor(r, g, b, aa);
    }
}
