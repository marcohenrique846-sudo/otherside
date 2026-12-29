package com.marco.otherside.client.race;

import com.marco.otherside.race.Race;
import com.marco.otherside.race.Races;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** The client side of the races: the player's race as the server told it, and the cyber-human's accelerator key (B). */
public final class RaceClient {

    public static final KeyMapping POWER_KEY = new KeyMapping("key.otherside.accelerator", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.otherside");

    private static Race race = Race.HUMAN;

    private RaceClient() {
    }

    public static void init() {
        Races.clientSync = sync -> race = sync.raceType();
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(POWER_KEY);
    }

    public static Race race() {
        return race;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            race = Race.HUMAN;
            return;
        }
        while (POWER_KEY.consumeClick()) {
            if (race == Race.CYBER) {
                com.marco.otherside.client.cyber.CyberClient.accelerate();
            }
        }
    }
}
