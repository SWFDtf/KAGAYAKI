package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HologramDissolveTest {

    @Test
    void progressZeroShowsNothingAndProgressOneShowsEverything() {
        HologramDissolve holo = new HologramDissolve(0.0);
        for (double h = 0.0; h <= 1.0; h += 0.25) {
            assertFalse(holo.isVisible(h), "bei 0.0 unsichtbar: " + h);
        }
        holo.setProgress(1.0);
        for (double h = 0.0; h <= 1.0; h += 0.25) {
            assertTrue(holo.isVisible(h), "bei 1.0 sichtbar: " + h);
        }
    }

    @Test
    void buildsUpFromTheBaseToTheTopAsAPrefix() {
        HologramDissolve holo = new HologramDissolve(0.0);
        for (double p = 0.0; p <= 1.0; p += 0.1) {
            holo.setProgress(p);
            for (double h = 0.05; h < 1.0; h += 0.1) {
                assertEquals(h < p, holo.isVisible(h), "p=" + p + " h=" + h);
            }
        }
    }

    @Test
    void glowingCutEdgeSitsOnTheBuildFront() {
        HologramDissolve holo = new HologramDissolve(0.4);
        assertEquals(1.0, holo.edgeGlow(0.4), 1e-12);
        assertEquals(0.0, holo.edgeGlow(0.4 + 1.01 * HologramDissolve.EDGE_WIDTH), 0.0);
        assertTrue(holo.edgeGlow(0.41) > holo.edgeGlow(0.42), "Glut fällt zur Kante hin ab");
        assertEquals(0.0, new HologramDissolve(0.0).edgeGlow(0.0), 0.0);
    }

    @Test
    void progressIsClampedAndNonFiniteRejected() {
        HologramDissolve holo = new HologramDissolve(3.0);
        assertEquals(1.0, holo.progress(), 0.0);
        holo.setProgress(-2.0);
        assertEquals(0.0, holo.progress(), 0.0);
        assertThrows(IllegalArgumentException.class, () -> holo.setProgress(Double.NaN));
    }

    @Test
    void fresnelRimIsZeroFacingAndOneAtGrazingAngles() {
        assertEquals(0.0, HologramDissolve.fresnelRim(1.0, 3.0), 1e-12);
        assertEquals(1.0, HologramDissolve.fresnelRim(0.0, 3.0), 1e-12);
        assertEquals(0.5, HologramDissolve.fresnelRim(0.5, 1.0), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> HologramDissolve.fresnelRim(0.5, 0.0));
    }

    @Test
    void scanlineStaysWithinUnitRange() {
        for (double h = 0.0; h <= 1.0; h += 0.05) {
            double s = HologramDissolve.scanline(h, 0.37, 24.0);
            assertTrue(s >= 0.0 && s <= 1.0, "Scanline außerhalb [0,1]: " + s);
        }
    }
}
