package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;

/**
 * Saf's voice: each of her lines read aloud (made with Fish Audio by {@code tools/saf_voice.py}, sound events
 * {@code voice.saf.<lang>.<group>.<id>}, in the game's language or else English). One line at a time: a new line, or
 * the player skipping the one being typed, cuts off what she was saying. Lines not voiced yet just stay silent.
 */
public final class SafVoice {

    /** Her lines in her castle and arena ({@code SafDialogue}). */
    public static final String CASTLE = "castle";
    /** Her lines on the Computer ({@code SafPc}). */
    public static final String PC = "pc";
    /** Her lines in a Holographic Projector ({@code SafHoloDialogue}), in her own new voice. */
    public static final String HOLO = "holo";

    @Nullable
    private static SoundInstance playing;

    private SafVoice() {
    }

    public static ResourceLocation event(String lang, String group, String id) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "voice.saf." + lang + "." + group + "." + id);
    }

    /** Says this line, cutting off the one before. */
    public static void play(String group, String id) {
        stop();
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation sound = event(mc.options.languageCode, group, id);
        if (mc.getSoundManager().getSoundEvent(sound) == null) {
            sound = event("en_us", group, id);
            if (mc.getSoundManager().getSoundEvent(sound) == null) {
                return;
            }
        }
        playing = new SimpleSoundInstance(sound, SoundSource.VOICE, 1.0F, 1.0F, RandomSource.create(), false, 0,
                SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true);
        mc.getSoundManager().play(playing);
    }

    /** Stops her mid-sentence. */
    public static void stop() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
    }

    /** Whether she is still saying a line (the typing blips keep quiet meanwhile, and her panels wait for her). */
    public static boolean speaking() {
        if (playing != null && !Minecraft.getInstance().getSoundManager().isActive(playing)) {
            playing = null;
        }
        return playing != null;
    }
}
