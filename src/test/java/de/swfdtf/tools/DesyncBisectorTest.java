package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(120)
class DesyncBisectorTest {

    private static final int TICKS = 100_000;

    /**
     * Replay mit Zustand aus fortgeschriebenen Werten und einem Scratch-Feld, das jeder Tick überschreibt: Ein dort
     * gekipptes Bit verschwindet im Folgetick wieder (Zustand konvergiert).
     */
    private static DesyncBisector.ChecksumLog replay(int flipTick) {
        DesyncBisector.ChecksumLog log = new DesyncBisector.ChecksumLog();
        long position = 17;
        long velocity = 3;
        Random inputs = new Random(42);
        for (int tick = 0; tick < TICKS; tick++) {
            long scratch = inputs.nextInt(1 << 20);
            velocity = (velocity + scratch) % 1009;
            position += velocity;
            if (tick == flipTick) {
                scratch ^= 1L;
            }
            log.append(31 * (31 * position + velocity) + scratch);
        }
        return log;
    }

    @Test
    void locatesInjectedSingleBitInAtMostSeventeenSteps() {
        DesyncBisector.ChecksumLog reference = replay(-1);
        List<Integer> flips = new ArrayList<>(List.of(0, 1, 49_999, 50_000, 65_535, 65_536, 99_998, 99_999));
        Random random = new Random(7);
        for (int i = 0; i < 40; i++) {
            flips.add(random.nextInt(TICKS));
        }
        int maxSteps = 0;
        for (int flip : flips) {
            DesyncBisector.ChecksumLog broken = replay(flip);
            assertNotEquals(reference.checksum(TICKS - 1), broken.checksum(TICKS - 1), "End-Hash muss abweichen");
            DesyncBisector.Result result = DesyncBisector.bisect(reference, broken);
            assertEquals(OptionalLong.of(flip), result.firstDivergentTick());
            assertTrue(result.steps() <= 17, "Schritte: " + result.steps());
            maxSteps = Math.max(maxSteps, result.steps());
        }
        System.out.println("DesyncBisector max. Prüfschritte bei 100.000 Ticks: " + maxSteps);
    }

    @Test
    void identicalShorterAndStoredLogs() throws IOException {
        DesyncBisector.ChecksumLog reference = replay(-1);
        assertEquals(OptionalLong.empty(), DesyncBisector.bisect(reference, replay(-1)).firstDivergentTick());

        ByteArrayOutputStream stored = new ByteArrayOutputStream();
        replay(1234).writeTo(stored);
        DesyncBisector.ChecksumLog loaded =
                DesyncBisector.ChecksumLog.readFrom(new ByteArrayInputStream(stored.toByteArray()));
        assertEquals(TICKS, loaded.size());
        assertEquals(OptionalLong.of(1234), DesyncBisector.bisect(reference, loaded).firstDivergentTick());

        DesyncBisector.ChecksumLog shorter = new DesyncBisector.ChecksumLog();
        shorter.append(1);
        DesyncBisector.ChecksumLog longer = new DesyncBisector.ChecksumLog();
        longer.append(1);
        longer.append(2);
        assertEquals(OptionalLong.of(1), DesyncBisector.bisect(shorter, longer).firstDivergentTick());

        byte[] truncated = java.util.Arrays.copyOf(stored.toByteArray(), 100);
        assertThrows(IOException.class,
                () -> DesyncBisector.ChecksumLog.readFrom(new ByteArrayInputStream(truncated)));
        byte[] huge = {0x56, 0x43, 0x4B, 0x4C, 0x7F, -1, -1, -1};
        assertThrows(IOException.class, () -> DesyncBisector.ChecksumLog.readFrom(new ByteArrayInputStream(huge)));
    }
}
