package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.entity.AgentB75Entity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=accessories}): in the dev world, equips the
 * Tentacle Pack and the Ancient Sword, screenshots the inventory with the accessory panel, the player raised on the
 * tentacles and Agent B-75 grabbing a husk, then takes everything back (game mode, accessories, entities) and quits.
 */
public final class AccessoryDemo {

    private static int ticks;
    private static final List<Entity> SPAWNED = new ArrayList<>();
    private static GameType previousMode;
    private static AgentB75Entity agent;
    private static Zombie husk;

    private AccessoryDemo() {
    }

    public static boolean enabled() {
        return "accessories".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        ticks++;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        switch (ticks) {
            case 80 -> server.execute(() -> prepare(server.getPlayerList().getPlayer(uuid)));
            case 90 -> mc.setScreen(new InventoryScreen(mc.player));
            case 100 -> shot(mc, "accessories_panel_empty");
            case 102 -> {
                mc.setScreen(null);
                server.execute(() -> equip(server.getPlayerList().getPlayer(uuid)));
            }
            case 108 -> mc.setScreen(new InventoryScreen(mc.player));
            case 118 -> shot(mc, "accessories_panel");
            case 120 -> {
                mc.setScreen(null);
                Accessories.setLifted(mc.player, true);
                PacketDistributor.sendToServer(new AccessoryPayloads.Lift(true));
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 160 -> shot(mc, "accessories_lifted");
            case 165 -> {
                Accessories.setLifted(mc.player, false);
                PacketDistributor.sendToServer(new AccessoryPayloads.Lift(false));
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> spawnAgent(server.getPlayerList().getPlayer(uuid)));
            }
            case 210 -> server.execute(() -> {
                if (agent != null && husk != null) {
                    agent.forceTentacleGrab(husk);
                }
            });
            case 230 -> shot(mc, "accessories_agent_tentacles");
            case 236 -> shot(mc, "accessories_agent_tentacles2");
            case 240 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 270 -> {
                OtherSide.LOGGER.info("[accessory demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[accessory demo] {}", msg.getString()));
    }

    private static void prepare(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
        player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D, player.getYRot(), 10.0F);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }

    /** Equips like a player would: right-click with each item in hand. */
    private static void equip(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ItemStack held = player.getMainHandItem().copy();
        for (ItemStack stack : new ItemStack[]{new ItemStack(OtherSide.TENTACLE_PACK.get()), new ItemStack(OtherSide.ANCIENT_SWORD.get())}) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            stack.use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        OtherSide.LOGGER.info("[accessory demo] equipped: {}", Accessories.of(player).getStackInSlot(Accessories.BACK));
    }

    private static void spawnAgent(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 a = player.position().add(forward.scale(9.0D)).add(right.scale(-3.0D));
        Vec3 h = player.position().add(forward.scale(6.0D)).add(right.scale(5.0D));
        agent = OtherSide.AGENT_B75.get().create(level);
        husk = EntityType.HUSK.create(level);
        if (agent == null || husk == null) {
            return;
        }
        BlockPos ag = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(a));
        BlockPos hg = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(h));
        agent.moveTo(ag.getX() + 0.5D, ag.getY(), ag.getZ() + 0.5D, player.getYRot() + 120.0F, 0.0F);
        husk.moveTo(hg.getX() + 0.5D, hg.getY(), hg.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(agent);
        level.addFreshEntity(husk);
        SPAWNED.add(agent);
        SPAWNED.add(husk);
        agent.wakeUp(husk);
    }

    private static void restore(ServerPlayer player) {
        for (Entity entity : SPAWNED) {
            entity.discard();
        }
        SPAWNED.clear();
        if (player == null) {
            return;
        }
        var inv = Accessories.of(player);
        inv.setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
        inv.setStackInSlot(Accessories.BLADE, ItemStack.EMPTY);
        Accessories.setLifted(player, false);
        if (previousMode != null) {
            player.setGameMode(previousMode);
        }
        OtherSide.LOGGER.info("[accessory demo] world restored");
    }
}
