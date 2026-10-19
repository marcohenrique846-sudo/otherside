package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.ParticleSettings;
import com.marco.otherside.client.ParticleSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=particles}): the Options screen with the particle
 * settings button beside "Video Settings..." and the particle settings screen ({@code run/screenshots/particles_*.png});
 * then, in the wind, how many particles there are with each setting (in the log). The player's own setting is left as
 * it was.
 */
public final class ParticleDemo {

    private static int ticks;

    private ParticleDemo() {
    }

    public static boolean enabled() {
        return "particles".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        ticks++;
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                OtherSide.LOGGER.info("[particles demo] saved setting: {}", ParticleSettings.level());
                mc.setScreen(new OptionsScreen(null, mc.options));
            }
            case 30 -> shot(mc, "particles_options");
            case 32 -> mc.setScreen(new ParticleSettingsScreen(mc.screen));
            case 42 -> shot(mc, "particles_screen");
            case 44 -> {
                mc.setScreen(null);
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather wind 3000"));
                ParticleSettings.forced = ParticleSettings.Level.OFF;
            }
            case 400 -> {
                log(mc);
                ParticleSettings.forced = ParticleSettings.Level.OPTIMIZED;
            }
            case 600 -> {
                log(mc);
                ParticleSettings.forced = ParticleSettings.Level.DEFAULT;
            }
            case 800 -> {
                log(mc);
                ParticleSettings.forced = null;
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather clear"));
            }
            case 820 -> {
                OtherSide.LOGGER.info("[particles demo] done, setting back to {}", ParticleSettings.level());
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void log(Minecraft mc) {
        OtherSide.LOGGER.info("[particles demo] {}: wind {}, particles {}", ParticleSettings.level(),
                com.marco.otherside.client.WindClient.strength(1.0F), mc.particleEngine.countParticles());
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[particles demo] {}", msg.getString()));
    }
}
