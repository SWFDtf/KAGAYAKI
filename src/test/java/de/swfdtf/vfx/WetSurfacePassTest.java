package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1545}. */
class WetSurfacePassTest {

    private static final int W = 96;
    private static final int H = 96;

    @Test
    void coveredZonesStayCompletelyDry() {
        int n = W * H;
        float[] occlusion = new float[n];
        for (int y = 0; y < H / 2; y++) {
            for (int x = 0; x < W; x++) {
                occlusion[y * W + x] = 1f;
            }
        }
        float[] albedo = new float[n * 3];
        float[] rough = new float[n];
        for (int i = 0; i < n; i++) {
            albedo[3 * i] = 0.2f + 0.5f * (i % 5) / 5f;
            albedo[3 * i + 1] = 0.3f;
            albedo[3 * i + 2] = 0.4f;
            rough[i] = 0.7f;
        }
        WetSurfacePass pass = new WetSurfacePass(W, H, occlusion);
        pass.addDrop(48f, 80f, 0f);
        float[] outAlbedo = new float[n * 3];
        float[] outRough = new float[n];
        pass.apply(albedo, rough, 1f, 0.3f, outAlbedo, outRough);
        int covered = (H / 2 - 1) * W + 10;
        assertArrayEquals(java.util.Arrays.copyOfRange(albedo, 3 * covered, 3 * covered + 3),
                java.util.Arrays.copyOfRange(outAlbedo, 3 * covered, 3 * covered + 3), 0f,
                "überdachter Pixel: keine Pfützenfarbe");
        assertTrue(outRough[covered] == rough[covered], "überdachter Pixel: keine Pfützenglanz-Roughness");
    }

    @Test
    void openGroundBecomesGlossyAndRippleRingTravelsOutward() {
        int n = W * H;
        WetSurfacePass pass = new WetSurfacePass(W, H, new float[n]);
        pass.addDrop(48f, 48f, 0f);
        float[] albedo = new float[n * 3];
        float[] rough = new float[n];
        java.util.Arrays.fill(albedo, 0.5f);
        java.util.Arrays.fill(rough, 0.8f);
        float[] outAlbedo = new float[n * 3];
        float[] outRough = new float[n];
        pass.apply(albedo, rough, 1f, 0.2f, outAlbedo, outRough);
        assertTrue(outRough[48 * W + 48] < 0.1f, "nasse Oberfläche ist glatt: " + outRough[48 * W + 48]);

        double r1 = peakRadius(pass, 0.2f);
        double r2 = peakRadius(pass, 0.5f);
        assertTrue(r2 > r1 + 5, "Kreiswelle wandert nach außen: " + r1 + " -> " + r2);
    }

    /** Radius des stärksten positiven Wellenkamms auf der horizontalen Achse. */
    private static double peakRadius(WetSurfacePass pass, float time) {
        double best = -2;
        int bestR = 0;
        for (int r = 1; r < 40; r++) {
            double v = pass.ripple(48f + r, 48f, time);
            if (v > best) {
                best = v;
                bestR = r;
            }
        }
        return bestR;
    }
}
