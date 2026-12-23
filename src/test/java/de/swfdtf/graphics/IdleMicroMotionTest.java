package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1183}: additive Idle-Mikrobewegungen über der Hauptpose.
 */
class IdleMicroMotionTest {

    private static final int CHEST = 0;
    private static final int HEAD = 1;
    private static final int BLINK = 2;

    @Test
    @DisplayName("#1183 additive Idle-Schicht verändert bei Gewicht 0.0 die Basispose nicht")
    void zeroWeightLeavesBasePoseUnchanged() {
        IdleMicroMotion idle = new IdleMicroMotion(CHEST, HEAD, BLINK, 0.05);
        float[] base = {0.1f, -0.2f, 0.3f};
        float[] pose = base.clone();
        for (double t = 0.0; t < 10.0; t += 0.1) {
            idle.apply(pose, t, 0.0f);
        }
        assertArrayEquals(base, pose, 0.0f);
    }

    @Test
    @DisplayName("#1183 bei Gewicht 1.0 atmet der Brustkorb periodisch")
    void fullWeightBreathsPeriodically() {
        IdleMicroMotion idle = new IdleMicroMotion(CHEST, HEAD, BLINK, 0.05);
        float[] base = {0.0f, 0.0f, 0.0f};
        double t = 1.3;
        float[] a = base.clone();
        float[] b = base.clone();
        idle.apply(a, t, 1.0f);
        idle.apply(b, t + IdleMicroMotion.BREATH_PERIOD, 1.0f);
        assertEquals(a[CHEST], b[CHEST], 1.0e-6);
        float[] peak = base.clone();
        idle.apply(peak, IdleMicroMotion.BREATH_PERIOD / 4.0, 1.0f);
        assertEquals(0.05f, peak[CHEST], 1.0e-6, "Atem-Maximum entspricht der Amplitude");
    }

    @Test
    @DisplayName("#1183 Atmung ist bei halber Periode gegenphasig")
    void breathOscillatesAroundZero() {
        IdleMicroMotion idle = new IdleMicroMotion(CHEST, HEAD, BLINK, 0.05);
        assertTrue(idle.breathOffset(1.0) > 0.0);
        assertEquals(-idle.breathOffset(1.0), idle.breathOffset(1.0 + IdleMicroMotion.BREATH_PERIOD / 2.0), 1.0e-9);
    }
}
