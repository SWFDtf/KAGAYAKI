package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1479}. */
class ShockwaveRingPassTest {

    @Test
    void intensityIsExactlyZeroAtEndAndRadiusReachesMax() {
        ShockwaveRingPass ring = new ShockwaveRingPass(0.5f, 120f, 6f, 1f);
        assertEquals(0.0f, ring.intensityAt(0.5f), 0f, "Intensität am Ende exakt 0.0");
        assertEquals(0.0f, ring.intensityAt(0.7f), 0f);
        assertEquals(120f, ring.radiusAt(0.5f), 1e-4f, "Radius am Ende erreicht das Maximum");
        assertEquals(1f, ring.intensityAt(0f), 0f);
    }

    @Test
    void ringRadiusGrowsMonotonically() {
        ShockwaveRingPass ring = new ShockwaveRingPass(1f, 100f, 4f, 0.5f);
        float previous = -1f;
        for (int i = 0; i <= 10; i++) {
            float r = ring.radiusAt(i / 10f);
            assertTrue(r >= previous, "Radius wächst nicht monoton");
            previous = r;
        }
    }

    @Test
    void finishedEffectLeavesImageUntouched() {
        int w = 20;
        int h = 20;
        float[] src = new float[w * h * 4];
        for (int i = 0; i < src.length; i++) {
            src[i] = (i % 7) / 7f;
        }
        float[] out = new float[src.length];
        new ShockwaveRingPass(0.4f, 30f, 3f, 1f).apply(src, w, h, 10f, 10f, 0.4f, out);
        assertArrayEquals(src, out);
    }

    @Test
    void activeRingDisplacesPixelsAtItsRadius() {
        int w = 64;
        int h = 64;
        float[] src = new float[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                src[(y * w + x) * 4] = x / (float) w;
                src[(y * w + x) * 4 + 1] = y / (float) h;
                src[(y * w + x) * 4 + 3] = 1f;
            }
        }
        float[] out = new float[src.length];
        ShockwaveRingPass ring = new ShockwaveRingPass(1f, 30f, 3f, 1f);
        ring.apply(src, w, h, 32f, 32f, 0.25f, out);
        assertTrue(!java.util.Arrays.equals(src, out), "Ring im Aktivzustand verändert das Bild");
    }
}
