package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.ElectricForm;
import com.marco.otherside.energy.SolarPanelBlockEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=energy}): places a Solar Panel ahead of the player
 * at noon with an empty Battery Pack and an Efficiency Chip (the panel, its screen), adds the Creative Chip (charged
 * at once), puts the pack on the player's back (third person), enters the Energy Form (from behind and in front),
 * flies straight up (held at 10 blocks above the ground) and shows the HUD; then raises the pack to level 2, the
 * Electric Ball, among three husks within reach (beside and behind it) and a cow out of it (from behind, in front, first person; their health
 * logged). Screenshots
 * {@code run/screenshots/energy_*.png}; then puts everything back and quits.
 */
public final class EnergyDemo {

    private static int ticks;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousBack = ItemStack.EMPTY;
    private static BlockPos panel;

    private EnergyDemo() {
    }

    public static boolean enabled() {
        return "energy".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        if (ticks >= 162 && ticks < 226 && mc.player.getAbilities().flying) {
            // straight up: the form holds it at 10 blocks above the ground
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.6D, mc.player.getDeltaMovement().z);
        }
        switch (ticks) {
            case 20 -> {
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 30 -> server.execute(() -> setUp(player(server, uuid)));
            case 60 -> shot(mc, "energy_panel_world");
            case 62 -> {
                mc.options.hideGui = false;
                server.execute(() -> {
                    ServerPlayer player = player(server, uuid);
                    if (player != null && player.level().getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
                        player.openMenu(be, buf -> buf.writeBlockPos(panel));
                    }
                });
            }
            case 80 -> shot(mc, "energy_panel_screen");
            case 82 -> server.execute(() -> {
                ServerPlayer player = player(server, uuid);
                if (player != null && player.level().getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
                    be.items().setStackInSlot(2, new ItemStack(OtherSide.CREATIVE_CHIP.get()));
                }
            });
            case 92 -> shot(mc, "energy_panel_creative");
            case 94 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> {
                    ServerPlayer player = player(server, uuid);
                    if (player != null && player.level().getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
                        ItemStack pack = be.items().getStackInSlot(SolarPanelBlockEntity.BATTERY).copy();
                        be.items().setStackInSlot(SolarPanelBlockEntity.BATTERY, ItemStack.EMPTY);
                        previousBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
                        Accessories.of(player).setStackInSlot(Accessories.BACK, pack);
                        player.setYRot(player.getYRot() + 180.0F);
                    }
                });
            }
            case 112 -> shot(mc, "energy_pack_back");
            case 114 -> server.execute(() -> ElectricForm.set(player(server, uuid), true));
            case 140 -> shot(mc, "energy_form_back");
            case 142 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 160 -> shot(mc, "energy_form_front");
            case 162 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // off the ground at once (on the ground, survival flight switches itself off)
                mc.player.setPos(mc.player.getX(), mc.player.getY() + 0.6D, mc.player.getZ());
                mc.player.getAbilities().flying = true;
                mc.player.onUpdateAbilities();
            }
            case 230 -> {
                double height = ElectricForm.heightAboveGround(mc.player, 20);
                OtherSide.LOGGER.info("[energy demo] flying: {}, height above the ground: {}", mc.player.getAbilities().flying, String.format("%.2f", height));
                shot(mc, "energy_form_flying");
            }
            case 232 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            }
            case 246 -> shot(mc, "energy_form_hud");
            case 248 -> {
                // level 2: the Electric Ball, back on the ground among husks
                mc.player.getAbilities().flying = false;
                mc.player.onUpdateAbilities();
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> {
                    ServerPlayer player = player(server, uuid);
                    if (player == null) {
                        return;
                    }
                    ServerLevel level = player.serverLevel();
                    ItemStack pack = Accessories.of(player).getStackInSlot(Accessories.BACK);
                    pack.set(OtherSide.ACCESSORY_LEVEL.get(), new com.marco.otherside.accessory.AccessoryLevel(2, 0));
                    int gx = (int) Math.floor(player.getX());
                    int gz = (int) Math.floor(player.getZ());
                    player.teleportTo(level, gx + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), gz + 0.5D, player.getYRot(), 10.0F);
                    Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
                    Vec3 side = new Vec3(-look.z, 0.0D, look.x);
                    Vec3[] spots = {look.scale(-2.2D), side.scale(2.2D), side.scale(-2.2D), side.scale(6.0D)};
                    for (int i = 0; i < spots.length; i++) {
                        var mob = (i < 3 ? net.minecraft.world.entity.EntityType.HUSK : net.minecraft.world.entity.EntityType.COW).create(level);
                        if (mob != null) {
                            Vec3 at = player.position().add(spots[i]);
                            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
                            mob.moveTo(at.x, y, at.z, player.getYRot() + 180.0F, 0.0F);
                            mob.setNoAi(true);
                            mob.addTag("energy_demo");
                            level.addFreshEntity(mob);
                        }
                    }
                });
            }
            case 275 -> shot(mc, "energy_ball_back");
            case 277 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 292 -> shot(mc, "energy_ball_front");
            case 294 -> server.execute(() -> {
                ServerPlayer player = player(server, uuid);
                if (player != null) {
                    for (var mob : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(10.0D),
                            m -> m.getTags().contains("energy_demo"))) {
                        OtherSide.LOGGER.info("[energy demo] {} at {} blocks: {} / {} health", mob.getType().getDescription().getString(),
                                String.format("%.1f", mob.distanceTo(player)), mob.getHealth(), mob.getMaxHealth());
                    }
                    OtherSide.LOGGER.info("[energy demo] ball: {}, speed {}", ElectricForm.isBall(player),
                            String.format("%.3f", player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)));
                }
            });
            case 296 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            }
            case 306 -> shot(mc, "energy_ball_first_person");
            case 308 -> server.execute(() -> restore(player(server, uuid)));
            case 340 -> {
                OtherSide.LOGGER.info("[energy demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static ServerPlayer player(MinecraftServer server, java.util.UUID uuid) {
        return server.getPlayerList().getPlayer(uuid);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> OtherSide.LOGGER.info("[energy demo] {}", msg.getString()));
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
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        int x = (int) Math.floor(player.getX() + look.x * 3.0D);
        int z = (int) Math.floor(player.getZ() + look.z * 3.0D);
        panel = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        level.setBlockAndUpdate(panel, OtherSide.SOLAR_PANEL.get().defaultBlockState());
        if (level.getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
            be.items().setStackInSlot(SolarPanelBlockEntity.BATTERY, new ItemStack(OtherSide.BATTERY_PACK.get()));
            be.items().setStackInSlot(1, new ItemStack(OtherSide.EFFICIENCY_CHIP.get()));
        }
        // looking down at the panel
        Vec3 eye = player.getEyePosition();
        Vec3 to = Vec3.atCenterOf(panel).subtract(eye);
        player.teleportTo(level, player.getX(), player.getY(), player.getZ(),
                (float) (Math.atan2(to.z, to.x) * 180.0D / Math.PI) - 90.0F, (float) -(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0D / Math.PI));
    }

    private static void restore(ServerPlayer player) {
        if (player == null || startPos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(16.0D), m -> m.getTags().contains("energy_demo"))
                .forEach(net.minecraft.world.entity.Entity::discard);
        ElectricForm.set(player, false);
        Accessories.of(player).setStackInSlot(Accessories.BACK, previousBack);
        if (level.getBlockEntity(panel) instanceof SolarPanelBlockEntity be) {
            for (int i = 0; i < SolarPanelBlockEntity.SLOTS; i++) {
                be.items().setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        level.setBlockAndUpdate(panel, Blocks.AIR.defaultBlockState());
        player.getAbilities().flying = false;
        player.getAbilities().invulnerable = false;
        player.onUpdateAbilities();
        player.setGameMode(previousMode);
        player.removeEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
        player.teleportTo(level, startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        player.resetFallDistance();
        OtherSide.LOGGER.info("[energy demo] restored");
    }
}
