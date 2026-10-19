package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.FairyFlight;
import com.marco.otherside.client.accessory.XRayClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=hud}): on a barrier platform in the sky, wears the
 * Fairy and the X-Ray Vision and screenshots the loading circles in the corner of the screen: the Fairy's flight and
 * the X-Ray reveal counting down, both recharging, the flash when the Fairy is ready again; then the inventory with
 * the new sprites (Fairy, Dark Fairy, Butterfly Body, Bat Wings, Red Bat Wing). Gives everything back and quits.
 * Screenshots: {@code run/screenshots/hud_*.png}.
 */
public final class HudDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static BlockPos platform;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousBack = ItemStack.EMPTY;
    private static ItemStack previousHead = ItemStack.EMPTY;
    private static final ItemStack[] previousRow = new ItemStack[9];

    private HudDemo() {
    }

    public static boolean enabled() {
        return "hud".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        ticks++;
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 45 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.getAbilities().flying = true; // take-off: the Fairy's 30 s start
                    player.onUpdateAbilities();
                }
            });
            case 60 -> XRayClient.trigger();
            case 70 -> shot(mc, "hud_flying_reveal");
            case 80 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    FairyFlight.of(player).setForTesting(FairyFlight.Phase.RECHARGING, 200);
                }
            });
            case 140 -> shot(mc, "hud_recharging");
            case 142 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    FairyFlight.of(player).setForTesting(FairyFlight.Phase.RECHARGING, 3);
                }
            });
            case 148 -> shot(mc, "hud_ready_flash");
            case 150 -> mc.setScreen(new InventoryScreen(mc.player));
            case 156 -> shot(mc, "hud_inventory");
            case 158 -> mc.setScreen(null);
            case 160 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 180 -> {
                OtherSide.LOGGER.info("[hud demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[hud demo] {}", msg.getString()));
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.serverLevel().setDayTime(6000L);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
        previousHead = Accessories.of(player).getStackInSlot(Accessories.HEAD).copy();
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        FairyFlight.of(player).setForTesting(FairyFlight.Phase.READY, 0);
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.FAIRY.get()));
        Accessories.of(player).setStackInSlot(Accessories.HEAD, new ItemStack(OtherSide.XRAY_MONOCLE.get()));
        // The new sprites in the hotbar
        ItemStack dark = new ItemStack(OtherSide.FAIRY.get());
        dark.set(OtherSide.ACCESSORY_LEVEL.get(), new com.marco.otherside.accessory.AccessoryLevel(2, 0));
        ItemStack[] row = {new ItemStack(OtherSide.FAIRY.get()), dark, new ItemStack(OtherSide.BUTTERFLY_BODY.get()),
                new ItemStack(OtherSide.BAT_WINGS.get()), new ItemStack(OtherSide.RED_BAT_WING.get())};
        for (int i = 0; i < 9; i++) {
            previousRow[i] = player.getInventory().getItem(i).copy();
            player.getInventory().setItem(i, i < row.length ? row[i] : ItemStack.EMPTY);
        }
        platform = BlockPos.containing(player.getX(), Math.min(player.getY() + 60.0D, 250.0D), player.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-3, 0, -3), platform.offset(3, 0, 3))) {
            player.serverLevel().setBlock(pos, Blocks.BARRIER.defaultBlockState(), 2);
        }
        player.teleportTo(player.serverLevel(), platform.getX() + 0.5D, platform.getY() + 1.0D, platform.getZ() + 0.5D, startYaw, 10.0F);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        if (platform != null) {
            for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-3, 0, -3), platform.offset(3, 0, 3))) {
                player.serverLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, previousRow[i]);
        }
        Accessories.of(player).setStackInSlot(Accessories.BACK, previousBack);
        Accessories.of(player).setStackInSlot(Accessories.HEAD, previousHead);
        player.getCooldowns().removeCooldown(OtherSide.XRAY_MONOCLE.get());
        FairyFlight.of(player).setForTesting(FairyFlight.Phase.READY, 0);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.setGameMode(previousMode);
        player.setInvulnerable(false);
        player.teleportTo(player.serverLevel(), startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[hud demo] player restored");
    }
}
