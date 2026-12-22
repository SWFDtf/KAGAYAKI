package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den pure-Java-Anteil von {@code #5530}: Größenänderungen im Stage Manager ergeben eine unverzerrte,
 * zentrierte Darstellung. Das flüssige Rendern auf einem iPad ist nicht Teil dieses Tests.
 */
class WindowAspectFitTest {

    private static final int DW = WindowAspectFit.DESIGN_WIDTH;
    private static final int DH = WindowAspectFit.DESIGN_HEIGHT;

    @Test
    void freeWindowSizesKeepAspectRatioWithinRounding() {
        int[][] sizes = {{1024, 768}, {1366, 1024}, {600, 900}, {800, 400}, {1194, 834}};
        for (int[] size : sizes) {
            WindowAspectFit.Viewport viewport = WindowAspectFit.fit(size[0], size[1], DW, DH);

            assertTrue(WindowAspectFit.aspectDistortion(viewport, DW, DH) < 0.01,
                    "Verzerrung bei " + size[0] + "x" + size[1]);
            assertTrue(viewport.width() <= size[0] && viewport.height() <= size[1]);
        }
    }

    @Test
    void viewportIsCenteredInWindow() {
        // Skalierung 0,5 ist exakt darstellbar: 960x540 in einem 960x1000-Fenster, oben und unten je 230 Pixel.
        WindowAspectFit.Viewport viewport = WindowAspectFit.fit(960, 1000, DW, DH);

        assertEquals(new WindowAspectFit.Viewport(0, 230, 960, 540), viewport);
    }

    @Test
    void resizeRecomputesWithoutAnyRestartState() {
        WindowAspectFit.Viewport before = WindowAspectFit.fit(960, 1000, DW, DH);
        WindowAspectFit.Viewport after = WindowAspectFit.fit(1440, 1000, DW, DH);

        assertEquals(new WindowAspectFit.Viewport(0, 230, 960, 540), before);
        assertEquals(new WindowAspectFit.Viewport(0, 95, 1440, 810), after);
    }

    @Test
    void nonPositiveSizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> WindowAspectFit.fit(0, 100, DW, DH));
        assertThrows(IllegalArgumentException.class, () -> WindowAspectFit.fit(100, 100, DW, -1));
    }
}
