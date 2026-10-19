package com.marco.otherside.client.sound;

import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.LoopingAudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * Plays an intro once and then a loop forever, sample-accurate: the decoder hands the sound engine the
 * last intro samples and the first loop samples back to back, so there is no gap between the two files.
 * The loop file is cut so that its end continues into its start (see changelog 1.8.0).
 */
public class IntroLoopAudioStream implements AudioStream {

    private final AudioStream intro;
    private final AudioStream loop;
    private boolean introDone;

    public IntroLoopAudioStream(InputStream introData, InputStream loopData) throws IOException {
        this.intro = new JOrbisAudioStream(introData);
        this.loop = new LoopingAudioStream(JOrbisAudioStream::new, loopData);
    }

    @Override
    public AudioFormat getFormat() {
        return this.intro.getFormat();
    }

    @Override
    public ByteBuffer read(int size) throws IOException {
        if (!this.introDone) {
            ByteBuffer buffer = this.intro.read(size);
            if (buffer.hasRemaining()) {
                return buffer;
            }
            this.introDone = true;
            this.intro.close();
        }
        return this.loop.read(size);
    }

    @Override
    public void close() throws IOException {
        if (!this.introDone) {
            this.intro.close();
        }
        this.loop.close();
    }
}
