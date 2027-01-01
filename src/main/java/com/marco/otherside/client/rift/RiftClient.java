package com.marco.otherside.client.rift;

import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.hearth.Hearthlands;
import com.marco.otherside.rift.Rift;
import com.marco.otherside.rift.RiftTravel;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** 1.104.0: What the client does for the rift: its glow and the two falls. */
public final class RiftClient {

    private RiftClient() {
    }

    /** Called from the client's constructor: listeners on {@code modEventBus} (renderers, layers) and on NeoForge's own bus. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Rift.ENTITY.get(), RiftRenderer::new));
        modEventBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RiftCutscene.LAYER, RiftCutscene::render));
        modEventBus.addListener((RegisterDimensionTransitionScreenEvent e) -> {
            e.registerConditionalEffect(CrimsonEden.LEVEL, Level.OVERWORLD, RiftClient::screen);
            e.registerConditionalEffect(CrimsonEden.LEVEL, Hearthlands.LEVEL, RiftClient::screen);
            e.registerConditionalEffect(Level.OVERWORLD, CrimsonEden.LEVEL, RiftClient::screen);
            e.registerConditionalEffect(Hearthlands.LEVEL, CrimsonEden.LEVEL, RiftClient::screen);
        });
        RiftTravel.clientFall = RiftCutscene::fall;
        RiftTravel.clientArrive = RiftCutscene::arrive;
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(RiftRenderer::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onScreen);
        NeoForge.EVENT_BUS.addListener(RiftCutscene::onRenderGuiLayer);
    }

    /** The white at the tunnel's end for one who falls; for whoever goes some other way (a command), the game's own screen. */
    private static ReceivingLevelScreen screen(java.util.function.BooleanSupplier received, ReceivingLevelScreen.Reason reason) {
        return RiftCutscene.crossing() ? new RiftScreen(received, reason, RiftCutscene.toEden()) : new ReceivingLevelScreen(received, reason);
    }
}
