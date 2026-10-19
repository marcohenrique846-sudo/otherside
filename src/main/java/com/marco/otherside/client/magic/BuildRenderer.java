package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Building;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Building spell seen by those around ({@link Building.Built}): the blocks leave the caster one after the other,
 * small and spinning, fly up in an arc with a green sparkle, grow to full size as they come and settle straight into
 * their place, where the real block appears.
 */
public final class BuildRenderer {

    /** Ticks a block that landed is still drawn while the real one has not shown up yet. */
    private static final int WAIT = 10;
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.5F, 0.95F, 0.65F), 0.7F);

    private record Flight(Vec3 from, BlockPos pos, BlockState state, long start, int fly, float spin) {
        /** How far along (0 to 1) at {@code time}; below 0: not yet off, above 1: landed. */
        float along(float time) {
            return (time - this.start) / this.fly;
        }

        Vec3 at(float t) {
            Vec3 to = Vec3.atCenterOf(this.pos);
            double height = 1.0D + this.from.distanceTo(to) * 0.15D;
            return this.from.lerp(to, t).add(0.0D, height * 4.0D * t * (1.0D - t), 0.0D);
        }
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();

    private BuildRenderer() {
    }

    public static void init() {
        Building.client = BuildRenderer::built;
    }

    private static void built(Building.Built built) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        BlockState state = Block.stateById(built.state());
        for (int i = 0; i < built.positions().size(); i++) {
            BlockPos pos = built.positions().get(i);
            FLIGHTS.add(new Flight(built.from(), pos, state, now + i / built.perTick(), Building.flightTicks(built.from(), pos),
                    mc.level.random.nextFloat() * 360.0F));
        }
    }

    /** Whether the real block is in place (or the flight waited long enough for it). */
    private static boolean done(Minecraft mc, Flight f, long now) {
        float t = f.along(now);
        return t >= 1.0F && (mc.level.getBlockState(f.pos()) == f.state() || now > f.start() + f.fly() + WAIT);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FLIGHTS.clear();
            return;
        }
        long now = mc.level.getGameTime();
        FLIGHTS.removeIf(f -> done(mc, f, now));
        if (mc.isPaused()) {
            return;
        }
        for (Flight f : FLIGHTS) {
            float t = f.along(now);
            if (t < 0.0F || t > 1.0F) {
                continue;
            }
            Vec3 p = f.at(t);
            mc.level.addParticle(GREEN, p.x, p.y, p.z, 0.0D, 0.0D, 0.0D);
            if (t == 0.0F) {
                mc.level.addParticle(ParticleTypes.ENCHANT, f.from().x, f.from().y, f.from().z, 0.0D, 0.1D, 0.0D);
            }
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || FLIGHTS.isEmpty()) {
            return;
        }
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Flight f : FLIGHTS) {
            float t = f.along(time);
            if (t < 0.0F) {
                continue;
            }
            boolean landed = t >= 1.0F;
            if (landed && mc.level.getBlockState(f.pos()) == f.state()) {
                continue;
            }
            float k = Math.min(t, 1.0F);
            Vec3 p = f.at(k);
            // small and spinning as it leaves, full size and square as it lands
            float size = landed ? 1.0F : 0.3F + 0.7F * k * k;
            float spin = (1.0F - k) * (1.0F - k);
            pose.pushPose();
            pose.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees((f.spin() + time * 25.0F) * spin));
            pose.mulPose(Axis.XP.rotationDegrees((f.spin() * 0.5F + time * 17.0F) * spin));
            pose.scale(size, size, size);
            pose.translate(-0.5D, -0.5D, -0.5D);
            int light = LevelRenderer.getLightColor(mc.level, f.pos().above());
            mc.getBlockRenderer().renderSingleBlock(f.state(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
