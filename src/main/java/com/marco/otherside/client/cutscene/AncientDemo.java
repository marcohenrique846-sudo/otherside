package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.AncientBladeEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Development aid only (1.104.0), run by {@link WildsDemo}: {@code ancient}: the Ancient Blade from the sides of the user's sheet, by day
 * and by night, in each of its moves, in its second phase, its pet in small, and its health bar coming, struck, nearly spent and leaving
 * at two GUI scales.
 */
final class AncientDemo {

    private static volatile AncientBladeEntity blade;

    private AncientDemo() {
    }

    private static void put(ServerPlayer player, boolean still, boolean enraged) {
        ServerLevel level = player.serverLevel();
        level.getEntitiesOfClass(LivingEntity.class, new AABB(WildsDemo.spot).inflate(40.0D), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        AncientBladeEntity made = OtherSide.ANCIENT_BLADE.get().create(level);
        made.forceAttack(AncientBladeEntity.STATE_IDLE);
        // (read back as one saved in the middle of a fight: that shows its bar)
        CompoundTag tag = new CompoundTag();
        made.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", enraged);
        made.readAdditionalSaveData(tag);
        made.setNoAi(still);
        made.setPersistenceRequired();
        made.moveTo(WildsDemo.spot.getX() + 0.5D, WildsDemo.spot.getY() + (still ? 0.9D : 0.0D), WildsDemo.spot.getZ() + 0.5D, 0.0F, 0.0F);
        made.yBodyRot = made.yHeadRot = 0.0F;
        level.addFreshEntity(made);
        blade = made;
    }

    private static void move(String name, int state, double x, double y, double z, double up, int... ages) {
        WildsDemo.server(1, (mc, server, player) -> {
            WildsDemo.near(player, x, y, z, up);
        });
        WildsDemo.server(4, (mc, server, player) -> blade.forceAttack(AncientBladeEntity.STATE_IDLE));
        WildsDemo.server(ages[0], (mc, server, player) -> blade.forceAttack(state));
        for (int i = 0; i < ages.length; i++) {
            String shot = "ancient_" + name + "_" + i;
            WildsDemo.client(i + 1 < ages.length ? ages[i + 1] - ages[i] : 1, (mc, server, player) -> WildsDemo.shot(mc, shot));
        }
    }

    private static void views(String name) {
        double[][] eyes = {{0.0D, 3.3D, 6.2D}, {-4.4D, 3.3D, 4.4D}, {-6.2D, 3.3D, 0.0D}, {4.2D, 5.2D, 4.2D}, {0.0D, 3.3D, -6.2D}};
        for (int i = 0; i < eyes.length; i++) {
            double[] eye = eyes[i];
            String shot = "ancient_" + name + "_" + i;
            WildsDemo.server(6, (mc, server, player) -> WildsDemo.near(player, eye[0], eye[1], eye[2], 3.2D));
            WildsDemo.client(2, (mc, server, player) -> WildsDemo.shot(mc, shot));
        }
    }

    static void plan() {
        WildsDemo.stage();
        WildsDemo.client(1, (mc, server, player) -> {
            mc.options.hideGui = true;
            mc.getWindow().setWindowed(1600, 900);
        });
        WildsDemo.server(30, (mc, server, player) -> {
            server.overworld().setDayTime(3000L);
            put(player, true, false);
        });
        views("day");
        move("slash", AncientBladeEntity.STATE_SLASH, -5.0D, 4.6D, 6.5D, 2.8D, 7, 9, 10, 12, 16);
        move("spin", AncientBladeEntity.STATE_SPIN, -5.0D, 4.6D, 6.5D, 2.0D, 6, 20, 34);
        move("lunge", AncientBladeEntity.STATE_LUNGE_WINDUP, -6.5D, 3.6D, 3.0D, 2.8D, 8, 18);
        move("lunging", AncientBladeEntity.STATE_LUNGING, -6.5D, 3.6D, 3.0D, 2.8D, 6);
        move("waves", AncientBladeEntity.STATE_WAVES, -5.0D, 4.6D, 6.5D, 2.8D, 7, 11, 14);
        move("rain", AncientBladeEntity.STATE_RAIN, 0.0D, 3.3D, 7.5D, 3.2D, 24);
        move("plunge", AncientBladeEntity.STATE_PLUNGE, 0.0D, 3.3D, 7.5D, 3.2D, 12, 34);
        WildsDemo.server(20, (mc, server, player) -> server.overworld().setDayTime(17500L));
        views("night");
        WildsDemo.server(20, (mc, server, player) -> put(player, true, true));
        views("rage");
        move("rageslash", AncientBladeEntity.STATE_SLASH, -5.0D, 4.6D, 6.5D, 2.8D, 9, 11);
        WildsDemo.server(1, (mc, server, player) -> server.overworld().setDayTime(3000L));
        // the pet one
        WildsDemo.server(20, (mc, server, player) -> {
            blade.discard();
            var pet = OtherSide.BLADE_FAMILIAR.get().create(player.serverLevel());
            pet.setNoAi(true);
            pet.moveTo(WildsDemo.spot.getX() + 0.5D, WildsDemo.spot.getY() + 1.5D, WildsDemo.spot.getZ() + 0.5D, 0.0F, 0.0F);
            player.serverLevel().addFreshEntity(pet);
            WildsDemo.near(player, -0.8D, 2.1D, 1.7D, 2.0D);
        });
        WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, "ancient_pet"));
        // the bar
        for (int scale = 2; scale <= 4; scale++) {
            int gui = scale;
            String name = "ancient_bar" + gui + "_";
            WildsDemo.server(40, (mc, server, player) -> {
                blade.discard();
                WildsDemo.near(player, 0.0D, 5.0D, 11.0D, 3.6D);
            });
            WildsDemo.client(2, (mc, server, player) -> {
                mc.options.hideGui = false;
                mc.options.guiScale().set(gui);
                mc.resizeDisplay();
            });
            WildsDemo.server(4, (mc, server, player) -> put(player, false, false));
            for (int i = 0; i < 9; i++) {
                String shot = name + "in" + i;
                WildsDemo.client(5, (mc, server, player) -> WildsDemo.shot(mc, shot));
            }
            WildsDemo.client(30, (mc, server, player) -> {
            });
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name + "full"));
            WildsDemo.server(4, (mc, server, player) -> blade.setHealth(blade.getMaxHealth() * 0.6F));
            WildsDemo.client(6, (mc, server, player) -> WildsDemo.shot(mc, name + "hit"));
            WildsDemo.client(40, (mc, server, player) -> WildsDemo.shot(mc, name + "lost"));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name + "60"));
            WildsDemo.server(70, (mc, server, player) -> blade.setHealth(blade.getMaxHealth() * 0.15F));
            WildsDemo.client(1, (mc, server, player) -> WildsDemo.shot(mc, name + "15"));
            WildsDemo.server(6, (mc, server, player) -> blade.discard());
            for (int i = 0; i < 5; i++) {
                String shot = name + "out" + i;
                WildsDemo.client(6, (mc, server, player) -> WildsDemo.shot(mc, shot));
            }
        }
        WildsDemo.client(5, (mc, server, player) -> {
            mc.options.hideGui = true;
            mc.options.guiScale().set(0);
            mc.resizeDisplay();
        });
    }
}
