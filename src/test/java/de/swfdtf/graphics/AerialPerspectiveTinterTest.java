package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AerialPerspectiveTinterTest {

    private static final int HORIZON = 0xFF9CB8D4;

    @Test
    void silhouetteAtFarDepthMatchesTheHorizonColorExactly() {
        int[] samples = {0xFF000000, 0xFFFFFFFF, 0xFF3A7F21, 0xFFC02040, 0x80102030};
        for (int argb : samples) {
            int result = AerialPerspectiveTinter.tint(argb, 500.0, 500.0, HORIZON, 0.5);
            assertEquals(HORIZON & 0x00FFFFFF, result & 0x00FFFFFF, "Farbe " + Integer.toHexString(argb));
        }
        assertEquals(HORIZON & 0x00FFFFFF,
                AerialPerspectiveTinter.tint(0xFF000000, 900.0, 500.0, HORIZON, 1.0) & 0x00FFFFFF,
                "auch jenseits der Fern-Tiefe geklemmt");
    }

    @Test
    void nearPixelsKeepTheirColorWithoutCompression() {
        assertEquals(0xFF3A7F21, AerialPerspectiveTinter.tint(0xFF3A7F21, 0.0, 100.0, HORIZON, 0.0));
    }

    @Test
    void alphaIsPreservedAndChannelsMoveMonotonicallyTowardTheHorizon() {
        int source = 0x80E04020;
        int previousRed = 256;
        for (int depth = 0; depth <= 100; depth += 25) {
            int tinted = AerialPerspectiveTinter.tint(source, depth, 100.0, HORIZON, 0.0);
            assertEquals(0x80, (tinted >>> 24) & 0xFF, "Alpha bleibt erhalten");
            int red = (tinted >>> 16) & 0xFF;
            assertTrue(red <= previousRed, "Rot wandert zur Horizontfarbe (0x9C) hin: " + red);
            previousRed = red;
        }
    }

    @Test
    void invalidDepthsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> AerialPerspectiveTinter.tint(0, -1, 10, HORIZON, 0));
        assertThrows(IllegalArgumentException.class, () -> AerialPerspectiveTinter.tint(0, 1, 0, HORIZON, 0));
    }
}
