package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4890}: bei 1000 Lichtpartikeln werden exakt die 64 hellsten registriert.
 */
class ParticleLightModuleTest {

    @Test
    void keepsOnlySixtyFourBrightestOutOfOneThousandParticles() {
        ParticleLightModule module = new ParticleLightModule(64);
        module.beginFrame();
        SplittableRandom rng = new SplittableRandom(4890L);
        float[] allBrightness = new float[1000];

        for (int i = 0; i < 1000; i++) {
            float intensity = (float) (0.1 + rng.nextDouble() * 50.0);
            ParticleLightModule.ParticleLight light = new ParticleLightModule.ParticleLight(
                    i, 0f, 0f, 1f, 0.8f, 0.6f, intensity, 5f);
            allBrightness[i] = light.brightness();
            module.submit(light);
        }

        java.util.Arrays.sort(allBrightness);
        float minExpected = allBrightness[1000 - 64];

        assertEquals(1000, module.submittedCount());
        assertEquals(64, module.selectedCount());
        List<ParticleLightModule.ParticleLight> selected = module.selectedLights();
        assertEquals(64, selected.size());
        assertEquals(allBrightness[999], selected.get(0).brightness(), 1e-4f);
        assertEquals(minExpected, selected.get(63).brightness(), 1e-4f);
        for (int i = 1; i < selected.size(); i++) {
            assertTrue(selected.get(i - 1).brightness() >= selected.get(i).brightness());
        }
    }
}
