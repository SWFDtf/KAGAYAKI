package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LensFlareVisibilityTest {

    @Test
    void visibilityIsProportionalToUnoccludedLightPixels() {
        boolean[] mask = {true, true, true, true, false};
        float[] lightDepth = {0.5f, 0.5f, 0.5f, 0.5f, 0.0f};
        float[] sceneDepth = {1.0f, 1.0f, 0.2f, 0.2f, 1.0f};
        double fraction = LensFlareVisibility.unoccludedFraction(mask, lightDepth, sceneDepth);
        assertEquals(0.5, fraction, 1e-12);
        assertEquals(0.4, LensFlareVisibility.flareAlpha(fraction, 0.8), 1e-12);
    }

    @Test
    void fullyVisibleAndFullyOccludedLightsGiveExtremes() {
        boolean[] mask = {true, true};
        float[] lightDepth = {0.1f, 0.1f};
        assertEquals(1.0, LensFlareVisibility.unoccludedFraction(mask, lightDepth, new float[] {0.9f, 0.9f}), 0.0);
        assertEquals(0.0, LensFlareVisibility.unoccludedFraction(mask, lightDepth, new float[] {0.05f, 0.05f}), 0.0);
    }

    @Test
    void noVisibleLightGivesZero() {
        assertEquals(0.0, LensFlareVisibility.unoccludedFraction(
                new boolean[] {false}, new float[] {0f}, new float[] {1f}), 0.0);
    }

    @Test
    void mismatchedArrayLengthsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LensFlareVisibility.unoccludedFraction(
                new boolean[] {true}, new float[] {0f, 0f}, new float[] {1f}));
    }

    @Test
    void ghostsLieOnTheAxisThroughLightAndCenter() {
        double lightX = 100.0;
        double lightY = 100.0;
        double centerX = 960.0;
        double centerY = 540.0;
        double[][] ghosts = LensFlareVisibility.ghostPositions(lightX, lightY, centerX, centerY, 3);
        assertEquals(3, ghosts.length);
        for (double[] g : ghosts) {
            double cross = (g[0] - centerX) * (centerY - lightY) - (g[1] - centerY) * (centerX - lightX);
            assertEquals(0.0, cross, 1e-9, "Geist liegt nicht auf der Achse");
        }
        assertEquals(0, LensFlareVisibility.ghostPositions(lightX, lightY, centerX, centerY, 0).length);
        assertThrows(IllegalArgumentException.class,
                () -> LensFlareVisibility.ghostPositions(lightX, lightY, centerX, centerY, -1));
    }
}
