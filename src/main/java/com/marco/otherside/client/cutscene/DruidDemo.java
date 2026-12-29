package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.book.BookScreen;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Morph;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=druid}): a grassy island high over the player's spot
 * with three trees (oak, birch, cherry) and a small pond. Screenshots ({@code run/screenshots/druid_*.png}): leaves
 * falling (and lying on the grass and the pond); the inventory with the Druid Gem Necklace on the head and the new
 * Mystic Sap and Portal Key sprites in the hotbar; the grimoire flying around the player at three moments; the
 * bestiary with the chosen form; the player shapeshifted into a spider and a cow (and back), the cow's health in the HUD; the
 * shop tab with the buy-practice button. Then removes everything
 * and quits.
 */
public final class DruidDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static BlockPos origin;
    private static ItemStack[] previousSlots;
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final int SIZE = 15;

    private DruidDemo() {
    }

    public static boolean enabled() {
        return "druid".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 130 -> shot(mc, "druid_leaves");
            case 131 -> look(server, uuid, origin.offset(9, 2, 12), origin.offset(11, -1, 10));
            case 170 -> shot(mc, "druid_leaves_close");
            case 172 -> {
                // stand on the grass in the middle
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.setGameMode(GameType.SURVIVAL);
                        player.teleportTo(player.serverLevel(), origin.getX() + 7.5D, origin.getY(), origin.getZ() + 9.5D, 200.0F, 10.0F);
                    }
                });
            }
            case 180 -> {
                mc.options.hideGui = false;
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case 192 -> shot(mc, "druid_inventory");
            case 194 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 205 -> shot(mc, "druid_grimoire_1");
            case 230 -> shot(mc, "druid_grimoire_2");
            case 255 -> shot(mc, "druid_grimoire_3");
            case 257 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                BookScreen.show(BookScreen.BEASTS, 0);
                mc.setScreen(new BookScreen());
            }
            case 262 -> {
                if (mc.screen instanceof BookScreen screen) {
                    for (int i = 0; i < 8; i++) {
                        screen.mouseScrolled(100, 200, 0, -1);
                    }
                }
            }
            case 272 -> shot(mc, "druid_bestiary");
            case 274 -> {
                mc.setScreen(null);
                BookScreen.show(BookScreen.MAGIC, 0);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                server.execute(() -> Magic.cast(server.getPlayerList().getPlayer(uuid)));
            }
            case 290 -> shot(mc, "druid_morph_spider");
            case 291 -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 300 -> shot(mc, "druid_morph_spider_view");
            case 302 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                OtherSide.LOGGER.info("[druid demo] as a spider: {} x {}", player.getBbWidth(), player.getBbHeight());
                Magic.cast(player);
                OtherSide.LOGGER.info("[druid demo] cast again, shapeshifted: {}, size {}", Morph.isMorphed(player), player.getBbHeight());
                Morph.choose(player, BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.COW));
                MagicData data = Magic.of(player);
                for (Spell spell : Spell.values()) {
                    data.setReadyAt(spell, 0L);
                }
                data.setManaRaising(100);
                Magic.cast(player);
                OtherSide.LOGGER.info("[druid demo] now: {}", Morph.formOf(player));
            });
            case 304 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 320 -> shot(mc, "druid_morph_cow");
            case 321 -> {
                // the cow's health in the HUD
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.setGameMode(GameType.SURVIVAL);
                        OtherSide.LOGGER.info("[druid demo] as a cow: health {}/{}", player.getHealth(), player.getMaxHealth());
                    }
                });
            }
            case 330 -> shot(mc, "druid_morph_health");
            case 332 -> {
                BookScreen.show(BookScreen.MAGIC, 1);
                mc.setScreen(new BookScreen());
            }
            case 342 -> shot(mc, "druid_practice_shop");
            case 344 -> {
                mc.setScreen(null);
                BookScreen.show(BookScreen.MAGIC, 0);
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 346 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    OtherSide.LOGGER.info("[druid demo] back: health {}/{}", player.getHealth(), player.getMaxHealth());
                }
            });
            case 370 -> {
                OtherSide.LOGGER.info("[druid demo] done");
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
            Vec3 eye = Vec3.atCenterOf(eyeAt);
            Vec3 to = Vec3.atCenterOf(target).subtract(eye);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - 1.62D, eye.z, (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F,
                    (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[druid demo] {}", msg.getString()));
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        PLACED.add(pos.immutable());
    }

    private static void tree(ServerLevel level, BlockPos base, BlockState log, BlockState leaves) {
        BlockState leaf = leaves.setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y < 5; y++) {
            place(level, base.above(y), log);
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
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.CREATIVE);
        origin = BlockPos.containing(player.getX() - SIZE / 2.0D, Math.max(player.getY() + 20.0D, 130.0D), player.getZ() - SIZE / 2.0D);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                place(level, origin.offset(x, -2, z), Blocks.DIRT.defaultBlockState());
                boolean pond = x >= 9 && x <= 12 && z >= 8 && z <= 11;
                place(level, origin.offset(x, -1, z), pond ? Blocks.WATER.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        tree(level, origin.offset(3, 0, 4), Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState());
        tree(level, origin.offset(10, 0, 5), Blocks.BIRCH_LOG.defaultBlockState(), Blocks.BIRCH_LEAVES.defaultBlockState());
        tree(level, origin.offset(5, 0, 10), Blocks.CHERRY_LOG.defaultBlockState(), Blocks.CHERRY_LEAVES.defaultBlockState());

        // magic with Shapeshift, the bestiary with defeated creatures, the necklace and a grimoire on, the new sprites in hand
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.MORPH, 1);
        data.select(Spell.MORPH);
        data.setManaRaising(100);
        Bestiary.Data bestiary = Bestiary.of(player);
        for (EntityType<?> type : new EntityType<?>[]{EntityType.COW, EntityType.COW, EntityType.SPIDER, EntityType.CHICKEN, EntityType.HUSK}) {
            bestiary.kill(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        }
        Morph.choose(player, BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.SPIDER));
        var slots = Accessories.of(player);
        previousSlots = new ItemStack[]{slots.getStackInSlot(Accessories.HEAD).copy(), slots.getStackInSlot(Accessories.GRIMOIRE).copy(),
                player.getInventory().getItem(0).copy(), player.getInventory().getItem(1).copy(), player.getInventory().getItem(2).copy()};
        slots.setStackInSlot(Accessories.HEAD, new ItemStack(OtherSide.DRUID_NECKLACE.get()));
        slots.setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        player.getInventory().setItem(0, new ItemStack(OtherSide.MYSTIC_SAP.get()));
        player.getInventory().setItem(1, new ItemStack(OtherSide.PORTAL_KEY.get()));
        player.getInventory().setItem(2, new ItemStack(OtherSide.DRUID_NECKLACE.get()));
        Magic.sync(player);
        // over the island, looking at the trees
        Vec3 eye = Vec3.atCenterOf(origin.offset(7, 4, SIZE + 3));
        Vec3 to = Vec3.atCenterOf(origin.offset(7, 2, 6)).subtract(eye);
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
        ServerLevel level = player.serverLevel();
        var slots = Accessories.of(player);
        slots.setStackInSlot(Accessories.HEAD, previousSlots[0]);
        slots.setStackInSlot(Accessories.GRIMOIRE, previousSlots[1]);
        for (int i = 0; i < 3; i++) {
            player.getInventory().setItem(i, previousSlots[2 + i]);
        }
        for (int i = PLACED.size() - 1; i >= 0; i--) {
            level.setBlock(PLACED.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[druid demo] restored");
    }
}
