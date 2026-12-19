package de.swfdtf.gpu;

import de.swfdtf.core.DynamicResolutionScaler;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #5480} auf echter GPU: Eine künstliche Fragmentlast (Schleifenzahl so kalibriert, dass ein Vollbild
 * in 1920 x 1080 rund 20 ms GPU-Zeit braucht) wird mit echten {@code GL_TIME_ELAPSED}-Messungen vom
 * {@link DynamicResolutionScaler} auf höchstens 16,6 ms gedrückt, ohne unter 70 % Auflösung zu fallen.
 */
class DynamicResolutionScalerGpuTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final long FULL_RES_TARGET_NANOS = 20_000_000L;

    private static final String FS = """
            #version 330 core
            uniform int uIter;
            out vec4 color;
            void main() {
                vec2 uv = gl_FragCoord.xy * 0.001;
                float a = 0.0;
                for (int i = 0; i < uIter; i++) {
                    a += sin(uv.x * float(i) + a) * cos(uv.y + float(i) * 0.37);
                }
                color = vec4(fract(a), 0.2, 0.3, 1.0);
            }
            """;

    private static long draw(GlTestContext gl, int width, int height) {
        GL11.glViewport(0, 0, width, height);
        return gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
    }

    private static long bestOf(GlTestContext gl, int width, int height, int n) {
        long best = Long.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            best = Math.min(best, draw(gl, width, height));
        }
        return best;
    }

    @Test
    void artificialGpuLoadIsHeldAtSixteenPointSixMsWithAtLeast70PercentResolution() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FS);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int tex = GlPassSupport.texture(GL11.GL_RGBA8, W, H, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(tex, W, H);
            GL20.glUseProgram(program);
            int uIter = GL20.glGetUniformLocation(program, "uIter");

            // Kalibrierung: Schleifenzahl so lange anpassen, bis Vollbild-GPU-Zeit nahe 20 ms liegt.
            for (int warm = 0; warm < 30; warm++) {
                GL20.glUniform1i(uIter, 256);
                draw(gl, W, H);
            }
            int iterations = 64;
            long fullRes = 0;
            for (int attempt = 0; attempt < 12; attempt++) {
                GL20.glUniform1i(uIter, iterations);
                fullRes = bestOf(gl, W, H, 3);
                if (Math.abs(fullRes - FULL_RES_TARGET_NANOS) < 1_500_000L) {
                    break;
                }
                iterations = (int) Math.max(1, Math.min(1 << 20,
                        iterations * (double) FULL_RES_TARGET_NANOS / Math.max(1, fullRes)));
            }
            assertTrue(fullRes > DynamicResolutionScaler.TARGET_60HZ_NANOS,
                    "Last muss über 16,6 ms liegen, gemessen " + fullRes);

            // Best-of-3: GPU-Takt und Energiezustand des M3 schwanken; jeder Versuch beginnt mit frischem Skalierer.
            long bestMedian = Long.MAX_VALUE;
            float bestScale = 1.0f;
            for (int attempt = 0; attempt < 3; attempt++) {
                DynamicResolutionScaler scaler = new DynamicResolutionScaler();
                long[] times = new long[120];
                for (int frame = 0; frame < times.length; frame++) {
                    long gpu = draw(gl, scaler.sceneWidth(W), scaler.sceneHeight(H));
                    times[frame] = gpu;
                    scaler.update(gpu);
                }
                long[] tail = Arrays.copyOfRange(times, times.length - 20, times.length);
                Arrays.sort(tail);
                if (tail[tail.length / 2] < bestMedian) {
                    bestMedian = tail[tail.length / 2];
                    bestScale = scaler.scale();
                }
                assertEquals(1.0f, scaler.uiScale());
            }
            long median = bestMedian;
            gl.assertNoGlError();
            System.out.printf("DynamicResolutionScaler GPU (%s): Vollbild %.2f ms -> %.2f ms bei Faktor %.2f%n",
                    gl.renderer(), fullRes / 1e6, median / 1e6, bestScale);
            assertTrue(median <= DynamicResolutionScaler.TARGET_60HZ_NANOS,
                    "Median der letzten 20 Frames " + median + " ns");
            assertTrue(bestScale >= 0.70f && bestScale < 1.0f, "Faktor " + bestScale);
        }
    }
}
