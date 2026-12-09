package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1632} (CPU-Referenz): Sprite-Füße unterhalb der 3D-Wasseroberfläche werden durch die 3D-Depth-Maske
 * abgeschnitten. Der pixelgenaue Beleg auf echter GPU steht in {@code SpritePixelDepthOffsetGpuTest}.
 */
class SpritePixelDepthOffsetTest {

    private static final double NEAR = 0.1;
    private static final double FAR = 100.0;

    @Test
    void windowDepthIsMonotonicAndInvertible() {
        double previous = -1.0;
        for (double z = NEAR; z <= FAR; z *= 1.07) {
            double d = SpritePixelDepthOffset.windowDepth(z, NEAR, FAR);
            assertTrue(d > previous && d >= 0.0 && d <= 1.0 + 1e-12);
            assertEquals(z, SpritePixelDepthOffset.viewZ(d, NEAR, FAR), z * 1e-9);
            previous = d;
        }
        assertEquals(0.0, SpritePixelDepthOffset.windowDepth(NEAR, NEAR, FAR), 1e-12);
        assertEquals(1.0, SpritePixelDepthOffset.windowDepth(FAR, NEAR, FAR), 1e-12);
    }

    @Test
    void offsetPushesFragmentsBehindTheMaskAndFeetBelowTheWaterAreCut() {
        double z0 = 3.0;
        double maxOffset = 2.0;
        int rows = 64;
        int visibleRows = 0;
        int firstCut = -1;
        for (int row = 0; row < rows; row++) {
            double offset = (row + 0.5) / rows;
            double water = SpritePixelDepthOffset.windowDepth(7.0 - 4.0 * (row + 0.5) / rows, NEAR, FAR);
            double depth = SpritePixelDepthOffset.fragmentDepth(z0, offset, maxOffset, NEAR, FAR);
            boolean visible = SpritePixelDepthOffset.visible(depth, water);
            if (visible) {
                visibleRows++;
                assertFalse(firstCut >= 0, "unterhalb der Schnittzeile bleibt alles abgeschnitten");
            } else if (firstCut < 0) {
                firstCut = row;
            }
        }
        // Schnitt dort, wo z0 + o*2 = 7 - 4o  =>  o = 2/3
        assertEquals((int) Math.ceil(2.0 / 3.0 * rows - 0.5), firstCut, 1);
        assertEquals(firstCut, visibleRows);
        double flat = SpritePixelDepthOffset.fragmentDepth(z0, 0.0, maxOffset, NEAR, FAR);
        assertTrue(SpritePixelDepthOffset.visible(flat, SpritePixelDepthOffset.windowDepth(3.5, NEAR, FAR)),
                "ohne Offset würde derselbe Fuß noch sichtbar sein");
    }
}
