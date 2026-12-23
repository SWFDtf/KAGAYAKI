package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RetroLcdPassTest {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private static int[] frame(int size, int color) {
        int[] out = new int[size];
        java.util.Arrays.fill(out, color);
        return out;
    }

    @Test
    void stillImageIsQuantizedToFourHandheldShades() {
        RetroLcdPass pass = new RetroLcdPass(4, 4, 1.0f);
        int[] lightOut = pass.process(frame(16, WHITE));
        assertEquals(RetroLcdPass.PALETTE[3], lightOut[0]);
        RetroLcdPass dark = new RetroLcdPass(4, 4, 1.0f);
        int[] darkOut = dark.process(frame(16, BLACK));
        assertEquals(RetroLcdPass.PALETTE[0], darkOut[0]);
    }

    @Test
    void subpixelGridDarkensEveryThirdColumnAndRow() {
        RetroLcdPass pass = new RetroLcdPass(4, 4, 1.0f);
        int[] out = pass.process(frame(16, BLACK));
        int base = RetroLcdPass.PALETTE[0];
        assertEquals(base, out[0]);
        assertEquals(0xFF0C2F0C, out[2], "Spalte 2 ist abgedunkelt");
        assertNotEquals(base, out[2]);
        assertNotEquals(base, out[2 * 4], "Zeile 2 ist abgedunkelt");
    }

    @Test
    void ghostingDecaysOverFramesAndResponseSetsTheDelay() {
        RetroLcdPass slow = new RetroLcdPass(4, 4, 0.1f);
        RetroLcdPass fast = new RetroLcdPass(4, 4, 0.9f);
        slow.process(frame(16, WHITE));
        fast.process(frame(16, WHITE));
        int[] slowAfterBlack = slow.process(frame(16, BLACK));
        int[] fastAfterBlack = fast.process(frame(16, BLACK));
        assertEquals(RetroLcdPass.PALETTE[3], slowAfterBlack[0], "langsame Reaktion leuchtet noch nach");
        assertEquals(RetroLcdPass.PALETTE[0], fastAfterBlack[0], "schnelle Reaktion ist sofort dunkel");

        int[] last = null;
        for (int i = 0; i < 60; i++) {
            last = slow.process(frame(16, BLACK));
        }
        assertEquals(RetroLcdPass.PALETTE[0], last[0], "Nachleuchten klingt ab");
    }

    @Test
    void invalidResponseAndSizeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RetroLcdPass(4, 4, 0f));
        assertThrows(IllegalArgumentException.class, () -> new RetroLcdPass(4, 4, 0.5f).process(new int[3]));
    }
}
