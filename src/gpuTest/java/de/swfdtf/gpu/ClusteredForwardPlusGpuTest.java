package de.swfdtf.gpu;

import de.swfdtf.graphics.ClusteredForwardPlus;
import de.swfdtf.graphics.ClusteredForwardPlusRenderer;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clustered Forward+ auf echter GPU ({@code #1624}): 256 dynamische Punktlichter, 1920×1080, GPU-Zeit per
 * {@code GL_TIME_ELAPSED} und Ausleuchtung gegen den Brute-Force-Referenzshader.
 */
class ClusteredForwardPlusGpuTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final double FOV = 60.0;
    private static final double ASPECT = (double) W / H;
    private static final double NEAR = 0.1;
    private static final double FAR = 200.0;
    private static final int GX = 192;
    private static final int GY = 108;
    private static final float[] ALBEDO = {0.8f, 0.75f, 0.7f};

    /** Bildschirmfüllende Höhenfeld-Oberfläche im View-Space (Tiefe 2..~95), je Vertex Position und Normale. */
    private static float[] surface() {
        double tan = Math.tan(Math.toRadians(FOV) * 0.5);
        double[][] p = new double[(GX + 1) * (GY + 1)][];
        for (int j = 0; j <= GY; j++) {
            for (int i = 0; i <= GX; i++) {
                double u = (double) i / GX;
                double v = (double) j / GY;
                double d = 4.0 + 70.0 * (1.0 - v) * (1.0 - v) + 8.0 * Math.sin(u * 9.0) * Math.cos(v * 7.0) + 8.0;
                double ndcX = u * 2.0 - 1.0;
                double ndcY = v * 2.0 - 1.0;
                p[j * (GX + 1) + i] = new double[] {ndcX * d * tan * ASPECT, ndcY * d * tan, -d};
            }
        }
        float[] out = new float[p.length * 6];
        for (int j = 0; j <= GY; j++) {
            for (int i = 0; i <= GX; i++) {
                double[] a = p[j * (GX + 1) + Math.min(GX, i + 1)];
                double[] b = p[j * (GX + 1) + Math.max(0, i - 1)];
                double[] c = p[Math.min(GY, j + 1) * (GX + 1) + i];
                double[] e = p[Math.max(0, j - 1) * (GX + 1) + i];
                double ux = a[0] - b[0];
                double uy = a[1] - b[1];
                double uz = a[2] - b[2];
                double vx = c[0] - e[0];
                double vy = c[1] - e[1];
                double vz = c[2] - e[2];
                double nx = uy * vz - uz * vy;
                double ny = uz * vx - ux * vz;
                double nz = ux * vy - uy * vx;
                double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nz < 0) {
                    len = -len;
                }
                int k = j * (GX + 1) + i;
                double[] q = p[k];
                out[k * 6] = (float) q[0];
                out[k * 6 + 1] = (float) q[1];
                out[k * 6 + 2] = (float) q[2];
                out[k * 6 + 3] = (float) (nx / len);
                out[k * 6 + 4] = (float) (ny / len);
                out[k * 6 + 5] = (float) (nz / len);
            }
        }
        return out;
    }

    private static int[] indices() {
        int[] idx = new int[GX * GY * 6];
        int o = 0;
        for (int j = 0; j < GY; j++) {
            for (int i = 0; i < GX; i++) {
                int a = j * (GX + 1) + i;
                idx[o++] = a;
                idx[o++] = a + 1;
                idx[o++] = a + GX + 2;
                idx[o++] = a;
                idx[o++] = a + GX + 2;
                idx[o++] = a + GX + 1;
            }
        }
        return idx;
    }

    /** 256 Punktlichter knapp über der Oberfläche; {@code t} bewegt sie (dynamische Lichter). */
    private static void placeLights(ClusteredForwardPlus grid, float[] mesh, double t) {
        grid.clearLights();
        SplittableRandom rnd = new SplittableRandom(1624);
        int vertices = mesh.length / 6;
        for (int i = 0; i < 256; i++) {
            int k = rnd.nextInt(vertices);
            double lift = 0.3 + rnd.nextDouble() * 1.5;
            double phase = rnd.nextDouble() * Math.PI * 2.0;
            double x = mesh[k * 6] + mesh[k * 6 + 3] * lift + 0.8 * Math.sin(t + phase);
            double y = mesh[k * 6 + 1] + mesh[k * 6 + 4] * lift + 0.5 * Math.cos(t * 1.3 + phase);
            double z = mesh[k * 6 + 2] + mesh[k * 6 + 5] * lift;
            double range = 2.0 + rnd.nextDouble() * 10.0;
            grid.addPointLight(x, y, z, range, 0.2 + rnd.nextDouble(), 0.2 + rnd.nextDouble(),
                    0.2 + rnd.nextDouble());
        }
        grid.build();
    }

    private static float[] perspective() {
        double f = 1.0 / Math.tan(Math.toRadians(FOV) * 0.5);
        float[] m = new float[16];
        m[0] = (float) (f / ASPECT);
        m[5] = (float) f;
        m[10] = (float) ((FAR + NEAR) / (NEAR - FAR));
        m[11] = -1f;
        m[14] = (float) (2.0 * FAR * NEAR / (NEAR - FAR));
        return m;
    }

    @Test
    void twoHundredFiftySixDynamicPointLightsRenderUnderFourMsWithReferenceLighting() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, W, H, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                    (java.nio.ByteBuffer) null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    texture, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glViewport(0, 0, W, H);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);

            ClusteredForwardPlusRenderer renderer = new ClusteredForwardPlusRenderer();
            float[] mesh = surface();
            renderer.uploadMesh(mesh, indices());
            ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, ASPECT, NEAR, FAR);
            float[] projection = perspective();
            gl.assertNoGlError();

            // Zeitmessung: je Frame Lichter bewegen, Gitter bauen, hochladen und zeichnen.
            int frames = 40;
            long[] gpu = new long[frames];
            long[] cpu = new long[frames];
            for (int f = 0; f < frames + 5; f++) {
                long t0 = System.nanoTime();
                placeLights(grid, mesh, f * 0.05);
                long build = System.nanoTime() - t0;
                long nanos = gl.gpuTimeNanos(() -> {
                    renderer.uploadLights(grid);
                    GL11.glClearColor(0f, 0f, 0f, 1f);
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    renderer.draw(projection, W, H, ALBEDO, false);
                });
                if (f >= 5) {
                    gpu[f - 5] = nanos;
                    cpu[f - 5] = build;
                }
            }
            long[] bruteGpu = new long[10];
            for (int f = 0; f < bruteGpu.length; f++) {
                bruteGpu[f] = gl.gpuTimeNanos(() -> renderer.draw(projection, W, H, ALBEDO, true));
            }
            Arrays.sort(gpu);
            Arrays.sort(cpu);
            Arrays.sort(bruteGpu);
            double medianMs = gpu[frames / 2] / 1e6;
            System.out.printf("Forward+ GPU (%s): 256 Punktlichter 1920x1080, GPU-Zeit Median %.3f ms, best %.3f ms,"
                    + " max %.3f ms; CPU-Build Median %.3f ms; Brute-Force-Referenz Median %.3f ms; "
                    + "Indexliste %d Einträge%n", gl.renderer(), medianMs, gpu[0] / 1e6, gpu[frames - 1] / 1e6,
                    cpu[frames / 2] / 1e6, bruteGpu[5] / 1e6, grid.indexListSize());
            gl.assertNoGlError();
            double bestMs = gpu[0] / 1e6;
            assertTrue(bestMs < 4.0, "GPU-Zeit (best-of-" + frames + ") " + bestMs + " ms");

            // Ausleuchtung: Cluster-Shader gegen Brute-Force-Referenzshader, Frame für Frame.
            int mismatches = 0;
            double maxDiff = 0.0;
            long lit = 0;
            float[] clustered = new float[W * H * 4];
            float[] reference = new float[W * H * 4];
            for (int f = 0; f < 3; f++) {
                placeLights(grid, mesh, 1.0 + f * 0.7);
                renderer.uploadLights(grid);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                renderer.draw(projection, W, H, ALBEDO, false);
                GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_FLOAT, clustered);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                renderer.draw(projection, W, H, ALBEDO, true);
                GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_FLOAT, reference);
                for (int i = 0; i < clustered.length; i++) {
                    if (Float.floatToRawIntBits(clustered[i]) != Float.floatToRawIntBits(reference[i])) {
                        mismatches++;
                        maxDiff = Math.max(maxDiff, Math.abs(clustered[i] - reference[i]));
                    }
                    if (i % 4 == 0 && reference[i] + reference[i + 1] + reference[i + 2] > 0f) {
                        lit++;
                    }
                }
            }
            System.out.printf("Forward+ GPU: 3 Frames, %d beleuchtete Pixel, %d abweichende Kanäle (max |Δ| %.3g)%n",
                    lit, mismatches, maxDiff);
            gl.assertNoGlError();
            assertTrue(lit > 3L * W * H / 4, "zu wenig beleuchtete Pixel: " + lit);
            assertEquals(0, mismatches, "Cluster-Ausleuchtung muss bitgleich zur Referenz sein, max |Δ| " + maxDiff);

            renderer.dispose();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
        }
    }
}
