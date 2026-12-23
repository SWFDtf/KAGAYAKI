package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link PaletteMatchTool} (#1598). */
class PaletteMatchToolTest {

    /** Akzeptanz #1598: Anwenden der LUT auf das Originalbild senkt den mittleren Delta-E unter 2,0. */
    @Test
    void fittedLutBringsOriginalImageBelowMeanDeltaEOfTwo() {
        int n = 64 * 64;
        int[] source = new int[n];
        int[] target = new int[n];
        Random rnd = new Random(11L);
        for (int i = 0; i < n; i++) {
            int r = rnd.nextInt(256);
            int g = rnd.nextInt(256);
            int b = rnd.nextInt(256);
            source[i] = argb(r, g, b);
            int gr = (int) Math.round(255.0 * Math.pow(r / 255.0, 0.8));
            int gg = clamp((int) Math.round(0.9 * g + 0.1 * r));
            int gb = clamp((int) Math.round(b * 1.05));
            target[i] = argb(gr, gg, gb);
        }
        PaletteMatchTool.CubeLut lut = PaletteMatchTool.fit(source, target, 17);
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            sum += PaletteMatchTool.deltaE(PaletteMatchTool.apply(lut, source[i]), target[i]);
        }
        double mean = sum / n;
        assertTrue(mean < 2.0, "Mittlerer Delta-E zu hoch: " + mean);
    }

    /** Identische Referenzbilder ergeben eine nahezu neutrale LUT. */
    @Test
    void identityPairGivesNearlyNeutralLut() {
        int n = 32 * 32;
        int[] pixels = new int[n];
        Random rnd = new Random(3L);
        for (int i = 0; i < n; i++) {
            pixels[i] = argb(rnd.nextInt(256), rnd.nextInt(256), rnd.nextInt(256));
        }
        PaletteMatchTool.CubeLut lut = PaletteMatchTool.fit(pixels, pixels, 9);
        for (int p : pixels) {
            assertTrue(PaletteMatchTool.deltaE(PaletteMatchTool.apply(lut, p), p) < 1.0);
        }
    }

    /** Die .cube-Ausgabe hat Kopfzeile und genau size^3 Datenzeilen. */
    @Test
    void cubeTextHasHeaderAndOneLinePerNode() {
        PaletteMatchTool.CubeLut lut = PaletteMatchTool.fit(new int[] {0xFF102030}, new int[] {0xFF102030}, 2);
        String text = PaletteMatchTool.toCube(lut);
        assertTrue(text.contains("LUT_3D_SIZE 2"));
        long dataLines = text.lines().filter(line -> line.matches("^[0-9.]+ [0-9.]+ [0-9.]+$")).count();
        assertEquals(8L, dataLines);
    }

    private static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
