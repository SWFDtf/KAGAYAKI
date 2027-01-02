package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4913}: 90°-Drehung im Stand endet mit Fehler unter 2°.
 */
class TurnInPlaceControllerTest {

    @Test
    void ninetyDegreeTurnInPlaceFinishesWithinTwoDegrees() {
        TurnInPlaceController controller = new TurnInPlaceController(45f, 0.6f, t -> t * t * (3f - 2f * t));
        controller.reset(0f);
        controller.setTargetYaw(90f);

        float dt = 1f / 60f;
        TurnInPlaceController.TurnDirection dir = controller.update(dt, false);
        assertEquals(TurnInPlaceController.TurnDirection.LEFT, dir);
        assertTrue(controller.isTurning());

        float prevYaw = controller.rootYawDeg();
        for (int i = 1; i < 60 && controller.isTurning(); i++) {
            controller.update(dt, false);
            assertTrue(controller.rootYawDeg() >= prevYaw - 1e-4f);
            prevYaw = controller.rootYawDeg();
        }
        assertFalse(controller.isTurning());
        assertEquals(TurnInPlaceController.TurnDirection.NONE, controller.direction());
        assertTrue(Math.abs(controller.remainingYawErrorDeg()) < 2.0f,
                "Restfehler: " + controller.remainingYawErrorDeg() + "°");
    }

    @Test
    void handlesWrapAroundThresholdAndMovingCancel() {
        TurnInPlaceController controller = new TurnInPlaceController();
        controller.reset(170f);
        controller.setTargetYaw(190f); // nur 20° Differenz -> keine Drehung
        assertEquals(TurnInPlaceController.TurnDirection.NONE, controller.update(1f / 60f, false));

        // 170° -> -100° = +90° kürzester Bogen nach links
        controller.setTargetYaw(-100f);
        assertEquals(TurnInPlaceController.TurnDirection.LEFT, controller.update(1f / 60f, false));
        for (int i = 0; i < 60; i++) {
            controller.update(1f / 60f, false);
        }
        assertTrue(Math.abs(controller.remainingYawErrorDeg()) < 2.0f);

        // Rechtsdrehung und Abbruch bei Bewegung
        controller.reset(0f);
        controller.setTargetYaw(-90f);
        assertEquals(TurnInPlaceController.TurnDirection.RIGHT, controller.update(1f / 60f, false));
        assertEquals(TurnInPlaceController.TurnDirection.NONE, controller.update(1f / 60f, true));
        assertFalse(controller.isTurning());
    }
}
