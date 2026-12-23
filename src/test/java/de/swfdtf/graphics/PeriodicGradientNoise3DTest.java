package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link PeriodicGradientNoise3D} (#1759). */
class PeriodicGradientNoise3DTest {

    private static final int PERIOD = 8;

    /** f(x + P) = f(x) auf jeder Achse, also ohne Schnittkante im Volumen. */
    @Test
    void noiseRepeatsExactlyOnEachAxis() {
        PeriodicGradientNoise3D n = new PeriodicGradientNoise3D(PERIOD, 1234L);
        Random rnd = new Random(1);
        for (int i = 0; i < 2000; i++) {
            double x = rnd.nextDouble() * 20 - 10;
            double y = rnd.nextDouble() * 20 - 10;
            double z = rnd.nextDouble() * 20 - 10;
            assertEquals(n.noise(x, y, z), n.noise(x + PERIOD, y, z), 1e-9, "x-Periode");
            assertEquals(n.noise(x, y, z), n.noise(x, y + PERIOD, z), 1e-9, "y-Periode");
            assertEquals(n.noise(x, y, z), n.noise(x, y, z - PERIOD), 1e-9, "z-Periode");
        }
    }

    /** An der Periodengrenze gibt es keinen Sprung: der Unterschied entspricht dem Schritt im Inneren. */
    @Test
    void noSeamAtPeriodBoundary() {
        PeriodicGradientNoise3D n = new PeriodicGradientNoise3D(PERIOD, 99L);
        double eps = 1e-6;
        double seamJump = Math.abs(n.noise(PERIOD - eps, 2.3, 4.7) - n.noise(PERIOD + eps, 2.3, 4.7));
        assertTrue(seamJump < 1e-4, "Sprung an der Naht: " + seamJump);
    }

    /** Die Drift-Phase schließt sich: Phase 1 ergibt dasselbe wie Phase 0. */
    @Test
    void driftLoopsSeamlesslyOverPhase() {
        PeriodicGradientNoise3D n = new PeriodicGradientNoise3D(PERIOD, 5L);
        for (int i = 0; i < 50; i++) {
            double x = 0.37 * i;
            assertEquals(n.driftingNoise(x, 1.1, 2.2, 0.0), n.driftingNoise(x, 1.1, 2.2, 1.0), 1e-9);
        }
    }

    /** Die Werte bleiben im erwarteten Bereich und variieren über den Raum. */
    @Test
    void valuesAreBoundedAndVary() {
        PeriodicGradientNoise3D n = new PeriodicGradientNoise3D(PERIOD, 7L);
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < 1000; i++) {
            double v = n.noise(i * 0.13, i * 0.07, i * 0.19);
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        assertTrue(min >= -1.0 && max <= 1.0, "Bereich: " + min + " .. " + max);
        assertTrue(max - min > 0.1, "Rauschen variiert nicht");
    }

    /** Eine Periode unter 2 wird abgelehnt. */
    @Test
    void periodBelowTwoIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PeriodicGradientNoise3D(1, 0L));
    }
}
