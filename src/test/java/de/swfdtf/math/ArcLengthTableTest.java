package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ArcLengthTable} ({@code #1040}).
 */
class ArcLengthTableTest {

    private static final double DT = 1.0 / 60.0;
    private static final int FRAMES_PER_SECOND = 60;
    private static final int SECONDS = 12;

    /** Stark gekrümmter Spline: enge Spirale mit Haarnadelkurven und ungleichen Punktabständen. */
    private static CentripetalSpline2D curvySpline() {
        int n = 24;
        double[] pts = new double[2 * n];
        for (int i = 0; i < n; i++) {
            double r = 0.3 + 0.25 * i;
            double a = 1.9 * i;
            pts[2 * i] = r * Math.cos(a) + ((i % 3 == 0) ? 0.05 : 0.0);
            pts[2 * i + 1] = r * Math.sin(a) * (i % 2 == 0 ? 1.0 : 0.4);
        }
        return CentripetalSpline2D.catmullRom(pts);
    }

    private static double[] knots(CentripetalSpline2D spline) {
        double[] k = new double[spline.pointCount()];
        for (int i = 0; i < k.length; i++) {
            k[i] = spline.knot(i);
        }
        return k;
    }

    /** Unabhängige Referenz: feiner Polygonzug über {@code point(u)} (nutzt weder Gauss noch {@code speed}). */
    private static double polylineLength(CentripetalSpline2D spline, double u0, double u1, int steps) {
        double[] a = spline.point(u0, new double[2]);
        double[] b = new double[2];
        double len = 0.0;
        for (int i = 1; i <= steps; i++) {
            spline.point(u0 + (u1 - u0) * i / steps, b);
            len += Math.hypot(b[0] - a[0], b[1] - a[1]);
            a[0] = b[0];
            a[1] = b[1];
        }
        return len;
    }

    @Test
    void distancePerSecondAlongStronglyCurvedSplineDeviatesLessThanPointTwoPercent() {
        CentripetalSpline2D spline = curvySpline();
        ArcLengthTable table = new ArcLengthTable(spline::speed, knots(spline), 8, 512);
        double speed = table.totalLength() / (SECONDS + 0.5);

        double s = 0.0;
        double uSecondStart = table.parameterAt(0.0);
        double worst = 0.0;
        for (int second = 0; second < SECONDS; second++) {
            for (int f = 0; f < FRAMES_PER_SECOND; f++) {
                s += speed * DT;
            }
            double u = table.parameterAt(s);
            double travelled = polylineLength(spline, uSecondStart, u, 200_000);
            worst = Math.max(worst, Math.abs(travelled - speed) / speed);
            uSecondStart = u;
        }
        assertTrue(worst < 0.002, "Abweichung pro Sekunde muss < 0,2 % sein, war " + worst);

        // Gegenprobe: naive konstante Parametergeschwindigkeit verfehlt das Kriterium deutlich.
        double du = (spline.domainEnd() - spline.domainStart()) / (SECONDS + 0.5);
        double naiveWorst = 0.0;
        for (int second = 0; second < SECONDS; second++) {
            double l = polylineLength(spline, second * du, (second + 1) * du, 20_000);
            naiveWorst = Math.max(naiveWorst, Math.abs(l - speed) / speed);
        }
        assertTrue(naiveWorst > 0.05, "naive Parametrisierung sollte deutlich abweichen: " + naiveWorst);
    }

    @Test
    void gaussLegendre16IsExactForDegree31AndTablesAreMonotone() {
        assertEquals(1.0 / 32.0, ArcLengthTable.gaussLegendre16(x -> Math.pow(x, 31), 0.0, 1.0), 1e-15);
        assertEquals(2.0, ArcLengthTable.gaussLegendre16(Math::sin, 0.0, Math.PI), 1e-14);

        CentripetalSpline2D spline = curvySpline();
        ArcLengthTable table = new ArcLengthTable(spline::speed, knots(spline), 8, 512);
        assertEquals(512, table.sampleCount());
        double prev = -1.0;
        for (int j = 0; j <= table.sampleCount(); j++) {
            double u = table.sampleParameter(j);
            assertTrue(u > prev, "Umkehrtabelle muss streng monoton sein");
            prev = u;
            assertEquals(table.totalLength() * j / table.sampleCount(), table.lengthAt(u),
                    1e-10 * table.totalLength());
        }
        double prevS = -1.0;
        for (int i = 0; i <= 1000; i++) {
            double u = spline.domainEnd() * i / 1000.0;
            double sAt = table.lengthAt(u);
            assertTrue(sAt >= prevS, "s(u) muss monoton sein");
            prevS = sAt;
        }
        for (int i = 0; i <= 777; i++) {
            double target = table.totalLength() * i / 777.0;
            assertEquals(target, table.lengthAt(table.parameterAt(target)), 1e-10 * table.totalLength());
        }
        assertEquals(polylineLength(spline, 0.0, spline.domainEnd(), 400_000), table.totalLength(),
                1e-6 * table.totalLength());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new ArcLengthTable(u -> 1.0, new double[] {0.0}, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ArcLengthTable(u -> 1.0, new double[] {1.0, 0.0}, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ArcLengthTable(u -> 0.0, new double[] {0, 1}, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ArcLengthTable(u -> 1.0, new double[] {0, 1}, 0, 1));
    }
}
