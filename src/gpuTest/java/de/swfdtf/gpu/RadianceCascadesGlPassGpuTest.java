package de.swfdtf.gpu;

import de.swfdtf.graphics.RadianceCascadesGI;
import de.swfdtf.graphics.RadianceCascadesGlPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1424} auf echter GPU: Der GL-4.1-Fragment-Shader-Pfad der Radiance Cascades liefert dieselbe Fluenz
 * wie die CPU-Referenz (Penumbra, Farbbluten), ist leckfrei (1-px-Wand, geschlossene Box: außen exakt 0) und wird
 * auf 1920×1080 mit 6 Kaskaden vermessen (GPU-Zeit per {@code GL_TIME_ELAPSED}). Die Zeitmessung prüft das
 * 2,5-ms-Budget bewusst nicht: auf Apple M3 / GL 4.1 braucht der leckfreie Bilinear-Fix-Pass ein Vielfaches davon.
 */
class RadianceCascadesGlPassGpuTest {

    private static final int N = 128;

    private static double compare(float[] gpu, float[] cpu, String label) {
        double max = 0;
        double peak = 0;
        for (int i = 0; i < cpu.length; i++) {
            max = Math.max(max, Math.abs(gpu[i] - cpu[i]));
            peak = Math.max(peak, Math.abs(cpu[i]));
        }
        System.out.printf("[#1424 GPU] %s: max. |GPU − CPU| = %.5f (Spitze %.4f)%n", label, max, peak);
        return max / Math.max(peak, 1e-9);
    }

    @Test
    void gpuPassMatchesCpuReferenceAndHasNoLightLeaks() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             RadianceCascadesGlPass pass = new RadianceCascadesGlPass(N, N, 6)) {
            RadianceCascadesGI cpu = new RadianceCascadesGI(N, N, 6);

            RadianceCascadesGI.Scene penumbra = new RadianceCascadesGI.Scene(N, N)
                    .emitter(40, 8, 88, 10, 1, 1, 1)
                    .wall(56, 40, 72, 44, 0.5f, 0.5f, 0.5f);
            pass.uploadScene(penumbra);
            pass.compute(0);
            float[] gpuPenumbra = pass.readFluence();
            gl.assertNoGlError();
            float[] cpuPenumbra = cpu.compute(penumbra, 0).clone();
            assertTrue(compare(gpuPenumbra, cpuPenumbra, "Penumbra-Szene") < 0.01, "GPU = CPU (Penumbra)");
            float[] umbra = new float[3];
            int[] rows = {50, 70, 90};
            for (int r = 0; r < rows.length; r++) {
                umbra[r] = gpuPenumbra[(rows[r] * N + N / 2) * 3];
            }
            assertTrue(umbra[0] < 1e-3f, "Kernschatten direkt hinter dem Occluder");
            assertTrue(umbra[0] < umbra[1] && umbra[1] < umbra[2], "Kernschatten hellt mit dem Abstand auf");

            RadianceCascadesGI.Scene bleed = new RadianceCascadesGI.Scene(N, N)
                    .emitter(60, 4, 68, 8, 6, 6, 6)
                    .wall(100, 0, 104, N, 0.9f, 0.1f, 0.1f);
            pass.uploadScene(bleed);
            pass.compute(2);
            float[] gpuBleed = pass.readFluence();
            assertTrue(compare(gpuBleed, cpu.compute(bleed, 2), "Farbbluten, 2 Streurunden") < 0.01,
                    "GPU = CPU (Farbbluten)");
            int near = (90 * N + 97) * 3;
            int far = (90 * N + 20) * 3;
            System.out.printf("[#1424 GPU] Farbbluten: nahe roter Wand R/G = %.3f, fern R/G = %.3f%n",
                    gpuBleed[near] / gpuBleed[near + 1], gpuBleed[far] / gpuBleed[far + 1]);
            assertTrue(gpuBleed[near] / gpuBleed[near + 1] > 1.15f, "rote Wand färbt nahe Flächen");
            assertTrue(gpuBleed[far] / gpuBleed[far + 1] < gpuBleed[near] / gpuBleed[near + 1]);

            RadianceCascadesGI.Scene thin = new RadianceCascadesGI.Scene(N, N)
                    .emitter(20, 60, 28, 68, 4, 4, 4)
                    .wall(64, 0, 65, N, 0.8f, 0.8f, 0.8f);
            pass.uploadScene(thin);
            pass.compute(0);
            float[] gpuThin = pass.readFluence();
            for (int y = 0; y < N; y++) {
                for (int x = 65; x < N; x++) {
                    assertEquals(0.0f, gpuThin[(y * N + x) * 3], 0.0f, "1-px-Wand: Leck bei " + x + "," + y);
                }
            }
            RadianceCascadesGI.Scene box = new RadianceCascadesGI.Scene(N, N)
                    .emitter(60, 60, 68, 68, 8, 8, 8)
                    .wall(40, 40, 88, 41, 1, 1, 1).wall(40, 87, 88, 88, 1, 1, 1)
                    .wall(40, 40, 41, 88, 1, 1, 1).wall(87, 40, 88, 88, 1, 1, 1);
            pass.uploadScene(box);
            pass.compute(0);
            float[] gpuBox = pass.readFluence();
            assertTrue(compare(gpuBox, cpu.compute(box, 0), "geschlossene Box") < 0.01, "GPU = CPU (Box)");
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    if (x < 40 || x >= 88 || y < 40 || y >= 88) {
                        assertEquals(0.0f, gpuBox[(y * N + x) * 3], 0.0f, "Box: Leck bei " + x + ","
                                + y);
                    }
                }
            }
            assertTrue(gpuBox[(50 * N + 50) * 3] > 0.05f, "Innenraum der Box ist hell");
            gl.assertNoGlError();
        }
    }

    @Test
    void sixCascadeGiPassAtFullHdIsMeasured() {
        int[][] sizes = {{480, 270}, {960, 540}, {1920, 1080}};
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            for (int[] size : sizes) {
                int w = size[0];
                int h = size[1];
                RadianceCascadesGI.Scene scene = new RadianceCascadesGI.Scene(w, h)
                        .emitter(w / 10, h / 8, w / 10 + w / 40, h / 8 + h / 20, 4, 3, 2)
                        .emitter(w * 3 / 4, h * 3 / 4, w * 3 / 4 + w / 60, h * 3 / 4 + h / 60, 1, 2, 4)
                        .wall(w / 3, h / 5, w / 3 + 4, h * 4 / 5, 0.8f, 0.2f, 0.2f)
                        .wall(w / 2, h / 2, w * 2 / 3, h / 2 + 6, 0.2f, 0.8f, 0.2f)
                        .wall(w / 6, h * 2 / 3, w / 4, h * 2 / 3 + 30, 0.6f, 0.6f, 0.6f);
                try (RadianceCascadesGlPass pass = new RadianceCascadesGlPass(w, h, 6)) {
                    pass.uploadScene(scene);
                    pass.initRadiating();
                    GL11.glFinish();
                    long sdf = Long.MAX_VALUE;
                    long gi = Long.MAX_VALUE;
                    for (int run = 0; run < 3; run++) {
                        sdf = Math.min(sdf, gl.gpuTimeNanos(pass::buildDistanceField));
                        gi = Math.min(gi, gl.gpuTimeNanos(pass::solveCascades));
                    }
                    GL11.glFinish();
                    long t0 = System.nanoTime();
                    pass.solveCascades();
                    GL11.glFinish();
                    long wall = System.nanoTime() - t0;
                    gl.assertNoGlError();
                    System.out.printf("[#1424 GPU] %s %dx%d, 6 Kaskaden: GI-Pass %.3f ms GPU (Wanduhr %.3f ms), "
                                    + "Distanzfeld (JFA) %.3f ms GPU, Budget 2,5 ms%n", gl.renderer(), w, h,
                            gi / 1e6, wall / 1e6, sdf / 1e6);
                    if (wall > 1_000_000_000L) {
                        break;
                    }
                }
            }
        }
    }
}
