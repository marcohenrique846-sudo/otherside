package com.marco.otherside.client.eden;

import com.marco.otherside.eden.CrimsonEden;
import com.marco.otherside.eden.EdenBlocks;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** 1.104.0: What the client does for the Crimson Eden: its sky ({@link EdenSky}), the colour of its falling leaves, and no rain there. */
public final class EdenClient {

    private EdenClient() {
    }

    /** Called from the client's constructor: listeners on {@code modEventBus} (renderers, layers) and on NeoForge's own bus. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> event.register(CrimsonEden.LEVEL.location(), new EdenSky()));
        // the models take no tint: this is what the leaves and blossoms that fall (LeafEffects) are coloured with
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> {
            event.register((state, level, pos, tint) -> 0xFA9A84, EdenBlocks.LEAVES.get());
            event.register((state, level, pos, tint) -> 0xFBE3CF, EdenBlocks.FLOWERING_LEAVES.get());
            event.register((state, level, pos, tint) -> 0xEDC03C, com.marco.otherside.eden.GardenBlocks.LEAVES.get());
            event.register((state, level, pos, tint) -> 0xE04A30, com.marco.otherside.eden.EmberBlocks.LEAVES.get());
        });
        com.marco.otherside.eden.garden.GardenVisit.client = GardenTitle::start;
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) -> event.registerAboveAll(GardenTitle.LAYER, GardenTitle::render));
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(com.marco.otherside.eden.Steam.STEAM.get(), SteamParticle.Provider::new));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            SteamParticle.rise(Minecraft.getInstance());
            GardenTitle.tick(Minecraft.getInstance());
            var level = Minecraft.getInstance().level;
            // (the weather is the whole world's; over the Eden the sky stays clear)
            if (level != null && level.dimension() == CrimsonEden.LEVEL && level.getRainLevel(1.0F) > 0.0F) {
                level.setRainLevel(0.0F);
                level.setThunderLevel(0.0F);
            }
        });
    }
}
