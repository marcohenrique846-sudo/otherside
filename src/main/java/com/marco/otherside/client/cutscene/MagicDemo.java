package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.book.BookScreen;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=magic}): places the abandoned house ahead of the
 * player (outside and inside shots), reads the Magic Book (the HUD bars), opens the magic screen, trains a few spells, shows
 * the spell selector (Alt + wheel) and casts the Arcane Bolt at husks and the Mana Shield; the HUD after use and hidden,
 * the spell tree; then equips the grimoire out in the open (third person from behind and in front, a spell leaving it,
 * first person, the inventory with the book slot, the tree with the grimoire branch). Screenshots
 * {@code run/screenshots/magic_*.png} and {@code grimoire_*.png}; then removes everything, puts the player's magic,
 * hand, grimoire slot, mode and place back, and quits.
 */
public final class MagicDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousHand = ItemStack.EMPTY;
    private static net.minecraft.nbt.CompoundTag previousMagic;
    private static BlockPos house;
    private static final List<Husk> HUSKS = new ArrayList<>();

    private MagicDemo() {
    }

    public static boolean enabled() {
        return "magic".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 70 -> shot(mc, "magic_house_outside");
            case 72 -> server.execute(() -> look(server.getPlayerList().getPlayer(uuid), Vec3.atLowerCornerOf(house).add(2.5D, 1.0D, 2.5D),
                    Vec3.atCenterOf(house.offset(8, 1, 6))));
            case 90 -> shot(mc, "magic_house_inside");
            case 92 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.MAGIC_BOOK.get()));
                    player.getMainHandItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
                }
            });
            case 96 -> mc.options.hideGui = false;
            case 110 -> shot(mc, "magic_unlocked_hud");
            case 112 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    MagicData data = Magic.of(player);
                    data.addXp(80);
                    while (data.practiceLevel() < 23) {
                        data.addPractice(1);
                    }
                    Magic.train(player, Spell.MANA_SHIELD);
                    Magic.train(player, Spell.BLINK);
                    Magic.train(player, Spell.ARCANE_BOLT);
                    data.select(Spell.ARCANE_BOLT);
                    Magic.sync(player);
                }
            });
            case 118 -> mc.setScreen(new BookScreen());
            case 128 -> shot(mc, "magic_screen");
            case 130 -> {
                mc.setScreen(null);
                com.marco.otherside.client.magic.MagicClient.showSelector(true);
            }
            case 131 -> shot(mc, "magic_selector_opening");
            case 132 -> server.execute(() -> husks(server.getPlayerList().getPlayer(uuid)));
            case 140 -> shot(mc, "magic_selector");
            case 141 -> com.marco.otherside.client.magic.MagicClient.turnSelector(1);
            case 142 -> shot(mc, "magic_selector_turning");
            case 145 -> shot(mc, "magic_selector_turned");
            case 146 -> {
                com.marco.otherside.client.magic.MagicClient.turnSelector(-1);
                com.marco.otherside.client.magic.MagicClient.showSelector(false);
            }
            case 150 -> server.execute(() -> Magic.cast(server.getPlayerList().getPlayer(uuid)));
            case 152 -> shot(mc, "magic_arcane_bolt");
            case 170 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    Magic.of(player).select(Spell.MANA_SHIELD);
                    Magic.cast(player);
                }
            });
            case 173 -> shot(mc, "magic_mana_shield");
            case 180 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    // mana full and nothing new: the HUD slides away after 5 s
                    MagicData data = Magic.of(player);
                    data.setMana(data.getMaxMana());
                    Magic.sync(player);
                    // the new sprites in the hotbar
                    for (int i = 0; i < 4; i++) {
                        SLOTS[i] = player.getInventory().getItem(5 + i).copy();
                    }
                    player.getInventory().setItem(5, new ItemStack(OtherSide.SOUL.get(), 5));
                    player.getInventory().setItem(6, new ItemStack(OtherSide.MAGIC_BOOK.get()));
                    player.getInventory().setItem(7, new ItemStack(OtherSide.TENTACLE_PACK.get()));
                    player.getInventory().setItem(8, new ItemStack(OtherSide.OTHERSIDE.get()));
                }
            });
            case 200 -> shot(mc, "magic_hud_after_use");
            case 380 -> shot(mc, "magic_hud_hidden");
            case 382 -> {
                mc.options.hideGui = true;
                mc.setScreen(new BookScreen());
            }
            case 390 -> shot(mc, "magic_tree");
            case 392 -> {
                mc.setScreen(null);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        // the grimoire in the book slot, and its spells
                        var slots = com.marco.otherside.accessory.Accessories.of(player);
                        previousGrimoire = slots.getStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE).copy();
                        slots.setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
                        MagicData data = Magic.of(player);
                        data.addXp(40);
                        Magic.train(player, Spell.FLAME);
                        Magic.train(player, Spell.GUST);
                        data.select(Spell.FLAME);
                        Magic.sync(player);
                        // out in the open, for the third-person shots
                        ServerLevel level = player.serverLevel();
                        int x = house.getX() - 8;
                        int z = house.getZ() + 4;
                        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        player.teleportTo(level, x + 0.5D, y, z + 0.5D, 90.0F, 10.0F);
                    }
                });
            }
            case 410 -> shot(mc, "grimoire_back");
            case 412 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 425 -> shot(mc, "grimoire_front");
            case 427 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 435 -> server.execute(() -> Magic.cast(server.getPlayerList().getPlayer(uuid)));
            case 437 -> shot(mc, "grimoire_cast");
            case 440 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 450 -> shot(mc, "grimoire_first_person");
            case 452 -> {
                mc.options.hideGui = false;
                mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            }
            case 462 -> shot(mc, "grimoire_inventory");
            case 463 -> BookScreen.show(BookScreen.MAGIC, 1);
            case 464 -> {
                mc.options.hideGui = true;
                mc.setScreen(new BookScreen());
            }
            case 474 -> shot(mc, "grimoire_tree");
            case 476 -> {
                BookScreen.show(BookScreen.MAGIC, 0);
                mc.setScreen(new BookScreen());
            }
            case 486 -> shot(mc, "magic_tab_spells");
            case 488 -> {
                BookScreen.show(BookScreen.BEASTS, 0);
                mc.setScreen(new BookScreen());
            }
            case 500 -> shot(mc, "magic_tab_bestiary");
            case 501 -> {
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        StringBuilder met = new StringBuilder();
                        com.marco.otherside.magic.Bestiary.forEach(player, id -> met.append(id).append(' '));
                        OtherSide.LOGGER.info("[magic demo] bestiary: {}", met);
                    }
                });
                if (mc.screen instanceof BookScreen screen) {
                    for (int i = 0; i < 12; i++) {
                        screen.mouseScrolled(100, 200, 0, -1);
                    }
                }
            }
            case 508 -> shot(mc, "magic_tab_bestiary_creatures");
            case 510 -> mc.setScreen(null);
            case 512 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 532 -> {
                OtherSide.LOGGER.info("[magic demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[magic demo] {}", msg.getString()));
    }

    /** Puts the player at {@code eye - 1.62} looking at {@code target}. */
    private static void look(ServerPlayer player, Vec3 at, Vec3 target) {
        if (player == null) {
            return;
        }
        Vec3 eye = at.add(0.0D, player.getEyeHeight(), 0.0D);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, yaw, pitch);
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
        previousHand = player.getMainHandItem().copy();
        previousMagic = Magic.of(player).serializeNBT(level.registryAccess());
        Magic.of(player).deserializeNBT(level.registryAccess(), new net.minecraft.nbt.CompoundTag());
        Magic.sync(player);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable = true;
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, 0.0F).scale(12.0D));
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(ahead.x), Mth.floor(ahead.z));
        house = BlockPos.containing(ahead.x, y - 1, ahead.z);
        var template = level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "abandoned_house"));
        template.ifPresent(t -> t.placeInWorld(level, house, house, new StructurePlaceSettings(), level.random, 2));
        int viewY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, house.getX() + 5, house.getZ() - 9);
        look(player, new Vec3(house.getX() + 5.5D, Math.max(viewY, house.getY() + 1) + 1.0D, house.getZ() - 8.5D), Vec3.atLowerCornerOf(house).add(5.5D, 3.0D, 4.5D));
    }

    /** Three husks in a row ahead of the player, inside the house. */
    private static void husks(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        look(player, Vec3.atLowerCornerOf(house).add(5.5D, 1.0D, 1.5D), Vec3.atLowerCornerOf(house).add(5.5D, 1.8D, 7.0D));
        for (int i = 0; i < 3; i++) {
            Husk husk = EntityType.HUSK.create(level);
            husk.moveTo(house.getX() + 4.5D + i, house.getY() + 1.0D, house.getZ() + 4.5D, 180.0F, 0.0F);
            husk.setNoAi(true);
            husk.setPersistenceRequired();
            level.addFreshEntity(husk);
            HUSKS.add(husk);
        }
    }

    private static final ItemStack[] SLOTS = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private static ItemStack previousGrimoire = ItemStack.EMPTY;

    private static void restore(ServerPlayer player) {
        HUSKS.forEach(Husk::discard);
        HUSKS.clear();
        if (player == null || startPos == null) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            player.getInventory().setItem(5 + i, SLOTS[i]);
        }
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE, previousGrimoire);
        ServerLevel level = player.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(house, house.offset(10, 8, 8))) {
            level.setBlock(pos, pos.getY() == house.getY() ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        Magic.of(player).deserializeNBT(level.registryAccess(), previousMagic);
        Magic.sync(player);
        player.getAbilities().invulnerable = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[magic demo] restored");
    }
}
