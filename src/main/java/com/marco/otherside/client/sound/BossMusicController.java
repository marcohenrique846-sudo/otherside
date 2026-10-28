package com.marco.otherside.client.sound;

import com.marco.otherside.entity.AgentB75Entity;
import com.marco.otherside.entity.AncientBladeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

import javax.annotation.Nullable;

/**
 * Plays the theme of the closest boss fighting near the player (awake, not resting, not dying) and fades it out when the boss is defeated, rests again or the player walks away.
 * Vanilla background music is held back while the theme plays.
 */
public final class BossMusicController {

    /** Players within this distance of an awake blade hear the theme. */
    private static final double RANGE = 48.0D;
    private static final int SCAN_INTERVAL = 10;
    /** Silence kept after the theme fades out before vanilla music may come back. */
    private static final int QUIET_AFTER = 600;

    @Nullable
    private static BossMusicInstance music;
    private static int scanTimer;
    private static int quietTicks;

    private BossMusicController() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (music != null) {
                music.stopNow();
                music = null;
            }
            return;
        }
        if (music != null && (music.isStopped() || !mc.getSoundManager().isActive(music))) {
            music = null; // finished fading out, or the sound engine could not play it
            quietTicks = QUIET_AFTER;
        }
        if (quietTicks > 0) {
            quietTicks--;
        }
        if (++scanTimer < SCAN_INTERVAL) {
            return;
        }
        scanTimer = 0;

        BossTheme wanted = nearestFightTheme(mc);
        if (music != null && (wanted == null || wanted != music.theme())) {
            music.fadeOut(); // fight over (or another boss took over): fade, the new theme starts once this one is gone
        } else if (music != null) {
            music.fadeIn();
        } else if (wanted != null) {
            music = new BossMusicInstance(wanted);
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(music);
        }
    }

    /** Whether a boss theme is playing (or fading out). */
    public static boolean isPlaying() {
        return music != null && !music.isStopped();
    }

    public static void onSelectMusic(SelectMusicEvent event) {
        if ((music != null && !music.isStopped()) || quietTicks > 0) {
            event.setMusic(null);
        }
    }

    /** Theme of the closest boss fighting near the player, or null. */
    @Nullable
    private static BossTheme nearestFightTheme(Minecraft mc) {
        AABB area = mc.player.getBoundingBox().inflate(RANGE);
        BossTheme theme = null;
        double best = Double.MAX_VALUE;
        for (AncientBladeEntity blade : mc.level.getEntitiesOfClass(AncientBladeEntity.class, area, BossMusicController::isFighting)) {
            double d = blade.distanceToSqr(mc.player);
            if (d < best) {
                best = d;
                theme = BossTheme.ANCIENT_BLADE;
            }
        }
        for (AgentB75Entity agent : mc.level.getEntitiesOfClass(AgentB75Entity.class, area, BossMusicController::isFighting)) {
            double d = agent.distanceToSqr(mc.player);
            if (d < best) {
                best = d;
                theme = BossTheme.AGENT_B75;
            }
        }
        for (com.marco.otherside.entity.SafCoreEntity saf : mc.level.getEntitiesOfClass(com.marco.otherside.entity.SafCoreEntity.class, area,
                com.marco.otherside.entity.SafCoreEntity::isFighting)) {
            // Saf's fight borrows the B-75's electronic theme
            double d = saf.distanceToSqr(mc.player);
            if (d < best && saf.isInside(mc.player)) {
                best = d;
                theme = BossTheme.AGENT_B75;
            }
        }
        return theme;
    }

    public static boolean isFighting(AncientBladeEntity blade) {
        int state = blade.getAttackState();
        return blade.isAlive() && blade.deathTime == 0
                && state != AncientBladeEntity.STATE_DORMANT && state != AncientBladeEntity.STATE_RETURNING;
    }

    public static boolean isFighting(AgentB75Entity agent) {
        int state = agent.getAttackState();
        return agent.isAlive() && state != AgentB75Entity.STATE_DORMANT && state != AgentB75Entity.STATE_DYING;
    }
}
