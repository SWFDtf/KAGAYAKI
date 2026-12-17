package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Speicherindex über den persistenten {@link AssetCatalogIndex}: hierarchische Tag-Facetten, Medientyp-,
 * Auflösungs- und Dauerfilter sowie fehlertolerante Pfadsuche ({@code #1243}). Nach dem Aufbau unveränderlich.
 */
public final class AssetSearchIndex {

    /**
     * Kombinierte Abfrage. {@code null} bzw. leere Mengen und Texte bedeuten „keine Einschränkung“.
     *
     * @param text               Suchwörter; jedes muss (mit Tippfehlertoleranz) im Pfad vorkommen
     * @param tagFacets          Tag-Facetten, alle müssen zutreffen; {@code char} trifft auch {@code char/lena}
     * @param mediaTypes         zulässige Medientypen
     * @param minWidth           Mindestbreite oder {@code null}
     * @param maxWidth           Höchstbreite oder {@code null}
     * @param minHeight          Mindesthöhe oder {@code null}
     * @param maxHeight          Höchsthöhe oder {@code null}
     * @param minDurationSeconds Mindestdauer oder {@code null}
     * @param maxDurationSeconds Höchstdauer oder {@code null}
     */
    public record Query(String text, Set<String> tagFacets, Set<AssetMetadataInspector.MediaType> mediaTypes,
                        Integer minWidth, Integer maxWidth, Integer minHeight, Integer maxHeight,
                        Double minDurationSeconds, Double maxDurationSeconds) {
    }

    /**
     * Treffer mit Facetten-Zählern.
     *
     * @param hits        Treffer, beste zuerst
     * @param facetCounts Trefferzahl je Facette
     */
    public record Result(List<AssetCatalogIndex.AssetRecord> hits, Map<String, Integer> facetCounts) {
    }

    private record Hit(int id, int score) {
    }

    private final List<AssetCatalogIndex.AssetRecord> assets;
    private final char[][] paths;
    private final String[][] facets;
    private final Map<String, BitSet> byFacet = new HashMap<>();
    private final Map<AssetMetadataInspector.MediaType, BitSet> byType = new HashMap<>();

    /**
     * Baut den Index auf.
     *
     * @param records Katalogeinträge, z. B. {@link AssetCatalogIndex#all()}
     */
    public AssetSearchIndex(Collection<AssetCatalogIndex.AssetRecord> records) {
        assets = records.stream().sorted(Comparator.comparing(AssetCatalogIndex.AssetRecord::path)).toList();
        paths = new char[assets.size()][];
        facets = new String[assets.size()][];
        for (int i = 0; i < assets.size(); i++) {
            AssetCatalogIndex.AssetRecord a = assets.get(i);
            paths[i] = a.path().toLowerCase(Locale.ROOT).toCharArray();
            List<String> own = new ArrayList<>();
            for (String tag : a.tags()) {
                for (int slash = tag.indexOf('/'); slash > 0; slash = tag.indexOf('/', slash + 1)) {
                    own.add(tag.substring(0, slash));
                }
                own.add(tag);
            }
            facets[i] = own.stream().distinct().toArray(String[]::new);
            for (String facet : facets[i]) {
                byFacet.computeIfAbsent(facet, k -> new BitSet()).set(i);
            }
            byType.computeIfAbsent(a.mediaType(), k -> new BitSet()).set(i);
        }
    }

    /**
     * Führt eine Abfrage aus.
     *
     * @param query Abfrage
     * @return Treffer und Facetten
     */
    public Result search(Query query) {
        BitSet candidates = new BitSet(assets.size());
        candidates.set(0, assets.size());
        if (query.mediaTypes() != null && !query.mediaTypes().isEmpty()) {
            BitSet types = new BitSet();
            query.mediaTypes().forEach(t -> types.or(byType.getOrDefault(t, new BitSet())));
            candidates.and(types);
        }
        if (query.tagFacets() != null) {
            query.tagFacets().forEach(f -> candidates.and(byFacet.getOrDefault(f, new BitSet())));
        }
        List<Pattern> patterns = new ArrayList<>();
        if (query.text() != null) {
            for (String word : query.text().toLowerCase(Locale.ROOT).trim().split("\\s+")) {
                if (!word.isEmpty()) {
                    patterns.add(new Pattern(word));
                }
            }
        }
        List<Hit> hits = new ArrayList<>();
        for (int i = candidates.nextSetBit(0); i >= 0; i = candidates.nextSetBit(i + 1)) {
            AssetCatalogIndex.AssetRecord a = assets.get(i);
            if (!inRange(a.width(), query.minWidth(), query.maxWidth())
                    || !inRange(a.height(), query.minHeight(), query.maxHeight())
                    || !inRange(a.durationSeconds(), query.minDurationSeconds(), query.maxDurationSeconds())) {
                continue;
            }
            int score = 0;
            for (Pattern pattern : patterns) {
                int distance = pattern.distance(paths[i]);
                if (distance > pattern.tolerance) {
                    score = -1;
                    break;
                }
                score += distance;
            }
            if (score >= 0) {
                hits.add(new Hit(i, score));
            }
        }
        hits.sort(Comparator.comparingInt(Hit::score).thenComparingInt(Hit::id));
        List<AssetCatalogIndex.AssetRecord> out = new ArrayList<>(hits.size());
        Map<String, Integer> counts = new HashMap<>();
        for (Hit hit : hits) {
            out.add(assets.get(hit.id()));
            for (String facet : facets[hit.id()]) {
                counts.merge(facet, 1, Integer::sum);
            }
        }
        return new Result(out, new LinkedHashMap<>(new TreeMap<>(counts)));
    }

    /** Unbekannte Werte ({@code -1}) erfüllen keinen gesetzten Bereich. */
    private static boolean inRange(double value, Number min, Number max) {
        if (min == null && max == null) {
            return true;
        }
        return value >= 0 && (min == null || value >= min.doubleValue())
                && (max == null || value <= max.doubleValue());
    }

    /** Bitparallele Teilstring-Suche mit Editierdistanz inkl. Buchstabendreher (Myers/Hyyrö). */
    private static final class Pattern {
        private final long[] ascii = new long[128];
        private final Map<Character, Long> other = new HashMap<>();
        private final int length;
        private final int tolerance;

        private Pattern(String word) {
            length = Math.min(word.length(), 63);
            tolerance = length < 4 ? 0 : length < 9 ? 1 : 2;
            for (int i = 0; i < length; i++) {
                char c = word.charAt(i);
                if (c < 128) {
                    ascii[c] |= 1L << i;
                } else {
                    other.merge(c, 1L << i, (a, b) -> a | b);
                }
            }
        }

        private int distance(char[] text) {
            long vp = -1L;
            long vn = 0;
            long d0 = 0;
            long previous = 0;
            long last = 1L << (length - 1);
            int score = length;
            int best = length;
            for (char c : text) {
                long pm = c < 128 ? ascii[c] : other.getOrDefault(c, 0L);
                long transposed = (((~d0) & pm) << 1) & previous;
                d0 = (((pm & vp) + vp) ^ vp) | pm | vn | transposed;
                long hp = vn | ~(d0 | vp);
                long hn = d0 & vp;
                if ((hp & last) != 0) {
                    score++;
                } else if ((hn & last) != 0) {
                    score--;
                }
                hp <<= 1;
                hn <<= 1;
                vp = hn | ~(d0 | hp);
                vn = hp & d0;
                previous = pm;
                best = Math.min(best, score);
            }
            return best;
        }
    }
}
