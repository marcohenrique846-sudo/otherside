package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.entity.LittleAngelEntity;
import com.marco.otherside.world.SkySanctuary;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.sanctuary.SanctuaryPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=sanctuary}, 1.57.0): the Star Atlas with the sealed Sky
 * Sanctuary and its panel, the seal breaking, the journey there, the island and the temple from several sides, and the
 * Seraph Wing beside a Little Angel turning each of its powers on a zombie ({@code run/screenshots/sanctuary_*.png}). Then quits.
 */
public final class SanctuaryDemo {

    private static int ticks;
    private static int arrivalShots;
    private static int titleTicks;
    private static int held;
    private static LittleAngelEntity angel;
    private static Mob dummy;

    private SanctuaryDemo() {
    }

    public static boolean enabled() {
        return "sanctuary".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        ticks++;
        int g = SanctuaryPlan.G;
        // the arrival: the beam falling, striking, and the island's title (held here until it has been seen)
        if (ticks > 155 && ticks < 300) {
            if (ticks == 156) {
                mc.options.hideGui = false;
            }
            float p = ArrivalCutscene.progress();
            if (arrivalShots == 0 && p >= 0.3F) {
                arrivalShots++;
                shot(mc, "sanctuary_beam_fall");
            } else if (arrivalShots == 1 && p >= 0.47F) {
                arrivalShots++;
                shot(mc, "sanctuary_beam_strike");
            } else if (arrivalShots == 2 && IslandIntro.isActive()) {
                if (++titleTicks == 30) {
                    arrivalShots++;
                    shot(mc, "sanctuary_title");
                }
            }
            if (ticks == 299) {
                if (arrivalShots < 3 && ++held < 600) {
                    ticks--;
                } else {
                    mc.options.hideGui = true;
                }
            }
        }
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.STAR_ATLAS.get()));
                player.getInventory().add(new ItemStack(OtherSide.CELESTIAL_KEY.get(), 1));
                player.getPersistentData().remove("otherside_atlas_opened"); // (sealed again, as for a new player)
                StarAtlas.sync(player, -1);
            });
            case 40 -> {
                StarAtlasScreen atlas = new StarAtlasScreen();
                atlas.skipIntro();
                mc.setScreen(atlas);
            }
            case 90 -> shot(mc, "sanctuary_atlas_sealed");
            case 92 -> {
                if (mc.screen instanceof StarAtlasScreen atlas) {
                    atlas.demoOpenPanel(StarAtlas.Place.SKY_SANCTUARY);
                }
            }
            case 104 -> shot(mc, "sanctuary_atlas_panel");
            case 106 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.getAbilities().instabuild = false;
                StarAtlas.unseal(player, StarAtlas.Place.SKY_SANCTUARY);
                player.getAbilities().instabuild = true;
            });
            case 116 -> shot(mc, "sanctuary_atlas_shake");
            case 126 -> shot(mc, "sanctuary_atlas_burst");
            case 150 -> shot(mc, "sanctuary_atlas_open");
            case 155 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.SKY_SANCTUARY));
            }
            case 300 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 14, 118.5D), new Vec3(0.5D, g + 22, 0.0D)));
            case 400 -> shot(mc, "sanctuary_front");
            case 405 -> server.execute(() -> view(server, uuid, new Vec3(118.0D, g + 92, 104.0D), new Vec3(0.5D, g + 6, -6.0D)));
            case 480 -> shot(mc, "sanctuary_aerial");
            case 485 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 13, 21.5D), new Vec3(0.5D, g + 14, -30.0D)));
            case 540 -> shot(mc, "sanctuary_arena");
            case 545 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 62, 34.0D), new Vec3(0.5D, g + 6, -4.0D)));
            case 600 -> shot(mc, "sanctuary_arena_above");
            case 605 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 13, -32.5D), new Vec3(0.5D, g + 14, -60.0D)));
            case 660 -> shot(mc, "sanctuary_throne");
            case 665 -> server.execute(() -> view(server, uuid, new Vec3(31.5D, g + 10, 12.5D), new Vec3(45.0D, g + 8, -4.0D)));
            case 720 -> shot(mc, "sanctuary_pool_room");
            case 725 -> server.execute(() -> view(server, uuid, new Vec3(-31.5D, g + 12, 6.5D), new Vec3(-48.0D, g + 8, -8.0D)));
            case 780 -> shot(mc, "sanctuary_library");
            case 785 -> server.execute(() -> view(server, uuid, new Vec3(60.0D, g + 18, 70.0D), new Vec3(34.0D, g + 12, 33.0D)));
            case 840 -> shot(mc, "sanctuary_court");
            case 845 -> server.execute(() -> view(server, uuid, new Vec3(150.0D, g - 30, 120.0D), new Vec3(0.0D, g - 5, 0.0D)));
            case 920 -> shot(mc, "sanctuary_below");
            case 925 -> server.execute(() -> {
                // the angel in its arena, still, against a zombie
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                level.getEntities(OtherSide.LITTLE_ANGEL.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
                Vec3 at = Vec3.atBottomCenterOf(SanctuaryPlan.ANGEL).add(0.0D, 1.0D, 0.0D);
                angel = OtherSide.LITTLE_ANGEL.get().create(level);
                angel.forceAttack(LittleAngelEntity.STATE_IDLE);
                angel.setNoAi(true);
                angel.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                angel.setYHeadRot(0.0F);
                angel.setYBodyRot(0.0F);
                level.addFreshEntity(angel);
                dummy = EntityType.ZOMBIE.create(level);
                dummy.setNoAi(true);
                dummy.setInvulnerable(true);
                dummy.moveTo(at.x, SanctuaryPlan.ARENA.getY(), at.z + 9.0D, 180.0F, 0.0F);
                level.addFreshEntity(dummy);
                angel.setTarget(dummy);
                view(server, uuid, at.add(-14.0D, 6.0D, 17.0D), at.add(1.0D, 3.0D, 2.0D));
            });
            case 985 -> shot(mc, "sanctuary_angel_arena");
            case 1000 -> {
                OtherSide.LOGGER.info("[sanctuary demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Puts the player at {@code eye}, looking at {@code at}. */
    private static void view(MinecraftServer server, UUID uuid, Vec3 eye, Vec3 at) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player == null) {
            return;
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        ServerLevel level = server.getLevel(SkySanctuary.LEVEL);
        player.teleportTo(level != null ? level : player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[sanctuary demo] {}", msg.getString()));
    }
}
