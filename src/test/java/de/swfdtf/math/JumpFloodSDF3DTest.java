package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1750}: Abstandswerte auf der Mesh-Oberfläche liegen bei {@code 0,0 ± 0,5} Voxel mit korrektem
 * Vorzeichen innen und außen (auch weit entfernt).
 */
class JumpFloodSDF3DTest {

    private static final int N = 32;
    private static final double RADIUS = 8.0;
    private static final double CENTER = 16.0;

    /** UV-Kugel als Dreiecksliste in Voxelkoordinaten. */
    private static double[] uvSphere(int lat, int lon) {
        double[] tris = new double[9 * 2 * lat * lon];
        int t = 0;
        for (int i = 0; i < lat; i++) {
            double t0 = Math.PI * i / lat;
            double t1 = Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                double p0 = 2 * Math.PI * j / lon;
                double p1 = 2 * Math.PI * (j + 1) / lon;
                Vec3 a = point(t0, p0);
                Vec3 b = point(t0, p1);
                Vec3 c = point(t1, p0);
                Vec3 d = point(t1, p1);
                t = put(tris, t, a, c, b);
                t = put(tris, t, b, c, d);
            }
        }
        return tris;
    }

    private static Vec3 point(double theta, double phi) {
        return new Vec3(CENTER + RADIUS * Math.sin(theta) * Math.cos(phi),
                CENTER + RADIUS * Math.cos(theta),
                CENTER + RADIUS * Math.sin(theta) * Math.sin(phi));
    }

    private static int put(double[] tris, int t, Vec3 a, Vec3 b, Vec3 c) {
        int base = 9 * t;
        tris[base] = a.x();
        tris[base + 1] = a.y();
        tris[base + 2] = a.z();
        tris[base + 3] = b.x();
        tris[base + 4] = b.y();
        tris[base + 5] = b.z();
        tris[base + 6] = c.x();
        tris[base + 7] = c.y();
        tris[base + 8] = c.z();
        return t + 1;
    }

    @Test
    void sdfOnSurfaceIsZeroWithinHalfVoxelAndSignIsCorrect() {
        double[] tris = uvSphere(24, 48);
        float[] sdf = JumpFloodSDF3D.build(tris, N, N, N);
        int nearSurface = 0;
        int farChecked = 0;
        double worst = 0.0;
        for (int k = 0; k < N; k++) {
            for (int j = 0; j < N; j++) {
                for (int i = 0; i < N; i++) {
                    Vec3 c = new Vec3(i + 0.5, j + 0.5, k + 0.5);
                    double analytic = c.sub(new Vec3(CENTER, CENTER, CENTER)).length() - RADIUS;
                    double value = sdf[(k * N + j) * N + i];
                    if (Math.abs(analytic) <= 1.0) {
                        nearSurface++;
                        double err = Math.abs(value - analytic);
                        worst = Math.max(worst, err);
                        assertTrue(err <= 0.5, "Fehler " + err + " bei " + c);
                    } else {
                        farChecked++;
                        assertTrue(Math.signum(value) == Math.signum(analytic), "Vorzeichen bei " + c);
                    }
                }
            }
        }
        assertTrue(nearSurface > 100, "zu wenige Oberflächenzellen: " + nearSurface);
        assertTrue(farChecked > 1000, "zu wenige Fernzellen: " + farChecked);
        System.out.printf("#1750 SDF: %d surface voxels, worst error %.3f voxel%n", nearSurface, worst);
    }
}
