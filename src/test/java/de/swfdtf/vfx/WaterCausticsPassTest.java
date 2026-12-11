package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1443}. */
class WaterCausticsPassTest {

    private static final int N = 161;
    private static final int C = N / 2;
    private static final int RAYS = 16;

    /** Radius des hellsten Punkts je Strahl vom Tropfenzentrum aus; prüft zugleich die Helligkeit. */
    private static double[] brightRadii(WaterCausticsPass water) {
        float[] light = new float[N * N];
        water.caustics(light);
        double[] radii = new double[RAYS];
        for (int ray = 0; ray < RAYS; ray++) {
            double angle = 2 * Math.PI * ray / RAYS;
            float best = 0f;
            float darkest = Float.MAX_VALUE;
            for (int r = 4; r < C; r++) {
                int x = (int) Math.round(C + r * Math.cos(angle));
                int y = (int) Math.round(C + r * Math.sin(angle));
                darkest = Math.min(darkest, light[y * N + x]);
                if (light[y * N + x] > best) {
                    best = light[y * N + x];
                    radii[ray] = r;
                }
            }
            assertTrue(best > 1.15f && best > 1.3f * darkest,
                    "helle Linie auf Strahl " + ray + ": " + best + " gegen " + darkest);
        }
        return radii;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void dropCreatesCircularBrightCausticRingTravellingOutwards() {
        WaterCausticsPass water = new WaterCausticsPass(N, N, 0.5f, 0.998f, 20f);
        water.drop(C, C, 3f, 0.8f);
        double previousMean = 0;
        for (int stage = 0; stage < 3; stage++) {
            for (int s = 0; s < 36; s++) {
                water.step();
            }
            double[] radii = brightRadii(water);
            double mean = Arrays.stream(radii).average().orElseThrow();
            double spread = Arrays.stream(radii).map(r -> Math.abs(r - mean)).max().orElseThrow();
            System.out.println("#1443 Ringradius " + mean + " (max. Abweichung " + spread + ")");
            assertTrue(spread <= 2.0, "kreisförmig: " + Arrays.toString(radii));
            assertTrue(mean > previousMean + 10, "wandert nach außen: " + previousMean + " -> " + mean);
            previousMean = mean;
        }
    }

    @Test
    void flatWaterGivesUniformLight() {
        WaterCausticsPass water = new WaterCausticsPass(8, 8, 0.5f, 1f, 12f);
        water.step();
        float[] light = new float[64];
        water.caustics(light);
        for (float v : light) {
            assertEquals(1f, v, 0f);
        }
    }
}
