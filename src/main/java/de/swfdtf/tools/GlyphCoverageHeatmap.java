package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontFile;

import java.util.Locale;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/** Codepoint-Bedarf je Sprache und geschätzte Ersparnis durch Subsetting als CSV ({@code #2694}). */
public final class GlyphCoverageHeatmap {

    private GlyphCoverageHeatmap() {
    }

    /**
     * Zählt die Abdeckung je Sprache als CSV.
     *
     * @param font Schrift
     * @param fontBytes Größe der Schriftdatei
     * @param required Codepoints je Sprache, z. B. aus {@link FontCoverage#requiredByLanguage}
     * @return CSV {@code language,codepoints,missing,used_glyphs,estimated_saving_bytes}, letzte Zeile über alle
     */
    public static String csv(OpenTypeFontFile font, long fontBytes, Map<String, SortedSet<Integer>> required) {
        StringBuilder out = new StringBuilder("language,codepoints,missing,used_glyphs,estimated_saving_bytes\n");
        SortedSet<Integer> all = new TreeSet<>();
        required.forEach((language, set) -> {
            all.addAll(set);
            row(out, language, font, fontBytes, set);
        });
        row(out, "*", font, fontBytes, all);
        return out.toString();
    }

    private static void row(StringBuilder out, String language, OpenTypeFontFile font, long fontBytes,
                            SortedSet<Integer> set) {
        int missing = FontCoverage.missing(font, set).size();
        long used = set.stream().mapToInt(font::glyphForCodepoint).filter(g -> g != 0).distinct().count();
        // Schätzung: Dateigröße anteilig zu den ungenutzten Glyphen.
        long saving = Math.round(fontBytes * (1.0 - (double) used / Math.max(1, font.numGlyphs())));
        out.append(String.format(Locale.ROOT, "%s,%d,%d,%d,%d%n", language, set.size(), missing, used, saving));
    }
}
