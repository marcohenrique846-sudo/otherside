package com.marco.otherside.client.energy;

import com.marco.otherside.energy.ItemCableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * The stacks travelling in an Item Cable, seen through its glass: each a small item gliding along, turning slowly and
 * bobbing a little, lit a touch brighter than the world around (the tube glows faintly).
 */
public class ItemCableRenderer implements BlockEntityRenderer<ItemCableBlockEntity> {

    private final ItemRenderer items;

    public ItemCableRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ItemCableBlockEntity cable, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (cable.getLevel() == null) {
            return;
        }
        float time = cable.getLevel().getGameTime() + partialTick;
        int light = LightTexture.pack(Math.max(LightTexture.block(packedLight), 10), LightTexture.sky(packedLight));
        int index = 0;
        for (ItemCableBlockEntity.Traveler t : cable.travelers()) {
            float max = t.to == null ? 0.5F : 1.0F;
            float progress = Math.min(max, t.progress + ItemCableBlockEntity.SPEED * partialTick);
            Vec3 at = t.position(progress);
            pose.pushPose();
            pose.translate(at.x, at.y + Mth.sin(time * 0.3F + index) * 0.02D, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * 6.0F + index * 47.0F));
            pose.scale(0.42F, 0.42F, 0.42F);
            this.items.renderStatic(t.stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffer, cable.getLevel(),
                    (int) cable.getBlockPos().asLong() + index);
            pose.popPose();
            index++;
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ItemCableBlockEntity cable) {
        return false;
    }

    /** The view distance for the items inside (the tube itself is a normal block). */
    @Override
    public int getViewDistance() {
        return 48;
    }

    static Minecraft mc() {
        return Minecraft.getInstance();
    }
}
