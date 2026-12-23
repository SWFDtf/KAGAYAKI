package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TemporalHistoryGuard} (#1744). */
class TemporalHistoryGuardTest {

    private static final Vec3 FORWARD = new Vec3(0.0, 0.0, -1.0);

    /** Ein harter Schnitt (50 m Sprung) wird erkannt. */
    @Test
    void hardTranslationJumpIsCut() {
        assertTrue(TemporalHistoryGuard.isCut(new Vec3(0, 0, 0), new Vec3(50, 0, 0), FORWARD, FORWARD, 2.0, 30.0));
    }

    /** Ein harter Blickwechsel (180 Grad) wird erkannt. */
    @Test
    void hardRotationIsCut() {
        assertTrue(TemporalHistoryGuard.isCut(new Vec3(0, 0, 0), new Vec3(0, 0, 0), FORWARD,
                new Vec3(0.0, 0.0, 1.0), 2.0, 30.0));
    }

    /** Schnelle, aber kontinuierliche Kamerafahrt und Schwenk lösen keinen Schnitt aus. */
    @Test
    void fastContinuousMotionIsNotCut() {
        Vec3 nextForward = new Vec3(Math.sin(Math.toRadians(2.0)), 0.0, -Math.cos(Math.toRadians(2.0)));
        assertFalse(TemporalHistoryGuard.isCut(new Vec3(0, 0, 0), new Vec3(0.5, 0, 0), FORWARD, nextForward,
                2.0, 30.0));
    }

    /** Im ersten Frame nach einem Schnitt entspricht die Ausgabe bitgenau dem aktuellen Frame. */
    @Test
    void firstFrameAfterCutIsBitIdenticalToCurrentFrame() {
        float[] current = {0.1f, 0.25f, 0.5f, 0.75f, 1.0f, 0.0f};
        float[] history = {0.9f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f};
        assertArrayEquals(current, TemporalHistoryGuard.resolve(current, history, true, 0.9f));
    }

    /** Ohne Schnitt wird der Verlauf gemischt, so dass Glättung erhalten bleibt. */
    @Test
    void withoutCutHistoryIsBlended() {
        float[] out = TemporalHistoryGuard.resolve(new float[] {0.0f}, new float[] {1.0f}, false, 0.5f);
        assertArrayEquals(new float[] {0.5f}, out);
    }
}
