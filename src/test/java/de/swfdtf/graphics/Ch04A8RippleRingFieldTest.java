package de.swfdtf.graphics;

import de.swfdtf.graphics.RippleRingField.Ring;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RippleRingField} (Kapitel 4, Ziel #1783). */
class Ch04A8RippleRingFieldTest {

    private static final double SPEED = 0.8;
    private static final double LIFETIME = 2.0;
    private static final double PERIOD = 4.0;
    private static final RippleRingField FIELD = new RippleRingField(SPEED, LIFETIME, 0.15, 0.02, PERIOD);

    @Test
    void ch04a8_1783_radiusGrowsLinearlyInTime() {
        Ring ring = new Ring(1.0, 1.0, 0.5);
        for (int k = 0; k < 20; k++) {
            double t = 0.5 + k * 0.05;
            assertEquals(SPEED * (t - 0.5), FIELD.radius(ring, t), 1.0e-12);
        }
        assertEquals(0.0, FIELD.radius(ring, 0.5), 1.0e-12);
    }

    @Test
    void ch04a8_1783_normalStrengthFadesQuadraticallyAndIsExactlyZeroAtLifetime() {
        Ring ring = new Ring(0.0, 0.0, 0.0);
        for (int k = 1; k < 20; k++) {
            double age = k * LIFETIME / 20.0;
            double expected = (1.0 - age / LIFETIME) * (1.0 - age / LIFETIME);
            assertEquals(expected, FIELD.normalStrength(ring, age), 1.0e-12);
        }
        assertEquals(0.0, FIELD.normalStrength(ring, LIFETIME), 0.0);
        assertEquals(0.0, FIELD.normalStrength(ring, LIFETIME + 1.0), 0.0);
        assertEquals(0.0, FIELD.normalStrength(ring, 0.0), 0.0);
    }

    @Test
    void ch04a8_1783_prunedRemovesRingsAfterLifetime() {
        List<Ring> rings = List.of(new Ring(0.0, 0.0, 0.0), new Ring(1.0, 1.0, 1.5));
        List<Ring> alive = FIELD.pruned(rings, 2.5);
        assertEquals(1, alive.size());
        assertEquals(1.5, alive.get(0).spawnTime(), 0.0);
    }

    @Test
    void ch04a8_1783_gradientSumsMatchNumericalHeightDerivativeForTwoRings() {
        List<Ring> rings = List.of(new Ring(1.0, 1.0, 0.0), new Ring(2.2, 1.3, 0.4));
        double time = 1.2;
        double eps = 1.0e-6;
        for (double x = 0.2; x < 3.5; x += 0.37) {
            for (double y = 0.1; y < 3.5; y += 0.41) {
                double[] g = FIELD.gradient(x, y, time, rings);
                double nx = (FIELD.height(x + eps, y, time, rings) - FIELD.height(x - eps, y, time, rings))
                        / (2.0 * eps);
                double ny = (FIELD.height(x, y + eps, time, rings) - FIELD.height(x, y - eps, time, rings))
                        / (2.0 * eps);
                assertEquals(nx, g[0], 1.0e-4, "dh/dx bei " + x + "," + y);
                assertEquals(ny, g[1], 1.0e-4, "dh/dy bei " + x + "," + y);
            }
        }
    }

    @Test
    void ch04a8_1783_ringCrossingTileSeamHasNoCut() {
        List<Ring> rings = List.of(new Ring(PERIOD - 0.05, 2.0, 0.0));
        double time = 0.35;
        for (double y = 0.5; y < 3.5; y += 0.5) {
            assertEquals(FIELD.height(0.0, y, time, rings), FIELD.height(PERIOD, y, time, rings), 1.0e-12);
        }
        double across = FIELD.height(0.02, 2.0, time, rings);
        assertTrue(across > 0.0, "Welle muss über die Naht laufen");
        double jump = Math.abs(FIELD.height(0.001, 2.0, time, rings)
                - FIELD.height(PERIOD - 0.001, 2.0, time, rings));
        assertTrue(jump < 1.0e-3, "Sprung an der Naht: " + jump);
    }
}
