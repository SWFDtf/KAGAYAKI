package de.swfdtf.graphics;

import de.swfdtf.graphics.FroxelVolumetricFog.Camera;
import de.swfdtf.graphics.FroxelVolumetricFog.Lights;
import de.swfdtf.graphics.FroxelVolumetricFog.Medium;
import de.swfdtf.graphics.FroxelVolumetricFog.SpotLight;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1634} (CPU-Referenz): Froxel-Gitter {@code 160×90×64}, Henyey-Greenstein-Streuung, Front-to-back-
 * Integration und Temporal-Reprojektion. Der Beleg für „glatte, bandfreie Lichtsäulen in &lt; 1,8 ms“ auf echter GPU
 * steht in {@code FroxelVolumetricFogGpuTest}.
 */
class FroxelVolumetricFogTest {

    private static final Camera CAM = Camera.lookAt(new Vec3(0, 1.6, 0), new Vec3(0, 3, 20), 60.0, 16.0 / 9.0, 0.5,
            64.0);

    @Test
    void henyeyGreensteinIsNormalizedOverTheSphereAndForwardScatteringPeaksAtOne() {
        for (double g : new double[]{-0.5, 0.0, 0.4, 0.8}) {
            int n = 200_000;
            double sum = 0.0;
            for (int i = 0; i < n; i++) {
                double c = -1.0 + 2.0 * (i + 0.5) / n;
                sum += FroxelVolumetricFog.henyeyGreenstein(c, g) * 2.0 * Math.PI * (2.0 / n);
            }
            assertEquals(1.0, sum, 2e-3, "HG über die Kugel = 1 für g=" + g);
        }
        assertTrue(FroxelVolumetricFog.henyeyGreenstein(1.0, 0.6) > FroxelVolumetricFog.henyeyGreenstein(-1.0, 0.6));
        assertEquals(1.0 / (4.0 * Math.PI), FroxelVolumetricFog.henyeyGreenstein(0.3, 0.0), 1e-12);
    }

    @Test
    void gridHas160By90By64FroxelWithExponentialSlicesAndProjectionInvertsTheWorldMapping() {
        assertEquals(160, FroxelVolumetricFog.GRID_X);
        assertEquals(90, FroxelVolumetricFog.GRID_Y);
        assertEquals(64, FroxelVolumetricFog.GRID_Z);
        assertEquals(0.5, FroxelVolumetricFog.sliceDepth(CAM, 0.0), 1e-12);
        assertEquals(64.0, FroxelVolumetricFog.sliceDepth(CAM, 64.0), 1e-9);
        double ratio = FroxelVolumetricFog.sliceDepth(CAM, 11.0) / FroxelVolumetricFog.sliceDepth(CAM, 10.0);
        assertEquals(FroxelVolumetricFog.sliceDepth(CAM, 50.0) / FroxelVolumetricFog.sliceDepth(CAM, 49.0), ratio,
                1e-12, "konstantes Tiefenverhältnis je Scheibe");
        for (double[] f : new double[][]{{0.5, 0.5, 0.5}, {80.0, 45.0, 31.5}, {159.5, 89.5, 63.5}, {20.3, 70.1, 5.7}}) {
            Vec3 p = FroxelVolumetricFog.froxelWorld(CAM, f[0], f[1], f[2]);
            double[] back = FroxelVolumetricFog.project(CAM, p);
            assertNotNull(back);
            assertEquals(f[0], back[0], 1e-9);
            assertEquals(f[1], back[1], 1e-9);
            assertEquals(f[2], back[2], 1e-9);
        }
    }

    @Test
    void integrationOfAUniformMediumMatchesTheClosedForm() {
        int n = FroxelVolumetricFog.GRID_X * FroxelVolumetricFog.GRID_Y * FroxelVolumetricFog.GRID_Z;
        float[] volume = new float[n * 4];
        double sigma = 0.1;
        for (int i = 0; i < n; i++) {
            volume[i * 4] = 1.0f;
            volume[i * 4 + 1] = 2.0f;
            volume[i * 4 + 2] = 3.0f;
            volume[i * 4 + 3] = (float) sigma;
        }
        float[] out = FroxelVolumetricFog.integrate(volume, CAM);
        double stepLog = Math.log(CAM.far() / CAM.near()) / FroxelVolumetricFog.GRID_Z;
        for (int[] c : new int[][]{{80, 45, 0}, {10, 20, 17}, {150, 80, 40}, {80, 45, 63}}) {
            double nx = (c[0] + 0.5) / FroxelVolumetricFog.GRID_X * 2 - 1;
            double ny = (c[1] + 0.5) / FroxelVolumetricFog.GRID_Y * 2 - 1;
            double rs = Math.sqrt(1 + nx * nx * CAM.tanHalfX() * CAM.tanHalfX() + ny * ny * CAM.tanHalfY()
                    * CAM.tanHalfY());
            double zc = CAM.near() * Math.exp(stepLog * (c[2] + 0.5));
            double len = (zc - CAM.near()) * rs;
            double trans = Math.exp(-sigma * len);
            int i = ((c[2] * FroxelVolumetricFog.GRID_Y + c[1]) * FroxelVolumetricFog.GRID_X + c[0]) * 4;
            assertEquals(trans, out[i + 3], 1e-5);
            assertEquals(1.0 * (1 - trans) / sigma, out[i], 1e-3);
            assertEquals(3.0 * (1 - trans) / sigma, out[i + 2], 3e-3);
        }
    }

    @Test
    void temporalReprojectionKeepsWorldFeaturesInPlaceWhenTheCameraMoves() {
        int n = FroxelVolumetricFog.GRID_X * FroxelVolumetricFog.GRID_Y * FroxelVolumetricFog.GRID_Z;
        Camera prev = CAM;
        Camera moved = Camera.lookAt(new Vec3(0.8, 1.6, 0.4), new Vec3(0.4, 3, 20), 60.0, 16.0 / 9.0, 0.5, 64.0);
        float[] history = new float[n * 4];
        float[] current = new float[n * 4];
        for (int z = 0; z < FroxelVolumetricFog.GRID_Z; z++) {
            for (int y = 0; y < FroxelVolumetricFog.GRID_Y; y++) {
                for (int x = 0; x < FroxelVolumetricFog.GRID_X; x++) {
                    int i = ((z * FroxelVolumetricFog.GRID_Y + y) * FroxelVolumetricFog.GRID_X + x) * 4;
                    history[i] = (float) field(FroxelVolumetricFog.froxelWorld(prev, x + 0.5, y + 0.5, z + 0.5));
                    current[i] = 0.0f;
                }
            }
        }
        float[] out = FroxelVolumetricFog.temporal(current, history, moved, prev, 1.0);
        double worst = 0.0;
        int checked = 0;
        for (int z = 30; z < 60; z += 2) {
            for (int y = 10; y < 80; y += 7) {
                for (int x = 20; x < 140; x += 9) {
                    int i = ((z * FroxelVolumetricFog.GRID_Y + y) * FroxelVolumetricFog.GRID_X + x) * 4;
                    double expected = field(FroxelVolumetricFog.froxelWorld(moved, x + 0.5, y + 0.5, z + 0.5));
                    worst = Math.max(worst, Math.abs(out[i] - expected));
                    checked++;
                }
            }
        }
        assertTrue(checked > 200);
        assertTrue(worst < 0.02, "Reprojektion verankert das Weltfeld (absolut, Feldamplitude 1): " + worst);
        float[] same = FroxelVolumetricFog.temporal(history, history, prev, prev, 0.9);
        for (int i = 0; i < 4000; i += 4) {
            assertEquals(history[i], same[i], 1e-5, "stehende Kamera: Historie bleibt");
        }
    }

    /** Glattes Weltfeld für die Reprojektionsprüfung. */
    private static double field(Vec3 p) {
        return 1.0 + 0.5 * Math.sin(0.15 * p.x()) + 0.5 * Math.cos(0.1 * p.z() + 0.2 * p.y());
    }

    @Test
    void spotConeLimitsTheScatteringAndForwardScatteringBrightensViewsIntoTheLight() {
        SpotLight spot = new SpotLight(new Vec3(0, 8, 20), new Vec3(0, -1, 0), new Vec3(100, 100, 100), 40.0,
                Math.cos(Math.toRadians(10)), Math.cos(Math.toRadians(25)));
        Lights lights = new Lights(null, List.of(), List.of(spot));
        Medium medium = new Medium(0.05, 0.9, 0.6);
        Vec3 view = new Vec3(0, 1, 0);
        double inside = FroxelVolumetricFog.inscatter(medium, lights, new Vec3(0, 3, 20), view)[0];
        double outside = FroxelVolumetricFog.inscatter(medium, lights, new Vec3(30, 3, 20), view)[0];
        double edge = FroxelVolumetricFog.inscatter(medium, lights, new Vec3(0.17 * 5 * 2.2, 3, 20), view)[0];
        assertTrue(inside > 0.0);
        assertEquals(0.0, outside, 0.0, "außerhalb des Kegels kein Licht");
        assertTrue(edge < inside, "glatter Kegelabfall");
        double looking = FroxelVolumetricFog.inscatter(medium, lights, new Vec3(0, 3, 20), new Vec3(0, 1, 0))[0];
        double away = FroxelVolumetricFog.inscatter(medium, lights, new Vec3(0, 3, 20), new Vec3(0, -1, 0))[0];
        assertTrue(looking > away * 2.0, "Vorwärtsstreuung: Blick ins Licht ist heller");
    }
}
