package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryLevel;
import com.marco.otherside.client.accessory.LevelHud;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=levels}): on an invisible barrier platform high
 * in the sky, puts a level 1 Fairy with 7 of its 20 flights on the player's back and screenshots it, the level panel
 * in the inventory, a Power Bribe raising it to the Dark Fairy, the level 2 panel, the dark orb and its aura around
 * the player in flight. Then gives back what the player wore, their hand, game mode and place, removes the platform
 * and quits. Screenshots: {@code run/screenshots/level_*.png}.
 */
public final class LevelDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static BlockPos platform;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousBack = ItemStack.EMPTY;
    private static ItemStack previousHand = ItemStack.EMPTY;

    private LevelDemo() {
    }

    public static boolean enabled() {
        return "levels".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 40 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 60 -> shot(mc, "level_fairy_1");
            case 62 -> {
                mc.options.hideGui = false;
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case 66 -> showPanel(mc);
            case 72 -> shot(mc, "level_hud_1");
            case 74 -> {
                LevelHud.forcedStack = ItemStack.EMPTY;
                mc.setScreen(null);
                mc.options.hideGui = true;
            }
            case 80 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.getMainHandItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND); // the Power Bribe
                }
            });
            case 84 -> shot(mc, "level_up");
            case 100 -> {
                mc.options.hideGui = false;
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case 104 -> showPanel(mc);
            case 110 -> shot(mc, "level_hud_2");
            case 112 -> {
                LevelHud.forcedStack = ItemStack.EMPTY;
                mc.setScreen(null);
                mc.options.hideGui = true;
            }
            case 125 -> shot(mc, "level_fairy_2");
            case 127 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.teleportTo(player.getX(), player.getY() + 3.0D, player.getZ());
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                }
            });
            case 150 -> shot(mc, "level_fairy_2_aura_front");
            case 152 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 165 -> shot(mc, "level_fairy_2_aura_back");
            case 167 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 170 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 190 -> {
                OtherSide.LOGGER.info("[level demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** The level panel of the worn Fairy, beside the inventory (as if G were held over it). */
    private static void showPanel(Minecraft mc) {
        if (mc.player == null || !(mc.screen instanceof InventoryScreen inventory)) {
            return;
        }
        LevelHud.forcedStack = Accessories.of(mc.player).getStackInSlot(Accessories.BACK);
        LevelHud.forcedX = inventory.getGuiLeft() + 20;
        LevelHud.forcedY = inventory.getGuiTop() + 10;
        OtherSide.LOGGER.info("[level demo] panel for {} {}", LevelHud.forcedStack, AccessoryLevel.of(LevelHud.forcedStack));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[level demo] {}", msg.getString()));
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.serverLevel().setDayTime(13000L); // dusk: the dark orb and its aura against the evening sky
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
        previousHand = player.getMainHandItem().copy();
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        ItemStack fairy = new ItemStack(OtherSide.FAIRY.get());
        fairy.set(OtherSide.ACCESSORY_LEVEL.get(), new AccessoryLevel(1, 7));
        Accessories.of(player).setStackInSlot(Accessories.BACK, fairy);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.POWER_BRIBE.get()));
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
        Accessories.of(player).setStackInSlot(Accessories.BACK, previousBack);
        player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.setGameMode(previousMode);
        player.setInvulnerable(false);
        player.teleportTo(player.serverLevel(), startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        player.serverLevel().setDayTime(6000L);
        OtherSide.LOGGER.info("[level demo] player restored");
    }
}
