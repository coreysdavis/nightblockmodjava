package dev.nightblock;

import com.mojang.blaze3d.audio.OggAudioStream;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.util.Mth;

import javax.sound.sampled.AudioFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * A piece in two files, as one sound that never ends: the intro once, then the loop over and over. The game hears one
 * stream, so nothing is started or stopped at a join and the samples run straight on. The files are packed apart, so the
 * wave can still be a hair off where they meet: that step slides away over 5 ms. Both files must be of one format
 * (tools/make_music_cast.py checks). Client only.
 */
final class IntroLoopStream implements AudioStream {
    private final byte[] loop;
    private AudioStream now;
    /** The last two samples of each side so far: where the wave was heading. */
    private final int[] last, before;

    IntroLoopStream(byte[] intro, byte[] loop) throws IOException {
        this.loop = loop;
        this.now = open(intro);
        this.last = new int[now.getFormat().getChannels()];
        this.before = new int[last.length];
    }

    private static AudioStream open(byte[] ogg) throws IOException {
        return new OggAudioStream(new ByteArrayInputStream(ogg));
    }

    @Override
    public AudioFormat getFormat() {
        return now.getFormat();
    }

    @Override
    public ByteBuffer read(int size) throws IOException {
        ByteBuffer out = now.read(size);
        if (out.hasRemaining()) {
            remember(out);
            return out;
        }
        // Open the next before closing this one: if it cannot be opened, close() must not free this one twice.
        AudioStream next = open(loop);
        now.close();
        now = next;
        out = now.read(size);
        join(out);
        remember(out);
        return out;
    }

    /** The samples are 16 bit, one for each side in turn (OggAudioStream). */
    private void remember(ByteBuffer out) {
        int sides = last.length, end = out.limit() / 2;
        for (int c = 0; c < sides && end >= 2 * sides; c++) {
            last[c] = out.getShort((end - sides + c) * 2);
            before[c] = out.getShort((end - 2 * sides + c) * 2);
        }
    }

    private void join(ByteBuffer out) {
        int sides = last.length, over = Math.min((int) (now.getFormat().getSampleRate() / 200), out.limit() / 2 / sides);
        for (int c = 0; c < sides && over > 0; c++) {
            int step = 2 * last[c] - before[c] - out.getShort(c * 2);
            for (int i = 0; i < over; i++) {
                int at = (i * sides + c) * 2;
                out.putShort(at, (short) Mth.clamp(out.getShort(at) + Math.round(step * (1 - i / (float) over)), Short.MIN_VALUE, Short.MAX_VALUE));
            }
        }
    }

    @Override
    public void close() throws IOException {
        now.close();
    }
}
