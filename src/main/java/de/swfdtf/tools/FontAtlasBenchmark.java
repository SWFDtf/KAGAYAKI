package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Font-Atlas-Glyph-Cache-Benchmark unter Multi-Script-Last ({@code #3255}).
 *
 * <p>Misst Initial-Packzeit, Cache-Trefferrate und Atlas-Wachstum von {@link FontAtlas} mit
 * gemischten lateinischen, deutschen, japanischen, kyrillischen und Emoji-Dialogtexten und prüft,
 * dass die Trefferrate nach dem Warmup über {@value #DEFAULT_MIN_HIT_RATE_PERCENT} % ohne
 * Atlas-Thrashing liegt.</p>
 */
public final class FontAtlasBenchmark {

    /** Geforderte Mindest-Cache-Trefferrate nach Warmup in Prozent. */
    public static final double DEFAULT_MIN_HIT_RATE_PERCENT = 98.0;

    /** Standard-Durchläufe nach dem Warmup. */
    public static final int DEFAULT_STEADY_ITERATIONS = 200;

    /** Standard-Schriftgröße in Pixeln. */
    public static final float DEFAULT_FONT_SIZE = 24.0f;

    /** Repräsentativer Multi-Script-Dialogkorpus (Latein, Japanisch, Kyrillisch, Emoji). */
    public static final List<String> DEFAULT_CORPUS = List.of(
            "Schneewittchen: Spieglein, Spieglein an der Wand — äöüÄÖÜß! 1234567890",
            "白雪姫と七人の小人：「おはよう、世界！」アイウエオ カキクケコ 森の奥へ進もう。",
            "Белоснежка: Привет, мир! Сказка о семи гномах и волшебном зеркале.",
            "Status: 😀✨🌟⚔️❤️🎵🔥🛡️ — Quest abgeschlossen!"
    );

    /**
     * Ergebnisbericht des Font-Atlas-Benchmarks.
     *
     * @param baseSizePx        Schriftgröße des Atlas in px
     * @param warmupPackMs      Initial-Packzeit im Warmup in ms
     * @param warmupMisses      neu gebackene Glyphen im Warmup
     * @param warmupGrows       Atlas-Vergrößerungen während des Warmups
     * @param steadyIterations  Anzahl Wiederholungen über den Korpus nach Warmup
     * @param steadyHits        Cache-Treffer nach Warmup
     * @param steadyMisses      Cache-Fehltreffer nach Warmup
     * @param steadyGrows       Atlas-Vergrößerungen nach Warmup ({@code 0} = kein Thrashing)
     * @param hitRatePercent    Trefferrate nach Warmup in Prozent
     * @param minHitRatePercent geforderte Mindest-Trefferrate in Prozent
     * @param steadyElapsedMs   Laufzeit der Steady-State-Phase in ms
     * @param finalAtlasWidth   endgültige Atlasbreite in px
     * @param finalAtlasHeight  endgültige Atlashöhe in px
     */
    public record Report(
            float baseSizePx,
            double warmupPackMs,
            long warmupMisses,
            int warmupGrows,
            int steadyIterations,
            long steadyHits,
            long steadyMisses,
            int steadyGrows,
            double hitRatePercent,
            double minHitRatePercent,
            double steadyElapsedMs,
            int finalAtlasWidth,
            int finalAtlasHeight
    ) {
        /**
         * Prüft, ob die Trefferrate über der Schwelle liegt und kein Atlas-Thrashing auftrat.
         *
         * @return {@code true} bei bestandenem Benchmark
         */
        public boolean passed() {
            return hitRatePercent > minHitRatePercent && steadyGrows == 0;
        }

        /**
         * Formatiert eine kompakte Ergebniszeile.
         *
         * @return lesbare Kennzahlenzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "size=%.0fpx warmup=%.2fms (misses=%d grows=%d) steady=%dx "
                            + "hits=%d misses=%d hitRate=%.2f%% (>%.1f%%) steadyGrows=%d "
                            + "atlas=%dx%d elapsed=%.2fms passed=%s",
                    baseSizePx, warmupPackMs, warmupMisses, warmupGrows, steadyIterations,
                    steadyHits, steadyMisses, hitRatePercent, minHitRatePercent, steadyGrows,
                    finalAtlasWidth, finalAtlasHeight, steadyElapsedMs, passed());
        }
    }

    private FontAtlasBenchmark() {
    }

    /**
     * Führt den Multi-Script-Benchmark mit dem Standardkorpus aus.
     *
     * @return {@link Report}
     */
    public static Report runDefault() {
        return run(DEFAULT_CORPUS, DEFAULT_FONT_SIZE, DEFAULT_STEADY_ITERATIONS, DEFAULT_MIN_HIT_RATE_PERCENT);
    }

    /**
     * Führt den Multi-Script-Benchmark auf einem {@link FontAtlas} aus.
     *
     * @param corpus            Dialogzeilen (nicht leer)
     * @param fontSizePx        Schriftgröße ({@code > 0})
     * @param steadyIterations  Anzahl Steady-State-Durchläufe ({@code > 0})
     * @param minHitRatePercent geforderte Mindest-Trefferrate in Prozent ({@code [0, 100]})
     * @return {@link Report}
     */
    public static Report run(
            List<String> corpus,
            float fontSizePx,
            int steadyIterations,
            double minHitRatePercent
    ) {
        Objects.requireNonNull(corpus, "corpus must not be null");
        if (corpus.isEmpty() || !Float.isFinite(fontSizePx) || fontSizePx <= 0.0f
                || steadyIterations <= 0 || !Double.isFinite(minHitRatePercent)
                || minHitRatePercent < 0.0 || minHitRatePercent > 100.0) {
            throw new IllegalArgumentException("Ungültige Font-Atlas-Benchmark-Parameter");
        }

        try (FontAtlas atlas = FontAtlas.createBuiltinFallback(fontSizePx, false)) {
            long warmupStart = System.nanoTime();
            for (String line : corpus) {
                atlas.measureTextWidth(line, fontSizePx, 0.0f);
            }
            double warmupPackMs = (System.nanoTime() - warmupStart) / 1_000_000.0;
            long warmupMisses = atlas.getCacheMisses();
            int warmupGrows = atlas.getAtlasGrowCount();

            atlas.resetCacheStats();
            float sink = 0.0f;
            long steadyStart = System.nanoTime();
            for (int iter = 0; iter < steadyIterations; iter++) {
                for (String line : corpus) {
                    sink += atlas.measureTextWidth(line, fontSizePx, 0.0f);
                }
            }
            double steadyElapsedMs = (System.nanoTime() - steadyStart) / 1_000_000.0;
            if (sink < 0.0f) {
                throw new IllegalStateException("Unmöglicher Messwert");
            }

            double hitRatePercent = atlas.getCacheHitRate() * 100.0;
            return new Report(
                    fontSizePx,
                    warmupPackMs,
                    warmupMisses,
                    warmupGrows,
                    steadyIterations,
                    atlas.getCacheHits(),
                    atlas.getCacheMisses(),
                    atlas.getAtlasGrowCount(),
                    hitRatePercent,
                    minHitRatePercent,
                    steadyElapsedMs,
                    atlas.getAtlasWidth(),
                    atlas.getAtlasHeight()
            );
        }
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--min-hit-rate P] [--iterations N]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bestanden, {@code 1} unter Schwelle oder Atlas-Thrashing, {@code 2} falscher Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        double minHitRate = DEFAULT_MIN_HIT_RATE_PERCENT;
        int iterations = DEFAULT_STEADY_ITERATIONS;
        try {
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    switch (args[i]) {
                        case "--min-hit-rate" -> minHitRate = Double.parseDouble(args[++i]);
                        case "--iterations" -> iterations = Integer.parseInt(args[++i]);
                        default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                    }
                }
            }
            Report report = run(DEFAULT_CORPUS, DEFAULT_FONT_SIZE, iterations, minHitRate);
            out.println("FontAtlasBenchmark: " + report.formatSummary());
            return report.passed() ? 0 : 1;
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            err.println("Aufruf: FontAtlasBenchmark [--min-hit-rate P] [--iterations N] (" + ex.getMessage() + ")");
            return 2;
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code fontAtlasBenchmark}.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }
}
