package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SdfUiCompiler} (#1590). */
class SdfUiCompilerTest {

    /** Innen liegt der Wert über der Kante 128, außen darunter. */
    @Test
    void signedDistanceIsAboveEdgeInsideAndBelowOutside() {
        int w = 128;
        int h = 128;
        int[] argb = square(w, h, 32, 96);
        SdfUiCompiler.Template template = SdfUiCompiler.compile(argb, w, h, 1, 16.0);
        byte[] d = template.distance();
        assertTrue((d[64 * w + 64] & 0xFF) > 128, "Mitte muss innen liegen");
        assertTrue((d[0] & 0xFF) < 128, "Ecke muss außen liegen");
        assertTrue((d[64 * w + 32] & 0xFF) >= 128, "Innenkante");
        assertTrue((d[64 * w + 31] & 0xFF) < 128, "Außenkante");
    }

    /** Das Template braucht im Vergleich zur Rohdaten-Kopie des Quellbildes unter 10 % Speicher. */
    @Test
    void templateUsesLessThanTenPercentOfRawSourceBytes() {
        int w = 256;
        int h = 256;
        int[] argb = square(w, h, 16, 240);
        SdfUiCompiler.Template template = SdfUiCompiler.compile(argb, w, h, 4, 8.0);
        long rawBytes = (long) w * h * 4;
        assertEquals(64 * 64, template.bytes());
        assertTrue(template.bytes() * 10 < rawBytes, "Template zu groß");
    }

    private static int[] square(int w, int h, int from, int to) {
        int[] argb = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean inside = x >= from && x < to && y >= from && y < to;
                argb[y * w + x] = inside ? 0xFFFFFFFF : 0x00000000;
            }
        }
        return argb;
    }
}
