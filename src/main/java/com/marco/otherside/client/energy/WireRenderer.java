package com.marco.otherside.client.energy;

import com.marco.otherside.OtherSide;
import com.marco.otherside.energy.LowVoltageWireItem;
import com.marco.otherside.energy.WireConnectorBlock;
import com.marco.otherside.energy.WireConnectorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The wires hung between Wire Connectors: each a dark rubber cord sagging between the two insulators like a power line
 * (deeper the longer it is), drawn by the connector at the lower position of the two. While a player holds a spool with
 * a first end chosen, a wire also hangs from that connector to where they look ({@link #onRenderStage}), red if it
 * would be too long.
 */
public class WireRenderer implements BlockEntityRenderer<WireConnectorBlockEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/low_voltage_cable.png");
    /** Half the cord's thickness. */
    private static final float HALF = 0.035F;

    public WireRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** How far below the straight line the middle of a wire {@code length} blocks long hangs. */
    public static double sag(double length) {
        return 0.08D + length * 0.045D;
    }

    @Override
    public void render(WireConnectorBlockEntity connector, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Level level = connector.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = connector.getBlockPos();
        Vec3 origin = Vec3.atLowerCornerOf(pos);
        Vec3 from = WireConnectorBlock.tip(pos, connector.getBlockState());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (BlockPos other : connector.links()) {
            if (other.asLong() < pos.asLong() && level.isLoaded(other)) {
                continue; // drawn by the other end
            }
            BlockState state = level.getBlockState(other);
            Vec3 to = WireConnectorBlock.tip(other, state);
            draw(buffer, pose, level, origin, from, to, 255, 255, 255);
        }
    }

    /** A wire from {@code from} to {@code to} (world positions; {@code pose} is at {@code origin}), tinted. */
    static void draw(VertexConsumer buffer, PoseStack pose, Level level, Vec3 origin, Vec3 from, Vec3 to, int r, int g, int b) {
        double length = from.distanceTo(to);
        double sag = sag(length);
        int segments = Math.max(6, Math.min(48, (int) (length * 2.0D)));
        Vec3 previous = from;
        double run = 0.0D;
        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            Vec3 point = from.lerp(to, t).subtract(0.0D, sag * 4.0D * t * (1.0D - t), 0.0D);
            double step = point.distanceTo(previous);
            segment(buffer, pose, level, origin, previous, point, (float) run, (float) (run + step), r, g, b);
            run += step;
            previous = point;
        }
    }

    /** One straight piece of the cord: a square tube from {@code a} to {@code b}. */
    private static void segment(VertexConsumer buffer, PoseStack pose, Level level, Vec3 origin, Vec3 a, Vec3 b, float u0, float u1,
                                int r, int g, int bl) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-6D) {
            return;
        }
        along = along.normalize();
        Vec3 side = along.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-4D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize().scale(HALF);
        Vec3 up = side.cross(along).normalize().scale(HALF);
        Vec3[] corners = {side.add(up), up.subtract(side), side.scale(-1.0D).subtract(up), side.subtract(up)};
        int lightA = LevelRenderer.getLightColor(level, BlockPos.containing(a));
        int lightB = LevelRenderer.getLightColor(level, BlockPos.containing(b));
        PoseStack.Pose last = pose.last();
        Vec3 pa = a.subtract(origin), pb = b.subtract(origin);
        for (int f = 0; f < 4; f++) {
            Vec3 c0 = corners[f], c1 = corners[(f + 1) % 4];
            Vec3 n = c0.add(c1).normalize();
            float v0 = f * 0.25F, v1 = v0 + 0.25F;
            vertex(buffer, last, pa.add(c0), u0, v0, lightA, n, r, g, bl);
            vertex(buffer, last, pb.add(c0), u1, v0, lightB, n, r, g, bl);
            vertex(buffer, last, pb.add(c1), u1, v1, lightB, n, r, g, bl);
            vertex(buffer, last, pa.add(c1), u0, v1, lightA, n, r, g, bl);
        }
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, float u, float v, int light, Vec3 normal, int r, int g, int b) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(r, g, b, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    @Override
    public boolean shouldRenderOffScreen(WireConnectorBlockEntity connector) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /** Big enough for its wires, so they are not hidden while the connector itself is out of view. */
    @Override
    public AABB getRenderBoundingBox(WireConnectorBlockEntity connector) {
        AABB box = new AABB(connector.getBlockPos());
        for (BlockPos other : connector.links()) {
            box = box.minmax(new AABB(other));
        }
        return box.expandTowards(0.0D, -sag(WireConnectorBlockEntity.MAX_LENGTH) - 0.5D, 0.0D);
    }

    /** The wire being strung: from its first end to where the player looks. */
    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.player == null) {
            return;
        }
        BlockPos start = null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof LowVoltageWireItem && start == null) {
                start = LowVoltageWireItem.start(stack, mc.level);
            }
        }
        if (start == null || !mc.level.isLoaded(start)) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = mc.player.getEyePosition(partialTick);
        Vec3 end = eye.add(mc.player.getViewVector(partialTick).scale(2.0D)).subtract(0.0D, 0.4D, 0.0D);
        BlockPos target = null;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof WireConnectorBlock) {
                target = hit.getBlockPos();
                end = WireConnectorBlock.tip(target, state);
            }
        }
        Vec3 from = WireConnectorBlock.tip(start, mc.level.getBlockState(start));
        boolean tooLong = target != null ? WireConnectorBlockEntity.length(start, target) > WireConnectorBlockEntity.MAX_LENGTH
                : from.distanceTo(end) > WireConnectorBlockEntity.MAX_LENGTH;
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if (tooLong) {
            draw(buffer, event.getPoseStack(), mc.level, camera, from, end, 255, 70, 60);
        } else {
            draw(buffer, event.getPoseStack(), mc.level, camera, from, end, 255, 255, 255);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
    }
}
