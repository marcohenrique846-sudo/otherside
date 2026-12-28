package com.marco.otherside.client.nether;

import com.marco.otherside.nether.ColossalDragonEntity;
import com.marco.otherside.nether.Dragons;
import com.marco.otherside.nether.NetherDragonEntity;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** 1.96.0: riding a colossal dragon, from the client: the jump key to rise, the attack key to breathe, the camera further off. */
public final class DragonClient {

    private static boolean lift;

    private DragonClient() {
    }

    public static void register() {
        Dragons.clientPanel = panel -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(panel.entityId()) instanceof NetherDragonEntity dragon) {
                mc.setScreen(new DragonScreen(dragon, panel.naming()));
            }
        };
        Dragons.clientLift = () -> lift;
        NeoForge.EVENT_BUS.addListener(DragonClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(DragonClient::onAttack);
        NeoForge.EVENT_BUS.addListener(DragonClient::onCameraDistance);
        NeoForge.EVENT_BUS.addListener(DragonClient::onCamera);
    }

    /** The colossal dragon this client's player steers, if any. */
    private static ColossalDragonEntity steered() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof ColossalDragonEntity dragon && dragon.getControllingPassenger() == mc.player ? dragon : null;
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        boolean now = steered() != null && mc.screen == null && mc.options.keyJump.isDown();
        if (now != lift) {
            lift = now;
            if (steered() != null) {
                PacketDistributor.sendToServer(new Dragons.Keys(lift, false));
            }
        }
    }

    private static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && steered() != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new Dragons.Keys(lift, true));
        }
    }

    /** From outside, one looks over the dragon and not into its tail. */
    private static void onCamera(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        var camera = event.getCamera();
        if (mc.player != null && mc.player.getVehicle() instanceof ColossalDragonEntity && camera.isDetached() && camera.getEntity() == mc.player) {
            net.minecraft.world.phys.Vec3 from = camera.getPosition();
            net.minecraft.world.phys.Vec3 to = from.add(0.0D, 3.6D, 0.0D);
            var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
            camera.setPosition(from.add(0.0D, Math.max(0.0D, hit.getLocation().y - from.y - 0.3D), 0.0D));
        }
    }

    private static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof ColossalDragonEntity) {
            event.setDistance(Math.max(event.getDistance(), 14.0F));
        }
    }
}
