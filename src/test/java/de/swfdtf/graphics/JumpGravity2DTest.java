package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1087}: variable Sprunghöhe, Apex-Hangtime und Fast-Fall. */
class JumpGravity2DTest {

    private static final JumpGravity2D CURVE = new JumpGravity2D(1800.0, 60.0, 0.5, 1.6);

    private static double jumpHeight(boolean held, double dt) {
        SolidWorld2D ground = (x0, y0, x1, y1) -> y1 > 300.0;
        PlatformerMotor2D motor = new PlatformerMotor2D(ground, PlatformerMotor2D.Config.defaults(), 16, 32);
        motor.setJumpGravity(CURVE);
        motor.setPosition(0.0, 268.0);
        double top = motor.y();
        motor.step(dt, 0.0, true, held);
        for (int i = 0; i < 2.0 / dt; i++) {
            top = Math.min(top, motor.y());
            motor.step(dt, 0.0, false, held);
        }
        return 268.0 - top;
    }

    @Test
    void shortTapReachesHalfTheHeldHeightReproducibly() {
        for (double dt : new double[] {1.0 / 60, 1.0 / 120}) {
            double held = jumpHeight(true, dt);
            double tap = jumpHeight(false, dt);
            assertEquals(0.5, tap / held, 0.01, "tap " + tap + " held " + held);
            assertEquals(tap, jumpHeight(false, dt), 0.0);
            assertEquals(CURVE.heldHeight(520.0), held, 1.0);
        }
    }

    @Test
    void gravityDependsOnThePhase() {
        assertTrue(CURVE.gravityAt(-10.0, true, 520.0) < CURVE.gravity());
        assertTrue(CURVE.gravityAt(-300.0, false, 520.0) > CURVE.gravity());
        assertEquals(1800.0 * 1.6, CURVE.gravityAt(300.0, true, 520.0), 0.0);
    }
}
