package de.swfdtf.math;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1699}: Raycast gegen eine 100 000-Dreieck-Szene terminiert im Mittel in unter 25 µs mit
 * identischem Trefferpunkt wie Brute-Force (Zeit nur auf ruhiger Maschine).
 */
class Bvh3DTest {

    private static final int TRIANGLES = 100_000;

    private static double[] randomTriangles(Random rnd, int count) {
        double[] v = new double[9 * count];
        for (int i = 0; i < count; i++) {
            double cx = (rnd.nextDouble() * 2 - 1) * 50;
            double cy = (rnd.nextDouble() * 2 - 1) * 50;
            double cz = (rnd.nextDouble() * 2 - 1) * 50;
            for (int k = 0; k < 3; k++) {
                v[9 * i + 3 * k] = cx + (rnd.nextDouble() - 0.5);
                v[9 * i + 3 * k + 1] = cy + (rnd.nextDouble() - 0.5);
                v[9 * i + 3 * k + 2] = cz + (rnd.nextDouble() - 0.5);
            }
        }
        return v;
    }

    private static Vec3 randomDir(Random rnd) {
        Vec3 d;
        do {
            d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian());
        } while (d.length() < 1e-6);
        return d.normalize();
    }

    @Test
    void hierarchyReturnsSameHitPointAsBruteForce() {
        Random rnd = new Random(1699L);
        double[] tris = randomTriangles(rnd, TRIANGLES);
        Bvh3D bvh = Bvh3D.build(tris);
        int hits = 0;
        for (int r = 0; r < 300; r++) {
            Vec3 origin = new Vec3(rnd.nextDouble() * 120 - 60, rnd.nextDouble() * 120 - 60,
                    rnd.nextDouble() * 120 - 60);
            Vec3 dir = randomDir(rnd);
            Bvh3D.Hit expected = Bvh3D.bruteForce(tris, origin, dir);
            Bvh3D.Hit actual = bvh.raycast(origin, dir);
            if (expected == null) {
                assertNull(actual, "BVH meldet Treffer, Brute-Force nicht (Strahl " + r + ")");
                continue;
            }
            hits++;
            assertNotNull(actual, "BVH verfehlt Treffer (Strahl " + r + ")");
            assertEquals(expected.triangle(), actual.triangle(), "Dreieck (Strahl " + r + ")");
            assertEquals(expected.t(), actual.t(), 0.0, "Parameter (Strahl " + r + ")");
            assertEquals(origin.addScaled(dir, expected.t()), origin.addScaled(dir, actual.t()));
        }
        assertTrue(hits > 30, "zu wenige Treffer für eine aussagekräftige Prüfung: " + hits);
    }

    @Test
    void averageRaycastStaysUnderTwentyFiveMicrosecondsOnQuietMachine() {
        Assumptions.assumeTrue(MathBench.quietMachine(), "Zeitgrenze nur auf ruhiger Maschine");
        Random rnd = new Random(42L);
        double[] tris = randomTriangles(rnd, TRIANGLES);
        Bvh3D bvh = Bvh3D.build(tris);
        int rays = 1000;
        Vec3[] origins = new Vec3[rays];
        Vec3[] dirs = new Vec3[rays];
        for (int i = 0; i < rays; i++) {
            origins[i] = new Vec3(rnd.nextDouble() * 120 - 60, rnd.nextDouble() * 120 - 60,
                    rnd.nextDouble() * 120 - 60);
            dirs[i] = randomDir(rnd);
        }
        long best = MathBench.bestOfNanos(2, 5, () -> {
            for (int i = 0; i < rays; i++) {
                bvh.raycast(origins[i], dirs[i]);
            }
        });
        double perRayMicros = best / 1000.0 / rays;
        System.out.printf("#1699 BVH raycast: %.2f us/ray over %d rays%n", perRayMicros, rays);
        assertTrue(perRayMicros < 25.0, "Mittel " + perRayMicros + " us/Strahl");
    }
}
