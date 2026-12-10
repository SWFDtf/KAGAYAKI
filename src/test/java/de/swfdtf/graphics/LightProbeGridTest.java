package de.swfdtf.graphics;

import de.swfdtf.graphics.LightProbeScene.Box;
import de.swfdtf.graphics.LightProbeScene.Rgb;
import de.swfdtf.graphics.LightProbeScene.Sphere;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #3850} (CPU-Referenz): automatische Probe-Platzierung, L2-SH-Projektion gegen analytische Werte,
 * Auffüllen von Probes in Geometrie und artefaktfreies Durchlaufen (stetig, endlich, nicht negativ). Das GPU-Baken
 * einer 32×32×8-Zelle in unter 3 s belegt {@code LightProbeGlBakerGpuTest}.
 */
class LightProbeGridTest {

    private static final double[][] NORMALS = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};

    /** Testszene für 32×8×32-m-Zelle (shared mit dem GPU-Test). */
    static LightProbeScene courtyard() {
        LightProbeScene scene = new LightProbeScene(new Rgb(0.3, 0.5, 1.0), new Rgb(0.8, 0.85, 0.9),
                new Rgb(0.2, 0.18, 0.15), new double[]{0.4, 0.8, 0.3}, new Rgb(2.0, 1.8, 1.5));
        scene.add(new Box(-1, -1, -1, 33, 0, 33, new Rgb(0.4, 0.4, 0.4), new Rgb(0, 0, 0)));
        scene.add(new Box(10, 0, 10, 22, 6, 12, new Rgb(0.7, 0.3, 0.2), new Rgb(0, 0, 0)));
        scene.add(new Box(10, 0, 20, 12, 6, 30, new Rgb(0.6, 0.6, 0.65), new Rgb(0, 0, 0)));
        scene.add(new Sphere(8, 2, 8, 0.5, new Rgb(0, 0, 0), new Rgb(6, 5, 3)));
        scene.add(new Sphere(24, 1.5, 16, 1.5, new Rgb(0.2, 0.7, 0.3), new Rgb(0, 0, 0)));
        return scene;
    }

    @Test
    void probesAreCenteredInTheCell() {
        LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 32, 8, 32);
        assertEquals(32 * 8 * 32, grid.probeCount());
        assertEquals(0.5, grid.position(0)[0], 1e-12);
        assertEquals(0.5, grid.position(0)[1], 1e-12);
        double[] last = grid.position(grid.probeCount() - 1);
        assertEquals(31.5, last[0], 1e-12);
        assertEquals(7.5, last[1], 1e-12);
        assertEquals(31.5, last[2], 1e-12);
        assertThrows(IllegalArgumentException.class, () -> new LightProbeGrid(0, 0, 0, 1, 1, 1, 0, 1, 1));
    }

    @Test
    void uniformSkyProjectsToTheAnalyticDiffuseTermInEveryDirection() {
        LightProbeScene sky = new LightProbeScene(new Rgb(0.5, 0.25, 1), new Rgb(0.5, 0.25, 1),
                new Rgb(0.5, 0.25, 1), new double[]{0, 1, 0}, new Rgb(0, 0, 0));
        LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 2, 2, 2, 2, 2, 2);
        LightProbeBaker.bake(grid, sky, LightProbeBaker.DEFAULT_DIRECTIONS);
        for (double[] n : NORMALS) {
            double[] e = grid.diffuse(1, 1, 1, n[0], n[1], n[2]);
            assertEquals(0.5, e[0], 2e-3);
            assertEquals(0.25, e[1], 2e-3);
            assertEquals(1.0, e[2], 2e-3);
        }
    }

    @Test
    void smoothSkyGradientMatchesBruteForceIrradianceWithinThreePercent() {
        LightProbeScene sky = new LightProbeScene(new Rgb(0.3, 0.5, 1.0), new Rgb(0.8, 0.85, 0.9),
                new Rgb(0.2, 0.18, 0.15), new double[]{0, 1, 0}, new Rgb(0, 0, 0));
        LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 2, 2, 2, 2, 2, 2);
        LightProbeBaker.bake(grid, sky, LightProbeBaker.DEFAULT_DIRECTIONS);
        int samples = 20_000;
        for (double[] n : NORMALS) {
            double[] ref = new double[3];
            for (int i = 0; i < samples; i++) {
                double[] d = LightProbeBaker.direction(i, samples);
                double cos = d[0] * n[0] + d[1] * n[1] + d[2] * n[2];
                if (cos > 0) {
                    double[] l = sky.sky(d[0], d[1], d[2]);
                    for (int c = 0; c < 3; c++) {
                        ref[c] += l[c] * cos * 4 * Math.PI / samples / Math.PI;
                    }
                }
            }
            double[] got = grid.diffuse(1, 1, 1, n[0], n[1], n[2]);
            for (int c = 0; c < 3; c++) {
                assertEquals(ref[c], got[c], 0.03, "Normale " + n[0] + "," + n[1] + "," + n[2]);
            }
        }
    }

    @Test
    void probesInsideGeometryAreFilledAndNothingStaysBlack() {
        LightProbeScene scene = courtyard();
        LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 16, 4, 16);
        LightProbeBaker.bake(grid, scene, 128);
        int solid = 0;
        for (int i = 0; i < grid.probeCount(); i++) {
            double[] p = grid.position(i);
            solid += scene.isSolid(p[0], p[1], p[2]) ? 1 : 0;
            assertTrue(grid.isValid(i), "nach dem Auffüllen ist jede Probe gültig");
            assertTrue(grid.coefficients()[i * LightProbeGrid.STRIDE] > 0f, "Probe " + i + " nicht schwarz");
        }
        assertTrue(solid > 0, "Testszene enthält Probes in Geometrie");
        LightProbeGrid empty = LightProbeGrid.forCell(0, 0, 0, 1, 1, 1, 2, 2, 2);
        assertThrows(IllegalStateException.class, empty::fillInvalid);
        assertFalse(empty.isValid(0));
    }

    @Test
    void walkingThroughTheCellIsFiniteNonNegativeAndContinuous() {
        LightProbeScene scene = courtyard();
        LightProbeGrid grid = LightProbeGrid.forCell(0, 0, 0, 32, 8, 32, 32, 8, 32);
        LightProbeBaker.bake(grid, scene, 128);
        assertWalkIsArtifactFree(grid, 0.05);
    }

    /**
     * Prüft einen Spaziergang zwischen den Gebäuden (z = 16 m): alle Werte endlich und {@code >= 0}, jeder 1-cm-Schritt
     * ändert die Beleuchtung um höchstens {@code maxStep}.
     *
     * @param grid    gebackenes Gitter
     * @param maxStep größte erlaubte Änderung je Schritt
     */
    static void assertWalkIsArtifactFree(LightProbeGrid grid, double maxStep) {
        int steps = 3000;
        double[][] previous = new double[NORMALS.length][];
        double worst = 0;
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps;
            double x = 1.0 + 30.0 * t;
            double y = 4.5 + 0.9 * Math.sin(t * 12);
            double z = 16.0;
            for (int k = 0; k < NORMALS.length; k++) {
                double[] n = NORMALS[k];
                double[] e = grid.diffuse(x, y, z, n[0], n[1], n[2]);
                for (double v : e) {
                    assertTrue(Double.isFinite(v) && v >= 0.0, "endlich und nicht negativ bei t=" + t);
                }
                if (previous[k] != null) {
                    for (int c = 0; c < 3; c++) {
                        worst = Math.max(worst, Math.abs(e[c] - previous[k][c]));
                    }
                }
                previous[k] = e;
            }
        }
        System.out.printf("[#3850] größter Sprung je 1-cm-Schritt: %.5f (Grenze %.3f)%n", worst, maxStep);
        assertTrue(worst <= maxStep, "Sprung " + worst + " > " + maxStep);
    }
}
