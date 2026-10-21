package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.WindClient;
import com.marco.otherside.entity.AncientBladeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=arena}): puts the Ancient Blade's arena (the
 * ancestral prison) by the player and screenshots its blue lights from above and by the dais, asleep and awake
 * ({@code run/screenshots/arena_*.png}), then a column's wall post in a strong wind, twice (it must not sway), and quits.
 */
public final class ArenaDemo {

    private static int ticks;
    /** The arena's corner (its floor is one block up from here). */
    private static BlockPos origin;

    private ArenaDemo() {
    }

    public static boolean enabled() {
        return "arena".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (BossCutscene.isActive()) {
            return;
        }
        ticks++;
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
            }
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                level.setDayTime(18000L);
                // blades left by an earlier run (awake ones would cut the flight)
                level.getEntities(OtherSide.ANCIENT_BLADE.get(), blade -> true).forEach(net.minecraft.world.entity.Entity::discard);
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
                origin = ground.offset(-31, -1, 8);
                StructureTemplate template = level.getStructureManager().getOrCreate(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancestral_sword"));
                template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
                OtherSide.LOGGER.info("[arena demo] arena at {}", origin);
            });
            case 60 -> look(server, uuid, 0.5D, 34.0D, -46.0D, 0.0F, 32.0F);
            case 120 -> shot(mc, "arena_overview");
            case 125 -> look(server, uuid, 0.5D, 4.0D, -9.0D, 0.0F, 12.0F);
            case 165 -> shot(mc, "arena_dais");
            // a column's wall post (with candles) in a strong wind: twice, it must not sway
            case 170 -> {
                WindClient.forced = 1.0F;
                look(server, uuid, -14.5D, 2.2D, -5.5D, 0.0F, 8.0F);
            }
            case 220 -> shot(mc, "arena_wall_a");
            case 227 -> shot(mc, "arena_wall_b");
            case 230 -> {
                WindClient.forced = -1.0F;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        for (AncientBladeEntity blade : player.serverLevel().getEntitiesOfClass(AncientBladeEntity.class, new AABB(origin).inflate(64.0D))) {
                            blade.awaken(null);
                        }
                    }
                });
            }
            // (waits out the blade's cutscene, which also cuts the flight for a while)
            case 235 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.setGameMode(GameType.SPECTATOR);
                }
            });
            case 240 -> look(server, uuid, 0.5D, 34.0D, -46.0D, 0.0F, 32.0F);
            case 300 -> shot(mc, "arena_awake");
            case 310 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.serverLevel().getEntities(OtherSide.ANCIENT_BLADE.get(), blade -> true).forEach(net.minecraft.world.entity.Entity::discard);
                    player.setGameMode(GameType.CREATIVE);
                }
            });
            case 320 -> {
                OtherSide.LOGGER.info("[arena demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Puts the player at the arena's middle plus (dx, dy, dz), looking that way. */
    private static void look(MinecraftServer server, UUID uuid, double dx, double dy, double dz, float yaw, float pitch) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null && origin != null) {
                player.teleportTo(player.serverLevel(), origin.getX() + 31 + dx, origin.getY() + 2 + dy, origin.getZ() + 31 + dz, yaw, pitch);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[arena demo] {}", msg.getString()));
    }
}
