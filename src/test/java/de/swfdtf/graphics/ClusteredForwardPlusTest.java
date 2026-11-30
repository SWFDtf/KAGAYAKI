package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ClusteredForwardPlus} ({@code #1624}).
 */
class ClusteredForwardPlusTest {

    private static final double FOV = 60.0;
    private static final double ASPECT = 16.0 / 9.0;
    private static final double NEAR = 0.1;
    private static final double FAR = 200.0;

    private static ClusteredForwardPlus sceneWith256Lights(long seed) {
        ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, ASPECT, NEAR, FAR);
        SplittableRandom rnd = new SplittableRandom(seed);
        double tan = Math.tan(Math.toRadians(FOV) * 0.5);
        for (int i = 0; i < 256; i++) {
            double d = 1.0 + rnd.nextDouble() * 120.0;
            double x = (rnd.nextDouble() * 2.0 - 1.0) * d * tan * ASPECT;
            double y = (rnd.nextDouble() * 2.0 - 1.0) * d * tan;
            double range = 2.0 + rnd.nextDouble() * 10.0;
            if (i % 4 == 3) {
                grid.addSpotLight(x, y, -d, rnd.nextDouble() - 0.5, -1.0, rnd.nextDouble() - 0.5, range, 0.95, 0.8,
                        rnd.nextDouble(), rnd.nextDouble(), rnd.nextDouble());
            } else {
                grid.addPointLight(x, y, -d, range, rnd.nextDouble(), rnd.nextDouble(), rnd.nextDouble());
            }
        }
        return grid;
    }

    @Test
    void gridHas16x9x24ClustersWithExponentialSlices() {
        assertEquals(16 * 9 * 24, ClusteredForwardPlus.CLUSTER_COUNT);
        ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, ASPECT, NEAR, FAR);
        assertEquals(NEAR, grid.sliceDepth(0));
        assertEquals(FAR, grid.sliceDepth(24));
        double ratio = grid.sliceDepth(2) / grid.sliceDepth(1);
        for (int k = 1; k < 24; k++) {
            assertEquals(ratio, grid.sliceDepth(k + 1) / grid.sliceDepth(k), 1e-9);
        }
        double[] box = grid.clusterAabb(ClusteredForwardPlus.clusterIndex(15, 8, 23), new double[6]);
        assertTrue(box[3] > 0 && box[4] > 0 && box[2] <= -FAR + 1e-6);
    }

    @Test
    void twoHundredFiftySixDynamicLightsShadeIdenticallyToBruteForceReference() {
        ClusteredForwardPlus grid = sceneWith256Lights(1624);
        grid.build();
        SplittableRandom rnd = new SplittableRandom(7);
        double tan = Math.tan(Math.toRadians(FOV) * 0.5);
        double[] clustered = new double[3];
        double[] reference = new double[3];
        int samples = 0;
        int lit = 0;
        long clusteredEvaluations = 0;
        for (int py = 0; py < 90; py++) {
            for (int px = 0; px < 160; px++) {
                for (int layer = 0; layer < 12; layer++) {
                    double ndcX = (px + rnd.nextDouble()) / 160.0 * 2.0 - 1.0;
                    double ndcY = (py + rnd.nextDouble()) / 90.0 * 2.0 - 1.0;
                    double d = NEAR * Math.pow(130.0 / NEAR, rnd.nextDouble());
                    double x = ndcX * d * tan * ASPECT;
                    double y = ndcY * d * tan;
                    double nx = rnd.nextDouble() - 0.5;
                    double ny = rnd.nextDouble() - 0.5;
                    double nz = rnd.nextDouble();
                    double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
                    grid.shadeClustered(x, y, -d, nx / len, ny / len, nz / len, clustered);
                    grid.shadeReference(x, y, -d, nx / len, ny / len, nz / len, reference);
                    assertArrayEquals(reference, clustered, 0.0, "Abweichung bei " + x + "," + y + "," + (-d));
                    samples++;
                    int c = grid.clusterOf(x, y, -d);
                    clusteredEvaluations += grid.lightCount(c);
                    if (reference[0] + reference[1] + reference[2] > 0.0) {
                        lit++;
                    }
                }
            }
        }
        double avgLights = (double) clusteredEvaluations / samples;
        System.out.printf("Forward+: %d Stichproben, %d beleuchtet, Ø %.2f Lichter/Fragment statt 256, "
                + "Indexliste %d Einträge%n", samples, lit, avgLights, grid.indexListSize());
        assertTrue(lit > samples / 20, "zu wenige beleuchtete Stichproben: " + lit);
        assertTrue(avgLights < 16.0, "Cluster-Listen zu grob: " + avgLights);
    }

    @Test
    void lightIndexListIsCompactSortedAndConservative() {
        ClusteredForwardPlus grid = sceneWith256Lights(99);
        grid.build();
        int expectedOffset = 0;
        double[] box = new double[6];
        for (int c = 0; c < ClusteredForwardPlus.CLUSTER_COUNT; c++) {
            assertEquals(expectedOffset, grid.lightOffset(c));
            int previous = -1;
            for (int k = 0; k < grid.lightCount(c); k++) {
                int light = grid.lightIndex(grid.lightOffset(c) + k);
                assertTrue(light > previous, "Liste je Cluster aufsteigend und ohne Duplikate");
                previous = light;
            }
            expectedOffset += grid.lightCount(c);
            grid.clusterAabb(c, box);
            assertTrue(box[0] < box[3] && box[1] < box[4] && box[2] < box[5]);
        }
        assertEquals(expectedOffset, grid.indexListSize());
    }

    @Test
    void steadyStateBuildIsAllocationFreeAndWithinCpuBudget() {
        ClusteredForwardPlus grid = sceneWith256Lights(5);
        for (int i = 0; i < 200; i++) {
            grid.build();
        }
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        for (int i = 0; i < 3; i++) {
            mx.getCurrentThreadAllocatedBytes();
        }
        long[] nanos = new long[51];
        long before = mx.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < nanos.length; i++) {
            long t0 = System.nanoTime();
            grid.build();
            nanos[i] = System.nanoTime() - t0;
        }
        long allocated = mx.getCurrentThreadAllocatedBytes() - before;
        Arrays.sort(nanos);
        double medianMs = nanos[nanos.length / 2] / 1e6;
        System.out.printf("Forward+: Light-Zuweisung 256 Lichter Median %.3f ms (CPU), %d AABB-Tests, %d Byte%n",
                medianMs, grid.lastAabbTests(), allocated);
        assertEquals(0, allocated, "build() muss im eingeschwungenen Zustand allokationsfrei sein: " + allocated);
        assertTrue(medianMs < 4.0, "CPU-Light-Zuweisung " + medianMs + " ms");
    }

    @Test
    void gpuPackingMatchesGridLayoutAndGl410Shaders() {
        ClusteredForwardPlus grid = sceneWith256Lights(3);
        grid.build();
        float[] lights = new float[grid.lightCount() * 16];
        grid.packLights(lights);
        assertEquals(1f, lights[3 * 16 + 7], "Licht 3 ist ein Spot");
        assertEquals(0f, lights[7], "Licht 0 ist ein Punktlicht");
        int[] cells = new int[ClusteredForwardPlus.CLUSTER_COUNT * 2];
        grid.packClusterGrid(cells);
        int[] indices = new int[grid.indexListSize()];
        grid.packLightIndices(indices);
        for (int c = 0; c < ClusteredForwardPlus.CLUSTER_COUNT; c++) {
            assertEquals(grid.lightOffset(c), cells[c * 2]);
            assertEquals(grid.lightCount(c), cells[c * 2 + 1]);
        }
        for (int i = 0; i < indices.length; i++) {
            assertEquals(grid.lightIndex(i), indices[i]);
        }
        assertEquals(NEAR, grid.near());
        assertEquals(FAR, grid.far());
        assertTrue(ClusteredForwardPlusRenderer.FRAGMENT_SHADER_GLSL_410.contains("#define CLUSTERED"));
        assertTrue(!ClusteredForwardPlusRenderer.REFERENCE_FRAGMENT_SHADER_GLSL_410.contains("#define CLUSTERED"));
        assertTrue(ClusteredForwardPlusRenderer.FRAGMENT_SHADER_GLSL_410.contains("uvec3(16u, 9u, 24u)"));
    }

    @Test
    void supportsUpTo1024LightsPerFrame() {
        ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, ASPECT, NEAR, FAR);
        for (int i = 0; i < ClusteredForwardPlus.MAX_LIGHTS; i++) {
            grid.addPointLight((i % 32) - 16.0, (i / 32) % 16 - 8.0, -5.0 - i * 0.1, 3.0, 1, 1, 1);
        }
        grid.build();
        assertTrue(grid.indexListSize() >= ClusteredForwardPlus.MAX_LIGHTS);
        assertThrows(IllegalStateException.class, () -> grid.addPointLight(0, 0, -1, 1, 1, 1, 1));
        grid.clearLights();
        grid.build();
        assertEquals(0, grid.indexListSize());
        assertTrue(ClusteredForwardPlus.FRAGMENT_SHADER_GLSL.contains("uvec3(16u, 9u, 24u)"));
    }
}
