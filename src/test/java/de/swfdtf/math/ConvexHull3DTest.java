package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1747}: Hülle enthält alle Punkte, Euler-Charakteristik 2, OBB spart ≥ 60 % gegenüber AABB. */
class ConvexHull3DTest {

    @Test
    void hullContainsEveryInputPointAndHasEulerCharacteristicTwo() {
        Random rnd = new Random(3L);
        Vec3[] pts = new Vec3[400];
        for (int i = 0; i < pts.length; i++) {
            pts[i] = new Vec3(rnd.nextGaussian(), rnd.nextGaussian() * 0.5, rnd.nextDouble() * 2.0);
        }
        ConvexHull3D hull = ConvexHull3D.of(pts);
        for (Vec3 p : pts) {
            assertTrue(hull.contains(p, 1e-9), "Punkt außerhalb der Hülle: " + p);
        }
        int v = hull.vertexCount();
        int e = hull.edgeCount();
        int f = hull.faceCount();
        assertEquals(2, v - e + f, "Euler V-E+F");
    }

    @Test
    void cubeWithInteriorPointsHasEightCornersAndTwelveTriangles() {
        Vec3[] pts = new Vec3[8 + 50];
        int idx = 0;
        for (int i = 0; i < 8; i++) {
            pts[idx++] = new Vec3(i & 1, (i >> 1) & 1, (i >> 2) & 1);
        }
        Random rnd = new Random(5L);
        for (; idx < pts.length; idx++) {
            pts[idx] = new Vec3(0.1 + 0.8 * rnd.nextDouble(), 0.1 + 0.8 * rnd.nextDouble(),
                    0.1 + 0.8 * rnd.nextDouble());
        }
        ConvexHull3D hull = ConvexHull3D.of(pts);
        assertEquals(8, hull.vertexCount());
        assertEquals(12, hull.faceCount());
        assertEquals(2, hull.vertexCount() - hull.edgeCount() + hull.faceCount());
        assertEquals(6.0, hull.surfaceArea(), 1e-9);
    }

    @Test
    void obbOfRotatedSwordSavesAtLeastSixtyPercentVersusAabb() {
        double length = 10.0;
        double width = 0.2;
        Quat rot = Quat.fromAxisAngle(new Vec3(0.0, 0.0, 1.0), Math.toRadians(45.0));
        Vec3[] pts = new Vec3[8];
        int idx = 0;
        for (int i = 0; i < 8; i++) {
            Vec3 local = new Vec3((i & 1) * length - length / 2, ((i >> 1) & 1) * width - width / 2,
                    ((i >> 2) & 1) * width - width / 2);
            pts[idx++] = rot.rotate(local);
        }
        ConvexHull3D hull = ConvexHull3D.of(pts);
        OrientedBox3D obb = OrientedBox3D.fromHull(hull);
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (Vec3 p : pts) {
            minX = Math.min(minX, p.x());
            maxX = Math.max(maxX, p.x());
            minY = Math.min(minY, p.y());
            maxY = Math.max(maxY, p.y());
            minZ = Math.min(minZ, p.z());
            maxZ = Math.max(maxZ, p.z());
        }
        double aabbVolume = (maxX - minX) * (maxY - minY) * (maxZ - minZ);
        double reduction = 1.0 - obb.volume() / aabbVolume;
        assertTrue(reduction >= 0.60, "Reduktion " + reduction);
        // Der Querschnitt ist quadratisch: die beiden Nebenachsen sind entartet, daher nur bis auf eine Drehung
        // um die Längsachse exakt; 1 % Toleranz auf das Volumen.
        assertEquals(length * width * width, obb.volume(), 0.01 * length * width * width);
    }
}
