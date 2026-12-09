package de.swfdtf.gpu;

import de.swfdtf.graphics.PcssShadow;
import de.swfdtf.graphics.PcssShadow.Settings;
import de.swfdtf.graphics.PcssShadow.ShadowMap;
import de.swfdtf.graphics.ShaderProgram;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1630} auf echter GPU: Die Schattenkarte (echtes {@code R32F}-Renderziel mit linearer Tiefe) entsteht
 * durch einen Zeichenaufruf des Okkluders; der PCSS-Fragment-Shader (Blocker-Search + Poisson-Disk-PCF) liefert ein
 * Schattenprofil, dessen Penumbra-Breite proportional zur Kontakt-Distanz wächst und das mit der CPU-Referenz
 * übereinstimmt.
 */
class PcssShadowGpuTest {

    private static final int MAP = 512;
    private static final int SAMPLES = 1200;
    private static final Settings SETTINGS = new Settings(0.1f, 0.12f, 32, 128, 0.0005f, false);

    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Schattenkarte: Halbebene links der Mitte schreibt die Okkluder-Tiefe (Zeichenaufruf mit Scissor). */
    private static final String OCCLUDER_FRAGMENT = """
            #version 330 core
            uniform float uDepth;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(uDepth, 0.0, 0.0, 1.0);
            }
            """;

    private static final String RECEIVER_FRAGMENT = "#version 330 core\n"
            + "uniform sampler2D uMap;\nuniform float uReceiver;\nuniform int uSamples;\nout vec4 fragColor;\n"
            + PcssShadow.glsl(SETTINGS)
            + """
            void main() {
                float u = 0.2 + 0.6 * gl_FragCoord.x / float(uSamples);
                fragColor = vec4(pcssShadow(uMap, 512, vec2(u, 0.5), uReceiver), 0.0, 0.0, 1.0);
            }
            """;

    @Test
    void gpuPenumbraGrowsProportionallyWithContactDistanceAndMatchesTheCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            ShaderProgram occluder = new ShaderProgram(VERTEX, OCCLUDER_FRAGMENT);
            ShaderProgram receiver = new ShaderProgram(VERTEX, RECEIVER_FRAGMENT);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            int mapTex = target(MAP, MAP);
            int mapFbo = fbo(mapTex);
            int outTex = target(SAMPLES, 1);
            int outFbo = fbo(outTex);

            float[] distances = {0.05f, 0.1f, 0.2f, 0.4f, 0.8f};
            double[] widths = new double[distances.length];
            double[] ratios = new double[distances.length];
            for (int i = 0; i < distances.length; i++) {
                float h = distances[i];
                // 1) Schattenkarte rendern: leer = 2,0; Okkluder links der Mitte in Tiefe 1 - h
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, mapFbo);
                GL11.glViewport(0, 0, MAP, MAP);
                GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{2.0f, 0.0f, 0.0f, 1.0f});
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(0, 0, MAP / 2, MAP);
                occluder.bind();
                occluder.setUniformFloat("uDepth", 1.0f - h);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                occluder.unbind();
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                // 2) PCSS-Empfängerzeile
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, outFbo);
                GL11.glViewport(0, 0, SAMPLES, 1);
                receiver.bind();
                receiver.setUniformInt("uMap", 0);
                receiver.setUniformFloat("uReceiver", 1.0f);
                receiver.setUniformInt("uSamples", SAMPLES);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, mapTex);
                long nanos = gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
                receiver.unbind();
                float[] gpu = read(SAMPLES);
                gl.assertNoGlError();

                // CPU-Referenz mit derselben Szene
                float[] depth = new float[MAP * MAP];
                for (int y = 0; y < MAP; y++) {
                    for (int x = 0; x < MAP; x++) {
                        depth[y * MAP + x] = x < MAP / 2 ? 1.0f - h : 2.0f;
                    }
                }
                ShadowMap map = new ShadowMap(MAP, depth);
                double sumDiff = 0;
                double maxDiff = 0;
                for (int s = 0; s < SAMPLES; s++) {
                    float u = 0.2f + 0.6f * (s + 0.5f) / SAMPLES;
                    double d = Math.abs(gpu[s] - PcssShadow.shadow(map, SETTINGS, u, 0.5f, 1.0f));
                    sumDiff += d;
                    maxDiff = Math.max(maxDiff, d);
                }
                widths[i] = width1090(gpu);
                ratios[i] = widths[i] / h;
                System.out.printf("[#1630 GPU] %s h=%.2f: Breite(10-90 %%) %.5f UV, GPU vs. CPU mittlere Abw. %.5f, "
                        + "max. %.4f, Pass %.3f ms%n", gl.renderer(), h, widths[i], sumDiff / SAMPLES, maxDiff,
                        nanos / 1e6);
                assertTrue(sumDiff / SAMPLES < 0.003, "GPU = CPU-Referenz, mittlere Abweichung " + sumDiff / SAMPLES);
                assertTrue(maxDiff < 0.05, "GPU = CPU-Referenz, max. Abweichung " + maxDiff);
            }
            double mean = Arrays.stream(ratios).average().orElseThrow();
            double maxDev = Arrays.stream(ratios).map(r -> Math.abs(r / mean - 1.0)).max().orElseThrow();
            for (int i = 1; i < widths.length; i++) {
                assertTrue(widths[i] > widths[i - 1], "Penumbra wächst mit der Kontakt-Distanz");
            }
            System.out.printf("[#1630 GPU] Breite/Distanz = %s, max. Abweichung vom Mittel %.2f %%%n",
                    Arrays.toString(ratios), maxDev * 100.0);
            assertTrue(maxDev < 0.08, "Penumbra-Breite proportional zur Distanz: max. Abweichung " + maxDev);

            occluder.dispose();
            receiver.dispose();
            GL30.glDeleteFramebuffers(new int[]{mapFbo, outFbo});
            GL11.glDeleteTextures(new int[]{mapTex, outTex});
            GL30.glDeleteVertexArrays(vao);
            assertEquals(0, GL11.glGetError());
        }
    }

    private static double width1090(float[] p) {
        double du = 0.6 / p.length;
        return crossing(p, 0.9f, du) - crossing(p, 0.1f, du);
    }

    private static double crossing(float[] p, float level, double du) {
        int last = p.length - 1;
        while (last > 0 && p[last - 1] >= level) {
            last--;
        }
        double a = p[Math.max(0, last - 1)];
        double b = p[last];
        double frac = b == a ? 0.0 : (level - a) / (b - a);
        return 0.2 + du * (Math.max(0, last - 1) + 0.5 + frac);
    }

    private static int target(int w, int h) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, w, h, 0, GL11.GL_RED, GL11.GL_FLOAT,
                (ByteBuffer) null);
        return tex;
    }

    private static int fbo(int tex) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        return fbo;
    }

    private static float[] read(int n) {
        FloatBuffer fb = MemoryUtil.memAllocFloat(n);
        GL11.glReadPixels(0, 0, n, 1, GL11.GL_RED, GL11.GL_FLOAT, fb);
        float[] out = new float[n];
        fb.get(out);
        MemoryUtil.memFree(fb);
        return out;
    }
}
