package de.swfdtf.math;

import de.swfdtf.math.NoisePipeline.Basis;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests für {@link NoisePipeline} ({@code #4448}).
 */
class NoisePipelineTest {

    private static final int SIDE = 1000;
    private static final int SAMPLES = SIDE * SIDE;
    private static final double STEP = 0.031;

    private static void assertInRange(float[] values, String label) {
        float lo = Float.MAX_VALUE;
        float hi = -Float.MAX_VALUE;
        for (float v : values) {
            assertTrue(v >= -1f && v <= 1f, label + " out of [-1, 1]: " + v);
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        assertTrue(hi - lo > 0.3f, label + " must not be flat, got [" + lo + ", " + hi + "]");
    }

    /**
     * Akzeptanz {@code #4448}: 1 Mio. 2D-OpenSimplex2-Samples in unter 12 ms (Batch-Auswertung über den
     * Parallel-For-Batcher, best-of-N, harte Grenze nur auf ruhiger Maschine), reproduzierbar und in {@code [-1, 1]}.
     */
    @Test
    void millionOpenSimplexSamplesUnderTwelveMillisReproducibleAndInRange() {
        float[] out = new float[SAMPLES];
        float[] again = new float[SAMPLES];
        SimdParallelForBatcher batcher = new SimdParallelForBatcher(ForkJoinPool.commonPool(), 16_384);
        long best = MathBench.bestOfNanos(40, 30, () ->
                NoisePipeline.fill(Basis.OPEN_SIMPLEX2, 4448L, out, SIDE, SIDE, -7.5, 3.25, STEP, batcher));
        System.out.printf("#4448 1M OpenSimplex2 2D samples: best=%d ns%n", best);

        // Reproduzierbar: sequentielle Auswertung (ein Chunk) liefert bitgleiche Werte.
        NoisePipeline.fill(Basis.OPEN_SIMPLEX2, 4448L, again, SIDE, SIDE, -7.5, 3.25, STEP,
                new SimdParallelForBatcher(ForkJoinPool.commonPool(), SAMPLES));
        assertArrayEquals(out, again);
        assertEquals(NoisePipeline.openSimplex2(4448L, -7.5 + 17 * STEP, 3.25 + 400 * STEP), out[400 * SIDE + 17]);
        assertInRange(out, "OpenSimplex2");
        float lo = 0f;
        float hi = 0f;
        for (float v : out) {
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        assertTrue(lo < -0.8f && hi > 0.8f, "OpenSimplex2 must span most of [-1, 1]: [" + lo + ", " + hi + "]");
        if (MathBench.quietMachine()) {
            assertTrue(best < 12_000_000L, "1M samples must take < 12 ms, best=" + best + " ns");
        }
    }

    @Test
    void everyBasisAndFractalStageStaysInRangeAndIsSeedDependent() {
        SimdParallelForBatcher batcher = new SimdParallelForBatcher(ForkJoinPool.commonPool(), 4096);
        float[] grid = new float[200 * 200];
        for (Basis basis : Basis.values()) {
            NoisePipeline.fill(basis, 11L, grid, 200, 200, 0.0, 0.0, 0.173, batcher);
            assertInRange(grid, basis.name());
            assertNotEquals(NoisePipeline.evaluate(basis, 11L, 3.3, 4.4), NoisePipeline.evaluate(basis, 12L, 3.3, 4.4));
            float[] fbm = new float[2000];
            float[] ridged = new float[2000];
            float[] warp = new float[2000];
            for (int i = 0; i < fbm.length; i++) {
                double x = (i % 50) * 0.37;
                double y = (i / 50) * 0.41;
                fbm[i] = NoisePipeline.fbm(basis, 5L, x, y, 5, 2.0, 0.5f);
                ridged[i] = NoisePipeline.ridged(basis, 5L, x, y, 5, 2.0, 0.5f);
                warp[i] = NoisePipeline.domainWarp(basis, 5L, x, y, 3, 1.5f);
            }
            assertInRange(fbm, basis + " fbm");
            assertInRange(ridged, basis + " ridged");
            assertInRange(warp, basis + " warp");
        }
        assertThrows(IllegalArgumentException.class, () -> NoisePipeline.fbm(Basis.VALUE, 1L, 0, 0, 0, 2.0, 0.5f));
        assertThrows(IllegalArgumentException.class, () -> NoisePipeline.fill(Basis.VALUE, 1L, new float[3], 2, 2,
                0, 0, 1, batcher));
    }

    @Test
    void evaluatorsAreAllocationFreeAndThreadSafe() throws InterruptedException {
        // Allokationsfrei: 100 000 Auswertungen aller Stufen erzeugen keine Heap-Objekte.
        float sink = 0f;
        for (int i = 0; i < 20_000; i++) {
            sink += sampleAll(i);
        }
        assumeTrue(MathBench.threadAllocatedBytes() >= 0, "Allokationszähler nicht verfügbar");
        // Je Fenster 100 000 Auswertungen; Allokation pro Sample würde jedes Fenster > 0 machen (Minimum gegen
        // einmalige JIT-/OSR-Übergänge des Testcodes).
        long allocated = Long.MAX_VALUE;
        for (int window = 0; window < 5; window++) {
            long a0 = MathBench.threadAllocatedBytes();
            for (int i = 0; i < 100_000; i++) {
                sink += sampleAll(i);
            }
            allocated = Math.min(allocated, MathBench.threadAllocatedBytes() - a0);
        }
        assertEquals(0L, allocated, "noise evaluation must not allocate (sink " + sink + ")");

        // Thread-sicher: 8 Threads werten parallel dieselben Koordinaten aus und erhalten identische Ergebnisse.
        float[] reference = new float[5000];
        for (int i = 0; i < reference.length; i++) {
            reference[i] = sampleAll(i);
        }
        int threads = 8;
        float[][] results = new float[threads][reference.length];
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            float[] mine = results[t];
            Thread worker = new Thread(() -> {
                for (int i = 0; i < mine.length; i++) {
                    mine[i] = sampleAll(i);
                }
                done.countDown();
            });
            worker.start();
        }
        assertTrue(done.await(30, TimeUnit.SECONDS));
        for (float[] r : results) {
            assertArrayEquals(reference, r);
        }
    }

    private static float sampleAll(int i) {
        double x = i * 0.0137;
        double y = i * 0.0071;
        return NoisePipeline.openSimplex2(1L, x, y) + NoisePipeline.perlin2(2L, x, y)
                + NoisePipeline.value2(3L, x, y) + NoisePipeline.worley2(4L, x, y)
                + NoisePipeline.fbm(Basis.OPEN_SIMPLEX2, 5L, x, y, 4, 2.0, 0.5f)
                + NoisePipeline.ridged(Basis.PERLIN, 6L, x, y, 3, 2.0, 0.5f)
                + NoisePipeline.domainWarp(Basis.VALUE, 7L, x, y, 2, 1.0f);
    }
}
