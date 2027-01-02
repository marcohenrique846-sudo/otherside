package com.marco.otherside;

import com.marco.otherside.client.accessory.AccessoryPanel;
import com.marco.otherside.client.accessory.BatWingsClient;
import com.marco.otherside.client.accessory.AccessoryHud;
import com.marco.otherside.client.accessory.LevelHud;
import com.marco.otherside.client.accessory.XRayClient;
import com.marco.otherside.client.renderer.XRayMonocleLayer;
import com.marco.otherside.client.model.BoneNightmareModel;
import com.marco.otherside.client.renderer.BatWingsLayer;
import com.marco.otherside.client.renderer.BoneNightmareRenderer;
import com.marco.otherside.client.renderer.ConjuredBlockRenderer;
import com.marco.otherside.client.renderer.RedBatRenderer;
import com.marco.otherside.client.cutscene.BatWingsDemo;
import com.marco.otherside.client.cutscene.NightmareDemo;
import com.marco.otherside.client.cutscene.LevelDemo;
import com.marco.otherside.client.cutscene.XRayDemo;
import com.marco.otherside.client.cutscene.HudDemo;
import com.marco.otherside.client.cutscene.SpiritDemo;
import com.marco.otherside.client.cutscene.GuardianDemo;
import com.marco.otherside.client.cutscene.ArenaProbe;
import com.marco.otherside.client.cutscene.PitProbe;
import com.marco.otherside.client.accessory.TentacleClient;
import com.marco.otherside.client.model.AgentB75Model;
import com.marco.otherside.client.model.AgentDroneModel;
import com.marco.otherside.client.model.AncientBladeModel;
import com.marco.otherside.client.model.BladeFamiliarModel;
import com.marco.otherside.client.model.ButterflyModel;
import com.marco.otherside.client.model.FleshFishModel;
import com.marco.otherside.client.model.FleshRatModel;
import com.marco.otherside.client.renderer.AgentB75Renderer;
import com.marco.otherside.client.renderer.AgentDroneRenderer;
import com.marco.otherside.client.renderer.AncientBladeRenderer;
import com.marco.otherside.client.renderer.BladeFamiliarRenderer;
import com.marco.otherside.client.renderer.ButterflyRenderer;
import com.marco.otherside.client.renderer.FairyRenderer;
import com.marco.otherside.client.renderer.DuneGuardianRenderer;
import com.marco.otherside.client.renderer.FleshFishRenderer;
import com.marco.otherside.client.renderer.FleshRatRenderer;
import com.marco.otherside.client.renderer.StoneSentinelRenderer;
import com.marco.otherside.client.model.PortalGuardianModel;
import com.marco.otherside.client.renderer.TentaclePackRenderer;
import com.marco.otherside.client.cutscene.AccessoryDemo;
import com.marco.otherside.client.cutscene.SentinelDemo;
import com.marco.otherside.client.cutscene.BossCutscene;
import com.marco.otherside.client.cutscene.CutsceneDemo;
import com.marco.otherside.client.cutscene.CutsceneOverlay;
import com.marco.otherside.client.cutscene.ShowcaseDemo;
import com.marco.otherside.client.sound.BossMusicController;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = OtherSide.MODID, dist = Dist.CLIENT)
public class OtherSideClient {

    public OtherSideClient(ModContainer container, IEventBus modEventBus) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        // each player's own particle settings for the mod's visual effects (client config: nothing goes to the server)
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, com.marco.otherside.client.ParticleSettings.SPEC);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.ParticleSettingsScreen::onScreenInit);
        com.marco.otherside.client.gui.ScreenMotion.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.PlazaShopScreen::onScreenOpening);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.FrozenLight::tick);
        // the dev demos show the effects whatever the config says
        String demo = System.getProperty("otherside.cutsceneDemo", "");
        if (!demo.isEmpty() && !demo.equals("particles")) {
            com.marco.otherside.client.ParticleSettings.forced = com.marco.otherside.client.ParticleSettings.Level.DEFAULT;
        }

        modEventBus.addListener(this::onClientSetup);
        com.marco.otherside.client.eden.EdenClient.register(modEventBus); // (1.104.0)
        com.marco.otherside.client.rift.RiftClient.register(modEventBus);
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(this::registerLayerDefinitions);
        modEventBus.addListener(this::registerGuiLayers);
        // 1.76.0: the islands' own loading screens
        modEventBus.addListener(com.marco.otherside.client.IslandLoadingScreen::register);
        modEventBus.addListener(TentacleClient::registerKeys);
        modEventBus.addListener(BatWingsClient::registerKeys);
        modEventBus.addListener(LevelHud::registerKeys);
        modEventBus.addListener(XRayClient::registerKeys);
        modEventBus.addListener(com.marco.otherside.client.magic.MagicClient::registerKeys);
        modEventBus.addListener(com.marco.otherside.client.race.RaceClient::registerKeys);
        modEventBus.addListener(XRayMonocleLayer::addLayers);
        modEventBus.addListener(com.marco.otherside.client.renderer.EtherealGogglesLayer::addLayers);
        modEventBus.addListener(BatWingsLayer::addLayers);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.BatWingsClient::renderTrails); // (1.102.0)
        modEventBus.addListener(com.marco.otherside.client.renderer.SeraphWingLayer::addLayers);
        modEventBus.addListener(com.marco.otherside.client.cyber.SpineMarkLayer::addLayers);
        modEventBus.addListener(com.marco.otherside.client.renderer.ElectricAuraLayer::addLayers);
        // 1.41.0: the sub-armor under the armor
        modEventBus.addListener(com.marco.otherside.client.armor.SubArmorLayer::addLayers);
        modEventBus.addListener(com.marco.otherside.client.armor.ArchmageModel::registerLayers); // (1.77.0: the Archmage's attire)
        modEventBus.addListener(com.marco.otherside.client.armor.ArchmageModel::forget);
        modEventBus.addListener(com.marco.otherside.client.armor.ArchmageModel::registerExtensions);
        modEventBus.addListener(com.marco.otherside.client.VesperiteBlade::registerExtensions); // (1.102.0)
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VesperiteBlade::tick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VesperiteBlade::render);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VesperiteBlade::hands);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VesperiteBlade::onCameraAngles);
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) -> {
            event.register(com.marco.otherside.energy.Energy.SOLAR_PANEL_MENU.get(), com.marco.otherside.client.energy.SolarPanelScreen::new);
            event.register(com.marco.otherside.energy.Energy.ELECTRIC_FURNACE_MENU.get(), com.marco.otherside.client.energy.ElectricFurnaceScreen::new);
            event.register(com.marco.otherside.computer.Computers.COMPUTER_MENU.get(), com.marco.otherside.client.computer.ComputerCaseScreen::new);
        });
        com.marco.otherside.client.clockwork.ClockClient.register(modEventBus);
        // The Spirit Dimension's grey biomes
        modEventBus.addListener(com.marco.otherside.client.SpiritColors::register);
        modEventBus.addListener(com.marco.otherside.client.SpiritColors::registerItems);
        modEventBus.addListener(this::registerShaders);
        modEventBus.addListener(com.marco.otherside.client.SoulWindClient::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.WaterEffects::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.LeafEffects::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.WhaleEffects::registerParticles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.WhaleEffects::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.WhaleEffects::onFrame);
        modEventBus.addListener(com.marco.otherside.client.WindClient::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.VoidWindParticle::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.MitStarParticle::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.AngelParticle::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.VioletMote::registerParticles);
        modEventBus.addListener(com.marco.otherside.client.VioletAura::registerParticles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VioletAura::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.HearthTalk::onInteract);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.HearthTalk::onScreenOpen);
        com.marco.otherside.client.nether.DragonClient.register();
        com.marco.otherside.client.PyramidWardClient.init();
        com.marco.otherside.hearth.HearthGate.clientRise = com.marco.otherside.client.hearth.LightRebirth::start;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> com.marco.otherside.hearth.Hearthlands.clientReplaced = false);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onCameraDistance);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.hearth.LightRebirth::onRenderGuiLayer);
        // The plants' swaying in the wind replaces the terrain's cutout shader: only without Sodium / Iris / Embeddium
        // (they draw the terrain with shaders of their own and report a replaced one as an error)
        modEventBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent event) -> {
            if (com.marco.otherside.client.WindClient.swayAvailable()) {
                event.addPackFinders(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "resourcepacks/plant_sway"),
                        net.minecraft.server.packs.PackType.CLIENT_RESOURCES, net.minecraft.network.chat.Component.literal("Other Side: plant sway"),
                        net.minecraft.server.packs.repository.PackSource.BUILT_IN, true, net.minecraft.server.packs.repository.Pack.Position.TOP);
            }
        });
        // The Spirit Dimension's darker look (its dimension type's "effects")
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) -> event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "spirit"), new com.marco.otherside.client.SpiritEffects()));
        // 1.78.0: the colossus isle's grey, sunless sky
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) -> event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "colossus_isle"),
                new com.marco.otherside.client.colossus.ColossusSky()));
        // 1.47.0: the Void Castle's wheeling clouds
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) -> event.register(
                com.marco.otherside.client.VoidCastleEffects.ID, new com.marco.otherside.client.VoidCastleEffects()));

        // Accessory panel beside the inventory, Tentacle Pack movement and rendering
        NeoForge.EVENT_BUS.addListener(AccessoryPanel::onRenderBackground);
        NeoForge.EVENT_BUS.addListener(LevelHud::onRenderPre);
        NeoForge.EVENT_BUS.addListener(AccessoryPanel::onRenderPost);
        NeoForge.EVENT_BUS.addListener(LevelHud::onRenderPost); // after the panel: drawn on top
        NeoForge.EVENT_BUS.addListener(LevelHud::onTooltip);
        NeoForge.EVENT_BUS.addListener(LevelHud::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(AccessoryPanel::onMousePressed);
        NeoForge.EVENT_BUS.addListener(AccessoryPanel::onMouseReleased);
        NeoForge.EVENT_BUS.addListener(TentacleClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(TentacleClient::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TentaclePackRenderer::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(BatWingsClient::onClientTick);
        // 1.58.0: the worn Seraph Wing (its pose, trails, circles, crown and HUD)
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.SeraphWingClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.SeraphWingClient::onRenderStage);
        // 1.77.0: the Seraph Wing's flight: rolling, speed and dash
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.SeraphFlight::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.SeraphFlight::onCamera);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                com.marco.otherside.client.accessory.SeraphFlight::onRenderPlayerPre);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.SeraphFlight::onRenderPlayerPost);
        com.marco.otherside.client.accessory.SeraphWingClient.init();
        NeoForge.EVENT_BUS.addListener(XRayClient::onClientTick);
        // The Spirit Dimension: roots over the blocks, thick fog, hidden animals (ghosts through the Ethereal Goggles), ghostly monsters
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SpiritClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SpiritClient::onRenderFog);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SpiritClient::onRenderLiving);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SpiritRoots::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SpiritRoots::onChunkLoad);
        XRayClient.init();
        com.marco.otherside.item.AdventureBookItem.open = () -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.marco.otherside.client.book.BookScreen());
        // Magic: V cast, mana and Magic XP bars
        com.marco.otherside.client.magic.MagicClient.init();
        // The Spirit Dimension's Soul Force wind
        com.marco.otherside.client.SoulWindClient.init();
        com.marco.otherside.client.GrimoireRenderer.init();
        com.marco.otherside.client.magic.SpellMenuRenderer.init();
        // A player casting raises their arm (the model is posed by a mixin)
        com.marco.otherside.client.magic.CastAnimation.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.CastAnimation::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.CastAnimation::onRenderHand);
        // The combat mode (Epic Fight style): Z, R, G, the clicks, the blows posed on the bodies, the HUD
        // 1.40.2: the races, Saf's hologram, the Spirit Dimension's music
        com.marco.otherside.client.race.RaceClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.race.RaceClient::onClientTick);
        com.marco.otherside.computer.HologramBlock.clientTalk = pos -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new com.marco.otherside.client.computer.HoloChatScreen(pos));
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.sound.SpiritMusic::onSelectMusic);
        // 1.41.0: the wardrobe (sub-armor and cosmetic armor) beside the inventory
        com.marco.otherside.client.armor.WardrobeClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.armor.WardrobeClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.armor.WardrobePanel::onRenderBackground);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.armor.WardrobePanel::onRenderPost);
        // 1.42.0: the cyber-human (the Surgery Table, the implants, the Neural Accelerator) and the reincarnation
        com.marco.otherside.client.cyber.CyberClient.init();
        com.marco.otherside.client.city.CityClient.init(modEventBus);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cyber.CyberClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cyber.CyberClient::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cyber.CyberClient::onFov);
        com.marco.otherside.cyber.SurgeryTableBlock.clientOpen = pos -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new com.marco.otherside.client.cyber.SurgeryScreen(pos));
        com.marco.otherside.client.reincarnation.ReincarnationClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.armor.WardrobePanel::onMousePressed);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.armor.WardrobePanel::onMouseReleased);
        com.marco.otherside.client.magic.CataclysmRenderer.init();
        com.marco.otherside.client.magic.JudgmentRenderer.init();
        com.marco.otherside.client.DamageNumbers.init();
        com.marco.otherside.client.computer.ComputerClient.init();
        com.marco.otherside.client.magic.TransferRenderer.init();
        com.marco.otherside.client.magic.MeteorRenderer.init();
        com.marco.otherside.client.magic.BuildRenderer.init();
        com.marco.otherside.client.magic.TentacleSpellRenderer.init();
        com.marco.otherside.client.magic.LassoRenderer.init();
        // Shapeshift: players drawn as their creature; falling leaves
        com.marco.otherside.client.MorphClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.MorphClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.MorphClient::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.MorphClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.LeafEffects::onClientTick);
        // The wind (a weather of the Overworld): streaks, leaves, swaying plants
        com.marco.otherside.client.WindClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.WindClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.WindClient::onRenderStage);
        com.marco.otherside.client.RainClient.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.RainClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.RainClient::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.RainClient::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.RainClient::onRenderFog);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.RainClient::onFogColor);
        // 1.53.0: the cinematic look, after everything else drawn at the end of the world (it clears the depth)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, com.marco.otherside.client.CinematicShader::onRenderStage);
        modEventBus.addListener(com.marco.otherside.client.CinematicShader::registerReload);
        // 1.54.0: the mod's own Iris shader pack, copied into the shaderpacks folder (only with Iris)
        com.marco.otherside.client.OtherSideShaderPack.install(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.OtherSideShaderPack::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.GrimoireRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SoulWindClient::onClientTick);
        // Water: foam at the edges, splashes, rain rings
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.WaterEffects::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.MagicClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.ElectricClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.ElectricClient::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.ElectricClient::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.energy.WireRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.ElectricClient::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.accessory.ElectricClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.CreativeSections::onRender);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.CreativeSections::onTooltip);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.CreativeSections::onMouse);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.CreativeSections::onKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.SpellMenuRenderer::onInteract);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.SpellMenuRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.CataclysmRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.FountainAurora::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.CataclysmRenderer::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.CataclysmRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.JudgmentRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.JudgmentRenderer::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.JudgmentRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.DamageNumbers::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.DamageNumbers::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.TransferRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.TransferRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.MeteorRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.MeteorRenderer::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.MeteorRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.BuildRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.TentacleSpellRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.TentacleSpellRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.LassoRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.LassoRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.BuildRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.BuildClicks::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.magic.BuildClicks::onRenderStage);
        // The Ancient Blade's arena: blue lights going round it
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.BladeArena::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.BladeArena::onRenderStage);
        AccessoryHud.init();

        NeoForge.EVENT_BUS.addListener(BossMusicController::onClientTick);
        NeoForge.EVENT_BUS.addListener(BossMusicController::onSelectMusic);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.sound.SafMusic::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.sound.SafMusic::onSelectMusic);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SafChat::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SafFightClient::onClientTick);
        com.marco.otherside.entity.SafArmEntity.onImpact = com.marco.otherside.client.SafFightClient::onArmImpact;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SafFightClient::onCameraAngles);
        com.marco.otherside.entity.SafEntity.openChat = com.marco.otherside.client.SafChat::open;

        NeoForge.EVENT_BUS.addListener(BossCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(BossCutscene::onRenderGuiLayer);
        // 1.47.0: The Silhouette's arena (the lock's cutscene, his marks on the HUD, the castle's clouds)
        // 1.65.0: the Guardian's portal opening, watched
        com.marco.otherside.world.GuardianTemple.clientScene = com.marco.otherside.client.cutscene.PortalCutscene::start;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalCutscene::onRenderGuiLayer);
        com.marco.otherside.world.VoidArena.clientLock = com.marco.otherside.client.cutscene.LockCutscene::start;
        // 1.91.0: the older Mit improving the Star Atlas, watched
        com.marco.otherside.world.AtlasRite.client = com.marco.otherside.client.cutscene.AtlasRiteCutscene::onRiteTick;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onRenderGuiLayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AtlasRiteCutscene::onRenderPlayer);
        com.marco.otherside.world.VoidArena.clientHud = com.marco.otherside.client.SilhouetteHud::receive;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onRenderGuiLayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.LockCutscene::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.SilhouetteHud::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.VoidCastleEffects::onClientTick);
        // 1.48.0: the beam of light one arrives at the Void Castle in
        com.marco.otherside.world.VoidCastle.clientArrival = com.marco.otherside.client.cutscene.ArrivalCutscene::start;
        // 1.74.0: the Little Angel's wind and golden light
        com.marco.otherside.world.AngelBurst.client = com.marco.otherside.client.AngelEffects::start;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.AngelEffects::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.AngelEffects::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.AngelEffects::onRenderStage);
        com.marco.otherside.client.AngelSpells.init();
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.AngelSpells::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.AngelSpells::onRenderStage);
        // 1.49.0: the Star Atlas's galaxy
        com.marco.otherside.world.StarAtlas.clientOpen = () -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.marco.otherside.client.StarAtlasScreen());
        com.marco.otherside.world.MitQuest.clientTalk = talk -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.marco.otherside.client.MitDialogueScreen(talk));
        com.marco.otherside.world.OlderMitQuest.clientSay = say -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.marco.otherside.client.MitDialogueScreen(say));
        com.marco.otherside.world.StarAtlas.clientUnsealed = i -> {
            if (net.minecraft.client.Minecraft.getInstance().screen instanceof com.marco.otherside.client.StarAtlasScreen atlas) {
                atlas.onUnsealed(i);
            }
        };
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onRenderGuiLayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArrivalCutscene::onRenderPlayer);
        // 1.72.0: arriving on an island (the camera sweeping down onto the traveller, the island's name)
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.IslandIntro::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AgentBossBar::onBossBar);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.flesh.FleshBossBar::onBossBar);
        com.marco.otherside.flesh.Blood.screen = com.marco.otherside.client.flesh.BloodScreen::splash;
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AncientBladeBossBar::onBossBar);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AncientBladeBossBar::onLayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelBossBar::onBossBar);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.DuneBossBar::onBossBar);
        // 1.78.0: the colossus of the grey isle: drawn where the clock puts it, heard and felt
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusSenses::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusSenses::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusSenses::onRenderFog);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusEffects::onClientTick);
        // 1.79.0: building on it
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusBuilding::onInteraction);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusBuilding::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.colossus.ColossusBuilding::onLoggedOut);
        com.marco.otherside.world.ColossusBuild.clientSync = com.marco.otherside.client.colossus.ColossusBuilding::accept;
        com.marco.otherside.world.ColossusIsle.grip = com.marco.otherside.client.colossus.ColossusGrip::handle;
        com.marco.otherside.world.ColossusIsle.clientBuilt = com.marco.otherside.client.colossus.ColossusBuilding::boxes;
        // 1.76.0: the cutscene of the Little Angel's fall
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onComputeFov);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onMovementInput);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onPlayerTurn);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onRenderHand);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onRenderGuiLayer);
        NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDeathCutscene::onRenderPlayer);
        if (CutsceneDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(CutsceneDemo::onClientTick);
        }
        if (SentinelDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(SentinelDemo::onClientTick);
        }
        if (AccessoryDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(AccessoryDemo::onClientTick);
        }
        if (NightmareDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(NightmareDemo::onClientTick);
        }
        if (LevelDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(LevelDemo::onClientTick);
        }
        if (XRayDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(XRayDemo::onClientTick);
        }
        if (HudDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(HudDemo::onClientTick);
        }
        if (SpiritDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(SpiritDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.BatProbe.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.BatProbe::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.CreativeDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.CreativeDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SwimDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SwimDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SplashDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SplashDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.GhostDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.GhostDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ArenaDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArenaDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ParticleDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ParticleDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.WindDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.WindDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ShaderPackDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ShaderPackDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.RainDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.RainDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.DruidDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.DruidDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.WaterDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.WaterDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.MachinesDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.MachinesDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.EnergyDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.EnergyDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.PortalDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PortalDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SpellDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SpellDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.MenuDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.MenuDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.MagicDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.MagicDemo::onClientTick);
        }
        if (GuardianDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(GuardianDemo::onClientTick);
        }
        if (BatWingsDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(BatWingsDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.VoidCastleDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.VoidCastleDemo::onClientTick);
        }
        if (PitProbe.enabled()) {
            NeoForge.EVENT_BUS.addListener(PitProbe::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ComputerDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ComputerDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SafDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SafDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.BuildDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.BuildDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SeraphDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SeraphDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.CityDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.CityDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.HearthDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.HearthDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.WildsDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.WildsDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ClockDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ClockDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.WhaleDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.WhaleDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.RadiantDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.RadiantDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.PlazaDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.PlazaDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.SanctuaryDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.SanctuaryDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.TentacleDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.TentacleDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ColossusDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ColossusDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.ArcanaDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.ArcanaDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.IslesDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.IslesDemo::onClientTick);
        }
        if (com.marco.otherside.client.cutscene.AngelDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(com.marco.otherside.client.cutscene.AngelDemo::onClientTick);
        }
        if (ArenaProbe.enabled()) {
            NeoForge.EVENT_BUS.addListener(ArenaProbe::onClientTick);
        }
        if (ShowcaseDemo.enabled()) {
            NeoForge.EVENT_BUS.addListener(ShowcaseDemo::onClientTick);
        }
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        OtherSide.LOGGER.info("OtherSide Client Setup running.");
        // The Fairy's icon turns dark at level 2 (the Dark Fairy)
        // 1.106.0: the Rift Compass's needle, the roused Bat Wings, the sheet on the hollow earth
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.item.ItemProperties.register(com.marco.otherside.item.Curios.RIFT_COMPASS.get(), net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle"),
                    new net.minecraft.client.renderer.item.CompassItemPropertyFunction((level, stack, entity) -> stack.get(com.marco.otherside.item.Curios.RIFT.get())));
            net.minecraft.client.renderer.item.ItemProperties.register(OtherSide.BAT_WINGS.get(), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "roused"),
                    (stack, level, entity, seed) -> com.marco.otherside.accessory.Accessories.roused(stack) ? 1.0F : 0.0F);
        });
        com.marco.otherside.item.HollowEarthItem.open = () -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.marco.otherside.client.HollowEarthScreen());
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(OtherSide.FAIRY.get(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "level"),
                (stack, level, entity, seed) -> com.marco.otherside.accessory.AccessoryLevel.of(stack).level()));
        // The Sentinel Shield swaps to its raised pose while blocking, like the vanilla shield
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(OtherSide.SENTINEL_SHIELD.get(),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F));
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.marco.otherside.energy.Energy.ITEM_CABLE.get(), com.marco.otherside.client.energy.ItemCableRenderer::new);
        event.registerBlockEntityRenderer(OtherSide.HOLO_PROJECTOR_ENTITY.get(), com.marco.otherside.client.computer.HologramRenderer::new);
        event.registerBlockEntityRenderer(OtherSide.SURGERY_TABLE_ENTITY.get(), com.marco.otherside.client.cyber.SurgeryTableRenderer::new);
        event.registerEntityRenderer(com.marco.otherside.cyber.SurgerySeatEntity.TYPE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerBlockEntityRenderer(com.marco.otherside.bench.SoulBench.ENTITY.get(), com.marco.otherside.client.renderer.SoulBenchRenderer::new);
        event.registerBlockEntityRenderer(OtherSide.SOUL_ALTAR_ENTITY.get(), com.marco.otherside.client.renderer.SoulAltarRenderer::new);
        event.registerEntityRenderer(OtherSide.STONE_MIMIC.get(), com.marco.otherside.client.renderer.StoneMimicRenderer::new);
        event.registerBlockEntityRenderer(com.marco.otherside.energy.Energy.WIRE_CONNECTOR.get(), com.marco.otherside.client.energy.WireRenderer::new);
        event.registerEntityRenderer(OtherSide.DUNE_GUARDIAN.get(), DuneGuardianRenderer::new);
        event.registerEntityRenderer(OtherSide.SPIRIT_RIFT.get(), com.marco.otherside.client.renderer.SpiritRiftRenderer::new);
        event.registerEntityRenderer(OtherSide.SANDWORK.get(), com.marco.otherside.client.renderer.SandworkRenderer::new);
        event.registerEntityRenderer(OtherSide.GRAPPLING_HOOK_ENTITY.get(), com.marco.otherside.client.renderer.GrapplingHookRenderer::new);
        event.registerEntityRenderer(OtherSide.FLESH_FISH.get(), FleshFishRenderer::new);
        event.registerEntityRenderer(OtherSide.FLESH_RAT.get(), FleshRatRenderer::new);
        event.registerEntityRenderer(OtherSide.AGENT_B75.get(), AgentB75Renderer::new);
        event.registerEntityRenderer(OtherSide.AGENT_DRONE.get(), AgentDroneRenderer::new);
        event.registerEntityRenderer(OtherSide.ANCIENT_BLADE.get(), AncientBladeRenderer::new);
        event.registerEntityRenderer(OtherSide.BLADE_FAMILIAR.get(), BladeFamiliarRenderer::new);
        event.registerEntityRenderer(OtherSide.BUTTERFLY.get(), ButterflyRenderer::new);
        event.registerEntityRenderer(OtherSide.TIGER.get(), com.marco.otherside.client.renderer.TigerRenderer::new);
        event.registerEntityRenderer(OtherSide.CROCODILE.get(), com.marco.otherside.client.renderer.CrocodileRenderer::new);
        event.registerEntityRenderer(OtherSide.CRIMSON_CROCODILE.get(), com.marco.otherside.client.renderer.CrocodileRenderer::new);
        event.registerEntityRenderer(OtherSide.FLESH_AMALGAM.get(), com.marco.otherside.client.flesh.FleshAmalgamRenderer::new);
        event.registerEntityRenderer(OtherSide.BLOOD_CLOT.get(), com.marco.otherside.client.flesh.BloodClotRenderer::new);
        event.registerEntityRenderer(OtherSide.FLESH_BRUTE.get(), com.marco.otherside.client.renderer.FleshBruteRenderer::new);
        event.registerEntityRenderer(OtherSide.HOLLOW_STALKER.get(), com.marco.otherside.client.renderer.HollowStalkerRenderer::new);
        event.registerEntityRenderer(OtherSide.HOLLOW_DEER.get(), com.marco.otherside.client.renderer.HollowDeerRenderer::new);
        event.registerEntityRenderer(OtherSide.ICE_MONSTER.get(), com.marco.otherside.client.renderer.IceMonsterRenderer::new);
        event.registerEntityRenderer(OtherSide.RED_DRAGON.get(), com.marco.otherside.client.renderer.NetherDragonRenderer::new);
        event.registerEntityRenderer(OtherSide.SNOW_DRAGON.get(), com.marco.otherside.client.renderer.NetherDragonRenderer::new);
        event.registerEntityRenderer(OtherSide.COLOSSAL_ICE_DRAGON.get(), com.marco.otherside.client.renderer.ColossalDragonRenderer::new);
        event.registerEntityRenderer(OtherSide.COLOSSAL_RED_DRAGON.get(), com.marco.otherside.client.renderer.ColossalDragonRenderer::new);
        event.registerEntityRenderer(OtherSide.DRAGON_ORB.get(), com.marco.otherside.client.renderer.DragonOrbRenderer::new);
        event.registerEntityRenderer(OtherSide.ICE_BALL_ENTITY.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.1F, false));
        event.registerEntityRenderer(OtherSide.DRAGON_FIREBALL.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.0F, true));
        event.registerEntityRenderer(OtherSide.HUMPBACK_WHALE.get(), com.marco.otherside.client.renderer.HumpbackWhaleRenderer::new);
        event.registerEntityRenderer(OtherSide.FAIRY_ENTITY.get(), FairyRenderer::new);
        event.registerEntityRenderer(OtherSide.STONE_SENTINEL.get(), StoneSentinelRenderer::new);
        event.registerEntityRenderer(OtherSide.RED_BAT.get(), RedBatRenderer::create);
        event.registerEntityRenderer(OtherSide.BONE_NIGHTMARE.get(), BoneNightmareRenderer::new);
        event.registerEntityRenderer(OtherSide.LITTLE_ANGEL.get(), com.marco.otherside.client.renderer.LittleAngelRenderer::new);
        event.registerEntityRenderer(OtherSide.ISLAND_COLOSSUS.get(), com.marco.otherside.client.colossus.ColossusRenderer.Picture::new);
        event.registerEntityRenderer(OtherSide.SAF.get(), com.marco.otherside.client.renderer.SafRenderer::new);
        event.registerEntityRenderer(OtherSide.SAF_CORE.get(), com.marco.otherside.client.renderer.SafRenderer::new);
        event.registerEntityRenderer(OtherSide.SAF_ARM.get(), com.marco.otherside.client.renderer.SafArmRenderer::new);
        event.registerEntityRenderer(OtherSide.SILHOUETTE.get(), com.marco.otherside.client.renderer.SilhouetteRenderer::new);
        event.registerEntityRenderer(OtherSide.SILHOUETTE_TORNADO.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(OtherSide.VOID_KNIGHT.get(), com.marco.otherside.client.renderer.VoidKnightRenderer::new);
        event.registerEntityRenderer(OtherSide.CONJURED_BLOCK.get(), ConjuredBlockRenderer::new);
        event.registerEntityRenderer(com.marco.otherside.flora.VioletCaves.POISON_DROP.get(), com.marco.otherside.client.renderer.PoisonDropRenderer::new);
        event.registerEntityRenderer(OtherSide.TRAINING_DUMMY_ENTITY.get(), com.marco.otherside.client.renderer.TrainingDummyRenderer::new);
        event.registerEntityRenderer(OtherSide.MIT.get(), com.marco.otherside.client.renderer.MitRenderer::new);
        event.registerEntityRenderer(OtherSide.MIT_OLDER.get(), com.marco.otherside.client.renderer.MitOlderRenderer::new);
        event.registerEntityRenderer(OtherSide.PLAZA_MERCHANT.get(), com.marco.otherside.client.renderer.PlazaMerchantRenderer::new);
        event.registerEntityRenderer(OtherSide.HEARTH_VILLAGER.get(), com.marco.otherside.client.renderer.HearthVillagerRenderer::new);
        event.registerEntityRenderer(OtherSide.HEARTH_GUARD.get(), c -> new com.marco.otherside.client.renderer.HearthFolkRenderer<>(c, "hearth_guard"));
        event.registerEntityRenderer(OtherSide.HEARTH_BUILDER.get(), c -> new com.marco.otherside.client.renderer.HearthFolkRenderer<>(c, "hearth_builder"));
    }

    private void registerShaders(net.neoforged.neoforge.client.event.RegisterShadersEvent event) {
        try {
            com.marco.otherside.client.SpiritRoots.registerShader(event);
        } catch (java.io.IOException e) {
            OtherSide.LOGGER.error("Could not load the Spirit roots shader; using the plain translucent one", e);
        }
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(com.marco.otherside.client.hearth.LightRebirth.FLASH_LAYER, com.marco.otherside.client.hearth.LightRebirth::renderFlash);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.hearth.HearthTalk.LAYER,
                com.marco.otherside.client.hearth.HearthTalk::renderHud);
        event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.flesh.BloodScreen.LAYER, com.marco.otherside.client.flesh.BloodScreen::render);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.BenchHud.LAYER, com.marco.otherside.client.BenchHud::render);
        event.registerAboveAll(com.marco.otherside.client.AngelEffects.LAYER, com.marco.otherside.client.AngelEffects::renderFlash);
        event.registerAboveAll(BossCutscene.LAYER, CutsceneOverlay::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.AngelDeathCutscene.LAYER, com.marco.otherside.client.cutscene.AngelDeathCutscene::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.LockCutscene.LAYER, com.marco.otherside.client.cutscene.LockCutscene::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.AtlasRiteCutscene.LAYER, com.marco.otherside.client.cutscene.AtlasRiteCutscene::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.PortalCutscene.LAYER, com.marco.otherside.client.cutscene.PortalCutscene::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.ArrivalCutscene.LAYER, com.marco.otherside.client.cutscene.ArrivalCutscene::render);
        event.registerAboveAll(com.marco.otherside.client.cutscene.IslandIntro.LAYER, com.marco.otherside.client.cutscene.IslandIntro::render);
        event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "island_loading_fade"),
                com.marco.otherside.client.IslandLoadingScreen::renderAfter);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.SilhouetteHud.LAYER,
                com.marco.otherside.client.SilhouetteHud::render);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT, com.marco.otherside.client.SafChat.LAYER,
                com.marco.otherside.client.SafChat::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.BOSS_OVERLAY, com.marco.otherside.client.computer.GpsHud.LAYER,
                com.marco.otherside.client.computer.GpsHud::render);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT, com.marco.otherside.client.SafFightClient.LAYER,
                com.marco.otherside.client.SafFightClient::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.BOSS_OVERLAY,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "accessory_timers"), AccessoryHud::render);
        event.registerBelowAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "xray_flash"), XRayClient::renderFlash);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "xray_inspect"), XRayClient::renderInspect);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR, com.marco.otherside.client.magic.BuildClicks.LAYER,
                com.marco.otherside.client.magic.BuildClicks::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR, com.marco.otherside.client.accessory.SeraphWingClient.LAYER,
                com.marco.otherside.client.accessory.SeraphWingClient::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.magic.MagicClient.LAYER,
                com.marco.otherside.client.magic.MagicClient::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, com.marco.otherside.client.accessory.ElectricClient.LAYER,
                com.marco.otherside.client.accessory.ElectricClient::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR, com.marco.otherside.client.cyber.CyberClient.LAYER,
                com.marco.otherside.client.cyber.CyberClient::renderHud);
    }

    private void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.marco.otherside.client.model.HearthFolkModel.LAYER, com.marco.otherside.client.model.HearthFolkModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.PlazaMerchantModel.LAYER, com.marco.otherside.client.model.PlazaMerchantModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.armor.SubArmorLayer.INNER, com.marco.otherside.client.armor.SubArmorLayer::inner);
        event.registerLayerDefinition(com.marco.otherside.client.armor.SubArmorLayer.OUTER, com.marco.otherside.client.armor.SubArmorLayer::outer);
        event.registerLayerDefinition(com.marco.otherside.client.model.StoneMimicModel.LAYER_LOCATION, com.marco.otherside.client.model.StoneMimicModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.SafModel.LAYER_LOCATION, com.marco.otherside.client.model.SafModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.SafArmModel.LAYER_LOCATION, com.marco.otherside.client.model.SafArmModel::createBodyLayer);
        event.registerLayerDefinition(FleshFishModel.LAYER_LOCATION, FleshFishModel::createBodyLayer);
        event.registerLayerDefinition(FleshRatModel.LAYER_LOCATION, FleshRatModel::createBodyLayer);
        event.registerLayerDefinition(AgentB75Model.LAYER_LOCATION, AgentB75Model::createBodyLayer);
        event.registerLayerDefinition(AgentB75Model.SHIELD_LAYER_LOCATION, AgentB75Model::createShieldLayer);
        event.registerLayerDefinition(AgentDroneModel.LAYER_LOCATION, AgentDroneModel::createBodyLayer);
        event.registerLayerDefinition(AncientBladeModel.LAYER_LOCATION, AncientBladeModel::createBodyLayer);
        event.registerLayerDefinition(BladeFamiliarModel.LAYER_LOCATION, AncientBladeModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.TigerModel.LAYER_LOCATION, com.marco.otherside.client.model.TigerModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.CrocodileModel.LAYER_LOCATION, com.marco.otherside.client.model.CrocodileModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.flesh.FleshAmalgamModel.LAYER_LOCATION, com.marco.otherside.client.flesh.FleshAmalgamModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.flesh.BloodClotRenderer.LAYER, com.marco.otherside.client.flesh.BloodClotRenderer::createLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.FleshBruteModel.LAYER_LOCATION, com.marco.otherside.client.model.FleshBruteModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.HollowStalkerModel.LAYER_LOCATION, com.marco.otherside.client.model.HollowStalkerModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.HollowDeerModel.LAYER_LOCATION, com.marco.otherside.client.model.HollowDeerModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.IceMonsterModel.LAYER_LOCATION, com.marco.otherside.client.model.IceMonsterModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.ColossalDragonModel.LAYER_LOCATION, com.marco.otherside.client.model.ColossalDragonModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.NetherDragonModel.LAYER_LOCATION, com.marco.otherside.client.model.NetherDragonModel::createBodyLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.HumpbackWhaleModel.LAYER_LOCATION, com.marco.otherside.client.model.HumpbackWhaleModel::createBodyLayer);
        event.registerLayerDefinition(ButterflyModel.LAYER_LOCATION, ButterflyModel::createBodyLayer);
        event.registerLayerDefinition(PortalGuardianModel.LAYER_LOCATION, PortalGuardianModel::createBodyLayer);
        event.registerLayerDefinition(XRayMonocleLayer.LAYER_LOCATION, XRayMonocleLayer::createLayer);
        event.registerLayerDefinition(com.marco.otherside.client.renderer.EtherealGogglesLayer.LAYER_LOCATION, com.marco.otherside.client.renderer.EtherealGogglesLayer::createLayer);
        event.registerLayerDefinition(BoneNightmareModel.SKULL_LAYER, BoneNightmareModel::createSkullLayer);
        event.registerLayerDefinition(BoneNightmareModel.HAND_LAYER, BoneNightmareModel::createHandLayer);
        event.registerLayerDefinition(com.marco.otherside.client.model.TrainingDummyModel.LAYER_LOCATION, com.marco.otherside.client.model.TrainingDummyModel::createBodyLayer);
    }
}
