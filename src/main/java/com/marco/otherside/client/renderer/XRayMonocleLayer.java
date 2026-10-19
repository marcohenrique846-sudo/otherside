package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.XRayClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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

/**
 * The worn X-Ray Vision on the player's head: half a pair of glasses. A dark metal frame round one purple lens over the
 * right eye, the stub of the broken bridge toward the nose, the temple arm running back over the right ear and a
 * purple gem on the frame. The lens glows faintly (strongly while revealing). Built in the head's space (pixels, y
 * down, the face at z = -4), just outside the hat layer; pushed further out over a helmet.
 */
public class XRayMonocleLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "xray_monocle"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/xray_monocle.png");

    private final ModelPart root;
    private final ModelPart lens;

    public XRayMonocleLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        this.root = root;
        this.lens = root.getChild("lens");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float z0 = -5.05F; // front of the frame
        float d = 0.45F;   // frame depth
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // square rim round the lens (the right eye: x -3.5..-0.5, y -5..-2)
                        .texOffs(0, 0).addBox(-4.0F, -5.5F, z0, 4.0F, 0.5F, d)
                        .texOffs(0, 2).addBox(-4.0F, -2.0F, z0, 4.0F, 0.5F, d)
                        .texOffs(0, 4).addBox(-4.0F, -5.0F, z0, 0.5F, 3.0F, d)
                        .texOffs(4, 4).addBox(-0.5F, -5.0F, z0, 0.5F, 3.0F, d)
                        // the broken bridge: a short stub toward the nose
                        .texOffs(8, 4).addBox(0.0F, -4.4F, z0 + 0.05F, 0.9F, 0.5F, 0.35F)
                        // hinge and temple arm back over the right ear
                        .texOffs(10, 0).addBox(-4.8F, -4.5F, z0, 0.8F, 0.9F, 0.6F)
                        .texOffs(0, 10).addBox(-4.75F, -4.25F, z0 + 0.4F, 0.2F, 0.45F, 6.6F),
                PartPose.ZERO);
        root.addOrReplaceChild("trim", CubeListBuilder.create()
                        // purple details: a gem on the rim's top corner and an inlay along the arm
                        .texOffs(16, 8).addBox(-4.3F, -5.85F, z0 - 0.15F, 0.9F, 0.9F, 0.7F)
                        .texOffs(16, 12).addBox(-4.8F, -4.12F, z0 + 1.2F, 0.06F, 0.2F, 4.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("lens", CubeListBuilder.create()
                        .texOffs(16, 0).addBox(-3.5F, -5.0F, z0 + 0.2F, 3.0F, 3.0F, 0.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        ModelPart part = event.getEntityModels().bakeLayer(LAYER_LOCATION);
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new XRayMonocleLayer(playerRenderer, part));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !Accessories.hasXRayMonocle(player)) {
            return;
        }
        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            // over a helmet: out in front of it, a little bigger
            poseStack.scale(1.15F, 1.15F, 1.15F);
            poseStack.translate(0.0F, 0.0F, -0.04F);
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        this.root.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), packedLight, overlay);
        // The lens glows: faintly at rest, pulsing bright while the wearer's vision reveals
        boolean revealing = player == Minecraft.getInstance().player && XRayClient.isRevealing();
        float glow = revealing ? 0.75F + 0.25F * Mth.sin(ageInTicks * 0.9F) : 0.3F;
        int c = (int) (glow * 255.0F);
        this.lens.render(poseStack, buffer.getBuffer(RenderType.eyes(TEXTURE)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | c << 16 | c << 8 | c);
        poseStack.popPose();
    }
}
