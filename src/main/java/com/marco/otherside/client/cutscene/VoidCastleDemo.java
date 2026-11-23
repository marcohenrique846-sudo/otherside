package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.VoidCastle;
import com.marco.otherside.worldgen.castle.CastlePlan;
import com.marco.otherside.worldgen.castle.VoidCastleGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=castle}): in the dev world the player (in creative,
 * flying) takes the Void Key's way to the Void Castle and is put at a round of places to see it from (the arrival, the
 * gate, the air round it, the roofs, under the island, its rim and cracks, the avenue, the great hall and a room of
 * each kind).
 * Screenshots {@code run/screenshots/castle_*.png}; then the game quits.
 */
public final class VoidCastleDemo {

    private record View(String name, Vec3 eye, Vec3 at) {
    }

    private static int ticks;
    private static int arrived = -1;
    private static final List<View> VIEWS = new ArrayList<>();
    private static final int EACH = 90;

    private VoidCastleDemo() {
    }

    public static boolean enabled() {
        return "castle".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (ticks == 20) {
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.setGameMode(GameType.CREATIVE);
                    VoidCastle.travel(player);
                }
            });
            return;
        }
        if (ticks < 20) {
            return;
        }
        if (arrived < 0) {
            if (mc.level.dimension() == VoidCastle.LEVEL && mc.screen == null) {
                arrived = ticks;
                server.execute(() -> plan(server));
                OtherSide.LOGGER.info("[castle demo] arrived after {} ticks", ticks - 20);
            } else if (ticks > 2400) {
                OtherSide.LOGGER.error("[castle demo] never arrived");
                mc.stop();
            }
            return;
        }
        int t = ticks - arrived - 10;
        if (t < 0 || VIEWS.isEmpty()) {
            return;
        }
        int i = t / EACH;
        int k = t % EACH;
        if (i >= VIEWS.size()) {
            if (k == 10) {
                OtherSide.LOGGER.info("[castle demo] done");
                mc.stop();
            }
            return;
        }
        View view = VIEWS.get(i);
        if (k == 0) {
            server.execute(() -> put(server.getPlayerList().getPlayer(uuid), view));
        } else if (k == EACH - 2) {
            Screenshot.grab(mc.gameDirectory, "castle_" + view.name() + ".png", mc.getMainRenderTarget(),
                    msg -> OtherSide.LOGGER.info("[castle demo] {}", msg.getString()));
        }
    }

    /** The places to see the castle from, after the plan of this world. */
    private static void plan(MinecraftServer server) {
        ServerLevel level = server.getLevel(VoidCastle.LEVEL);
        if (level == null) {
            return;
        }
        CastlePlan p = VoidCastleGenerator.plan(level.getChunkSource().randomState());
        OtherSide.LOGGER.info("[castle demo] seed {}: {} rooms, {} storeys, {} ladders, {} stairs, {} doors, {} spikes, kinds {}",
                p.seed(), p.rooms().size(), p.highest(), p.ladders(), p.stairs(), p.doors(), p.spikes(), p.kinds());
        double f = CastlePlan.F;
        double eye = f + 1.62D;
        double roofs = f + p.highest() * CastlePlan.H;
        Vec3 heart = new Vec3(0, f + 25, -6);
        CastlePlan.Room hall = p.hall();
        double low = CastlePlan.LOW + 1.62D + 1;
        VIEWS.add(new View("arrival", new Vec3(CastlePlan.ARRIVAL.getX() + 0.5D, low, CastlePlan.ARRIVAL.getZ() + 0.5D),
                new Vec3(CastlePlan.MOUNT_X, f + 30, CastlePlan.MOUNT_Z)));
        // 1.48.0: the mountain and its road, the portal home, the great library
        VIEWS.add(new View("mountain", new Vec3(CastlePlan.MOUNT_X + 260, f + 40, CastlePlan.MOUNT_Z + 260), new Vec3(CastlePlan.MOUNT_X, f - 10, CastlePlan.MOUNT_Z)));
        double[] mid = CastlePlan.roadPoint(0.5D);
        VIEWS.add(new View("road", new Vec3(mid[0], CastlePlan.roadStand2(0.5D) / 2.0D + 2.6D, mid[1]),
                new Vec3(CastlePlan.roadPoint(0.56D)[0], CastlePlan.roadStand2(0.56D) / 2.0D + 1, CastlePlan.roadPoint(0.56D)[1])));
        var portal = CastlePlan.RETURN_PORTALS.get(0);
        VIEWS.add(new View("portal", new Vec3(portal.getX() + 4.5D, portal.getY() + 3.5D, portal.getZ() + 4.5D), Vec3.atCenterOf(portal)));
        // 1.49.0: the spawn's plaza from above, the giant library from its first gallery and from up under its skylight, its stair
        VIEWS.add(new View("spawn", new Vec3(CastlePlan.ARRIVAL.getX() + 10.5D, CastlePlan.LOW + 9, CastlePlan.ARRIVAL.getZ() + 10.5D),
                Vec3.atCenterOf(CastlePlan.ARRIVAL)));
        CastlePlan.Room lib = p.library();
        double lcx = (lib.x0() + lib.x1()) / 2.0D;
        VIEWS.add(new View("library", new Vec3(lib.x0() + 2.5D, lib.floorY() + CastlePlan.GALLERY_1 + 2.6D, lib.z1() - 2.5D),
                new Vec3(lcx, lib.floorY() + 4, lib.z0() + 10)));
        VIEWS.add(new View("library_high", new Vec3(lcx, lib.ceilY() - 3.5D, lib.z0() + 3.5D), new Vec3(lcx, lib.floorY(), lib.z1() - 10)));
        VIEWS.add(new View("library_stair", new Vec3(lcx + 0.5D, lib.floorY() + 3.6D, lib.z1() - 22.5D), new Vec3(lcx + 0.5D, lib.floorY() + 6, lib.z1() - 3)));
        VIEWS.add(new View("gate", new Vec3(0.5D, eye + 1, CastlePlan.ZGATE + 16.5D), new Vec3(0.5D, f + 12, CastlePlan.ZGATE)));
        VIEWS.add(new View("aerial", new Vec3(150, roofs + 60, 210), heart));
        VIEWS.add(new View("aerial_back", new Vec3(-170, roofs + 80, -160), heart));
        VIEWS.add(new View("roofs", new Vec3(30, roofs + 12, 40), new Vec3(-20, roofs - 20, -30)));
        VIEWS.add(new View("far", new Vec3(-300, f + 30, 80), new Vec3(0, f, 0)));
        VIEWS.add(new View("underside", new Vec3(90, f - 110, 170), new Vec3(0, f - 50, 0)));
        VIEWS.add(new View("island_rim", new Vec3(120, f + 14, 150), new Vec3(150, f - 5, 30)));
        VIEWS.add(new View("cracks", new Vec3(-120, f + 30, 60), new Vec3(-150, f, 0)));
        VIEWS.add(new View("avenue", new Vec3(0.5D, eye + 1, CastlePlan.ZGATE - 2.5D), new Vec3(0.5D, f + 5, hall.z1())));
        VIEWS.add(new View("hall", new Vec3(0.5D, eye + 2, hall.z1() - 0.5D), new Vec3(0.5D, f + 3, hall.z0())));
        // 1.47.0: the seal at the end of the hall, the arena under its dome, the clouds wheeling round
        VIEWS.add(new View("seal", new Vec3(1.5D, eye + 0.5D, CastlePlan.SEAL_Z + 5.5D), new Vec3(0.5D, f + 3, CastlePlan.SEAL_Z)));
        Vec3 middle = new Vec3(CastlePlan.ARENA_X + 0.5D, f + 2, CastlePlan.ARENA_Z + 0.5D);
        VIEWS.add(new View("arena", new Vec3(CastlePlan.ARENA_X + 0.5D, eye + 4, CastlePlan.ARENA_Z + CastlePlan.ARENA_R - 3.5D), middle));
        VIEWS.add(new View("arena_dome", new Vec3(CastlePlan.ARENA_X + 6.5D, eye + 1, CastlePlan.ARENA_Z - 4.5D),
                new Vec3(CastlePlan.ARENA_X + 0.5D, f + CastlePlan.DOME_TOP, CastlePlan.ARENA_Z + 0.5D)));
        VIEWS.add(new View("clouds", new Vec3(260, f + 80, 260), new Vec3(0, f + 60, 0)));
        java.util.Set<CastlePlan.Kind> shown = java.util.EnumSet.of(CastlePlan.Kind.HALL, CastlePlan.Kind.AVENUE, CastlePlan.Kind.ARENA);
        for (CastlePlan.Room rm : p.rooms()) {
            if (!shown.add(rm.kind())) {
                continue;
            }
            double y = rm.floorY() + 1 + 1.62D;
            if (rm.kind() == CastlePlan.Kind.NARROW) {
                boolean alongX = rm.x1() - rm.x0() >= rm.z1() - rm.z0();
                Vec3 a = alongX ? new Vec3(rm.x0() + 0.5D, y, rm.z0() + 2.5D) : new Vec3(rm.x0() + 2.5D, y, rm.z0() + 0.5D);
                Vec3 b = alongX ? new Vec3(rm.x1() + 0.5D, y - 0.5D, rm.z0() + 2.5D) : new Vec3(rm.x0() + 2.5D, y - 0.5D, rm.z1() + 0.5D);
                VIEWS.add(new View("room_narrow", a, b));
            } else {
                VIEWS.add(new View("room_" + rm.kind().name().toLowerCase(java.util.Locale.ROOT),
                        new Vec3(rm.x0() + 1.5D, y + 1.2D, rm.z1() - 0.5D), new Vec3(rm.x1() + 0.5D, rm.floorY() + 1.0D, rm.z0())));
            }
        }
    }

    private static void put(ServerPlayer player, View view) {
        if (player == null) {
            return;
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 d = view.at().subtract(view.eye());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        player.teleportTo(player.serverLevel(), view.eye().x, view.eye().y - player.getEyeHeight(), view.eye().z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }
}
