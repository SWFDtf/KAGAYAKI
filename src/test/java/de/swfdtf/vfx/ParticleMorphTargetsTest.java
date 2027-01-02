package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4948}: Nach Morph-Dauer liegen mindestens 99 % der Partikel auf der Zieloberfläche.
 */
class ParticleMorphTargetsTest {

    @Test
    void particlesConvergeOntoTargetSurfaceAfterMorphDuration() {
        int count = 200;
        Random rng = new Random(7L);
        float[] start = new float[count * 3];
        float[] surface = new float[count * 3];
        for (int i = 0; i < count; i++) {
            int o = i * 3;
            start[o] = (rng.nextFloat() - 0.5f) * 10f;
            start[o + 1] = (rng.nextFloat() - 0.5f) * 10f;
            start[o + 2] = (rng.nextFloat() - 0.5f) * 10f;

            // Ziel: Einheitskugel-Oberfläche
            double theta = rng.nextDouble() * Math.PI * 2.0;
            double z = rng.nextDouble() * 2.0 - 1.0;
            double r = Math.sqrt(1.0 - z * z);
            surface[o] = (float) (r * Math.cos(theta));
            surface[o + 1] = (float) (r * Math.sin(theta));
            surface[o + 2] = (float) z;
        }

        ParticleMorphTargets morph = new ParticleMorphTargets(start, surface, 1.0f);
        assertTrue(morph.onSurfaceFraction(0.01f) < 0.05f);

        for (int i = 0; i < 60; i++) {
            morph.update(1f / 60f);
        }
        assertTrue(morph.isComplete());
        float onSurface = morph.onSurfaceFraction(1e-4f);
        assertTrue(onSurface >= 0.99f, "Nur " + (onSurface * 100f) + " % auf der Zieloberfläche");
        assertEquals(1.0f, onSurface, 1e-6f);
    }
}
