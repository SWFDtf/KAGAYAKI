package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zur Anonymisierung und Vorhersage von {@code #5620}. */
class FieldProfileAdvisorTest {

    private static final QualityPreset HIGH = QualityPreset.forTier(DeviceTierClassifier.Tier.HIGH);
    private static final QualityPreset LOW = QualityPreset.forTier(DeviceTierClassifier.Tier.LOW);

    @Test
    void featuresAreCoarseAndContainNoRendererString() {
        FieldProfileAdvisor.Features features = FieldProfileAdvisor.Features.of(
                new DeviceTierClassifier.Profile("NVIDIA GeForce RTX 4090 SN-12345", 31L << 30, 12), 6.6e8);
        assertEquals("nvidia", features.gpuFamily());
        assertEquals(5, features.memoryLog2());
        assertFalse(features.toString().contains("12345"));
    }

    @Test
    void consentIsRequiredAndSlowNeighboursLowerTheProfile() {
        FieldProfileAdvisor advisor = new FieldProfileAdvisor();
        FieldProfileAdvisor.Features slow = new FieldProfileAdvisor.Features("intel", 3, 2, 27.0);
        assertFalse(advisor.submit(new FieldProfileAdvisor.Sample(slow, HIGH, 5.0), false));
        assertEquals(0, advisor.sampleCount());
        assertTrue(advisor.suggest(slow, 60, List.of(HIGH, LOW)).isEmpty());

        advisor.submit(new FieldProfileAdvisor.Sample(slow, HIGH, 40.0), true);
        advisor.submit(new FieldProfileAdvisor.Sample(slow, LOW, 8.0), true);
        FieldProfileAdvisor.Suggestion suggestion = advisor.suggest(slow, 60, List.of(HIGH, LOW)).orElseThrow();
        assertEquals(LOW, suggestion.preset());
        assertTrue(suggestion.meetsTargetPrediction());
    }
}
