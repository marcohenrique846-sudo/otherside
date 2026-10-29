package com.marco.otherside.client.sound;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * A boss theme: intro then seamless loop, with volume fades driven by {@link BossMusicController}.
 * Plays on the MUSIC channel, so the music volume slider applies.
 */
public class BossMusicInstance extends AbstractTickableSoundInstance {

    public static final int FADE_IN_TICKS = 40;
    public static final int FADE_OUT_TICKS = 60;
    private static final float MAX_VOLUME = 1.0F;

    private final BossTheme theme;
    /** 0..1 fade position. */
    private float level;
    private boolean fadingOut;
    /** Ticks it has played (its sound engine ticks it only while playing and not paused). */
    private int played;

    public BossMusicInstance(BossTheme theme) {
        super(theme.event.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.theme = theme;
        this.looping = false; // the stream itself loops
        this.delay = 0;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
        this.volume = 0.0F;
    }

    public BossTheme theme() {
        return this.theme;
    }

    public void fadeIn() {
        this.fadingOut = false;
    }

    public void fadeOut() {
        this.fadingOut = true;
    }

    public boolean isFadingOut() {
        return this.fadingOut;
    }

    /** How far into the music it is, in seconds. */
    public float seconds(float partialTick) {
        return (this.played + partialTick) / 20.0F;
    }

    @Override
    public void tick() {
        this.played++;
        if (this.fadingOut) {
            this.level -= 1.0F / FADE_OUT_TICKS;
            if (this.level <= 0.0F) {
                this.level = 0.0F;
                this.stop();
            }
        } else if (this.level < 1.0F) {
            this.level = Math.min(1.0F, this.level + 1.0F / FADE_IN_TICKS);
        }
        // Smoothstep so the fades start and end gently
        float eased = this.level * this.level * (3.0F - 2.0F * this.level);
        this.volume = Mth.clamp(eased * MAX_VOLUME, 0.0F, 1.0F);
    }

    /** Called by the controller to cut the music immediately (world unload, dimension change). */
    public void stopNow() {
        this.stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return true;
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        return CompletableFuture.supplyAsync(() -> {
            ResourceManager resources = Minecraft.getInstance().getResourceManager();
            InputStream intro = null;
            try {
                intro = resources.open(this.theme.intro);
                return new IntroLoopAudioStream(intro, resources.open(this.theme.loop));
            } catch (IOException e) {
                if (intro != null) {
                    try {
                        intro.close();
                    } catch (IOException ignored) {
                    }
                }
                throw new CompletionException(e);
            }
        }, Util.backgroundExecutor());
    }
}
