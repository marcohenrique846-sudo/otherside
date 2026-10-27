package com.marco.otherside.client.sound;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.SafChat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

import javax.annotation.Nullable;

/**
 * The music of Saf's castle (a cozy lounge jazz): it fades in while the player is inside a castle whose Saf is loaded
 * and fades out when they leave. Vanilla music is held back meanwhile; a boss theme playing takes precedence.
 */
public final class SafMusic {

    private static final int SCAN_INTERVAL = 10;
    private static final int FADE_IN_TICKS = 40;
    private static final int FADE_OUT_TICKS = 60;

    @Nullable
    private static Track track;
    private static int scanTimer;

    private SafMusic() {
    }

    public static boolean isPlaying() {
        return track != null && !track.isStopped();
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (track != null) {
                track.stopNow();
                track = null;
            }
            return;
        }
        if (track != null && (track.isStopped() || !mc.getSoundManager().isActive(track))) {
            track = null;
        }
        if (++scanTimer < SCAN_INTERVAL) {
            return;
        }
        scanTimer = 0;
        boolean wanted = SafChat.castleAround(mc) != null && !BossMusicController.isPlaying();
        if (track != null) {
            track.fadingOut = !wanted;
        } else if (wanted) {
            track = new Track();
            mc.getMusicManager().stopPlaying();
            mc.getSoundManager().play(track);
        }
    }

    public static void onSelectMusic(SelectMusicEvent event) {
        if (isPlaying()) {
            event.setMusic(null);
        }
    }

    /** The castle's song, looping, on the music channel (the music slider applies). */
    private static final class Track extends AbstractTickableSoundInstance {

        private float level;
        private boolean fadingOut;

        Track() {
            super(OtherSide.SAF_CASTLE_MUSIC.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.0F;
        }

        @Override
        public void tick() {
            if (this.fadingOut) {
                this.level -= 1.0F / FADE_OUT_TICKS;
                if (this.level <= 0.0F) {
                    this.level = 0.0F;
                    this.stop();
                }
            } else if (this.level < 1.0F) {
                this.level = Math.min(1.0F, this.level + 1.0F / FADE_IN_TICKS);
            }
            this.volume = this.level * this.level * (3.0F - 2.0F * this.level);
        }

        void stopNow() {
            this.stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
