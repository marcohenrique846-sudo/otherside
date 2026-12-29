package com.marco.otherside.client.renderer;

import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.DragonOrbEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * 1.101.0: the breath of a colossal dragon. The server knows only about where the mouth is (and the rider's own dragon is ahead of what
 * it knows), so the ball is first drawn between the jaws as they are drawn, small, and in a few ticks grows and joins its true path.
 */
public class DragonOrbRenderer extends EntityRenderer<DragonOrbEntity> {

    private static final float SIZE = 4.0F;
    private static final float JOIN = 7.0F;
    private final ItemRenderer items;

    public DragonOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    protected int getBlockLightLevel(DragonOrbEntity orb, BlockPos pos) {
        return 15;
    }

    @Override
    public Vec3 getRenderOffset(DragonOrbEntity orb, float partial) {
        if (orb.slip == null) {
            orb.slip = Vec3.ZERO;
            if (orb.tickCount <= 3 && orb.getOwner() instanceof ColossalDragonEntity dragon && this.entityRenderDispatcher.getRenderer(dragon) instanceof ColossalDragonRenderer renderer) {
                Vec3 off = renderer.mouth(dragon, partial).subtract(orb.getPosition(partial).add(0.0D, orb.getBbHeight() * 0.5D, 0.0D));
                if (off.length() < 14.0D) {
                    orb.slip = off;
                    orb.slipFrom = orb.tickCount + partial;
                }
            }
        }
        float k = Mth.clamp((orb.tickCount + partial - orb.slipFrom) / JOIN, 0.0F, 1.0F);
        return orb.slip.scale((1.0F - k) * (1.0F - k));
    }

    @Override
    public void render(DragonOrbEntity orb, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float k = Mth.clamp((orb.tickCount + partial - orb.slipFrom) / 5.0F, 0.0F, 1.0F);
        float size = SIZE * (0.3F + 0.7F * (1.0F - (1.0F - k) * (1.0F - k)));
        pose.pushPose();
        pose.translate(0.0F, orb.getBbHeight() * 0.5F, 0.0F);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.scale(size, size, size);
        pose.translate(0.0F, -0.125F, 0.0F); // (an item on the ground is drawn that much up)
        this.items.renderStatic(orb.getItem(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, orb.level(), orb.getId());
        pose.popPose();
        super.render(orb, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DragonOrbEntity orb) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
