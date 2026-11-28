package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.combat.CombatAnimator;
import com.marco.otherside.client.combat.CombatPage;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatSkill;
import com.marco.otherside.combat.Move;
import com.marco.otherside.combat.Style;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=combat}): the combat mode's poses on a row of husks
 * holding each weapon, on guard, held still wound up, half-way through (the blades' trails) and struck through (from the
 * front and the side); the player on guard and striking (third person), the first person's own arms (each weapon on
 * guard, a cut frame by frame, a smash, a thrust), a real fight with an armed husk (the marks, sparks and hit-stop), the
 * F6 screen opening and its Combat tab (the cards coming in, the figure striking the combos)
 * ({@code run/screenshots/combat_*.png}). Then quits.
 */
public final class CombatDemo {

    private static int ticks;
    private static final List<Integer> ROW = new ArrayList<>();
    private static Zombie foe;

    /** Each husk of the row: what it holds and the blow it is held in. */
    private static final Object[][] POSES = {
            {OtherSide.LONGSWORD, Move.LONGSWORD_1},
            {OtherSide.GREATSWORD, Move.GREATSWORD_3},
            {OtherSide.SPEAR, Move.SPEAR_1},
            {OtherSide.DAGGERS, Move.DAGGERS_1},
            {Items.IRON_SWORD, Move.SWORD_1},
            {null, Move.JAB},
            {Items.IRON_AXE, Move.AXE_2},
            {OtherSide.LONGSWORD, Move.WHIRLWIND},
    };

    private CombatDemo() {
    }

    public static boolean enabled() {
        return "combat".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        MinecraftServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (BossCutscene.isActive()) {
            return;
        }
        // waits for the server (far chunks to make, entities to arrive) where a step needs it
        if (ticks == 105 && mc.player.getY() < 190.0D
                || ticks == 139 && (ROW.size() < POSES.length || ROW.stream().anyMatch(id -> mc.level.getEntity(id) == null))
                || ticks == 309 && ROW.stream().anyMatch(id -> mc.level.getEntity(id) != null)
                || ticks == 474 && (foe == null || mc.level.getEntity(foe.getId()) == null)) {
            return;
        }
        ticks++;
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
            }
            case 30 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000L);
                // a stone platform high in the sky, away from everything
                net.minecraft.core.BlockPos centre = net.minecraft.core.BlockPos.containing(player.getX() + 3000.0D, 200.0D, player.getZ());
                level.getChunk(centre);
                for (int dx = -14; dx <= 14; dx++) {
                    for (int dz = -14; dz <= 14; dz++) {
                        level.setBlockAndUpdate(centre.offset(dx, 0, dz), ((dx + dz) & 1) == 0 ? net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE.defaultBlockState());
                    }
                }
                player.teleportTo(level, centre.getX() + 0.5D, centre.getY() + 1.0D, centre.getZ() - 4.5D, 0.0F, 10.0F);
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 4, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 4, false, false));
            });
            case 110 -> server.execute(() -> {
                // the row, once the client is up there
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                ROW.clear();
                float yaw = 0.0F;
                Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
                for (int i = 0; i < POSES.length; i++) {
                    Vec3 at = player.position().add(forward.scale(6.5D)).add(right.scale((i - (POSES.length - 1) / 2.0D) * 1.6D));
                    int y = Mth.floor(player.getY());
                    Zombie z = EntityType.HUSK.create(level);
                    z.setNoAi(true);
                    z.setSilent(true);
                    z.setInvulnerable(true);
                    z.setPersistenceRequired();
                    Object weapon = POSES[i][0];
                    z.setItemSlot(EquipmentSlot.MAINHAND, weapon == null ? ItemStack.EMPTY : new ItemStack((ItemLike) weapon));
                    z.moveTo(at.x, y, at.z, yaw + 180.0F, 0.0F);
                    z.setYHeadRot(yaw + 180.0F);
                    z.setYBodyRot(yaw + 180.0F);
                    level.addFreshEntity(z);
                    ROW.add(z.getId());
                }
            });
            case 140 -> {
                for (int id : ROW) {
                    Entity e = mc.level.getEntity(id);
                    if (e != null) {
                        CombatAnimator.stance(e, true);
                    }
                }
            }
            case 160 -> shot(mc, "combat_stance_front");
            case 165 -> pinAll(mc, 0);
            case 185 -> shot(mc, "combat_windup_front");
            case 190 -> pinAll(mc, 2);
            case 210 -> shot(mc, "combat_strike_front");
            case 215 -> server.execute(() -> turnRow(server, uuid, 90.0F));
            case 230 -> pinAll(mc, 0);
            case 250 -> shot(mc, "combat_windup_side");
            case 255 -> pinAll(mc, 2);
            case 275 -> shot(mc, "combat_strike_side");
            case 280 -> pinAll(mc, 1);
            case 300 -> shot(mc, "combat_trail_side");
            case 305 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                for (int id : ROW) {
                    Entity e = player.serverLevel().getEntity(id);
                    if (e != null) {
                        e.discard();
                    }
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.LONGSWORD.get()));
                Combat.setMode(player, true);
            });
            case 310 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 330 -> shot(mc, "combat_player_stance");
            case 335 -> server.execute(() -> Combat.attack(server.getPlayerList().getPlayer(uuid)));
            case 339 -> shot(mc, "combat_player_windup");
            case 342 -> shot(mc, "combat_player_strike");
            case 355 -> server.execute(() -> Combat.dodge(server.getPlayerList().getPlayer(uuid), server.getPlayerList().getPlayer(uuid).getYRot() + 90.0F));
            case 359 -> shot(mc, "combat_player_roll");
            case 370 -> hold(server, uuid, OtherSide.GREATSWORD.get());
            case 385 -> shot(mc, "combat_player_stance_greatsword");
            case 390 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                hold(server, uuid, OtherSide.LONGSWORD.get());
            }
            case 405 -> shot(mc, "combat_fp_stance");
            case 410 -> CombatAnimator.pin(mc.player, Move.LONGSWORD_1, 2.0F, 0.0F);
            case 413 -> shot(mc, "combat_fp_windup");
            case 414 -> CombatAnimator.pin(mc.player, Move.LONGSWORD_1, 4.3F, 0.0F);
            case 417 -> shot(mc, "combat_fp_mid");
            case 418 -> CombatAnimator.pin(mc.player, Move.LONGSWORD_1, 6.0F, 0.0F);
            case 421 -> shot(mc, "combat_fp_strike");
            case 422 -> CombatAnimator.pin(mc.player, Move.LONGSWORD_1, 8.5F, 0.0F);
            case 425 -> shot(mc, "combat_fp_follow");
            case 426 -> {
                CombatAnimator.unpin(mc.player);
                hold(server, uuid, OtherSide.GREATSWORD.get());
            }
            case 436 -> shot(mc, "combat_fp_greatsword");
            case 437 -> CombatAnimator.pin(mc.player, Move.GREATSWORD_3, 10.0F, 0.0F);
            case 440 -> shot(mc, "combat_fp_smash");
            case 441 -> {
                CombatAnimator.unpin(mc.player);
                hold(server, uuid, OtherSide.SPEAR.get());
            }
            case 450 -> shot(mc, "combat_fp_spear");
            case 451 -> CombatAnimator.pin(mc.player, Move.SPEAR_1, 5.5F, 0.0F);
            case 454 -> shot(mc, "combat_fp_thrust");
            case 455 -> {
                CombatAnimator.unpin(mc.player);
                hold(server, uuid, OtherSide.DAGGERS.get());
            }
            case 465 -> shot(mc, "combat_fp_daggers");
            case 470 -> server.execute(() -> {
                // a real fight: an armed husk against the player
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.LONGSWORD.get()));
                ServerLevel level = player.serverLevel();
                Vec3 at = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(2.6D));
                int y = Mth.floor(player.getY());
                foe = EntityType.HUSK.create(level);
                foe.setPersistenceRequired();
                foe.moveTo(at.x, y, at.z, player.getYRot() + 180.0F, 0.0F);
                level.addFreshEntity(foe);
                Combat.arm(foe, new ItemStack(OtherSide.GREATSWORD.get()));
                foe.setTarget(player);
            });
            case 471 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 480, 492, 504 -> server.execute(() -> Combat.attack(server.getPlayerList().getPlayer(uuid)));
            case 486 -> shot(mc, "combat_fight_1");
            case 488 -> shot(mc, "combat_fight_2");
            case 498 -> shot(mc, "combat_fight_3");
            case 500 -> shot(mc, "combat_fight_4");
            case 511 -> shot(mc, "combat_fight_5");
            case 514 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 518 -> server.execute(() -> Combat.attack(server.getPlayerList().getPlayer(uuid)));
            case 523 -> shot(mc, "combat_fp_fight_1");
            case 525 -> shot(mc, "combat_fp_fight_2");
            case 535 -> server.execute(() -> {
                if (foe != null) {
                    foe.discard();
                }
                var data = Combat.data(server.getPlayerList().getPlayer(uuid));
                data.addPoints(30);
                data.learn(CombatSkill.PARRY);
                data.learn(CombatSkill.DASH_STRIKE);
            });
            case 540 -> {
                MagicScreen.show(3, 0);
                mc.setScreen(new MagicScreen());
            }
            case 542 -> shot(mc, "combat_open_1");
            case 545 -> shot(mc, "combat_open_2");
            case 548 -> shot(mc, "combat_open_3");
            case 565 -> shot(mc, "combat_tab_skills");
            case 570 -> {
                CombatPage.pick(Style.LONGSWORD);
                MagicScreen.show(3, 1);
                mc.setScreen(new MagicScreen());
            }
            case 592 -> shot(mc, "combat_tab_weapons_1");
            case 598 -> shot(mc, "combat_tab_weapons_2");
            case 606 -> shot(mc, "combat_tab_weapons_3");
            case 612 -> CombatPage.pick(Style.GREATSWORD);
            case 628 -> shot(mc, "combat_tab_weapons_4");
            case 645 -> shot(mc, "combat_tab_weapons_5");
            case 655 -> mc.setScreen(null);
            // 1.66.0: the four 3D models up close, in item frames on a wall (2 by 2)
            case 657 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                net.minecraft.core.BlockPos at = player.blockPosition();
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = 0; dy <= 3; dy++) {
                        level.setBlockAndUpdate(at.offset(dx, dy, 4), net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    }
                }
                Item[] weapons = {OtherSide.LONGSWORD.get(), OtherSide.GREATSWORD.get(), OtherSide.SPEAR.get(), OtherSide.DAGGERS.get()};
                for (int i = 0; i < weapons.length; i++) {
                    var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, at.offset(i % 2 == 0 ? 1 : -1, 2 - i / 2, 3),
                            net.minecraft.core.Direction.NORTH);
                    frame.setItem(new ItemStack(weapons[i]), false);
                    level.addFreshEntity(frame);
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.teleportTo(level, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 12.0F);
            });
            case 672 -> shot(mc, "combat_models_frames");
            case 690 -> {
                OtherSide.LOGGER.info("[combat demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void hold(MinecraftServer server, UUID uuid, Item item) {
        server.execute(() -> server.getPlayerList().getPlayer(uuid).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
    }

    /** Holds every husk of the row in its blow: wound up (0), half-way through the strike (1) or just struck through (2). */
    private static void pinAll(Minecraft mc, int stage) {
        for (int i = 0; i < ROW.size(); i++) {
            Entity e = mc.level.getEntity(ROW.get(i));
            if (e == null) {
                continue;
            }
            Move move = (Move) POSES[i][1];
            float hit = move.firstHit();
            float t = stage == 0 ? Math.max(0.9F, hit - 2.1F) : stage == 1 ? hit - 0.6F : hit + 1.0F;
            if (move == Move.WHIRLWIND) {
                t = stage == 0 ? 4.0F : stage == 1 ? 7.0F : 9.0F;
            }
            CombatAnimator.pin(e, move, t, e.getYRot());
        }
    }

    private static void turnRow(MinecraftServer server, UUID uuid, float by) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        for (int id : ROW) {
            Entity e = player.serverLevel().getEntity(id);
            if (e instanceof Zombie z) {
                float yaw = z.getYRot() + by;
                z.setYRot(yaw);
                z.setYHeadRot(yaw);
                z.setYBodyRot(yaw);
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[combat demo] {}", msg.getString()));
    }
}
