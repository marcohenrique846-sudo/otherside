package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.StoneSentinelEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=sentinel}): places the sentinel temple in the dev
 * world next to the player, screenshots it and the Stone Sentinel's poses (statue, awake, slam, tired) and the
 * Sentinel Shield in hand, then puts every block back, removes what it spawned and quits.
 */
public final class SentinelDemo {

    private static int ticks;
    private static final Map<BlockPos, BlockState> ORIGINAL = new HashMap<>();
    private static BlockPos origin;
    private static Vec3 startPos;
    private static ItemStack offhand = ItemStack.EMPTY;
    private static StoneSentinelEntity sentinel;

    private SentinelDemo() {
    }

    public static boolean enabled() {
        return "sentinel".equals(System.getProperty("otherside.cutsceneDemo", ""));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        ticks++;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        switch (ticks) {
            case 80 -> server.execute(() -> place(server.getPlayerList().getPlayer(uuid)));
            case 120 -> shot(mc, "sentinel_temple_front");
            case 122 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(50.0D, 24.0D, 56.0D), new Vec3(25.5D, 5.0D, 30.0D)));
            case 140 -> shot(mc, "sentinel_temple_side");
            case 141 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(25.5D, 9.0D, 18.0D), new Vec3(25.5D, 10.0D, 6.0D)));
            case 151 -> shot(mc, "sentinel_temple_gate");
            case 152 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(33.0D, 7.5D, 40.0D), new Vec3(37.0D, 9.0D, 27.0D)));
            case 157 -> shot(mc, "sentinel_temple_pillar");
            case 158 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(25.5D, 8.5D, 42.5D), new Vec3(25.5D, 7.5D, 34.5D)));
            case 160 -> shot(mc, "sentinel_statue");
            case 162 -> server.execute(() -> sentinel().ifPresent(s -> s.wakeUp(null)));
            case 215 -> shot(mc, "sentinel_awake");
            case 218 -> server.execute(() -> sentinel().ifPresent(s -> s.forceState(StoneSentinelEntity.STATE_SLAM, null)));
            case 234 -> shot(mc, "sentinel_slam");
            case 250 -> server.execute(() -> sentinel().ifPresent(s -> s.forceState(StoneSentinelEntity.STATE_TIRED, null)));
            case 268 -> shot(mc, "sentinel_tired");
            case 270 -> server.execute(() -> view(server.getPlayerList().getPlayer(uuid), new Vec3(30.5D, 8.5D, 28.0D), new Vec3(25.5D, 6.0D, 34.5D)));
            case 285 -> shot(mc, "sentinel_tired_back");
            case 288 -> server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    offhand = player.getOffhandItem().copy();
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OtherSide.SENTINEL_SHIELD.get()));
                    view(player, new Vec3(25.5D, 8.0D, 46.5D), new Vec3(25.5D, 7.0D, 56.0D));
                }
            });
            case 300 -> shot(mc, "sentinel_shield_first_person");
            case 302 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 315 -> shot(mc, "sentinel_shield_third_person");
            case 318 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> restore(server.getPlayerList().getPlayer(uuid)));
            }
            case 350 -> {
                OtherSide.LOGGER.info("[sentinel demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[sentinel demo] {}", msg.getString()));
    }

    private static java.util.Optional<StoneSentinelEntity> sentinel() {
        return java.util.Optional.ofNullable(sentinel);
    }

    private static void place(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(5000L);
        startPos = player.position();
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
        // 1.65.0: the round arena, its floor on the ground (its foundation sunk below)
        origin = new BlockPos(ground.getX() - com.marco.otherside.world.GuardianTemple.ARENA_X, ground.getY() - 1 - com.marco.otherside.world.GuardianTemple.FLOOR_Y,
                ground.getZ() - 75);
        StructureTemplate template = level.getStructureManager()
                .get(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sentinel_temple")).orElseThrow();
        var size = template.getSize();
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) {
            ORIGINAL.put(pos.immutable(), level.getBlockState(pos));
        }
        template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
        sentinel = level.getEntitiesOfClass(StoneSentinelEntity.class, box()).stream().findFirst().orElse(null);
        OtherSide.LOGGER.info("[sentinel demo] temple placed at {}, sentinel {}", origin, sentinel != null);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        view(player, new Vec3(25.5D, 15.0D, 66.0D), new Vec3(25.5D, 6.0D, 30.0D));
    }

    /** Puts the player at {@code eye} (relative to the temple) looking at {@code target}. */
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
        return new AABB(Vec3.atLowerCornerOf(origin), Vec3.atLowerCornerOf(origin).add(com.marco.otherside.world.GuardianTemple.SIZE_X,
                com.marco.otherside.world.GuardianTemple.SIZE_Y, com.marco.otherside.world.GuardianTemple.SIZE_Z)).inflate(4.0D);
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
            player.setItemInHand(InteractionHand.OFF_HAND, offhand);
            if (startPos != null) {
                player.teleportTo(level, startPos.x, startPos.y, startPos.z, player.getYRot(), 0.0F);
            }
        }
        OtherSide.LOGGER.info("[sentinel demo] world restored");
    }
}
