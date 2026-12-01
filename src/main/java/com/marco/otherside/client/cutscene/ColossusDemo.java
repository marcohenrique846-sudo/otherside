package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.client.colossus.ColossusBuilding;
import com.marco.otherside.client.colossus.ColossusEffects;
import com.marco.otherside.client.colossus.ColossusMesh;
import com.marco.otherside.client.colossus.ColossusSenses;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusRide;
import com.marco.otherside.colossus.ColossusWalk;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.world.ColossusBuild;
import com.marco.otherside.world.ColossusIsle;
import com.marco.otherside.world.StarAtlas;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;
import java.util.function.Function;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=colossus}): travels to the Colossus Isle through the
 * atlas and looks at the colossus from the landing, the side, before its eyes, its feet and above its back; stands on its
 * back and logs that it is carried without sliding and can walk; builds there (blocks, stairs, a chest it opens, one
 * broken); walks into a leg to show it is solid; shows the bestiary page and the atlas
 * ({@code run/screenshots/colossus_*.png}). Then quits.
 */
public final class ColossusDemo {

    private static int ticks;
    private static int wait;
    private static Vec3 localBefore;
    private static int[] spot;
    private static ColossusWalk.Leg walkedAt;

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
            ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 100);
            Vec3 eye = from.apply(frame);
            Vec3 look = at.apply(frame).subtract(eye);
            float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
            player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, yaw, pitch);
        });
    }

    /** A clear spot of the island: ground with room above it, as (u, the cell stood on, v). */
    private static int[] clearSpot() {
        var trunk = ColossusParts.shape(ColossusParts.BODY);
        for (int r = 0; r < 60; r++) {
            for (int u = -14 - r; u <= -14 + r; u++) {
                for (int v = -28 - r; v <= -28 + r; v++) {
                    int y = ColossusIsland.top(u, v) - 1;
                    boolean clear = y > 100 && y < ColossusIsland.SHELF + 12;
                    for (int du = -4; clear && du <= 4; du++) {
                        for (int dv = -4; clear && dv <= 4; dv++) {
                            clear = trunk.solid(u + du, y, v + dv);
                            for (int up = 1; clear && up <= 6; up++) {
                                clear = !trunk.solid(u + du, y + up, v + dv);
                            }
                        }
                    }
                    if (clear) {
                        return new int[]{u, y, v};
                    }
                }
            }
        }
        return new int[]{-14, ColossusIsland.top(-14, -28) - 1, -28};
    }

    /** Looks at the spot (u, y, v) of the colossus from where one stands. */
    private static void face(Minecraft mc, double u, double y, double v) {
        Vec3 look = ColossusWalk.frame(mc.level.getGameTime()).toWorld(u, y, v).subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F);
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z))));
    }

    /** Looks at the top of a cell and uses the main hand on it, the way a click does. */
    private static void put(Minecraft mc, int du, int dy, int dv) {
        face(mc, spot[0] + du + 0.5D, spot[1] + dy + 1.0D, spot[2] + dv + 0.5D);
        ColossusBuilding.Aim aim = ColossusBuilding.aim(mc, ColossusBuilding.bodies(mc));
        log("aim " + (aim == null ? "nothing" : aim.cell().toShortString() + " " + aim.face() + " block " + aim.block()));
        if (aim != null) {
            ColossusBuilding.use(InteractionHand.MAIN_HAND, aim);
        }
    }

    private static void hand(MinecraftServer server, UUID uuid, ItemStack stack) {
        server.execute(() -> server.getPlayerList().getPlayer(uuid).setItemInHand(InteractionHand.MAIN_HAND, stack));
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
        // (a run before may have left the player falling: back to life first)
        if (ticks < 30 && !mc.player.isAlive()) {
            mc.player.respawn();
            mc.setScreen(null);
            return;
        }
        ticks++;
        // waits for the isle, and for the colossus to be on the card
        if (ticks == 200 && !ColossusIsle.here(mc.level) && wait++ < 1200) {
            ticks--;
            return;
        }
        if (ticks == 262 && !ColossusMesh.complete() && wait++ < 3600) {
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
                player.getInventory().clearContent();
                // (a clear sky, whatever the weather of this world was left at)
                server.overworld().setWeatherParameters(200000, 0, false, false);
                boolean went = StarAtlas.travel(player, StarAtlas.Place.COLOSSUS_ISLE);
                log("travel " + went);
                if (!went) {
                    ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                    Vec3 at = ColossusIsle.landing(level);
                    player.resetFallDistance();
                    player.teleportTo(level, at.x, at.y + 0.1D, at.z, 0.0F, 0.0F);
                }
            });
            case 260 -> log("arrived in " + mc.level.dimension().location() + " at " + mc.player.position());
            case 265 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                Vec3 at = ColossusIsle.landing(level);
                player.teleportTo(level, at.x, at.y + 0.1D, at.z, 0.0F, -10.0F);
            });
            case 280 -> {
                log("meshes ready: " + ColossusMesh.complete() + ", " + ColossusMesh.quads + " quads, waited " + wait);
                mc.options.hideGui = true;
            }
            case 297 -> face(mc, 0.0D, 110.0D, 0.0D);
            case 300 -> shot(mc, "arrival");
            case 305 -> view(server, uuid, f -> f.toWorld(330.0D, 120.0D, 40.0D), f -> f.toWorld(0.0D, 105.0D, 0.0D));
            case 560 -> {
                log("whole colossus in view: " + mc.getFps() + " fps");
                shot(mc, "side");
            }
            case 565 -> view(server, uuid, f -> f.toWorld(150.0D, 130.0D, 300.0D), f -> f.toWorld(0.0D, 100.0D, 60.0D));
            case 760 -> shot(mc, "front");
            case 765 -> view(server, uuid, f -> f.toWorld(45.0D, 118.0D, 255.0D), f -> f.toWorld(0.0D, 106.0D, 172.0D));
            case 930 -> shot(mc, "eyes");
            case 935 -> view(server, uuid, f -> f.toWorld(165.0D, 14.0D, 20.0D), f -> f.toWorld(40.0D, 62.0D, 20.0D));
            case 1100 -> {
                log("under it: " + mc.getFps() + " fps, effects " + java.util.Arrays.toString(ColossusEffects.count()));
                shot(mc, "below");
            }
            case 1105 -> view(server, uuid, f -> f.toWorld(150.0D, 40.0D, 90.0D), f -> f.toWorld(60.0D, 18.0D, 60.0D));
            case 1230 -> shot(mc, "feet");
            case 1232 -> view(server, uuid, f -> f.toWorld(120.0D, 245.0D, -160.0D), f -> f.toWorld(0.0D, 140.0D, -30.0D));
            case 1420 -> shot(mc, "back_above");
            case 1422 -> view(server, uuid, f -> f.toWorld(34.0D, 168.0D, -2.0D), f -> f.toWorld(-34.0D, 138.0D, -70.0D));
            case 1580 -> shot(mc, "island_near");
            case 1582 -> view(server, uuid, f -> f.toWorld(70.0D, 150.0D, 105.0D), f -> f.toWorld(20.0D, 128.0D, 20.0D));
            case 1720 -> shot(mc, "island_front");
            // standing on its back
            case 1725 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                player.onUpdateAbilities();
                spot = clearSpot();
                ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 3);
                Vec3 at = frame.toWorld(spot[0] + 0.5D, spot[1] + 2.2D, spot[2] + 0.5D);
                player.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(frame.yaw()), 20.0F);
            });
            case 1745 -> {
                mc.player.getAbilities().flying = false;
                mc.player.onUpdateAbilities();
            }
            case 1800 -> {
                localBefore = local(mc);
                // (the teleport lands a step off: build about where one stands)
                spot = new int[]{(int) Math.floor(localBefore.x), (int) Math.floor(localBefore.y - 0.5D), (int) Math.floor(localBefore.z)};
                log("on the back " + fmt(localBefore) + " spot " + java.util.Arrays.toString(spot) + " ground " + mc.player.onGround());
            }
            case 2040 -> {
                Vec3 now = local(mc);
                log("after 12 s " + fmt(now) + " moved on it " + String.format("%.3f", now.distanceTo(localBefore)) + " ground "
                        + mc.player.onGround() + " world " + mc.player.position() + " steps heard " + ColossusSenses.steps);
                mc.options.hideGui = false;
                shot(mc, "on_back");
            }
            // building there
            case 2045 -> hand(server, uuid, new ItemStack(Items.OAK_PLANKS, 64));
            case 2060 -> put(mc, 0, 0, 3);
            case 2070 -> put(mc, 0, 1, 3);
            case 2080 -> put(mc, 1, 0, 3);
            case 2090 -> put(mc, -1, 0, 3);
            case 2095 -> hand(server, uuid, new ItemStack(Items.OAK_STAIRS, 8));
            case 2110 -> put(mc, 2, 0, 2);
            case 2115 -> hand(server, uuid, new ItemStack(Items.CHEST, 1));
            case 2130 -> put(mc, 1, 1, 3);
            case 2135 -> hand(server, uuid, new ItemStack(Items.TORCH, 8));
            case 2150 -> put(mc, -1, 1, 3);
            case 2175 -> {
                face(mc, spot[0] + 0.5D, spot[1] + 1.8D, spot[2] + 3.0D);
                log("built: " + blocks(server));
            }
            case 2185 -> shot(mc, "built");
            case 2190 -> hand(server, uuid, ItemStack.EMPTY);
            case 2205 -> {
                face(mc, spot[0] + 1.5D, spot[1] + 2.5D, spot[2] + 3.4D);
                ColossusBuilding.Aim aim = ColossusBuilding.aim(mc, ColossusBuilding.bodies(mc));
                log("open " + (aim == null ? "nothing" : aim.cell().toShortString() + " block " + aim.block()));
                if (aim != null) {
                    ColossusBuilding.use(InteractionHand.MAIN_HAND, aim);
                }
            }
            case 2245 -> {
                log("screen " + (mc.screen == null ? "none" : mc.screen.getTitle().getString()));
                shot(mc, "chest");
            }
            case 2330 -> {
                log("still open after 4 s: " + (mc.screen != null));
                mc.player.closeContainer();
            }
            // walking onto what was built, and breaking one
            case 2340 -> {
                face(mc, spot[0] + 0.5D, spot[1] + 1.2D, spot[2] + 3.5D);
                localBefore = local(mc);
                mc.options.keyUp.setDown(true);
            }
            case 2362 -> {
                mc.options.keyUp.setDown(false);
                log("walked into the planks " + fmt(localBefore) + " -> " + fmt(local(mc)));
                face(mc, spot[0] - 0.5D, spot[1] + 2.2D, spot[2] + 3.5D);
                mc.options.keyAttack.setDown(true);
            }
            case 2380, 2400, 2420 -> {
                ColossusBuilding.Aim aim = ColossusBuilding.aim(mc, ColossusBuilding.bodies(mc));
                log("breaking " + (aim == null ? "nothing" : aim.cell().toShortString() + " block " + aim.block()) + " worn "
                        + ColossusBuilding.worn() + " screen " + mc.screen + " ground " + mc.player.onGround());
            }
            case 2440 -> {
                mc.options.keyAttack.setDown(false);
                log("after breaking: " + blocks(server));
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setXRot(18.0F);
            }
            case 2470 -> {
                shot(mc, "on_back_third");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                localBefore = local(mc);
                mc.options.keyJump.setDown(true);
            }
            case 2482 -> mc.options.keyJump.setDown(false);
            case 2530 -> log("jumped and landed " + fmt(localBefore) + " -> " + fmt(local(mc)) + " ground " + mc.player.onGround());
            // walking into a leg
            case 2540 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                long soon = level.getGameTime() + 3;
                walkedAt = standing(soon + 60);
                Vec3 foot = ColossusWalk.foot(walkedAt, soon);
                ColossusWalk.Frame frame = ColossusWalk.frame(soon);
                Vec3 local = frame.toLocal(foot);
                double side = Math.signum(local.x);
                Vec3 at = frame.toWorld(local.x + side * 37.0D, 0.2D, local.z);
                Vec3 to = foot.subtract(at);
                player.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F, -8.0F);
            });
            case 2560 -> {
                shot(mc, "foot_before");
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
                mc.options.keyJump.setDown(true);
            }
            case 2580, 2600, 2620 -> {
                Vec3 foot = ColossusWalk.foot(walkedAt, mc.level.getGameTime());
                log("walking at the foot: " + String.format("%.1f from its middle, %.1f up", Math.hypot(mc.player.getX() - foot.x,
                        mc.player.getZ() - foot.z), mc.player.getY() - ColossusWalk.GROUND) + ", inside it: "
                        + (ColossusRide.inside(ColossusBuilding.bodies(mc), mc.player.getBoundingBox(), ColossusRide.Built.NOTHING) >= 0)
                        + ", swinging " + ColossusWalk.swinging(walkedAt, mc.level.getGameTime()));
            }
            case 2640 -> {
                Vec3 foot = ColossusWalk.foot(walkedAt, mc.level.getGameTime());
                log("walked at the foot: " + String.format("%.1f", Math.hypot(mc.player.getX() - foot.x, mc.player.getZ() - foot.z))
                        + " from its middle, " + String.format("%.1f", mc.player.getY()
                        - ColossusWalk.GROUND) + " up, inside it: " + (ColossusRide.inside(ColossusBuilding.bodies(mc),
                        mc.player.getBoundingBox(), ColossusRide.Built.NOTHING) >= 0));
                shot(mc, "foot_after");
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
                mc.options.keyJump.setDown(false);
            }
            // its shadow on the ground
            case 2642 -> {
                mc.options.hideGui = true;
                view(server, uuid, f -> f.toWorld(185.0D, 50.0D, -20.0D), f -> f.toWorld(20.0D, 0.0D, -20.0D));
            }
            case 2800 -> shot(mc, "shadow_on");
            case 2801 -> com.marco.otherside.client.colossus.ColossusShadow.hidden = true;
            case 2804 -> {
                shot(mc, "shadow_off");
            }
            case 2806 -> com.marco.otherside.client.colossus.ColossusShadow.hidden = false;
            case 2830 -> {
                shot(mc, "shadow");
                mc.options.hideGui = false;
            }
            case 2835 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Bestiary.of(player).see(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get()));
            });
            case 2870 -> {
                MagicScreen.showPage(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(OtherSide.ISLAND_COLOSSUS.get()), false);
                mc.setScreen(new MagicScreen());
            }
            case 2910 -> {
                shot(mc, "bestiary");
                mc.setScreen(new StarAtlasScreen());
            }
            case 3010 -> {
                shot(mc, "atlas");
                mc.setScreen(null);
            }
            case 3025 -> server.execute(() -> {
                // left standing safely for the next run
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                Vec3 at = ColossusIsle.landing(level);
                player.teleportTo(level, at.x, at.y + 0.1D, at.z, 0.0F, 0.0F);
            });
            case 3030 -> {
                log("done, steps heard " + ColossusSenses.steps);
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** A foot that stays planted for a while from {@code time}. */
    private static ColossusWalk.Leg standing(long time) {
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            if (!ColossusWalk.swinging(leg, time) && !ColossusWalk.swinging(leg, time + 80) && !ColossusWalk.swinging(leg, time - 60)) {
                return leg;
            }
        }
        return ColossusWalk.Leg.LEFT_FRONT;
    }

    private static String blocks(MinecraftServer server) {
        ColossusBuild data = ColossusBuild.of(server.getLevel(ColossusIsle.LEVEL));
        StringBuilder out = new StringBuilder(data.count() + " blocks:");
        for (int du = -2; du <= 2; du++) {
            for (int dy = 1; dy <= 3; dy++) {
                for (int dv = 1; dv <= 4; dv++) {
                    var state = data.get(new BlockPos(spot[0] + du, spot[1] + dy, spot[2] + dv));
                    if (state != null) {
                        out.append(' ').append(state.getBlock().getName().getString()).append(' ').append(du).append(',').append(dy)
                                .append(',').append(dv).append(';');
                    }
                }
            }
        }
        return out.toString();
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "colossus_" + name + ".png", mc.getMainRenderTarget(),
                msg -> log(msg.getString()));
    }
}
