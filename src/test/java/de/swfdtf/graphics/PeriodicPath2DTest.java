package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1181}: Orbit-, Epizyklen- und Lissajous-Pfadgeneratoren.
 */
class PeriodicPath2DTest {

    @Test
    @DisplayName("#1181 geschlossene 3:2-Lissajous-Kurve kehrt nach einer Grundperiode an den Startpunkt zurück")
    void lissajousThreeTwoClosesAfterOneFundamentalPeriod() {
        PeriodicPath2D curve = PeriodicPath2D.lissajous(1.0, 1.0, 3, 2, 0.3, 0.7);
        assertEquals(2.0 * Math.PI, curve.period(), 1.0e-12);
        double[] start = curve.point(0.0, null);
        double[] end = curve.point(curve.period(), null);
        assertEquals(start[0], end[0], 1.0e-9);
        assertEquals(start[1], end[1], 1.0e-9);
        double minEarlier = Double.POSITIVE_INFINITY;
        for (double t = 0.05; t < curve.period() - 0.05; t += 0.001) {
            double[] p = curve.point(t, null);
            minEarlier = Math.min(minEarlier, Math.hypot(p[0] - start[0], p[1] - start[1]));
        }
        assertTrue(minEarlier > 1.0e-3, "Kurve darf vor der Grundperiode nicht zum Startpunkt zurückkehren");
    }

    @Test
    @DisplayName("#1181 Orbit und Epizyklus liefern periodische Punkte")
    void orbitAndEpicycleArePeriodic() {
        PeriodicPath2D orbit = PeriodicPath2D.orbit(3.0, 2.0, 0.5);
        double[] a = orbit.point(0.7, null);
        double[] b = orbit.point(0.7 + orbit.period(), null);
        assertEquals(a[0], b[0], 1.0e-9);
        assertEquals(a[1], b[1], 1.0e-9);
        PeriodicPath2D epicycle = PeriodicPath2D.epicycle(5.0, 1.0, 4);
        double[] c = epicycle.point(0.3, null);
        double[] d = epicycle.point(0.3 + epicycle.period(), null);
        assertEquals(c[0], d[0], 1.0e-9);
        assertEquals(c[1], d[1], 1.0e-9);
    }
}
