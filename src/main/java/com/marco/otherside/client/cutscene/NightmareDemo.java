package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.entity.BoneNightmareEntity;
import com.marco.otherside.entity.RedBatEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=nightmare}): sinks the Nightmare Pit into the dev
 * world next to the player and screenshots it, the Bone Nightmare asleep, awake and in each attack, the player wearing
 * the Bat Wings (folded, flapping, gliding) and a Red Bat; then puts every block back, removes what it spawned and quits.
 */
public final class NightmareDemo {

    private static int ticks;
    private static final Map<BlockPos, BlockState> ORIGINAL = new HashMap<>();
    private static BlockPos origin;
    private static Vec3 startPos;
    private static ItemStack previousBack = ItemStack.EMPTY;
    private static BoneNightmareEntity boss;
    private static Zombie dummy;
    private static boolean frozen;
    private static volatile boolean placed;

    private NightmareDemo() {
    }

    public static boolean enabled() {
        return "nightmare".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        if (ticks == 81 && !placed) {
            return; // wait for the server to finish placing the pit (it may load chunks to find a dry spot)
        }
        ticks++;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (ticks >= 142 && ticks < 520 && !frozen) {
            server.execute(() -> frame(server.getPlayerList().getPlayer(uuid)));
        }
        switch (ticks) {
            case 20 -> mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            case 80 -> server.execute(() -> place(server.getPlayerList().getPlayer(uuid)));
            case 125 -> shot(mc, "nightmare_pit");
            case 127 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(16.5D, 3.6D, 21.0D), new Vec3(16.5D, 2.2D, 16.5D)));
            case 140 -> shot(mc, "nightmare_asleep");
            case 142 -> server.execute(() -> {
                if (boss != null) {
                    boss.wakeUp(dummy);
                }
            });
            case 170 -> shot(mc, "nightmare_waking");
            case 215 -> shot(mc, "nightmare_awake");
            case 217 -> server.execute(() -> closeUp(server.getPlayerList().getPlayer(uuid), true));
            case 230 -> shot(mc, "nightmare_closeup_front");
            case 232 -> server.execute(() -> closeUp(server.getPlayerList().getPlayer(uuid), false));
            case 245 -> shot(mc, "nightmare_closeup_side");
            case 247 -> server.execute(() -> {
                frozen = false;
                if (boss != null) {
                    boss.setNoAi(false);
                }
            });
            case 250 -> server.execute(() -> attack(BoneNightmareEntity.STATE_BARRAGE));
            case 278 -> shot(mc, "nightmare_barrage_conjure");
            case 300 -> shot(mc, "nightmare_barrage_throw");
            case 340 -> server.execute(() -> attack(BoneNightmareEntity.STATE_SLAM));
            case 366 -> shot(mc, "nightmare_slam_aim");
            case 375 -> shot(mc, "nightmare_slam_impact");
            case 400 -> server.execute(() -> attack(BoneNightmareEntity.STATE_CLAP));
            case 426 -> shot(mc, "nightmare_clap_ready");
            case 436 -> shot(mc, "nightmare_clap");
            case 455 -> server.execute(() -> {
                if (boss != null) {
                    boss.setHealth(boss.getMaxHealth() * 0.4F);
                }
            });
            case 470 -> server.execute(() -> attack(BoneNightmareEntity.STATE_CHARGE));
            case 486 -> shot(mc, "nightmare_charge_scream");
            case 496 -> shot(mc, "nightmare_charge");
            case 520 -> server.execute(() -> wings(server.getPlayerList().getPlayer(uuid)));
            case 530 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 545 -> {
                mc.getToasts().clear();
                shot(mc, "bat_wings_folded");
            }
            case 547 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 560 -> shot(mc, "bat_wings_folded_front");
            case 562 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.teleportTo(player.getX(), player.getY() + 4.0D, player.getZ());
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                }
            });
            case 572 -> shot(mc, "bat_wings_flap_1");
            case 575 -> shot(mc, "bat_wings_flap_2");
            case 577 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.teleportTo(player.serverLevel(), player.getX(), player.getY() + 24.0D, player.getZ(), player.getYRot(), 25.0F);
                    }
                });
            }
            case 582 -> {
                if (mc.player != null) {
                    Accessories.setGliding(mc.player, true);
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.marco.otherside.accessory.AccessoryPayloads.Glide(true));
                }
            }
            case 596 -> {
                shot(mc, "bat_wings_glide");
                OtherSide.LOGGER.info("[nightmare demo] gliding: {} (pose {})", mc.player.isFallFlying(), mc.player.getPose());
            }
            case 598 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 600 -> server.execute(() -> redBat(server.getPlayerList().getPlayer(uuid)));
            case 625 -> shot(mc, "red_bat");
            case 627 -> server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            case 660 -> {
                OtherSide.LOGGER.info("[nightmare demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[nightmare demo] {}", msg.getString()));
    }

    private static void attack(int state) {
        if (boss != null && dummy != null) {
            boss.forceState(state, dummy);
        }
    }

    private static void place(ServerPlayer player) {
        if (player == null) {
            placed = true;
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        startPos = player.position();
        origin = drySpot(level, player.blockPosition());
        StructureTemplate template = level.getStructureManager()
                .get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "nightmare_pit")).orElseThrow();
        var size = template.getSize();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(0, 0, 0), origin.offset(size.getX() - 1, size.getY() + 6, size.getZ() - 1))) {
            ORIGINAL.put(pos.immutable(), level.getBlockState(pos));
        }
        // Clear the air above the pit (the template carves only its own box)
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, size.getY(), 1), origin.offset(size.getX() - 2, size.getY() + 6, size.getZ() - 2))) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
        boss = level.getEntitiesOfClass(BoneNightmareEntity.class, box()).stream().findFirst().orElse(null);
        dummy = EntityType.HUSK.create(level);
        if (dummy != null) {
            dummy.moveTo(origin.getX() + 16.5D, origin.getY() + 1.0D, origin.getZ() + 23.5D, 180.0F, 0.0F);
            dummy.setNoAi(true);
            dummy.setInvulnerable(true);
            dummy.setSilent(true);
            level.addFreshEntity(dummy);
        }
        OtherSide.LOGGER.info("[nightmare demo] pit placed at {}, boss {}", origin, boss != null);
        placed = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        view(player, new Vec3(16.5D, 22.0D, 40.0D), new Vec3(16.5D, 2.0D, 15.0D));
    }

    private static void wings(ServerPlayer player) {
        if (player == null) {
            return;
        }
        previousBack = Accessories.of(player).getStackInSlot(Accessories.BACK).copy();
        Accessories.of(player).setStackInSlot(Accessories.BACK, new ItemStack(OtherSide.BAT_WINGS.get()));
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        view(player, new Vec3(10.5D, 2.7D, 22.5D), new Vec3(10.5D, 2.7D, 10.0D));
    }

    private static void redBat(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Accessories.setGliding(player, false);
        view(player, new Vec3(16.5D, 3.9D, 26.3D), new Vec3(16.5D, 3.6D, 23.8D));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        if (dummy != null) {
            dummy.discard();
        }
        RedBatEntity bat = OtherSide.RED_BAT.get().create(level);
        if (bat != null) {
            bat.moveTo(origin.getX() + 16.5D, origin.getY() + 3.3D, origin.getZ() + 23.8D, 0.0F, 0.0F);
            bat.setNoAi(true);
            bat.setResting(false);
            level.addFreshEntity(bat);
        }
    }

    /** Corner of a 33x33 spot near {@code near} with no water on the surface and fairly level ground, sunk 11 blocks. */
    private static BlockPos drySpot(ServerLevel level, BlockPos near) {
        java.util.List<int[]> offsets = new java.util.ArrayList<>();
        for (int r = 50; r <= 250; r += 25) {
            for (int k = 0; k < 8; k++) {
                double a = Math.PI * 2.0D * k / 8.0D;
                offsets.add(new int[]{(int) (Math.cos(a) * r), (int) (Math.sin(a) * r)});
            }
        }
        BlockPos best = null;
        for (int[] o : offsets) {
            BlockPos center = near.offset(o[0], 0, o[1]);
            if (!level.hasChunkAt(center)) {
                level.getChunk(center); // loads it
            }
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            boolean wet = false;
            for (int dx = -18; dx <= 18 && !wet; dx += 3) {
                for (int dz = -18; dz <= 18 && !wet; dz += 3) {
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.offset(dx, 0, dz));
                    wet = !level.getFluidState(top.below()).isEmpty() || !level.getFluidState(top).isEmpty();
                    min = Math.min(min, top.getY());
                    max = Math.max(max, top.getY());
                }
            }
            if (!wet && max - min <= 6) {
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center);
                return new BlockPos(center.getX() - 16, ground.getY() - 11, center.getZ() - 16);
            }
            if (best == null) {
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center);
                best = new BlockPos(center.getX() - 16, ground.getY() - 11, center.getZ() - 16);
            }
        }
        return best;
    }

    /** Keeps the fight in frame: the camera stands to the side of the line from the boss to its target. */
    private static void frame(ServerPlayer player) {
        if (player == null || boss == null || dummy == null || !boss.isAlive()) {
            return;
        }
        Vec3 center = Vec3.atLowerCornerOf(origin).add(16.5D, 0.0D, 16.5D);
        Vec3 b = boss.position().add(0.0D, 0.6D, 0.0D);
        Vec3 d = dummy.position().add(0.0D, 1.0D, 0.0D);
        Vec3 mid = b.add(d).scale(0.5D);
        Vec3 line = b.subtract(d).multiply(1.0D, 0.0D, 1.0D);
        Vec3 side = line.lengthSqr() > 1.0E-3D ? new Vec3(-line.z, 0.0D, line.x).normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        if (cameraSide == null || cameraSide.dot(side) < 0.0D) {
            side = side.scale(-1.0D);
        }
        cameraSide = side;
        Vec3 cam = mid.add(side.scale(11.0D)).add(0.0D, 1.5D, 0.0D);
        Vec3 flat = cam.subtract(center).multiply(1.0D, 0.0D, 1.0D);
        if (flat.length() > 12.5D) {
            cam = center.add(flat.normalize().scale(12.5D)).add(0.0D, cam.y - center.y, 0.0D);
        }
        lookFrom(player, cam, mid);
    }

    private static Vec3 cameraSide;

    /** Freezes the boss and puts the camera 5 blocks in front of (or beside) the skull. */
    private static void closeUp(ServerPlayer player, boolean front) {
        if (player == null || boss == null) {
            return;
        }
        frozen = true;
        boss.setNoAi(true);
        Vec3 b = boss.position().add(0.0D, 0.6D, 0.0D);
        Vec3 fwd = Vec3.directionFromRotation(0.0F, boss.getYRot());
        Vec3 dir = front ? fwd : new Vec3(-fwd.z, 0.0D, fwd.x);
        lookFrom(player, b.add(dir.scale(5.5D)).add(0.0D, 0.8D, 0.0D), b.subtract(0.0D, 0.6D, 0.0D));
    }

    private static void lookFrom(ServerPlayer player, Vec3 eye, Vec3 target) {
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
    }

    /** Puts the player at {@code eye} (relative to the pit) looking at {@code target}. */
    private static void view(ServerPlayer player, Vec3 eye, Vec3 target) {
        if (player == null || origin == null) {
            return;
        }
        Vec3 o = Vec3.atLowerCornerOf(origin);
        Vec3 e = o.add(eye);
        Vec3 d = o.add(target).subtract(e);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        player.teleportTo(player.serverLevel(), e.x, e.y - player.getEyeHeight(), e.z, yaw, pitch);
    }

    private static AABB box() {
        return new AABB(Vec3.atLowerCornerOf(origin), Vec3.atLowerCornerOf(origin).add(33.0D, 20.0D, 33.0D)).inflate(4.0D);
    }

    private static void restore(ServerPlayer player) {
        if (origin == null) {
            return;
        }
        ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box(), e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
            entity.discard();
        }
        ORIGINAL.forEach((pos, state) -> level.setBlock(pos, state, 2 | 16));
        ORIGINAL.clear();
        if (player != null) {
            Accessories.of(player).setStackInSlot(Accessories.BACK, previousBack);
            if (startPos != null) {
                player.teleportTo(level, startPos.x, startPos.y, startPos.z, player.getYRot(), 0.0F);
            }
        }
        OtherSide.LOGGER.info("[nightmare demo] world restored");
    }
}
