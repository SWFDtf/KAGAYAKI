package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1520}. */
class GrayScottFxPassTest {

    private static final int N = 64;

    private static GrayScottFxPass run(float feed, float kill, int steps) {
        GrayScottFxPass pass = new GrayScottFxPass(N, N, feed, kill);
        pass.seed(N / 2, N / 2, 6);
        for (int i = 0; i < steps; i++) {
            pass.step();
        }
        return pass;
    }

    @Test
    void stableBoundedPatternsForSpotsAndCoralParameters() {
        GrayScottFxPass spots = run(0.0367f, 0.0649f, 3000);
        GrayScottFxPass coral = run(0.0545f, 0.062f, 3000);
        for (GrayScottFxPass pass : new GrayScottFxPass[]{spots, coral}) {
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    float v = pass.v(x, y);
                    assertFalse(Float.isNaN(v), "keine NaN-Werte");
                    assertTrue(v >= 0f && v <= 1f, "v im Bereich [0, 1]: " + v);
                }
            }
            assertTrue(pass.varianceOfV() > 1e-3, "Muster ist strukturiert, nicht uniform");
        }
    }

    @Test
    void zeroFeedAndKillDecayToUniformState() {
        GrayScottFxPass pass = run(0f, 0.1f, 500);
        assertTrue(pass.varianceOfV() < 1e-3, "ohne Zufuhr verschwindet das Muster");
    }
}
