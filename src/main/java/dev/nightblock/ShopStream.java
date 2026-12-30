package dev.nightblock;

import com.mojang.blaze3d.audio.OggAudioStream;
import net.minecraft.client.sounds.AudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * A shop's tune, going round for ever, that can come in where another version of the same tune is: all versions of one are as
 * long as each other, so one clock serves them. The clock is read as the first of the sound is asked for, just before it is
 * heard. The whole tune is unpacked first (2 MB, for the one or two that sound at a time). Client only.
 */
final class ShopStream implements AudioStream {
    /** When the tune that is going round now was at its beginning (System.nanoTime), and since when the game is paused, or 0. */
    private static volatile long began;
    private static long paused;

    private final AudioFormat format;
    private final byte[] wave;
    private final boolean join;
    private int at = -1;
    /** Bytes given out so far, and where in the tune the first of them was. */
    private long given;
    private int first;
    /** The one that came in last: the clock follows it. */
    private static volatile ShopStream leads;
    /** The game keeps this many pieces waiting to be played (Channel), and looks for played ones every tick. */
    private static final int WAITING = 4;
    private static final double TICK = 0.06;

    /** join: come in where the tune is now; otherwise this is its beginning. */
    ShopStream(InputStream ogg, boolean join) throws IOException {
        this.join = join;
        try (OggAudioStream in = new OggAudioStream(ogg)) {
            format = in.getFormat();
            ByteBuffer all = in.readAll();
            wave = new byte[all.remaining() / format.getFrameSize() * format.getFrameSize()];
            all.get(wave);
        }
        if (wave.length == 0) throw new IOException("nothing in it");
    }

    /** Every frame: a paused game holds its sounds, so the clock waits as well. */
    static void clock(boolean pause) {
        if (pause && paused == 0) paused = System.nanoTime();
        else if (!pause && paused != 0) {
            began += System.nanoTime() - paused;
            paused = 0;
        }
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public ByteBuffer read(int size) {
        if (at < 0) {
            if (!join) began = System.nanoTime();
            long frames = wave.length / format.getFrameSize();
            at = (int) (Math.floorMod((long) ((System.nanoTime() - began) / 1e9 * format.getFrameRate()), frames) * format.getFrameSize());
            first = at;
            leads = this;
        } else if (leads == this) follow(size);
        ByteBuffer out = ByteBuffer.allocateDirect(size / format.getFrameSize() * format.getFrameSize()).order(java.nio.ByteOrder.nativeOrder());
        while (out.hasRemaining()) {
            int n = Math.min(out.remaining(), wave.length - at);
            out.put(wave, at, n);
            at = (at + n) % wave.length;
            given += n;
        }
        return out.flip();
    }

    /**
     * Another piece is asked for when one has been played to its end, a tick ago at most. So the clock can be held to what is
     * really heard, whatever stopped or delayed the sound in between.
     */
    private void follow(int size) {
        long heard = given - (WAITING - 1L) * size;
        if (heard < size) return;
        double rate = format.getFrameRate() * format.getFrameSize(), round = wave.length / rate;
        double late = (System.nanoTime() - began) / 1e9 - (first + heard) / rate;      // 0 to a tick, if the clock is right
        late -= Math.rint(late / round) * round;
        if (late < 0) began += (long) (late * 1e9);
        else if (late > TICK) began += (long) ((late - TICK / 2) * 1e9);
    }

    @Override
    public void close() {
    }
}
