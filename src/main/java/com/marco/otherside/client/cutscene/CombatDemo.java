package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.combat.CombatAnimator;
import com.marco.otherside.client.magic.MagicScreen;
import com.marco.otherside.combat.Combat;
import com.marco.otherside.combat.CombatSkill;
import com.marco.otherside.combat.Move;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=combat}): the combat mode's poses on a row of zombies
 * holding each weapon, held still wound up and then struck through (from the front and the side), on guard; the player
 * on guard and striking (third person, then first person with the HUD), a real fight with an armed zombie, and the F6
 * screen's Combat tab ({@code run/screenshots/combat_*.png}). Then quits.
 */
public final class CombatDemo {

    private static int ticks;
    private static final List<Integer> ROW = new ArrayList<>();
    private static Zombie foe;

    /** Each zombie of the row: what it holds and the blow it is held in. */
    private static final Object[][] POSES = {
            {OtherSide.LONGSWORD, Move.LONGSWORD_1},
            {OtherSide.GREATSWORD, Move.GREATSWORD_3},
            {OtherSide.SPEAR, Move.SPEAR_1},
            {OtherSide.DAGGERS, Move.DAGGERS_1},
            {null, Move.SWORD_3},
            {null, Move.JAB},
            {OtherSide.LONGSWORD, Move.WHIRLWIND},
            {null, Move.ROLL},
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
                    var weapon = POSES[i][0];
                    z.setItemSlot(EquipmentSlot.MAINHAND, weapon == null ? (POSES[i][1] == Move.SWORD_3 ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY)
                            : new ItemStack(((net.neoforged.neoforge.registries.DeferredItem<?>) weapon).get()));
                    z.moveTo(at.x, y, at.z, yaw + 180.0F, 0.0F);
                    z.setYHeadRot(yaw + 180.0F);
                    z.setYBodyRot(yaw + 180.0F);
                    level.addFreshEntity(z);
                    ROW.add(z.getId());
                }
            });
            case 150 -> pinAll(mc, false);
            case 180 -> shot(mc, "combat_windup_front");
            case 185 -> pinAll(mc, true);
            case 205 -> shot(mc, "combat_strike_front");
            case 210 -> server.execute(() -> turnRow(server, uuid, 90.0F));
            case 225 -> pinAll(mc, false);
            case 245 -> shot(mc, "combat_windup_side");
            case 250 -> pinAll(mc, true);
            case 270 -> shot(mc, "combat_strike_side");
            case 275 -> {
                for (int id : ROW) {
                    Entity e = mc.level.getEntity(id);
                    if (e != null) {
                        CombatAnimator.pin(e, Move.JAB, 99.0F, 0.0F);
                        CombatAnimator.stance(e, true);
                    }
                }
            }
            case 295 -> shot(mc, "combat_stance_side");
            case 300 -> server.execute(() -> {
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
            case 305 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 325 -> shot(mc, "combat_player_stance");
            case 330 -> server.execute(() -> Combat.attack(server.getPlayerList().getPlayer(uuid)));
            case 334 -> shot(mc, "combat_player_windup");
            case 337 -> shot(mc, "combat_player_strike");
            case 350 -> server.execute(() -> Combat.dodge(server.getPlayerList().getPlayer(uuid), server.getPlayerList().getPlayer(uuid).getYRot() + 90.0F));
            case 354 -> shot(mc, "combat_player_roll");
            case 370 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                server.execute(() -> Combat.attack(server.getPlayerList().getPlayer(uuid)));
            }
            case 373 -> shot(mc, "combat_first_person_windup");
            case 376 -> shot(mc, "combat_first_person_strike");
            case 390 -> server.execute(() -> {
                // a real fight: an armed zombie against the player
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = player.serverLevel();
                Vec3 at = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(4.0D));
                int y = Mth.floor(player.getY());
                foe = EntityType.HUSK.create(level);
                foe.setPersistenceRequired();
                foe.moveTo(at.x, y, at.z, player.getYRot() + 180.0F, 0.0F);
                level.addFreshEntity(foe);
                Combat.arm(foe, new ItemStack(OtherSide.GREATSWORD.get()));
                foe.setTarget(player);
            });
            case 391 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 420 -> shot(mc, "combat_fight_1");
            case 432 -> shot(mc, "combat_fight_2");
            case 444 -> shot(mc, "combat_fight_3");
            case 456 -> shot(mc, "combat_fight_4");
            case 470 -> server.execute(() -> {
                if (foe != null) {
                    foe.discard();
                }
                var data = Combat.data(server.getPlayerList().getPlayer(uuid));
                data.addPoints(30);
                data.learn(CombatSkill.PARRY);
                data.learn(CombatSkill.DASH_STRIKE);
            });
            case 480 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                MagicScreen.show(3, 0);
                mc.setScreen(new MagicScreen());
            }
            case 510 -> shot(mc, "combat_tab_skills");
            case 515 -> {
                MagicScreen.show(3, 1);
                mc.setScreen(new MagicScreen());
            }
            case 545 -> shot(mc, "combat_tab_weapons");
            case 550 -> mc.setScreen(null);
            case 570 -> {
                OtherSide.LOGGER.info("[combat demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Holds every zombie of the row in its blow: wound up, or just struck through. */
    private static void pinAll(Minecraft mc, boolean struck) {
        for (int i = 0; i < ROW.size(); i++) {
            Entity e = mc.level.getEntity(ROW.get(i));
            if (e == null) {
                continue;
            }
            Move move = (Move) POSES[i][1];
            float t = move.dodge() ? (struck ? 7.0F : 3.0F) : struck ? move.firstHit() + 1.0F : Math.max(0.9F, move.firstHit() - 2.1F);
            if (move == Move.WHIRLWIND) {
                t = struck ? 9.0F : 4.0F;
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
