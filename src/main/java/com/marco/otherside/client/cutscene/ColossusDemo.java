package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.client.colossus.ColossusSenses;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.world.ColossusIsle;
import com.marco.otherside.world.StarAtlas;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;
import java.util.function.Function;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=colossus}): travels to the Colossus Isle through the
 * atlas, looks at the colossus from the side, ahead, below and afar, at its prints and the isle's rim; stands on its back
 * and logs that it is carried and can walk (sneaking too); climbs one of its roots; opens its bestiary page and the atlas;
 * and shows the Little Angel's boss bar ({@code run/screenshots/colossus_*.png}). Then quits.
 */
public final class ColossusDemo {

    private static int ticks;
    private static int wait;
    private static Vec3 localBefore;
    private static ServerBossEvent bar;

    private ColossusDemo() {
    }

    public static boolean enabled() {
        return "colossus".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static void log(String text) {
        OtherSide.LOGGER.info("[colossus demo] {}", text);
    }

    private static Vec3 local(Minecraft mc) {
        return ColossusWalk.frame(mc.level.getGameTime()).toLocal(mc.player.position());
    }

    private static String fmt(Vec3 v) {
        return String.format(java.util.Locale.ROOT, "(%.2f, %.2f, %.2f)", v.x, v.y, v.z);
    }

    /** Puts the player (a spectator) at a spot of the colossus's frame, looking at another. */
    private static void view(MinecraftServer server, UUID uuid, Function<ColossusWalk.Frame, Vec3> from,
                             Function<ColossusWalk.Frame, Vec3> at) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
            player.setGameMode(GameType.SPECTATOR);
            // where it will be when the picture is taken
            ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 90);
            Vec3 eye = from.apply(frame);
            Vec3 look = at.apply(frame).subtract(eye);
            float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
            player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, yaw, pitch);
        });
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (BossCutscene.isActive() || ArrivalCutscene.isActive() || IslandIntro.isActive()) {
            return;
        }
        ticks++;
        // waits for the isle
        if (ticks == 200 && !ColossusIsle.here(mc.level) && wait++ < 1200) {
            ticks--;
            return;
        }
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.renderDistance().set(16);
            }
            case 40 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.STAR_ATLAS.get()));
                log("travel " + StarAtlas.travel(player, StarAtlas.Place.COLOSSUS_ISLE));
            });
            case 30 -> mc.setScreen(new com.marco.otherside.client.IslandLoadingScreen(StarAtlas.Place.COLOSSUS_ISLE, () -> false,
                    net.minecraft.client.gui.screens.ReceivingLevelScreen.Reason.OTHER));
            case 37 -> {
                shot(mc, "loading");
                mc.setScreen(null);
            }
            case 260 -> {
                log("arrived in " + mc.level.dimension().location() + " at " + mc.player.position());
                mc.options.hideGui = true;
                shot(mc, "arrival");
            }
            case 265 -> view(server, uuid, f -> f.toWorld(125.0D, 62.0D, 25.0D), f -> f.toWorld(0.0D, 36.0D, 0.0D));
            case 560 -> {
                var model = com.marco.otherside.client.colossus.ColossusModel.get();
                int quads = model.island.size() + model.water.size() + model.body.size() + model.head.size() + model.jaw.size()
                        + model.tail.size() + model.thighs.stream().mapToInt(java.util.List::size).sum()
                        + model.shins.stream().mapToInt(java.util.List::size).sum() + model.feet.stream().mapToInt(java.util.List::size).sum();
                log("colossus in view: " + mc.getFps() + " fps, " + quads + " quads");
                shot(mc, "side");
            }
            case 565 -> view(server, uuid, f -> f.toWorld(55.0D, 30.0D, 118.0D), f -> f.toWorld(0.0D, 34.0D, 20.0D));
            case 680 -> shot(mc, "front");
            case 685 -> view(server, uuid, f -> f.toWorld(62.0D, 5.0D, 48.0D), f -> f.toWorld(0.0D, 30.0D, 4.0D));
            case 800 -> shot(mc, "below");
            case 805 -> view(server, uuid, f -> f.toWorld(75.0D, 105.0D, -80.0D), f -> f.toWorld(0.0D, 42.0D, -8.0D));
            case 920 -> shot(mc, "back_above");
            case 925 -> view(server, uuid, f -> f.toWorld(190.0D, 50.0D, 90.0D), f -> f.toWorld(0.0D, 35.0D, 0.0D));
            case 1100 -> shot(mc, "afar");
            case 1105 -> view(server, uuid, f -> f.toWorld(0.0D, 55.0D, -135.0D), f -> f.toWorld(0.0D, 0.0D, -75.0D));
            case 1260 -> shot(mc, "prints");
            case 1262 -> mc.options.renderDistance().set(16);
            case 1265 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(server.getLevel(ColossusIsle.LEVEL), 330.0D, 175.0D, 330.0D, 135.0F, 24.0F);
            });
            case 1420 -> {
                log("colossus out of view: " + mc.getFps() + " fps");
                shot(mc, "isle");
            }
            // standing on its back
            case 1425 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                player.onUpdateAbilities();
                ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 3);
                Vec3 at = frame.toWorld(-5.5D, ColossusIsland.top(-6, -2) + 1.2D, -1.5D);
                player.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(frame.yaw()) + 180.0F, 6.0F);
            });
            case 1445 -> {
                // (a wing worn in this world keeps a spectator flying: come down)
                mc.player.getAbilities().flying = false;
                mc.player.onUpdateAbilities();
            }
            case 1490 -> {
                localBefore = local(mc);
                log("on the back " + fmt(localBefore) + " ground " + mc.player.onGround() + " world " + mc.player.position());
                mc.options.hideGui = false;
            }
            case 1730 -> {
                Vec3 now = local(mc);
                log("after 12 s " + fmt(now) + " moved on it " + String.format("%.3f", now.distanceTo(localBefore))
                        + " ground " + mc.player.onGround() + " world " + mc.player.position() + " steps heard " + ColossusSenses.steps);
                mc.options.hideGui = true;
                shot(mc, "on_back");
                mc.player.setYRot(mc.player.getYRot() + 110.0F);
            }
            case 1760 -> {
                shot(mc, "on_back_tower");
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 1780 -> {
                shot(mc, "on_back_third");
                localBefore = local(mc);
                mc.options.keyUp.setDown(true);
            }
            case 1810 -> {
                mc.options.keyUp.setDown(false);
                log("walked " + fmt(localBefore) + " -> " + fmt(local(mc)) + " ground " + mc.player.onGround());
                localBefore = local(mc);
                mc.options.keyShift.setDown(true);
                mc.options.keyUp.setDown(true);
            }
            case 1850 -> {
                log("sneaked " + fmt(localBefore) + " -> " + fmt(local(mc)) + " ground " + mc.player.onGround());
                mc.options.keyShift.setDown(false);
                mc.options.keyUp.setDown(false);
                mc.options.keyJump.setDown(true);
            }
            case 1862 -> {
                mc.options.keyJump.setDown(false);
                localBefore = local(mc);
            }
            case 1890 -> log("jumped and landed " + fmt(localBefore) + " -> " + fmt(local(mc)) + " ground " + mc.player.onGround());
            // climbing a root from the ground
            case 1895 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                ColossusIsland.Root root = ColossusIsland.ROOTS.get(0);
                ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 3);
                Vec3 at = frame.toWorld(root.u() + 0.9D, 0.05D, root.v());
                Vec3 to = frame.toWorld(root.u() - 3.0D, 0.05D, root.v()).subtract(at);
                player.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F, -35.0F);
            });
            case 1915 -> {
                log("at the root " + fmt(local(mc)) + " root top " + ColossusIsland.ROOTS.get(0).top());
                mc.options.hideGui = false;
                shot(mc, "root_foot");
                mc.options.keyJump.setDown(true);
            }
            case 1975 -> {
                log("climbing " + fmt(local(mc)));
                mc.options.hideGui = true;
                shot(mc, "climbing");
            }
            case 2070 -> log("climbing " + fmt(local(mc)));
            case 2090 -> mc.options.keyJump.setDown(false);
            case 2140 -> {
                log("after the climb " + fmt(local(mc)) + " ground " + mc.player.onGround() + " health " + mc.player.getHealth());
                shot(mc, "climbed");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            }
            case 2150 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Bestiary.of(player).see(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get()));
            });
            case 2190 -> {
                MagicScreen.showPage(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get()), false);
                mc.setScreen(new MagicScreen());
            }
            case 2230 -> {
                shot(mc, "bestiary");
                mc.setScreen(new StarAtlasScreen());
            }
            case 2330 -> {
                shot(mc, "atlas");
                mc.setScreen(null);
            }
            case 2332 -> view(server, uuid, f -> f.toWorld(70.0D, 14.0D, -34.0D), f -> f.toWorld(28.0D, 22.0D, -12.0D));
            case 2334 -> mc.options.hideGui = true;
            case 2470 -> shot(mc, "roots");
            case 2480 -> server.execute(() -> {
                bar = new ServerBossEvent(Component.translatable("entity.otherside.little_angel"), BossEvent.BossBarColor.YELLOW,
                        BossEvent.BossBarOverlay.PROGRESS);
                bar.setProgress(0.68F);
                bar.addPlayer(server.getPlayerList().getPlayer(uuid));
            });
            case 2482 -> mc.options.hideGui = false;
            case 2560 -> shot(mc, "bossbar");
            case 2565 -> server.execute(() -> bar.removeAllPlayers());
            case 2580 -> {
                log("done, steps heard " + ColossusSenses.steps);
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "colossus_" + name + ".png", mc.getMainRenderTarget(),
                msg -> log(msg.getString()));
    }
}
