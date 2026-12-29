package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.book.BookScreen;
import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=menu}): the Adventure Book. Opens it before the
 * Magic Book is read (the magic tab locked), fills the bestiary (creatures met and defeated, a boss, items found), reads
 * the book and trains a few spells, then shows each tab and sub-tab (one shot while the letters appear, one after), the
 * missions; the HUD with the Magic XP number; the grimoire seen in third person (solid) and first person (ghostly); the
 * Grappling Hook thrown at a wall (flying, caught and pulling). Screenshots {@code run/screenshots/menu_*.png}; then
 * puts the player's magic, bestiary, hand, grimoire, mode and place back, logs where the missions' search and
 * {@code /locate} find each boss's structure (they should agree), and quits.
 */
public final class MenuDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousHand = ItemStack.EMPTY;
    private static ItemStack previousGrimoire = ItemStack.EMPTY;
    private static CompoundTag previousMagic;
    private static CompoundTag previousBestiary;
    private static BlockPos wall;

    private MenuDemo() {
    }

    public static boolean enabled() {
        return "menu".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 60 -> mc.setScreen(new BookScreen());
            case 62 -> shot(mc, "menu_no_book_letters");
            case 100 -> shot(mc, "menu_no_book");
            case 102 -> {
                BookScreen.show(BookScreen.BEASTS, 1);
                mc.setScreen(new BookScreen());
            }
            case 130 -> shot(mc, "menu_bestiary_defeated");
            case 132 -> {
                BookScreen.show(BookScreen.ITEMS, 0);
                mc.setScreen(new BookScreen());
            }
            case 160 -> shot(mc, "menu_bestiary_items");
            case 162 -> {
                BookScreen.show(BookScreen.MISSIONS, 0);
                mc.setScreen(new BookScreen());
            }
            case 200 -> shot(mc, "menu_missions");
            case 202 -> {
                mc.setScreen(null);
                server.execute(() -> readBook(server.getPlayerList().getPlayer(uuid)));
            }
            case 210 -> {
                BookScreen.show(BookScreen.MAGIC, 0);
                mc.setScreen(new BookScreen());
            }
            case 213 -> shot(mc, "menu_magic_shop_letters");
            case 240 -> shot(mc, "menu_magic_shop");
            case 242 -> {
                BookScreen.show(BookScreen.MAGIC, 1);
                mc.setScreen(new BookScreen());
            }
            case 270 -> shot(mc, "menu_magic_spells");
            case 272 -> {
                BookScreen.show(BookScreen.BEASTS, 0);
                mc.setScreen(new BookScreen());
            }
            case 300 -> shot(mc, "menu_bestiary_met");
            case 302 -> {
                mc.setScreen(null);
                com.marco.otherside.client.magic.MagicClient.wakeHud();
            }
            case 310 -> shot(mc, "menu_hud");
            case 312 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> grimoire(server.getPlayerList().getPlayer(uuid)));
            }
            case 330 -> shot(mc, "menu_grimoire_third_person");
            case 332 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 345 -> shot(mc, "menu_grimoire_first_person");
            case 347 -> server.execute(() -> hook(server.getPlayerList().getPlayer(uuid)));
            case 350 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 355 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.getMainHandItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
                }
            });
            case 357 -> shot(mc, "menu_hook_flying");
            case 361 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 363 -> shot(mc, "menu_hook_caught");
            case 364 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 368 -> shot(mc, "menu_hook_pulling");
            case 380 -> shot(mc, "menu_hook_arrived");
            case 382 -> {
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                BookScreen.showEntry(Bestiary.id(OtherSide.AGENT_B75.get()), false);
                mc.setScreen(new BookScreen());
            }
            case 385 -> shot(mc, "menu_page_turning");
            case 420 -> shot(mc, "menu_page_boss");
            case 422 -> {
                BookScreen.showEntry(Bestiary.id(OtherSide.FLESH_FISH.get()), false);
                mc.setScreen(new BookScreen());
            }
            case 455 -> shot(mc, "menu_page_creature");
            case 457 -> {
                BookScreen.showEntry(Bestiary.id(EntityType.ZOMBIE), false);
                mc.setScreen(new BookScreen());
            }
            case 490 -> shot(mc, "menu_page_vanilla");
            case 492 -> {
                BookScreen.showEntry(BuiltInRegistries.ITEM.getKey(OtherSide.GRAPPLING_HOOK.get()), true);
                mc.setScreen(new BookScreen());
            }
            case 525 -> shot(mc, "menu_page_item");
            case 527 -> {
                BookScreen.show(BookScreen.ITEMS, 0);
                mc.setScreen(new BookScreen());
            }
            case 533 -> shot(mc, "menu_items_popping");
            case 567 -> shot(mc, "menu_items_after");
            case 570 -> {
                BookScreen.show(BookScreen.MISSIONS, 0);
                mc.setScreen(new BookScreen());
            }
            case 576 -> shot(mc, "menu_missions_popping");
            case 580 -> {
                BookScreen.show(BookScreen.MAGIC, 0);
                mc.setScreen(new BookScreen());
            }
            case 586 -> shot(mc, "menu_magic_popping");
            case 600 -> {
                mc.setScreen(null);
                mc.options.hideGui = false;
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 602 -> server.execute(() -> compareSearches(server.getPlayerList().getPlayer(uuid)));
            case 900 -> {
                OtherSide.LOGGER.info("[menu demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[menu demo] {}", msg.getString()));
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
        previousGrimoire = Accessories.of(player).getStackInSlot(Accessories.GRIMOIRE).copy();
        previousMagic = Magic.of(player).serializeNBT(level.registryAccess());
        previousBestiary = Bestiary.of(player).serializeNBT(level.registryAccess());
        Magic.of(player).deserializeNBT(level.registryAccess(), new CompoundTag());
        Magic.sync(player);
        var bestiary = Bestiary.of(player);
        bestiary.deserializeNBT(level.registryAccess(), new CompoundTag());
        // met and defeated: a boss, some creatures; items carried
        bestiary.kill(Bestiary.id(OtherSide.DUNE_GUARDIAN.get()));
        bestiary.see(Bestiary.id(OtherSide.AGENT_B75.get()));
        for (EntityType<?> type : new EntityType<?>[]{EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.COW, OtherSide.FLESH_FISH.get()}) {
            bestiary.kill(Bestiary.id(type));
        }
        bestiary.see(Bestiary.id(EntityType.PIG));
        bestiary.see(Bestiary.id(OtherSide.BUTTERFLY.get()));
        for (var item : new net.minecraft.world.item.Item[]{OtherSide.SOUL.get(), OtherSide.SOLID_SOUL.get(), OtherSide.GRAPPLING_HOOK.get(),
                OtherSide.DUNE_CORE.get(), OtherSide.MAGIC_BOOK.get(), OtherSide.FAIRY.get(), OtherSide.POWER_BRIBE.get()}) {
            bestiary.find(BuiltInRegistries.ITEM.getKey(item));
        }
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable = true;
    }

    /** Logs, for each mission, where the missions' search finds its structure and where {@code /locate}'s search does. */
    private static void compareSearches(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (var mission : com.marco.otherside.magic.Missions.ALL) {
            long t0 = System.nanoTime();
            BlockPos ours = com.marco.otherside.magic.Missions.find(level, mission.structure(), player.blockPosition());
            long t1 = System.nanoTime();
            var holder = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(mission.structure());
            var vanilla = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder),
                    player.blockPosition(), 6, false);
            long t2 = System.nanoTime();
            OtherSide.LOGGER.info("[menu demo] {}: missions {} ({} ms), locate {} ({} ms)", mission.structure().location(), ours, (t1 - t0) / 1_000_000L,
                    vanilla == null ? null : vanilla.getFirst(), (t2 - t1) / 1_000_000L);
        }
    }

    private static void readBook(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.addXp(400);
        while (data.practiceLevel() < 12) {
            data.addPractice(1);
        }
        Magic.train(player, Spell.MANA_SHIELD);
        Magic.train(player, Spell.BLINK);
        Magic.train(player, Spell.ARCANE_BOLT);
        data.select(Spell.ARCANE_BOLT);
        data.setManaRaising(240);
        data.spend(40.0F);
        Magic.sync(player);
    }

    private static void grimoire(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, new ItemStack(OtherSide.GRIMOIRE.get()));
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), startYaw, 10.0F);
    }

    /** A stone wall 14 blocks ahead, a little above, and the Grappling Hook in hand, looking at it. */
    private static void hook(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, ItemStack.EMPTY);
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, startYaw).scale(14.0D));
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(ahead.x), Mth.floor(ahead.z));
        wall = BlockPos.containing(ahead.x, ground, ahead.z);
        for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-2, 0, -2), wall.offset(2, 7, 2))) {
            level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.GRAPPLING_HOOK.get()));
        Vec3 target = Vec3.atCenterOf(wall.offset(0, 5, 0));
        Vec3 d = target.subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(level, player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (wall != null) {
            for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-2, 0, -2), wall.offset(2, 7, 2))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        com.marco.otherside.item.GrapplingHookItem.hooksOf(player).forEach(net.minecraft.world.entity.Entity::discard);
        Accessories.of(player).setStackInSlot(Accessories.GRIMOIRE, previousGrimoire);
        Magic.of(player).deserializeNBT(level.registryAccess(), previousMagic);
        Magic.sync(player);
        Bestiary.of(player).deserializeNBT(level.registryAccess(), previousBestiary);
        player.getAbilities().invulnerable = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
        player.setGameMode(previousMode);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        OtherSide.LOGGER.info("[menu demo] restored");
    }
}
