package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SimdParallelForBatcher} ({@code #3435}).
 */
class SimdParallelForBatcherTest {

    private static final int BODIES = 1_000_000;
    private static final float DT = 1f / 60f;

    /** Skalare AoS-Referenz: ein Objekt pro Körper, Integration Feld für Feld. */
    private static final class Body {
        float px;
        float py;
        float pz;
        float vx;
        float vy;
        float vz;
        float ax;
        float ay;
        float az;

        void step(float dt) {
            vx += ax * dt;
            vy += ay * dt;
            vz += az * dt;
            px += vx * dt;
            py += vy * dt;
            pz += vz * dt;
        }
    }

    @Test
    void forEachChunkCoversEveryIndexExactlyOnceAndPropagatesFailures() {
        SimdParallelForBatcher batcher = new SimdParallelForBatcher(ForkJoinPool.commonPool(), 1000);
        AtomicIntegerArray hits = new AtomicIntegerArray(10_007);
        batcher.forEachChunk(hits.length(), (from, to) -> {
            for (int i = from; i < to; i++) {
                hits.incrementAndGet(i);
            }
        });
        for (int i = 0; i < hits.length(); i++) {
            assertEquals(1, hits.get(i), "index " + i);
        }
        batcher.forEachChunk(0, (from, to) -> assertEquals(from, to));
        assertThrows(IllegalStateException.class, () -> batcher.forEachChunk(5000, (from, to) -> {
            if (from >= 3000) {
                throw new IllegalArgumentException("boom");
            }
        }));
        assertThrows(IllegalArgumentException.class, () -> new SimdParallelForBatcher(ForkJoinPool.commonPool(), 0));
    }

    @Test
    void kernelsMatchScalarReferenceBitExactly() {
        int n = 4099;
        SplittableRandom rnd = new SplittableRandom(3435);
        float[][] s = new float[9][n];
        Body[] ref = new Body[n];
        for (int i = 0; i < n; i++) {
            Body b = new Body();
            for (int c = 0; c < 9; c++) {
                s[c][i] = (float) rnd.nextDouble(-10, 10);
            }
            b.px = s[0][i];
            b.py = s[1][i];
            b.pz = s[2][i];
            b.vx = s[3][i];
            b.vy = s[4][i];
            b.vz = s[5][i];
            b.ax = s[6][i];
            b.ay = s[7][i];
            b.az = s[8][i];
            ref[i] = b;
        }
        SimdParallelForBatcher batcher = new SimdParallelForBatcher(ForkJoinPool.commonPool(), 512);
        for (int step = 0; step < 10; step++) {
            batcher.eulerStep3D(n, s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], s[8], DT);
            for (Body b : ref) {
                b.step(DT);
            }
        }
        for (int i = 0; i < n; i++) {
            assertEquals(ref[i].px, s[0][i]);
            assertEquals(ref[i].py, s[1][i]);
            assertEquals(ref[i].pz, s[2][i]);
            assertEquals(ref[i].vz, s[5][i]);
        }

        float[] x = {0f, 1f};
        float[] y = {0f, 0f};
        float[] rot = {0f, 0f};
        SimdParallelForBatcher.integrateTransform2D(x, y, rot, new float[]{2f, 2f}, new float[]{-1f, 4f},
                new float[]{0.5f, 1f}, 0.5f, 0, 2);
        assertArrayEquals(new float[]{1f, 2f}, x);
        assertArrayEquals(new float[]{-0.5f, 2f}, y);
        assertArrayEquals(new float[]{0.25f, 0.5f}, rot);
        float[] v = {1f};
        float[] p = {0f};
        SimdParallelForBatcher.integrateVelocity(v, new float[]{2f}, 0.5f, 0, 1);
        SimdParallelForBatcher.integratePosition(p, v, 0.5f, 0, 1);
        assertEquals(2f, v[0]);
        assertEquals(1f, p[0]);
    }

    /**
     * Akzeptanz {@code #3435}: 1 Mio. Euler-Integrationsschritte (1 Mio. Körper × 1 Schritt, 3D) laufen mindestens
     * 3,5× schneller als die skalare AoS-Referenzschleife (best-of-N; harte Grenze nur auf ruhiger Maschine).
     */
    @Test
    void millionEulerStepsRunAtLeastThreePointFiveTimesFasterThanScalarReference() {
        Body[] bodies = new Body[BODIES];
        float[][] s = new float[9][BODIES];
        for (int i = 0; i < BODIES; i++) {
            Body b = new Body();
            b.ax = i % 7;
            b.vy = 1f;
            bodies[i] = b;
            s[6][i] = i % 7;
            s[4][i] = 1f;
        }
        SimdParallelForBatcher batcher = new SimdParallelForBatcher();
        long scalar = MathBench.bestOfNanos(15, 25, () -> {
            for (Body b : bodies) {
                b.step(DT);
            }
        });
        long simd = MathBench.bestOfNanos(15, 25, () ->
                batcher.eulerStep3D(BODIES, s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], s[8], DT));
        double ratio = (double) scalar / simd;
        System.out.printf("#3435 1M Euler steps: scalar AoS=%d ns, SIMD/parallel SoA=%d ns, speedup=%.2fx%n",
                scalar, simd, ratio);
        assertEquals(bodies[BODIES - 1].px, s[0][BODIES - 1]);
        if (MathBench.quietMachine()) {
            assertTrue(ratio >= 3.5, "speedup must be >= 3.5x, was " + ratio);
        }
    }
}
