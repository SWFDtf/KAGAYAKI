package de.swfdtf.gpu;

import de.swfdtf.graphics.LightProbeBaker;
import de.swfdtf.graphics.LightProbeGlBaker;
import de.swfdtf.graphics.LightProbeGrid;
import de.swfdtf.graphics.LightProbeScene;
import de.swfdtf.graphics.LightProbeScene.Box;
import de.swfdtf.graphics.LightProbeScene.Rgb;
import de.swfdtf.graphics.LightProbeScene.Sphere;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #3850} auf echter GPU: Das Baken einer 32×32×8-Probe-Zelle (8192 Probes, 512 Strahlen, L2-SH) dauert
 * unter 3 Sekunden (inklusive Shader-Kompilierung und Readback), stimmt mit der CPU-Referenz überein und liefert
 * beim Durchlaufen stetige, endliche, nicht negative Diffus-Beleuchtung ohne schwarze Löcher.
 */
class LightProbeGlBakerGpuTest {

    private static final int DIRS = LightProbeBaker.DEFAULT_DIRECTIONS;
    private static final double[][] NORMALS = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};

    private static LightProbeScene courtyard() {
        LightProbeScene scene = new LightProbeScene(new Rgb(0.3, 0.5, 1.0), new Rgb(0.8, 0.85, 0.9),
                new Rgb(0.2, 0.18, 0.15), new double[]{0.4, 0.8, 0.3}, new Rgb(2.0, 1.8, 1.5));
        scene.add(new Box(-1, -1, -1, 33, 0, 33, new Rgb(0.4, 0.4, 0.4), new Rgb(0, 0, 0)));
        scene.add(new Box(10, 0, 10, 22, 6, 12, new Rgb(0.7, 0.3, 0.2), new Rgb(0, 0, 0)));
        scene.add(new Box(10, 0, 20, 12, 6, 30, new Rgb(0.6, 0.6, 0.65), new Rgb(0, 0, 0)));
        scene.add(new Sphere(8, 2, 8, 0.5, new Rgb(0, 0, 0), new Rgb(6, 5, 3)));
        scene.add(new Sphere(24, 1.5, 16, 1.5, new Rgb(0.2, 0.7, 0.3), new Rgb(0, 0, 0)));
        return scene;
    }

    private static boolean lowLoad() {
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return load >= 0 && load < 0.5 * Runtime.getRuntime().availableProcessors();
    }

    @Test
    void bakingA32x32x8CellTakesUnderThreeSecondsAndMatchesTheCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            LightProbeScene scene = courtyard();
            LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 32, 8, 32);
            assertEquals(32 * 32 * 8, grid.probeCount());

            long best = Long.MAX_VALUE;
            long first = 0;
            for (int run = 0; run < 3; run++) {
                long t0 = System.nanoTime();
                LightProbeGlBaker.bake(grid, scene, DIRS);
                long dt = System.nanoTime() - t0;
                if (run == 0) {
                    first = dt;
                }
                best = Math.min(best, dt);
            }
            gl.assertNoGlError();
            boolean quiet = lowLoad();
            System.out.printf("[#3850 GPU] %s: %d Probes, %d Strahlen: erster Lauf (mit Shader-Compile) %.1f ms, "
                    + "bester Lauf %.1f ms (Last %s)%n", gl.renderer(), grid.probeCount(), DIRS, first / 1e6,
                    best / 1e6, quiet ? "niedrig" : "hoch");
            if (quiet) {
                assertTrue(first < 3_000_000_000L, "erster Lauf < 3 s: " + first / 1e6 + " ms");
            }
            assertTrue(best < 3_000_000_000L || !quiet);

            // CPU-Referenz auf einem 16x4x16-Gitter derselben Zelle (gleiche Formeln) gegen die GPU
            LightProbeGrid gpuSmall = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 16, 4, 16);
            LightProbeGrid cpuSmall = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 16, 4, 16);
            LightProbeGlBaker.bake(gpuSmall, scene, DIRS);
            LightProbeBaker.bake(cpuSmall, scene, DIRS);
            double sumAbs = 0;
            double maxAbs = 0;
            float[] g = gpuSmall.coefficients();
            float[] c = cpuSmall.coefficients();
            for (int i = 0; i < g.length; i++) {
                double d = Math.abs(g[i] - c[i]);
                sumAbs += d;
                maxAbs = Math.max(maxAbs, d);
            }
            double mean = sumAbs / g.length;
            System.out.printf("[#3850 GPU] GPU vs. CPU: mittlere Abweichung %.6f, maximale %.5f%n", mean, maxAbs);
            assertTrue(mean < 2e-3, "mittlere Abweichung " + mean);
            assertTrue(maxAbs < 0.15, "maximale Abweichung " + maxAbs);

            for (int i = 0; i < grid.probeCount(); i++) {
                assertTrue(grid.isValid(i));
                assertTrue(grid.coefficients()[i * LightProbeGrid.STRIDE] > 0f, "Probe " + i + " ist schwarz");
            }
            walk(grid);
        }
    }

    private static void walk(LightProbeGrid grid) {
        int steps = 3000;
        double worst = 0;
        double[][] previous = new double[NORMALS.length][];
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps;
            double x = 1.0 + 30.0 * t;
            double y = 4.5 + 0.9 * Math.sin(t * 12);
            for (int k = 0; k < NORMALS.length; k++) {
                double[] n = NORMALS[k];
                double[] e = grid.diffuse(x, y, 16.0, n[0], n[1], n[2]);
                for (double v : e) {
                    assertTrue(Double.isFinite(v) && v >= 0.0, "endlich und nicht negativ bei t=" + t);
                }
                if (previous[k] != null) {
                    for (int ch = 0; ch < 3; ch++) {
                        worst = Math.max(worst, Math.abs(e[ch] - previous[k][ch]));
                    }
                }
                previous[k] = e;
            }
        }
        System.out.printf("[#3850 GPU] größter Sprung je 1-cm-Schritt beim Durchlaufen: %.5f%n", worst);
        assertTrue(worst <= 0.05, "Sprung " + worst);
    }
}
