package de.swfdtf.gpu;

import de.swfdtf.graphics.TimelineFrameScheduler.GpuQueue;
import de.swfdtf.graphics.TimelineFrameScheduler.SemaphoreSubmitInfo;
import de.swfdtf.graphics.TimelineFrameScheduler.SubmitInfo2;
import de.swfdtf.graphics.TransferStagingRing;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #4633}, echter OpenGL-Upload: 2 GiB Texturdaten laufen durch den {@link TransferStagingRing} in eine
 * {@code 4096 × 4096}-{@code RGBA8}-Textur ({@code glTexSubImage2D} als Kopierbefehl). Gemessen wird auf Apple M3 —
 * einer <em>integrierten</em> GPU mit Unified Memory. Das Kriterium nennt eine diskrete GPU über Vulkan; der Wert
 * hier ist deshalb nur eine Referenz, keine Erfüllung (OpenGL 4.1 kennt weder persistente Mappings noch
 * dedizierte Transfer-Queues).
 */
class TransferStagingRingGpuTest {

    /** Synchrone Queue auf dem GL-Thread: führt Submits sofort aus (der GL-Kontext ist thread-gebunden). */
    private static final class InlineGlQueue implements GpuQueue {
        @Override
        public String name() {
            return "gl-inline";
        }

        @Override
        public void submit2(SubmitInfo2 submit) {
            for (SemaphoreSubmitInfo w : submit.waits()) {
                w.semaphore().await(w.value());
            }
            submit.commands().run();
            for (SemaphoreSubmitInfo s : submit.signals()) {
                s.semaphore().signal(s.value());
            }
        }

        @Override
        public void close() {
        }
    }

    @Test
    void twoGibOfTextureDataStreamThroughTheRingIntoARealGlTexture() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int width = 4096;
            int height = 4096;
            int rowsPerChunk = 512;
            int chunkBytes = width * rowsPerChunk * 4;
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            ByteBuffer source = ByteBuffer.allocateDirect(chunkBytes).order(java.nio.ByteOrder.nativeOrder());
            for (int i = 0; i < chunkBytes; i += 4) {
                source.putInt(i, 0xFF000000 | (i >> 2));
            }
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
            double best = 0;
            long total = 0;
            for (int round = 0; round < 3; round++) {
                try (TransferStagingRing ring = new TransferStagingRing(64 << 20, 256, new InlineGlQueue(), 0, 0)) {
                    long start = System.nanoTime();
                    int rows = 0;
                    for (long sent = 0; sent < (2L << 30); sent += chunkBytes) {
                        int y = rows;
                        ring.upload(source, (r, off, len) -> {
                            ByteBuffer slice = r.duplicate().position(off).limit(off + len).slice();
                            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, y, width, rowsPerChunk, GL11.GL_RGBA,
                                    GL11.GL_UNSIGNED_BYTE, slice);
                        });
                        rows = (rows + rowsPerChunk) % height;
                    }
                    GL11.glFinish();
                    long nanos = System.nanoTime() - start;
                    total = ring.totalBytes();
                    best = Math.max(best, total / (double) nanos);
                }
            }
            gl.assertNoGlError();
            assertEquals(2L << 30, total);
            // Stichprobe: oberste Zeile der Textur enthält das Muster der Quelle
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            ByteBuffer px = ByteBuffer.allocateDirect(4);
            GL11.glReadPixels(1, 0, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, px);
            int expected = 0xFF000000 | 1;
            assertEquals(expected & 0xFF, px.get(0) & 0xFF);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
            System.out.printf("[#4633 GPU] %s: 2 GiB über Staging-Ring per glTexSubImage2D: %.1f GB/s "
                    + "(Bestwert aus 3 Läufen; integrierte GPU, Referenzwert — Kriterium nennt diskrete GPU)%n",
                    gl.renderer(), best);
            GL12.glFlush();
        }
    }
}
