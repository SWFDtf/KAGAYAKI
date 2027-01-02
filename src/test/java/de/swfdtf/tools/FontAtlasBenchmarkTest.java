package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3255}: {@link FontAtlasBenchmark} erreicht unter gemischter Multi-Script-Last
 * (Latein, Japanisch, Kyrillisch, Emoji) nach dem Warmup über 98 % Cache-Trefferrate ohne Atlas-Thrashing.
 */
class FontAtlasBenchmarkTest {

    @Test
    void multiScriptWorkloadExceedsNinetyEightPercentHitRateWithoutThrashing() {
        FontAtlasBenchmark.Report report = FontAtlasBenchmark.runDefault();
        assertTrue(report.warmupMisses() > 0L, report.formatSummary());
        assertTrue(report.steadyHits() > 0L, report.formatSummary());
        assertTrue(report.hitRatePercent() > 98.0, report.formatSummary());
        assertEquals(0, report.steadyGrows(), "Kein Atlas-Thrashing nach Warmup erlaubt: " + report.formatSummary());
        assertTrue(report.passed(), report.formatSummary());
    }

    @Test
    void fontAtlasTracksHitsMissesAndReset() {
        try (FontAtlas atlas = FontAtlas.createBuiltinFallback(24.0f, false)) {
            atlas.resetCacheStats();
            assertEquals(0L, atlas.getCacheHits());
            assertEquals(0L, atlas.getCacheMisses());
            assertEquals(1.0, atlas.getCacheHitRate(), 0.0001);

            atlas.getGlyph('あ');
            assertEquals(1L, atlas.getCacheMisses());
            assertEquals(0L, atlas.getCacheHits());

            atlas.getGlyph('あ');
            assertEquals(1L, atlas.getCacheMisses());
            assertEquals(1L, atlas.getCacheHits());
            assertEquals(0.5, atlas.getCacheHitRate(), 0.0001);
        }
    }

    @Test
    void cliReturnsZeroOnPassAndTwoOnInvalidArgs() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        assertEquals(0, FontAtlasBenchmark.runCli(
                new String[]{"--min-hit-rate", "98.0", "--iterations", "100"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
        assertEquals(2, FontAtlasBenchmark.runCli(
                new String[]{"--invalid"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
    }
}
