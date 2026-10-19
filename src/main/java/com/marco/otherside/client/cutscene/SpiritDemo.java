package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.SpiritRiftEntity;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=spirit}): in the dev world the player (in creative,
 * so nothing drops) goes to a clearing, builds a gold pillar and digs two blocks out in the Overworld as a player would
 * (the same events), cuts a rift with Otherside and steps through it into the Spirit Dimension (the pillar and the hole
 * are there too, the world darker), then cuts a rift back. Each step waits for the world change to finish (the first
 * visit generates the chunks there). Screenshots {@code run/screenshots/spirit_*.png}; then every block is put back in
 * both worlds, the player gets back their hand, game mode and place, and the game quits.
 */
public final class SpiritDemo {

    private static int ticks;
    private static int step;
    private static int stepStart;
    private static Vec3 startPos;
    private static float startYaw;
    private static GameType previousMode = GameType.SURVIVAL;
    private static ItemStack previousHand = ItemStack.EMPTY;
    private static BlockPos ground;
    private static Vec3 stand;
    private static final Map<BlockPos, BlockState> ORIGINAL = new LinkedHashMap<>();

    private SpiritDemo() {
    }

    public static boolean enabled() {
        return "spirit".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
        int t = ticks - stepStart; // ticks into the current step
        switch (step) {
            case 0 -> { // settle, then build in a clearing
                if (t == 20) {
                    mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                    mc.options.hideGui = true;
                    server.execute(() -> build(server.getPlayerList().getPlayer(uuid)));
                } else if (t == 70) {
                    shot(mc, "spirit_overworld");
                    next();
                }
            }
            case 1 -> { // the cut, opening
                if (t == 1) {
                    server.execute(() -> cut(server.getPlayerList().getPlayer(uuid)));
                } else if (t == 3 || t == 6 || t == 10 || t == 20) {
                    shot(mc, "spirit_rift_" + (t == 3 ? 0 : t == 6 ? 1 : t == 10 ? 2 : 3));
                } else if (t == 24) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    server.execute(() -> stepIn(server.getPlayerList().getPlayer(uuid)));
                    next();
                }
            }
            case 2 -> arrive(mc, server, uuid, SpiritDimension.SPIRIT, t, "spirit_arrival", "spirit_world");
            case 3 -> { // the way back: a golden rift
                if (t == 1) {
                    server.execute(() -> cut(server.getPlayerList().getPlayer(uuid)));
                } else if (t == 20) {
                    shot(mc, "spirit_return_rift");
                } else if (t == 22) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    server.execute(() -> stepIn(server.getPlayerList().getPlayer(uuid)));
                    next();
                }
            }
            case 4 -> arrive(mc, server, uuid, Level.OVERWORLD, t, "spirit_back_arrival", "spirit_back");
            case 5 -> {
                if (t == 1) {
                    server.execute(() -> restore(server, server.getPlayerList().getPlayer(uuid)));
                } else if (t == 25) {
                    OtherSide.LOGGER.info("[spirit demo] done");
                    mc.stop();
                }
            }
            default -> {
            }
        }
    }

    /** Waits for the arrival in {@code dim} (loading done), shoots the exit rift and then the view of the pillar. */
    private static void arrive(Minecraft mc, MinecraftServer server, java.util.UUID uuid, ResourceKey<Level> dim, int t, String exitShot, String viewShot) {
        if (stepStart < 0) {
            return;
        }
        if (!mc.level.dimension().equals(dim) || mc.screen != null) {
            if (t > 1200) {
                OtherSide.LOGGER.error("[spirit demo] never arrived in {}", dim.location());
                next();
                step = 5;
            }
            return;
        }
        if (arrivedAt < 0) {
            arrivedAt = ticks;
            OtherSide.LOGGER.info("[spirit demo] arrived in {} after {} ticks", dim.location(), t);
        }
        int since = ticks - arrivedAt;
        if (since == 6) {
            shot(mc, exitShot);
        } else if (since == 8) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.teleportTo(player.serverLevel(), stand.x, player.getY(), stand.z, player.getYRot(), 8.0F);
                    lookAtPillar(player);
                }
            });
        } else if (since == 50) {
            BlockPos top = ground.above(4);
            OtherSide.LOGGER.info("[spirit demo] in {}: pillar top {} is {}", dim.location(), top, mc.level.getBlockState(top));
            shot(mc, viewShot);
            if (dim != SpiritDimension.SPIRIT) {
                arrivedAt = -1;
                next();
            }
        } else if (dim == SpiritDimension.SPIRIT) {
            // Its roots on the ground, in clear weather
            if (since == 30) {
                server.execute(() -> {
                    ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
                    if (spirit != null) {
                        spirit.setWeatherParameters(6000, 0, false, false);
                    }
                });
                mc.player.setXRot(55.0F);
            } else if (since == 46) {
                shot(mc, "spirit_roots");
            } else if (since == 47) {
                mc.player.setXRot(8.0F);
            }
            // Its animals: unseen with the naked eye, pale blue ghosts through the Ethereal Goggles
            if (since == 52) {
                server.execute(() -> animals(server, true));
            } else if (since == 70) {
                shot(mc, "spirit_animals_hidden");
            } else if (since == 72) {
                server.execute(() -> goggles(server.getPlayerList().getPlayer(uuid), true));
            } else if (since == 90) {
                shot(mc, "spirit_animals_goggles");
            } else if (since == 92) {
                server.execute(() -> {
                    goggles(server.getPlayerList().getPlayer(uuid), false);
                    animals(server, false);
                });
                arrivedAt = -1;
                next();
            }
        }
    }

    private static int arrivedAt = -1;
    private static final java.util.List<net.minecraft.world.entity.Entity> SPAWNED = new java.util.ArrayList<>();
    private static ItemStack previousHead = ItemStack.EMPTY;

    /**
     * A cow, a sheep, a pig and a husk between the player and the pillar, in the Spirit Dimension (or gone again):
     * the animals hidden without the goggles, the husk always a ghost.
     */
    private static void animals(MinecraftServer server, boolean spawn) {
        ServerLevel spirit = server.getLevel(SpiritDimension.SPIRIT);
        if (!spawn || spirit == null) {
            SPAWNED.forEach(net.minecraft.world.entity.Entity::discard);
            SPAWNED.clear();
            return;
        }
        var types = java.util.List.of(net.minecraft.world.entity.EntityType.COW, net.minecraft.world.entity.EntityType.SHEEP,
                net.minecraft.world.entity.EntityType.PIG, net.minecraft.world.entity.EntityType.HUSK);
        for (int i = 0; i < types.size(); i++) {
            var mob = types.get(i).create(spirit);
            BlockPos at = spirit.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.offset(-2 + i * 2, 0, -3));
            mob.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 180.0F, 0.0F);
            mob.setNoAi(true);
            spirit.addFreshEntity(mob);
            SPAWNED.add(mob);
        }
    }

    private static void goggles(ServerPlayer player, boolean on) {
        if (player == null) {
            return;
        }
        var head = com.marco.otherside.accessory.Accessories.of(player);
        if (on) {
            previousHead = head.getStackInSlot(com.marco.otherside.accessory.Accessories.HEAD).copy();
            head.setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, new ItemStack(OtherSide.ETHEREAL_GOGGLES.get()));
        } else {
            head.setStackInSlot(com.marco.otherside.accessory.Accessories.HEAD, previousHead);
        }
    }

    private static void next() {
        step++;
        stepStart = ticks;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[spirit demo] {}", msg.getString()));
    }

    /** Goes to a clearing, builds a gold pillar seven steps ahead and digs two blocks out beside it, as the player. */
    private static void build(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        startPos = player.position();
        startYaw = player.getYRot();
        previousMode = player.gameMode.getGameModeForPlayer();
        previousHand = player.getMainHandItem().copy();
        player.setGameMode(GameType.CREATIVE);
        BlockPos clearing = findClearing(level, player.blockPosition());
        stand = Vec3.atBottomCenterOf(clearing);
        player.teleportTo(level, stand.x, clearing.getY(), stand.z, 0.0F, 8.0F);
        ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, clearing.offset(0, 0, 7)).below();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_BLOCK));
        for (int i = 0; i < 4; i++) {
            BlockPos on = ground.above(i);
            ORIGINAL.putIfAbsent(on.above(), level.getBlockState(on.above()));
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(on), Direction.UP, on, false)));
        }
        for (int dx = 2; dx <= 3; dx++) {
            BlockPos dig = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.offset(dx, 0, 0)).below();
            ORIGINAL.putIfAbsent(dig, level.getBlockState(dig));
            player.gameMode.destroyBlock(dig);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OtherSide.OTHERSIDE.get()));
        lookAtPillar(player);
        OtherSide.LOGGER.info("[spirit demo] built at {} (clearing {})", ground, clearing);
    }

    /** The nearest stand with open ground and no trees ahead (south), searching outward from {@code origin}. */
    private static BlockPos findClearing(ServerLevel level, BlockPos origin) {
        for (int r = 0; r <= 160; r += 8) {
            for (int a = 0; a < 16; a++) {
                double angle = Math.PI * 2.0D * a / 16.0D;
                BlockPos at = origin.offset((int) (Math.cos(angle) * r), 0, (int) (Math.sin(angle) * r));
                if (isClear(level, at)) {
                    return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
                }
                if (r == 0) {
                    break;
                }
            }
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin);
    }

    private static boolean isClear(ServerLevel level, BlockPos at) {
        level.getChunk(at);
        int base = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = -3; dz <= 12; dz += 3) {
                int x = at.getX() + dx;
                int z = at.getZ() + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) != top || Math.abs(top - base) > 2) {
                    return false; // leaves overhead, or a slope
                }
                BlockState below = level.getBlockState(new BlockPos(x, top - 1, z));
                if (!below.getFluidState().isEmpty() || below.is(BlockTags.LOGS)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void lookAtPillar(ServerPlayer player) {
        double dx = ground.getX() + 0.5D - player.getX();
        double dz = ground.getZ() + 0.5D - player.getZ();
        float face = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), face, 8.0F);
    }

    private static void cut(ServerPlayer player) {
        if (player != null) {
            player.getCooldowns().removeCooldown(OtherSide.OTHERSIDE.get());
            player.getMainHandItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
        }
    }

    /** Walks into the rift just cut. */
    private static void stepIn(ServerPlayer player) {
        if (player == null) {
            return;
        }
        for (SpiritRiftEntity rift : player.serverLevel().getEntitiesOfClass(SpiritRiftEntity.class, player.getBoundingBox().inflate(6.0D),
                r -> !r.isExit() && !r.isClosing())) {
            player.setPortalCooldown(0);
            player.teleportTo(player.serverLevel(), rift.getX(), rift.getY(), rift.getZ(), player.getYRot(), player.getXRot());
            return;
        }
    }

    private static void restore(MinecraftServer server, ServerPlayer player) {
        for (Level level : new Level[]{server.overworld(), server.getLevel(SpiritDimension.SPIRIT)}) {
            if (level != null) {
                ORIGINAL.forEach((pos, state) -> level.setBlock(pos, state, 3));
            }
        }
        if (player != null && startPos != null) {
            player.setItemInHand(InteractionHand.MAIN_HAND, previousHand);
            player.setGameMode(previousMode);
            player.teleportTo(server.overworld(), startPos.x, startPos.y, startPos.z, startYaw, 0.0F);
        }
        OtherSide.LOGGER.info("[spirit demo] world restored");
    }
}
