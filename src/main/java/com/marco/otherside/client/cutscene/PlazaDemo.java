package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.StarAtlasScreen;
import com.marco.otherside.entity.MitEntity;
import com.marco.otherside.world.FountainPlaza;
import com.marco.otherside.world.MitQuest;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=plaza}, 1.68.0): the Star Atlas with the Fountain Plaza
 * and the sealed Void Castle, the journey to the plaza, the square and its giant fountain, the stalls and their keepers, Mit
 * from the front and the side (floating), waving, and her dialogue box ({@code run/screenshots/plaza_*.png}). Then quits.
 */
public final class PlazaDemo {

    private static int ticks;

    private PlazaDemo() {
    }

    public static boolean enabled() {
        return "plaza".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        int g = PlazaPlan.G;
        Vec3 mit = Vec3.atBottomCenterOf(PlazaPlan.MIT);
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.STAR_ATLAS.get()));
                player.getPersistentData().remove("otherside_atlas_opened");
                player.getPersistentData().remove("otherside_mit");
                StarAtlas.sync(player, -1);
                server.overworld().setDayTime(6000L);
            });
            case 40 -> mc.setScreen(new StarAtlasScreen());
            case 90 -> shot(mc, "plaza_atlas");
            case 95 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.FOUNTAIN_PLAZA));
            }
            case 160 -> server.execute(() -> {
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                server.overworld().setDayTime(5000L);
                if (level != null) {
                    FountainPlaza.populate(level);
                }
            });
            case 200 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 2.6D, 40.5D), new Vec3(0.5D, g + 5, 0.5D)));
            case 260 -> shot(mc, "plaza_arrival");
            case 265 -> server.execute(() -> view(server, uuid, new Vec3(38.0D, g + 30, 42.0D), new Vec3(0.5D, g, 0.5D)));
            case 330 -> {
                shot(mc, "plaza_aerial");
                server.execute(() -> dumpFountain(server));
            }
            case 335 -> server.execute(() -> view(server, uuid, new Vec3(-14.0D, g + 4, 15.0D), new Vec3(0.5D, g + 6, 0.5D)));
            case 390 -> shot(mc, "plaza_fountain");
            case 395 -> server.execute(() -> view(server, uuid, new Vec3(8.5D, g + 3.2D, -1.5D), new Vec3(18.5D, g + 2.5D, -8.5D)));
            case 440 -> shot(mc, "plaza_stalls_east");
            case 445 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 3.5D, -5.0D), new Vec3(0.5D, g + 8, -24.0D)));
            case 490 -> shot(mc, "plaza_north");
            case 495 -> server.execute(() -> view(server, uuid, new Vec3(13.0D, g + 2.6D, -8.5D), new Vec3(19.5D, g + 2.2D, -8.5D)));
            case 540 -> shot(mc, "plaza_keeper");
            // Mit
            case 545 -> server.execute(() -> view(server, uuid, mit.add(0.0D, 1.5D, 3.2D), mit.add(0.0D, 1.2D, 0.0D)));
            case 600 -> shot(mc, "plaza_mit_front");
            case 610 -> shot(mc, "plaza_mit_front_2");
            case 615 -> server.execute(() -> view(server, uuid, mit.add(3.0D, 1.4D, 1.0D), mit.add(0.0D, 1.2D, 0.0D)));
            case 670 -> shot(mc, "plaza_mit_side");
            case 675 -> server.execute(() -> view(server, uuid, mit.add(-1.6D, 1.6D, -2.6D), mit.add(0.0D, 1.2D, 0.0D)));
            case 720 -> shot(mc, "plaza_mit_back");
            case 725 -> server.execute(() -> {
                view(server, uuid, mit.add(0.8D, 1.5D, 3.4D), mit.add(0.0D, 1.2D, 0.0D));
                MitEntity m = mit(server);
                if (m != null) {
                    m.startTalking(server.getPlayerList().getPlayer(uuid));
                }
            });
            case 740 -> shot(mc, "plaza_mit_wave_1");
            case 752 -> shot(mc, "plaza_mit_wave_2");
            case 764 -> shot(mc, "plaza_mit_wave_3");
            case 820 -> server.execute(() -> {
                mc.options.hideGui = false;
                MitEntity m = mit(server);
                if (m != null) {
                    MitQuest.talk(server.getPlayerList().getPlayer(uuid), m);
                }
            });
            case 860 -> shot(mc, "plaza_dialogue_1");
            case 862 -> mc.execute(() -> {
                if (mc.screen != null) {
                    mc.screen.mouseClicked(0, 0, 0);
                    mc.screen.mouseClicked(0, 0, 0);
                }
            });
            case 900 -> shot(mc, "plaza_dialogue_2");
            case 905 -> mc.setScreen(null);
            case 910 -> server.execute(() -> {
                // (the plaza keeps the Overworld's clock)
                mc.options.hideGui = true;
                server.overworld().setDayTime(14000L);
                view(server, uuid, new Vec3(-20.0D, g + 9, 30.0D), new Vec3(0.5D, g + 4, 0.5D));
            });
            case 970 -> shot(mc, "plaza_night");
            case 990 -> {
                OtherSide.LOGGER.info("[plaza demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Logs a slice of the fountain (x 0..12 at z 0 and z 2): W source water, w flowing, # solid, . air. */
    private static void dumpFountain(MinecraftServer server) {
        ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
        if (level == null) {
            return;
        }
        for (int z : new int[]{0, 2}) {
            for (int h = 12; h >= -1; h--) {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x <= 12; x++) {
                    var st = level.getBlockState(new net.minecraft.core.BlockPos(x, PlazaPlan.G + h, z));
                    var fl = st.getFluidState();
                    row.append(!fl.isEmpty() ? (fl.isSource() ? (st.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock ? 'W' : 'L') : 'w')
                            : st.isAir() ? '.' : '#');
                }
                OtherSide.LOGGER.info("[plaza demo] z{} h{} {}", z, h, row);
            }
        }
    }

    private static MitEntity mit(MinecraftServer server) {
        ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
        if (level == null) {
            return null;
        }
        List<MitEntity> all = level.getEntitiesOfClass(MitEntity.class, new net.minecraft.world.phys.AABB(PlazaPlan.MIT).inflate(40.0D));
        return all.isEmpty() ? null : all.get(0);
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
        ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
        player.teleportTo(level != null ? level : player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[plaza demo] {}", msg.getString()));
    }
}
