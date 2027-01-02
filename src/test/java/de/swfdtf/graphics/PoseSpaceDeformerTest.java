package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4864}: Ellbogen-Korrektur-Blendshape erreicht volles Gewicht bei 120° Beugung
 * und null bei Streckung (0°).
 */
class PoseSpaceDeformerTest {

    @Test
    void elbowCorrectiveReachesFullWeightAtOneHundredTwentyAndZeroAtExtension() {
        float[][] poses = {
            {0f},
            {60f},
            {120f}
        };
        float[][] weights = {
            {0.0f},
            {0.45f},
            {1.0f}
        };
        PoseSpaceDeformer deformer = new PoseSpaceDeformer(poses, weights, 0.015f);
        float[] out = new float[1];

        deformer.evaluate(new float[] {0f}, out, true);
        assertEquals(0.0f, out[0], 1e-4f, "Bei Streckung (0°) muss Gewicht 0 sein");

        deformer.evaluate(new float[] {60f}, out, true);
        assertEquals(0.45f, out[0], 1e-4f);

        deformer.evaluate(new float[] {120f}, out, true);
        assertEquals(1.0f, out[0], 1e-4f, "Bei 120° Beugung muss volles Gewicht (1.0) erreicht sein");

        float prev = -1f;
        for (int deg = 0; deg <= 120; deg += 15) {
            deformer.evaluate(new float[] {deg}, out, true);
            assertTrue(out[0] >= prev - 1e-4f, "Korrekturgewicht muss monoton ansteigen");
            prev = out[0];
        }
    }

    @Test
    void supportsMultiDimensionalPoseDrivers() {
        float[][] poses = {
            {0f, 0f},
            {90f, 0f},
            {0f, 90f}
        };
        float[][] weights = {
            {0f, 0f},
            {1f, 0f},
            {0f, 1f}
        };
        PoseSpaceDeformer deformer = new PoseSpaceDeformer(poses, weights, 0.02f);
        float[] out = new float[2];
        deformer.evaluate(new float[] {90f, 0f}, out, true);
        assertEquals(1f, out[0], 1e-4f);
        assertEquals(0f, out[1], 1e-4f);
        deformer.evaluate(new float[] {0f, 90f}, out, true);
        assertEquals(0f, out[0], 1e-4f);
        assertEquals(1f, out[1], 1e-4f);
    }
}
