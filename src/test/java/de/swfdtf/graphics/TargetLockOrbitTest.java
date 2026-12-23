package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link TargetLockOrbit} (Ziel {@code #1191}). */
class TargetLockOrbitTest {

    /** 1000 Umläufe: der Abstand bleibt konstant bis auf Rundungsfehler. */
    @Test
    void distanceToTargetStaysConstantAcrossManyRevolutions() {
        double radius = 3.0;
        TargetLockOrbit orbit = new TargetLockOrbit(radius, 2.0, 0.0, 10.0, -4.0);
        double dt = 1.0 / 60.0;
        double revolutionSeconds = 2.0 * Math.PI / 2.0;
        int steps = (int) Math.round(1000 * revolutionSeconds / dt);
        double worstError = 0;
        for (int i = 0; i < steps; i++) {
            orbit.step(dt, 10.0, -4.0);
            worstError = Math.max(worstError, Math.abs(orbit.distanceTo(10.0, -4.0) - radius));
        }
        assertTrue(worstError < 1e-9, "Abweichung " + worstError);
    }

    /** Die Blickrichtung zeigt exakt auf das Ziel. */
    @Test
    void headingPointsExactlyAtTarget() {
        TargetLockOrbit orbit = new TargetLockOrbit(2.0, 1.5, 0.3, 0.0, 0.0);
        for (int i = 0; i < 500; i++) {
            orbit.step(0.02, 0.0, 0.0);
            double expected = Math.atan2(-orbit.y(), -orbit.x());
            assertEquals(expected, orbit.heading(), 1e-12);
        }
    }

    /** Ein sich bewegendes Ziel wird in jedem Schritt mit dem Abstand r umkreist. */
    @Test
    void movingTargetKeepsRadiusAndAlignment() {
        double radius = 1.5;
        TargetLockOrbit orbit = new TargetLockOrbit(radius, -3.0, 1.0, 0.0, 0.0);
        for (int i = 0; i < 2000; i++) {
            double tx = 0.05 * i;
            double ty = Math.sin(0.01 * i);
            orbit.step(1.0 / 120.0, tx, ty);
            assertEquals(radius, orbit.distanceTo(tx, ty), 1e-9);
            assertEquals(Math.atan2(ty - orbit.y(), tx - orbit.x()), orbit.heading(), 1e-12);
        }
    }

    /** Ein nicht positiver Radius wird abgelehnt. */
    @Test
    void nonPositiveRadiusIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TargetLockOrbit(0.0, 1.0, 0.0, 0.0, 0.0));
    }
}
