package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1150}: Wandlauf mit rotierender Gravitation um einen konvexen Klotz.
 */
class SurfaceGravityWalker2DTest {

    private static final double[] SQUARE = {-1, -1, 1, -1, 1, 1, -1, 1};

    @Test
    @DisplayName("#1150 Figur umläuft den Klotz vollständig ohne Bodenkontakt zu verlieren")
    void walkerCompletesLoopAroundConvexBlockKeepingContact() {
        SurfaceGravityWalker2D walker = new SurfaceGravityWalker2D(SQUARE, 0.5, 0.0);
        double perimeter = walker.perimeter();
        assertEquals(8.0, perimeter, 1.0e-12);
        double[] start = walker.position(null);
        double totalTurn = 0.0;
        double[] g = new double[2];
        double previous = Math.atan2(gravityAt(walker, g)[1], g[0]);
        int steps = 800;
        double dist = perimeter / steps;
        for (int i = 0; i < steps; i++) {
            walker.move(dist);
            double[] p = walker.position(null);
            assertOnBoundary(p);
            double[] gv = gravityAt(walker, g);
            assertEquals(1.0, Math.hypot(gv[0], gv[1]), 1.0e-9);
            assertTrue(gv[0] * (0.0 - p[0]) + gv[1] * (0.0 - p[1]) > 0.0,
                    "Gravitation muss in den Klotz zeigen");
            double angle = Math.atan2(gv[1], gv[0]);
            double delta = angle - previous;
            while (delta > Math.PI) {
                delta -= 2.0 * Math.PI;
            }
            while (delta <= -Math.PI) {
                delta += 2.0 * Math.PI;
            }
            totalTurn += delta;
            previous = angle;
        }
        assertEquals(Math.abs(totalTurn), 2.0 * Math.PI, 0.05, "Gravitation muss einmal voll umlaufen");
        double[] end = walker.position(null);
        assertEquals(start[0], end[0], 1.0e-9);
        assertEquals(start[1], end[1], 1.0e-9);
    }

    @Test
    @DisplayName("#1150 Gravitation rotiert an der Ecke stetig zwischen den beiden Kantennormalen")
    void gravityRotatesAcrossCornerWindow() {
        SurfaceGravityWalker2D walker = new SurfaceGravityWalker2D(SQUARE, 0.5, 1.0);
        double[] g = new double[2];
        gravityAt(walker, g);
        assertEquals(0.0, g[0], 1.0e-9);
        assertEquals(1.0, g[1], 1.0e-9, "Auf der unteren Kante zeigt die Gravitation nach oben");
        walker.move(1.0);
        gravityAt(walker, g);
        double half = Math.sqrt(0.5);
        assertEquals(-half, g[0], 1.0e-9, "In der Ecke liegt die Gravitation auf halbem Winkel");
        assertEquals(half, g[1], 1.0e-9);
    }

    @Test
    @DisplayName("#1150 ungültige Polygone werden abgelehnt")
    void invalidPolygonsAreRejected() {
        double[] clockwise = {-1, -1, -1, 1, 1, 1, 1, -1};
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new SurfaceGravityWalker2D(clockwise, 0.5, 0.0));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new SurfaceGravityWalker2D(SQUARE, 2.5, 0.0));
    }

    private static double[] gravityAt(SurfaceGravityWalker2D walker, double[] out) {
        return walker.gravity(out);
    }

    private static void assertOnBoundary(double[] p) {
        boolean onEdge = Math.abs(Math.abs(p[0]) - 1.0) < 1.0e-9 || Math.abs(Math.abs(p[1]) - 1.0) < 1.0e-9;
        assertTrue(onEdge, "Position muss auf dem Klotzrand liegen: " + p[0] + "," + p[1]);
    }
}
