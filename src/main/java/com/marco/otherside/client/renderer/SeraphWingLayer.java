package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.SeraphWing;
import com.marco.otherside.client.accessory.SeraphWingClient;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.client.model.SeraphWingPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The worn Seraph Wing on a player's back (1.58.0; since 1.75.0 the armoured wing made in Blockbench, drawn from its meshes,
 * {@link BlockbenchMesh}, posed by {@link SeraphWingPose} from {@link SeraphWingClient.WingState}): the armour and
 * feathers, then what shines on them (the stones, the ring of light, the long feathers' ends), brighter in a power, with a
 * fainter, larger copy of the light round it then. It follows the body (crouching, the glide pose); for the crown it grows
 * huge for a moment.
 */
public class SeraphWingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/seraph_wing.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/seraph_wing_glow.png");
    /** A pixel of its model on a player, in blocks: the wings spread some four blocks from tip to tip. */
    public static final float PIXEL = 0.85F / 16.0F;
    /** Never less block light than this on it, and its faces lit mostly as if they looked at the sky. */
    private static final int OWN_LIGHT = 9;
    private static final float SOFT_SHADE = 0.65F;

    public SeraphWingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new SeraphWingLayer(playerRenderer));
            }
        }
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !SeraphWing.worn(player)) {
            return;
        }
        BlockbenchMesh mesh = BlockbenchMesh.get(SeraphWingPose.MESH);
        if (mesh == null) {
            return;
        }
        float[] p = SeraphWingClient.state(player).pose(partialTick);
        Matrix4f[] mats = mesh.matrices(SeraphWingPose.pose(mesh, p[0], p[1], p[2], p[5], p[6], p[7], p[8], ageInTicks));
        stack.pushPose();
        this.getParentModel().body.translateAndRotate(stack);
        // between the shoulder blades, a little off the back
        stack.translate(0.0D, 0.3D, 0.13D);
        // (the model's own space is y up; a player's parts are drawn y down and mirrored)
        float size = PIXEL * p[3];
        stack.scale(-size, -size, size);
        // 1.62.0: where the feather tips really are this frame, so the trails leave from them
        SeraphWingClient.recordMarks(player, marks(mesh, mats, stack), partialTick);
        mesh.draw(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), mats, null, false,
                LightTexture.pack(Math.max(LightTexture.block(packedLight), OWN_LIGHT), LightTexture.sky(packedLight)),
                OverlayTexture.NO_OVERLAY, -1, SOFT_SHADE);
        if (!com.marco.otherside.client.CinematicShader.irisShadowPass()) {
            float breathe = 0.04F * Mth.sin(ageInTicks * 0.13F);
            mesh.draw(stack, buffers.getBuffer(RenderType.eyes(GLOW)), mats, null, true, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, gray(0.5F + p[4] * 0.6F + breathe), 0.0F);
            float halo = Mth.clamp((p[4] - 0.45F) / 0.45F, 0.0F, 1.0F);
            if (halo > 0.02F) {
                stack.scale(1.07F, 1.07F, 1.3F);
                mesh.draw(stack, buffers.getBuffer(RenderType.eyes(GLOW)), mats, null, true, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, gray(halo * 0.6F), 0.0F);
            }
        }
        stack.popPose();
    }

    /**
     * Where the wing is right now, in the space of {@code stack}: for each side the tips of the three marked feathers
     * ("marca_*"), then the clasp between them. The trails start exactly there.
     */
    private static Vec3[] marks(BlockbenchMesh mesh, Matrix4f[] mats, PoseStack stack) {
        Vec3[] out = new Vec3[7];
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 3; k++) {
                out[side * 3 + k] = point(mesh, mats, stack, "marca_" + SeraphWingPose.SIDES[side] + "_" + k);
            }
        }
        out[6] = point(mesh, mats, stack, "centro");
        return out;
    }

    private static Vec3 point(BlockbenchMesh mesh, Matrix4f[] mats, PoseStack stack, String name) {
        int i = mesh.bone(name);
        if (i < 0) {
            return Vec3.ZERO;
        }
        BlockbenchMesh.Bone bone = mesh.bones.get(i);
        Vector3f p = mats[i].transformPosition(new Vector3f(bone.px(), bone.py(), bone.pz()));
        stack.last().pose().transformPosition(p);
        return new Vec3(p.x, p.y, p.z);
    }

    private static int gray(float level) {
        int v = (int) (255.0F * Mth.clamp(level, 0.0F, 1.0F));
        return FastColor.ARGB32.color(255, v, v, v);
    }
}
