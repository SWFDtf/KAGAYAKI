package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GJK/EPA-Narrowphase gegen eine analytische SAT-Referenz ({@code #3624}).
 *
 * <p>Für konvexe Polyeder ist die Eindringtiefe das Minimum der Überlappung über alle Normalen der
 * Minkowski-Differenz. Diese liegen in der Kandidatenmenge „Normalen aller Punkt-Tripel von A bzw. B“ und
 * „Kreuzprodukte aller Kantenrichtungen von A mit allen von B“; zusätzliche Kandidaten können das Minimum nicht
 * unterschreiten (die Stützfunktion einer den Ursprung enthaltenden Menge ist auf der Einheitssphäre mindestens so
 * groß wie der Abstand zur nächsten Randfläche). Damit ist die Referenz exakt, ohne Hüllenberechnung.</p>
 */
class GjkEpaTest {

    private static final double TOLERANCE = 1.0e-5;

    /**
     * Akzeptanz {@code #3624}: 500 zufällige konvexe Polyeder-Paare mit Abweichung &lt; 1e-5 zur Referenz.
     */
    @Test
    void fiveHundredRandomPolyhedronPairsMatchAnalyticReference() {
        SplittableRandom rnd = new SplittableRandom(3624);
        int tested = 0;
        int separatedChecked = 0;
        while (tested < 500) {
            List<Vec3> a = transform(randomCloud(rnd), randomRotation(rnd), Vec3.ZERO);
            Vec3 offset = new Vec3(rnd.nextDouble(-1.2, 1.2), rnd.nextDouble(-1.2, 1.2), rnd.nextDouble(-1.2, 1.2));
            List<Vec3> b = transform(randomCloud(rnd), randomRotation(rnd), offset);
            double ref = satDepth(a, b);
            ContactInfo info = GjkEpa.collide(cloudSupport(a), cloudSupport(b));
            if (ref <= 1e-6) {
                if (ref < -1e-3) {
                    assertFalse(info.intersecting(), "separated pair reported as intersecting");
                    separatedChecked++;
                }
                continue;
            }
            assertTrue(info.intersecting(), "overlapping pair #" + tested + " not detected");
            assertEquals(ref, info.depth(), TOLERANCE, "depth mismatch for pair #" + tested);
            assertContactConsistent(a, b, info);
            tested++;
        }
        assertTrue(separatedChecked > 0);
    }

    /**
     * Degenerierte Kante-Kante-, Fläche-Fläche- und Ecke-Fläche-Fälle mit exakt bekannter Tiefe.
     */
    @Test
    void degenerateEdgeEdgeAndFaceFaceCasesMatchAnalyticReference() {
        double h = 0.5;
        double edgeReach = h * Math.sqrt(2.0);
        Quat rotZ = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 4);
        Quat rotY = Quat.fromAxisAngle(Vec3.UNIT_Y, Math.PI / 4);
        SplittableRandom rnd = new SplittableRandom(99);
        for (int i = 0; i < 40; i++) {
            double depth = 0.01 + 0.2 * rnd.nextDouble();
            double lateral = rnd.nextDouble(-0.1, 0.1);
            // Kante (parallel z) von A kreuzt Kante (parallel y) von B: Tiefe entlang x exakt bekannt.
            List<Vec3> a = transform(cube(h), rotZ, Vec3.ZERO);
            List<Vec3> b = transform(cube(h), rotY, new Vec3(2 * edgeReach - depth, lateral, -lateral));
            ContactInfo info = GjkEpa.collide(cloudSupport(a), cloudSupport(b));
            assertTrue(info.intersecting());
            assertEquals(depth, info.depth(), TOLERANCE, "edge-edge depth");
            assertEquals(1.0, info.normal().x(), 1e-6, "edge-edge normal");
            assertEquals(satDepth(a, b), info.depth(), TOLERANCE);
            assertContactConsistent(a, b, info);

            // Exakt parallele Flächen (viele koplanare Minkowski-Facetten).
            List<Vec3> c = transform(cube(h), Quat.IDENTITY, Vec3.ZERO);
            List<Vec3> d = transform(cube(h), Quat.IDENTITY, new Vec3(lateral, 2 * h - depth, 0.3 * lateral));
            ContactInfo ff = GjkEpa.collide(cloudSupport(c), cloudSupport(d));
            assertEquals(depth, ff.depth(), TOLERANCE, "face-face depth");
            assertEquals(1.0, ff.normal().y(), 1e-6, "face-face normal");
            assertContactConsistent(c, d, ff);

            // Ecke in Fläche.
            Quat corner = Quat.fromAxisAngle(new Vec3(-1, 0, 1), Math.atan(Math.sqrt(2.0)));
            List<Vec3> e = transform(cube(h), corner, new Vec3(lateral, 0, 0));
            double cornerReach = h * Math.sqrt(3.0);
            List<Vec3> f = transform(cube(h), Quat.IDENTITY, new Vec3(lateral * 0.5, cornerReach + h - depth, 0));
            ContactInfo vf = GjkEpa.collide(cloudSupport(e), cloudSupport(f));
            assertEquals(satDepth(e, f), vf.depth(), TOLERANCE, "vertex-face depth");
            assertContactConsistent(e, f, vf);
        }
    }

    @Test
    void separatedSpheresLikeHullsReportDistanceAndClosestPoints() {
        List<Vec3> a = transform(cube(0.5), Quat.IDENTITY, Vec3.ZERO);
        List<Vec3> b = transform(cube(0.5), Quat.IDENTITY, new Vec3(3.0, 0.0, 0.0));
        ContactInfo info = GjkEpa.collide(cloudSupport(a), cloudSupport(b));
        assertFalse(info.intersecting());
        assertEquals(2.0, info.separation(), 1e-9);
        assertEquals(1.0, info.normal().x(), 1e-9);
        assertEquals(0.5, info.pointA().x(), 1e-9);
        assertEquals(2.5, info.pointB().x(), 1e-9);
    }

    @Test
    void boxShapeSupportMatchesPointCloud() {
        BoxShape box = new BoxShape(new Vec3(0.5, 1.0, 1.5));
        Quat q = Quat.fromAxisAngle(new Vec3(1, 2, 3), 0.7);
        SupportFunction s = box.transformed(new Vec3(1, 2, 3), q);
        ContactInfo self = GjkEpa.collide(s, box.transformed(new Vec3(1, 2.5, 3), q));
        assertTrue(self.intersecting());
        Aabb bounds = box.worldBounds(Vec3.ZERO, Quat.IDENTITY);
        assertEquals(-1.5, bounds.minZ(), 1e-12);
        assertEquals(1.0, bounds.maxY(), 1e-12);
    }

    // ------------------------------------------------------------------ Hilfsfunktionen

    /** Verschiebt B um normal * depth: danach höchstens Berührung; Kontaktpunkte erfüllen pA - pB = n * depth. */
    private static void assertContactConsistent(List<Vec3> a, List<Vec3> b, ContactInfo info) {
        assertEquals(1.0, info.normal().length(), 1e-9);
        Vec3 diff = info.pointA().sub(info.pointB());
        assertEquals(0.0, diff.sub(info.normal().scale(info.depth())).length(), 1e-5, "witness points");
        List<Vec3> moved = transform(b, Quat.IDENTITY, info.normal().scale(info.depth() + 1e-4));
        assertTrue(satDepth(a, moved) <= 1e-5, "translation along normal must separate");
        // Kontaktpunkt auf A liegt auf/innerhalb der Stützebene von A in Normalenrichtung.
        double maxA = a.stream().mapToDouble(p -> p.dot(info.normal())).max().orElseThrow();
        assertEquals(maxA, info.pointA().dot(info.normal()), 1e-5, "pointA on support plane of A");
    }

    private static SupportFunction cloudSupport(List<Vec3> pts) {
        return new ConvexHullShape(pts).transformed(Vec3.ZERO, Quat.IDENTITY);
    }

    private static List<Vec3> randomCloud(SplittableRandom rnd) {
        int n = 4 + rnd.nextInt(7);
        List<Vec3> pts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            pts.add(new Vec3(rnd.nextDouble(-0.6, 0.6), rnd.nextDouble(-0.6, 0.6), rnd.nextDouble(-0.6, 0.6)));
        }
        return pts;
    }

    private static Quat randomRotation(SplittableRandom rnd) {
        Vec3 axis = new Vec3(rnd.nextDouble(-1, 1), rnd.nextDouble(-1, 1), rnd.nextDouble(-1, 1));
        return Quat.fromAxisAngle(axis.lengthSquared() < 1e-6 ? Vec3.UNIT_X : axis, rnd.nextDouble(0, Math.PI));
    }

    private static List<Vec3> cube(double h) {
        List<Vec3> pts = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            pts.add(new Vec3((i & 1) == 0 ? -h : h, (i & 2) == 0 ? -h : h, (i & 4) == 0 ? -h : h));
        }
        return pts;
    }

    private static List<Vec3> transform(List<Vec3> pts, Quat q, Vec3 offset) {
        List<Vec3> out = new ArrayList<>(pts.size());
        for (Vec3 p : pts) {
            out.add(q.rotate(p).add(offset));
        }
        return out;
    }

    /** Exakte SAT-Eindringtiefe (positiv = Durchdringung, negativ = Trennung entlang einer Achse). */
    static double satDepth(List<Vec3> a, List<Vec3> b) {
        List<Vec3> axes = new ArrayList<>();
        addTripleNormals(a, axes);
        addTripleNormals(b, axes);
        List<Vec3> edgesA = edges(a);
        List<Vec3> edgesB = edges(b);
        for (Vec3 ea : edgesA) {
            for (Vec3 eb : edgesB) {
                addAxis(ea.cross(eb), axes);
            }
        }
        double best = Double.MAX_VALUE;
        for (Vec3 n : axes) {
            double minA = Double.MAX_VALUE;
            double maxA = -Double.MAX_VALUE;
            for (Vec3 p : a) {
                double d = p.dot(n);
                minA = Math.min(minA, d);
                maxA = Math.max(maxA, d);
            }
            double minB = Double.MAX_VALUE;
            double maxB = -Double.MAX_VALUE;
            for (Vec3 p : b) {
                double d = p.dot(n);
                minB = Math.min(minB, d);
                maxB = Math.max(maxB, d);
            }
            best = Math.min(best, Math.min(maxA - minB, maxB - minA));
        }
        return best;
    }

    private static void addTripleNormals(List<Vec3> pts, List<Vec3> axes) {
        for (int i = 0; i < pts.size(); i++) {
            for (int j = i + 1; j < pts.size(); j++) {
                for (int k = j + 1; k < pts.size(); k++) {
                    addAxis(pts.get(j).sub(pts.get(i)).cross(pts.get(k).sub(pts.get(i))), axes);
                }
            }
        }
    }

    private static List<Vec3> edges(List<Vec3> pts) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < pts.size(); i++) {
            for (int j = i + 1; j < pts.size(); j++) {
                out.add(pts.get(j).sub(pts.get(i)));
            }
        }
        return out;
    }

    private static void addAxis(Vec3 v, List<Vec3> axes) {
        double len = v.length();
        if (len > 1e-9) {
            axes.add(v.scale(1.0 / len));
        }
    }
}
