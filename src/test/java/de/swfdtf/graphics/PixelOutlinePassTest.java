package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PixelOutlinePassTest {

    private static final int RED = 0xFFFF0000;
    private static final int GREEN = 0xFF00FF00;

    /** 9x9 Leinwand mit 5x5 deckendem Sprite ab (2,2); optional mit transparentem Loch in der Mitte. */
    private static int[] sprite(boolean hole) {
        int[] img = new int[81];
        for (int y = 2; y < 7; y++) {
            for (int x = 2; x < 7; x++) {
                img[y * 9 + x] = RED;
            }
        }
        if (hole) {
            img[4 * 9 + 4] = 0;
        }
        return img;
    }

    private static int countOutline(int[] img) {
        int n = 0;
        for (int p : img) {
            if (p == GREEN) {
                n++;
            }
        }
        return n;
    }

    @Test
    void fourNeighbourOutlineIsOneSpriteWideRingWithoutCorners() {
        int[] out = PixelOutlinePass.outline(sprite(false), 9, 9, GREEN, false);
        assertEquals(20, countOutline(out));
        assertEquals(GREEN, out[4 * 9 + 1], "direkt links vom Sprite");
        assertEquals(0, out[0], "ein Pixel weiter bleibt unberührt");
        assertEquals(0, out[9 + 1], "Eckpixel fehlt bei 4-Nachbarschaft");
        assertEquals(RED, out[2 * 9 + 2], "Sprite-Pixel werden nicht überschrieben");
    }

    @Test
    void eightNeighbourOutlineAddsCorners() {
        int[] out = PixelOutlinePass.outline(sprite(false), 9, 9, GREEN, true);
        assertEquals(24, countOutline(out));
        assertEquals(GREEN, out[9 + 1], "Eckpixel gehört bei 8-Nachbarschaft zum Umriss");
    }

    @Test
    void transparentHoleInsideSpriteGetsOutlineToo() {
        int[] out = PixelOutlinePass.outline(sprite(true), 9, 9, GREEN, false);
        assertEquals(21, countOutline(out));
        assertEquals(GREEN, out[4 * 9 + 4], "Loch in der Mitte ist umrandet");
    }
}
