package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4929}: Solver respektiert alle Grenzen in 10 000 zufälligen Zielpositionen.
 */
class SwingTwistLimitTest {

    @Test
    void respectsEllipticalSwingAndTwistLimitsAcrossTenThousandRandomTargets() {
        SwingTwistLimit limit = new SwingTwistLimit(
                (float) Math.toRadians(60.0),
                (float) Math.toRadians(35.0),
                (float) Math.toRadians(-45.0),
                (float) Math.toRadians(70.0));

        // Innere Rotation bleibt unverändert
        Quaternionf inside = new Quaternionf().rotateYXZ(0.2f, 0.2f, 0.1f).normalize();
        assertTrue(limit.isWithinLimits(inside, 1e-3f));
        Quaternionf insideCopy = new Quaternionf(inside);
        limit.clamp(insideCopy);
        assertEquals(1f, Math.abs(inside.dot(insideCopy)), 1e-4f);

        // Weit außerhalb liegende Rotation wird verworfen und sauber geklemmt
        Quaternionf outside = new Quaternionf().rotateYXZ(2.2f, 1.8f, 1.5f).normalize();
        assertFalse(limit.isWithinLimits(outside, 1e-3f));
        limit.clamp(outside);
        assertTrue(limit.isWithinLimits(outside, 1e-3f));

        // 10.000 zufällige Orientierungen
        Random rng = new Random(1337L);
        for (int i = 0; i < 10_000; i++) {
            float rx = (rng.nextFloat() * 2f - 1f) * (float) Math.PI;
            float ry = (rng.nextFloat() * 2f - 1f) * (float) Math.PI;
            float rz = (rng.nextFloat() * 2f - 1f) * (float) Math.PI;
            Quaternionf q = new Quaternionf().rotateXYZ(rx, ry, rz).normalize();
            limit.clamp(q);
            assertTrue(limit.isWithinLimits(q, 2e-3f), "Verletzung bei Probe #" + i + ": " + q);
        }
    }
}
