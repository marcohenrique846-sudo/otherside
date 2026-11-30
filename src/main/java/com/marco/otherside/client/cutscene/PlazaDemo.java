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
 * from the front and the side (floating), waving, and her dialogue box ({@code run/screenshots/plaza_*.png}; 1.69.0: the big island from above, the forest and a lookout; 1.70.0: the keepers' shop screen). Then quits.
 */
public final class PlazaDemo {

    private static int ticks;

    private PlazaDemo() {
    }

    public static boolean enabled() {
        String demo = System.getProperty("otherside.cutsceneDemo", "");
        return "plaza".equals(demo) || "plazacastle".equals(demo);
    }

    /** 1.72.0: {@code -PcutsceneDemo=plazacastle}: only the arrival (the entry animation), the castle, the aurora, Mit and the rain. */
    private static boolean castleOnly() {
        return "plazacastle".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    private static void castleTick(Minecraft mc, MinecraftServer server, UUID uuid, int g, Vec3 mit) {
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                player.getPersistentData().remove("otherside_mit");
            });
            case 40 -> {
                mc.options.hideGui = true;
                OtherSide.LOGGER.info("[plaza demo] shader pack: {}", com.marco.otherside.client.CinematicShader.irisShaders());
                server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.FOUNTAIN_PLAZA));
            }
            default -> {
            }
        }
        // the entry animation, a frame every twelve ticks once it starts
        if (IslandIntro.isActive() && introDone == 0) {
            introFrames++;
            if (introFrames % 12 == 1) {
                shot(mc, "plaza_intro_" + (introFrames / 12 + 1));
            }
            return;
        }
        if (introFrames > 0 && introDone == 0) {
            introDone = ticks;
            server.execute(() -> {
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                if (level != null) {
                    FountainPlaza.populate(level);
                }
            });
        }
        if (introDone == 0) {
            return;
        }
        int t = ticks - introDone;
        int w = com.marco.otherside.worldgen.plaza.PlazaCastle.WALL_R;
        int[] far = com.marco.otherside.worldgen.plaza.PlazaCastle.FAR[0];
        switch (t) {
            case 5 -> shot(mc, "plaza_arrived");
            case 10 -> view(server, uuid, new Vec3(0.5D, g + 3.0D, 100.0D), new Vec3(0.5D, g + 9, w));
            case 70 -> shot(mc, "plaza_castle_gate");
            case 75 -> view(server, uuid, new Vec3(130.0D, g + 75, 210.0D), new Vec3(0.5D, g, 0.5D));
            case 150 -> shot(mc, "plaza_castle_air");
            case 155 -> view(server, uuid, new Vec3(0.5D, g + walk() + 2.6D, -w + 0.5D), new Vec3(40.0D, g + walk() + 2.0D, -w + 6.0D));
            case 215 -> shot(mc, "plaza_castle_walk");
            case 220 -> view(server, uuid, new Vec3(104.0D, g + 24, 58.0D), new Vec3(79.0D, g + 12, 79.0D));
            case 280 -> shot(mc, "plaza_keep");
            case 285 -> view(server, uuid, new Vec3(132.0D, g + walk() + 3.0D, 46.0D), new Vec3(far[0], g + 32, far[1]));
            case 345 -> shot(mc, "plaza_far_castle");
            case 350 -> view(server, uuid, new Vec3(0.5D, g + 3, 40.0D), new Vec3(0.5D, g + 90, -200.0D));
            case 410 -> shot(mc, "plaza_aurora_north");
            case 415 -> view(server, uuid, new Vec3(-20.0D, g + 3, -24.0D), new Vec3(180.0D, g + 90, 120.0D));
            case 470 -> shot(mc, "plaza_aurora_southeast");
            case 475 -> view(server, uuid, mit.add(0.0D, 1.5D, 3.2D), mit.add(0.0D, 1.2D, 0.0D));
            case 530 -> shot(mc, "plaza_mit_glow");
            case 535 -> view(server, uuid, mit.add(2.4D, 1.4D, 1.6D), mit.add(0.0D, 1.1D, 0.0D));
            case 580 -> shot(mc, "plaza_mit_glow_side");
            // the drizzle: puddles on the square, then the rain stopping, a frame every two ticks (the flicker)
            case 585 -> view(server, uuid, new Vec3(12.0D, g + 4, 28.0D), new Vec3(0.5D, g + 1, 6.0D));
            default -> {
            }
        }
        if (t >= 590 && t < 800) {
            com.marco.otherside.world.PlazaRain.demoLevel = Math.min(1.0F, (t - 590) / 100.0F);
        }
        if (t == 790) {
            shot(mc, "plaza_rain");
        }
        if (t >= 800 && t < 900) {
            com.marco.otherside.world.PlazaRain.demoLevel = Math.max(0.0F, 1.0F - (t - 800) / 100.0F);
            if ((t - 800) % 4 == 0) {
                shot(mc, String.format("plaza_rain_stop_%02d", (t - 800) / 4));
            }
            OtherSide.LOGGER.info("[plaza demo] rain {} shown {}", com.marco.otherside.world.PlazaRain.demoLevel, mc.level.getRainLevel(1.0F));
        }
        // the Overworld: a light rain stopping, its level logged every frame drawn (it flickered between frames before 1.72.0)
        if (t == 920) {
            com.marco.otherside.world.PlazaRain.demoLevel = -1.0F;
            server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.OVERWORLD));
        }
        if (t == 980) {
            server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather rain light 6000"));
        }
        if (t == 1160) {
            frames = new java.util.ArrayList<>();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) -> {
                if (frames != null && Minecraft.getInstance().level != null) {
                    frames.add(Minecraft.getInstance().level.getRainLevel(e.getPartialTick().getGameTimeDeltaPartialTick(false)));
                }
            });
            server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather clear"));
        }
        if (t == 1300) {
            java.util.List<Float> f = frames;
            frames = null;
            int up = 0;
            float max = 0.0F;
            for (int i = 1; i < f.size(); i++) {
                if (f.get(i) > f.get(i - 1) + 0.02F) {
                    up++;
                }
                max = Math.max(max, f.get(i));
            }
            OtherSide.LOGGER.info("[plaza demo] rain stopping: {} frames, {} jumps up, highest {} (a drizzle shows under {})", f.size(), up, max,
                    com.marco.otherside.client.RainClient.LIGHT + 0.01F);
        }
        // (1.73.0) back on the island: the gate from inside where the path meets it, a keep's glass, and Mit talking
        int gate = com.marco.otherside.worldgen.plaza.PlazaCastle.GATE_Z;
        int[] keep = com.marco.otherside.worldgen.plaza.PlazaCastle.KEEPS[0];
        switch (t) {
            case 1305 -> server.execute(() -> StarAtlas.travel(server.getPlayerList().getPlayer(uuid), StarAtlas.Place.FOUNTAIN_PLAZA));
            case 1420 -> view(server, uuid, new Vec3(0.5D, g + 3.6D, gate - 11.5D), new Vec3(0.5D, g + 1.5D, gate));
            case 1500 -> shot(mc, "plaza_gate_close");
            case 1505 -> view(server, uuid, new Vec3(keep[0] - 0.5D, g + 7.0D, keep[1] - 12.5D), new Vec3(keep[0] - 2.5D, g + 6.5D, keep[1] - 6.5D));
            case 1570 -> shot(mc, "plaza_panes");
            case 1575 -> view(server, uuid, mit.add(0.4D, 1.3D, 3.4D), mit.add(0.0D, 1.1D, 0.0D));
            case 1625 -> shot(mc, "plaza_mit_stars");
            case 1630 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                level.getEntities(OtherSide.MIT.get(), e -> true).stream().findFirst().ifPresent(m -> MitQuest.talk(player, m));
            });
            case 1665 -> shot(mc, "plaza_mit_voice");
            case 1666 -> OtherSide.LOGGER.info("[plaza demo] her voice is known: {}, screen: {}",
                    mc.getSoundManager().getSoundEvent(MitQuest.voice("dialogue.otherside.mit.hello.0")) != null,
                    mc.screen == null ? null : mc.screen.getClass().getSimpleName());
            case 1690 -> {
                OtherSide.LOGGER.info("[plaza demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static java.util.List<Float> frames;
    private static int introFrames;
    private static int introDone;

    private static int walk() {
        return com.marco.otherside.worldgen.plaza.PlazaCastle.WALK;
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
        if (castleOnly()) {
            castleTick(mc, server, uuid, g, mit);
            return;
        }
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
            case 45 -> shot(mc, "plaza_atlas_intro_rise");
            case 55 -> shot(mc, "plaza_atlas_intro_open");
            case 59 -> shot(mc, "plaza_atlas_intro_opened");
            case 70 -> shot(mc, "plaza_atlas_intro_dive");
            case 125 -> shot(mc, "plaza_atlas");
            case 130 -> {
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
            case 200 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 2.6D, 70.5D), new Vec3(0.5D, g + 8, 0.5D)));
            case 260 -> shot(mc, "plaza_arrival");
            case 265 -> server.execute(() -> view(server, uuid, new Vec3(62.0D, g + 48, 70.0D), new Vec3(0.5D, g, 0.5D)));
            case 330 -> {
                shot(mc, "plaza_aerial");
                server.execute(() -> dumpFountain(server));
            }
            case 335 -> server.execute(() -> view(server, uuid, new Vec3(-26.0D, g + 6, 4.0D), new Vec3(0.5D, g + 9, 0.5D)));
            case 390 -> shot(mc, "plaza_fountain");
            case 395 -> server.execute(() -> view(server, uuid, new Vec3(15.5D, g + 3.2D, -1.5D), new Vec3(27.5D, g + 2.5D, -11.5D)));
            case 440 -> shot(mc, "plaza_stalls_east");
            case 445 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 4.0D, -14.0D), new Vec3(0.5D, g + 14, -46.0D)));
            case 490 -> shot(mc, "plaza_north");
            case 495 -> server.execute(() -> view(server, uuid, new Vec3(21.5D, g + 2.6D, -10.5D), new Vec3(28.5D, g + 2.2D, -10.5D)));
            case 540 -> shot(mc, "plaza_keeper");
            case 541 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 120, 150.0D), new Vec3(0.5D, g, 0.5D)));
            case 541 + 60 -> shot(mc, "plaza_island");
            case 602 -> server.execute(() -> view(server, uuid, new Vec3(44.0D, g + 9, 40.0D), new Vec3(66.0D, g + 4, 62.0D)));
            case 602 + 60 -> shot(mc, "plaza_forest");
            case 663 -> server.execute(() -> view(server, uuid, new Vec3(54.5D, g + 4, 0.5D), new Vec3(72.5D, g + 1.5D, 0.5D)));
            case 663 + 60 -> shot(mc, "plaza_lookout");
            // Mit
            case 745 -> server.execute(() -> view(server, uuid, mit.add(0.0D, 1.5D, 3.2D), mit.add(0.0D, 1.2D, 0.0D)));
            case 800 -> shot(mc, "plaza_mit_front");
            case 810 -> shot(mc, "plaza_mit_front_2");
            case 815 -> server.execute(() -> view(server, uuid, mit.add(3.0D, 1.4D, 1.0D), mit.add(0.0D, 1.2D, 0.0D)));
            case 870 -> shot(mc, "plaza_mit_side");
            case 875 -> server.execute(() -> view(server, uuid, mit.add(-1.6D, 1.6D, -2.6D), mit.add(0.0D, 1.2D, 0.0D)));
            case 920 -> shot(mc, "plaza_mit_back");
            case 925 -> server.execute(() -> {
                view(server, uuid, mit.add(0.8D, 1.5D, 3.4D), mit.add(0.0D, 1.2D, 0.0D));
                MitEntity m = mit(server);
                if (m != null) {
                    m.startTalking(server.getPlayerList().getPlayer(uuid));
                }
            });
            case 940 -> shot(mc, "plaza_mit_wave_1");
            case 952 -> shot(mc, "plaza_mit_wave_2");
            case 964 -> shot(mc, "plaza_mit_wave_3");
            case 1020 -> server.execute(() -> {
                mc.options.hideGui = false;
                MitEntity m = mit(server);
                if (m != null) {
                    MitQuest.talk(server.getPlayerList().getPlayer(uuid), m);
                }
            });
            case 1060 -> shot(mc, "plaza_dialogue_1");
            case 1062 -> mc.execute(() -> {
                if (mc.screen != null) {
                    mc.screen.mouseClicked(0, 0, 0);
                    mc.screen.mouseClicked(0, 0, 0);
                }
            });
            case 1100 -> shot(mc, "plaza_dialogue_2");
            case 1105 -> mc.setScreen(null);
            // 1.70.0: the keepers' own shop screen: opening, settled, an offer chosen, a purchase
            case 1106 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.EMERALD, 64));
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                var keepers = level.getEntitiesOfClass(com.marco.otherside.entity.PlazaMerchantEntity.class,
                        new net.minecraft.world.phys.AABB(PlazaPlan.MIT).inflate(60.0D),
                        k -> k.shop() == com.marco.otherside.entity.PlazaMerchantEntity.Shop.WEAPONS);
                if (!keepers.isEmpty()) {
                    var k = keepers.get(0);
                    view(server, uuid, k.position().add(0.0D, 1.6D, 0.0D).add(k.getLookAngle().scale(2.5D)), k.getEyePosition());
                    k.interact(player, InteractionHand.MAIN_HAND);
                }
            });
            case 1111 -> shot(mc, "plaza_shop_opening");
            case 1140 -> shot(mc, "plaza_shop");
            case 1142 -> mc.execute(() -> {
                if (mc.screen instanceof com.marco.otherside.client.PlazaShopScreen shop) {
                    shop.mouseClicked(shop.getGuiLeft() + 20, shop.getGuiTop() + 18 + 20 + 6, 0);
                }
            });
            case 1150 -> shot(mc, "plaza_shop_chosen");
            case 1152 -> mc.execute(() -> {
                if (mc.screen instanceof com.marco.otherside.client.PlazaShopScreen shop) {
                    mc.gameMode.handleInventoryMouseClick(shop.getMenu().containerId, 2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
                }
            });
            case 1156 -> shot(mc, "plaza_shop_bought");
            case 1165 -> mc.setScreen(null);
            case 1170 -> server.execute(() -> {
                // (the plaza keeps the Overworld's clock)
                mc.options.hideGui = true;
                server.overworld().setDayTime(14000L);
                view(server, uuid, new Vec3(-30.0D, g + 14, 40.0D), new Vec3(0.5D, g + 6, 0.5D));
            });
            case 1230 -> shot(mc, "plaza_night");
            // 1.71.0: the aurora over the island at midnight, and Mit glowing with her stars
            case 1235 -> server.execute(() -> {
                server.overworld().setDayTime(18000L);
                view(server, uuid, new Vec3(0.5D, g + 4, 40.0D), new Vec3(0.5D, g + 60, -60.0D));
            });
            case 1290 -> shot(mc, "plaza_aurora");
            case 1355 -> server.execute(() -> view(server, uuid, mit.add(0.0D, 1.5D, 3.6D), mit.add(0.0D, 1.2D, 0.0D)));
            case 1410 -> shot(mc, "plaza_mit_night");
            case 1430 -> {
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
