package de.swfdtf.gpu;

import de.swfdtf.graphics.AreaLight2D;
import de.swfdtf.graphics.EnvProbe2D;
import de.swfdtf.graphics.HeightGrid;
import de.swfdtf.graphics.HeightToNormalPass;
import de.swfdtf.graphics.LightGrid2D;
import de.swfdtf.graphics.ParallaxHeightShadow;
import de.swfdtf.graphics.SelectiveEmissionPass;
import de.swfdtf.graphics.SunShadow2D;
import de.swfdtf.graphics.WrapLight2D;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Nachweise zu {@code #1452}, {@code #1453}, {@code #1455}–{@code #1460} (OpenGL 4.1). */
class Ch03Lighting2DGpuTest {

    private static final int W = 64;
    private static final int H = 48;

    /** Zeichnet ein Vollbild-Dreieck in ein neues RGBA32F-Ziel und liefert die Textur. */
    private static int pass(int program, int width, int height) {
        int target = GlPassSupport.texture(GL30.GL_RGBA32F, width, height, GL11.GL_RGBA, null);
        GlPassSupport.framebuffer(target, width, height);
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        return target;
    }

    private static float[] rgba(int width, int height) {
        return GlPassSupport.read(width, height, GL11.GL_RGBA, 4);
    }

    private static int program(String fragment) {
        int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
        GL20.glUseProgram(prog);
        return prog;
    }

    private static int at(int program, String name) {
        return GL20.glGetUniformLocation(program, name);
    }

    @Test
    void areaLightStripeAndAnalyticDiffuseOnGpu() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int prog = program(AreaLight2D.FRAGMENT_GLSL);
            GL20.glUniform4f(at(prog, "uShape"), 8, 24.5f, 56, 24.5f);
            GL20.glUniform1f(at(prog, "uHeight"), 12);
            GL20.glUniform1f(at(prog, "uShininess"), 64);
            pass(prog, W, H);
            float[] out = rgba(W, H);
            AreaLight2D.Segment tube = new AreaLight2D.Segment(8, 24.5, 56, 24.5, 12, 0);
            for (int x = 8; x < 56; x++) {
                assertEquals(1.0f, out[4 * (24 * W + x) + 1], 1e-4f, "Streifen bei " + x);
                double expected = AreaLight2D.diffuse(tube, x + 0.5, 10.5, new double[] {0, 0, 1});
                assertEquals(expected, out[4 * (10 * W + x)], 1e-3);
            }
            GL20.glUseProgram(prog);
            GL20.glUniform1i(at(prog, "uType"), 1);
            GL20.glUniform4f(at(prog, "uShape"), 16, 16, 48, 32);
            pass(prog, W, H);
            float expected = (float) AreaLight2D.diffuse(new AreaLight2D.Rect(16, 16, 48, 32, 12), 5.5, 7.5,
                    new double[] {0, 0, 1});
            assertEquals(expected, rgba(W, H)[4 * (7 * W + 5)], 1e-3f);
            gl.assertNoGlError();
        }
    }

    @Test
    void reliefShadowOnGpuMatchesCpu() {
        float[] heights = new float[W * H];
        for (int y = 0; y < H; y++) {
            Arrays.fill(heights, y * W + 20, y * W + 24, 1.0f);
        }
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int tex = GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, heights);
            int prog = program(ParallaxHeightShadow.FRAGMENT_GLSL);
            GL20.glUniform1f(at(prog, "uScale"), 8);
            GL20.glUniform3f(at(prog, "uLight"), 4, 20.3f, 18);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, W, H);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] out = rgba(W, H);
            float[] cpu = ParallaxHeightShadow.visibility(new HeightGrid(W, H, heights, false), 8, 4, 20.3f, 18);
            int differing = 0;
            int shadowed = 0;
            for (int i = 0; i < W * H; i++) {
                differing += out[4 * i] != cpu[i] ? 1 : 0;
                shadowed += out[4 * i] == 0 ? 1 : 0;
            }
            assertTrue(shadowed > 200, "Schatten " + shadowed);
            assertTrue(differing <= W * H / 200, "Abweichungen " + differing);
            gl.assertNoGlError();
        }
    }

    @Test
    void emissionOnlyBloomFromMrtLeavesWhiteUiUntouched() {
        int w = 64;
        int h = 32;
        try (GlTestContext gl = GlTestContext.create(w, h)) {
            int color = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
            int emission = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(color, w, h);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D,
                    emission, 0);
            GL20.glDrawBuffers(new int[] {GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1});
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
            GL30.glClearBufferfv(GL11.GL_COLOR, 1, new float[4]);
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(10, 8, 16, 16);
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[] {1, 1, 1, 1});
            GL11.glScissor(36, 10, 8, 10);
            GL30.glClearBufferfv(GL11.GL_COLOR, 1, new float[] {4, 4, 4, 1});
            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            int blur = program(SelectiveEmissionPass.BLUR_FRAGMENT_GLSL);
            GL20.glUniform1i(at(blur, "uRadius"), 8);
            GL20.glUniform2i(at(blur, "uStep"), 1, 0);
            int horizontal = drawWith(blur, w, h, emission);
            GL20.glUniform2i(at(blur, "uStep"), 0, 1);
            int bloom = drawWith(blur, w, h, horizontal);
            int composite = program(SelectiveEmissionPass.COMPOSITE_FRAGMENT_GLSL);
            GL20.glUniform1i(at(composite, "uBloom"), 1);
            GL20.glUniform1f(at(composite, "uStrength"), 1);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bloom);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            drawWith(composite, w, h, color);
            float[] out = rgba(w, h);

            float[] cpuColor = new float[3 * w * h];
            float[] cpuEmission = new float[3 * w * h];
            for (int y = 8; y < 24; y++) {
                Arrays.fill(cpuColor, 3 * (y * w + 10), 3 * (y * w + 26), 1.0f);
            }
            for (int y = 10; y < 20; y++) {
                Arrays.fill(cpuEmission, 3 * (y * w + 36), 3 * (y * w + 44), 4.0f);
            }
            float[] cpu = SelectiveEmissionPass.composite(cpuColor, cpuEmission, w, h, 8, 1);
            for (int i = 0; i < w * h; i++) {
                assertEquals(cpu[3 * i], out[4 * i], 1e-4f, "Pixel " + i);
            }
            assertEquals(1.0f, out[4 * (15 * w + 12)], 0.0f, "UI ohne Halo");
            assertEquals(0.0f, out[4 * (15 * w + 8)], 0.0f, "kein Saum neben der UI");
            gl.assertNoGlError();
        }
    }

    private static int drawWith(int program, int w, int h, int source) {
        int target = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
        GlPassSupport.framebuffer(target, w, h);
        GL20.glUseProgram(program);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        return target;
    }

    @Test
    void sunShadowCascadeOnGpuMatchesCpu() {
        List<SunShadow2D.Occluder> occluders = List.of(new SunShadow2D.Occluder(5000, 100, 5040, 110),
                new SunShadow2D.Occluder(5030, 90, 5070, 95));
        SunShadow2D sun = new SunShadow2D(0.6, 0.8, 2, 1024, 1.0);
        sun.render(5040, 140, occluders);
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int tex = GlPassSupport.texture(GL30.GL_R32F, 1024, 1, GL11.GL_RED, sun.depthMap(0));
            int prog = program(SunShadow2D.FRAGMENT_GLSL);
            GL20.glUniform2f(at(prog, "uDir"), 0.6f, 0.8f);
            GL20.glUniform2f(at(prog, "uOrigin"), 5016, 116);
            GL20.glUniform1f(at(prog, "uTexel"), 1);
            GL20.glUniform1i(at(prog, "uFirst"), Math.toIntExact(sun.firstTexel(0)));
            drawWith(prog, W, H, tex);
            float[] out = rgba(W, H);
            int shadowed = 0;
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    float v = out[4 * (y * W + x)];
                    assertEquals(sun.visibility(5016.5 + x, 116.5 + y), v, 0.01, x + "," + y);
                    shadowed += v < 0.5f ? 1 : 0;
                }
            }
            assertTrue(shadowed > 100 && shadowed < W * H - 100, "Schatten " + shadowed);
            gl.assertNoGlError();
        }
    }

    @Test
    void gpuLightPassWith512LightsStaysBelowOneAndAHalfMillisecondsAt1080p() {
        int w = 1920;
        int h = 1080;
        int count = 512;
        Random rnd = new Random(1457);
        float[] lights = new float[count * LightGrid2D.STRIDE];
        for (int i = 0; i < count; i++) {
            float[] l = {rnd.nextFloat() * w, rnd.nextFloat() * h, 48 + rnd.nextFloat() * 48,
                rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()};
            System.arraycopy(l, 0, lights, i * LightGrid2D.STRIDE, l.length);
        }
        try (GlTestContext gl = GlTestContext.create(64, 64); LightGrid2D.GlPass lightPass = new LightGrid2D.GlPass()) {
            int target = GlPassSupport.texture(GL30.GL_R11F_G11F_B10F, w, h, GL11.GL_RGB, null);
            GlPassSupport.framebuffer(target, w, h);
            LightGrid2D grid = new LightGrid2D(w, h);
            long[] cpu = new long[41];
            long[] gpu = new long[41];
            for (int i = -10; i < cpu.length; i++) {
                long start = System.nanoTime();
                grid.bin(lights, count);
                long binned = System.nanoTime() - start;
                long time = gl.gpuTimeNanos(() -> lightPass.render(grid));
                GL11.glFinish();
                if (i >= 0) {
                    cpu[i] = binned;
                    gpu[i] = time;
                }
            }
            float[] out = rgba(w, h);
            for (int p = 0; p < 2000; p++) {
                int x = rnd.nextInt(w);
                int y = rnd.nextInt(h);
                float[] expected = grid.shade(x, y);
                for (int c = 0; c < 3; c++) {
                    assertEquals(expected[c], out[4 * (y * w + x) + c], 0.02f + 0.03f * expected[c]);
                }
            }
            Arrays.sort(cpu);
            Arrays.sort(gpu);
            double total = (cpu[20] + gpu[20]) / 1e6;
            System.out.printf(java.util.Locale.ROOT,
                    "[#1457 GPU] %s: Binning %.3f ms CPU, Light-Pass %.3f ms GPU, Summe %.3f ms%n",
                    gl.renderer(), cpu[20] / 1e6, gpu[20] / 1e6, total);
            int cores = Runtime.getRuntime().availableProcessors();
            double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            if (cores >= 8 && load < cores * 0.75) {
                // Zugesichert ist nur die GPU-Zeit; mit CPU-Binning liegt die Summe auf dem M3 knapp darüber.
                assertTrue(gpu[20] / 1e6 <= 1.5, "Light-Pass " + gpu[20] / 1e6 + " ms");
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void wrapLightEnvProbeAndHeightNormalsOnGpuMatchCpu() {
        float[] thickness = new float[W * H];
        float[] cone = new float[W * H];
        for (int i = 0; i < W * H; i++) {
            thickness[i] = (i % W) / (float) W;
            cone[i] = (float) Math.max(0, 1 - Math.hypot(i % W - 32, i / W - 24) / 20);
        }
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int wrap = program(WrapLight2D.FRAGMENT_GLSL);
            GL20.glUniform3f(at(wrap, "uAlbedo"), 0.9f, 0.7f, 0.6f);
            GL20.glUniform3f(at(wrap, "uNormal"), 0, 0, 1);
            GL20.glUniform3f(at(wrap, "uLightDir"), 0.3f, 0.2f, -1);
            GL20.glUniform3f(at(wrap, "uLightColor"), 4, 2.4f, 1.2f);
            GL20.glUniform1f(at(wrap, "uWrap"), 0.5f);
            drawWith(wrap, W, H, GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, thickness));
            float[] out = rgba(W, H);
            double[] expected = WrapLight2D.shade(new double[] {0.9, 0.7, 0.6}, new double[] {0, 0, 1},
                    new double[] {0.3, 0.2, -1}, new double[] {4, 2.4, 1.2}, 0.5, thickness[10]);
            assertEquals(expected[0], out[40], 1e-4);

            EnvProbe2D probe = EnvProbe2D.capture(0, 0, List.of(new EnvProbe2D.Emitter(-60, 10, 40, 15, 3, 1, 2)));
            int env = program(EnvProbe2D.FRAGMENT_GLSL);
            GL20.glUniform3f(at(env, "uNormal"), -0.47f, 0.08f, 0.88f);
            GL20.glUniform3f(at(env, "uTint"), 1, 1, 1);
            drawWith(env, W, H, GlPassSupport.texture(GL30.GL_RGB32F, EnvProbe2D.WIDTH, EnvProbe2D.HEIGHT,
                    GL11.GL_RGB, probe.panorama()));
            double len = Math.sqrt(0.47 * 0.47 + 0.08 * 0.08 + 0.88 * 0.88);
            double[] n = {-0.47 / len, 0.08 / len, 0.88 / len};
            float[] reflected = probe.sample(2 * n[2] * n[0], 2 * n[2] * n[1], 2 * n[2] * n[2] - 1);
            float[] gpu = rgba(W, H);
            assertTrue(reflected[0] > 0.5f);
            for (int c = 0; c < 3; c++) {
                assertEquals(reflected[c], gpu[c], 0.02f);
            }

            int normals = program(HeightToNormalPass.FRAGMENT_GLSL);
            GL20.glUniform1f(at(normals, "uStrength"), 20);
            GL20.glUniform1f(at(normals, "uSide"), 3);
            GL20.glUniform1f(at(normals, "uCenter"), 10);
            drawWith(normals, W, H, GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, cone));
            float[] baked = rgba(W, H);
            float[] cpu = HeightToNormalPass.generate(new HeightGrid(W, H, cone, false),
                    HeightToNormalPass.Kernel.SCHARR, 20);
            for (int i = 0; i < W * H; i++) {
                for (int c = 0; c < 3; c++) {
                    assertEquals(cpu[3 * i + c], baked[4 * i + c], 1e-4f);
                }
                double l = Math.sqrt(baked[4 * i] * baked[4 * i] + baked[4 * i + 1] * baked[4 * i + 1]
                        + baked[4 * i + 2] * baked[4 * i + 2]);
                assertEquals(1.0, l, 1e-4);
            }
            gl.assertNoGlError();
        }
    }
}
