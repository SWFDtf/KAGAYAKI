package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AutoPivotAnalyzer} (#1589). */
class AutoPivotAnalyzerTest {

    @TempDir
    Path dir;

    /** Akzeptanz #1589: Batch-Analyse eines 50-Charakter-Ordners setzt Fuß-Pivots mit 100 % Trefferquote. */
    @Test
    void batchOfFiftyCharactersPlacesFootPivotOnBaseRowInEveryCase() throws IOException {
        int w = 32;
        int h = 48;
        int[] expectedBase = new int[50];
        for (int k = 0; k < 50; k++) {
            int base = 30 + k % 15;
            expectedBase[k] = base;
            int[] argb = new int[w * h];
            int left = 8 + k % 4;
            int right = 24 - k % 4;
            for (int y = 5; y <= base; y++) {
                for (int x = left; x < right; x++) {
                    argb[y * w + x] = 0xFFFFFFFF;
                }
            }
            RasterImageFile.writePng(dir.resolve(String.format("char%02d.png", k)), w, h, argb);
        }
        List<AutoPivotAnalyzer.Result> results = AutoPivotAnalyzer.analyzeFolder(dir, 128);
        assertEquals(50, results.size());
        int hits = 0;
        for (int k = 0; k < 50; k++) {
            Optional<AutoPivotAnalyzer.Pivot> pivot = results.get(k).pivot();
            if (pivot.isPresent() && pivot.get().y() == expectedBase[k]) {
                hits++;
            }
        }
        assertEquals(50, hits, "Trefferquote auf Basiszeile");
    }

    /** Halbtransparente Pixel unter dem Schwellwert zählen nicht als Boden. */
    @Test
    void pixelsBelowAlphaThresholdAreIgnored() {
        int w = 4;
        int h = 4;
        int[] argb = new int[w * h];
        argb[1 * w + 2] = 0xFFFFFFFF;
        argb[3 * w + 0] = 0x40FFFFFF;
        Optional<AutoPivotAnalyzer.Pivot> pivot = AutoPivotAnalyzer.findPivot(argb, w, h, 128);
        assertTrue(pivot.isPresent());
        assertEquals(new AutoPivotAnalyzer.Pivot(2, 1), pivot.get());
        assertFalse(AutoPivotAnalyzer.findPivot(new int[w * h], w, h, 128).isPresent());
    }
}
