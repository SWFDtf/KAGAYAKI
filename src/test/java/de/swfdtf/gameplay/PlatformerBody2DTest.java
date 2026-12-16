package de.swfdtf.gameplay;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #3035}: deterministischer Frame-Test für Coyote-Time, Puffer und Sprunghöhe. */
class PlatformerBody2DTest {

    private static final List<Rect2f> LEDGE = List.of(new Rect2f(0, 100, 100, 20));
    private static final List<Rect2f> FLOOR = List.of(new Rect2f(-1000, 100, 2000, 20));

    @Test
    void jumpFiveFramesAfterLeavingLedgeIsValid() {
        assertTrue(jumpAfterLedge(5));
        assertTrue(jumpAfterLedge(6), "6 Frames = 100 ms");
        assertFalse(jumpAfterLedge(7), "116,7 ms > 100 ms");
    }

    @Test
    void jumpPressedBeforeLandingIsBufferedFor120Milliseconds() {
        int landing = landingFrame();
        assertTrue(bufferedJump(landing, 5));
        assertTrue(bufferedJump(landing, 7), "116,7 ms");
        assertFalse(bufferedJump(landing, 8), "133 ms > 120 ms");
    }

    @Test
    void releasingEarlyLowersTheJumpAndNoDoubleJump() {
        double full = apex(60);
        double tapped = apex(3);
        assertTrue(tapped < full * 0.6, tapped + " vs " + full);
        PlatformerBody2D body = new PlatformerBody2D(FLOOR, 0, 80, 10, 20);
        assertTrue(body.step(0, true, true));
        assertFalse(body.step(0, true, true));
    }

    @Test
    void sameInputsGiveIdenticalTrajectory() {
        assertEquals(apex(10), apex(10), 0.0);
    }

    private static boolean jumpAfterLedge(int frames) {
        PlatformerBody2D body = new PlatformerBody2D(LEDGE, 80, 80, 10, 20);
        assertTrue(body.isGrounded());
        int guard = 0;
        while (body.isGrounded()) {
            body.step(1, false, false);
            assertTrue(++guard < 120);
        }
        for (int i = 1; i < frames; i++) {
            body.step(1, false, false);
        }
        boolean jumped = body.step(1, true, true);
        if (jumped) {
            assertTrue(body.vy() < 0, "aufwärts");
        }
        return jumped;
    }

    /** Frame (ab 0), in dem der aus 60 Einheiten Höhe fallende Körper den Boden berührt. */
    private static int landingFrame() {
        PlatformerBody2D body = new PlatformerBody2D(FLOOR, 0, 20, 10, 20);
        for (int frame = 0; frame < 200; frame++) {
            body.step(0, false, false);
            if (body.isGrounded()) {
                return frame;
            }
        }
        throw new AssertionError("nie gelandet");
    }

    private static boolean bufferedJump(int landing, int framesBefore) {
        PlatformerBody2D body = new PlatformerBody2D(FLOOR, 0, 20, 10, 20);
        boolean jumped = false;
        for (int frame = 0; frame <= landing + 2; frame++) {
            boolean press = frame == landing - framesBefore;
            jumped |= body.step(0, press, frame >= landing - framesBefore);
        }
        return jumped;
    }

    private static double apex(int holdFrames) {
        PlatformerBody2D body = new PlatformerBody2D(FLOOR, 0, 80, 10, 20);
        double top = body.y();
        for (int frame = 0; frame < 90; frame++) {
            body.step(0, frame == 0, frame < holdFrames);
            top = Math.min(top, body.y());
        }
        assertTrue(body.isGrounded());
        return 80 - top;
    }
}
