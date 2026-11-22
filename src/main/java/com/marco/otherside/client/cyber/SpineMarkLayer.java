package com.marco.otherside.client.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.cyber.Cyber;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * The Neural Accelerator's mark (1.44.0, shown or hidden at the Surgery Table): a spine of dark metal down the
 * player's back, four segments with bolts at the sides and a green light in each, and thin seams across the skin
 * around it, like plates under it. Hidden under a chestplate. While the accelerator runs the lights burn brighter and
 * pulse one after another, down the spine.
 */
public class SpineMarkLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation METAL = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/cyber_spine.png");
    private static final ResourceLocation SEAMS = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/cyber_spine_seams.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_glow.png");
    private static final float PX = 1.0F / 16.0F;
    private static final int SEGMENTS = 4;

    public SpineMarkLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new SpineMarkLayer(playerRenderer));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Cyber.Sync state = CyberClient.stateOf(player);
        if (state == null || !state.spine() || player.isInvisible() || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        // the seams on the skin
        this.getParentModel().body.render(pose, buffers.getBuffer(RenderType.entityTranslucent(SEAMS)), light, overlay);
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        VertexConsumer metal = buffers.getBuffer(RenderType.entityCutoutNoCull(METAL));
        // the plug at the nape, under the hair
        box(pose, metal, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F, 3.0F, light, 0xFFFFFF, 255);
        for (int i = 0; i < SEGMENTS; i++) {
            float y0 = 1.2F + i * 2.6F;
            box(pose, metal, -1.3F, y0, 2.0F, 1.3F, y0 + 2.1F, 3.3F, light, 0xFFFFFF, 255);
            // the bolts at its sides
            box(pose, metal, -2.2F, y0 + 0.6F, 2.0F, -1.3F, y0 + 1.5F, 2.8F, light, 0xB8C0C8, 255);
            box(pose, metal, 1.3F, y0 + 0.6F, 2.0F, 2.2F, y0 + 1.5F, 2.8F, light, 0xB8C0C8, 255);
        }
        // the tail at the small of the back
        box(pose, metal, -0.7F, 11.6F, 2.0F, 0.7F, 12.0F, 2.8F, light, 0xFFFFFF, 255);
        // the lights: dim at rest; running, a pulse runs down the spine
        boolean running = Cyber.accelerating(player);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        for (int i = 0; i < SEGMENTS; i++) {
            float y0 = 1.2F + i * 2.6F;
            float pulse = running ? 0.55F + 0.45F * Mth.sin(ageInTicks * 0.6F - i * 1.1F) : 0.35F + 0.08F * Mth.sin(ageInTicks * 0.08F + i);
            int a = (int) (Mth.clamp(pulse, 0.0F, 1.0F) * 255.0F);
            box(pose, glow, -0.7F, y0 + 1.25F, 3.3F, 0.7F, y0 + 1.75F, 3.4F, 0xF000F0, 0x50FF60, a);
        }
        pose.popPose();
    }

    /** A cuboid in pixels with the whole texture on each face, tinted. */
    private static void box(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light, int rgb, int alpha) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int r = rgb >> 16 & 255;
        int g = rgb >> 8 & 255;
        int b = rgb & 255;
        x0 *= PX;
        y0 *= PX;
        z0 *= PX;
        x1 *= PX;
        y1 *= PX;
        z1 *= PX;
        face(vc, last, m, r, g, b, alpha, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(vc, last, m, r, g, b, alpha, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(vc, last, m, r, g, b, alpha, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(vc, last, m, r, g, b, alpha, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
    }

    private static void face(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, int r, int g, int b, int a, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
    }
}
