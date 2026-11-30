package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 23 ({@code #1225}): Time-Travel-Ringpuffer mit strukturellen Deltas.
 */
class TimeTravelSnapshotRingTest {

    private static final int STEPS = 10_000;
    private static final long LIMIT_BYTES = 64L * 1024 * 1024;

    @Test
    void tenThousandStepsBackAndForthStayBelow64MbAndAreDeterministic() {
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        long before = usedHeapAfterGc(memory);

        TimeTravelSnapshotRing ring = new TimeTravelSnapshotRing(STEPS);
        long[] hashes = new long[STEPS + 1];
        Map<Integer, TimeTravelSnapshotRing.Snapshot> checkpoints = new HashMap<>();
        hashes[0] = ring.stateHash();
        checkpoints.put(0, ring.snapshot());
        SplittableRandom rnd = new SplittableRandom(1225);
        for (int i = 1; i <= STEPS; i++) {
            int n = i;
            ring.recordStep("kapitel1.vjava:" + (n % 500), m -> executeStatement(m, n, rnd));
            hashes[i] = ring.stateHash();
            if (i % 1_000 == 0) {
                checkpoints.put(i, ring.snapshot());
            }
        }
        long after = usedHeapAfterGc(memory);
        long retainedHeap = after - before;
        long estimate = ring.estimatedRetainedBytes();
        System.out.println("#1225 Ring-Heap: geschätzt " + estimate + " B, gemessen " + retainedHeap + " B");
        assertTrue(estimate < LIMIT_BYTES, "geschätzter Ring-Heap " + estimate + " B");
        assertTrue(retainedHeap < LIMIT_BYTES, "gemessener Heap-Zuwachs " + retainedHeap + " B");

        for (int i = STEPS; i > 0; i--) {
            assertTrue(ring.stepBack());
            assertEquals(hashes[i - 1], ring.stateHash(), "Rückwärts bei Schritt " + (i - 1));
            TimeTravelSnapshotRing.Snapshot cp = checkpoints.get(i - 1);
            if (cp != null) {
                assertEquals(cp, ring.snapshot());
            }
        }
        assertFalse(ring.stepBack());
        assertEquals(0, ring.position());
        for (int i = 1; i <= STEPS; i++) {
            assertTrue(ring.stepForward());
            assertEquals(hashes[i], ring.stateHash(), "Vorwärts bei Schritt " + i);
            TimeTravelSnapshotRing.Snapshot cp = checkpoints.get(i);
            if (cp != null) {
                assertEquals(cp, ring.snapshot());
            }
        }
        assertFalse(ring.stepForward());
        assertEquals("kapitel1.vjava:0", ring.currentStatement());
    }

    @Test
    void ringEvictsOldestDeltaAndNewStepDiscardsFuture() {
        TimeTravelSnapshotRing ring = new TimeTravelSnapshotRing(3);
        for (int i = 1; i <= 5; i++) {
            int v = i;
            ring.recordStep("s" + i, m -> m.set("x", v));
        }
        assertEquals(3, ring.retainedSteps());
        assertTrue(ring.stepBack());
        assertTrue(ring.stepBack());
        assertTrue(ring.stepBack());
        assertFalse(ring.stepBack(), "älteste Deltas sind verdrängt");
        assertEquals(2, ring.snapshot().variables().get("x"));
        assertTrue(ring.stepForward());
        ring.recordStep("neu", m -> {
            m.set("x", 3);
            m.set("y", "gleich");
            m.set("y", null);
        });
        assertFalse(ring.stepForward(), "Zukunft verworfen");
        assertEquals(2, ring.retainedSteps());
        assertNull(ring.snapshot().variables().get("y"));
        TimeTravelSnapshotRing.Snapshot noOp = ring.snapshot();
        ring.recordStep("noop", m -> m.set("x", 3));
        assertEquals(noOp.stateHash(), ring.stateHash());
        assertThrows(IllegalStateException.class,
                () -> ring.recordStep("pop", TimeTravelSnapshotRing.StepMutator::popFrame));
    }

    private static void executeStatement(TimeTravelSnapshotRing.StepMutator m, int n, SplittableRandom rnd) {
        m.set("affection_" + rnd.nextInt(16), rnd.nextInt(100));
        m.set("line", n);
        if (n % 3 == 0) {
            m.set("speaker", n % 2 == 0 ? "Schneewittchen" : "Königin");
        }
        if (n % 50 == 0) {
            m.set("flag_" + (n % 7), null);
        } else if (n % 7 == 0) {
            m.set("flag_" + (n % 7), Boolean.TRUE);
        }
        if (n % 40 == 10) {
            m.pushFrame(new TimeTravelSnapshotRing.CallFrame("szene_" + n, n % 13));
        } else if (n % 40 == 30) {
            m.popFrame();
        }
        m.setTransform("sprite_" + (n % 4), new TimeTravelSnapshotRing.StageTransform(
                n % 1920, (n * 7) % 1080, 1.0f, 1.0f, n % 360, 1.0f));
    }

    private static long usedHeapAfterGc(MemoryMXBean memory) {
        for (int i = 0; i < 3; i++) {
            System.gc();
        }
        return memory.getHeapMemoryUsage().getUsed();
    }
}
