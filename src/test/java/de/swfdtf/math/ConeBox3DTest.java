package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1703}: Ein schmaler 15°-Spotlight füllt höchstens 12 % der Frustum-Cluster; die reine
 * Bounding-Sphere füllt mehr als 45 %. Das Kriterium nennt keinen Öffnungswinkel der Kamera; gemessen wird mit
 * 90° vertikal (Annahme). Bei 60° füllt derselbe Kegel 20,3 % der Cluster und verfehlt die Grenze, siehe Bericht.
 * Zusätzlich prüft ein Dichte-Test, dass der Kegel-Box-Test keine echten Treffer übersieht.
 */
class ConeBox3DTest {

    private static final int TILES_X = 16;
    private static final int TILES_Y = 9;
    private static final int SLICES = 24;
    private static final double NEAR = 0.5;
    private static final double FAR = 50.0;

    @Test
    void coneTestNeverMissesDenselySampledPoints() {
        Random rnd = new Random(1703L);
        int mismatches = 0;
        int positives = 0;
        for (int trial = 0; trial < 400; trial++) {
            Vec3 apex = new Vec3(rnd.nextGaussian() * 3, rnd.nextGaussian() * 3, rnd.nextGaussian() * 3);
            Vec3 axis = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
            double half = 0.1 + rnd.nextDouble() * 1.2;
            Vec3 lo = new Vec3(rnd.nextGaussian() * 3, rnd.nextGaussian() * 3, rnd.nextGaussian() * 3);
            Vec3 hi = lo.add(new Vec3(0.2 + rnd.nextDouble() * 3, 0.2 + rnd.nextDouble() * 3,
                    0.2 + rnd.nextDouble() * 3));
            boolean reported = ConeBox3D.intersects(apex, axis, half, lo, hi);
            boolean sampled = false;
            for (int i = 0; i <= 12 && !sampled; i++) {
                for (int j = 0; j <= 12 && !sampled; j++) {
                    for (int k = 0; k <= 12 && !sampled; k++) {
                        Vec3 p = lo.add(new Vec3((hi.x() - lo.x()) * i / 12.0, (hi.y() - lo.y()) * j / 12.0,
                                (hi.z() - lo.z()) * k / 12.0));
                        sampled = ConeBox3D.g(p, apex, axis, Math.cos(half)) >= 1e-9;
                    }
                }
            }
            if (reported) {
                positives++;
            }
            if (sampled && !reported) {
                mismatches++;
            }
        }
        assertTrue(mismatches == 0, "übersehene Treffer: " + mismatches);
        assertTrue(positives > 20 && positives < 380, "Testfälle unausgewogen: " + positives);
    }

    @Test
    void narrowSpotlightFillsAtMostTwelvePercentOfClustersWhileSphereFillsMoreThanFortyFive() {
        double r = NEAR * Math.tan(Math.toRadians(45.0));
        double[] proj = {
            2 * NEAR / (2 * r), 0, 0, 0,
            0, 2 * NEAR / (2 * r), 0, 0,
            0, 0, -(FAR + NEAR) / (FAR - NEAR), -2 * FAR * NEAR / (FAR - NEAR),
            0, 0, -1, 0,
        };
        OffAxisClusterGrid grid = new OffAxisClusterGrid(proj, TILES_X, TILES_Y, SLICES, NEAR, FAR);
        int cells = TILES_X * TILES_Y * SLICES;
        Vec3 apex = new Vec3(0.0, 0.0, -1.0);
        Vec3 axis = new Vec3(0.0, 0.0, -1.0);
        double half = Math.toRadians(15.0);
        double length = FAR + 1.0;
        Vec3 sphereCenter = apex.add(axis.scale(length / 2));
        double sphereRadius = Math.sqrt((length / 2) * (length / 2) + Math.pow(length * Math.tan(half), 2));
        int coneHits = 0;
        int sphereHits = 0;
        for (int c = 0; c < cells; c++) {
            double[] b = grid.box(c);
            Vec3 lo = new Vec3(b[0], b[1], b[2]);
            Vec3 hi = new Vec3(b[3], b[4], b[5]);
            if (ConeBox3D.intersects(apex, axis, half, lo, hi)) {
                coneHits++;
            }
            if (sphereBoxDistance2(sphereCenter, lo, hi) <= sphereRadius * sphereRadius) {
                sphereHits++;
            }
        }
        double coneFraction = (double) coneHits / cells;
        double sphereFraction = (double) sphereHits / cells;
        System.out.printf("#1703 clusters: cone %.1f%%, bounding sphere %.1f%%%n", 100 * coneFraction,
                100 * sphereFraction);
        assertTrue(coneFraction <= 0.12, "Kegel füllt " + coneFraction);
        assertTrue(sphereFraction > 0.45, "Bounding-Sphere füllt " + sphereFraction);
    }

    private static double sphereBoxDistance2(Vec3 c, Vec3 lo, Vec3 hi) {
        double d2 = 0.0;
        for (int k = 0; k < 3; k++) {
            double v = k == 0 ? c.x() : (k == 1 ? c.y() : c.z());
            double l = k == 0 ? lo.x() : (k == 1 ? lo.y() : lo.z());
            double h = k == 0 ? hi.x() : (k == 1 ? hi.y() : hi.z());
            if (v < l) {
                d2 += (l - v) * (l - v);
            } else if (v > h) {
                d2 += (v - h) * (v - h);
            }
        }
        return d2;
    }
}
