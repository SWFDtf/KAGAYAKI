package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Rollback-kompatiblen Frame mit CRC32 ({@code #1158}).
 */
class FixedStateFrameTest {

    private static final int TICKS = 200;
    private static final int ROLLBACK = 7;

    /** Deterministischer Schritt auf festen Worten: Geschwindigkeit, Position, Coroutinenzähler. */
    private static long[] step(long[] s, long tick) {
        long input = (tick * 31) % 7 - 3;
        long v = s[1] + input;
        long x = s[0] + (v >> 2);
        return new long[] {x, v, s[2] + 1};
    }

    private static List<FixedStateFrame> runFrom(long[] start, long fromTick, long toTick) {
        List<FixedStateFrame> frames = new ArrayList<>();
        long[] s = start;
        for (long t = fromTick; t < toTick; t++) {
            s = step(s, t);
            frames.add(FixedStateFrame.of(t, s));
        }
        return frames;
    }

    @Test
    void rollbackAndResimulationYieldsIdenticalChecksum() {
        List<FixedStateFrame> unbroken = runFrom(new long[] {0, 0, 0}, 0, TICKS);
        FixedStateFrame expected = unbroken.get(TICKS - 1);

        FixedStateFrame rollbackPoint = unbroken.get(TICKS - 1 - ROLLBACK);
        long[] restored = rollbackPoint.words();
        List<FixedStateFrame> resimulated = runFrom(restored, rollbackPoint.tick() + 1, TICKS);
        FixedStateFrame actual = resimulated.get(resimulated.size() - 1);

        assertEquals(expected.crc32(), actual.crc32());
        assertEquals(expected, actual);
        assertEquals(TICKS - 1, actual.tick());
        assertArrayEquals(expected.words(), actual.words());
    }

    @Test
    void corruptedPayloadFailsChecksumVerification() {
        FixedStateFrame frame = FixedStateFrame.of(5, 1L, 2L, 3L);
        assertTrue(frame.isValid());
        byte[] tampered = frame.payload().clone();
        tampered[tampered.length - 1] ^= 0x01;
        assertFalse(new FixedStateFrame(tampered, frame.crc32()).isValid());
    }
}
