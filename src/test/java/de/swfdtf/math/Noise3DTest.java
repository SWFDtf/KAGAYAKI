package de.swfdtf.math;

import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1787}: eine Million {@code simplex3D}-Aufrufe erzeugen keine Heap-Allokation. */
class Noise3DTest {

    private static final int CALLS = 1_000_000;

    @Test
    void oneMillionSimplexCallsAllocateNothing() {
        ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        org.junit.jupiter.api.Assumptions.assumeTrue(bean.isThreadAllocatedMemorySupported(),
                "Allokationsmessung nicht unterstützt");
        bean.setThreadAllocatedMemoryEnabled(true);
        Noise3D noise = new Noise3D(1787L);
        double warm = 0.0;
        for (int i = 0; i < 200_000; i++) {
            warm += noise.simplex(i * 0.013, i * 0.007, i * 0.021);
        }
        long threadId = Thread.currentThread().getId();
        double acc = 0.0;
        for (int i = 0; i < CALLS; i++) {
            acc += noise.simplex(i * 0.0131, i * 0.0073, i * 0.0217);
        }
        long before = bean.getThreadAllocatedBytes(threadId);
        for (int i = 0; i < CALLS; i++) {
            acc += noise.simplex(i * 0.0131, i * 0.0073, i * 0.0217);
        }
        long allocated = bean.getThreadAllocatedBytes(threadId) - before;
        assertTrue(Double.isFinite(acc + warm));
        assertEquals(0L, allocated, "Heap-Allokation in simplex3D: " + allocated + " Bytes");
    }

    @Test
    void simplexFbmAndWorleyStayWithinDocumentedRanges() {
        Noise3D noise = new Noise3D(7L);
        Random rnd = new Random(9L);
        for (int i = 0; i < 20_000; i++) {
            double x = rnd.nextDouble() * 100 - 50;
            double y = rnd.nextDouble() * 100 - 50;
            double z = rnd.nextDouble() * 100 - 50;
            double s = noise.simplex(x, y, z);
            double f = noise.fbm(x, y, z, 5, 2.0, 0.5);
            double w = noise.worleyF1(x, y, z);
            assertTrue(s >= -1.0 && s <= 1.0, "simplex " + s);
            assertTrue(f >= -1.0 && f <= 1.0, "fbm " + f);
            assertTrue(w >= 0.0 && w <= Math.sqrt(3.0), "worley " + w);
        }
    }

    @Test
    void simplexIsSeedDeterministicAndNotConstant() {
        Noise3D a = new Noise3D(5L);
        Noise3D b = new Noise3D(5L);
        Noise3D c = new Noise3D(6L);
        double va = a.simplex(1.3, -2.7, 0.4);
        assertEquals(va, b.simplex(1.3, -2.7, 0.4), 0.0);
        assertTrue(Math.abs(va - c.simplex(1.3, -2.7, 0.4)) > 0.0 || Math.abs(va) < 1e-9);
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 2000; i++) {
            double v = a.simplex(i * 0.37, i * 0.11, i * 0.23);
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        assertTrue(max - min > 0.5, "Rauschen zu flach: " + min + ".." + max);
    }
}
