package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1578}. */
class NightSkyShaderTest {

    private static final int W = 200;
    private static final int H = 160;

    @Test
    void endlessScrollIsShiftInvariantWithoutTileSeams() {
        NightSkyShader sky = new NightSkyShader(5);
        float[] origin = new float[3 * W * H];
        float[] shifted = new float[3 * W * H];
        sky.render(0, 0, 2.5f, W, H, origin);
        sky.render(NightSkyShader.NEBULA_SCALE, NightSkyShader.NEBULA_SCALE, 2.5f, W, H, shifted);
        for (int y = 0; y < H - NightSkyShader.NEBULA_SCALE; y++) {
            for (int x = 0; x < W - NightSkyShader.NEBULA_SCALE; x++) {
                int a = 3 * ((y + NightSkyShader.NEBULA_SCALE) * W + (x + NightSkyShader.NEBULA_SCALE));
                int b = 3 * (y * W + x);
                for (int c = 0; c < 3; c++) {
                    assertEquals(origin[a + c], shifted[b + c], 1e-6f, "Scroll muss exakt verschieben");
                }
            }
        }
    }

    @Test
    void starsAreVisibleAndValuesStayInRange() {
        NightSkyShader sky = new NightSkyShader(5);
        float[] rgb = new float[3 * W * H];
        sky.render(0, 0, 0.7f, W, H, rgb);
        float max = 0f;
        for (float v : rgb) {
            assertTrue(v >= 0f && v <= 1f, "Farbe außerhalb von [0, 1]");
            max = Math.max(max, v);
        }
        assertTrue(max > 0.5f, "Sterne müssen als helle Punkte sichtbar sein");
    }

    @Test
    void rejectsInvalidArguments() {
        NightSkyShader sky = new NightSkyShader(1);
        assertThrows(IllegalArgumentException.class, () -> sky.render(0, 0, -1f, 4, 4, new float[48]));
        assertThrows(IllegalArgumentException.class, () -> sky.render(0, 0, 0f, 4, 4, new float[10]));
    }
}
