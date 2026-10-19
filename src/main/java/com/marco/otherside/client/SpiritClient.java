package com.marco.otherside.client;

import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.world.SpiritDimension;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The Spirit Dimension on the client, beyond its sky and light ({@link SpiritEffects}):
 * <ul>
 *   <li>dark translucent roots over every block ({@link SpiritRoots});</li>
 *   <li>a thick fog closing in at about 40 blocks;</li>
 *   <li>every mob there is drawn as a see-through cyan ghost ({@link SpiritDimension#isSpiritGhost});</li>
 *   <li>its animals cannot be seen at all ({@link SpiritDimension#isSpiritCreature}), not even their shadows, except
 *       through the Ethereal Goggles, which show their ghosts.</li>
 * </ul>
 * Outside the Spirit Dimension all of this is off, and the per-tick work stops at a dimension check.
 */
public final class SpiritClient {

    private static final float FOG_END = 40.0F;
    private static final GhostBuffers GHOSTS = new GhostBuffers();
    private static boolean wasInSpirit;
    private static boolean drawingGhost;

    private SpiritClient() {
    }

    public static boolean inSpirit() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == SpiritDimension.SPIRIT;
    }

    private static boolean seesSpirits() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && Accessories.hasEtherealGoggles(mc.player);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean spirit = inSpirit();
        if (spirit || wasInSpirit) {
            SpiritRoots.tick(spirit);
        }
        wasInSpirit = spirit;
        if (!spirit || mc.level == null) {
            return;
        }
        // Hidden unless the goggles are on (invisible also hides their shadow); reasserted each tick, as the
        // server sends their flags now and then
        boolean goggles = seesSpirits();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (SpiritDimension.isSpiritCreature(entity) && entity != mc.player.getVehicle()) {
                entity.setInvisible(!goggles);
            }
        }
    }

    /** A thick fog: the world fades out at {@link #FOG_END} blocks. */
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!inSpirit()) {
            return;
        }
        float far = Math.min(event.getFarPlaneDistance(), FOG_END);
        event.setNearPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0.0F : far * 0.1F);
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    /** Ghosts give off a faint light of their own: at least block light 12, so they stay cyan in the dark. */
    private static int glow(int packedLight) {
        int block = Math.max(net.minecraft.client.renderer.LightTexture.block(packedLight), 12);
        return net.minecraft.client.renderer.LightTexture.pack(block, net.minecraft.client.renderer.LightTexture.sky(packedLight));
    }

    /** Every mob is drawn as a ghost there; hidden animals not at all, unless through the goggles. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (drawingGhost || !inSpirit()) {
            return;
        }
        if (!SpiritDimension.isSpiritGhost(entity)) {
            return;
        }
        event.setCanceled(true);
        if (SpiritDimension.isSpiritCreature(entity) && !seesSpirits()) {
            return;
        }
        drawingGhost = true;
        try {
            ((LivingEntityRenderer) event.getRenderer()).render(entity, entity.getYRot(), event.getPartialTick(), event.getPoseStack(),
                    GHOSTS.wrap(event.getMultiBufferSource()), glow(event.getPackedLight()));
        } finally {
            drawingGhost = false;
        }
    }
}
