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
            case 300 -> server.execute(() -> view(server, uuid, new Vec3(120.0D, g + 80, cz + 90), new Vec3(0.5D, g, cz - 40)));
            case 420 -> shot(mc, "city_air");
            case 425 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 4, PlazaCastle.GATE_Z - 6), new Vec3(0.5D, g + 6, cz)));
            case 500 -> shot(mc, "city_bridge");
            case 505 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 5, cz - 40), new Vec3(0.5D, g + 8, cz)));
            case 580 -> shot(mc, "city_street");
            case 585 -> server.execute(() -> {
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                FountainPlaza.populateCity(level);
                view(server, uuid, new Vec3(-10.5D, g + 4, cz + 0.5D), new Vec3(-19.0D, g + 2.5D, cz + 0.5D));
            });
            case 660 -> shot(mc, "city_scrapper");
            case 665 -> server.execute(() -> view(server, uuid, new Vec3(0.5D, g + 4, cz + 10), new Vec3(0.5D, g + 2.5D, cz + 20)));
            case 730 -> shot(mc, "city_clinic");
            case 735 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                mc.options.hideGui = false;
                player.setGameMode(GameType.SURVIVAL);
                player.setInvulnerable(true);
                view(server, uuid, new Vec3(0.5D, g + 2.6D, cz + 16), new Vec3(0.5D, g + 2.5D, cz + 19));
                player.serverLevel().getEntitiesOfClass(PlazaMerchantEntity.class, new AABB(new BlockPos(0, g + 1, cz + 19)).inflate(8.0D))
                        .stream().findFirst().ifPresent(k -> k.interact(player, InteractionHand.MAIN_HAND));
            });
            case 790 -> shot(mc, "city_shop");
            case 795 -> {
                mc.setScreen(new MagicScreen());
            }
            case 830 -> shot(mc, "city_f6");
            case 835 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = player.serverLevel();
                    for (int i = 0; i < 3; i++) {
                        BlockPos at = new BlockPos(-2 + i * 2, g + 1, cz - 20);
                        var door = OtherSide.ARCANE_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
                        level.setBlock(at, door, 2);
                        level.setBlock(at.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
                        ArcaneDoorBlock.seal(level, at, i);
                    }
                    view(server, uuid, new Vec3(0.5D, g + 2.6D, cz - 15.5D), new Vec3(0.5D, g + 2.0D, cz - 20));
                });
            }
            case 890 -> shot(mc, "city_doors");
            case 895 -> server.execute(() -> {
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
            case 940 -> CityClient.forceScan = true;
            case 990 -> shot(mc, "city_scan");
            case 995 -> {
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
            case 1040 -> shot(mc, "city_robot");
            case 1045 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 1070 -> shot(mc, "city_robot_front");
            case 1720 -> shot(mc, "city_reborn");
            case 1730 -> {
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
