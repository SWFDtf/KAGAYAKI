package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link OctahedralNormals} und {@link DualQuatSkinning} ({@code #1642}).
 */
class OctahedralNormalsAndSkinningTest {

    private static final double MAX_ANGLE_RAD = 0.002;
    private static final double RING_RADIUS = 0.5;

    private static double angleBetween(double ax, double ay, double az, double[] b) {
        double la = Math.sqrt(ax * ax + ay * ay + az * az);
        double cx = ay * b[2] - az * b[1];
        double cy = az * b[0] - ax * b[2];
        double cz = ax * b[1] - ay * b[0];
        double dot = (ax * b[0] + ay * b[1] + az * b[2]) / la;
        return Math.atan2(Math.sqrt(cx * cx + cy * cy + cz * cz) / la, dot);
    }

    @Test
    void octahedralRoundTripErrorStaysBelowTwoMilliradians() {
        double[] out = new double[3];
        double worst = 0.0;
        SplittableRandom rnd = new SplittableRandom(1642);
        for (int i = 0; i < 1_000_000; i++) {
            // Gleichverteilt auf der Kugel (Marsaglia).
            double z = rnd.nextDouble(-1.0, 1.0);
            double phi = rnd.nextDouble(0.0, 2.0 * Math.PI);
            double r = Math.sqrt(1.0 - z * z);
            double x = r * Math.cos(phi);
            double y = r * Math.sin(phi);
            OctahedralNormals.decode(OctahedralNormals.encode(x, y, z), out, 0);
            worst = Math.max(worst, angleBetween(x, y, z, out));
        }
        // Kanten- und Sonderfälle: Pole, Achsen, Oktaeder-Faltkanten der unteren Hemisphäre.
        double[][] special = {
            {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0},
            {1, 1, -1e-9}, {-1, 1, -1}, {1, -1, -1}, {-1, -1, -1}, {1e-9, 1e-9, -1}, {-1e-9, 0, -1},
            {0.5, 0.5, -0.70710678}, {-0.3, 0.9, -0.1},
        };
        for (double[] n : special) {
            OctahedralNormals.decode(OctahedralNormals.encode(n[0], n[1], n[2]), out, 0);
            worst = Math.max(worst, angleBetween(n[0], n[1], n[2], out));
            assertEquals(1.0, Math.sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2]), 1e-12);
        }
        assertTrue(worst < MAX_ANGLE_RAD, "Oktaeder-Roundtrip-Fehler muss < 0,002 rad sein, war " + worst);
        assertThrows(IllegalArgumentException.class, () -> OctahedralNormals.encode(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> OctahedralNormals.encode(Double.NaN, 0, 1));
    }

    @Test
    void halfTurnArmTwistAvoidsCandyWrapperPinching() {
        // Arm entlang der x-Achse, Knochen 1 um 180° um die Armachse verdreht; Gewichte gleiten über das Gelenk.
        double[] bones = new double[2 * DualQuatSkinning.STRIDE];
        DualQuatSkinning.fromRotationTranslation(0, 0, 0, 1, 0, 0, 0, bones, 0);
        DualQuatSkinning.fromAxisAngleAround(1, 0, 0, Math.PI, 0, 0, 0, bones, DualQuatSkinning.STRIDE);
        double[] weights = new double[2];
        double[] dq = new double[DualQuatSkinning.STRIDE];
        double[] p = new double[3];
        double minDqsRadius = Double.POSITIVE_INFINITY;
        double maxDqsRadius = 0.0;
        double minLbsRadius = Double.POSITIVE_INFINITY;
        for (int k = 0; k <= 100; k++) {
            double x = 2.0 * k / 100.0;
            double w1 = Math.min(1.0, Math.max(0.0, x - 0.5));
            weights[0] = 1.0 - w1;
            weights[1] = w1;
            DualQuatSkinning.blend(bones, weights, 2, dq, 0);
            for (int a = 0; a < 64; a++) {
                double ang = 2.0 * Math.PI * a / 64;
                double vy = RING_RADIUS * Math.cos(ang);
                double vz = RING_RADIUS * Math.sin(ang);
                DualQuatSkinning.transformPoint(dq, 0, x, vy, vz, p);
                double radius = Math.hypot(p[1], p[2]);
                minDqsRadius = Math.min(minDqsRadius, radius);
                maxDqsRadius = Math.max(maxDqsRadius, radius);
                assertEquals(x, p[0], 1e-12, "Twist darf den Ring nicht entlang des Arms verschieben");

                // Linear Blend Skinning zum Vergleich: Bone 1 bildet (y, z) auf (-y, -z) ab.
                double ly = weights[0] * vy - weights[1] * vy;
                double lz = weights[0] * vz - weights[1] * vz;
                minLbsRadius = Math.min(minLbsRadius, Math.hypot(ly, lz));
            }
        }
        assertEquals(RING_RADIUS, minDqsRadius, 1e-12, "DQS erhält den Querschnitt (keine Einschnürung)");
        assertEquals(RING_RADIUS, maxDqsRadius, 1e-12, "DQS bläht den Querschnitt nicht auf");
        assertTrue(minLbsRadius < 1e-12, "Gegenprobe: LBS kollabiert bei 180° zum Candy-Wrapper");
    }

    @Test
    void skinningBlendIsRigidForRandomBones() {
        SplittableRandom rnd = new SplittableRandom(16420);
        double[] bones = new double[3 * DualQuatSkinning.STRIDE];
        double[] w = new double[3];
        double[] dq = new double[DualQuatSkinning.STRIDE];
        double[] a = new double[3];
        double[] b = new double[3];
        for (int n = 0; n < 2000; n++) {
            for (int i = 0; i < 3; i++) {
                DualQuatSkinning.fromAxisAngleAround(rnd.nextDouble(-1, 1), rnd.nextDouble(-1, 1),
                        rnd.nextDouble(0.1, 1), rnd.nextDouble(-6, 6), rnd.nextDouble(-5, 5),
                        rnd.nextDouble(-5, 5), rnd.nextDouble(-5, 5), bones, i * DualQuatSkinning.STRIDE);
                w[i] = rnd.nextDouble(0.05, 1);
            }
            DualQuatSkinning.blend(bones, w, 3, dq, 0);
            DualQuatSkinning.transformPoint(dq, 0, 1, 2, 3, a);
            DualQuatSkinning.transformPoint(dq, 0, -2, 0.5, 4, b);
            double d = Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1])
                    + (a[2] - b[2]) * (a[2] - b[2]));
            assertEquals(Math.sqrt(9 + 2.25 + 1), d, 1e-9, "Abstände bleiben erhalten");
        }
        // Drehung um einen Drehpunkt lässt diesen fest.
        DualQuatSkinning.fromAxisAngleAround(0, 0, 1, 1.234, 2, 3, 4, dq, 0);
        DualQuatSkinning.transformPoint(dq, 0, 2, 3, 4, a);
        assertEquals(2.0, a[0], 1e-12);
        assertEquals(3.0, a[1], 1e-12);
        assertEquals(4.0, a[2], 1e-12);
        DualQuatSkinning.fromRotationTranslation(0, 0, 0, 1, 1, 2, 3, dq, 0);
        DualQuatSkinning.transformPoint(dq, 0, 1, 1, 1, a);
        assertEquals(2.0, a[0], 1e-12);
        assertEquals(3.0, a[1], 1e-12);
        assertEquals(4.0, a[2], 1e-12);
    }
}
