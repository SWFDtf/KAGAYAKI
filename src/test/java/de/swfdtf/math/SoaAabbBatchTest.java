package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SoaAabbBatch} ({@code #3649}).
 */
class SoaAabbBatchTest {

    private static final int BODIES = 50_000;
    private static final float DT = 1f / 60f;

    /** AoS-Referenz: ein Objekt pro Körper mit denselben Feldern. */
    private static final class AosBody {
        float x;
        float y;
        float vx;
        float vy;
        float hx;
        float hy;
        float minX;
        float minY;
        float maxX;
        float maxY;

        void update(float dt) {
            x += vx * dt;
            y += vy * dt;
            minX = x - hx;
            minY = y - hy;
            maxX = x + hx;
            maxY = y + hy;
        }

        boolean overlaps(float qMinX, float qMinY, float qMaxX, float qMaxY) {
            return minX <= qMaxX && maxX >= qMinX && minY <= qMaxY && maxY >= qMinY;
        }
    }

    private static AosBody[] populate(SoaAabbBatch soa, long seed) {
        SplittableRandom rnd = new SplittableRandom(seed);
        AosBody[] aos = new AosBody[soa.size()];
        for (int i = 0; i < aos.length; i++) {
            AosBody b = new AosBody();
            b.x = (float) rnd.nextDouble(0, 1000);
            b.y = (float) rnd.nextDouble(0, 1000);
            b.vx = (float) rnd.nextDouble(-50, 50);
            b.vy = (float) rnd.nextDouble(-50, 50);
            b.hx = (float) rnd.nextDouble(0.5, 8);
            b.hy = (float) rnd.nextDouble(0.5, 8);
            b.update(0f);
            aos[i] = b;
            soa.set(i, b.x, b.y, b.vx, b.vy, b.hx, b.hy);
        }
        return aos;
    }

    @Test
    void soaUpdateAndBranchlessOverlapMatchAosReference() {
        SoaAabbBatch soa = new SoaAabbBatch(5000);
        AosBody[] aos = populate(soa, 3649);
        for (int step = 0; step < 20; step++) {
            soa.update(DT, 0, soa.size());
            for (AosBody b : aos) {
                b.update(DT);
            }
        }
        for (int i = 0; i < aos.length; i++) {
            assertEquals(aos[i].minX, soa.minX(i));
            assertEquals(aos[i].minY, soa.minY(i));
            assertEquals(aos[i].maxX, soa.maxX(i));
            assertEquals(aos[i].maxY, soa.maxY(i));
        }
        byte[] mask = new byte[soa.size()];
        int hits = soa.overlapQuery(200f, 300f, 450f, 520f, mask);
        int expected = 0;
        for (int i = 0; i < aos.length; i++) {
            boolean o = aos[i].overlaps(200f, 300f, 450f, 520f);
            expected += o ? 1 : 0;
            assertEquals(o ? 1 : 0, mask[i], "body " + i);
        }
        assertEquals(expected, hits);
        assertTrue(hits > 0);
    }

    /**
     * Akzeptanz {@code #3649}: AABB-Update von 50 000 Körpern im SoA-Layout mit mindestens 2,5× höherem Durchsatz als
     * mit AoS-Objekten. Gemessen mit dem projektinternen best-of-N-Harness {@link MathBench} (JMH wäre eine neue
     * Abhängigkeit); harte Grenze nur auf ruhiger Maschine.
     */
    @Test
    void soaAabbUpdateOfFiftyThousandBodiesHasAtLeastTwoPointFiveTimesAosThroughput() {
        SoaAabbBatch soa = new SoaAabbBatch(BODIES);
        AosBody[] aos = populate(soa, 50_000);
        long aosNanos = MathBench.bestOfNanos(2000, 2000, () -> {
            for (AosBody b : aos) {
                b.update(DT);
            }
        });
        long soaNanos = MathBench.bestOfNanos(2000, 2000, () -> soa.update(DT, 0, BODIES));
        double ratio = (double) aosNanos / soaNanos;
        System.out.printf("#3649 AABB update 50k bodies: AoS=%d ns, SoA=%d ns, throughput ratio=%.2fx%n",
                aosNanos, soaNanos, ratio);
        assertEquals(aos[BODIES / 2].maxX, soa.maxX(BODIES / 2));
        if (MathBench.quietMachine()) {
            assertTrue(ratio >= 2.5, "SoA throughput must be >= 2.5x AoS, was " + ratio);
        }
    }
}
