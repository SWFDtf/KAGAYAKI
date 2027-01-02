package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4920}: Bizeps wölbt sich bei Armbeugung um den konfigurierten Prozentsatz bei
 * Volumenerhaltung.
 */
class MuscleDeformerTest {

    @Test
    void bicepsBulgesByConfiguredPercentageWhileConservingVolume() {
        float maxAngle = (float) Math.toRadians(120.0);
        float bulgePercent = 0.30f; // +30 %
        MuscleDeformer.MuscleSpec biceps = new MuscleDeformer.MuscleSpec(
                "biceps", 0.04f, 0.14f, 0.04f, maxAngle, bulgePercent);
        MuscleDeformer deformer = new MuscleDeformer(biceps);

        MuscleDeformer.MuscleState rest = deformer.evaluateStatic(0f);
        assertEquals(0f, rest.bulgeFraction(), 1e-6f);
        assertEquals(0.04f, rest.radiusX(), 1e-6f);
        assertEquals(1.0f, rest.volumeRatio(), 1e-5f);

        MuscleDeformer.MuscleState half = deformer.evaluateStatic(maxAngle * 0.5f);
        assertEquals(0.15f, half.bulgeFraction(), 1e-5f);
        assertEquals(0.04f * 1.15f, half.radiusX(), 1e-5f);
        assertEquals(1.0f, half.volumeRatio(), 1e-5f);

        MuscleDeformer.MuscleState full = deformer.evaluateStatic(maxAngle);
        assertEquals(0.30f, full.bulgeFraction(), 1e-5f);
        assertEquals(0.04f * 1.30f, full.radiusX(), 1e-5f);
        assertEquals(0.04f * 1.30f, full.radiusZ(), 1e-5f);
        assertTrue(full.radiusY() < 0.14f);
        assertEquals(1.0f, full.volumeRatio(), 1e-5f);

        // Dynamische Feder nähert sich dem Zielzustand und erhält das Volumen in jedem Schritt
        deformer.reset(0f);
        MuscleDeformer.MuscleState settled = full;
        for (int i = 0; i < 60; i++) {
            settled = deformer.update(1f / 60f, maxAngle);
            assertEquals(1.0f, settled.volumeRatio(), 1e-4f);
        }
        assertEquals(0.30f, settled.bulgeFraction(), 0.01f);
    }
}
