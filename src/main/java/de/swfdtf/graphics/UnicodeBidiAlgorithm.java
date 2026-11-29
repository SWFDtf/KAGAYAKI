package de.swfdtf.graphics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reine-Java-Implementierung des Unicode Bidirectional Algorithm (UAX #9, Unicode 15) für
 * {@code #2624}: Absatzebene (P2/P3), explizite Einbettungen/Overrides und Isolate (X1–X8 inklusive
 * {@code LRI}/{@code RLI}/{@code FSI}/{@code PDI} und Überlaufzählern, Tiefe 125), X9-Entfernung,
 * isolierende Laufsequenzen (X10), schwache Typen (W1–W7), Paired-Bracket-Auflösung (BD16/N0 inklusive
 * kanonischer Äquivalente U+2329/U+232A ↔ U+3008/U+3009), neutrale Typen (N1/N2), implizite Ebenen (I1/I2),
 * Zeilenende-Rücksetzung (L1) und visuelle Umordnung (L2).
 *
 * <p>Zusätzlich liest {@link #runBidiTestFile(Path)} bzw. {@link #runBidiCharacterTestFile(Path)} die offiziellen
 * Konformitätsdateien {@code BidiTest.txt}/{@code BidiCharacterTest.txt} im Originalformat ein.</p>
 */
public final class UnicodeBidiAlgorithm {

    /** Maximale explizite Einbettungstiefe ({@code max_depth}). */
    public static final int MAX_DEPTH = 125;
    /** Ebenenwert für durch X9 entfernte Zeichen. */
    public static final int REMOVED = -1;
    /** Automatische Absatzrichtung (P2/P3). */
    public static final int DIRECTION_AUTO = -1;
    /** Absatzrichtung links-nach-rechts. */
    public static final int DIRECTION_LTR = 0;
    /** Absatzrichtung rechts-nach-links. */
    public static final int DIRECTION_RTL = 1;

    /** Bidi-Klassen ({@code Bidi_Class}). */
    public enum BidiClass {
        /** Left-to-Right. */
        L,
        /** Right-to-Left. */
        R,
        /** Arabic Letter. */
        AL,
        /** European Number. */
        EN,
        /** European Separator. */
        ES,
        /** European Terminator. */
        ET,
        /** Arabic Number. */
        AN,
        /** Common Separator. */
        CS,
        /** Nonspacing Mark. */
        NSM,
        /** Boundary Neutral. */
        BN,
        /** Paragraph Separator. */
        B,
        /** Segment Separator. */
        S,
        /** Whitespace. */
        WS,
        /** Other Neutral. */
        ON,
        /** Left-to-Right Embedding. */
        LRE,
        /** Left-to-Right Override. */
        LRO,
        /** Right-to-Left Embedding. */
        RLE,
        /** Right-to-Left Override. */
        RLO,
        /** Pop Directional Format. */
        PDF,
        /** Left-to-Right Isolate. */
        LRI,
        /** Right-to-Left Isolate. */
        RLI,
        /** First Strong Isolate. */
        FSI,
        /** Pop Directional Isolate. */
        PDI;

        /**
         * Ermittelt die Bidi-Klasse eines Codepoints aus den JDK-Unicode-Daten.
         *
         * @param codepoint Codepoint
         * @return Bidi-Klasse (nicht zugeordnete Codepoints → {@link #L})
         */
        public static BidiClass of(int codepoint) {
            return switch (Character.getDirectionality(codepoint)) {
                case Character.DIRECTIONALITY_RIGHT_TO_LEFT -> R;
                case Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> AL;
                case Character.DIRECTIONALITY_EUROPEAN_NUMBER -> EN;
                case Character.DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR -> ES;
                case Character.DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR -> ET;
                case Character.DIRECTIONALITY_ARABIC_NUMBER -> AN;
                case Character.DIRECTIONALITY_COMMON_NUMBER_SEPARATOR -> CS;
                case Character.DIRECTIONALITY_NONSPACING_MARK -> NSM;
                case Character.DIRECTIONALITY_BOUNDARY_NEUTRAL -> BN;
                case Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR -> B;
                case Character.DIRECTIONALITY_SEGMENT_SEPARATOR -> S;
                case Character.DIRECTIONALITY_WHITESPACE -> WS;
                case Character.DIRECTIONALITY_OTHER_NEUTRALS -> ON;
                case Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING -> LRE;
                case Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> LRO;
                case Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING -> RLE;
                case Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE -> RLO;
                case Character.DIRECTIONALITY_POP_DIRECTIONAL_FORMAT -> PDF;
                case Character.DIRECTIONALITY_LEFT_TO_RIGHT_ISOLATE -> LRI;
                case Character.DIRECTIONALITY_RIGHT_TO_LEFT_ISOLATE -> RLI;
                case Character.DIRECTIONALITY_FIRST_STRONG_ISOLATE -> FSI;
                case Character.DIRECTIONALITY_POP_DIRECTIONAL_ISOLATE -> PDI;
                default -> L;
            };
        }

        boolean isIsolateInitiator() {
            return this == LRI || this == RLI || this == FSI;
        }

        boolean isRemovedByX9() {
            return this == LRE || this == RLE || this == LRO || this == RLO || this == PDF || this == BN;
        }

        boolean isNeutralOrIsolate() {
            return this == B || this == S || this == WS || this == ON || this == LRI || this == RLI || this == FSI
                    || this == PDI;
        }
    }

    /**
     * Ergebnis der Auflösung eines Absatzes.
     *
     * @param paragraphLevel aufgelöste Absatzebene
     * @param levels         Ebene je Eingabeelement ({@link #REMOVED} für X9-entfernte Zeichen)
     */
    public record Result(int paragraphLevel, int[] levels) {
        /**
         * Kopiert das Ebenenfeld.
         *
         * @param paragraphLevel Absatzebene
         * @param levels         Ebenen
         */
        public Result {
            levels = levels.clone();
        }

        /**
         * Liefert eine Kopie der Ebenen.
         *
         * @return Ebenen
         */
        @Override
        public int[] levels() {
            return levels.clone();
        }

        /**
         * Liefert die visuelle Reihenfolge (L2) der nicht entfernten Elemente als Indizes der Eingabe.
         *
         * @return Indizes in visueller Reihenfolge von links nach rechts
         */
        public int[] visualOrder() {
            return reorderLine(levels);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Result r && r.paragraphLevel == paragraphLevel && Arrays.equals(r.levels, levels);
        }

        @Override
        public int hashCode() {
            return 31 * paragraphLevel + Arrays.hashCode(levels);
        }

        @Override
        public String toString() {
            return "Result[paragraphLevel=" + paragraphLevel + ", levels=" + Arrays.toString(levels) + "]";
        }
    }

    /**
     * Ergebnis eines Konformitätslaufs.
     *
     * @param total    Anzahl geprüfter Testfälle
     * @param passed   Anzahl bestandener Testfälle
     * @param failures erste fehlgeschlagene Fälle (höchstens 20) zur Diagnose
     */
    public record ConformanceReport(int total, int passed, List<String> failures) {
        /**
         * Kopiert die Fehlerliste.
         *
         * @param total    Anzahl Fälle
         * @param passed   bestanden
         * @param failures Diagnosen
         */
        public ConformanceReport {
            failures = List.copyOf(failures);
        }

        /**
         * Liefert die Bestehensquote.
         *
         * @return Quote in {@code [0, 1]} (1 bei 0 Fällen)
         */
        public double passRate() {
            return total == 0 ? 1.0 : passed / (double) total;
        }
    }

    private static final Map<Integer, Integer> BRACKET_PAIRS = new HashMap<>();
    private static final Map<Integer, Boolean> BRACKET_OPEN = new HashMap<>();

    static {
        int[][] pairs = {
            {0x0028, 0x0029}, {0x005B, 0x005D}, {0x007B, 0x007D}, {0x0F3A, 0x0F3B}, {0x0F3C, 0x0F3D},
            {0x169B, 0x169C}, {0x2045, 0x2046}, {0x207D, 0x207E}, {0x208D, 0x208E}, {0x2308, 0x2309},
            {0x230A, 0x230B}, {0x2329, 0x232A}, {0x2768, 0x2769}, {0x276A, 0x276B}, {0x276C, 0x276D},
            {0x276E, 0x276F}, {0x2770, 0x2771}, {0x2772, 0x2773}, {0x2774, 0x2775}, {0x27C5, 0x27C6},
            {0x27E6, 0x27E7}, {0x27E8, 0x27E9}, {0x27EA, 0x27EB}, {0x27EC, 0x27ED}, {0x27EE, 0x27EF},
            {0x2983, 0x2984}, {0x2985, 0x2986}, {0x2987, 0x2988}, {0x2989, 0x298A}, {0x298B, 0x298C},
            {0x298D, 0x2990}, {0x298F, 0x298E}, {0x2991, 0x2992}, {0x2993, 0x2994}, {0x2995, 0x2996},
            {0x2997, 0x2998}, {0x29D8, 0x29D9}, {0x29DA, 0x29DB}, {0x29FC, 0x29FD}, {0x2E22, 0x2E23},
            {0x2E24, 0x2E25}, {0x2E26, 0x2E27}, {0x2E28, 0x2E29}, {0x2E55, 0x2E56}, {0x2E57, 0x2E58},
            {0x2E59, 0x2E5A}, {0x2E5B, 0x2E5C}, {0x3008, 0x3009}, {0x300A, 0x300B}, {0x300C, 0x300D},
            {0x300E, 0x300F}, {0x3010, 0x3011}, {0x3014, 0x3015}, {0x3016, 0x3017}, {0x3018, 0x3019},
            {0x301A, 0x301B}, {0xFE59, 0xFE5A}, {0xFE5B, 0xFE5C}, {0xFE5D, 0xFE5E}, {0xFF08, 0xFF09},
            {0xFF3B, 0xFF3D}, {0xFF5B, 0xFF5D}, {0xFF5F, 0xFF60}, {0xFF62, 0xFF63}
        };
        for (int[] p : pairs) {
            BRACKET_PAIRS.put(p[0], p[1]);
            BRACKET_PAIRS.put(p[1], p[0]);
            BRACKET_OPEN.put(p[0], true);
            BRACKET_OPEN.put(p[1], false);
        }
    }

    private UnicodeBidiAlgorithm() {
    }

    /**
     * Löst einen Absatz aus Text auf (Ebenen je UTF-16-Codeeinheit; Surrogatpaare erhalten dieselbe Ebene).
     *
     * @param text               Absatztext
     * @param paragraphDirection {@link #DIRECTION_AUTO}, {@link #DIRECTION_LTR} oder {@link #DIRECTION_RTL}
     * @return Ergebnis mit Ebenen je {@code char}
     */
    public static Result resolve(String text, int paragraphDirection) {
        Objects.requireNonNull(text, "text");
        int[] cps = text.codePoints().toArray();
        Result perCodepoint = resolveCodepoints(cps, paragraphDirection);
        int[] cpLevels = perCodepoint.levels;
        int[] levels = new int[text.length()];
        int c = 0;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            for (int k = 0; k < Character.charCount(cp); k++) {
                levels[i + k] = cpLevels[c];
            }
            c++;
            i += Character.charCount(cp);
        }
        return new Result(perCodepoint.paragraphLevel, levels);
    }

    /**
     * Löst einen Absatz aus Codepoints auf (Bidi-Klassen und Klammerpaare aus den Unicode-Daten).
     *
     * @param codepoints         Codepoints
     * @param paragraphDirection {@link #DIRECTION_AUTO}, {@link #DIRECTION_LTR} oder {@link #DIRECTION_RTL}
     * @return Ergebnis je Codepoint
     */
    public static Result resolveCodepoints(int[] codepoints, int paragraphDirection) {
        Objects.requireNonNull(codepoints, "codepoints");
        BidiClass[] classes = new BidiClass[codepoints.length];
        for (int i = 0; i < codepoints.length; i++) {
            classes[i] = BidiClass.of(codepoints[i]);
        }
        return new Engine(classes, codepoints, paragraphDirection).run();
    }

    /**
     * Löst eine reine Klassenfolge auf (Format von {@code BidiTest.txt}; ohne Klammerpaare).
     *
     * @param classes            Bidi-Klassen
     * @param paragraphDirection {@link #DIRECTION_AUTO}, {@link #DIRECTION_LTR} oder {@link #DIRECTION_RTL}
     * @return Ergebnis je Element
     */
    public static Result resolveClasses(BidiClass[] classes, int paragraphDirection) {
        Objects.requireNonNull(classes, "classes");
        return new Engine(classes.clone(), null, paragraphDirection).run();
    }

    /**
     * Ordnet einen einzeiligen Text visuell um (Zeichen in visueller Reihenfolge, X9-Zeichen entfernt,
     * gespiegelte Zeichen werden nicht ersetzt).
     *
     * @param text               logischer Text
     * @param paragraphDirection Absatzrichtung
     * @return visueller Text
     */
    public static String toVisual(String text, int paragraphDirection) {
        int[] cps = text.codePoints().toArray();
        Result result = resolveCodepoints(cps, paragraphDirection);
        StringBuilder sb = new StringBuilder();
        for (int index : result.visualOrder()) {
            sb.appendCodePoint(cps[index]);
        }
        return sb.toString();
    }

    /**
     * Berechnet die L2-Umordnung für eine Zeile.
     *
     * @param levels Ebenen je Element ({@link #REMOVED} wird übersprungen)
     * @return Indizes in visueller Reihenfolge
     */
    public static int[] reorderLine(int[] levels) {
        List<Integer> indices = new ArrayList<>();
        List<Integer> lv = new ArrayList<>();
        for (int i = 0; i < levels.length; i++) {
            if (levels[i] != REMOVED) {
                indices.add(i);
                lv.add(levels[i]);
            }
        }
        int max = 0;
        int minOdd = Integer.MAX_VALUE;
        for (int l : lv) {
            max = Math.max(max, l);
            if ((l & 1) == 1) {
                minOdd = Math.min(minOdd, l);
            }
        }
        for (int level = max; level >= minOdd && level > 0; level--) {
            int i = 0;
            while (i < lv.size()) {
                if (lv.get(i) >= level) {
                    int start = i;
                    while (i < lv.size() && lv.get(i) >= level) {
                        i++;
                    }
                    Collections.reverse(indices.subList(start, i));
                    Collections.reverse(lv.subList(start, i));
                } else {
                    i++;
                }
            }
        }
        return indices.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Zustandsbehafteter Auflöser für genau einen Absatz. */
    private static final class Engine {
        private final BidiClass[] original;
        private final BidiClass[] types;
        private final int[] codepoints;
        private final int requestedDirection;
        private final int n;
        private final int[] levels;
        private int[] explicitSnapshot;
        private final int[] matchingPdi;
        private final int[] matchingInitiator;
        private int paragraphLevel;

        Engine(BidiClass[] classes, int[] codepoints, int paragraphDirection) {
            this.original = classes.clone();
            this.types = classes.clone();
            this.codepoints = codepoints;
            this.requestedDirection = paragraphDirection;
            this.n = classes.length;
            this.levels = new int[n];
            this.matchingPdi = new int[n];
            this.matchingInitiator = new int[n];
        }

        Result run() {
            computeMatchingIsolates();
            if (requestedDirection == DIRECTION_AUTO) {
                paragraphLevel = firstStrongLevel(0, n, 0);
            } else {
                paragraphLevel = requestedDirection == DIRECTION_RTL ? 1 : 0;
            }
            explicitLevels();
            explicitSnapshot = levels.clone();
            for (List<Integer> sequence : isolatingRunSequences()) {
                resolveSequence(sequence);
            }
            int[] result = new int[n];
            for (int i = 0; i < n; i++) {
                result[i] = original[i].isRemovedByX9() ? REMOVED : levels[i];
            }
            applyL1(result);
            return new Result(paragraphLevel, result);
        }

        private void computeMatchingIsolates() {
            Arrays.fill(matchingPdi, -1);
            Arrays.fill(matchingInitiator, -1);
            List<Integer> stack = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                BidiClass t = original[i];
                if (t.isIsolateInitiator()) {
                    stack.add(i);
                } else if (t == BidiClass.PDI && !stack.isEmpty()) {
                    int open = stack.remove(stack.size() - 1);
                    matchingPdi[open] = i;
                    matchingInitiator[i] = open;
                } else if (t == BidiClass.B) {
                    stack.clear();
                }
            }
        }

        private int firstStrongLevel(int start, int end, int fallback) {
            for (int i = start; i < end; i++) {
                BidiClass t = original[i];
                if (t == BidiClass.L) {
                    return 0;
                }
                if (t == BidiClass.R || t == BidiClass.AL) {
                    return 1;
                }
                if (t.isIsolateInitiator()) {
                    if (matchingPdi[i] < 0) {
                        return fallback;
                    }
                    i = matchingPdi[i];
                } else if (t == BidiClass.B) {
                    return fallback;
                }
            }
            return fallback;
        }

        private void explicitLevels() {
            int[] stackLevel = new int[MAX_DEPTH + 2];
            BidiClass[] stackOverride = new BidiClass[MAX_DEPTH + 2];
            boolean[] stackIsolate = new boolean[MAX_DEPTH + 2];
            int sp = 0;
            stackLevel[0] = paragraphLevel;
            stackOverride[0] = null;
            stackIsolate[0] = false;
            int overflowIsolates = 0;
            int overflowEmbeddings = 0;
            int validIsolates = 0;
            for (int i = 0; i < n; i++) {
                BidiClass t = original[i];
                switch (t) {
                    case RLE, LRE, RLO, LRO -> {
                        boolean rtl = t == BidiClass.RLE || t == BidiClass.RLO;
                        int level = stackLevel[sp];
                        int newLevel = rtl ? (level + 1) | 1 : (level + 2) & ~1;
                        levels[i] = level;
                        if (newLevel <= MAX_DEPTH && overflowIsolates == 0 && overflowEmbeddings == 0) {
                            sp++;
                            stackLevel[sp] = newLevel;
                            stackOverride[sp] = t == BidiClass.RLO ? BidiClass.R
                                    : t == BidiClass.LRO ? BidiClass.L : null;
                            stackIsolate[sp] = false;
                        } else if (overflowIsolates == 0) {
                            overflowEmbeddings++;
                        }
                    }
                    case RLI, LRI, FSI -> {
                        levels[i] = stackLevel[sp];
                        if (stackOverride[sp] != null) {
                            types[i] = stackOverride[sp];
                        }
                        boolean rtl = t == BidiClass.RLI;
                        if (t == BidiClass.FSI) {
                            int end = matchingPdi[i] < 0 ? n : matchingPdi[i];
                            rtl = firstStrongLevel(i + 1, end, 0) == 1;
                        }
                        int level = stackLevel[sp];
                        int newLevel = rtl ? (level + 1) | 1 : (level + 2) & ~1;
                        if (newLevel <= MAX_DEPTH && overflowIsolates == 0 && overflowEmbeddings == 0) {
                            validIsolates++;
                            sp++;
                            stackLevel[sp] = newLevel;
                            stackOverride[sp] = null;
                            stackIsolate[sp] = true;
                        } else {
                            overflowIsolates++;
                        }
                    }
                    case PDI -> {
                        if (overflowIsolates > 0) {
                            overflowIsolates--;
                        } else if (validIsolates > 0) {
                            overflowEmbeddings = 0;
                            while (!stackIsolate[sp]) {
                                sp--;
                            }
                            sp--;
                            validIsolates--;
                        }
                        levels[i] = stackLevel[sp];
                        if (stackOverride[sp] != null) {
                            types[i] = stackOverride[sp];
                        }
                    }
                    case PDF -> {
                        levels[i] = stackLevel[sp];
                        if (overflowIsolates == 0) {
                            if (overflowEmbeddings > 0) {
                                overflowEmbeddings--;
                            } else if (!stackIsolate[sp] && sp >= 1) {
                                sp--;
                            }
                        }
                    }
                    case B -> levels[i] = paragraphLevel;
                    case BN -> levels[i] = stackLevel[sp];
                    default -> {
                        levels[i] = stackLevel[sp];
                        if (stackOverride[sp] != null) {
                            types[i] = stackOverride[sp];
                        }
                    }
                }
            }
        }

        private List<List<Integer>> isolatingRunSequences() {
            List<List<Integer>> runs = new ArrayList<>();
            List<Integer> current = null;
            int currentLevel = -1;
            for (int i = 0; i < n; i++) {
                if (original[i].isRemovedByX9()) {
                    continue;
                }
                if (current == null || levels[i] != currentLevel) {
                    current = new ArrayList<>();
                    runs.add(current);
                    currentLevel = levels[i];
                }
                current.add(i);
            }
            Map<Integer, List<Integer>> runByFirst = new HashMap<>();
            for (List<Integer> run : runs) {
                runByFirst.put(run.get(0), run);
            }
            List<List<Integer>> sequences = new ArrayList<>();
            for (List<Integer> run : runs) {
                int first = run.get(0);
                if (original[first] == BidiClass.PDI && matchingInitiator[first] >= 0) {
                    continue;
                }
                List<Integer> sequence = new ArrayList<>(run);
                while (true) {
                    int last = sequence.get(sequence.size() - 1);
                    if (!original[last].isIsolateInitiator() || matchingPdi[last] < 0) {
                        break;
                    }
                    List<Integer> next = runByFirst.get(matchingPdi[last]);
                    if (next == null) {
                        break;
                    }
                    sequence.addAll(next);
                }
                sequences.add(sequence);
            }
            return sequences;
        }

        private int previousLevel(int index) {
            for (int i = index - 1; i >= 0; i--) {
                if (!original[i].isRemovedByX9()) {
                    return explicitSnapshot[i];
                }
            }
            return paragraphLevel;
        }

        private int nextLevel(int index) {
            for (int i = index + 1; i < n; i++) {
                if (!original[i].isRemovedByX9()) {
                    return explicitSnapshot[i];
                }
            }
            return paragraphLevel;
        }

        private void resolveSequence(List<Integer> seq) {
            int size = seq.size();
            int first = seq.get(0);
            int last = seq.get(size - 1);
            int level = levels[first];
            BidiClass sos = (Math.max(level, previousLevel(first)) & 1) == 1 ? BidiClass.R : BidiClass.L;
            int after = original[last].isIsolateInitiator() ? paragraphLevel : nextLevel(last);
            BidiClass eos = (Math.max(level, after) & 1) == 1 ? BidiClass.R : BidiClass.L;
            BidiClass[] t = new BidiClass[size];
            for (int k = 0; k < size; k++) {
                t[k] = types[seq.get(k)];
            }
            // W1
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.NSM) {
                    if (k == 0) {
                        t[k] = sos;
                    } else {
                        BidiClass prev = t[k - 1];
                        t[k] = prev.isIsolateInitiator() || prev == BidiClass.PDI ? BidiClass.ON : prev;
                    }
                }
            }
            // W2
            BidiClass lastStrong = sos;
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.R || t[k] == BidiClass.L || t[k] == BidiClass.AL) {
                    lastStrong = t[k];
                } else if (t[k] == BidiClass.EN && lastStrong == BidiClass.AL) {
                    t[k] = BidiClass.AN;
                }
            }
            // W3
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.AL) {
                    t[k] = BidiClass.R;
                }
            }
            // W4
            for (int k = 1; k + 1 < size; k++) {
                if (t[k] == BidiClass.ES && t[k - 1] == BidiClass.EN && t[k + 1] == BidiClass.EN) {
                    t[k] = BidiClass.EN;
                } else if (t[k] == BidiClass.CS && t[k - 1] == BidiClass.EN && t[k + 1] == BidiClass.EN) {
                    t[k] = BidiClass.EN;
                } else if (t[k] == BidiClass.CS && t[k - 1] == BidiClass.AN && t[k + 1] == BidiClass.AN) {
                    t[k] = BidiClass.AN;
                }
            }
            // W5
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.ET) {
                    int end = k;
                    while (end < size && t[end] == BidiClass.ET) {
                        end++;
                    }
                    boolean adjacentEn = k > 0 && t[k - 1] == BidiClass.EN || end < size && t[end] == BidiClass.EN;
                    if (adjacentEn) {
                        for (int m = k; m < end; m++) {
                            t[m] = BidiClass.EN;
                        }
                    }
                    k = end - 1;
                }
            }
            // W6
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.ES || t[k] == BidiClass.ET || t[k] == BidiClass.CS) {
                    t[k] = BidiClass.ON;
                }
            }
            // W7
            lastStrong = sos;
            for (int k = 0; k < size; k++) {
                if (t[k] == BidiClass.R || t[k] == BidiClass.L) {
                    lastStrong = t[k];
                } else if (t[k] == BidiClass.EN && lastStrong == BidiClass.L) {
                    t[k] = BidiClass.L;
                }
            }
            BidiClass embedding = (level & 1) == 1 ? BidiClass.R : BidiClass.L;
            // N0
            if (codepoints != null) {
                resolveBrackets(seq, t, sos, embedding);
            }
            // N1/N2
            for (int k = 0; k < size; k++) {
                if (t[k].isNeutralOrIsolate()) {
                    int end = k;
                    while (end < size && t[end].isNeutralOrIsolate()) {
                        end++;
                    }
                    BidiClass before = k == 0 ? sos : strongForNeutral(t[k - 1]);
                    BidiClass afterType = end == size ? eos : strongForNeutral(t[end]);
                    BidiClass resolved = before == afterType ? before : embedding;
                    for (int m = k; m < end; m++) {
                        t[m] = resolved;
                    }
                    k = end - 1;
                }
            }
            // I1/I2
            for (int k = 0; k < size; k++) {
                int idx = seq.get(k);
                int lv = levels[idx];
                if ((lv & 1) == 0) {
                    if (t[k] == BidiClass.R) {
                        lv += 1;
                    } else if (t[k] == BidiClass.AN || t[k] == BidiClass.EN) {
                        lv += 2;
                    }
                } else if (t[k] == BidiClass.L || t[k] == BidiClass.EN || t[k] == BidiClass.AN) {
                    lv += 1;
                }
                levels[idx] = lv;
            }
        }

        private static BidiClass strongForNeutral(BidiClass t) {
            return t == BidiClass.EN || t == BidiClass.AN ? BidiClass.R : t;
        }

        private static int canonicalBracket(int cp) {
            if (cp == 0x2329) {
                return 0x3008;
            }
            if (cp == 0x232A) {
                return 0x3009;
            }
            return cp;
        }

        private void resolveBrackets(List<Integer> seq, BidiClass[] t, BidiClass sos, BidiClass embedding) {
            int size = seq.size();
            List<int[]> pairs = new ArrayList<>();
            int[] stackPos = new int[63];
            int[] stackClose = new int[63];
            int sp = 0;
            outer:
            for (int k = 0; k < size; k++) {
                if (t[k] != BidiClass.ON) {
                    continue;
                }
                int cp = codepoints[seq.get(k)];
                Boolean open = BRACKET_OPEN.get(cp);
                if (open == null) {
                    continue;
                }
                if (open) {
                    if (sp == 63) {
                        break;
                    }
                    stackPos[sp] = k;
                    stackClose[sp] = canonicalBracket(BRACKET_PAIRS.get(cp));
                    sp++;
                } else {
                    int closing = canonicalBracket(cp);
                    for (int s = sp - 1; s >= 0; s--) {
                        if (stackClose[s] == closing) {
                            pairs.add(new int[] {stackPos[s], k});
                            sp = s;
                            continue outer;
                        }
                    }
                }
            }
            pairs.sort((a, b) -> Integer.compare(a[0], b[0]));
            for (int[] pair : pairs) {
                BidiClass opposite = embedding == BidiClass.L ? BidiClass.R : BidiClass.L;
                boolean foundEmbedding = false;
                boolean foundOpposite = false;
                for (int k = pair[0] + 1; k < pair[1]; k++) {
                    BidiClass s = strongForNeutral(t[k]);
                    if (s == embedding) {
                        foundEmbedding = true;
                        break;
                    }
                    if (s == opposite) {
                        foundOpposite = true;
                    }
                }
                BidiClass resolved = null;
                if (foundEmbedding) {
                    resolved = embedding;
                } else if (foundOpposite) {
                    BidiClass context = sos;
                    for (int k = pair[0] - 1; k >= 0; k--) {
                        BidiClass s = strongForNeutral(t[k]);
                        if (s == BidiClass.L || s == BidiClass.R) {
                            context = s;
                            break;
                        }
                    }
                    resolved = context == opposite ? opposite : embedding;
                }
                if (resolved != null) {
                    t[pair[0]] = resolved;
                    t[pair[1]] = resolved;
                    for (int end : pair) {
                        for (int k = end + 1; k < size && original[seq.get(k)] == BidiClass.NSM; k++) {
                            t[k] = resolved;
                        }
                    }
                }
            }
        }

        private void applyL1(int[] result) {
            boolean trailing = true;
            for (int i = n - 1; i >= 0; i--) {
                BidiClass t = original[i];
                if (t == BidiClass.S || t == BidiClass.B) {
                    result[i] = paragraphLevel;
                    trailing = true;
                } else if (t == BidiClass.WS || t.isIsolateInitiator() || t == BidiClass.PDI) {
                    if (trailing) {
                        result[i] = paragraphLevel;
                    }
                } else if (!t.isRemovedByX9()) {
                    trailing = false;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Konformitätsdateien

    /**
     * Führt die offizielle Datei {@code BidiTest.txt} aus (Ebenen und Umordnung je Absatzrichtung).
     *
     * @param file Pfad zu {@code BidiTest.txt}
     * @return Bericht
     * @throws IOException bei Lesefehlern
     */
    public static ConformanceReport runBidiTestFile(Path file) throws IOException {
        return runBidiTestLines(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /**
     * Führt Testfälle im {@code BidiTest.txt}-Format aus.
     *
     * @param lines Zeilen im Originalformat ({@code @Levels:}, {@code @Reorder:}, Datenzeilen)
     * @return Bericht
     */
    public static ConformanceReport runBidiTestLines(List<String> lines) {
        String[] expectedLevels = new String[0];
        String[] expectedOrder = new String[0];
        int total = 0;
        int passed = 0;
        List<String> failures = new ArrayList<>();
        for (String raw : lines) {
            String line = stripComment(raw);
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("@Levels:")) {
                expectedLevels = splitFields(line.substring(8));
                continue;
            }
            if (line.startsWith("@Reorder:")) {
                expectedOrder = splitFields(line.substring(9));
                continue;
            }
            if (line.startsWith("@")) {
                continue;
            }
            String[] parts = line.split(";");
            String[] names = splitFields(parts[0]);
            BidiClass[] classes = new BidiClass[names.length];
            for (int i = 0; i < names.length; i++) {
                classes[i] = BidiClass.valueOf(names[i]);
            }
            int bitset = Integer.parseInt(parts[1].trim());
            int[] directions = {DIRECTION_AUTO, DIRECTION_LTR, DIRECTION_RTL};
            for (int bit = 0; bit < 3; bit++) {
                if ((bitset & (1 << bit)) == 0) {
                    continue;
                }
                total++;
                Result result = resolveClasses(classes, directions[bit]);
                if (matches(result, expectedLevels, expectedOrder)) {
                    passed++;
                } else if (failures.size() < 20) {
                    failures.add(line + " dir=" + directions[bit] + " got " + Arrays.toString(result.levels));
                }
            }
        }
        return new ConformanceReport(total, passed, failures);
    }

    /**
     * Führt die offizielle Datei {@code BidiCharacterTest.txt} aus.
     *
     * @param file Pfad zu {@code BidiCharacterTest.txt}
     * @return Bericht
     * @throws IOException bei Lesefehlern
     */
    public static ConformanceReport runBidiCharacterTestFile(Path file) throws IOException {
        return runBidiCharacterTestLines(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /**
     * Führt Testfälle im {@code BidiCharacterTest.txt}-Format aus
     * ({@code Codepoints; Richtung 0/1/2; Absatzebene; Ebenen; Reihenfolge}).
     *
     * @param lines Zeilen im Originalformat
     * @return Bericht
     */
    public static ConformanceReport runBidiCharacterTestLines(List<String> lines) {
        int total = 0;
        int passed = 0;
        List<String> failures = new ArrayList<>();
        for (String raw : lines) {
            String line = stripComment(raw);
            if (line.isEmpty()) {
                continue;
            }
            String[] f = line.split(";", -1);
            if (f.length < 5) {
                continue;
            }
            String[] hex = splitFields(f[0]);
            int[] cps = new int[hex.length];
            for (int i = 0; i < hex.length; i++) {
                cps[i] = Integer.parseInt(hex[i], 16);
            }
            int dirField = Integer.parseInt(f[1].trim());
            int direction = dirField == 2 ? DIRECTION_AUTO : dirField;
            total++;
            Result result = resolveCodepoints(cps, direction);
            boolean ok = result.paragraphLevel == Integer.parseInt(f[2].trim())
                    && matches(result, splitFields(f[3]), splitFields(f[4]));
            if (ok) {
                passed++;
            } else if (failures.size() < 20) {
                failures.add(line + " got " + Arrays.toString(result.levels));
            }
        }
        return new ConformanceReport(total, passed, failures);
    }

    private static boolean matches(Result result, String[] expectedLevels, String[] expectedOrder) {
        int[] levels = result.levels;
        if (levels.length != expectedLevels.length) {
            return false;
        }
        for (int i = 0; i < levels.length; i++) {
            String e = expectedLevels[i];
            if ("x".equals(e)) {
                if (levels[i] != REMOVED) {
                    return false;
                }
            } else if (levels[i] != Integer.parseInt(e)) {
                return false;
            }
        }
        int[] order = result.visualOrder();
        if (order.length != expectedOrder.length) {
            return false;
        }
        for (int i = 0; i < order.length; i++) {
            if (order[i] != Integer.parseInt(expectedOrder[i])) {
                return false;
            }
        }
        return true;
    }

    private static String stripComment(String raw) {
        int hash = raw.indexOf('#');
        return (hash >= 0 ? raw.substring(0, hash) : raw).trim();
    }

    private static String[] splitFields(String s) {
        String trimmed = s.trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }
}
