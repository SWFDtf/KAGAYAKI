package de.swfdtf.math;

import de.swfdtf.math.SdfScene2D.Box;
import de.swfdtf.math.SdfScene2D.Capsule;
import de.swfdtf.math.SdfScene2D.Circle;
import de.swfdtf.math.SdfScene2D.Intersection;
import de.swfdtf.math.SdfScene2D.Morph;
import de.swfdtf.math.SdfScene2D.Polygon;
import de.swfdtf.math.SdfScene2D.QuadBezier;
import de.swfdtf.math.SdfScene2D.Shape;
import de.swfdtf.math.SdfScene2D.SmoothUnion;
import de.swfdtf.math.SdfScene2D.Subtraction;
import de.swfdtf.math.SdfScene2D.Union;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SdfScene2D} ({@code #1444}).
 */
class SdfScene2DTest {

    private static final double EPS = 1e-5;

    /** Formpaar mit analytisch berechneten Schnittpunkten seiner Konturen. */
    private record Pair(String name, Shape a, Shape b, double[] points) {
    }

    private static Pair[] pairs() {
        double s3 = Math.sqrt(3.0);
        double h = Math.sqrt(0.5);
        double cc = Math.sqrt(4.0 - 2.25);
        return new Pair[] {
            new Pair("Kreis/Kreis", new Circle(0, 0, 2), new Circle(3, 0, 2), new double[] {1.5, cc, 1.5, -cc}),
            new Pair("Kreis/Box", new Circle(0, 0, 2), new Box(2, 0, 1, 3), new double[] {1, s3, 1, -s3}),
            new Pair("Kapsel/Kreis", new Capsule(-3, 0, 3, 0, 1), new Circle(0, 1, 1.5),
                    new double[] {1.5, 1, -1.5, 1}),
            new Pair("Polygon/Kreis(Achsen)", new Polygon(0, 0, 4, 0, 0, 4), new Circle(0, 0, 2),
                    new double[] {2, 0, 0, 2}),
            new Pair("Polygon/Kreis(Diagonale)", new Polygon(0, 0, 4, 0, 0, 4), new Circle(2, 2, 1),
                    new double[] {2 + h, 2 - h, 2 - h, 2 + h}),
            new Pair("Bezier/Box", new QuadBezier(0, 0, 1, 2, 2, 0, 0), new Box(1.5, 0, 0.5, 2),
                    new double[] {1, 1, 2, 0}),
            new Pair("Kapsel/Box", new Capsule(-3, 0, 3, 0, 1), new Box(3, 0, 1, 2),
                    new double[] {2, 1, 2, -1}),
            new Pair("Box/Polygon", new Box(0, 0, 1, 1), new Polygon(-2, -0.5, 2, -0.5, 0, 3),
                    new double[] {-1, -0.5, 1, -0.5}),
        };
    }

    @Test
    void compositeDistanceIsZeroWithinOneEMinusFiveAtAllContourIntersections() {
        int checked = 0;
        for (Pair pair : pairs()) {
            for (int i = 0; i < pair.points().length; i += 2) {
                double x = pair.points()[i];
                double y = pair.points()[i + 1];
                String where = pair.name() + " @ (" + x + ", " + y + ")";
                assertEquals(0.0, pair.a().distance(x, y), EPS, "Kontur A " + where);
                assertEquals(0.0, pair.b().distance(x, y), EPS, "Kontur B " + where);
                Shape[] ops = {
                    new Union(pair.a(), pair.b()),
                    new Intersection(pair.a(), pair.b()),
                    new Subtraction(pair.a(), pair.b()),
                    new Subtraction(pair.b(), pair.a()),
                    new Morph(pair.a(), pair.b(), 0.37),
                };
                for (Shape op : ops) {
                    assertTrue(Math.abs(op.distance(x, y)) < EPS,
                            op.getClass().getSimpleName() + " " + where + ": " + op.distance(x, y));
                    checked++;
                }
                assertTrue(Math.abs(new SdfScene2D(pair.a(), pair.b()).distance(x, y)) < EPS, "Szene " + where);
            }
        }
        assertEquals(80, checked);
    }

    @Test
    void primitivesMatchAnalyticDistances() {
        assertEquals(Math.hypot(3, 4) - 2, new Circle(0, 0, 2).distance(3, 4), 1e-12);
        assertEquals(Math.hypot(2, 3), new Box(0, 0, 1, 1).distance(3, 4), 1e-12);
        assertEquals(-0.25, new Box(0, 0, 1, 1).distance(0.75, 0), 1e-12);
        assertEquals(Math.hypot(1, 1) - 0.5, new Capsule(0, 0, 2, 0, 0.5).distance(3, 1), 1e-12);
        assertEquals(1.5, new Capsule(0, 0, 2, 0, 0.5).distance(1, 2), 1e-12);
        // Dreieck: Inkreis-Mittelpunkt hat Distanz -r.
        double r = (4 + 4 - Math.sqrt(32)) / 2;
        assertEquals(-r, new Polygon(0, 0, 4, 0, 0, 4).distance(r, r), 1e-12);
        assertEquals(Math.sqrt(2), new Polygon(0, 0, 4, 0, 0, 4).distance(-1, -1), 1e-12);
        assertEquals(1.0, new Polygon(0, 0, 4, 0, 0, 4).distance(2, -1), 1e-12);

        // Bézier: Punkte auf der Normalen im Abstand delta (< Krümmungsradius) haben Distanz exakt delta.
        QuadBezier bez = new QuadBezier(0, 0, 1, 2, 2, 0, 0);
        SplittableRandom rnd = new SplittableRandom(1444);
        for (int i = 0; i < 2000; i++) {
            double t = 0.05 + 0.9 * rnd.nextDouble();
            double delta = (rnd.nextBoolean() ? 1 : -1) * 0.2 * rnd.nextDouble();
            double bx = 2 * t;
            double by = 4 * t * (1 - t);
            double tx = 2;
            double ty = 4 - 8 * t;
            double len = Math.hypot(tx, ty);
            double px = bx - ty / len * delta;
            double py = by + tx / len * delta;
            assertEquals(Math.abs(delta), bez.distance(px, py), EPS, "t=" + t + " delta=" + delta);
        }
        // Gerade (degenerierte) Bézier-Kurve fällt auf die Streckendistanz zurück.
        assertEquals(1.0, new QuadBezier(0, 0, 1, 0, 2, 0, 0).distance(1, 1), 1e-12);
        assertEquals(0.75, new QuadBezier(0, 0, 1, 2, 2, 0, 0.25).distance(1, 2), EPS);
    }

    @Test
    void smoothUnionBlendsOnlyInsideKAndMorphInterpolates() {
        Circle a = new Circle(0, 0, 1);
        Circle b = new Circle(3, 0, 1);
        SmoothUnion su = new SmoothUnion(a, b, 0.5);
        assertEquals(Math.min(a.distance(-2, 0), b.distance(-2, 0)), su.distance(-2, 0), 1e-15);
        assertTrue(su.distance(1.5, 0) < new Union(a, b).distance(1.5, 0), "Brücke zwischen den Kreisen");
        assertEquals(-0.125, SdfScene2D.smoothMin(0, 0, 0.5), 1e-15);
        assertEquals(1.0, SdfScene2D.smoothMin(1, 3, 0.5), 1e-15);
        Morph m = new Morph(a, new Box(0, 0, 1, 1), 1.0);
        assertEquals(new Box(0, 0, 1, 1).distance(2, 2), m.distance(2, 2), 1e-15);
        assertThrows(IllegalArgumentException.class, SdfScene2D::new);
        assertThrows(IllegalArgumentException.class, () -> new Polygon(0, 0, 1, 1));
        assertEquals(3, new Polygon(0, 0, 4, 0, 0, 4).vertexCount());
    }
}
