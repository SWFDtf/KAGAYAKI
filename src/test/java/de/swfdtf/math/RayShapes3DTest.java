package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1786}: analytische Trefferpunkte liegen innerhalb {@code 1e-5} auf der impliziten Fläche. */
class RayShapes3DTest {

    private static final double TOL = 1e-5;

    @Test
    void capsuleHitsLieOnSurfaceAndAreFirstHits() {
        Random rnd = new Random(21L);
        Vec3 a = new Vec3(-0.5, 0.2, 0.1);
        Vec3 b = new Vec3(0.7, -0.4, 0.6);
        double r = 0.35;
        int hits = 0;
        for (int i = 0; i < 4000; i++) {
            Vec3 o = randomPoint(rnd, 3.0);
            Vec3 d = randomDir(rnd);
            double t = RayShapes3D.rayCapsule(o, d, a, b, r);
            if (Double.isNaN(t)) {
                continue;
            }
            hits++;
            double residual = RayShapes3D.closestPointOnSegment(o.addScaled(d, t), a, b)
                    .sub(o.addScaled(d, t)).length() - r;
            assertTrue(Math.abs(residual) < TOL, "Kapsel-Residuum " + residual);
            for (int k = 0; k < 200; k++) {
                double s = t * k / 200.0;
                double dist = RayShapes3D.closestPointOnSegment(o.addScaled(d, s), a, b)
                        .sub(o.addScaled(d, s)).length() - r;
                assertTrue(dist >= -TOL, "früherer Treffer bei t=" + s);
            }
        }
        assertTrue(hits > 30, "zu wenige Treffer: " + hits);
    }

    @Test
    void torusHitsLieOnSurfaceAndAreFirstHits() {
        Random rnd = new Random(31L);
        double major = 1.0;
        double minor = 0.3;
        int hits = 0;
        for (int i = 0; i < 4000; i++) {
            Vec3 o = randomPoint(rnd, 3.0);
            Vec3 d = randomDir(rnd);
            double t = RayShapes3D.rayTorus(o, d, major, minor);
            if (Double.isNaN(t)) {
                continue;
            }
            hits++;
            assertTrue(Math.abs(torusDistance(o.addScaled(d, t), major, minor)) < TOL, "Torus-Residuum");
            if (torusDistance(o, major, minor) <= 0.0) {
                continue;
            }
            for (int k = 0; k < 400; k++) {
                double s = t * k / 400.0;
                assertTrue(torusDistance(o.addScaled(d, s), major, minor) > -TOL, "früherer Treffer bei t=" + s);
            }
        }
        assertTrue(hits > 100, "zu wenige Treffer: " + hits);
    }

    @Test
    void grazingTorusRayHitsJustInsideAndMissesJustOutside() {
        double major = 1.0;
        double minor = 0.3;
        double outer = major + minor;
        Vec3 dir = new Vec3(1.0, 0.0, 0.0);
        double tInside = RayShapes3D.rayTorus(new Vec3(-5.0, outer - 1e-9, 0.0), dir, major, minor);
        double tOutside = RayShapes3D.rayTorus(new Vec3(-5.0, outer + 1e-6, 0.0), dir, major, minor);
        assertTrue(!Double.isNaN(tInside), "streifender Strahl innen muss treffen");
        assertTrue(Double.isNaN(tOutside), "streifender Strahl außen darf nicht treffen");
        Vec3 p = new Vec3(-5.0, outer - 1e-9, 0.0).addScaled(dir, tInside);
        assertTrue(Math.abs(torusDistance(p, major, minor)) < TOL, "streifender Trefferpunkt");
    }

    @Test
    void closestPointOnSegmentClampsAtEndpoints() {
        Vec3 a = new Vec3(0, 0, 0);
        Vec3 b = new Vec3(2, 0, 0);
        assertEquals(0.0, RayShapes3D.closestPointOnSegment(new Vec3(-5, 1, 0), a, b).x(), 1e-12);
        assertEquals(2.0, RayShapes3D.closestPointOnSegment(new Vec3(9, 1, 0), a, b).x(), 1e-12);
        assertEquals(1.0, RayShapes3D.closestPointOnSegment(new Vec3(1, 3, 0), a, b).x(), 1e-12);
    }

    private static double torusDistance(Vec3 p, double major, double minor) {
        double rho = Math.sqrt(p.x() * p.x() + p.y() * p.y());
        double q = rho - major;
        return Math.sqrt(q * q + p.z() * p.z()) - minor;
    }

    private static Vec3 randomPoint(Random rnd, double half) {
        return new Vec3((rnd.nextDouble() * 2 - 1) * half, (rnd.nextDouble() * 2 - 1) * half,
                (rnd.nextDouble() * 2 - 1) * half);
    }

    private static Vec3 randomDir(Random rnd) {
        Vec3 d;
        do {
            d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian());
        } while (d.length() < 1e-6);
        return d.normalize();
    }
}
