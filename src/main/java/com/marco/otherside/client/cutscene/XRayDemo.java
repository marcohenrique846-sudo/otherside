package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.XRayClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=xray}): on a barrier platform high in the sky, puts
 * the X-Ray Vision on the player's head, with creatures around (one hidden behind a stone wall), and screenshots the
 * monocle on the face, the head slot in the accessory panel, the reveal (purple outlines through the wall, the flash),
 * the outlines gone after 2 s and the recharge message. Then gives everything back, removes what it placed and quits.
 * Screenshots: {@code run/screenshots/xray_*.png}.
 */
public final class XRayDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static BlockPos platform;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousHead = ItemStack.EMPTY;
    private static final List<Mob> MOBS = new ArrayList<>();

    private XRayDemo() {
    }

    public static boolean enabled() {
        return "xray".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 60 -> shot(mc, "xray_monocle_front");
            case 62 -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case 70 -> shot(mc, "xray_panel");
            case 72 -> mc.setScreen(null);
            case 80 -> shot(mc, "xray_before");
            case 82 -> XRayClient.trigger();
            case 86 -> shot(mc, "xray_reveal_flash");
            case 100 -> shot(mc, "xray_reveal");
            case 135 -> shot(mc, "xray_after");
            case 137 -> XRayClient.trigger(); // still recharging
            case 141 -> shot(mc, "xray_recharging");
            case 150 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 170 -> {
                OtherSide.LOGGER.info("[xray demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[xray demo] {}", msg.getString()));
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousHead = Accessories.of(player).getStackInSlot(Accessories.HEAD).copy();
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        Accessories.of(player).setStackInSlot(Accessories.HEAD, new ItemStack(OtherSide.XRAY_MONOCLE.get()));
        platform = BlockPos.containing(player.getX(), Math.min(player.getY() + 60.0D, 250.0D), player.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-6, 0, -6), platform.offset(6, 0, 10))) {
            level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), 2);
        }
        // A stone wall ahead (south) with a creature hidden behind it
        for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-3, 1, 5), platform.offset(3, 4, 5))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        }
        spawn(level, EntityType.ZOMBIE, platform.offset(0, 1, 8));
        spawn(level, EntityType.SKELETON, platform.offset(-5, 1, 3));
        spawn(level, EntityType.CREEPER, platform.offset(5, 1, 3));
        spawn(level, EntityType.SPIDER, platform.offset(2, 1, 9));
        // Facing south, toward the wall
        player.teleportTo(level, platform.getX() + 0.5D, platform.getY() + 1.0D, platform.getZ() + 0.5D, 0.0F, 5.0F);
    }

    private static void spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(level);
        if (mob != null) {
            mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 180.0F, 0.0F);
            mob.setNoAi(true);
            mob.setInvulnerable(true);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            MOBS.add(mob);
        }
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        MOBS.forEach(Mob::discard);
        MOBS.clear();
        if (platform != null) {
            for (BlockPos pos : BlockPos.betweenClosed(platform.offset(-6, 0, -6), platform.offset(6, 4, 10))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        Accessories.of(player).setStackInSlot(Accessories.HEAD, previousHead);
        player.getCooldowns().removeCooldown(OtherSide.XRAY_MONOCLE.get());
        player.setGameMode(previousMode);
        player.setInvulnerable(false);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[xray demo] player restored");
    }
}
