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
 * air round it, under the island, inside the nave, under the dome, in the apse, the library and the cloister).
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
        OtherSide.LOGGER.info("[castle demo] seed {}: {} bays, nave z {}..{}, transept at {} to x {}, towers {}, cloister side {}",
                p.seed(), p.bays, p.zN, p.zS, p.zc, p.xT, p.towerH, p.cloisterSide);
        double f = CastlePlan.F;
        double eye = f + 1.62D;
        int c = p.cloisterSide;
        Vec3 heart = new Vec3(0, f + 30, p.zc + 6);
        VIEWS.add(new View("arrival", new Vec3(0.5D, f + 1.62D, CastlePlan.ARRIVAL.getZ() + 0.5D), new Vec3(0.5D, f + 38, p.zS)));
        VIEWS.add(new View("aerial", new Vec3(85, f + 55, p.zS + 85), heart));
        VIEWS.add(new View("aerial_back", new Vec3(-c * 70, f + 70, p.zN - 80), heart));
        VIEWS.add(new View("far", new Vec3(-190, f + 25, 40), new Vec3(0, f + 10, 0)));
        VIEWS.add(new View("underside", new Vec3(60, f - 75, 120), new Vec3(0, f - 30, 0)));
        VIEWS.add(new View("nave", new Vec3(0.5D, eye, p.zS - 3.5D), new Vec3(0.5D, f + 14, p.zN)));
        VIEWS.add(new View("nave_up", new Vec3(0.5D, eye, p.zS - 14.5D), new Vec3(0.5D, f + 40, p.zS - 30.5D)));
        VIEWS.add(new View("dome", new Vec3(4.5D, eye, p.zc + 4.5D), new Vec3(0.5D, f + 55, p.zc + 0.5D)));
        VIEWS.add(new View("apse", new Vec3(0.5D, eye, p.zN + 12.5D), new Vec3(0.5D, f + 6, p.zN - 11)));
        VIEWS.add(new View("transept", new Vec3(c * 3.5D, eye + 2, p.zc + 0.5D), new Vec3(c * p.xT, f + 12, p.zc + 0.5D)));
        VIEWS.add(new View("library", new Vec3(-c * (p.xT + 3.5D), eye, p.zc + 0.5D), new Vec3(-c * (p.xT + 32), f + 7, p.zc + 0.5D)));
        VIEWS.add(new View("library_balcony", new Vec3(-c * (p.xT + 4.5D), f + 8.62D, p.zc + 8.5D), new Vec3(-c * (p.xT + 22), f + 3, p.zc - 4)));
        VIEWS.add(new View("cloister", new Vec3(c * (p.xT + 10.5D), eye + 1, p.zc - 8.5D), new Vec3(c * (p.xT + 18), f + 1, p.zc)));
        VIEWS.add(new View("cloister_gallery", new Vec3(c * (p.xT + 3.5D), eye, p.zc - 14.5D), new Vec3(c * (p.xT + 3.5D), f + 3, p.zc + 15)));
        VIEWS.add(new View("front_tower", new Vec3(23.5D, eye, p.zS + 0.5D), new Vec3(23.5D, f + 40, p.zS + 0.5D)));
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
