package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Trigramm-indizierter Levenshtein-Fuzzy-Matcher über bestehende Übersetzungen mit Match-Stufen und
 * Inline-Diff ({@code #2639}).
 *
 * <p>Stufen: {@code 101} (Quelltext und Kontext identisch), {@code 100} (Quelltext identisch),
 * {@code 75..99} (Fuzzy, {@code floor(100 * (L - d) / L)} mit Editierdistanz {@code d} und größerer Länge
 * {@code L}), darunter No-Match. Die Suche ist verlustfrei gegenüber einem Brute-Force-Vergleich: Der
 * Trigramm-Filter nutzt nur die untere Schranke „jeder Editierschritt zerstört höchstens drei Trigramme“;
 * Einträge und Anfragen, für die diese Schranke nichts aussagt (sehr kurz oder stark repetitiv), werden
 * direkt geprüft. Nicht thread-sicher.</p>
 */
public final class TranslationFuzzyIndex {

    /** Kleinste Prozentzahl, die noch als Fuzzy-Treffer gilt. */
    public static final int FUZZY_MINIMUM = 75;

    /** Match-Stufe eines Vorschlags. */
    public enum Tier {
        /** Quelltext und Kontext identisch (101 %). */
        IN_CONTEXT,
        /** Quelltext identisch (100 %). */
        EXACT,
        /** 75 bis 99 %. */
        FUZZY,
        /** Unter 75 %. */
        NO_MATCH;

        /**
         * Ordnet einen Score seiner Stufe zu.
         *
         * @param score Prozentwert
         * @return Stufe
         */
        public static Tier of(int score) {
            if (score >= 101) {
                return IN_CONTEXT;
            }
            if (score == 100) {
                return EXACT;
            }
            return score >= FUZZY_MINIMUM ? FUZZY : NO_MATCH;
        }
    }

    /**
     * Ein Vorschlag.
     *
     * @param source      gespeicherter Quelltext
     * @param translation gespeicherte Übersetzung
     * @param context     gespeicherter Kontext oder {@code null}
     * @param score       101, 100 oder 75..99
     * @param tier        Stufe
     * @param diff        Unterschied gespeicherter Quelltext → Anfrage: {@code [-weg-]{+neu+}}
     */
    public record Suggestion(String source, String translation, String context, int score, Tier tier, String diff) {
    }

    /** Zahl der Kandidaten je Parallel-Scheibe bzw. je Runde. */
    private static final int SLICE = 32;
    private static final int CHUNK = 64 * SLICE;

    private record Entry(String source, String translation, String context) {
    }

    /** Wachsende int-Liste für Postings. */
    private static final class IntList {
        private int[] data = new int[4];
        private int size;

        void add(int value) {
            if (size == data.length) {
                data = Arrays.copyOf(data, size * 2);
            }
            data[size++] = value;
        }
    }

    private record Scored(int id, int score) {
    }

    private static final Comparator<Scored> BEST_FIRST =
            Comparator.<Scored>comparingInt(s -> -s.score()).thenComparingInt(Scored::id);

    private final List<Entry> entries = new ArrayList<>();
    private final Map<Long, IntList> postings = new HashMap<>();
    private final Map<String, IntList> exact = new HashMap<>();
    /** Einträge, für die die Trigramm-Schranke wertlos ist. */
    private final IntList lowDiversity = new IntList();
    /** Kandidaten je Score-Schranke (Index 75..100). */
    private final IntList[] buckets = new IntList[101];
    private int[] shared = new int[0];
    /** Länge und Zahl verschiedener Trigramme je Eintrag (dicht für die Kandidatensuche). */
    private int[] lengths = new int[1024];
    private int[] distincts = new int[1024];

    /** Erzeugt einen leeren Index. */
    public TranslationFuzzyIndex() {
        Arrays.setAll(buckets, i -> new IntList());
    }

    /**
     * Nimmt eine Übersetzung auf.
     *
     * @param source      Quelltext
     * @param translation Übersetzung
     * @param context     Kontext (z. B. Label und Sprecher) oder {@code null}
     */
    public void add(String source, String translation, String context) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(translation, "translation");
        int id = entries.size();
        Set<Long> grams = trigrams(source);
        entries.add(new Entry(source, translation, context));
        if (id == lengths.length) {
            lengths = Arrays.copyOf(lengths, id * 2);
            distincts = Arrays.copyOf(distincts, id * 2);
        }
        lengths[id] = source.length();
        distincts[id] = grams.size();
        exact.computeIfAbsent(source, k -> new IntList()).add(id);
        for (Long gram : grams) {
            postings.computeIfAbsent(gram, k -> new IntList()).add(id);
        }
        if (isLowDiversity(grams.size(), source.length())) {
            lowDiversity.add(id);
        }
    }

    /**
     * Liefert die Zahl der Einträge.
     *
     * @return Größe
     */
    public int size() {
        return entries.size();
    }

    /**
     * Sucht die besten Vorschläge ab 75 %; eine leere Liste bedeutet No-Match.
     *
     * @param query   Quelltext der neuen Zeile
     * @param context Kontext der neuen Zeile oder {@code null}
     * @param limit   maximale Zahl der Vorschläge (z. B. 3)
     * @return Vorschläge, bester zuerst
     */
    public List<Suggestion> suggest(String query, String context, int limit) {
        Objects.requireNonNull(query, "query");
        if (limit <= 0) {
            throw new IllegalArgumentException("limit muss positiv sein");
        }
        List<Scored> best = new ArrayList<>();
        IntList identical = exact.get(query);
        if (identical != null) {
            for (int i = 0; i < identical.size; i++) {
                int id = identical.data[i];
                boolean inContext = context != null && context.equals(entries.get(id).context());
                offer(best, new Scored(id, inContext ? 101 : 100), limit);
            }
        }
        if (best.size() < limit) {
            fuzzy(query, best, limit);
        }
        List<Suggestion> out = new ArrayList<>(best.size());
        for (Scored s : best) {
            Entry e = entries.get(s.id());
            out.add(new Suggestion(e.source(), e.translation(), e.context(), s.score(), Tier.of(s.score()),
                    diff(e.source(), query)));
        }
        return out;
    }

    private void fuzzy(String query, List<Scored> best, int limit) {
        Set<Long> grams = trigrams(query);
        collectCandidates(query, grams);
        Pattern pattern = new Pattern(query);
        // Höchste Schranke zuerst: Sobald sie unter den schlechtesten Treffer fällt, ist die Suche beendet.
        for (int bound = 100; bound >= FUZZY_MINIMUM; bound--) {
            if (best.size() == limit && bound < best.get(limit - 1).score()) {
                break;
            }
            verify(pattern, query, bound, best, limit);
        }
    }

    /** Prüft einen Bucket; große Buckets werden mit fester Abbruchschwelle parallel berechnet. */
    private void verify(Pattern pattern, String query, int bound, List<Scored> best, int limit) {
        IntList bucket = buckets[bound];
        for (int from = 0; from < bucket.size; from += CHUNK) {
            int needed = best.size() == limit
                    ? Math.max(FUZZY_MINIMUM, best.get(limit - 1).score()) : FUZZY_MINIMUM;
            if (bound < needed) {
                return;
            }
            int start = from;
            int count = Math.min(CHUNK, bucket.size - from);
            int[] scores = new int[count];
            IntStream slices = IntStream.range(0, (count + SLICE - 1) / SLICE);
            (count > 2 * SLICE ? slices.parallel() : slices).forEach(slice -> {
                for (int i = slice * SLICE; i < Math.min(count, (slice + 1) * SLICE); i++) {
                    String source = entries.get(bucket.data[start + i]).source();
                    int max = Math.max(source.length(), query.length());
                    int cutoff = max * (100 - needed) / 100;
                    int distance = source.equals(query) ? cutoff + 1 : pattern.distance(source, cutoff);
                    scores[i] = distance <= cutoff ? (max - distance) * 100 / max : -1;
                }
            });
            for (int i = 0; i < count; i++) {
                if (scores[i] >= 0) {
                    offer(best, new Scored(bucket.data[start + i], scores[i]), limit);
                }
            }
        }
    }

    /** Verteilt alle Einträge, die nach Längen- und Trigramm-Schranke 75 % erreichen können, auf die Buckets. */
    private void collectCandidates(String query, Set<Long> grams) {
        for (int bound = FUZZY_MINIMUM; bound <= 100; bound++) {
            buckets[bound].size = 0;
        }
        if (isLowDiversity(grams.size(), query.length())) {
            for (int id = 0; id < entries.size(); id++) {
                addCandidate(query.length(), grams.size(), id, -1);
            }
            return;
        }
        if (shared.length < entries.size()) {
            shared = new int[entries.size()];
        }
        int count = entries.size();
        for (Long gram : grams) {
            IntList list = postings.get(gram);
            if (list == null) {
                continue;
            }
            int[] ids = list.data;
            for (int i = 0, n = list.size; i < n; i++) {
                shared[ids[i]]++;
            }
        }
        for (int id = 0; id < count; id++) {
            int common = shared[id];
            if (common != 0) {
                shared[id] = 0;
                if (!isLowDiversity(distincts[id], lengths[id])) {
                    addCandidate(query.length(), grams.size(), id, common);
                }
            }
        }
        for (int i = 0; i < lowDiversity.size; i++) {
            addCandidate(query.length(), grams.size(), lowDiversity.data[i], -1);
        }
    }

    private void addCandidate(int queryLength, int queryDistinct, int id, int common) {
        int length = lengths[id];
        int max = Math.max(queryLength, length);
        if (max == 0) {
            return;
        }
        int minimum = Math.abs(queryLength - length);
        if (common >= 0) {
            minimum = Math.max(minimum, (Math.max(queryDistinct, distincts[id]) - common + 2) / 3);
        }
        int bound = (max - minimum) * 100 / max;
        if (bound >= FUZZY_MINIMUM) {
            buckets[Math.min(bound, 100)].add(id);
        }
    }

    /** Bitparallele Levenshtein-Distanz (Myers/Hyyrö, blockweise) zu einer festen Anfrage. */
    private static final class Pattern {
        private final int length;
        private final int blocks;
        private final long[][] ascii = new long[256][];
        private final Map<Character, long[]> other = new HashMap<>();

        Pattern(String query) {
            length = query.length();
            blocks = Math.max(1, (length + 63) / 64);
            for (int i = 0; i < length; i++) {
                char c = query.charAt(i);
                long[] mask;
                if (c < 256) {
                    if (ascii[c] == null) {
                        ascii[c] = new long[blocks];
                    }
                    mask = ascii[c];
                } else {
                    mask = other.computeIfAbsent(c, k -> new long[blocks]);
                }
                mask[i >>> 6] |= 1L << (i & 63);
            }
        }

        /** Liefert die Distanz oder {@code cutoff + 1}, sobald sie größer sein muss. Thread-sicher. */
        int distance(String text, int cutoff) {
            if (length == 0) {
                return Math.min(text.length(), cutoff + 1);
            }
            if (blocks == 1) {
                return single(text, cutoff);
            }
            return blocks == 2 ? pair(text, cutoff) : multi(text, cutoff);
        }

        private long[] masks(char c) {
            return c < 256 ? ascii[c] : other.get(c);
        }

        private int single(String text, int cutoff) {
            int n = text.length();
            long last = 1L << (length - 1);
            long pv = -1L;
            long mv = 0L;
            int score = length;
            for (int j = 0; j < n; j++) {
                long[] masks = masks(text.charAt(j));
                long equal = masks == null ? 0L : masks[0];
                long xh = (((equal & pv) + pv) ^ pv) | equal;
                long ph = mv | ~(xh | pv);
                long mh = pv & xh;
                if ((ph & last) != 0) {
                    score++;
                } else if ((mh & last) != 0) {
                    score--;
                }
                ph = (ph << 1) | 1L;
                long xv = equal | mv;
                pv = (mh << 1) | ~(xv | ph);
                mv = ph & xv;
                if (score - (n - 1 - j) > cutoff) {
                    return cutoff + 1;
                }
            }
            return Math.min(score, cutoff + 1);
        }

        private int pair(String text, int cutoff) {
            int n = text.length();
            long last = 1L << ((length - 1) & 63);
            long pv0 = -1L;
            long mv0 = 0L;
            long pv1 = -1L;
            long mv1 = 0L;
            int score = length;
            for (int j = 0; j < n; j++) {
                long[] masks = masks(text.charAt(j));
                long equal0 = masks == null ? 0L : masks[0];
                long equal1 = masks == null ? 0L : masks[1];
                long xh0 = (((equal0 & pv0) + pv0) ^ pv0) | equal0;
                long ph0 = mv0 | ~(xh0 | pv0);
                long mh0 = pv0 & xh0;
                long xv0 = equal0 | mv0;
                long up = ph0 >>> 63;
                long down = mh0 >>> 63;
                ph0 = (ph0 << 1) | 1L;
                pv0 = (mh0 << 1) | ~(xv0 | ph0);
                mv0 = ph0 & xv0;
                long xv1 = equal1 | mv1;
                equal1 |= down;
                long xh1 = (((equal1 & pv1) + pv1) ^ pv1) | equal1;
                long ph1 = mv1 | ~(xh1 | pv1);
                long mh1 = pv1 & xh1;
                if ((ph1 & last) != 0) {
                    score++;
                } else if ((mh1 & last) != 0) {
                    score--;
                }
                ph1 = (ph1 << 1) | up;
                pv1 = ((mh1 << 1) | down) | ~(xv1 | ph1);
                mv1 = ph1 & xv1;
                if (score - (n - 1 - j) > cutoff) {
                    return cutoff + 1;
                }
            }
            return Math.min(score, cutoff + 1);
        }

        private int multi(String text, int cutoff) {
            int n = text.length();
            long[] positive = new long[blocks];
            long[] negative = new long[blocks];
            Arrays.fill(positive, -1L);
            long last = 1L << ((length - 1) & 63);
            int score = length;
            for (int j = 0; j < n; j++) {
                long[] masks = masks(text.charAt(j));
                int carry = 1;
                for (int b = 0; b < blocks; b++) {
                    long equal = masks == null ? 0L : masks[b];
                    long pv = positive[b];
                    long mv = negative[b];
                    long xv = equal | mv;
                    if (carry < 0) {
                        equal |= 1L;
                    }
                    long xh = (((equal & pv) + pv) ^ pv) | equal;
                    long ph = mv | ~(xh | pv);
                    long mh = pv & xh;
                    long high = b == blocks - 1 ? last : Long.MIN_VALUE;
                    int out = (ph & high) != 0 ? 1 : (mh & high) != 0 ? -1 : 0;
                    ph <<= 1;
                    mh <<= 1;
                    if (carry < 0) {
                        mh |= 1L;
                    } else if (carry > 0) {
                        ph |= 1L;
                    }
                    positive[b] = mh | ~(xv | ph);
                    negative[b] = ph & xv;
                    carry = out;
                }
                score += carry;
                if (score - (n - 1 - j) > cutoff) {
                    return cutoff + 1;
                }
            }
            return Math.min(score, cutoff + 1);
        }
    }

    private static void offer(List<Scored> best, Scored candidate, int limit) {
        int at = 0;
        while (at < best.size() && BEST_FIRST.compare(best.get(at), candidate) < 0) {
            at++;
        }
        if (at < limit) {
            best.add(at, candidate);
            if (best.size() > limit) {
                best.remove(limit);
            }
        }
    }

    private static boolean isLowDiversity(int distinct, int length) {
        return distinct <= 3 * (length / 4);
    }

    private static Set<Long> trigrams(String s) {
        Set<Long> out = new HashSet<>();
        for (int i = 0; i + 3 <= s.length(); i++) {
            out.add(((long) s.charAt(i) << 32) | ((long) s.charAt(i + 1) << 16) | s.charAt(i + 2));
        }
        return out;
    }

    /** Zeichenweiser Unterschied {@code old → neu} mit zusammengefassten Markierungen. */
    private static String diff(String old, String neu) {
        int n = old.length();
        int m = neu.length();
        int[][] d = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= m; j++) {
            d[0][j] = j;
        }
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = old.charAt(i - 1) == neu.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(d[i - 1][j - 1] + cost, Math.min(d[i - 1][j], d[i][j - 1]) + 1);
            }
        }
        // Rückwärtspfad: je Schritt (altes Zeichen, neues Zeichen); -1 = keines
        List<int[]> steps = new ArrayList<>();
        int i = n;
        int j = m;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && d[i][j] == d[i - 1][j - 1] + (old.charAt(i - 1) == neu.charAt(j - 1) ? 0 : 1)) {
                steps.add(new int[] {--i, --j});
            } else if (i > 0 && d[i][j] == d[i - 1][j] + 1) {
                steps.add(new int[] {--i, -1});
            } else {
                steps.add(new int[] {-1, --j});
            }
        }
        StringBuilder out = new StringBuilder();
        StringBuilder removed = new StringBuilder();
        StringBuilder added = new StringBuilder();
        for (int k = steps.size() - 1; k >= 0; k--) {
            int oi = steps.get(k)[0];
            int ni = steps.get(k)[1];
            if (oi >= 0 && ni >= 0 && old.charAt(oi) == neu.charAt(ni)) {
                flush(out, removed, added);
                out.append(old.charAt(oi));
                continue;
            }
            if (oi >= 0) {
                removed.append(old.charAt(oi));
            }
            if (ni >= 0) {
                added.append(neu.charAt(ni));
            }
        }
        flush(out, removed, added);
        return out.toString();
    }

    private static void flush(StringBuilder out, StringBuilder removed, StringBuilder added) {
        if (removed.length() > 0) {
            out.append("[-").append(removed).append("-]");
            removed.setLength(0);
        }
        if (added.length() > 0) {
            out.append("{+").append(added).append("+}");
            added.setLength(0);
        }
    }
}
