package de.swfdtf.math;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests für {@link NativeMatrixBuffer} ({@code #1451}). Der GPU-Pfad (gemappter {@code GL_ARRAY_BUFFER}) wird in
 * {@code gpuTest/NativeMatrixBufferGpuTest} belegt; hier der Off-Heap-Pfad über {@code memAlloc}.
 */
class NativeMatrixBufferTest {

    private static final int MATRICES = 50_000;

    private static Matrix4f[] transforms(int n) {
        Matrix4f[] m = new Matrix4f[n];
        for (int i = 0; i < n; i++) {
            m[i] = new Matrix4f().translation(i, 2f * i, -3f).rotateZ(i * 0.01f).scale(1f + i % 5);
        }
        return m;
    }

    @Test
    void writesColumnMajorMatricesAndSpriteRecords() {
        ByteBuffer mem = MemoryUtil.memAlloc(2 * NativeMatrixBuffer.MATRIX_BYTES + NativeMatrixBuffer.SPRITE_BYTES);
        try {
            NativeMatrixBuffer buf = NativeMatrixBuffer.wrap(mem);
            Matrix4f[] m = transforms(2);
            assertEquals(128L, buf.putMatrices(m, 0, 2));
            buf.putSprite(1f, 2f, 3f, 4f, 0.5f, 0.25f, 0xFF8040C0, 7);
            assertEquals(mem.capacity(), buf.position());

            float[] expected = new float[16];
            for (int k = 0; k < 2; k++) {
                m[k].get(expected);
                for (int i = 0; i < 16; i++) {
                    assertEquals(expected[i], buf.getFloat(k * 64L + 4L * i), "matrix " + k + " element " + i);
                }
            }
            FloatBuffer sprite = MemoryUtil.memFloatBuffer(MemoryUtil.memAddress(mem) + 128, 6);
            assertEquals(0.25f, sprite.get(5));
            assertEquals(0xFF8040C0, MemoryUtil.memGetInt(MemoryUtil.memAddress(mem) + 128 + 24));
            assertEquals(7, MemoryUtil.memGetInt(MemoryUtil.memAddress(mem) + 128 + 28));

            assertThrows(IndexOutOfBoundsException.class, () -> buf.putMatrix(m[0]));
            assertThrows(IndexOutOfBoundsException.class, () -> buf.reset().putMatrices(m, 1, 2));
            assertThrows(IllegalArgumentException.class, () -> NativeMatrixBuffer.wrap(ByteBuffer.allocate(64)));
            buf.putMatrix(m[0]);
            assertEquals(64L, buf.position());
            assertEquals(0L, buf.rebind(mem.position(64).limit(128)).position());
            mem.clear();
            assertEquals(64L, buf.capacity());
            buf.putMatrix(m[0]);
            assertThrows(IndexOutOfBoundsException.class, () -> buf.putMatrix(m[0]));
        } finally {
            MemoryUtil.memFree(mem);
        }
    }

    /**
     * Akzeptanz {@code #1451}: Upload von 50 000 Matrizen in unter 0,4 ms (best-of-N, harte Grenze nur auf ruhiger
     * Maschine mit ≥ 8 Kernen und ohne Coverage-Agent) bei 0 Byte Java-Heap-Allokation (immer geprüft).
     */
    @Test
    void uploadsFiftyThousandMatricesUnderPointFourMillisWithZeroHeapAllocation() {
        Matrix4f[] m = transforms(MATRICES);
        ByteBuffer mem = MemoryUtil.memAlloc(MATRICES * NativeMatrixBuffer.MATRIX_BYTES);
        try {
            NativeMatrixBuffer buf = NativeMatrixBuffer.wrap(mem);
            long best = MathBench.bestOfNanos(300, 200, () -> buf.reset().putMatrices(m, 0, MATRICES));

            assumeTrue(MathBench.threadAllocatedBytes() >= 0, "Allokationszähler nicht verfügbar");
            // Jeder Upload wird einzeln gemessen; würde putMatrices pro Aufruf allokieren, wäre jedes Fenster > 0.
            // Minimum statt Maximum, damit seltene JIT-/OSR-Übergänge des Testcodes selbst nicht zählen.
            long minAlloc = Long.MAX_VALUE;
            long zeroWindows = 0;
            for (int round = 0; round < 50; round++) {
                long a0 = MathBench.threadAllocatedBytes();
                buf.reset();
                buf.putMatrices(m, 0, MATRICES);
                long a1 = MathBench.threadAllocatedBytes();
                minAlloc = Math.min(minAlloc, a1 - a0);
                zeroWindows += a1 == a0 ? 1 : 0;
            }
            System.out.printf("#1451 off-heap upload 50k matrices: best=%d ns, heap alloc=%d B (%d/50 windows 0 B)%n",
                    best, minAlloc, zeroWindows);
            assertEquals(0L, minAlloc, "upload must not allocate on the Java heap");
            assertEquals(m[MATRICES - 1].m30(), buf.getFloat((MATRICES - 1) * 64L + 48));
            // Unter JaCoCo (Task `test`) nur Messwert; die harte 0,4-ms-Grenze belegt zusätzlich
            // gpuTest/NativeMatrixBufferGpuTest ohne Coverage-Agent im gemappten GL-Buffer.
            if (MathBench.quietMachine() && !MathBench.coverageAgentActive()) {
                assertTrue(best < 400_000L, "50k matrix upload must take < 0.4 ms, best=" + best + " ns");
            }
        } finally {
            MemoryUtil.memFree(mem);
        }
    }
}
