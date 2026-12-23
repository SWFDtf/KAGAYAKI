package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den bit-gepackten Speedrun-Replay-Kompressor ({@code #1198}).
 */
class ReplayCompressorTest {

    private static final int FRAMES = 60 * 60 * 60;

    @Test
    void sixtyMinuteSessionAt60FpsCompressesBelow150KbLosslessly() {
        Random random = new Random(11);
        long[] masks = new long[FRAMES];
        long current = 0;
        int nextChange = 0;
        for (int f = 0; f < FRAMES; f++) {
            if (f == nextChange) {
                current = random.nextInt(1 << 12);
                nextChange = f + 10 + random.nextInt(41);
            }
            masks[f] = current;
        }

        byte[] compressed = ReplayCompressor.encode(masks);
        assertTrue(compressed.length < 150 * 1024, "komprimiert " + compressed.length + " Bytes");
        assertArrayEquals(masks, ReplayCompressor.decode(compressed));
    }

    @Test
    void fullSixtyFourBitMasksAndEmptyInputRoundTrip() {
        long[] masks = {0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 0x0123_4567_89AB_CDEFL, 0L, 0L};
        assertArrayEquals(masks, ReplayCompressor.decode(ReplayCompressor.encode(masks)));
        assertArrayEquals(new long[0], ReplayCompressor.decode(ReplayCompressor.encode(new long[0])));
    }
}
