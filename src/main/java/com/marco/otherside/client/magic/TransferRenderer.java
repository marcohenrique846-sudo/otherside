package com.marco.otherside.client.magic;

import com.marco.otherside.magic.UtilitySpells;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Item Transfer seen by those around ({@link UtilitySpells.Moved}): the items leave the first container one after the
 * other, popping out of its open lid, fly across in an arc, spinning, with a trail of gold, and drop into the second.
 */
public final class TransferRenderer {

    /** Ticks between two items leaving. */
    private static final int STAGGER = 2;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.75F, 0.35F), 0.6F);

    private record Flight(Vec3 from, Vec3 to, ItemStack stack, long start, int fly, float spin) {
        /** How far along (0 to 1) at {@code time}; below 0: not yet off, above 1: arrived. */
        float along(float time) {
            return (time - this.start) / this.fly;
        }

        Vec3 at(float t) {
            double height = 1.0D + this.from.distanceTo(this.to) * 0.18D;
            return this.from.lerp(this.to, t).add(0.0D, height * 4.0D * t * (1.0D - t), 0.0D);
        }
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();

    private TransferRenderer() {
    }

    public static void init() {
        UtilitySpells.clientMoved = TransferRenderer::moved;
    }

    private static void moved(UtilitySpells.Moved moved) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        Vec3 from = top(moved.from());
        Vec3 to = top(moved.to());
        for (int i = 0; i < moved.items().size(); i++) {
            FLIGHTS.add(new Flight(from, to, new ItemStack(moved.items().get(i)), now + (long) i * STAGGER, moved.fly(),
                    mc.level.random.nextFloat() * 360.0F));
        }
    }

    /** Just over the middle of the block at {@code pos}: where the items leave and land. */
    private static Vec3 top(BlockPos pos) {
        return Vec3.atCenterOf(pos).add(0.0D, 0.55D, 0.0D);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FLIGHTS.clear();
            return;
        }
        long now = mc.level.getGameTime();
        FLIGHTS.removeIf(f -> f.along(now) > 1.0F);
        if (mc.isPaused()) {
            return;
        }
        for (Flight f : FLIGHTS) {
            float t = f.along(now);
            if (t < 0.0F) {
                continue;
            }
            Vec3 p = f.at(t);
            mc.level.addParticle(GOLD, p.x, p.y, p.z, 0.0D, 0.0D, 0.0D);
            if (t > 0.9F) {
                mc.level.addParticle(ParticleTypes.ENCHANT, f.to().x, f.to().y, f.to().z, 0.0D, 0.1D, 0.0D);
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
            if (t < 0.0F || t > 1.0F) {
                continue;
            }
            Vec3 p = f.at(t);
            // grows out of the first container, shrinks into the second
            float size = 0.45F * Mth.clamp(Math.min(t / 0.15F, (1.0F - t) / 0.15F), 0.0F, 1.0F);
            if (size <= 0.01F) {
                continue;
            }
            pose.pushPose();
            pose.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(f.spin() + time * 18.0F));
            pose.scale(size, size, size);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(p));
            mc.getItemRenderer().renderStatic(f.stack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
