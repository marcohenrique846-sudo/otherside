package com.marco.otherside.client.sound;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.SpiritDimension;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * The Spirit Dimension's music ("endless dream"): in the dimension the game's own music picks it instead of the
 * overworld's, with the usual quiet between plays (on the music channel, so the slider applies). A boss theme or Saf's
 * castle music still take precedence (they clear the music themselves).
 */
public final class SpiritMusic {

    /** The quiet between two plays, in ticks: 30 s to 2 min. */
    private static final int MIN_DELAY = 600;
    private static final int MAX_DELAY = 2400;

    private static Music music;

    private SpiritMusic() {
    }

    public static boolean wanted(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == SpiritDimension.SPIRIT;
    }

    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!wanted(mc) || BossMusicController.isPlaying() || SafMusic.isPlaying()) {
            return;
        }
        if (music == null) {
            music = new Music(OtherSide.SPIRIT_MUSIC, MIN_DELAY, MAX_DELAY, true);
        }
        event.setMusic(music);
    }
}
