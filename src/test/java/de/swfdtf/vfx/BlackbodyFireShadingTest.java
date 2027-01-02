package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4946}: Farbe bei 1500 K entspricht dem Planck-Referenzwert im sRGB-Raum.
 */
class BlackbodyFireShadingTest {

    @Test
    void fifteenHundredKelvinMatchesPlanckReferenceInSrgb() {
        // CIE-1931-2°-Referenzwert des Planck-Strahlers bei 1500 K: (x ≈ 0.5857, y ≈ 0.3931)
        float[] xyz = BlackbodyFireShading.temperatureToXyzChromaticity(1500.0);
        assertEquals(0.5857f, xyz[0], 0.015f);
        assertEquals(0.3931f, xyz[1], 0.015f);

        // Normierte sRGB-Farbe: tiefes Glut-Orange (R = 1.0, G ≈ 0.40, B ≈ 0.0)
        float[] srgb = BlackbodyFireShading.temperatureToSrgb(1500.0);
        assertEquals(1.0f, srgb[0], 1e-4f);
        assertEquals(0.40f, srgb[1], 0.06f);
        assertTrue(srgb[2] < 0.05f, "Blauanteil bei 1500 K zu hoch: " + srgb[2]);

        // Dichter Rauch dämpft die Emission nach Beer-Lambert
        float[] clear = BlackbodyFireShading.shadeFireAndSmoke(1500.0, 2.0f, 0.0f, 0.5f, 0.1f);
        float[] smoky = BlackbodyFireShading.shadeFireAndSmoke(1500.0, 2.0f, 2.0f, 0.5f, 0.1f);
        assertTrue(smoky[0] < clear[0]);
    }
}
