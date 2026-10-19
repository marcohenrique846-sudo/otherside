package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.SpiritClient;
import com.mojang.blaze3d.vertex.PoseStack;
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
 * The worn Ethereal Goggles on the player's head: a leather strap round the head, two round brass-rimmed frames over
 * the eyes with pale blue glass, a bridge between them. The glass glows faintly, stronger in the Spirit Dimension.
 * Built in the head's space (pixels, y down, the face at z = -4), just outside the hat layer; pushed out over a helmet.
 */
public class EtherealGogglesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ethereal_goggles"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/ethereal_goggles.png");

    private final ModelPart root;
    private final ModelPart lenses;

    public EtherealGogglesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        this.root = root;
        this.lenses = root.getChild("lenses");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float z0 = -5.1F; // front of the frames
        root.addOrReplaceChild("strap", CubeListBuilder.create()
                        // round the head at eye level, just outside the hat layer
                        .texOffs(0, 0).addBox(-4.7F, -4.6F, -4.7F, 9.4F, 1.4F, 9.4F),
                PartPose.ZERO);
        CubeListBuilder frames = CubeListBuilder.create();
        for (float cx : new float[]{-2.0F, 2.0F}) {
            frames.texOffs(0, 12).addBox(cx - 1.8F, -5.6F, z0, 3.6F, 0.5F, 0.7F)   // rim top
                    .texOffs(0, 12).addBox(cx - 1.8F, -2.7F, z0, 3.6F, 0.5F, 0.7F) // rim bottom
                    .texOffs(0, 12).addBox(cx - 1.8F, -5.1F, z0, 0.5F, 2.4F, 0.7F) // rim sides
                    .texOffs(0, 12).addBox(cx + 1.3F, -5.1F, z0, 0.5F, 2.4F, 0.7F);
        }
        frames.texOffs(0, 12).addBox(-0.2F, -4.4F, z0 + 0.1F, 0.4F, 0.5F, 0.5F); // bridge
        root.addOrReplaceChild("frames", frames, PartPose.ZERO);
        root.addOrReplaceChild("lenses", CubeListBuilder.create()
                        .texOffs(20, 12).addBox(-3.3F, -5.1F, z0 + 0.3F, 2.6F, 2.4F, 0.0F)
                        .texOffs(20, 12).addBox(0.7F, -5.1F, z0 + 0.3F, 2.6F, 2.4F, 0.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @SuppressWarnings("unchecked")
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        ModelPart part = event.getEntityModels().bakeLayer(LAYER_LOCATION);
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
                var playerRenderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                playerRenderer.addLayer(new EtherealGogglesLayer(playerRenderer, part));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !Accessories.hasEtherealGoggles(player)) {
            return;
        }
        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            poseStack.scale(1.15F, 1.15F, 1.15F); // over a helmet
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        this.root.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), packedLight, overlay);
        float glow = SpiritClient.inSpirit() ? 0.6F + 0.15F * Mth.sin(ageInTicks * 0.15F) : 0.25F;
        int c = (int) (glow * 255.0F);
        this.lenses.render(poseStack, buffer.getBuffer(RenderType.eyes(TEXTURE)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | c << 16 | c << 8 | c);
        poseStack.popPose();
    }
}
