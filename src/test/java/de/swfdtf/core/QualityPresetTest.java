package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests zu {@code #5541}: Startwerte je Geräteklasse und Überschreibung durch den Spieler.
 */
class QualityPresetTest {

    @Test
    void lowTierStartsWithReducedResolutionDensityAndNoPostProcessing() {
        QualityPreset low = QualityPreset.forTier(DeviceTierClassifier.Tier.LOW);
        assertEquals(0.75, low.resolutionScale());
        assertEquals(25, low.particleDensityPercent());
        assertFalse(low.postProcessing());
        assertEquals(2_000, low.particleCount(8_000));
    }

    @Test
    void higherTiersAreNotLowerThanLowTier() {
        QualityPreset low = QualityPreset.forTier(DeviceTierClassifier.Tier.LOW);
        QualityPreset mid = QualityPreset.forTier(DeviceTierClassifier.Tier.MID);
        QualityPreset high = QualityPreset.forTier(DeviceTierClassifier.Tier.HIGH);
        assertTrue(low.resolutionScale() <= mid.resolutionScale());
        assertTrue(mid.resolutionScale() <= high.resolutionScale());
        assertTrue(low.particleDensityPercent() <= mid.particleDensityPercent());
        assertTrue(mid.particleDensityPercent() <= high.particleDensityPercent());
        assertTrue(high.postProcessing());
    }

    @Test
    void playerOverridesReplaceOnlyTheValuesTheyName() {
        QualityPreset low = QualityPreset.forTier(DeviceTierClassifier.Tier.LOW);
        QualityPreset overridden = low.withOverrides(null, 50, true);
        assertEquals(0.75, overridden.resolutionScale());
        assertEquals(50, overridden.particleDensityPercent());
        assertTrue(overridden.postProcessing());
        assertEquals(low, low.withOverrides(null, null, null));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new QualityPreset(0.1, 50, false));
        assertThrows(IllegalArgumentException.class, () -> new QualityPreset(1.5, 50, false));
        assertThrows(IllegalArgumentException.class, () -> new QualityPreset(1.0, 101, false));
        assertThrows(IllegalArgumentException.class, () -> new QualityPreset(Double.NaN, 50, false));
    }
}
