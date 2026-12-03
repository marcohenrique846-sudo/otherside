package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.ArcaneDoorBlock;
import com.marco.otherside.client.city.CityClient;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.entity.PlazaMerchantEntity;
import com.marco.otherside.world.FountainPlaza;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaCastle;
import com.marco.otherside.worldgen.plaza.PlazaCity;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=city}, 1.83.0): the retro-future city and its bridge, a
 * shop window, the arcane doors, the scanner, the little robot and the magic screen ({@code run/screenshots/city_*.png}).
 */
public final class CityDemo {

    private static int ticks;

    private CityDemo() {
    }

    public static boolean enabled() {
        return "city".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        int cz = PlazaCity.CZ;
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.CREATIVE);
                server.overworld().setDayTime(6000L);
                StarAtlas.travel(player, StarAtlas.Place.FOUNTAIN_PLAZA);
            });
            case 40 -> mc.options.hideGui = true;
            case 300 -> server.execute(() -> view(server, uuid, new Vec3(150.0D, g + 150, cz - 220), new Vec3(0.0D, g + 20, cz)));
            case 480 -> shot(mc, "city_air");
            case 485 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 14, cz - 235), new Vec3(0.5D, g + 30, cz)));
            case 580 -> shot(mc, "city_bridge");
            case 585 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 4, cz - 96), new Vec3(-6.0D, g + 20, cz - 40)));
            case 660 -> shot(mc, "city_street");
            case 665 -> server.execute(() -> view(server, uuid, new Vec3(-51.5D, g + 7, cz - 75), new Vec3(-125.0D, g + 6, cz - 75)));
            case 730 -> {
                shot(mc, "city_screens");
                server.execute(() -> view(server, uuid, new Vec3(-98.5D, g + 5, cz - 74.5D), new Vec3(-125.0D, g + 6, cz - 74.5D)));
            }
            case 800 -> {
                shot(mc, "city_scrapper");
                server.execute(() -> view(server, uuid, new Vec3(25.5D, g + 4, cz + 119), new Vec3(25.5D, g + 2.5D, cz + 125)));
            }
            case 870 -> server.execute(() -> {
                FountainPlaza.populateCity(server.getLevel(FountainPlaza.LEVEL));
            });
            case 890 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                mc.options.hideGui = false;
                player.setGameMode(GameType.SURVIVAL);
                player.setInvulnerable(true);
                view(server, uuid, new Vec3(25.5D, g + 2.6D, cz + 122), new Vec3(25.5D, g + 2.5D, cz + 125));
                player.serverLevel().getEntitiesOfClass(PlazaMerchantEntity.class, new AABB(new BlockPos(25, g + 1, cz + 125)).inflate(8.0D))
                        .stream().findFirst().ifPresent(k -> k.interact(player, InteractionHand.MAIN_HAND));
            });
            case 940 -> shot(mc, "city_shop");
            case 945 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    var magic = com.marco.otherside.magic.Magic.of(player);
                    magic.unlock();
                    magic.setLevel(com.marco.otherside.magic.Spell.BLINK, 1);
                    magic.setLevel(com.marco.otherside.magic.Spell.MANA_SHIELD, 2);
                    magic.setLevel(com.marco.otherside.magic.Spell.FLAME, 1);
                    com.marco.otherside.magic.Magic.sync(player);
                });
            }
            case 970 -> {
                MagicScreen.show(0, 0);
                mc.setScreen(new MagicScreen());
            }
            case 1010 -> shot(mc, "city_tree");
            case 1035 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = player.serverLevel();
                    for (int i = 0; i < 4; i++) {
                        BlockPos at = new BlockPos(-3 + i * 2, g + 1, cz - 20);
                        var door = java.util.List.of(OtherSide.ARCANE_DOOR, OtherSide.CELESTIAL_ARCANE_DOOR, OtherSide.INFERNAL_ARCANE_DOOR,
                                OtherSide.DRUID_ARCANE_DOOR).get(i).get().defaultBlockState().setValue(DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
                        level.setBlock(at, door, 2);
                        level.setBlock(at.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
                        ArcaneDoorBlock.seal(level, at, i % 2 == 0 ? 0 : 2);
                    }
                    view(server, uuid, new Vec3(0.5D, g + 2.6D, cz - 15.5D), new Vec3(0.5D, g + 2.0D, cz - 20));
                });
            }
            case 1090 -> shot(mc, "city_doors");
            case 1095 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                var inventory = player.getInventory();
                inventory.clearContent();
                inventory.setItem(0, new ItemStack(OtherSide.CYBER_OPTICS.get()));
                Cyber.install(player, 0);
                inventory.setItem(1, new ItemStack(OtherSide.SCANNER_EYE.get()));
                Cyber.install(player, 1);
                inventory.setItem(2, new ItemStack(OtherSide.REBIRTH_CORE.get()));
                Cyber.install(player, 2);
                inventory.clearContent();
                ServerLevel level = player.serverLevel();
                spawn(level, EntityType.CHICKEN, new BlockPos(-3, g + 1, cz - 24));
                spawn(level, EntityType.SKELETON, new BlockPos(3, g + 1, cz - 23));
                spawn(level, EntityType.CREEPER, new BlockPos(0, g + 1, cz - 20));
                view(server, uuid, new Vec3(0.5D, g + 2.6D, cz - 31), new Vec3(0.5D, g + 1.5D, cz - 23));
            });
            case 1140 -> CityClient.forceScan = true;
            case 1190 -> shot(mc, "city_scan");
            case 1195 -> {
                CityClient.forceScan = false;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    player.teleportTo(player.serverLevel(), 0.5D, g + 1, cz - 8, 0.0F, 15.0F);
                    player.setInvulnerable(false);
                    player.die(player.serverLevel().damageSources().generic());
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 1240 -> shot(mc, "city_robot");
            case 1245 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 1270 -> shot(mc, "city_robot_front");
            case 1760 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 1798 -> shot(mc, "city_reforming_a");
            case 1806 -> shot(mc, "city_reforming_b");
            case 1814 -> shot(mc, "city_reforming_c");
            case 1822 -> shot(mc, "city_reforming_d");
            case 1830 -> shot(mc, "city_reforming_e");
            case 1920 -> shot(mc, "city_reborn");
            case 1930 -> {
                OtherSide.LOGGER.info("[city demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.spawn(level, pos, MobSpawnType.COMMAND);
        if (mob != null) {
            mob.setNoAi(true);
        }
    }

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
                msg -> OtherSide.LOGGER.info("[city demo] {}", msg.getString()));
    }
}
