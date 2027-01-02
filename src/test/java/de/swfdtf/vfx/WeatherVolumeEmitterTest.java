package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4953}: Unter einem Dach fallen null Regenpartikel.
 */
class WeatherVolumeEmitterTest {

    @Test
    void zeroRainParticlesFallUnderRoof() {
        // Dach über dem Bereich x ∈ [-5, 5], z ∈ [-5, 5] auf Höhe y = 4.0 m
        WeatherVolumeEmitter.RoofHeightMap roofs = (x, z) ->
                (Math.abs(x) <= 5f && Math.abs(z) <= 5f) ? 4.0f : Float.NEGATIVE_INFINITY;

        WeatherVolumeEmitter emitter = new WeatherVolumeEmitter(400, 12f, 12f, 8f, 11L);
        for (int f = 0; f < 120; f++) {
            emitter.update(1f / 60f, 0f, 3f, 0f, roofs);
            assertEquals(0, emitter.countUnderRoof(roofs), "Regenpartikel unter dem Dach in Frame " + f);
        }
        assertTrue(emitter.activeCount() > 0);
    }
}
