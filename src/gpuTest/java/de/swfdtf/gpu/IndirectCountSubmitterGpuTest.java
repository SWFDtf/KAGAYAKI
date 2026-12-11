package de.swfdtf.gpu;

import de.swfdtf.graphics.GlInstancedBucketBackend;
import de.swfdtf.graphics.IndirectCountSubmitter;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Echter GL-4.1-Lauf für {@code #4651}: 50 000 Objekte, ein Draw-Aufruf je Material-Bucket. */
class IndirectCountSubmitterGpuTest {

    private static final int WIDTH = 1000;
    private static final int HEIGHT = 800;
    private static final int OBJECTS = 50_000;
    private static final float[][] COLORS = {{1, 0, 0, 1}, {0, 1, 0, 1}, {0, 0, 1, 1}, {1, 1, 0, 1}};

    @Test
    void fiftyThousandObjectsWithOneDrawCallPerBucket() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int fbo = GL30.glGenFramebuffers();
            int color = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, color);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL11.GL_RGBA8, WIDTH, HEIGHT);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER,
                    color);
            GL11.glViewport(0, 0, WIDTH, HEIGHT);

            // 250 x 200 Quads (2 x 2 Pixel) im 4-Pixel-Raster, Bucket = Spalte mod 4
            IndirectCountSubmitter submitter = new IndirectCountSubmitter(
                    new int[] {12_600, 12_600, 12_400, 12_400});
            float[] spheres = new float[OBJECTS * 4];
            int[] next = new int[COLORS.length];
            for (int i = 0; i < OBJECTS; i++) {
                int column = i % 250;
                int bucket = column % COLORS.length;
                int o = (submitter.firstSlot(bucket) + next[bucket]++) * 4;
                spheres[o] = 4 * column + 2;
                spheres[o + 1] = 4 * (i / 250) + 2;
                spheres[o + 3] = 1;
            }
            float[] viewProjection = {2f / WIDTH, 0, 0, 0, 0, 2f / HEIGHT, 0, 0, 0, 0, -1, 0, -1, -1, 0, 1};
            float[] open = new float[24];
            for (int p = 0; p < 6; p++) {
                open[4 * p + 3] = 1;
            }
            try (GlInstancedBucketBackend backend = new GlInstancedBucketBackend(COLORS)) {
                backend.upload(spheres);
                backend.setCamera(viewProjection, open);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                long nanos = gl.gpuTimeNanos(() -> assertEquals(4, submitter.submit(backend)));
                assertEquals(4, backend.drawCalls());
                assertArrayEquals(new int[] {50_400, 50_400, 49_600, 49_600}, litPerColor());

                // GPU-Culling: Ebene x <= 500 verwirft die rechte Hälfte, weiterhin 4 Draws ohne Readback
                float[] half = open.clone();
                half[0] = -1;
                half[3] = 500;
                backend.setCamera(viewProjection, half);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                submitter.submit(backend);
                assertEquals(8, backend.drawCalls());
                assertEquals(100_000, Arrays.stream(litPerColor()).sum());
                System.out.printf("#4651 (%s): 50 000 Objekte, 4 Draws, GPU %.3f ms%n", gl.renderer(), nanos / 1e6);
            }
            gl.assertNoGlError();
            GL30.glDeleteFramebuffers(fbo);
            GL30.glDeleteRenderbuffers(color);
        }
    }

    private static int[] litPerColor() {
        ByteBuffer pixels = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
        GL11.glReadPixels(0, 0, WIDTH, HEIGHT, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        int[] lit = new int[COLORS.length];
        for (int i = 0; i < WIDTH * HEIGHT; i++) {
            boolean r = pixels.get(4 * i) != 0;
            boolean g = pixels.get(4 * i + 1) != 0;
            boolean b = pixels.get(4 * i + 2) != 0;
            if (r || g || b) {
                lit[r && g ? 3 : r ? 0 : g ? 1 : 2]++;
            }
        }
        return lit;
    }
}
