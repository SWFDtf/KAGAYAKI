package de.swfdtf.gpu;

import de.swfdtf.math.NativeMatrixBuffer;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1451} auf echter GPU (OpenGL 4.1): 50 000 JOML-Transformationsmatrizen werden über
 * {@link NativeMatrixBuffer} direkt in einen per {@code glMapBufferRange} gemappten {@code GL_ARRAY_BUFFER}
 * geschrieben. Geprüft: Schreib-Upload in den gemappten Bereich und Map + Upload + Unmap je unter 0,4 ms
 * (best-of-N), 0 Byte Java-Heap-Allokation für Map + Upload + Unmap (LWJGL reicht bei gleicher
 * Adresse den vorherigen {@code ByteBuffer} zurück) und Inhaltsprüfung per {@code glGetBufferSubData}.
 */
class NativeMatrixBufferGpuTest {

    private static final int MATRICES = 50_000;
    private static final int BYTES = MATRICES * NativeMatrixBuffer.MATRIX_BYTES;
    private static final int ROUNDS = 200;

    @Test
    void fiftyThousandMatricesUploadIntoMappedGlBufferUnderPointFourMillisWithoutHeapAllocation() {
        Matrix4f[] m = new Matrix4f[MATRICES];
        for (int i = 0; i < MATRICES; i++) {
            m[i] = new Matrix4f().translation(i, -i, 0.5f * i).rotateZ(i * 0.001f);
        }
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int vbo = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, BYTES, GL15.GL_STREAM_DRAW);
            int access = GL30.GL_MAP_WRITE_BIT | GL30.GL_MAP_INVALIDATE_BUFFER_BIT;

            NativeMatrixBuffer upload = null;
            ByteBuffer mapped = null;
            long bestWrite = Long.MAX_VALUE;
            long bestTotal = Long.MAX_VALUE;
            long minAlloc = Long.MAX_VALUE;
            int zeroWindows = 0;
            for (int round = 0; round < ROUNDS; round++) {
                long a0 = threads.getCurrentThreadAllocatedBytes();
                long t0 = System.nanoTime();
                // LWJGL liefert den vorherigen ByteBuffer zurück, wenn Adresse und Größe gleich bleiben (kein Wrapper).
                mapped = GL30.glMapBufferRange(GL15.GL_ARRAY_BUFFER, 0L, BYTES, access, mapped);
                long t1 = System.nanoTime();
                assertNotNull(mapped, "glMapBufferRange failed");
                if (upload == null) {
                    upload = NativeMatrixBuffer.wrap(mapped);
                } else {
                    upload.rebind(mapped);
                }
                upload.putMatrices(m, 0, MATRICES);
                long t2 = System.nanoTime();
                boolean ok = GL15.glUnmapBuffer(GL15.GL_ARRAY_BUFFER);
                long t3 = System.nanoTime();
                long a1 = threads.getCurrentThreadAllocatedBytes();
                assertTrue(ok, "glUnmapBuffer reported corruption");
                if (round >= ROUNDS / 2) {
                    // Zweite Hälfte (JIT warm): würde Map/Upload/Unmap pro Runde allokieren, wäre jedes Fenster > 0.
                    minAlloc = Math.min(minAlloc, a1 - a0);
                    zeroWindows += a1 == a0 ? 1 : 0;
                }
                bestWrite = Math.min(bestWrite, t2 - t1);
                bestTotal = Math.min(bestTotal, t3 - t0);
            }
            gl.assertNoGlError();

            FloatBuffer back = MemoryUtil.memAllocFloat(16);
            try {
                int probe = MATRICES - 123;
                GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, (long) probe * NativeMatrixBuffer.MATRIX_BYTES, back);
                float[] expected = new float[16];
                m[probe].get(expected);
                for (int i = 0; i < 16; i++) {
                    assertEquals(expected[i], back.get(i), "element " + i);
                }
            } finally {
                MemoryUtil.memFree(back);
            }
            GL15.glDeleteBuffers(vbo);
            gl.assertNoGlError();

            System.out.printf("#1451 GPU (%s): 50k matrices -> mapped VBO write best=%d ns, map+write+unmap best=%d ns,"
                    + " heap alloc=%d B (%d/%d windows 0 B)%n", gl.renderer(), bestWrite, bestTotal, minAlloc,
                    zeroWindows, ROUNDS / 2);
            assertEquals(0L, minAlloc, "map + upload + unmap must not allocate on the Java heap");
            assertTrue(bestWrite < 400_000L, "upload into mapped GPU buffer must take < 0.4 ms, best=" + bestWrite);
            assertTrue(bestTotal < 400_000L, "map + upload + unmap must take < 0.4 ms, best=" + bestTotal);
        }
    }
}
