package de.swfdtf.graphics;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * UAX-#29-Grapheme-Cluster-Cursor und -Typewriter ({@code #2630}).
 *
 * <p>Segmentiert Text strikt nach Extended Grapheme Clusters statt nach UTF-16-Codeunits, damit
 * Typewriter-Fortschritt, Textselektion, Cursorbewegung und Löschvorgänge Emoji-ZWJ-Sequenzen
 * ({@code 👨‍👩‍👧‍👦}), Flaggen, Hautton-Modifier, Hangul-Silben und Devanagari-Konjunkte ({@code क्ष}) niemals
 * zerschneiden. Basis ist die JDK-21-UAX-#29-Segmentierung ({@link BreakIterator#getCharacterInstance}, Unicode
 * 15.0); die Indic-Konjunkt-Regel {@code GB9c} (Unicode 15.1) wird hier ergänzt: ein Konsonant, gefolgt von
 * Extend/Linker-Zeichen mit mindestens einem Linker (Virama), bindet den folgenden Konsonanten an.</p>
 *
 * <p>Eine Instanz ist unveränderlich und thread-sicher; die Grenzen werden einmal beim Erzeugen berechnet.</p>
 */
public final class GraphemeClusterCursor {

    /**
     * Ergebnis einer Bearbeitung.
     *
     * @param text  neuer Text
     * @param caret neue Cursorposition (UTF-16-Offset)
     */
    public record EditResult(String text, int caret) {
    }

    private static final int[][] CONSONANT_RANGES = {
        {0x0915, 0x0939}, {0x0958, 0x095F}, {0x0978, 0x097F},
        {0x0995, 0x09A8}, {0x09AA, 0x09B0}, {0x09B2, 0x09B2}, {0x09B6, 0x09B9}, {0x09DC, 0x09DD},
        {0x09DF, 0x09DF}, {0x09F0, 0x09F1},
        {0x0A95, 0x0AA8}, {0x0AAA, 0x0AB0}, {0x0AB2, 0x0AB3}, {0x0AB5, 0x0AB9}, {0x0AF9, 0x0AF9},
        {0x0B15, 0x0B28}, {0x0B2A, 0x0B30}, {0x0B32, 0x0B33}, {0x0B35, 0x0B39}, {0x0B5C, 0x0B5D},
        {0x0B5F, 0x0B5F}, {0x0B71, 0x0B71},
        {0x0C15, 0x0C28}, {0x0C2A, 0x0C39}, {0x0C58, 0x0C5A},
        {0x0D15, 0x0D3A}
    };

    private static final int[] LINKERS = {0x094D, 0x09CD, 0x0ACD, 0x0B4D, 0x0C4D, 0x0D4D};

    private final String text;
    private final int[] boundaries;

    /**
     * Erzeugt einen Cursor über dem Text.
     *
     * @param text Text (nicht {@code null})
     */
    public GraphemeClusterCursor(String text) {
        this.text = Objects.requireNonNull(text, "text");
        this.boundaries = computeBoundaries(text);
    }

    private static boolean isConsonant(int cp) {
        for (int[] r : CONSONANT_RANGES) {
            if (cp >= r[0] && cp <= r[1]) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLinker(int cp) {
        for (int l : LINKERS) {
            if (l == cp) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInCbExtend(int cp) {
        int type = Character.getType(cp);
        return cp == 0x200D || type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
    }

    private static int[] computeBoundaries(String s) {
        BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
        it.setText(s);
        int[] base = new int[s.length() + 2];
        int n = 0;
        base[n++] = 0;
        for (int e = it.next(); e != BreakIterator.DONE; e = it.next()) {
            base[n++] = e;
        }
        if (n == 1 && s.isEmpty()) {
            return new int[] {0};
        }
        // GB9c: Konsonant (Extend|Linker)* Linker (Extend|Linker)* × Konsonant
        int[] merged = new int[n];
        int m = 0;
        merged[m++] = 0;
        for (int i = 1; i < n; i++) {
            boolean last = i == n - 1;
            if (!last && endsWithConjunctPrefix(s, merged[m - 1], base[i]) && startsWithConsonant(s, base[i])) {
                continue;
            }
            merged[m++] = base[i];
        }
        return Arrays.copyOf(merged, m);
    }

    private static boolean startsWithConsonant(String s, int offset) {
        return offset < s.length() && isConsonant(s.codePointAt(offset));
    }

    /** Prüft, ob {@code s[from, to)} auf {@code Konsonant (Extend|Linker)* Linker (Extend|Linker)*} endet. */
    private static boolean endsWithConjunctPrefix(String s, int from, int to) {
        boolean sawLinker = false;
        int pos = to;
        while (pos > from) {
            int cp = s.codePointBefore(pos);
            if (isLinker(cp)) {
                sawLinker = true;
            } else if (isConsonant(cp)) {
                return sawLinker;
            } else if (!isInCbExtend(cp)) {
                return false;
            }
            pos -= Character.charCount(cp);
        }
        return false;
    }

    /**
     * Segmentiert den Text in Grapheme Cluster.
     *
     * @param text Text
     * @return Cluster in Textreihenfolge; ihre Verkettung ergibt {@code text}
     */
    public static List<String> clusters(String text) {
        return new GraphemeClusterCursor(text).clusters();
    }

    /**
     * Liefert alle Cluster dieser Instanz.
     *
     * @return Cluster in Textreihenfolge
     */
    public List<String> clusters() {
        List<String> out = new ArrayList<>(boundaries.length);
        for (int i = 0; i + 1 < boundaries.length; i++) {
            out.add(text.substring(boundaries[i], boundaries[i + 1]));
        }
        return List.copyOf(out);
    }

    /**
     * Liefert die Anzahl der Grapheme Cluster.
     *
     * @return Anzahl (0 bei leerem Text)
     */
    public int clusterCount() {
        return Math.max(0, boundaries.length - 1);
    }

    /**
     * Liefert den UTF-16-Offset der Clustergrenze mit dem gegebenen Index.
     *
     * @param clusterIndex Index {@code 0..clusterCount()}
     * @return UTF-16-Offset der Grenze
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public int boundaryAt(int clusterIndex) {
        return boundaries[clusterIndex];
    }

    /**
     * Prüft, ob ein UTF-16-Offset eine Clustergrenze ist.
     *
     * @param offset Offset {@code 0..text.length()}
     * @return {@code true}, wenn dort kein Cluster beginnt oder endet, ist {@code false}
     */
    public boolean isBoundary(int offset) {
        return Arrays.binarySearch(boundaries, offset) >= 0;
    }

    /**
     * Liefert die größte Clustergrenze kleiner oder gleich {@code offset}.
     *
     * @param offset beliebiger Offset (wird auf {@code 0..text.length()} begrenzt)
     * @return Clustergrenze
     */
    public int snapDown(int offset) {
        int o = Math.clamp(offset, 0, text.length());
        int idx = Arrays.binarySearch(boundaries, o);
        return idx >= 0 ? boundaries[idx] : boundaries[-idx - 2];
    }

    /**
     * Liefert die kleinste Clustergrenze größer oder gleich {@code offset}.
     *
     * @param offset beliebiger Offset (wird auf {@code 0..text.length()} begrenzt)
     * @return Clustergrenze
     */
    public int snapUp(int offset) {
        int o = Math.clamp(offset, 0, text.length());
        int idx = Arrays.binarySearch(boundaries, o);
        return idx >= 0 ? boundaries[idx] : boundaries[-idx - 1];
    }

    /**
     * Cursor einen Cluster nach rechts (logisch vorwärts).
     *
     * @param offset aktuelle Position
     * @return nächste Clustergrenze oder {@code text.length()}
     */
    public int next(int offset) {
        int o = Math.clamp(offset, 0, text.length());
        int idx = Arrays.binarySearch(boundaries, o);
        int after = idx >= 0 ? idx + 1 : -idx - 1;
        return after < boundaries.length ? boundaries[after] : text.length();
    }

    /**
     * Cursor einen Cluster nach links (logisch rückwärts).
     *
     * @param offset aktuelle Position
     * @return vorherige Clustergrenze oder {@code 0}
     */
    public int previous(int offset) {
        int o = Math.clamp(offset, 0, text.length());
        int idx = Arrays.binarySearch(boundaries, o);
        int before = idx >= 0 ? idx - 1 : -idx - 2;
        return before >= 0 ? boundaries[before] : 0;
    }

    /**
     * Typewriter-Präfix nach vollständig aufgedeckten Clustern.
     *
     * @param revealedClusters Anzahl aufgedeckter Cluster (wird auf {@code 0..clusterCount()} begrenzt)
     * @return Teilstring, der nie mitten in einem Cluster endet
     */
    public String typewriterPrefix(int revealedClusters) {
        int count = Math.clamp(revealedClusters, 0, clusterCount());
        return text.substring(0, boundaries[count]);
    }

    /**
     * Typewriter-Präfix für einen in UTF-16-Codeunits zählenden Fortschritt: ein Cluster wird erst sichtbar,
     * wenn alle seine Codeunits aufgedeckt sind.
     *
     * @param revealedCodeUnits aufgedeckte Codeunits
     * @return Teilstring, der nie mitten in einem Cluster endet
     */
    public String typewriterPrefixForCodeUnits(int revealedCodeUnits) {
        return text.substring(0, snapDown(revealedCodeUnits));
    }

    /**
     * Normalisiert eine Selektion auf Clustergrenzen (Anfang abrunden, Ende aufrunden).
     *
     * @param start Selektionsanfang
     * @param end   Selektionsende
     * @return Feld {@code {start, end}} mit {@code start <= end}, beide auf Clustergrenzen
     */
    public int[] expandSelection(int start, int end) {
        int lo = Math.min(start, end);
        int hi = Math.max(start, end);
        return new int[] {snapDown(lo), snapUp(hi)};
    }

    /**
     * Löscht rückwärts (Backspace) genau einen Cluster vor dem Cursor.
     *
     * @param caret Cursorposition
     * @return neuer Text und Cursor
     */
    public EditResult deleteBackward(int caret) {
        int c = snapDown(caret);
        if (c == 0) {
            return new EditResult(text, 0);
        }
        int from = previous(c);
        return new EditResult(text.substring(0, from) + text.substring(c), from);
    }

    /**
     * Löscht vorwärts (Entf) genau einen Cluster hinter dem Cursor.
     *
     * @param caret Cursorposition
     * @return neuer Text und Cursor
     */
    public EditResult deleteForward(int caret) {
        int c = snapDown(caret);
        if (c >= text.length()) {
            return new EditResult(text, c);
        }
        int to = next(c);
        return new EditResult(text.substring(0, c) + text.substring(to), c);
    }

    /**
     * Löscht die auf Clustergrenzen erweiterte Selektion.
     *
     * @param start Selektionsanfang
     * @param end   Selektionsende
     * @return neuer Text und Cursor am Selektionsanfang
     */
    public EditResult deleteSelection(int start, int end) {
        int[] range = expandSelection(start, end);
        return new EditResult(text.substring(0, range[0]) + text.substring(range[1]), range[0]);
    }
}
