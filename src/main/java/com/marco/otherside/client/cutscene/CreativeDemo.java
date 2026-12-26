package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=creative}): opens the creative inventory on the mod's
 * tab (its sections and banners), at the top and scrolled down to the technology part. Screenshots
 * {@code run/screenshots/creative_*.png}; then puts the game mode back and quits.
 */
public final class CreativeDemo {

    private static int ticks;
    private static GameType previousMode = GameType.SURVIVAL;

    private CreativeDemo() {
    }

    public static boolean enabled() {
        return "creative".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        ticks++;
        switch (ticks) {
            case 20 -> server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    previousMode = player.gameMode.getGameModeForPlayer();
                    player.setGameMode(GameType.CREATIVE);
                }
            });
            case 40 -> {
                var screen = new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true);
                mc.setScreen(screen);
                try {
                    var select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
                    select.setAccessible(true);
                    select.invoke(screen, OtherSide.OTHERSIDE_TAB.get());
                } catch (ReflectiveOperationException e) {
                    OtherSide.LOGGER.error("[creative demo] could not select the tab", e);
                }
            }
            case 55 -> shot(mc, "creative_tab_top");
            case 57 -> {
                if (mc.screen instanceof CreativeModeInventoryScreen screen) {
                    screen.mouseScrolled(screen.getGuiLeft() + 80, screen.getGuiTop() + 50, 0.0D, -10.0D);
                }
            }
            case 65 -> shot(mc, "creative_tab_tech");
            case 157 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.setGameMode(previousMode);
                    }
                });
            }
            case 180 -> {
                OtherSide.LOGGER.info("[creative demo] done");
                mc.stop();
            }
            default -> {
                // the rest of the tab, five rows at a time
                if (ticks >= 67 && ticks < 155 && mc.screen instanceof CreativeModeInventoryScreen screen) {
                    int step = (ticks - 67) % 8;
                    if (step == 0) {
                        screen.mouseScrolled(screen.getGuiLeft() + 80, screen.getGuiTop() + 50, 0.0D, -5.0D);
                    } else if (step == 5) {
                        shot(mc, "creative_tab_page_" + (ticks - 67) / 8);
                    }
                }
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[creative demo] {}", msg.getString()));
    }
}
