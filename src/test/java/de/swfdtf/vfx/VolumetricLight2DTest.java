package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests zu {@code #1448}. */
class VolumetricLight2DTest {

    private static final int W = 96;
    private static final int H = 64;
    private static final float[][] GLASS = {
        {1f, 0f, 0f, 0.5f}, {0.2f, 0.9f, 0.1f, 0.75f}, {0.1f, 0.3f, 1f, 0.4f}, {1f, 0.5f, 0f, 1f}};

    private static VolumetricLight2D light() {
        VolumetricLight2D pass = new VolumetricLight2D(W, H);
        pass.light(48f, 200f, 0.9f, 0.8f, 0.7f, 400f);
        return pass;
    }

    @Test
    void stainedGlassTintsShaftExactlyByAlphaRgb() {
        float[] open = new float[W * H * 3];
        light().render(open);
        for (float[] glass : GLASS) {
            for (int thickness : new int[] {1, 7}) {
                VolumetricLight2D pass = light();
                pass.fill(30, 40, 36, thickness, glass[0], glass[1], glass[2], glass[3]);
                float[] tinted = new float[W * H * 3];
                pass.render(tinted);
                int pixel = (10 * W + 48) * 3;
                for (int c = 0; c < 3; c++) {
                    float expected = 1f - glass[3] + glass[3] * glass[c];
                    assertEquals(expected, tinted[pixel + c] / open[pixel + c], 1e-6f, "Kanal " + c);
                }
                int beside = (10 * W + 2) * 3;
                assertEquals(open[beside], tinted[beside], 0f, "neben dem Lichtkegel unverändert");
            }
        }
    }

    @Test
    void stackedPanesMultiplyClearGlassPassesAndWallShadows() {
        float[] open = new float[W * H * 3];
        light().render(open);
        VolumetricLight2D pass = light();
        pass.fill(30, 40, 36, 3, 1f, 0f, 0f, 0.5f);
        pass.fill(30, 30, 36, 3, 0f, 0f, 1f, 0.5f);
        pass.fill(0, 50, 20, 2, 0.3f, 0.3f, 0.3f, 0f);
        pass.fill(76, 40, 20, 2, 0f, 0f, 0f, 1f);
        float[] out = new float[W * H * 3];
        pass.render(out);
        int stacked = (10 * W + 48) * 3;
        assertEquals(0.5f, out[stacked] / open[stacked], 1e-6f);
        assertEquals(0.25f, out[stacked + 1] / open[stacked + 1], 1e-6f);
        assertEquals(0.5f, out[stacked + 2] / open[stacked + 2], 1e-6f);
        int clear = (45 * W + 5) * 3;
        assertEquals(open[clear], out[clear], 0f);
        assertEquals(0f, out[(10 * W + 94) * 3], 0f, "Wandschatten");
    }
}
