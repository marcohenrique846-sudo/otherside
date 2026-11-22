package com.marco.otherside.client.race;

import com.marco.otherside.race.Race;
import com.marco.otherside.race.RaceSkill;
import com.marco.otherside.race.Races;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/** The client side of the races: the player's race as the server told it, and the bat form's key (B). */
public final class RaceClient {

    public static final KeyMapping BAT_KEY = new KeyMapping("key.otherside.bat_form", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.otherside");

    @Nullable
    private static Races.Sync state;
    /** When the race last changed or a gift was unlocked (the Race tab bursts and glows). */
    static long changedAt;
    static int lastLearned = -1;
    static int lastRace = -1;

    private RaceClient() {
    }

    public static void init() {
        Races.clientSync = sync -> {
            if (state != null && (sync.race() != state.race() || sync.learned() != state.learned())) {
                changedAt = net.minecraft.Util.getMillis();
                lastLearned = sync.learned() & ~state.learned();
                lastRace = state.race();
            }
            state = sync;
        };
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(BAT_KEY);
    }

    @Nullable
    public static Races.Sync state() {
        return state;
    }

    public static Race race() {
        return state == null ? Race.HUMAN : state.raceType();
    }

    public static boolean has(RaceSkill skill) {
        return state != null && state.has(skill);
    }

    public static void learn(RaceSkill skill) {
        PacketDistributor.sendToServer(new Races.Action(Races.Action.LEARN, skill.ordinal()));
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            state = null;
            return;
        }
        while (BAT_KEY.consumeClick()) {
            if (race() == Race.VAMPIRE) {
                PacketDistributor.sendToServer(new Races.Action(Races.Action.BAT, 0));
            } else if (race() == Race.CYBER) {
                com.marco.otherside.client.cyber.CyberClient.accelerate();
            }
        }
    }
}
