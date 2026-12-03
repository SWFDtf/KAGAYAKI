package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3632}: parallele, kreuzende und kollineare Kapsel-Segmente liefern ohne Singularitäten
 * die exakten Abstände und korrekte Kontaktnormalen; Kapsel-Quader entspricht dem exakten Strecke-OBB-Abstand.
 */
class AnalyticCollisionTest {

    private static final double EPS = 1.0e-9;

    private static void assertUnit(Vec3 n) {
        assertTrue(n.isFinite(), "Normale endlich");
        assertEquals(1.0, n.length(), 1.0e-9, "Normale normiert");
    }

    private static void assertVec(Vec3 expected, Vec3 actual, double tol) {
        assertEquals(expected.x(), actual.x(), tol, "x");
        assertEquals(expected.y(), actual.y(), tol, "y");
        assertEquals(expected.z(), actual.z(), tol, "z");
    }

    @Test
    void parallelSegmentsGiveExactDistanceNormalAndOverlapMidpoint() {
        ContactInfo info = AnalyticCollision.capsuleCapsule(
                new Vec3(0, 0, 0), new Vec3(4, 0, 0), 0.5, new Vec3(1, 3, 0), new Vec3(5, 3, 0), 0.5);
        assertEquals(2.0, info.separation(), EPS);
        assertFalse(info.intersecting());
        assertVec(new Vec3(0, 1, 0), info.normal(), EPS);
        assertVec(new Vec3(2.5, 0.5, 0), info.pointA(), EPS);
        assertVec(new Vec3(2.5, 2.5, 0), info.pointB(), EPS);
        // antiparallele Richtung: gleiches Ergebnis
        ContactInfo anti = AnalyticCollision.capsuleCapsule(
                new Vec3(0, 0, 0), new Vec3(4, 0, 0), 0.5, new Vec3(5, 3, 0), new Vec3(1, 3, 0), 0.5);
        assertEquals(2.0, anti.separation(), EPS);
        assertVec(new Vec3(0, 1, 0), anti.normal(), EPS);
        assertVec(new Vec3(2.5, 2.5, 0), anti.pointB(), EPS);
    }

    @Test
    void parallelSegmentsWithoutOverlapUseEndpoints() {
        ContactInfo info = AnalyticCollision.capsuleCapsule(
                new Vec3(0, 0, 0), new Vec3(1, 0, 0), 0.1, new Vec3(4, 3, 0), new Vec3(6, 3, 0), 0.2);
        double expected = Math.sqrt(9.0 + 9.0) - 0.3;
        assertEquals(expected, info.separation(), EPS);
        assertVec(new Vec3(3, 3, 0).normalize(), info.normal(), EPS);
    }

    @Test
    void crossingSkewSegmentsTouchAtPerpendicularLine() {
        ContactInfo info = AnalyticCollision.capsuleCapsule(
                new Vec3(-2, 0, 0), new Vec3(2, 0, 0), 0.5, new Vec3(0, -2, 2), new Vec3(0, 2, 2), 0.5);
        assertEquals(1.0, info.separation(), EPS);
        assertVec(new Vec3(0, 0, 1), info.normal(), EPS);
        assertVec(new Vec3(0, 0, 0.5), info.pointA(), EPS);
        assertVec(new Vec3(0, 0, 1.5), info.pointB(), EPS);
    }

    @Test
    void crossingNearTouchingSegmentsPenetrate() {
        ContactInfo info = AnalyticCollision.capsuleCapsule(
                new Vec3(-2, 0, 0), new Vec3(2, 0, 0), 0.5, new Vec3(0, -2, 0.6), new Vec3(0, 2, 0.6), 0.5);
        assertEquals(-0.4, info.separation(), EPS);
        assertTrue(info.intersecting());
        assertVec(new Vec3(0, 0, 1), info.normal(), EPS);
    }

    @Test
    void intersectingAxesStillGiveUnitNormalPointingAtB() {
        ContactInfo info = AnalyticCollision.capsuleCapsule(
                new Vec3(-2, 0, 0), new Vec3(2, 0, 0), 0.5, new Vec3(0, -2, 0), new Vec3(0, 2, 0), 0.25);
        assertEquals(-0.75, info.separation(), EPS);
        assertUnit(info.normal());
        assertEquals(0.0, Math.abs(info.normal().x()) + Math.abs(info.normal().y()), EPS, "senkrecht zu beiden Achsen");
    }

    @Test
    void collinearSegmentsSeparatedAndOverlapping() {
        ContactInfo apart = AnalyticCollision.capsuleCapsule(
                new Vec3(0, 0, 0), new Vec3(2, 0, 0), 0.25, new Vec3(3, 0, 0), new Vec3(5, 0, 0), 0.25);
        assertEquals(0.5, apart.separation(), EPS);
        assertVec(new Vec3(1, 0, 0), apart.normal(), EPS);
        assertVec(new Vec3(2.25, 0, 0), apart.pointA(), EPS);
        assertVec(new Vec3(2.75, 0, 0), apart.pointB(), EPS);

        ContactInfo overlap = AnalyticCollision.capsuleCapsule(
                new Vec3(0, 0, 0), new Vec3(4, 0, 0), 0.25, new Vec3(2, 0, 0), new Vec3(6, 0, 0), 0.25);
        assertEquals(-0.5, overlap.separation(), EPS);
        assertUnit(overlap.normal());
        assertEquals(0.0, overlap.normal().x(), EPS, "Normale senkrecht zur gemeinsamen Achse");

        ContactInfo reversed = AnalyticCollision.capsuleCapsule(
                new Vec3(4, 0, 0), new Vec3(0, 0, 0), 0.25, new Vec3(6, 0, 0), new Vec3(2, 0, 0), 0.25);
        assertEquals(-0.5, reversed.separation(), EPS);
        assertUnit(reversed.normal());
    }

    @Test
    void zeroLengthSegmentsBehaveLikeSpheres() {
        Vec3 p = new Vec3(1, 1, 1);
        ContactInfo capsule = AnalyticCollision.capsuleCapsule(p, p, 0.5, new Vec3(3, 1, 1), new Vec3(3, 1, 1), 0.25);
        ContactInfo sphere = AnalyticCollision.sphereSphere(p, 0.5, new Vec3(3, 1, 1), 0.25);
        assertEquals(sphere.separation(), capsule.separation(), EPS);
        assertVec(sphere.normal(), capsule.normal(), EPS);
        ContactInfo mixed = AnalyticCollision.sphereCapsule(
                new Vec3(0, 2, 0), 0.5, new Vec3(-1, 0, 0), new Vec3(1, 0, 0), 0.5);
        assertEquals(1.0, mixed.separation(), EPS);
        assertVec(new Vec3(0, -1, 0), mixed.normal(), EPS);
        // identische Kugeln: Fallback-Normale statt NaN
        ContactInfo same = AnalyticCollision.sphereSphere(p, 0.5, p, 0.5);
        assertUnit(same.normal());
        assertEquals(-1.0, same.separation(), EPS);
    }

    @Test
    void randomSegmentPairsMatchBruteForceMinimum() {
        Random random = new Random(3632);
        for (int n = 0; n < 300; n++) {
            Vec3 p0 = randomPoint(random);
            Vec3 p1 = n % 7 == 0 ? p0.add(new Vec3(1, 0, 0)) : randomPoint(random);
            Vec3 q0 = randomPoint(random);
            // jede fünfte Probe nahezu parallel, jede elfte exakt parallel
            Vec3 q1 = n % 11 == 0 ? q0.add(p1.sub(p0).scale(0.7))
                    : n % 5 == 0 ? q0.add(p1.sub(p0).add(new Vec3(1e-7, 0, 0))) : randomPoint(random);
            AnalyticCollision.SegmentPoints sp = AnalyticCollision.closestSegmentSegment(p0, p1, q0, q1);
            double brute = bruteForce(p0, p1, q0, q1);
            assertEquals(brute, sp.distance(), 2.0e-5, "Fall " + n);
            assertTrue(sp.distance() <= brute + 1.0e-9, "exakt nicht schlechter als Stichprobe, Fall " + n);
            ContactInfo info = AnalyticCollision.capsuleCapsule(p0, p1, 0.1, q0, q1, 0.2);
            assertUnit(info.normal());
            if (!info.intersecting()) {
                assertVec(info.normal().scale(info.separation()), info.pointB().sub(info.pointA()), 1.0e-9);
            }
        }
    }

    private static Vec3 randomPoint(Random r) {
        return new Vec3(r.nextDouble() * 6 - 3, r.nextDouble() * 6 - 3, r.nextDouble() * 6 - 3);
    }

    private static double bruteForce(Vec3 p0, Vec3 p1, Vec3 q0, Vec3 q1) {
        double best = Double.MAX_VALUE;
        Vec3 d = q1.sub(q0);
        double dd = d.dot(d);
        int steps = 4000;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = p0.lerp(p1, (double) i / steps);
            double t = dd > 0 ? Math.max(0, Math.min(1, p.sub(q0).dot(d) / dd)) : 0;
            best = Math.min(best, p.sub(q0.addScaled(d, t)).length());
        }
        return best;
    }

    @Test
    void capsuleBoxMatchesExactSegmentBoxDistance() {
        Random random = new Random(77);
        Vec3 half = new Vec3(1.0, 0.6, 0.8);
        for (int n = 0; n < 200; n++) {
            Quat q = Quat.fromAxisAngle(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
                    .normalize(), random.nextDouble() * 3.0);
            Vec3 center = new Vec3(0.3, -0.2, 0.1);
            Vec3 a = center.add(randomPoint(random));
            Vec3 b = n % 9 == 0 ? a : center.add(randomPoint(random));
            ContactInfo info = AnalyticCollision.capsuleBox(a, b, 0.2, center, q, half);
            double brute = Double.MAX_VALUE;
            int steps = 6000;
            for (int i = 0; i <= steps; i++) {
                Vec3 s = a.lerp(b, (double) i / steps);
                Vec3 local = q.inverseRotate(s.sub(center));
                Vec3 c = new Vec3(Math.max(-half.x(), Math.min(half.x(), local.x())),
                        Math.max(-half.y(), Math.min(half.y(), local.y())),
                        Math.max(-half.z(), Math.min(half.z(), local.z())));
                brute = Math.min(brute, local.sub(c).length());
            }
            assertUnit(info.normal());
            if (brute > 1.0e-6) {
                assertEquals(brute - 0.2, info.separation(), 1.0e-3, "Fall " + n);
                assertTrue(info.separation() <= brute - 0.2 + 1.0e-9, "Fall " + n);
                assertVec(info.normal().scale(info.separation()), info.pointB().sub(info.pointA()), 1.0e-9);
            } else {
                assertTrue(info.intersecting());
                assertTrue(info.separation() <= -0.2 + 1.0e-9, "Durchdringung mindestens Radius, Fall " + n);
            }
        }
    }

    @Test
    void capsuleBoxFaceEdgeAndPenetrationNormals() {
        Vec3 half = new Vec3(1, 1, 1);
        // Kapsel liegt über der Oberseite
        ContactInfo top = AnalyticCollision.capsuleBox(
                new Vec3(-2, 1.5, 0), new Vec3(2, 1.5, 0), 0.25, Vec3.ZERO, Quat.IDENTITY, half);
        assertEquals(0.25, top.separation(), EPS);
        assertVec(new Vec3(0, -1, 0), top.normal(), EPS);
        // Kapsel schwebt diagonal an einer Kante
        ContactInfo edge = AnalyticCollision.capsuleBox(
                new Vec3(2, 2, -3), new Vec3(2, 2, 3), 0.5, Vec3.ZERO, Quat.IDENTITY, half);
        assertEquals(Math.sqrt(2.0) - 0.5, edge.separation(), EPS);
        assertVec(new Vec3(-1, -1, 0).normalize(), edge.normal(), EPS);
        // Strecke durchstößt den Quader: nächste Fläche (y) bestimmt die Normale
        ContactInfo through = AnalyticCollision.capsuleBox(
                new Vec3(-3, 0.2, 0), new Vec3(3, 0.2, 0), 0.3, Vec3.ZERO, Quat.IDENTITY, half);
        assertTrue(through.intersecting());
        assertEquals(-1.1, through.separation(), EPS);
        assertVec(new Vec3(0, -1, 0), through.normal(), EPS);
        // Kugel vollständig im Quader
        ContactInfo inside = AnalyticCollision.sphereBox(new Vec3(0.9, 0, 0), 0.1, Vec3.ZERO, Quat.IDENTITY, half);
        assertEquals(-0.2, inside.separation(), EPS);
        assertVec(new Vec3(-1, 0, 0), inside.normal(), EPS);
    }

    @Test
    void capsuleShapeSupportMatchesAnalyticDistanceInGjk() {
        CapsuleShape shape = new CapsuleShape(1.0, 0.5);
        Quat rot = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 2.0);
        SupportFunction a = shape.transformed(Vec3.ZERO, rot);
        SupportFunction b = new SphereShape(0.25).transformed(new Vec3(3, 0.3, 0), Quat.IDENTITY);
        ContactInfo gjk = GjkEpa.collide(a, b);
        ContactInfo analytic = AnalyticCollision.sphereCapsule(new Vec3(3, 0.3, 0), 0.25,
                new Vec3(-1, 0, 0), new Vec3(1, 0, 0), 0.5);
        assertEquals(analytic.separation(), gjk.separation(), 1.0e-6);
    }
}
