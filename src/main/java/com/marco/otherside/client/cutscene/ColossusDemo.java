package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.client.colossus.ColossusBuilding;
import com.marco.otherside.client.colossus.ColossusEffects;
import com.marco.otherside.client.colossus.ColossusMesh;
import com.marco.otherside.client.colossus.ColossusSenses;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.client.colossus.ColossusGrip;
import com.marco.otherside.colossus.ColossusHotel;
import com.marco.otherside.colossus.ColossusIsland;
import com.marco.otherside.colossus.ColossusParkour;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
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
    private static UUID dropped;
    private static Vec3 droppedLocal;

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

    private static long pendingAt = -1L;
    private static String pendingName;

    /**
     * A view from a spot of one of the leg's pieces (0 thigh, 1 shin, 2 foot), in its own cells, at another, as it will be when
     * the leg is next planted for a while; the picture is taken then (see {@link #pendingAt}).
     */
    private static void viewPiece(MinecraftServer server, UUID uuid, int part, double[] from, double[] at, String name) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
            player.setGameMode(GameType.SPECTATOR);
            long now = level.getGameTime();
            long when = now + 100;
            for (long d = 40; d <= 140; d += 4) {
                long t = now + d;
                if (!ColossusWalk.swinging(ColossusParkour.LEG, t) && !ColossusWalk.swinging(ColossusParkour.LEG, t + 50)
                        && !ColossusWalk.swinging(ColossusParkour.LEG, t - 50)) {
                    when = t;
                    break;
                }
            }
            var posed = ColossusParts.posed(when).get(ColossusParkour.thigh() + part);
            Vec3 eye = posed.toWorld(from[0], from[1], from[2]);
            Vec3 look = posed.toWorld(at[0], at[1], at[2]).subtract(eye);
            float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
            player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, yaw, pitch);
            pendingName = name;
            pendingAt = when;
        });
    }

    /** Puts the player on their feet at a spot of the colossus's own frame (carried along from there), facing {@code yaw} in it. */
    private static void stand(MinecraftServer server, UUID uuid, double u, double y, double v, float yaw, float pitch) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
            player.setGameMode(GameType.SURVIVAL);
            player.getAbilities().invulnerable = true;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 3);
            Vec3 at = frame.toWorld(u, y, v);
            player.resetFallDistance();
            player.teleportTo(level, at.x, at.y, at.z, yaw + (float) Math.toDegrees(frame.yaw()), pitch);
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
        if (ticks > 3885 && ticks < 3925 && dropped != null) {
            // (walking at the diamonds, turning to them as they are)
            for (ItemEntity found : mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(mc.player.blockPosition()).inflate(20.0D),
                    e -> e.getItem().is(Items.DIAMOND))) {
                Vec3 at = ColossusWalk.frame(mc.level.getGameTime()).toLocal(found.position());
                face(mc, at.x, at.y + 0.2D, at.z);
            }
        }
        // (1.81.0) the slow blink, caught shut and half way
        if (ticks >= 4120 && ticks < 4460 && mc.level != null) {
            double shut = ColossusParts.blink(mc.level.getGameTime());
            if (shut > 0.97D && blinkShots == 0) {
                blinkShots = 1;
                shot(mc, "eyes_shut");
            } else if (shut > 0.4D && shut < 0.6D && blinkShots == 1 && ticks % 2 == 0) {
                blinkShots = 2;
                shot(mc, "eyes_half");
            }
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
                mc.options.hideGui = true;
            }
            // 1.80.0: the hotel inside it
            case 3020 -> stand(server, uuid, 0.5D, ColossusHotel.FLOOR + 1.05D, -92.0D, 0.0F, 4.0F);
            case 3100 -> {
                log("in the hotel " + fmt(local(mc)) + " ground " + mc.player.onGround());
                int found = 0;
                for (var keeper : mc.level.getEntitiesOfClass(com.marco.otherside.entity.PlazaMerchantEntity.class,
                        new AABB(mc.player.blockPosition()).inflate(90.0D))) {
                    found++;
                    log("keeper " + keeper.shop() + " slot " + keeper.slot() + " at " + fmt(ColossusWalk.frame(mc.level.getGameTime())
                            .toLocal(keeper.position())));
                }
                log("keepers seen: " + found);
                shot(mc, "hotel_lobby");
            }
            case 3105 -> stand(server, uuid, 0.5D, ColossusHotel.FLOOR + 1.05D, 4.0D, 0.0F, 8.0F);
            case 3170 -> shot(mc, "hotel_restaurant");
            case 3175 -> stand(server, uuid, 0.5D, ColossusHotel.LEVEL3 + 1.05D, 3.0D, -25.0F, 12.0F);
            case 3240 -> shot(mc, "hotel_garden");
            case 3245 -> stand(server, uuid, 0.5D, ColossusHotel.LEVEL1 + 1.05D, -92.0D, 0.0F, 2.0F);
            case 3310 -> shot(mc, "hotel_corridor");
            case 3315 -> stand(server, uuid, ColossusHotel.TERRACE_U1 - 4.5D, ColossusHotel.FLOOR + 1.05D, ColossusHotel.DOOR_V + 0.5D, -90.0F, 4.0F);
            case 3380 -> {
                log("on the balcony " + fmt(local(mc)) + " ground " + mc.player.onGround());
                shot(mc, "balcony");
            }
            case 3385 -> view(server, uuid, f -> f.toWorld(150.0D, 112.0D, -64.0D), f -> f.toWorld(76.0D, 100.0D, -64.0D));
            case 3480 -> shot(mc, "balcony_outside");
            // and the parkour on its leg
            case 3485 -> view(server, uuid, f -> f.toWorld(150.0D, 50.0D, -30.0D), f -> f.toWorld(80.0D, 46.0D, -66.0D));
            case 3590 -> shot(mc, "parkour");
            case 3595 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                // in the air, the hands at a grip on the shin
                long soon = level.getGameTime() + 3;
                int piece = ColossusParkour.thigh() + 1;
                var posed = ColossusParts.posed(soon).get(piece);
                int[] cell = ColossusParkour.grips(posed.shape(), piece).get(5);
                Vec3 at = posed.toWorld(cell[0] + 0.5D, cell[1] + 0.5D, cell[2] + 0.5D);
                // (out in the open air beside the grip, the hands up at it)
                int[] out = ColossusParkour.outward(piece);
                Vec3 beside = posed.toWorld(cell[0] + 0.5D + out[0] * 1.1D, cell[1] + 0.5D, cell[2] + 0.5D + out[1] * 1.1D);
                player.teleportTo(level, beside.x, beside.y - 2.0D, beside.z, 0.0F, 0.0F);
            });
            case 3612 -> {
                mc.options.keyUse.setDown(true);
                localBefore = Vec3.ZERO;
            }
            case 3625 -> {
                log("holding a grip: " + ColossusGrip.hanging() + " ground " + mc.player.onGround() + " at " + mc.player.position());
                localBefore = mc.player.position();
                droppedLocal = ColossusParts.posed(mc.level.getGameTime()).get(ColossusParkour.thigh() + 1).toLocal(mc.player.position());
            }
            case 3700 -> {
                var now = ColossusParts.posed(mc.level.getGameTime()).get(ColossusParkour.thigh() + 1).toLocal(mc.player.position());
                log("after 4 s still hanging: " + ColossusGrip.hanging() + ", moved in the leg's frame " + String.format("%.3f", now.distanceTo(droppedLocal))
                        + ", in the world " + String.format("%.1f", mc.player.position().distanceTo(localBefore)));
                shot(mc, "hanging");
                mc.options.keyJump.setDown(true);
            }
            case 3706 -> {
                mc.options.keyJump.setDown(false);
                mc.options.keyUse.setDown(false);
                log("pushed off: hanging " + ColossusGrip.hanging() + " motion " + mc.player.getDeltaMovement());
            }
            // a dropped item on its back can be picked up, and a TNT set off there goes off there
            case 3710 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                player.onUpdateAbilities();
                player.getInventory().clearContent();
                ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime() + 3);
                Vec3 at = frame.toWorld(spot[0] + 0.5D, spot[1] + 2.2D, spot[2] + 0.5D);
                player.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(frame.yaw()), 20.0F);
            });
            case 3770 -> server.execute(() -> {
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                Vec3 local = ColossusWalk.frame(level.getGameTime()).toLocal(player.position());
                Vec3 at = ColossusWalk.frame(level.getGameTime()).toWorld(local.x + 2.0D, local.y + 0.3D, local.z + 2.0D);
                ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.DIAMOND, 3));
                item.setPickUpDelay(0);
                item.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(item);
                dropped = item.getUUID();
                droppedLocal = ColossusWalk.frame(level.getGameTime()).toLocal(item.position());
            });
            case 3880 -> server.execute(() -> {
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                var item = level.getEntity(dropped);
                log("the item after 5 s: " + (item == null ? "gone" : fmt(ColossusWalk.frame(level.getGameTime()).toLocal(item.position())))
                        + " (put at " + fmt(droppedLocal) + ")");
            });
            case 3885 -> {
                for (ItemEntity found : mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(mc.player.blockPosition()).inflate(20.0D),
                        e -> e.getItem().is(Items.DIAMOND))) {
                    Vec3 at = ColossusWalk.frame(mc.level.getGameTime()).toLocal(found.position());
                    log("the item as the client sees it: " + fmt(at) + " me " + fmt(local(mc)));
                    face(mc, at.x, at.y, at.z);
                    localBefore = at;
                }
                mc.options.keyUp.setDown(true);
            }
            // and diamonds put right where the player stands are taken by the game by itself
            case 3918 -> server.execute(() -> {
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (level.getEntity(dropped) instanceof ItemEntity item) {
                    item.setPos(player.getX(), player.getY() + 0.05D, player.getZ());
                }
            });
            case 3924 -> server.execute(() -> log("the diamonds put under the player: " + (server.getLevel(ColossusIsle.LEVEL).getEntity(dropped) == null
                    ? "picked up" : "still there")));
            case 3925 -> {
                mc.options.keyUp.setDown(false);
                int diamonds = 0;
                for (ItemStack stack : mc.player.getInventory().items) {
                    if (stack.is(Items.DIAMOND)) {
                        diamonds += stack.getCount();
                    }
                }
                log("picked up: " + diamonds + " diamonds, me " + fmt(local(mc)));
            }
            case 3930 -> hand(server, uuid, new ItemStack(Items.TNT, 4));
            case 3945 -> put(mc, -2, 0, 2);
            case 3950 -> hand(server, uuid, new ItemStack(Items.FLINT_AND_STEEL));
            case 3965 -> {
                face(mc, spot[0] - 1.5D, spot[1] + 1.5D, spot[2] + 2.5D);
                ColossusBuilding.Aim aim = ColossusBuilding.aim(mc, ColossusBuilding.bodies(mc));
                log("light " + (aim == null ? "nothing" : aim.cell().toShortString() + " block " + aim.block()));
                if (aim != null) {
                    ColossusBuilding.use(InteractionHand.MAIN_HAND, aim);
                }
            }
            case 3990 -> server.execute(() -> {
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                ColossusWalk.Frame frame = ColossusWalk.frame(level.getGameTime());
                for (var tnt : level.getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class,
                        new AABB(server.getPlayerList().getPlayer(uuid).blockPosition()).inflate(400.0D, 400.0D, 400.0D))) {
                    log("server: primed TNT at " + fmt(frame.toLocal(tnt.position())) + " fuse " + tnt.getFuse());
                }
                log("server blocks at the TNT's cells: " + ColossusBuild.of(level).get(new BlockPos(spot[0] - 2, spot[1] + 1, spot[2] + 2))
                        + " / " + ColossusBuild.of(level).get(new BlockPos(spot[0] - 1, spot[1] + 1, spot[2] + 2)));
            });
            case 4010 -> {
                int primed = 0;
                for (var found : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class, new AABB(mc.player.blockPosition()).inflate(40.0D))) {
                    primed++;
                    log("primed TNT at " + fmt(ColossusWalk.frame(mc.level.getGameTime()).toLocal(found.position())) + " fuse " + found.getFuse());
                }
                log("primed TNT seen: " + primed);
                shot(mc, "tnt_lit");
            }
            case 4090 -> {
                log("after the blast: " + blocks(server));
                shot(mc, "tnt_after");
                mc.options.hideGui = false;
            }
            case 4100 -> server.execute(() -> {
                // left standing safely for the next run
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                ServerLevel level = server.getLevel(ColossusIsle.LEVEL);
                Vec3 at = ColossusIsle.landing(level);
                player.teleportTo(level, at.x, at.y + 0.1D, at.z, 0.0F, 0.0F);
            });
            case 4110 -> view(server, uuid, f -> f.toWorld(45.0D, 118.0D, 255.0D), f -> f.toWorld(0.0D, 106.0D, 172.0D));
            case 4705 -> mc.options.hideGui = true;
            case 4710 -> stand(server, uuid, 0.5D, ColossusHotel.FLOOR + 1.05D, -62.0D, 180.0F, -6.0F);
            case 4770 -> shot(mc, "hotel_atrium");
            case 4775 -> stand(server, uuid, 0.5D, ColossusHotel.FLOOR + 1.05D, -76.0D, 180.0F, -22.0F);
            case 4835 -> shot(mc, "hotel_atrium_up");
            case 4840 -> stand(server, uuid, -8.5D, ColossusHotel.LEVEL1 + 1.05D, -75.0D, -90.0F, 10.0F);
            case 4900 -> shot(mc, "hotel_balcony_l1");
            case 4905 -> stand(server, uuid, 23.5D, ColossusHotel.FLOOR + 1.05D, -46.0D, 0.0F, -18.0F);
            case 4965 -> shot(mc, "hotel_stairs");
            case 4970 -> stand(server, uuid, 8.5D, ColossusHotel.LEVEL1 + 1.05D, -83.0D, -90.0F, 6.0F);
            case 5030 -> shot(mc, "hotel_suite");
            case 5035 -> stand(server, uuid, -1.0D, ColossusHotel.LEVEL2 + 1.05D, -72.0D, 90.0F, 6.0F);
            case 5095 -> shot(mc, "hotel_leisure");
            case 5100 -> stand(server, uuid, -1.0D, ColossusHotel.LEVEL3 + 1.05D, -72.0D, 90.0F, 6.0F);
            case 5160 -> shot(mc, "hotel_gym");
            case 5165 -> stand(server, uuid, -1.0D, ColossusHotel.LEVEL2 + 1.05D, 20.0D, 90.0F, 6.0F);
            case 5225 -> shot(mc, "hotel_cinema");
            case 5230 -> stand(server, uuid, 12.0D, ColossusHotel.FLOOR + 1.05D, -88.0D, -90.0F, 0.0F);
            case 5290 -> shot(mc, "hotel_lobby_right");
            case 5295 -> stand(server, uuid, -12.0D, ColossusHotel.FLOOR + 1.05D, -88.0D, 90.0F, 0.0F);
            case 5355 -> shot(mc, "hotel_lobby_left");
            case 5365 -> viewPiece(server, uuid, 2, new double[]{34.0D, 14.0D, 34.0D}, new double[]{0.0D, 2.0D, 16.0D}, "leg_foot");
            case 5560 -> viewPiece(server, uuid, 2, new double[]{44.0D, 30.0D, -6.0D}, new double[]{14.0D, 4.0D, 2.0D}, "leg_foot_side");
            case 5760 -> viewPiece(server, uuid, 1, new double[]{44.0D, -10.0D, 0.0D}, new double[]{0.0D, -10.0D, 0.0D}, "leg_shin");
            case 5960 -> {
                log("done, steps heard " + ColossusSenses.steps + ", blink shots " + blinkShots);
                mc.stop();
            }
            default -> {
                if (pendingAt > 0 && mc.level != null && mc.level.getGameTime() >= pendingAt) {
                    shot(mc, pendingName);
                    pendingAt = -1L;
                }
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

    private static int blinkShots;

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "colossus_" + name + ".png", mc.getMainRenderTarget(),
                msg -> log(msg.getString()));
    }
}
