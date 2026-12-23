package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AeroMotion2DTest {

    private static final AeroMotion2D.Profile WING = new AeroMotion2D.Profile(0.02, 0.3, 0.0, 0.0, 0.0);

    @Test
    void gliderLiftIsPositiveAndProportionalToAngleOfAttack() {
        double base = -AeroMotion2D.force(WING, 10, 0, 0.05, 0).y();
        assertTrue(base > 0);
        for (int k = 2; k <= 5; k++) {
            assertEquals(k * base, -AeroMotion2D.force(WING, 10, 0, 0.05 * k, 0).y(), 1e-9);
        }
        assertEquals(-base, -AeroMotion2D.force(WING, 10, 0, -0.05, 0).y(), 1e-9);
        assertEquals(base, -AeroMotion2D.force(WING, -10, 0, Math.PI - 0.05, 0).y(), 1e-9);
        assertTrue(-AeroMotion2D.force(WING, 10, 0, 1.2, 0).y() < -AeroMotion2D.force(WING, 10, 0, 0.3, 0).y());
    }

    @Test
    void magnusDragAndBuoyancy() {
        AeroMotion2D.Profile ball = new AeroMotion2D.Profile(0, 0.3, 0.5, 0.1, 2.0);
        AeroMotion2D.Force still = AeroMotion2D.force(ball, 0, 0, 0, 5);
        assertEquals(-2.0, still.y(), 1e-12);
        AeroMotion2D.Force back = AeroMotion2D.force(ball, 10, 0, 0, 5);
        assertEquals(-5.0, back.x(), 1e-12);
        assertEquals(-7.0, back.y(), 1e-12);
        assertEquals(3.0, AeroMotion2D.force(ball, 10, 0, 0, -5).y(), 1e-12);
    }
}
