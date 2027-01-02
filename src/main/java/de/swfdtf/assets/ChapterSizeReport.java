package de.swfdtf.assets;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Erstellt einen Größenbericht von Artefakten aufgeschlüsselt nach Kapitel, Asset-Typ und Sprache sowie das
 * Delta gegenüber einem früheren Build ({@code #5707}).
 */
public final class ChapterSizeReport {

    /**
     * Einzelner Artefakt-Größeneintrag.
     *
     * @param path relativer Pfad
     * @param chapter Kapitelkennung (z. B. {@code ch01})
     * @param assetType Asset-Typ (z. B. {@code texture}, {@code audio}, {@code video})
     * @param language Sprachcode (z. B. {@code de}, {@code ja}, {@code common})
     * @param sizeBytes Artefaktgröße in Bytes (&ge; 0)
     */
    public record AssetSizeEntry(String path, String chapter, String assetType, String language, long sizeBytes) {

        /**
         * Prüft Pflichtfelder und nicht negative Größe.
         *
         * @param path Pfad
         * @param chapter Kapitel
         * @param assetType Typ
         * @param language Sprache
         * @param sizeBytes Größe in Bytes
         */
        public AssetSizeEntry {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(chapter, "chapter");
            Objects.requireNonNull(assetType, "assetType");
            Objects.requireNonNull(language, "language");
            if (sizeBytes < 0) {
                throw new IllegalArgumentException("sizeBytes darf nicht negativ sein: " + sizeBytes);
            }
        }
    }

    /**
     * Aggregierter Größenbericht inklusive optionalem Vergleich zum vorherigen Build.
     *
     * @param totalBytes Gesamtgröße in Bytes
     * @param bytesByChapter Summe je Kapitel
     * @param bytesByType Summe je Asset-Typ
     * @param bytesByLanguage Summe je Sprache
     * @param deltaByChapter Differenz je Kapitel gegenüber dem Basis-Build
     */
    public record Report(
            long totalBytes,
            SortedMap<String, Long> bytesByChapter,
            SortedMap<String, Long> bytesByType,
            SortedMap<String, Long> bytesByLanguage,
            SortedMap<String, Long> deltaByChapter
    ) {

        /**
         * Kopiert alle Maps unveränderlich.
         *
         * @param totalBytes Gesamtgröße
         * @param bytesByChapter Summe je Kapitel
         * @param bytesByType Summe je Typ
         * @param bytesByLanguage Summe je Sprache
         * @param deltaByChapter Delta je Kapitel
         */
        public Report {
            bytesByChapter = Collections.unmodifiableSortedMap(
                    new TreeMap<>(Objects.requireNonNull(bytesByChapter, "bytesByChapter")));
            bytesByType = Collections.unmodifiableSortedMap(
                    new TreeMap<>(Objects.requireNonNull(bytesByType, "bytesByType")));
            bytesByLanguage = Collections.unmodifiableSortedMap(
                    new TreeMap<>(Objects.requireNonNull(bytesByLanguage, "bytesByLanguage")));
            deltaByChapter = Collections.unmodifiableSortedMap(
                    new TreeMap<>(Objects.requireNonNull(deltaByChapter, "deltaByChapter")));
        }

        /**
         * Formatiert den Bericht als lesbaren Text.
         *
         * @return Textbericht
         */
        public String toText() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, "Chapter Size Report (total: %d B)%n", totalBytes));
            for (Map.Entry<String, Long> entry : bytesByChapter.entrySet()) {
                long delta = deltaByChapter.getOrDefault(entry.getKey(), 0L);
                String sign = delta >= 0 ? "+" : "";
                sb.append(String.format(Locale.ROOT, "  %s: %d B (%s%d B)%n",
                        entry.getKey(), entry.getValue(), sign, delta));
            }
            return sb.toString();
        }
    }

    private ChapterSizeReport() {
    }

    /**
     * Erzeugt einen Bericht ohne Vergleich zum vorherigen Build.
     *
     * @param current aktuelle Artefakte
     * @return Bericht
     */
    public static Report generate(Collection<AssetSizeEntry> current) {
        return generate(current, Map.of());
    }

    /**
     * Erzeugt einen Bericht mit Vergleich der Kapitelgrößen gegen den vorherigen Build.
     *
     * @param current aktuelle Artefakte
     * @param previousBytesByChapter Kapitelgrößen des letzten Builds in Bytes
     * @return Bericht
     */
    public static Report generate(Collection<AssetSizeEntry> current,
            Map<String, Long> previousBytesByChapter) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(previousBytesByChapter, "previousBytesByChapter");

        long total = 0L;
        SortedMap<String, Long> byChapter = new TreeMap<>();
        SortedMap<String, Long> byType = new TreeMap<>();
        SortedMap<String, Long> byLanguage = new TreeMap<>();

        for (AssetSizeEntry entry : current) {
            total += entry.sizeBytes();
            byChapter.merge(entry.chapter(), entry.sizeBytes(), Long::sum);
            byType.merge(entry.assetType(), entry.sizeBytes(), Long::sum);
            byLanguage.merge(entry.language(), entry.sizeBytes(), Long::sum);
        }

        SortedMap<String, Long> deltas = new TreeMap<>();
        TreeMap<String, Long> allChapters = new TreeMap<>(byChapter);
        allChapters.putAll(previousBytesByChapter);
        for (String chapter : allChapters.keySet()) {
            long now = byChapter.getOrDefault(chapter, 0L);
            long before = previousBytesByChapter.getOrDefault(chapter, 0L);
            deltas.put(chapter, now - before);
        }
        return new Report(total, byChapter, byType, byLanguage, deltas);
    }
}
