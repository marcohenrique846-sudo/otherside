package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.AtlasPagesScreen;
import com.marco.otherside.client.MitDialogueScreen;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.entity.MitOlderEntity;
import com.marco.otherside.world.FountainPlaza;
import com.marco.otherside.world.OlderMitQuest;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaNook;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import com.marco.otherside.worldgen.radiant.RadiantPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only (1.91.0). {@code ./gradlew runClient -PcutsceneDemo=radiant}: the older Mit's nook, her talking, her
 * improving the atlas (a picture every ten ticks), then both atlases, their leaves, and the two new isles;
 * {@code -PcutsceneDemo=radiantrite} only the nook and the cutscene; {@code radiantisles} only the books and the isles. Then quits.
 */
public final class RadiantDemo {

    private static int ticks;
    private static int step;
    private static int wait;
    private static int riteShot = -1;

    private RadiantDemo() {
    }

    private static String demo() {
        return System.getProperty("otherside.cutsceneDemo", "");
    }

    public static boolean enabled() {
        return demo().startsWith("radiant");
    }

    private interface Act {
        void run(Minecraft mc, MinecraftServer server, UUID uuid);
    }

    /** What to do, and how many ticks to wait after it. */
    private record Step(int after, Act act) {
    }

    private static final java.util.List<Step> STEPS = new java.util.ArrayList<>();

    private static void add(int after, Act act) {
        STEPS.add(new Step(after, act));
    }

    private static void look(String name, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level, int wait, Vec3 eye, Vec3 at) {
        add(wait, (mc, server, uuid) -> server.execute(() -> view(server, uuid, level, eye, at)));
        add(3, (mc, server, uuid) -> shot(mc, name));
    }

    private static void plan() {
        double g = PlazaPlan.G;
        boolean rite = !demo().equals("radiantisles");
        boolean isles = !demo().equals("radiantrite");
        add(20, (mc, server, uuid) -> {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.getInventory().clearContent();
                player.getInventory().setItem(0, new ItemStack(OtherSide.STAR_ATLAS.get()));
                player.getPersistentData().remove("otherside_mit_older");
            });
        });
        Vec3 mit = FountainPlaza.olderMitHome();
        if (rite) {
            var plaza = FountainPlaza.LEVEL;
            look("radiant_01_rock", plaza, 240, new Vec3(-31.0D, g + 4.0D, -20.0D), new Vec3(-48.0D, g + 2.5D, -30.0D));
            look("radiant_02_door", plaza, 60, new Vec3(-39.5D, g + 2.6D, -29.0D), new Vec3(-48.0D, g + 1.0D, -29.0D));
            look("radiant_03_stair", plaza, 60, new Vec3(-47.0D, g + 2.6D, -29.0D), new Vec3(-60.0D, g - 11.0D, -29.0D));
            add(5, (mc, server, uuid) -> server.execute(() -> FountainPlaza.populateNook(server.getLevel(plaza))));
            look("radiant_04_grotto", plaza, 60, new Vec3(-63.5D, g - 11.0D, -29.0D), mit.add(0.0D, 1.6D, 0.0D));
            look("radiant_05_grotto_back", plaza, 60, new Vec3(-83.0D, g - 9.0D, -25.0D), mit.add(3.0D, 1.0D, 0.0D));
            look("radiant_06_mit", plaza, 40, mit.add(2.6D, 1.6D, 0.7D), mit.add(0.0D, 1.1D, 0.0D));
            look("radiant_07_mit_face", plaza, 40, mit.add(1.1D, 1.75D, 0.25D), mit.add(0.0D, 1.6D, 0.0D));
            look("radiant_08_mit_side", plaza, 40, mit.add(0.6D, 1.4D, 2.6D), mit.add(0.0D, 1.1D, 0.0D));
            look("radiant_09_mit_back", plaza, 40, mit.add(-2.6D, 1.8D, 0.9D), mit.add(0.0D, 1.1D, 0.0D));
            add(20, (mc, server, uuid) -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.SURVIVAL);
                player.teleportTo(server.getLevel(plaza), mit.x + 3.5D, mit.y, mit.z, 90.0F, 0.0F);
            }));
            add(50, (mc, server, uuid) -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                var her = server.getLevel(plaza).getEntitiesOfClass(MitOlderEntity.class, player.getBoundingBox().inflate(16.0D));
                OtherSide.LOGGER.info("[radiant demo] she says {}", her.isEmpty() ? "nothing: not there" : OlderMitQuest.talk(player, her.get(0)));
            }));
            add(5, (mc, server, uuid) -> shot(mc, "radiant_10_talk"));
            add(10, (mc, server, uuid) -> {
                // to the end of what she says, as a click would
                for (int i = 0; i < 12 && mc.screen instanceof MitDialogueScreen; i++) {
                    mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, 0, 0);
                }
                mc.options.hideGui = false;
                riteShot = 0;
            });
            add(290, (mc, server, uuid) -> {
            });
            add(10, (mc, server, uuid) -> {
                riteShot = -1;
                shot(mc, "radiant_12_done");
                OtherSide.LOGGER.info("[radiant demo] in hand now: {}", mc.player.getInventory().getItem(0));
            });
            add(5, (mc, server, uuid) -> mc.setScreen(null));
        }
        if (isles) {
            add(30, (mc, server, uuid) -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.getInventory().setItem(0, new ItemStack(OtherSide.STAR_ATLAS.get()));
                StarAtlas.sync(player, -1);
            }));
            books("star", false);
            add(20, (mc, server, uuid) -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.getInventory().setItem(0, new ItemStack(OtherSide.RADIANT_ATLAS.get()));
                StarAtlas.sync(player, -1);
            }));
            books("radiant", true);
            double h = RadiantPlan.G;
            for (var place : new StarAtlas.Place[]{StarAtlas.Place.CRYSTAL_GARDEN, StarAtlas.Place.STAR_OBSERVATORY}) {
                String n = "radiant_3_" + place.id();
                add(25, (mc, server, uuid) -> server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), place)));
                add(260, (mc, server, uuid) -> shot(mc, n + "_loading"));
                add(3, (mc, server, uuid) -> shot(mc, n + "_arrived"));
                look(n + "_air", place.dimension, 120, new Vec3(48.0D, h + 42.0D, 66.0D), new Vec3(0.0D, h + 8.0D, -4.0D));
                look(n + "_west", place.dimension, 80, new Vec3(-44.0D, h + 14.0D, 30.0D), new Vec3(0.0D, h + 8.0D, -6.0D));
                look(n + "_near", place.dimension, 60, new Vec3(3.0D, h + 3.0D, 22.0D), new Vec3(0.0D, h + 11.0D, -8.0D));
                look(n + "_chest", place.dimension, 60, place == StarAtlas.Place.CRYSTAL_GARDEN ? new Vec3(1.5D, h + 4.0D, -23.0D) : new Vec3(6.0D, h + 3.5D, 1.0D),
                        place == StarAtlas.Place.CRYSTAL_GARDEN ? new Vec3(0.5D, h + 2.5D, -16.0D) : new Vec3(-2.0D, h + 4.0D, -14.0D));
            }
        }
    }

    private static void books(String name, boolean radiant) {
        add(12, (mc, server, uuid) -> {
            mc.options.hideGui = false;
            mc.setScreen(new StarAtlasScreen(radiant));
        });
        add(2, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_opening"));
        add(100, (mc, server, uuid) -> {
        });
        add(3, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_galaxy"));
        add(20, (mc, server, uuid) -> mc.setScreen(new AtlasPagesScreen(mc.screen, radiant)));
        for (int i = 0; i < (radiant ? 12 : 7); i++) {
            int leaf = i;
            if (radiant && i > 1 && i < 6) {
                continue; // the same as in the other one
            }
            add(4, (mc, server, uuid) -> ((AtlasPagesScreen) mc.screen).show(leaf));
            add(3, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_leaf_" + (leaf + 1)));
        }
        add(3, (mc, server, uuid) -> {
            ((AtlasPagesScreen) mc.screen).show(2);
            ((AtlasPagesScreen) mc.screen).turn(1);
        });
        add(3, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_turning"));
        add(3, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_turning2"));
        add(5, (mc, server, uuid) -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        });
        // in the hand
        add(20, (mc, server, uuid) -> mc.options.hideGui = false);
        add(3, (mc, server, uuid) -> shot(mc, "radiant_2_" + name + "_hand"));
        add(3, (mc, server, uuid) -> mc.options.hideGui = true);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null || server == null) {
            return;
        }
        if (++ticks < 40) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan();
        }
        if (AtlasRiteCutscene.isActive() && riteShot >= 0) {
            int at = (int) (AtlasRiteCutscene.seconds(0.0F) * 20.0F);
            if (at / 10 > riteShot) {
                riteShot = at / 10;
                shot(mc, String.format(java.util.Locale.ROOT, "radiant_11_rite_%03d", riteShot * 10));
            }
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (step >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step s = STEPS.get(step++);
        wait = s.after();
        s.act().run(mc, server, mc.player.getUUID());
    }

    private static void view(MinecraftServer server, UUID uuid, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, Vec3 eye, Vec3 at) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        ServerLevel level = server.getLevel(dimension);
        if (player == null || level == null) {
            return;
        }
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
        Vec3 to = at.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[radiant demo] {}", msg.getString()));
    }
}
