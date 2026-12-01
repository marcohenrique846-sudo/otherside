package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.client.accessory.BatWingsClient;
import com.marco.otherside.client.accessory.SeraphFlight;
import com.marco.otherside.client.accessory.SeraphWingClient;
import com.marco.otherside.world.FountainPlaza;
import com.marco.otherside.world.StarAtlas;
import com.marco.otherside.worldgen.plaza.PlazaLake;
import com.marco.otherside.worldgen.plaza.PlazaPlan;
import com.marco.otherside.worldgen.plaza.PlazaWizard;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=arcana}), 1.77.0: on the Fountain Island the stalls,
 * the way to the lake, the pier, the old well, the keyhole opening, the stair and the mage's room, the attire worn, the
 * drop key on the Star Atlas; then the Seraph Wing's flight ({@code run/screenshots/arcana_*.png}, numbers in the log).
 * It gives back what the player wore and held, then quits.
 */
public final class ArcanaDemo {

    private static int ticks;
    private static final Map<Integer, Runnable> PLAN = new HashMap<>();
    private static int end = Integer.MAX_VALUE;
    private static final List<ItemStack> KEPT = new ArrayList<>();
    private static ItemStack keptBack = ItemStack.EMPTY;
    private static int pitching;

    private ArcanaDemo() {
    }

    public static boolean enabled() {
        return System.getProperty("otherside.cutsceneDemo", "").startsWith("arcana");
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        if (PLAN.isEmpty()) {
            if ("arcanawing".equals(System.getProperty("otherside.cutsceneDemo"))) {
                closeUps(mc, mc.getSingleplayerServer(), mc.player.getUUID());
            } else {
                plan(mc, mc.getSingleplayerServer(), mc.player.getUUID());
            }
        }
        ticks++;
        Runnable now = PLAN.get(ticks);
        if (now != null) {
            now.run();
        }
        if (pitching > 0) {
            pitching--;
            mc.player.turn(0.0D, -8.0D / 0.15D); // pulling back: 8 degrees a tick
        }
        if (ticks >= end) {
            OtherSide.LOGGER.info("[arcana demo] done");
            mc.stop();
        }
    }

    private static void plan(Minecraft mc, MinecraftServer server, UUID uuid) {
        int g = PlazaPlan.G;
        BlockPos lock = new BlockPos(PlazaLake.PAVILION_X, g, PlazaLake.PAVILION_Z);
        double lx = lock.getX() + 0.5D;
        double lz = lock.getZ() + 0.5D;
        int floor = g + PlazaWizard.ROOM_FLOOR + 1;
        at(20, () -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE));
        at(30, () -> on(server, uuid, player -> {
            player.setGameMode(GameType.CREATIVE);
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                KEPT.add(player.getInventory().getItem(i).copy());
            }
            player.getInventory().clearContent();
            keptBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
            Accessories.of(player).setStackInSlot(Accessories.BACK, ItemStack.EMPTY);
            server.overworld().setDayTime(6000L);
            if (player.level() != server.overworld()) {
                StarAtlas.travel(player, StarAtlas.Place.OVERWORLD);
            }
        }));
        at(120, () -> on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.FOUNTAIN_PLAZA)));
        at(280, () -> {
            mc.options.hideGui = true;
            on(server, uuid, player -> {
                ServerLevel level = server.getLevel(FountainPlaza.LEVEL);
                level.setDayTime(5000L);
                FountainPlaza.populate(level);
                player.setGameMode(GameType.SPECTATOR);
            });
        });
        // the stalls, the way to the lake, the pier
        PlazaPlan.Stall stall = PlazaPlan.STALLS[0];
        Vec3 keeper = Vec3.atBottomCenterOf(stall.keeper());
        int t = 320;
        t = look(server, uuid, mc, t, keeper.add(-stall.dx() * 3.4D, 2.4D, 2.6D), keeper.add(0.0D, 1.3D, 0.0D), "arcana_stall", 90);
        t = look(server, uuid, mc, t, new Vec3(12.0D, g + 12, -8.0D), new Vec3(33.0D, g, -34.0D), "arcana_way", 60);
        t = look(server, uuid, mc, t, new Vec3(54.0D, g + 7, 6.0D), new Vec3(45.0D, g, -14.0D), "arcana_pier", 60);
        // the old well
        double wx = PlazaWizard.WELL_X + 0.5D;
        double wz = PlazaWizard.WELL_Z + 0.5D;
        t = look(server, uuid, mc, t, new Vec3(wx + 8.0D, g + 6, wz - 8.0D), new Vec3(wx, g + 2.5D, wz), "arcana_well", 100);
        t = look(server, uuid, mc, t, new Vec3(wx, g - 4.2D, wz - 0.4D), new Vec3(wx, g - 6.8D, wz + 2.0D), "arcana_well_inside", 40);
        int chests = t;
        at(chests, () -> on(server, uuid, player -> open(player.serverLevel(),
                new BlockPos(PlazaWizard.WELL_X, g - 7, PlazaWizard.WELL_Z + 2), "well")));
        // the keyhole
        t = look(server, uuid, mc, chests + 10, new Vec3(lx + 6.5D, g + 4.5D, lz + 7.0D), new Vec3(lx, g + 2.0D, lz), "arcana_pavilion", 100);
        t = look(server, uuid, mc, t, new Vec3(lx + 0.2D, g + 4.4D, lz + 3.2D), new Vec3(lx, g + 1.0D, lz - 0.4D), "arcana_lock", 40);
        int open = t;
        at(open, () -> on(server, uuid, player -> {
            ServerLevel level = player.serverLevel();
            ItemStack key = new ItemStack(OtherSide.ARCHMAGE_KEY.get());
            var hit = new BlockHitResult(Vec3.atCenterOf(lock), net.minecraft.core.Direction.UP, lock, false);
            level.getBlockState(lock).useItemOn(key, level, player, InteractionHand.MAIN_HAND, hit);
        }));
        at(open + 10, () -> shot(mc, "arcana_turning"));
        at(open + 34, () -> shot(mc, "arcana_opening"));
        at(open + 80, () -> shot(mc, "arcana_open"));
        // down the stair, and the room
        t = look(server, uuid, mc, open + 90, new Vec3(lx + 0.3D, g + 3.2D, lz + 0.9D), new Vec3(lx - 0.5D, g - 6.0D, lz - 0.3D), "arcana_down", 40);
        t = look(server, uuid, mc, t, new Vec3(lx + 4.6D, floor + 1.6D, lz + 2.4D), new Vec3(lx, floor + 3.0D, lz), "arcana_stair", 50);
        t = look(server, uuid, mc, t, new Vec3(lx - 4.8D, floor + 3.2D, lz + 1.0D), new Vec3(lx + 4.0D, floor + 0.6D, lz - 2.0D), "arcana_room_east", 40);
        t = look(server, uuid, mc, t, new Vec3(lx + 2.6D, floor + 2.6D, lz - 1.8D), new Vec3(lx - 1.0D, floor + 0.4D, lz - 5.4D), "arcana_room_chest", 40);
        int dress = t;
        at(dress, () -> on(server, uuid, player -> {
            open(player.serverLevel(), lock.offset(0, PlazaWizard.ROOM_FLOOR + 1, -5), "room");
            player.setGameMode(GameType.SURVIVAL);
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                    net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                    net.minecraft.world.entity.EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) {
                player.setItemSlot(slots[i], new ItemStack(com.marco.otherside.armor.MageAttire.ALL.get(i).get()));
            }
            player.getInventory().setItem(1, new ItemStack(OtherSide.ARCHMAGE_KEY.get()));
            for (int i = 0; i < 4; i++) {
                player.getInventory().setItem(2 + i, new ItemStack(com.marco.otherside.armor.MageAttire.ALL.get(i).get()));
            }
            player.teleportTo(player.serverLevel(), 4.5D, g + 1, 30.5D, 0.0F, 6.0F);
        }));
        at(dress + 30, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        at(dress + 70, () -> shot(mc, "arcana_attire_front"));
        at(dress + 74, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        at(dress + 90, () -> shot(mc, "arcana_attire_back"));
        at(dress + 92, () -> on(server, uuid, player -> player.teleportTo(player.serverLevel(), 4.5D, g + 1, 30.5D, 130.0F, 6.0F)));
        at(dress + 94, () -> mc.options.keyUp.setDown(true));
        at(dress + 104, () -> shot(mc, "arcana_attire_walking"));
        at(dress + 106, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        at(dress + 112, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        at(dress + 130, () -> shot(mc, "arcana_inventory"));
        at(dress + 134, () -> mc.setScreen(null));
        // the drop key on the atlas, exactly as the player presses it
        int atlas = dress + 140;
        at(atlas, () -> on(server, uuid, player -> {
            player.getInventory().setItem(0, new ItemStack(OtherSide.STAR_ATLAS.get()));
            player.inventoryMenu.broadcastChanges();
        }));
        at(atlas + 2, () -> mc.player.getInventory().selected = 0);
        at(atlas + 20, () -> {
            boolean said = mc.player.drop(false);
            OtherSide.LOGGER.info("[arcana demo] drop pressed (client removed: {}), in hand now: {}", said, mc.player.getMainHandItem());
        });
        at(atlas + 40, () -> {
            OtherSide.LOGGER.info("[arcana demo] 1 s after the drop, in hand: {}", mc.player.getMainHandItem());
            shot(mc, "arcana_atlas_kept");
        });
        // the flight, high over the Overworld
        int f = atlas + 50;
        at(f, () -> on(server, uuid, player -> StarAtlas.travel(player, StarAtlas.Place.OVERWORLD)));
        at(f + 90, () -> on(server, uuid, player -> {
            server.overworld().setDayTime(6000L);
            server.overworld().setWeatherParameters(24000, 0, false, false);
            player.getInventory().clearContent();
            Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.SERAPH_WING_ITEM.get()));
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2400, 4, false, false));
            player.teleportTo(player.serverLevel(), player.getX(), 260.0D, player.getZ(), 0.0F, 0.0F);
        }));
        int s = f + 100;
        at(s, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            BatWingsClient.toggleGlide(mc.player);
        });
        at(s + 30, () -> report(mc, "level"));
        at(s + 31, () -> shot(mc, "arcana_fly_level"));
        // the mouse sideways: a roll
        at(s + 32, () -> {
            mc.player.turn(45.0D / 0.15D, 0.0D);
            report(mc, "rolled 45 by the mouse");
        });
        at(s + 40, () -> shot(mc, "arcana_fly_banked"));
        at(s + 62, () -> report(mc, "banked a while (turned on its own)"));
        at(s + 63, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        at(s + 68, () -> shot(mc, "arcana_fly_banked_eyes"));
        at(s + 70, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.turn(-45.0D / 0.15D, 0.0D);
            mc.options.keyRight.setDown(true);
        });
        at(s + 90, () -> {
            mc.options.keyRight.setDown(false);
            report(mc, "D held 1 s");
            mc.options.keyUp.setDown(true);
        });
        at(s + 120, () -> {
            mc.options.keyUp.setDown(false);
            report(mc, "W held 1.5 s");
        });
        at(s + 150, () -> mc.options.keyDown.setDown(true));
        at(s + 180, () -> {
            mc.options.keyDown.setDown(false);
            report(mc, "S held 1.5 s");
            SeraphWingClient.resetCooldowns();
        });
        at(s + 186, () -> mc.options.keyUp.setDown(true));
        at(s + 188, () -> mc.options.keyUp.setDown(false));
        at(s + 190, () -> mc.options.keyUp.setDown(true));
        at(s + 192, () -> {
            mc.options.keyUp.setDown(false);
            report(mc, "W tapped twice (dash cooldown " + SeraphWingClient.cooldowns()[0] + ")");
        });
        at(s + 196, () -> shot(mc, "arcana_fly_dash"));
        at(s + 230, () -> pitching = 45); // a whole loop
        at(s + 241, () -> {
            report(mc, "loop, a quarter");
            shot(mc, "arcana_fly_loop_up");
        });
        at(s + 252, () -> {
            report(mc, "loop, half");
            shot(mc, "arcana_fly_loop_top");
        });
        at(s + 285, () -> report(mc, "after the loop"));
        at(s + 290, () -> on(server, uuid, player -> {
            player.teleportTo(player.serverLevel(), player.getX(), 100.0D, player.getZ(), 0.0F, 0.0F);
            player.setGameMode(GameType.CREATIVE);
            Accessories.of(player).setStackInSlot(Accessories.BACK, keptBack);
            player.getInventory().clearContent();
            for (int i = 0; i < KEPT.size(); i++) {
                player.getInventory().setItem(i, KEPT.get(i));
            }
        }));
        at(s + 300, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        end = s + 320;
    }

    /** {@code -PcutsceneDemo=arcanawing}: the attire up close on a stand, and still frames of the flight's attitudes. */
    private static void closeUps(Minecraft mc, MinecraftServer server, UUID uuid) {
        double y = 200.0D;
        net.minecraft.world.entity.decoration.ArmorStand[] stand = new net.minecraft.world.entity.decoration.ArmorStand[1];
        ItemStack[] kept = new ItemStack[1];
        at(20, () -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE));
        at(30, () -> on(server, uuid, player -> {
            player.setGameMode(GameType.SPECTATOR);
            kept[0] = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
            if (player.level() != server.overworld()) {
                StarAtlas.travel(player, StarAtlas.Place.OVERWORLD);
            }
        }));
        at(100, () -> on(server, uuid, player -> {
            ServerLevel level = server.overworld();
            level.setDayTime(5000L);
            level.setWeatherParameters(24000, 0, false, false);
            double x = player.getBlockX() + 0.5D;
            double z = player.getBlockZ() + 0.5D;
            var s = new net.minecraft.world.entity.decoration.ArmorStand(level, x, y, z);
            s.setNoGravity(true);
            s.setShowArms(true);
            s.setNoBasePlate(true);
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                    net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                    net.minecraft.world.entity.EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) {
                s.setItemSlot(slots[i], new ItemStack(com.marco.otherside.armor.MageAttire.ALL.get(i).get()));
            }
            level.addFreshEntity(s);
            stand[0] = s;
            player.teleportTo(level, x, y + 0.3D, z + 2.6D, 180.0F, 5.0F);
        }));
        at(104, () -> mc.options.hideGui = true);
        Vec3[] around = {new Vec3(0.0D, 1.4D, 2.7D), new Vec3(2.0D, 1.7D, 1.8D), new Vec3(2.7D, 1.3D, 0.0D), new Vec3(-1.2D, 2.1D, -2.4D)};
        String[] names = {"arcana_set_front", "arcana_set_quarter", "arcana_set_side", "arcana_set_back"};
        for (int i = 0; i < around.length; i++) {
            int k = i;
            at(120 + i * 30, () -> on(server, uuid, player -> {
                Vec3 to = stand[0].position().add(0.0D, 1.15D, 0.0D);
                Vec3 eye = stand[0].position().add(around[k]);
                Vec3 look = to.subtract(eye);
                player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z,
                        (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F,
                        (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG));
            }));
            at(144 + i * 30, () -> shot(mc, names[k]));
        }
        int f = 250;
        at(f, () -> on(server, uuid, player -> {
            stand[0].discard();
            Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.SERAPH_WING_ITEM.get()));
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2400, 4, false, false));
            player.teleportTo(player.serverLevel(), player.getX(), 290.0D, player.getZ(), 0.0F, 0.0F);
        }));
        at(f + 20, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            BatWingsClient.toggleGlide(mc.player);
        });
        at(f + 45, () -> shot(mc, "arcana_hold_level"));
        at(f + 46, () -> SeraphFlight.steer(0.0F, -45.0F));
        at(f + 60, () -> {
            report(mc, "nose up 45");
            shot(mc, "arcana_hold_up45");
        });
        at(f + 61, () -> SeraphFlight.steer(0.0F, 45.0F));
        at(f + 62, () -> SeraphFlight.steer(90.0F, 0.0F));
        at(f + 70, () -> {
            report(mc, "rolled 90");
            shot(mc, "arcana_hold_roll90");
        });
        at(f + 71, () -> SeraphFlight.steer(90.0F, 0.0F));
        at(f + 82, () -> {
            report(mc, "upside down");
            shot(mc, "arcana_hold_inverted");
        });
        at(f + 83, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        at(f + 90, () -> shot(mc, "arcana_hold_inverted_front"));
        at(f + 91, () -> {
            SeraphFlight.steer(-135.0F, 0.0F);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        at(f + 100, () -> shot(mc, "arcana_hold_roll45"));
        at(f + 101, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        at(f + 108, () -> shot(mc, "arcana_hold_roll45_front"));
        at(f + 110, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.options.keyUp.setDown(true);
        });
        at(f + 130, () -> {
            mc.options.keyUp.setDown(false);
            shot(mc, "arcana_hold_eyes_hud");
        });
        // straight up, straight down and a dash: the body must stay in sight
        at(f + 132, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
            SeraphFlight.steer(0.0F, -90.0F - mc.player.getXRot());
        });
        at(f + 142, () -> {
            report(mc, "straight up");
            shot(mc, "arcana_hold_straight_up");
        });
        at(f + 143, () -> SeraphFlight.steer(0.0F, 170.0F));
        at(f + 150, () -> {
            report(mc, "diving");
            shot(mc, "arcana_hold_dive");
        });
        at(f + 151, () -> {
            SeraphFlight.steer(0.0F, -80.0F);
            SeraphWingClient.resetCooldowns();
            mc.options.keyUp.setDown(true);
        });
        at(f + 153, () -> mc.options.keyUp.setDown(false));
        at(f + 155, () -> mc.options.keyUp.setDown(true));
        at(f + 157, () -> mc.options.keyUp.setDown(false));
        at(f + 162, () -> {
            report(mc, "dashing (cooldown " + SeraphWingClient.cooldowns()[0] + ")");
            shot(mc, "arcana_hold_dash");
        });
        at(f + 190, () -> shot(mc, "arcana_hold_after_dash"));
        at(f + 192, () -> on(server, uuid, player -> {
            player.teleportTo(player.serverLevel(), player.getX(), 100.0D, player.getZ(), 0.0F, 0.0F);
            player.setGameMode(GameType.CREATIVE);
            Accessories.of(player).setStackInSlot(Accessories.BACK, kept[0]);
        }));
        end = f + 220;
    }

    private static void report(Minecraft mc, String what) {
        OtherSide.LOGGER.info("[arcana demo] {}: gliding={} flight={} yaw={} pitch={} speed={} set={} at {}", what, mc.player.isFallFlying(),
                SeraphFlight.active(), Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot(), mc.player.getDeltaMovement().length(),
                SeraphFlight.speedShare(), mc.player.blockPosition());
    }

    /** Opens one of the plaza's chests as the first to look in it would, and says what was there. */
    private static void open(ServerLevel level, BlockPos pos, String name) {
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            var table = chest.getLootTable();
            chest.unpackLootTable(null);
            List<String> in = new ArrayList<>();
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (!chest.getItem(i).isEmpty()) {
                    in.add(chest.getItem(i).toString());
                }
            }
            OtherSide.LOGGER.info("[arcana demo] {} chest at {} ({}): {}", name, pos, table == null ? "no table" : table.location(), in);
        } else {
            OtherSide.LOGGER.info("[arcana demo] {} chest MISSING at {}: {}", name, pos, level.getBlockState(pos));
        }
    }

    /** Looks from {@code eye} at {@code to} and shoots after {@code wait} ticks; returns the tick after. */
    private static int look(MinecraftServer server, UUID uuid, Minecraft mc, int from, Vec3 eye, Vec3 to, String name, int wait) {
        at(from, () -> on(server, uuid, player -> {
            Vec3 look = to.subtract(eye);
            float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
            player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
        }));
        at(from + wait, () -> shot(mc, name));
        return from + wait + 4;
    }

    private static void at(int tick, Runnable what) {
        PLAN.merge(tick, what, (a, b) -> () -> {
            a.run();
            b.run();
        });
    }

    private static void on(MinecraftServer server, UUID uuid, Consumer<ServerPlayer> what) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                what.accept(player);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[arcana demo] {}", msg.getString()));
    }
}
