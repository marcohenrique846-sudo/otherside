package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.magic.MorphMenuScreen;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Morph;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=wind}): a meadow high over the player's spot (grass,
 * flowers, a pond, two trees). Screenshots ({@code run/screenshots/wind_*.png}): the meadow calm; {@code /weather wind}, then
 * the meadow in the wind twice a moment apart (the plants lean differently) and close to the flowers; then the
 * Shapeshift menu (as if V were held) with defeated creatures and a boss left out, the player turned into a pig from it,
 * and the mana draining. Then removes everything and quits.
 */
public final class WindDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static ItemStack previousHead = ItemStack.EMPTY;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 17;

    private WindDemo() {
    }

    public static boolean enabled() {
        return "wind".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 90 -> shot(mc, "wind_calm");
            case 92 -> server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather wind 3000"));
            case 450 -> {
                OtherSide.LOGGER.info("[wind demo] wind strength {}, particles {}", com.marco.otherside.client.WindClient.strength(1.0F),
                        mc.particleEngine.countParticles());
                shot(mc, "wind_meadow_1");
            }
            case 466 -> shot(mc, "wind_meadow_2");
            case 467 -> look(server, uuid, origin.offset(8, 3, 17), origin.offset(8, -1, 12));
            case 486 -> shot(mc, "wind_pond");
            case 488 -> look(server, uuid, origin.offset(8, 1, 9), origin.offset(8, -1, 6));
            case 530 -> shot(mc, "wind_flowers_1");
            case 534 -> shot(mc, "wind_flowers_2");
            case 544 -> {
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.setGameMode(GameType.SURVIVAL); // so the shape costs mana
                    }
                });
                mc.options.hideGui = false;
                mc.setScreen(new MorphMenuScreen(false));
            }
            case 556 -> shot(mc, "wind_morph_menu");
            case 558 -> {
                if (mc.screen instanceof MorphMenuScreen menu) {
                    int pig = menu.forms().indexOf(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG));
                    OtherSide.LOGGER.info("[wind demo] menu: {}", menu.forms());
                    menu.pick(pig);
                }
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 575 -> shot(mc, "wind_morph_pig");
            case 576 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    OtherSide.LOGGER.info("[wind demo] now {}, mana {}", Morph.formOf(player), Magic.of(player).getMana());
                }
            });
            case 636 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    OtherSide.LOGGER.info("[wind demo] 3 s later: mana {}", Magic.of(player).getMana());
                }
            });
            case 638 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(4), "weather clear");
                    restore(server.getPlayerList().getPlayer(uuid));
                });
            }
            case 660 -> {
                OtherSide.LOGGER.info("[wind demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void look(MinecraftServer server, UUID uuid, BlockPos eyeAt, BlockPos target) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                return;
            }
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            Vec3 eye = Vec3.atCenterOf(eyeAt);
            Vec3 to = Vec3.atCenterOf(target).subtract(eye);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                    (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[wind demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        PLACED.add(pos.immutable());
    }

    private static void tree(ServerLevel level, BlockPos base) {
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y < 5; y++) {
            place(level, base.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        for (int y = 3; y <= 6; y++) {
            int r = y <= 4 ? 2 : 1;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if ((x != 0 || z != 0 || y > 4) && !(Math.abs(x) == r && Math.abs(z) == r && y == 4)) {
                        place(level, base.offset(x, y, z), leaf);
                    }
                }
            }
        }
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(6000, 0, false, false);
        com.marco.otherside.world.WindWeather.calm(level);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - SIZE / 2.0D);
        BlockState[] plants = {Blocks.SHORT_GRASS.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(),
                Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(),
                Blocks.FERN.defaultBlockState()};
        var random = level.random;
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                place(level, origin.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
                boolean pond = x >= 5 && x <= 11 && z >= 10 && z <= 14;
                place(level, origin.offset(x, -1, z), pond ? Blocks.WATER.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                if (!pond && random.nextFloat() < 0.75F) {
                    place(level, origin.offset(x, 0, z), plants[random.nextInt(plants.length)]);
                }
            }
        }
        for (BlockPos base : new BlockPos[]{origin.offset(3, 0, 4), origin.offset(13, 0, 5)}) {
            level.setBlock(base, Blocks.AIR.defaultBlockState(), 2);
            tree(level, base);
        }
        // Shapeshift ready: the necklace on, creatures (and a boss) defeated
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.MORPH, 1);
        data.select(Spell.MORPH);
        data.setManaRaising(100);
        Bestiary.Data bestiary = Bestiary.of(player);
        for (EntityType<?> type : new EntityType<?>[]{EntityType.PIG, EntityType.COW, EntityType.SPIDER, EntityType.CHICKEN, EntityType.SHEEP,
                EntityType.WOLF, EntityType.WARDEN}) {
            bestiary.kill(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        }
        previousHead = Accessories.of(player).getStackInSlot(Accessories.HEAD).copy();
        Accessories.of(player).setStackInSlot(Accessories.HEAD, new ItemStack(OtherSide.DRUID_NECKLACE.get()));
        Magic.sync(player);
        Vec3 eye = Vec3.atCenterOf(origin.offset(8, 3, SIZE + 2));
        Vec3 to = Vec3.atCenterOf(origin.offset(8, 0, 6)).subtract(eye);
        player.teleportTo(level, eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        if (Morph.isMorphed(player)) {
            Morph.revert(player);
        }
        Accessories.of(player).setStackInSlot(Accessories.HEAD, previousHead);
        ServerLevel level = player.serverLevel();
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[wind demo] restored");
    }
}
