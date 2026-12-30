package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.BatWingsClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=wings}): in the dev world, puts the Bat Wings on the
 * player (in survival) on an invisible barrier platform high in the sky (clear of trees and vines) and screenshots them folded, flapping in the air (front and back) and gliding (as the glide
 * opens and at speed), logging the glide's speed as it builds up; then gives back what the player wore, their game
 * mode and place, removes the platform and quits. Screenshots: {@code run/screenshots/wings_*.png}.
 */
public final class BatWingsDemo {

    private static int ticks;
    private static int waited;
    private static Vec3 startPos;
    private static BlockPos platform;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousBack = ItemStack.EMPTY;

    private BatWingsDemo() {
    }

    public static boolean enabled() {
        return "wings".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (ticks == 49 && waited++ < 80 || ticks == 71 && waited++ < 110) {
            ticks--; // (the land and the platform take their time)
        }
        if (ticks >= 106 && ticks <= 170 && ticks % 4 == 2) {
            OtherSide.LOGGER.info("[wings demo] tick {}: gliding={} speed={}", ticks, mc.player.isFallFlying(),
                    String.format("%.3f", mc.player.getDeltaMovement().length()));
        }
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
            }
            case 30 -> server.execute(() -> equip(server.getPlayerList().getPlayer(uuid)));
            case 40 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 50 -> shot(mc, "wings_folded_back");
            case 52 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 60 -> shot(mc, "wings_folded_front");
            case 62 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.teleportTo(player.getX(), player.getY() + 3.0D, player.getZ());
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                }
            });
            case 72, 74, 76, 78 -> shot(mc, "wings_flap_front_" + (ticks - 72) / 2);
            case 80 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 88, 90, 92 -> shot(mc, "wings_flap_back_" + (ticks - 88) / 2);
            case 95 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.teleportTo(player.serverLevel(), player.getX(), player.getY() + 50.0D, player.getZ(), startYaw, 15.0F);
                }
            });
            case 105 -> BatWingsClient.toggleGlide(mc.player);
            case 108 -> shot(mc, "wings_glide_open");
            case 140 -> shot(mc, "wings_glide_fast_back");
            case 142 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 150 -> shot(mc, "wings_glide_front");
            case 160 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 171 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 190 -> {
                OtherSide.LOGGER.info("[wings demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[wings demo] {}", msg.getString()));
    }

    private static void equip(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.serverLevel().setDayTime(6000L);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.BAT_WINGS.get()));
        platform = BlockPos.containing(player.getX(), Math.min(player.getY() + 60.0D, 250.0D), player.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-3, 0, -3), platform.offset(3, 0, 3))) {
            player.serverLevel().setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        }
        player.teleportTo(player.serverLevel(), platform.getX() + 0.5D, platform.getY() + 1.0D, platform.getZ() + 0.5D, startYaw, 10.0F);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        Accessories.setGliding(player, false);
        if (platform != null) {
            for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-3, 0, -3), platform.offset(3, 0, 3))) {
                player.serverLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        Accessories.of(player).setStackInSlot(Accessories.BACK, previousBack);
        player.setGameMode(previousMode);
        player.setInvulnerable(false);
        player.teleportTo(player.serverLevel(), startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[wings demo] player restored");
    }
}
