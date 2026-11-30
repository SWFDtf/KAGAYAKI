package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link DollySpline} ({@code #1643}).
 */
class DollySplineTest {

    private static final double DT = 1.0 / 60.0;

    /** 3D-Kameraschiene mit stark variierenden Kontrollpunktabständen (0,05 … 16 Einheiten). */
    private static final double[] RAIL = {
        0, 0, 0,
        0.05, 0.02, 0,
        3, 1, 0.5,
        3.1, 1.2, 0.4,
        10, -2, 3,
        10.5, -2, 3.2,
        25, 5, 0,
        25.2, 5.1, 0.1,
        30, 12, -4,
    };

    /** Unabhängige Referenz: feiner Polygonzug über die Position (nutzt weder Gauss noch Umkehrtabelle). */
    private static double polyline(DollySpline rail, double u0, double u1, int steps) {
        double[] a = rail.positionAtParameter(u0, new double[3]);
        double[] b = new double[3];
        double len = 0.0;
        for (int i = 1; i <= steps; i++) {
            rail.positionAtParameter(u0 + (u1 - u0) * i / steps, b);
            len += Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1])
                    + (b[2] - a[2]) * (b[2] - a[2]));
            System.arraycopy(b, 0, a, 0, 3);
        }
        return len;
    }

    private static void assertConstantSpeedDrive(DollySpline rail) {
        double speed = rail.length() / 9.0;
        double uPrev = rail.parameterAtDistance(0.0);
        double travelled = 0.0;
        double worstFrame = 0.0;
        double worstTotal = 0.0;
        int frames = (int) (rail.length() / (speed * DT));
        for (int f = 1; f <= frames; f++) {
            double target = speed * DT * f;
            double u = rail.parameterAtDistance(target);
            double step = polyline(rail, uPrev, u, 256);
            travelled += step;
            worstFrame = Math.max(worstFrame, Math.abs(step - speed * DT) / (speed * DT));
            worstTotal = Math.max(worstTotal, Math.abs(travelled - target) / target);
            uPrev = u;
        }
        assertTrue(worstTotal < 0.001, "Soll-Wegstrecke vs. Bogenlänge muss < 0,1 % sein, war " + worstTotal);
        assertTrue(worstFrame < 0.001, "Strecke je Frame (ruckfrei) muss < 0,1 % abweichen, war " + worstFrame);
    }

    @Test
    void catmullRomRailKeepsTargetDistanceWithinPointOnePercent() {
        assertConstantSpeedDrive(DollySpline.catmullRom(RAIL, 3, DollySpline.DEFAULT_SAMPLES));
    }

    @Test
    void hermiteRailKeepsTargetDistanceWithinPointOnePercent() {
        int n = RAIL.length / 3;
        double[] tangents = new double[RAIL.length];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1);
            int b = Math.min(n - 1, i + 1);
            for (int d = 0; d < 3; d++) {
                tangents[3 * i + d] = 0.5 * (RAIL[3 * b + d] - RAIL[3 * a + d]);
            }
        }
        assertConstantSpeedDrive(DollySpline.hermite(RAIL, tangents, 3, 64));
    }

    @Test
    void lookupTableIsUniformlySampledInArcLength() {
        DollySpline rail = DollySpline.catmullRom(RAIL, 3, 128);
        ArcLengthTable table = rail.arcLengthTable();
        assertEquals(128, table.sampleCount());
        for (int j = 0; j <= 128; j++) {
            assertEquals(rail.length() * j / 128.0, table.lengthAt(table.sampleParameter(j)), 1e-9 * rail.length());
        }
        double[] dir = rail.directionAtDistance(rail.length() * 0.37, new double[3]);
        assertEquals(1.0, Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]), 1e-12);
        double[] end = rail.positionAtDistance(rail.length() + 5.0, new double[3]);
        assertEquals(30.0, end[0], 1e-12);
        assertEquals(12.0, end[1], 1e-12);
        assertEquals(-4.0, end[2], 1e-12);
        assertEquals(3, rail.dimension());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> DollySpline.catmullRom(RAIL, 0, 16));
        assertThrows(IllegalArgumentException.class, () -> DollySpline.catmullRom(new double[] {1, 2}, 2, 16));
        assertThrows(IllegalArgumentException.class, () -> DollySpline.hermite(RAIL, new double[3], 3, 16));
    }
}
