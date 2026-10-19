package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=bats}): logs the ambient spawn list at the player
 * and, for two minutes, how many bats and red bats are alive in the loaded world, then quits.
 */
public final class BatProbe {

    private static int ticks;

    private BatProbe() {
    }

    public static boolean enabled() {
        return "bats".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    var biome = player.serverLevel().getBiome(player.blockPosition().below(30));
                    OtherSide.LOGGER.info("[bat probe] ambient spawns in {}: {}", biome.unwrapKey().orElse(null),
                            biome.value().getMobSettings().getMobs(MobCategory.AMBIENT).unwrap());
                }
            });
        }
        if (ticks % 200 == 0) {
            server.execute(() -> {
                ServerLevel level = server.overworld();
                int bats = 0;
                int red = 0;
                for (var e : level.getAllEntities()) {
                    if (e.getType() == EntityType.BAT) {
                        bats++;
                    } else if (e.getType() == OtherSide.RED_BAT.get()) {
                        red++;
                    }
                }
                OtherSide.LOGGER.info("[bat probe] t={} bats={} red_bats={}", ticks, bats, red);
            });
        }
        if (ticks == 2410) {
            OtherSide.LOGGER.info("[bat probe] done");
            mc.stop();
        }
    }
}
