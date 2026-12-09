package de.swfdtf.gpu;

import de.swfdtf.graphics.AutoExposurePass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1434} auf echter GPU (OpenGL 4.1, <b>ohne</b> Compute-Shader): Die Scatter-Variante
 * {@link AutoExposurePass#HISTOGRAM_POINT_VERTEX_GLSL} (ein Punkt je Texel, additives Blending in ein
 * {@code 256×1}-{@code R32F}-Ziel) erzeugt dasselbe 256-Bin-Histogramm wie die CPU-Referenz. Der echte
 * Compute-Shader {@link AutoExposurePass#HISTOGRAM_COMPUTE_GLSL} braucht OpenGL 4.3 und ist hier nicht ausführbar.
 */
class AutoExposureGpuTest {

    private static final String FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(1.0, 0.0, 0.0, 1.0);
            }
            """;

    @Test
    void scatterHistogramOnGpuMatchesCpuHistogram() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 128;
            int h = 128;
            Random rnd = new Random(1434);
            float[] data = new float[w * h * 4];
            for (int i = 0; i < w * h; i++) {
                double lum = i % 17 == 0 ? 0.0 : 0.02 * Math.pow(2.0, rnd.nextDouble() * 14 - 4);
                data[i * 4] = (float) lum;
                data[i * 4 + 1] = (float) lum;
                data[i * 4 + 2] = (float) lum;
                data[i * 4 + 3] = 1f;
            }
            AutoExposurePass pass = new AutoExposurePass();
            int[] cpu = pass.buildHistogram(data, 4, w * h);

            int src = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, data);
            int dst = GlPassSupport.texture(GL30.GL_R32F, 256, 1, GL11.GL_RED, null);
            GlPassSupport.framebuffer(dst, 256, 1);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(AutoExposurePass.HISTOGRAM_POINT_VERTEX_GLSL, FRAGMENT);
            GL20.glUseProgram(prog);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, src);
            GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uHdr"), 0);
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uMinEv"), (float) pass.minEv());
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uInvRangeEv"),
                    (float) (1.0 / (pass.maxEv() - pass.minEv())));
            GL11.glClearColor(0, 0, 0, 0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDrawArrays(GL11.GL_POINTS, 0, w * h);
            GL11.glDisable(GL11.GL_BLEND);
            float[] gpuF = GlPassSupport.read(256, 1, GL11.GL_RED, 1);
            gl.assertNoGlError();

            int[] gpu = new int[256];
            long total = 0;
            long diff = 0;
            for (int b = 0; b < 256; b++) {
                gpu[b] = Math.round(gpuF[b]);
                total += gpu[b];
                diff += Math.abs(gpu[b] - cpu[b]);
            }
            double evCpu = pass.targetEvOf(cpu);
            double evGpu = pass.targetEvOf(gpu);
            System.out.printf("[#1434 GPU] %s: Σ Bins GPU %d (erwartet %d), L1-Abstand zur CPU %d Pixel, "
                    + "Ziel-EV CPU %.4f / GPU %.4f%n", gl.renderer(), total, w * h, diff, evCpu, evGpu);
            assertEquals(w * h, total, "jedes Pixel genau einmal gezählt");
            assertTrue(diff <= w * h / 200, "GPU-Histogramm = CPU-Histogramm (Binränder erlauben < 0,5 %)");
            assertEquals(evCpu, evGpu, 0.02);
        }
    }
}
