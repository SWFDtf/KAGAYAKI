package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Desync-Erkennung bei unkontrollierter Nichtdeterminismus-Quelle ({@code #1201}).
 */
class DesyncNanoTimeTest {

    private static final int TICKS = 2_000;
    private static final long INJECT_AT = 731;

    /** Ein Simulationsschritt; optional mit injizierter {@code System.nanoTime()}-Abhängigkeit. */
    private static long step(long state, long tick, boolean injected) {
        long next = state * 6364136223846793005L + tick;
        if (injected && tick == INJECT_AT) {
            next ^= System.nanoTime() | 1L;
        }
        return next;
    }

    private static long hash(long state) {
        return new SplitMix64(state).nextLong();
    }

    private static List<DesyncDetector.Checksum> run(boolean injected, DesyncDetector detector) {
        List<DesyncDetector.Checksum> checksums = new ArrayList<>();
        long state = 1;
        for (long tick = 0; tick < TICKS; tick++) {
            state = step(state, tick, injected);
            detector.recordLocal(tick, hash(state)).ifPresent(checksums::add);
        }
        return checksums;
    }

    @Test
    void injectedNanoTimeDependencyIsReportedAtExactDesyncTick() {
        DesyncDetector reference = new DesyncDetector(1, TICKS);
        List<DesyncDetector.Checksum> referenceChecksums = run(false, reference);

        DesyncDetector observer = new DesyncDetector(1, TICKS);
        for (DesyncDetector.Checksum c : referenceChecksums) {
            observer.receive("reference", c);
        }
        List<DesyncDetector.Checksum> observed = run(true, observer);

        assertEquals(TICKS, observed.size());
        List<DesyncDetector.Desync> desyncs = observer.desyncs();
        assertEquals(1, desyncs.size());
        assertEquals("reference", desyncs.get(0).peer());
        assertEquals(INJECT_AT, desyncs.get(0).checkpointTick());
        assertEquals(INJECT_AT - 1, desyncs.get(0).lastAgreedTick());
    }

    @Test
    void deterministicRunsNeverReportDesync() {
        DesyncDetector reference = new DesyncDetector(1, TICKS);
        List<DesyncDetector.Checksum> referenceChecksums = run(false, reference);
        DesyncDetector observer = new DesyncDetector(1, TICKS);
        for (DesyncDetector.Checksum c : referenceChecksums) {
            observer.receive("reference", c);
        }
        run(false, observer);
        assertTrue(observer.firstDivergentTick().isEmpty());
    }
}
