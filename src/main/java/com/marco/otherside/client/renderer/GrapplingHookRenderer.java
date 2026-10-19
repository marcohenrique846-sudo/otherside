package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.GrapplingHookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Grappling Hook's hook: an iron hook (the tripwire hook's model) turned the way it flies, and the rope from it to
 * the hand holding the Grappling Hook: sagging while the hook flies, pulled taut once it has caught.
 */
public class GrapplingHookRenderer extends EntityRenderer<GrapplingHookEntity> {

    private static final ItemStack HOOK = new ItemStack(Items.TRIPWIRE_HOOK);
    private static final int ROPE = 0xFF5A4028;
    private final ItemRenderer items;

    public GrapplingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(GrapplingHookEntity hook, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Player owner = hook.playerOwner();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, hook.yRotO, hook.getYRot()) - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, hook.xRotO, hook.getXRot()) - 45.0F));
        pose.scale(1.2F, 1.2F, 1.2F);
        this.items.renderStatic(HOOK, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, hook.level(), hook.getId());
        pose.popPose();
        if (owner != null) {
            Vec3 hand = this.handPos(owner, partialTick);
            Vec3 at = hook.getPosition(partialTick);
            float dx = (float) (hand.x - at.x);
            float dy = (float) (hand.y - at.y);
            float dz = (float) (hand.z - at.z);
            float sag = hook.isCaught() ? 0.0F : 1.0F;
            VertexConsumer line = buffers.getBuffer(RenderType.lineStrip());
            PoseStack.Pose last = pose.last();
            for (int i = 0; i <= 16; i++) {
                rope(dx, dy, dz, sag, line, last, i / 16.0F, (i + 1) / 16.0F);
            }
        }
        super.render(hook, yaw, partialTick, pose, buffers, light);
    }

    /** One point of the rope, {@code t} of the way from the hook to the hand (a curve while it sags). */
    private static void rope(float x, float y, float z, float sag, VertexConsumer line, PoseStack.Pose pose, float t, float next) {
        float px = x * t;
        float py = y * ((t * t + t) * 0.5F * sag + t * (1.0F - sag));
        float pz = z * t;
        float nx = x * next - px;
        float ny = y * ((next * next + next) * 0.5F * sag + next * (1.0F - sag)) - py;
        float nz = z * next - pz;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1.0E-5F) {
            length = 1.0F;
        }
        line.addVertex(pose, px, py, pz).setColor(ROPE).setNormal(pose, nx / length, ny / length, nz / length);
    }

    /** Where the hand holding the Grappling Hook is (as the fishing line's renderer finds the rod). */
    private Vec3 handPos(Player player, float partialTick) {
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!player.getMainHandItem().is(OtherSide.GRAPPLING_HOOK.get())) {
            side = -side;
        }
        float swing = Mth.sin(Mth.sqrt(player.getAttackAnim(partialTick)) * Mth.PI);
        if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && player == Minecraft.getInstance().player) {
            double scale = 960.0D / this.entityRenderDispatcher.options.fov().get().intValue();
            Vec3 offset = this.entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.525F, -0.1F).scale(scale)
                    .yRot(swing * 0.5F).xRot(-swing * 0.7F);
            return player.getEyePosition(partialTick).add(offset);
        }
        float body = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(body);
        double cos = Mth.cos(body);
        float scale = player.getScale();
        double across = side * 0.35D * scale;
        double ahead = 0.8D * scale;
        float crouch = player.isCrouching() ? -0.1875F : 0.0F;
        return player.getEyePosition(partialTick).add(-cos * across - sin * ahead, crouch - 0.45D * scale, -sin * across + cos * ahead);
    }

    @Override
    public ResourceLocation getTextureLocation(GrapplingHookEntity hook) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
