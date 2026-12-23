package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vektor-Icons {@code #1357}. */
class VectorIconTest {

    @Test
    void everyIconIsRasterizedAtTargetResolutionWithSoftEdges() {
        for (VectorIcon icon : VectorIcon.values()) {
            for (float scale : new float[] {1.0f, 2.5f, 3.0f}) {
                int pixels = IconThemeManager.devicePixels(24.0f, scale);
                byte[] rgba = icon.rasterize(pixels, 0xFFFFFF);
                int opaque = 0;
                int soft = 0;
                for (int i = 3; i < rgba.length; i += 4) {
                    int alpha = rgba[i] & 255;
                    opaque += alpha == 255 ? 1 : 0;
                    soft += alpha > 0 && alpha < 255 ? 1 : 0;
                }
                assertTrue(opaque > 0, icon + " " + pixels);
                assertTrue(soft > 0 || icon == VectorIcon.NEW || icon == VectorIcon.PAUSE, icon + " " + pixels);
            }
        }
        assertEquals(60, IconThemeManager.devicePixels(24.0f, 2.5f));
    }
}
