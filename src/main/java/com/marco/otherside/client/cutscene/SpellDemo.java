package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.magic.MagicClient;
import com.marco.otherside.magic.Magic;
import com.marco.otherside.magic.MagicData;
import com.marco.otherside.magic.Spell;
import com.marco.otherside.magic.SpellMenu;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=spells}): the spell menu's hand of cards and Pentagram
 * Cataclysm. Gives the player magic up to Magic Practice 200 with every spell and a grimoire, casts Heal seen from in
 * front (the arm raised), holds the menu open (from behind, from in front as the others see it, and from the eyes
 * pointing at a card and picking it; Heal still recharging), then casts the Cataclysm among a few still zombies (both
 * arms raised; charging, bursting, after), 400 blocks from where the player stood (its crater stays there). Then, the
 * grimoire taken off, the magic screen's cards (the spells tab and the XP shop's panel), a level 2 X-Ray Vision
 * inspecting a zombie that casts, and the menu again without the grimoire's spells. Then a Training Dummy hit twice (its
 * damage numbers), Item Transfer from a chest to another (the items flying), and the Celestial Judgment 70 blocks ahead
 * (charging, the laser, the blast, the crater; it stays there); back on the ground, a Meteor with its smaller ones and a
 * wall of bricks built by the Building spell. Screenshots {@code run/screenshots/spells_*.png}; then
 * puts the player's magic and accessories back and quits.
 */
public final class SpellDemo {

    private static int ticks;
    private static int settle;
    private static CompoundTag previousMagic;
    private static net.minecraft.world.item.ItemStack previousGrimoire = net.minecraft.world.item.ItemStack.EMPTY;
    private static net.minecraft.world.item.ItemStack previousHead = net.minecraft.world.item.ItemStack.EMPTY;
    private static GameType previousMode = GameType.SURVIVAL;
    /** Where the player was: the demo runs 400 blocks away (the Cataclysm blows a crater) and comes back. */
    private static Vec3 startPos;
    private static final List<Mob> ZOMBIES = new ArrayList<>();

    private SpellDemo() {
    }

    public static boolean enabled() {
        return "spells".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (ticks == 40 && settle++ < 240) {
            ticks--; // far from spawn: the new terrain loads first
            return;
        }
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            }
            case 30 -> server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
            case 46 -> {
                look(mc, 0.0F, 10.0F);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 50 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    Magic.of(player).select(Spell.HEAL);
                    Magic.cast(player);
                    Magic.of(player).select(Spell.ARCANE_BOLT);
                    Magic.sync(player);
                }
            });
            case 53 -> shot(mc, "spells_cast_rising");
            case 56 -> shot(mc, "spells_cast_raised");
            case 60 -> {
                look(mc, 0.0F, 10.0F);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                MagicClient.showSelector(true);
            }
            case 62 -> shot(mc, "spells_menu_opening");
            case 66 -> shot(mc, "spells_menu_back");
            case 68 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 76 -> shot(mc, "spells_menu_front");
            case 78 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                // look at the second card of the hand
                SpellMenu.Layout hand = MagicClient.menuLayout();
                look(mc, SpellMenu.cardYaw(hand, 1), SpellMenu.cardPitch(hand, 1));
            }
            case 84 -> shot(mc, "spells_menu_pointing");
            case 86 -> MagicClient.pickPointed();
            case 92 -> shot(mc, "spells_menu_picked");
            case 94 -> look(mc, 0.0F, 10.0F);
            case 96 -> MagicClient.showSelector(false);
            case 98 -> shot(mc, "spells_menu_closing");
            case 110 -> server.execute(() -> zombies(server.getPlayerList().getPlayer(uuid)));
            case 114 -> {
                look(mc, 0.0F, 10.5F);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 120 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.setYRot(0.0F);
                    player.setXRot(10.5F);
                    Magic.of(player).select(Spell.CATACLYSM);
                    Magic.cast(player);
                }
            });
            case 126 -> shot(mc, "spells_cataclysm_opening");
            case 140 -> shot(mc, "spells_cataclysm_star");
            case 153 -> shot(mc, "spells_cataclysm_charged");
            case 158 -> shot(mc, "spells_cataclysm_burst");
            case 163 -> shot(mc, "spells_cataclysm_wave");
            case 178 -> shot(mc, "spells_cataclysm_after");
            case 180 -> server.execute(() -> {
                // the grimoire off: its spells darkened in the magic screen, gone from the menu
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE,
                            net.minecraft.world.item.ItemStack.EMPTY);
                    Magic.of(player).select(Spell.FLAME);
                    Magic.sync(player);
                }
            });
            case 182 -> {
                com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.MAGIC, 0);
                mc.setScreen(new com.marco.otherside.client.book.BookScreen());
            }
            case 206 -> shot(mc, "spells_cards");
            case 208 -> {
                com.marco.otherside.client.book.BookScreen.show(com.marco.otherside.client.book.BookScreen.MAGIC, 1);
                mc.setScreen(new com.marco.otherside.client.book.BookScreen());
            }
            case 232 -> shot(mc, "spells_card_panel");
            case 234 -> {
                mc.setScreen(null);
                server.execute(() -> inspected(server.getPlayerList().getPlayer(uuid)));
            }
            case 238 -> look(mc, 0.0F, 12.0F);
            case 252 -> shot(mc, "spells_xray_inspect");
            case 254 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                look(mc, 0.0F, 10.0F);
                MagicClient.showSelector(true);
            }
            case 264 -> shot(mc, "spells_menu_no_grimoire");
            case 266 -> MagicClient.showSelector(false);
            case 268 -> server.execute(() -> props(server.getPlayerList().getPlayer(uuid)));
            case 270 -> {
                look(mc, 180.0F, 16.0F);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 272 -> server.execute(() -> hitDummy(server.getPlayerList().getPlayer(uuid), 7.5F));
            case 276 -> server.execute(() -> hitDummy(server.getPlayerList().getPlayer(uuid), 15.0F));
            case 279 -> shot(mc, "spells_dummy_hits");
            case 284 -> server.execute(() -> transfer(server.getPlayerList().getPlayer(uuid), CHEST_A));
            case 288 -> server.execute(() -> transfer(server.getPlayerList().getPlayer(uuid), CHEST_B));
            case 293 -> shot(mc, "spells_transfer_flying");
            case 300 -> shot(mc, "spells_transfer_landing");
            case 304 -> server.execute(() -> judgment(server.getPlayerList().getPlayer(uuid)));
            case 306 -> {
                look(mc, 0.0F, 2.0F);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 350 -> shot(mc, "spells_judgment_charging");
            case 371 -> shot(mc, "spells_judgment_laser");
            case 378 -> shot(mc, "spells_judgment_impact");
            case 392 -> shot(mc, "spells_judgment_wave");
            case 418 -> look(mc, 0.0F, 30.0F);
            case 428 -> shot(mc, "spells_judgment_crater");
            case 432 -> server.execute(() -> meteor(server.getPlayerList().getPlayer(uuid)));
            case 434 -> look(mc, 180.0F, -12.0F);
            case 456 -> shot(mc, "spells_meteor_falling");
            case 468 -> look(mc, 180.0F, 14.0F);
            case 473 -> shot(mc, "spells_meteor_impact");
            case 488 -> shot(mc, "spells_meteor_small");
            case 500 -> look(mc, 180.0F, 22.0F);
            case 506 -> shot(mc, "spells_meteor_crater");
            case 510 -> server.execute(() -> build(server.getPlayerList().getPlayer(uuid)));
            case 512 -> look(mc, 180.0F, 22.0F);
            case 520 -> shot(mc, "spells_build_flying");
            case 548 -> shot(mc, "spells_build_wall");
            case 552 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 562 -> {
                OtherSide.LOGGER.info("[spell demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Turns the player's view (both sides, so the client draws it at once). */
    private static void look(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.yRotO = yaw;
        mc.player.setXRot(pitch);
        mc.player.xRotO = pitch;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[spell demo] {}", msg.getString()));
    }

    private static void setUp(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(12600L);
        level.setWeatherParameters(6000, 0, false, false);
        previousMode = player.gameMode.getGameModeForPlayer();
        startPos = player.position();
        // dry ground (an explosion in water breaks nothing), 400 blocks or more away
        int x = Mth.floor(startPos.x) + 400;
        int z = Mth.floor(startPos.z);
        for (int tries = 0; tries < 40; tries++) {
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (level.getFluidState(new net.minecraft.core.BlockPos(x, y - 1, z)).isEmpty()
                    && level.getFluidState(new net.minecraft.core.BlockPos(x, y - 1, z + 9)).isEmpty()) {
                break;
            }
            x += 48;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        // room to see the menu from in front and behind: no tree in the way
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(x - 3, y, z - 6, x + 3, y + 5, z + 6)) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        player.teleportTo(x + 0.5D, y, z + 0.5D);
        previousMagic = Magic.of(player).serializeNBT(level.registryAccess());
        Magic.of(player).deserializeNBT(level.registryAccess(), new CompoundTag());
        Magic.unlock(player);
        MagicData data = Magic.of(player);
        data.setXp(100000);
        data.setPracticeLevel(300);
        var accessories = com.marco.otherside.accessory.Accessories.of(player);
        previousGrimoire = accessories.getStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE).copy();
        previousHead = accessories.getStackInSlot(com.marco.otherside.accessory.Accessories.HEAD).copy();
        accessories.setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE, new net.minecraft.world.item.ItemStack(OtherSide.GRIMOIRE.get()));
        for (Spell spell : Spell.values()) {
            Magic.train(player, spell);
        }
        data.select(Spell.ARCANE_BOLT);
        data.setManaRaising(1000);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();
        player.setYRot(0.0F);
        player.setXRot(10.0F);
        Magic.sync(player);
    }

    /** Five zombies standing still where the pentagram will open (about 9 blocks ahead). */
    private static void zombies(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(0.0D, 0.0D, 9.0D);
        for (int i = 0; i < 5; i++) {
            float a = i * Mth.TWO_PI / 5.0F;
            double x = center.x + Mth.cos(a) * 3.0D;
            double z = center.z + Mth.sin(a) * 3.0D;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            Mob zombie = EntityType.ZOMBIE.create(level);
            if (zombie != null) {
                zombie.moveTo(x, y, z, 180.0F, 0.0F);
                zombie.setNoAi(true);
                zombie.setPersistenceRequired();
                level.addFreshEntity(zombie);
                ZOMBIES.add(zombie);
            }
        }
    }

    /** A zombie that casts, a few blocks ahead, and a level 2 X-Ray Vision on the player's head to inspect it. */
    private static void inspected(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0.0D, 0.0D, 4.0D);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        net.minecraft.world.entity.monster.Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie != null) {
            zombie.moveTo(at.x, y, at.z, 180.0F, 0.0F);
            zombie.setNoAi(true);
            zombie.setPersistenceRequired();
            zombie.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            level.addFreshEntity(zombie);
            com.marco.otherside.magic.MobSpells.makeCaster(zombie, Spell.FROST);
            ZOMBIES.add(zombie);
        }
        net.minecraft.world.item.ItemStack lens = new net.minecraft.world.item.ItemStack(OtherSide.XRAY_MONOCLE.get());
        lens.set(OtherSide.ACCESSORY_LEVEL.get(), new com.marco.otherside.accessory.AccessoryLevel(2, 0));
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, lens);
        player.setYRot(0.0F);
        player.setXRot(12.0F);
    }

    /** The two chests of the Item Transfer (the first one full) and where the dummy stands, ahead of the player. */
    private static net.minecraft.core.BlockPos CHEST_A;
    private static net.minecraft.core.BlockPos CHEST_B;
    @javax.annotation.Nullable
    private static com.marco.otherside.entity.TrainingDummyEntity dummy;

    /**
     * Behind the player (away from the Cataclysm's burning crater), in daylight: a Training Dummy 4 blocks away, facing
     * them, and two chests beyond it, the right one full. The X-Ray Vision and the zombies are put away.
     */
    private static void props(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(1000L);
        ZOMBIES.forEach(z -> z.discard());
        ZOMBIES.clear();
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, previousHead);
        Vec3 at = player.position();
        int y = Mth.floor(at.y);
        dummy = OtherSide.TRAINING_DUMMY_ENTITY.get().create(level);
        if (dummy != null) {
            dummy.moveTo(Mth.floor(at.x) + 0.5D, y, Mth.floor(at.z) - 3.5D, 0.0F, 0.0F);
            dummy.setYHeadRot(0.0F);
            dummy.setYBodyRot(0.0F);
            level.addFreshEntity(dummy);
        }
        CHEST_A = net.minecraft.core.BlockPos.containing(at.x - 2.0D, y, at.z - 6.0D);
        CHEST_B = net.minecraft.core.BlockPos.containing(at.x + 2.0D, y, at.z - 6.0D);
        for (net.minecraft.core.BlockPos pos : new net.minecraft.core.BlockPos[]{CHEST_A, CHEST_B}) {
            level.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        }
        if (level.getBlockEntity(CHEST_A) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            net.minecraft.world.item.Item[] items = {net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.GOLD_INGOT,
                    net.minecraft.world.item.Items.APPLE, net.minecraft.world.item.Items.IRON_INGOT, net.minecraft.world.item.Items.EMERALD,
                    net.minecraft.world.item.Items.BREAD, net.minecraft.world.item.Items.REDSTONE, net.minecraft.world.item.Items.OAK_LOG};
            for (int i = 0; i < items.length; i++) {
                chest.setItem(i * 3, new net.minecraft.world.item.ItemStack(items[i], 16 + i * 5));
            }
        }
        player.setYRot(180.0F);
        player.setXRot(16.0F);
    }

    /** The player hits the dummy for {@code damage}. */
    private static void hitDummy(ServerPlayer player, float damage) {
        if (player != null && dummy != null) {
            dummy.invulnerableTime = 0;
            dummy.hurt(player.damageSources().playerAttack(player), damage);
        }
    }

    /** Item Transfer cast at the chest at {@code pos} (the first marks it, the second takes the items there). */
    private static void transfer(ServerPlayer player, net.minecraft.core.BlockPos pos) {
        if (player == null || pos == null) {
            return;
        }
        MagicData data = Magic.of(player);
        data.setNoCooldown(true);
        data.select(Spell.TRANSFER);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos));
        Magic.cast(player);
        Magic.sync(player);
    }

    /**
     * At dusk again, the grimoire back on, the player flying 30 blocks up to see it all: the Celestial Judgment held 70
     * blocks ahead (the crater, 100 across, stays clear of the player).
     */
    private static void judgment(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(12600L);
        com.marco.otherside.accessory.Accessories.of(player).setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE,
                new net.minecraft.world.item.ItemStack(OtherSide.GRIMOIRE.get()));
        MagicData data = Magic.of(player);
        data.select(Spell.JUDGMENT);
        data.setManaRaising(1000);
        int x = Mth.floor(player.getX());
        int z = Mth.floor(player.getZ()) + 70;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.getX(), player.getY() + 30.0D, player.getZ());
        com.marco.otherside.magic.Judgment.startAt(player, 3, com.marco.otherside.magic.Judgment.RADIUS, new Vec3(x + 0.5D, y, z + 0.5D));
        Magic.sync(player);
    }

    /** What the player held before the Building spell's bricks. */
    private static net.minecraft.world.item.ItemStack previousHand = net.minecraft.world.item.ItemStack.EMPTY;

    /**
     * Back on the ground, turned away from the Judgment's crater: a Meteor (level 3, so four smaller ones fall around it)
     * called down 35 blocks ahead.
     */
    private static void meteor(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        clearProps(level);
        int x = Mth.floor(player.getX());
        int z = Mth.floor(player.getZ());
        // hovering over the trees, to see it all
        player.teleportTo(x + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 10.0D, z + 0.5D);
        player.setYRot(180.0F);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.METEOR, 3);
        data.select(Spell.METEOR);
        data.setManaRaising(3000);
        int tx = x + 4;
        int tz = z - 35;
        com.marco.otherside.magic.Meteor.castAt(player, 3, new Vec3(tx + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz), tz + 0.5D));
        Magic.sync(player);
    }

    /** Building (level 2): back on the ground, a wall of stone bricks 7 blocks ahead, the bricks flying out of the player. */
    private static void build(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        int fx = Mth.floor(player.getX());
        int fz = Mth.floor(player.getZ());
        player.teleportTo(fx + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz), fz + 0.5D);
        MagicData data = Magic.of(player);
        data.setLevel(Spell.BUILD, 2);
        data.select(Spell.BUILD);
        data.setNoCooldown(true);
        previousHand = player.getMainHandItem().copy();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_BRICKS, 64));
        com.marco.otherside.magic.Building.setShape(player, com.marco.otherside.magic.Building.Shape.WALL);
        int x = Mth.floor(player.getX());
        int z = Mth.floor(player.getZ()) - 7;
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new Vec3(x + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 0.01D, z + 0.5D));
        Magic.cast(player);
        Magic.sync(player);
    }

    /** Takes the Training Dummy and the two chests away. */
    private static void clearProps(ServerLevel level) {
        if (dummy != null) {
            dummy.discard();
            dummy = null;
        }
        if (CHEST_A != null) {
            for (net.minecraft.core.BlockPos pos : new net.minecraft.core.BlockPos[]{CHEST_A, CHEST_B}) {
                if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                    chest.clearContent();
                }
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
            CHEST_A = null;
            CHEST_B = null;
        }
    }

    private static void restore(ServerPlayer player) {
        ZOMBIES.forEach(z -> z.discard());
        ZOMBIES.clear();
        if (player == null) {
            return;
        }
        clearProps(player.serverLevel());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, previousHand);
        var accessories = com.marco.otherside.accessory.Accessories.of(player);
        accessories.setStackInSlot(com.marco.otherside.accessory.Accessories.GRIMOIRE, previousGrimoire);
        accessories.setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, previousHead);
        ServerLevel level = player.serverLevel();
        if (previousMagic != null) {
            Magic.of(player).deserializeNBT(level.registryAccess(), previousMagic);
            Magic.sync(player);
        }
        player.setGameMode(previousMode);
        if (startPos != null) {
            player.teleportTo(startPos.x, startPos.y, startPos.z);
        }
        player.getAbilities().invulnerable = false;
        player.getAbilities().mayfly = player.getAbilities().instabuild || player.isSpectator();
        player.getAbilities().flying &= player.getAbilities().mayfly;
        player.onUpdateAbilities();
        level.setDayTime(6000L);
    }
}
