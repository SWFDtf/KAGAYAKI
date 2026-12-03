package de.swfdtf.physics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 3D-QuickHull ({@code #3647}).
 */
class QuickHullTest {

    private static final int POINTS = 10_000;
    private static final long LIMIT_NANOS = 15_000_000L;

    private static boolean timingReliable() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && (load < 0 || load < cores * 0.75);
    }

    private static List<Vec3> randomCube(long seed, int count) {
        Random random = new Random(seed);
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1));
        }
        return points;
    }

    private static List<Vec3> randomBall(long seed, int count) {
        Random random = new Random(seed);
        List<Vec3> points = new ArrayList<>(count);
        while (points.size() < count) {
            Vec3 p = new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1);
            if (p.lengthSquared() <= 1.0) {
                points.add(p);
            }
        }
        return points;
    }

    private static void assertValidHull(HullMesh hull, List<Vec3> cloud) {
        assertTrue(hull.isClosed(), "half-edge structure must be closed and consistent");
        assertTrue(hull.isConvex(1e-9), "hull must be convex");
        assertEquals(2, hull.eulerCharacteristic(), "V - E + F");
        assertEquals(2 * hull.edgeCount(), hull.halfEdgeCount());
        for (Vec3 p : cloud) {
            for (int f = 0; f < hull.faceCount(); f++) {
                assertTrue(hull.faceNormal(f).dot(p) - hull.faceOffset(f) <= 1e-9, "point outside hull");
            }
        }
    }

    /**
     * Akzeptanz {@code #3647}: 10.000 zufällige Punkte → geschlossene, konvexe, Euler-invariante Hülle
     * ({@code V - E + F = 2}) in &lt; 15 ms (bestes von N Läufen).
     */
    @Test
    void tenThousandRandomPointsYieldClosedConvexEulerHullUnder15Ms() {
        for (List<Vec3> cloud : List.of(randomCube(1, POINTS), randomBall(2, POINTS))) {
            double[] xyz = new double[POINTS * 3];
            for (int i = 0; i < POINTS; i++) {
                xyz[3 * i] = cloud.get(i).x();
                xyz[3 * i + 1] = cloud.get(i).y();
                xyz[3 * i + 2] = cloud.get(i).z();
            }
            long best = Long.MAX_VALUE;
            HullMesh hull = null;
            for (int run = 0; run < 200; run++) {
                long t0 = System.nanoTime();
                hull = QuickHull.build(xyz, POINTS, QuickHull.DEFAULT_RELATIVE_EPSILON);
                best = Math.min(best, System.nanoTime() - t0);
            }
            assertValidHull(hull, cloud);
            assertTrue(hull.vertexCount() >= 4 && hull.vertexCount() < POINTS);
            System.out.println("QuickHull 10000 points: best " + best / 1000 + " us, V=" + hull.vertexCount()
                    + " E=" + hull.edgeCount() + " F=" + hull.faceCount());
            if (timingReliable()) {
                assertTrue(best < LIMIT_NANOS, "QuickHull took " + best + " ns");
            }
        }
    }

    /** Epsilon-Coplanar-Merging: Würfel mit Flächen-/Kantenmittelpunkten und Innenpunkten → 8/12/6. */
    @Test
    void coplanarPointsAreMergedIntoPolygonFaces() {
        List<Vec3> cloud = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    cloud.add(new Vec3(x, y, z));
                }
            }
        }
        HullMesh hull = QuickHull.build(cloud);
        assertEquals(8, hull.vertexCount());
        assertEquals(12, hull.edgeCount());
        assertEquals(6, hull.faceCount());
        assertValidHull(hull, cloud);
        for (int f = 0; f < 6; f++) {
            assertEquals(4, hull.faceVertices(f).length);
        }
    }

    /** Reproduzierbarkeit und Fehlerfälle. */
    @Test
    void isDeterministicAndRejectsDegenerateInput() {
        List<Vec3> cloud = randomBall(3, 500);
        HullMesh a = QuickHull.build(cloud);
        HullMesh b = QuickHull.build(cloud);
        assertEquals(a.vertices(), b.vertices());
        assertThrows(IllegalArgumentException.class,
                () -> QuickHull.build(List.of(Vec3.ZERO, Vec3.UNIT_X, Vec3.UNIT_Y)));
        List<Vec3> flat = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            flat.add(new Vec3(i % 5, i / 5, 0));
        }
        assertThrows(IllegalArgumentException.class, () -> QuickHull.build(flat));
        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            line.add(new Vec3(i, 2 * i, 3 * i));
        }
        assertThrows(IllegalArgumentException.class, () -> QuickHull.build(line));
    }

    /** Die Hülle ist als Kollider nutzbar: Stützfunktion der Hüllpunkte entspricht der Wolke. */
    @Test
    void hullShapeMatchesCloudSupport() {
        List<Vec3> cloud = randomBall(4, 2000);
        ConvexHullShape shape = ConvexHullShape.quickHull(cloud);
        ConvexHullShape raw = new ConvexHullShape(cloud);
        assertTrue(shape.points().size() < cloud.size());
        Random random = new Random(5);
        for (int i = 0; i < 200; i++) {
            Vec3 d = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
            assertEquals(raw.localSupport(d).dot(d), shape.localSupport(d).dot(d), 1e-9);
        }
    }
}
