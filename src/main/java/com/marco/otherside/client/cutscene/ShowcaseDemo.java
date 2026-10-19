package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.block.MysticCauldronBlock;
import com.marco.otherside.block.SapLogBlock;
import com.marco.otherside.entity.ButterflyEntity;
import com.marco.otherside.entity.FairyEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Development aid only ({@code ./gradlew runClient -PcutsceneDemo=showcase}): builds a small scene in front of the
 * player in the dev world (butterflies, a sap log trunk, a filled Mystic Cauldron and a Fairy), saves screenshots
 * to {@code run/screenshots}, flies with the fairy's blessing, then restores every block it changed and quits.
 */
public final class ShowcaseDemo {

    private static int ticks;
    private static final Map<BlockPos, BlockState> ORIGINAL = new LinkedHashMap<>();
    private static final List<Entity> SPAWNED = new ArrayList<>();
    private static FairyEntity fairy;
    private static BlockPos cauldron;

    private ShowcaseDemo() {
    }

    public static boolean enabled() {
        return "showcase".equals(System.getProperty("otherside.cutsceneDemo", ""));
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
            case 80 -> server.execute(() -> build(server.getPlayerList().getPlayer(uuid)));
            case 120 -> shot(mc, "showcase_scene");
            case 125 -> server.execute(() -> lookIntoCauldron(server.getPlayerList().getPlayer(uuid)));
            case 140 -> shot(mc, "showcase_cauldron");
            case 145 -> server.execute(() -> fly(server.getPlayerList().getPlayer(uuid)));
            case 170 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 185 -> shot(mc, "showcase_flying");
            case 190 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 195 -> server.execute(ShowcaseDemo::restore);
            case 220 -> {
                OtherSide.LOGGER.info("[showcase demo] done");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> OtherSide.LOGGER.info("[showcase demo] {}", msg.getString()));
    }

    private static void build(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        // Stand on the ground looking slightly down (teleport syncs the rotation to the client)
        BlockPos feet = onGround(level, player.position());
        player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D, player.getYRot(), 18.0F);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Direction.Axis across = Math.abs(right.x) > Math.abs(right.z) ? Direction.Axis.X : Direction.Axis.Z;
        Vec3 base = player.position().add(forward.scale(4.5D));

        // A short fallen trunk across the view, the middle log full of sap
        for (int i = -1; i <= 1; i++) {
            BlockPos pos = onGround(level, base.add(right.scale(i)));
            BlockState log = i == 0
                    ? SapLogBlock.lying(OtherSide.SAP_LOG.get().defaultBlockState(), across, true)
                    : Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, across);
            place(level, pos, log);
        }
        // Mystic Cauldron filled with sap, to the right
        cauldron = onGround(level, player.position().add(forward.scale(3.0D)).add(right.scale(1.6D)));
        place(level, cauldron,
                OtherSide.MYSTIC_CAULDRON.get().defaultBlockState().setValue(MysticCauldronBlock.STAGE, MysticCauldronBlock.SAP));

        // Butterflies of every colour at eye level, frozen in place so they stay in the shot
        for (int i = 0; i < ButterflyEntity.VARIANTS; i++) {
            ButterflyEntity butterfly = OtherSide.BUTTERFLY.get().create(level);
            Vec3 at = player.position().add(forward.scale(2.4D)).add(right.scale(-1.4D + i * 0.9D)).add(0.0D, 1.5D + (i % 2) * 0.35D, 0.0D);
            butterfly.moveTo(at.x, at.y, at.z, player.getYRot() + 180.0F + i * 25.0F, 0.0F);
            butterfly.setVariant(i);
            butterfly.setNoAi(true);
            butterfly.setNoGravity(true);
            level.addFreshEntity(butterfly);
            SPAWNED.add(butterfly);
        }
        // The fairy, hovering in front of the player
        fairy = OtherSide.FAIRY_ENTITY.get().create(level);
        Vec3 at = player.position().add(forward.scale(2.8D)).add(right.scale(-0.4D)).add(0.0D, 1.2D, 0.0D);
        fairy.moveTo(at.x, at.y, at.z, player.getYRot() + 180.0F, 0.0F);
        fairy.tame(player);
        fairy.setNoAi(true);
        level.addFreshEntity(fairy);
        SPAWNED.add(fairy);
        OtherSide.LOGGER.info("[showcase demo] scene built");
    }

    /** Stands next to the cauldron looking down into it. */
    private static void lookIntoCauldron(ServerPlayer player) {
        if (player == null || cauldron == null) {
            return;
        }
        Vec3 top = Vec3.atCenterOf(cauldron).add(0.0D, 0.5D, 0.0D);
        Vec3 eye = top.add(1.2D, 1.1D, 0.0D);
        Vec3 d = top.subtract(eye);
        float yaw = (float) (Math.atan2(d.z, d.x) * 180.0D / Math.PI) - 90.0F;
        float pitch = (float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0D / Math.PI);
        player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static void fly(ServerPlayer player) {
        if (player == null || fairy == null) {
            return;
        }
        fairy.setNoAi(false);
        com.marco.otherside.accessory.FairyFlight.allowFlight(player);
        player.teleportTo(player.getX(), player.getY() + 3.0D, player.getZ());
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        OtherSide.LOGGER.info("[showcase demo] flying={} mayFly={}", player.getAbilities().flying, player.mayFly());
    }

    private static void restore() {
        for (Entity entity : SPAWNED) {
            entity.discard();
        }
        SPAWNED.clear();
        Minecraft mc = Minecraft.getInstance();
        ServerLevel level = mc.getSingleplayerServer().overworld();
        ORIGINAL.forEach((pos, state) -> level.setBlock(pos, state, 3));
        ORIGINAL.clear();
        for (ServerPlayer player : level.players()) {
            BlockPos feet = onGround(level, player.position());
            player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D, player.getYRot(), 0.0F);
        }
        OtherSide.LOGGER.info("[showcase demo] world restored");
    }

    private static BlockPos onGround(ServerLevel level, Vec3 at) {
        int x = (int) Math.floor(at.x);
        int z = (int) Math.floor(at.z);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        ORIGINAL.putIfAbsent(pos, level.getBlockState(pos));
        level.setBlock(pos, state, 3);
    }
}
