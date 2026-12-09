package de.swfdtf.gpu;

import de.swfdtf.graphics.PixelScalerPipeline;
import de.swfdtf.graphics.PixelScalerPipeline.GlPass;
import de.swfdtf.graphics.PixelScalerPipeline.Pass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1438} auf echter GPU: 4x-Skalierung einer 320x180-Szene auf 1280x720 hält die 45°-Kanten der Raute
 * auf der Ideallinie, ohne Grauschleier, bei höchstens 0,6 ms GPU-Zeit (best-of-N, {@code GL_TIME_ELAPSED}); die
 * GPU stimmt mit der CPU-Referenz überein.
 */
class PixelScalerPipelineGpuTest {

    private static final int W = 320;
    private static final int H = 180;
    private static final int SCALE = 4;
    private static final int RADIUS = 60;
    private static final int CX = 160;
    private static final int CY = 90;
    private static final int RUNS = 60;

    private static float[] diamond() {
        float[] rgb = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (Math.abs(x - CX) + Math.abs(y - CY) <= RADIUS) {
                    int o = (y * W + x) * 3;
                    rgb[o] = 1.0f;
                    rgb[o + 1] = 1.0f;
                    rgb[o + 2] = 1.0f;
                }
            }
        }
        return rgb;
    }

    @Test
    void gpuUpscalingKeepsDiagonalsSmoothWithoutHazeWithinSixTenthsOfAMillisecond() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] scene = diamond();
            ByteBuffer upload = MemoryUtil.memAlloc(W * H * 4);
            for (int i = 0; i < W * H; i++) {
                upload.put((byte) Math.round(scene[3 * i] * 255)).put((byte) Math.round(scene[3 * i + 1] * 255))
                        .put((byte) Math.round(scene[3 * i + 2] * 255)).put((byte) 255);
            }
            upload.flip();
            int ow = W * SCALE;
            int oh = H * SCALE;
            int srcTex = texture(W, H, upload);
            int dstTex = texture(ow, oh, null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, dstTex, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

            try (GlPass pass = new GlPass()) {
                for (Pass mode : Pass.values()) {
                    long best = Long.MAX_VALUE;
                    for (int run = 0; run < RUNS; run++) {
                        long nanos = gl.gpuTimeNanos(() -> pass.render(srcTex, W, H, SCALE, mode, fbo, ow, oh));
                        if (run > 2) {
                            best = Math.min(best, nanos);
                        }
                    }
                    gl.assertNoGlError();
                    float[] gpu = read(fbo, ow, oh);
                    float[] cpu = PixelScalerPipeline.scaleRgb(scene, W, H, SCALE, mode);
                    int diff = 0;
                    for (int i = 0; i < gpu.length; i++) {
                        if (Math.abs(gpu[i] - cpu[i]) > 3.0f / 255.0f) {
                            diff++;
                        }
                    }
                    double[] edge = analyse(gpu, ow, oh);
                    System.out.printf("[#1438 GPU] %s %s: best-of-%d GPU %.3f ms (%dx%d -> %dx%d); Kantenabweichung "
                            + "max. %.3f px; Grauschleier-Pixel %d; Abweichung zur CPU: %d von %d Werten%n",
                            gl.renderer(), mode, RUNS - 3, best / 1e6, W, H, ow, oh, edge[0], (int) edge[1], diff,
                            gpu.length);
                    assertTrue(best <= 600_000L, mode + ": GPU-Zeit " + best / 1e6 + " ms > 0,6 ms");
                    assertTrue(diff < gpu.length / 1000, mode + ": GPU = CPU-Referenz: " + diff);
                    if (mode != Pass.SHARP_BILINEAR) {
                        assertTrue(edge[0] <= 0.75, mode + ": Kante auf der Ideallinie: " + edge[0]);
                    }
                    assertEquals(0, (int) edge[1], mode + ": kein Grauschleier");
                }
            }
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(new int[]{srcTex, dstTex});
            MemoryUtil.memFree(upload);
        }
    }

    /** {@code {max. Kantenabweichung in Ausgabepixeln, Anzahl Grauschleier-Pixel}} wie im CPU-Test. */
    private static double[] analyse(float[] out, int ow, int oh) {
        double max = 0.0;
        int haze = 0;
        for (int oy = 0; oy < oh; oy++) {
            double cy = (oy + 0.5) / SCALE - 0.5 - CY;
            if (Math.abs(cy) <= RADIUS - 14.0 && Math.abs(cy) >= 4.0) {
                for (int ox = 0; ox < ow - 1; ox++) {
                    double l0 = out[(oy * ow + ox) * 3];
                    double l1 = out[(oy * ow + ox + 1) * 3];
                    boolean rising = l0 < 0.5 && l1 >= 0.5;
                    boolean falling = l0 >= 0.5 && l1 < 0.5;
                    if (rising || falling) {
                        double xCross = (ox + 0.5) + (0.5 - l0) / (l1 - l0);
                        double ideal = (CX + 0.5 + (rising ? -1.0 : 1.0) * (RADIUS + 0.5 - Math.abs(cy))) * SCALE;
                        max = Math.max(max, Math.abs(xCross - ideal));
                    }
                }
            }
            for (int ox = 0; ox < ow; ox++) {
                double cx = (ox + 0.5) / SCALE - 0.5 - CX;
                boolean tip = Math.hypot(Math.abs(cx) - RADIUS, cy) < 14.0
                        || Math.hypot(cx, Math.abs(cy) - RADIUS) < 14.0;
                double l = out[(oy * ow + ox) * 3];
                if (!tip && l > 0.04 && l < 0.96
                        && Math.abs(Math.abs(cx) + Math.abs(cy) - (RADIUS + 0.5)) / Math.sqrt(2.0) * SCALE > 1.5) {
                    haze++;
                }
            }
        }
        return new double[]{max, haze};
    }

    private static int texture(int w, int h, ByteBuffer data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
        return tex;
    }

    private static float[] read(int fbo, int w, int h) {
        ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        float[] out = new float[w * h * 3];
        for (int i = 0; i < w * h; i++) {
            out[3 * i] = (buf.get(4 * i) & 0xFF) / 255.0f;
            out[3 * i + 1] = (buf.get(4 * i + 1) & 0xFF) / 255.0f;
            out[3 * i + 2] = (buf.get(4 * i + 2) & 0xFF) / 255.0f;
        }
        MemoryUtil.memFree(buf);
        return out;
    }
}
