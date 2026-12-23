package de.swfdtf.gpu;

import de.swfdtf.graphics.AnamorphicBokehPass;
import de.swfdtf.graphics.CasSharpenPass;
import de.swfdtf.graphics.DepthNormalOutlinePass;
import de.swfdtf.graphics.DrsRenderTarget;
import de.swfdtf.graphics.PidResolutionController;
import de.swfdtf.graphics.TonalArtHatchPass;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Ch04A5PostGpuTest {

    private static GlTestContext context;

    @BeforeAll
    static void open() {
        context = GlTestContext.create(64, 64);
    }

    @AfterAll
    static void close() {
        context.close();
    }

    private static int texture(int width, int height, float[] rgba) {
        return GlPassSupport.texture(GL30.GL_RGBA32F, width, height, GL11.GL_RGBA, rgba);
    }

    private static float[] solid(int width, int height, float r, float g, float b, float a) {
        float[] out = new float[width * height * 4];
        for (int i = 0; i < out.length; i += 4) {
            out[i] = r;
            out[i + 1] = g;
            out[i + 2] = b;
            out[i + 3] = a;
        }
        return out;
    }

    @Test
    void bokehIsStretchedVerticallyBySqueezeRatio() {
        int size = 65;
        float[] point = solid(size, size, 0, 0, 0, 1);
        point[(32 * size + 32) * 4] = 1000;
        int source = texture(size, size, point);
        int coc = texture(size, size, solid(size, size, 12, 0, 0, 0));
        int target = texture(size, size, null);
        int fbo = GlPassSupport.framebuffer(target, size, size);
        try (AnamorphicBokehPass pass = new AnamorphicBokehPass()) {
            for (float squeeze : new float[] {2.0f, 1.5f}) {
                pass.render(source, coc, squeeze, fbo, size, size);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] out = GlPassSupport.read(size, size, GL11.GL_RGBA, 4);
                int halfWidth = 0;
                int halfHeight = 0;
                for (int i = 0; i < size; i++) {
                    if (out[(32 * size + i) * 4] > 0) {
                        halfWidth = Math.max(halfWidth, Math.abs(i - 32));
                    }
                    if (out[(i * size + 32) * 4] > 0) {
                        halfHeight = Math.max(halfHeight, Math.abs(i - 32));
                    }
                }
                assertEquals(12, halfWidth);
                assertEquals(squeeze, (double) halfHeight / halfWidth, 1e-9);
            }
        }
        context.assertNoGlError();
    }

    @Test
    void sharpeningAtSeventyFivePercentAddsContrastWithoutHalos() {
        int low = 96;
        int high = 128;
        float[] star = solid(low, low, 0, 0, 0, 1);
        for (int y = 0; y < low; y++) {
            for (int x = 0; x < low; x++) {
                double white = 0;
                for (int s = 0; s < 16; s++) {
                    double a = Math.atan2(y + (s / 4 + 0.5) / 4 - low / 2.0, x + (s % 4 + 0.5) / 4 - low / 2.0);
                    white += Math.sin(18 * a) > 0 ? 1.0 / 16 : 0;
                }
                float v = (float) (0.15 + 0.7 * white);
                Arrays.fill(star, (y * low + x) * 4, (y * low + x) * 4 + 3, v);
            }
        }
        int source = texture(low, low, star);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        int fbo = GlPassSupport.framebuffer(texture(high, high, null), high, high);
        int referenceFbo = GlPassSupport.framebuffer(texture(high, high, null), high, high);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, GlPassSupport.framebuffer(source, low, low));
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, referenceFbo);
        GL30.glBlitFramebuffer(0, 0, low, low, 0, 0, high, high, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, referenceFbo);
        float[] reference = GlPassSupport.read(high, high, GL11.GL_RGBA, 4);
        try (CasSharpenPass pass = new CasSharpenPass()) {
            pass.render(source, 1.0f, fbo, high, high);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        float[] out = GlPassSupport.read(high, high, GL11.GL_RGBA, 4);
        double before = 0;
        double after = 0;
        for (int y = 1; y < high - 1; y++) {
            for (int x = 1; x < high - 1; x++) {
                int i = (y * high + x) * 4;
                float min = reference[i];
                float max = reference[i];
                for (int n : new int[] {i - 4, i + 4, i - high * 4, i + high * 4}) {
                    min = Math.min(min, reference[n]);
                    max = Math.max(max, reference[n]);
                }
                assertTrue(out[i] >= min - 0.01f && out[i] <= max + 0.01f, "Halo bei " + x + "," + y);
                before += Math.pow(reference[i + 4] - reference[i], 2);
                after += Math.pow(out[i + 4] - out[i], 2);
            }
        }
        assertTrue(after > before * 1.05, "schärfer: " + after / before);
        context.assertNoGlError();
    }

    @Test
    void dynamicResolutionHoldsGpuBudgetAndKeepsUiSharp() {
        int size = 1024;
        int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, """
                #version 330 core
                in vec2 vUv;
                out vec4 c;
                void main() {
                    float v = vUv.x;
                    for (int i = 0; i < 300; ++i) {
                        v = fract(sin(v * 12.9898 + float(i)) * 43758.5453);
                    }
                    c = vec4(v, v, v, 1.0);
                }
                """);
        int vao = GL30.glGenVertexArrays();
        int output = GlPassSupport.framebuffer(texture(size, size, null), size, size);
        try (DrsRenderTarget target = new DrsRenderTarget(size, size)) {
            PidResolutionController pid = new PidResolutionController(1_000_000_000L);
            Runnable scene = () -> {
                GL20.glUseProgram(program);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            };
            long[] full = new long[60];
            for (int i = 0; i < full.length; i++) {
                target.beginScene(pid);
                full[i] = context.gpuTimeNanos(scene);
            }
            Arrays.sort(full);
            long budget = (long) (full[30] * 0.7);
            PidResolutionController drs = new PidResolutionController(budget);
            long[] settled = new long[300];
            for (int frame = 0; frame < 450; frame++) {
                target.beginScene(drs);
                long nanos = context.gpuTimeNanos(scene);
                drs.update(nanos);
                if (frame >= 150) {
                    settled[frame - 150] = nanos;
                }
                target.present(output);
            }
            // UI nach der Szene: eine 1 px breite Linie bleibt trotz Skalierung exakt 1 px.
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(500, 0, 1, size);
            GL11.glClearColor(1, 0, 0, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glClearColor(0, 0, 0, 0);
            float[] out = GlPassSupport.read(size, size, GL11.GL_RGBA, 4);
            assertEquals(1f, out[(10 * size + 500) * 4], 1e-4f);
            assertEquals(0f, out[(10 * size + 500) * 4 + 1], 1e-4f);
            assertTrue(out[(10 * size + 501) * 4 + 1] == out[(10 * size + 501) * 4]);
            assertTrue(drs.scale() < 0.99 && drs.scale() >= PidResolutionController.MIN_SCALE);
            int cores = Runtime.getRuntime().availableProcessors();
            assumeTrue(cores >= 8
                    && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75);
            Arrays.sort(settled);
            long p95 = settled[(int) (settled.length * 0.95)];
            System.out.println("DRS budget=" + budget + " p50=" + settled[150] + " p95=" + p95
                    + " scale=" + drs.scale());
            assertTrue(Math.abs(p95 - budget) <= budget * 0.05, "p95 " + p95 + " Ziel " + budget);
        }
        context.assertNoGlError();
    }

    /** Strahlt zwei Würfel in Normale+Tiefe; {@code faces} erhält je Pixel die Flächennummer. */
    private static float[] raycast(int w, int h, double yaw, double pitch, int[] faces) {
        double[][] cubes = {{-1.1, 0, -4, 0.5}, {2.4, 0, -9, 1.0}};
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double[][] axes = {{cy, 0, -sy}, {sy * sp, cp, cy * sp}, {sy * cp, -sp, cy * cp}};
        float[] out = solid(w, h, 0, 0, 0, 100);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] dir = {(x + 0.5 - w / 2.0) / w, (y + 0.5 - h / 2.0) / w, -1};
                double nearest = 100;
                for (int c = 0; c < cubes.length; c++) {
                    double enter = -1e9;
                    double exit = 1e9;
                    int face = 0;
                    for (int a = 0; a < 3; a++) {
                        double o = 0;
                        double d = 0;
                        for (int k = 0; k < 3; k++) {
                            o -= cubes[c][k] * axes[a][k];
                            d += dir[k] * axes[a][k];
                        }
                        double t0 = (-cubes[c][3] - o) / d;
                        double t1 = (cubes[c][3] - o) / d;
                        if (Math.min(t0, t1) > enter) {
                            enter = Math.min(t0, t1);
                            face = a * 2 + (d > 0 ? 0 : 1);
                        }
                        exit = Math.min(exit, Math.max(t0, t1));
                    }
                    if (enter < exit && enter > 0 && enter < nearest) {
                        nearest = enter;
                        int i = (y * w + x) * 4;
                        double sign = face % 2 == 0 ? -1 : 1;
                        for (int k = 0; k < 3; k++) {
                            out[i + k] = (float) (sign * axes[face / 2][k]);
                        }
                        out[i + 3] = (float) enter;
                        faces[y * w + x] = 1 + c * 6 + face;
                    }
                }
            }
        }
        return out;
    }

    @Test
    void outlineWidthIsConstantAndCubeEdgesHaveNoGaps() {
        int w = 320;
        int h = 160;
        int color = texture(w, h, solid(w, h, 1, 1, 1, 1));
        int fbo = GlPassSupport.framebuffer(texture(w, h, null), w, h);
        try (DepthNormalOutlinePass pass = new DepthNormalOutlinePass()) {
            for (int width = 1; width <= 3; width++) {
                int[] faces = new int[w * h];
                pass.render(texture(w, h, raycast(w, h, 0, 0, faces)), color, width, fbo, w, h);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] flat = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
                int runs = 0;
                int run = 0;
                for (int x = 0; x < w; x++) {
                    if (flat[(h / 2 * w + x) * 4] < 0.5f) {
                        run++;
                    } else if (run > 0) {
                        assertEquals(width, run, "Linienbreite bei x=" + x);
                        runs++;
                        run = 0;
                    }
                }
                assertTrue(runs >= 4, "Kanten von Nah- und Fernwürfel: " + runs);
                faces = new int[w * h];
                pass.render(texture(w, h, raycast(w, h, 0.6, 0.5, faces)), color, width, fbo, w, h);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] turned = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
                int boundary = 0;
                for (int y = 1; y < h - 1; y++) {
                    for (int x = 1; x < w - 1; x++) {
                        int i = y * w + x;
                        if (faces[i] != faces[i + 1] || faces[i] != faces[i + w]) {
                            boundary++;
                            assertTrue(turned[i * 4] < 0.5f, "Riss bei " + x + "," + y);
                        }
                    }
                }
                assertTrue(boundary > 200);
            }
        }
        context.assertNoGlError();
    }

    @Test
    void hatchingBlendsSixLevelsContinuously() {
        int n = TonalArtHatchPass.SIZE;
        int fbo = GlPassSupport.framebuffer(texture(n, n, null), n, n);
        int front = texture(n, n, solid(n, n, 0, 0, 1, 0));
        int side = texture(n, n, solid(n, n, 1, 0, 0, 0));
        int color = texture(n, n, solid(n, n, 1, 1, 1, 1));
        try (TonalArtHatchPass pass = new TonalArtHatchPass()) {
            float[] previous = null;
            double[] means = new double[121];
            for (int step = 0; step <= 120; step++) {
                float light = 1 - step / 120f;
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, color);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, n, n, GL11.GL_RGBA, GL11.GL_FLOAT,
                        solid(n, n, light, light, light, 1));
                pass.render(color, front, fbo, n, n);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] out = GlPassSupport.read(n, n, GL11.GL_RGBA, 4);
                for (int i = 0; i < out.length; i += 4) {
                    means[step] += out[i] / (double) (n * n);
                    if (previous != null) {
                        assertTrue(Math.abs(out[i] - previous[i]) <= 0.06f, "Sprung bei Stufe " + step);
                    }
                }
                previous = out;
            }
            assertEquals(1.0, means[0], 1e-3);
            for (int step = 1; step <= 120; step++) {
                assertTrue(means[step] <= means[step - 1] + 1e-4, "monoton");
            }
            for (int level = 1; level <= TonalArtHatchPass.LEVELS; level++) {
                assertTrue(means[(level - 1) * 20] - means[level * 20] > 0.02, "Stufe " + level + " dichter");
            }
            pass.render(color, side, fbo, n, n);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            assertTrue(!Arrays.equals(previous, GlPassSupport.read(n, n, GL11.GL_RGBA, 4)), "richtungsabhängig");
        }
        context.assertNoGlError();
    }
}
