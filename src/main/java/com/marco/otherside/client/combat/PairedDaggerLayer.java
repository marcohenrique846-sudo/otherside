package com.marco.otherside.client.combat;

import com.marco.otherside.combat.Style;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 1.66.0: the Daggers are a pair, but one item: since their 3D model is a single dagger, the second one is drawn in the
 * empty other hand (players and every armed humanoid), held as the hand layer holds an item.
 */
public class PairedDaggerLayer<T extends LivingEntity, M extends EntityModel<T> & ArmedModel> extends RenderLayer<T, M> {

    private final ItemInHandRenderer items;

    public PairedDaggerLayer(RenderLayerParent<T, M> parent, ItemInHandRenderer items) {
        super(parent);
        this.items = items;
    }

    /** What the other hand holds to be drawn: the second dagger when the main hand has the Daggers and the other is empty. */
    public static ItemStack pairedDagger(LivingEntity entity) {
        ItemStack main = entity.getMainHandItem();
        return Style.of(main) == Style.DAGGERS && entity.getOffhandItem().isEmpty() ? main : ItemStack.EMPTY;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        ItemInHandRenderer items = event.getContext().getItemInHandRenderer();
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer renderer && renderer.getModel() instanceof ArmedModel) {
                renderer.addLayer(new PairedDaggerLayer(renderer, items));
            }
        }
        for (var type : event.getEntityTypes()) {
            if (event.getRenderer(type) instanceof LivingEntityRenderer renderer && renderer.getModel() instanceof ArmedModel) {
                renderer.addLayer(new PairedDaggerLayer(renderer, items));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack dagger = pairedDagger(entity);
        if (dagger.isEmpty() || entity.isInvisible()) {
            return;
        }
        HumanoidArm arm = entity.getMainArm().getOpposite();
        boolean left = arm == HumanoidArm.LEFT;
        pose.pushPose();
        if (this.getParentModel().young) {
            pose.translate(0.0F, 0.75F, 0.0F);
            pose.scale(0.5F, 0.5F, 0.5F);
        }
        this.getParentModel().translateToHand(arm, pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
        this.items.renderItem(entity, dagger, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                left, pose, buffer, light);
        pose.popPose();
    }
}
