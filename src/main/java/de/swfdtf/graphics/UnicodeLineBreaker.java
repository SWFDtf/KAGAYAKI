package de.swfdtf.graphics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

/**
 * UAX-#14-Unicode-Zeilenumbruch-Engine ({@code #2629}).
 *
 * <p>Ersetzt die einfache Leerzeichen-Trennung durch die vollständigen Break-Klassen und Regeln
 * {@code LB2}–{@code LB31} (inklusive {@code LB8a} Zero-Width-Joiner, {@code LB9}/{@code LB10}
 * kombinierende Zeichen, {@code LB11} Word-Joiner {@code U+2060}, {@code LB12}/{@code LB12a} No-Break-Space
 * {@code U+00A0}, CJK-/Thai-/Emoji-/Hangul-/Aksara-Regeln). Die Eigenschaftstabelle liegt als Ressource
 * {@code unicode/LineBreak.txt} vor ({@code LB1} ist dort bereits aufgelöst: {@code AI}/{@code SG}/{@code XX} →
 * {@code AL}, {@code SA} → {@code CM}/{@code AL}, {@code CJ} → {@code NS}). Thai und andere Südostasien-Schriften
 * (Klasse {@code SA}) werden ohne Wörterbuch wie {@code AL} behandelt (keine Wortgrenzen innerhalb eines
 * Laufs).</p>
 *
 * <p>Alle Methoden sind zustandslos und thread-sicher.</p>
 */
public final class UnicodeLineBreaker {

    /** Entscheidung an einer Position zwischen zwei Code Points. */
    public enum BreakKind {
        /** Kein Umbruch erlaubt ({@code ×}). */
        PROHIBITED,
        /** Umbruch möglich ({@code ÷}). */
        ALLOWED,
        /** Zwingender Umbruch ({@code !}). */
        MANDATORY
    }

    /** Line_Break-Klassen (nach {@code LB1}; {@code AI}, {@code SG}, {@code XX}, {@code SA}, {@code CJ} entfallen). */
    public enum LineBreakClass {
        /** Mandatory Break. */
        BK,
        /** Carriage Return. */
        CR,
        /** Line Feed. */
        LF,
        /** Combining Mark. */
        CM,
        /** Next Line. */
        NL,
        /** Word Joiner. */
        WJ,
        /** Zero Width Space. */
        ZW,
        /** Non-breaking (Glue). */
        GL,
        /** Space. */
        SP,
        /** Zero Width Joiner. */
        ZWJ,
        /** Break Opportunity Before and After. */
        B2,
        /** Break After. */
        BA,
        /** Break Before. */
        BB,
        /** Hyphen. */
        HY,
        /** Contingent Break. */
        CB,
        /** Close Punctuation. */
        CL,
        /** Close Parenthesis. */
        CP,
        /** Exclamation/Interrogation. */
        EX,
        /** Inseparable. */
        IN,
        /** Nonstarter. */
        NS,
        /** Open Punctuation. */
        OP,
        /** Quotation. */
        QU,
        /** Infix Numeric Separator. */
        IS,
        /** Numeric. */
        NU,
        /** Postfix Numeric. */
        PO,
        /** Prefix Numeric. */
        PR,
        /** Symbols Allowing Break After. */
        SY,
        /** Alphabetic. */
        AL,
        /** Emoji Base. */
        EB,
        /** Emoji Modifier. */
        EM,
        /** Hangul LV Syllable. */
        H2,
        /** Hangul LVT Syllable. */
        H3,
        /** Hebrew Letter. */
        HL,
        /** Ideographic. */
        ID,
        /** Hangul L Jamo. */
        JL,
        /** Hangul V Jamo. */
        JV,
        /** Hangul T Jamo. */
        JT,
        /** Regional Indicator. */
        RI,
        /** Aksara. */
        AK,
        /** Aksara Pre-Base. */
        AP,
        /** Aksara Start. */
        AS,
        /** Virama Final. */
        VF,
        /** Virama. */
        VI
    }

    private static final int FLAG_WIDE = 1;
    private static final int FLAG_EXT_PICT_UNASSIGNED = 2;
    private static final int DOTTED_CIRCLE = 0x25CC;
    private static final int HYPHEN_2010 = 0x2010;
    private static final LineBreakClass[] CLASSES = LineBreakClass.values();

    private static final int[] RANGE_START;
    private static final int[] RANGE_END;
    private static final byte[] RANGE_CLASS;
    private static final byte[] RANGE_FLAGS;

    static {
        List<int[]> rows = new ArrayList<>();
        try (InputStream in = UnicodeLineBreaker.class.getResourceAsStream("unicode/LineBreak.txt")) {
            if (in == null) {
                throw new IllegalStateException("Ressource unicode/LineBreak.txt fehlt");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] parts = line.split(";", -1);
                int flags = (parts[3].contains("W") ? FLAG_WIDE : 0)
                        | (parts[3].contains("U") ? FLAG_EXT_PICT_UNASSIGNED : 0);
                rows.add(new int[] {Integer.parseInt(parts[0], 16), Integer.parseInt(parts[1], 16),
                    LineBreakClass.valueOf(parts[2]).ordinal(), flags});
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int n = rows.size();
        RANGE_START = new int[n];
        RANGE_END = new int[n];
        RANGE_CLASS = new byte[n];
        RANGE_FLAGS = new byte[n];
        for (int i = 0; i < n; i++) {
            int[] r = rows.get(i);
            RANGE_START[i] = r[0];
            RANGE_END[i] = r[1];
            RANGE_CLASS[i] = (byte) r[2];
            RANGE_FLAGS[i] = (byte) r[3];
        }
    }

    private UnicodeLineBreaker() {
    }

    /** Ein Break-Baustein: Basiszeichen samt angehängter {@code CM}/{@code ZWJ} nach {@code LB9}. */
    private record Unit(LineBreakClass cls, int baseCp, boolean wide, boolean extPictUnassigned,
                        boolean endsWithZwj) {
    }

    private static int rangeIndex(int cp) {
        int idx = Arrays.binarySearch(RANGE_START, cp);
        if (idx < 0) {
            idx = -idx - 2;
        }
        return idx >= 0 && cp <= RANGE_END[idx] ? idx : -1;
    }

    /**
     * Liefert die Line_Break-Klasse eines Code Points (nach {@code LB1}).
     *
     * @param codePoint Unicode-Skalarwert
     * @return Break-Klasse; {@link LineBreakClass#AL} für nicht tabellierte Werte
     */
    public static LineBreakClass lineBreakClassOf(int codePoint) {
        int idx = rangeIndex(codePoint);
        return idx < 0 ? LineBreakClass.AL : CLASSES[RANGE_CLASS[idx]];
    }

    private static int flagsOf(int codePoint) {
        int idx = rangeIndex(codePoint);
        return idx < 0 ? 0 : RANGE_FLAGS[idx];
    }

    private static boolean isInitialQuote(int cp) {
        return Character.getType(cp) == Character.INITIAL_QUOTE_PUNCTUATION;
    }

    private static boolean isFinalQuote(int cp) {
        return Character.getType(cp) == Character.FINAL_QUOTE_PUNCTUATION;
    }

    private static List<Unit> buildUnits(int[] cps, int[] unitStart) {
        List<Unit> units = new ArrayList<>();
        int i = 0;
        while (i < cps.length) {
            LineBreakClass c = lineBreakClassOf(cps[i]);
            int flags = flagsOf(cps[i]);
            int baseCp = cps[i];
            boolean attachable = c != LineBreakClass.BK && c != LineBreakClass.CR && c != LineBreakClass.LF
                    && c != LineBreakClass.NL && c != LineBreakClass.SP && c != LineBreakClass.ZW;
            if (c == LineBreakClass.CM || c == LineBreakClass.ZWJ) {
                // LB10: nicht angehängt (Textanfang oder nach BK/CR/LF/NL/SP/ZW) → wie AL behandeln.
                c = LineBreakClass.AL;
                attachable = true;
            }
            int start = i;
            i++;
            boolean endsWithZwj = lineBreakClassOf(cps[start]) == LineBreakClass.ZWJ;
            if (attachable) {
                while (i < cps.length) {
                    LineBreakClass next = lineBreakClassOf(cps[i]);
                    if (next != LineBreakClass.CM && next != LineBreakClass.ZWJ) {
                        break;
                    }
                    endsWithZwj = next == LineBreakClass.ZWJ;
                    i++;
                }
            }
            unitStart[units.size()] = start;
            units.add(new Unit(c, baseCp, (flags & FLAG_WIDE) != 0, (flags & FLAG_EXT_PICT_UNASSIGNED) != 0,
                    endsWithZwj));
        }
        return units;
    }

    /**
     * Berechnet für jede Grenze vor einem Code Point die UAX-#14-Entscheidung.
     *
     * <p>Index {@code i} beschreibt die Grenze direkt vor {@code codePoints[i]}; Index {@code 0} ist
     * {@link BreakKind#PROHIBITED} ({@code LB2}), Index {@code length} ist {@link BreakKind#MANDATORY}
     * ({@code LB3}).</p>
     *
     * @param codePoints Text als Code Points
     * @return Entscheidungen, Länge {@code codePoints.length + 1}
     */
    public static BreakKind[] classify(int[] codePoints) {
        Objects.requireNonNull(codePoints, "codePoints");
        int n = codePoints.length;
        BreakKind[] result = new BreakKind[n + 1];
        Arrays.fill(result, BreakKind.PROHIBITED);
        if (n == 0) {
            return result;
        }
        int[] unitStart = new int[n];
        List<Unit> units = buildUnits(codePoints, unitStart);
        int u = units.size();
        int riRun = 0;
        for (int k = 1; k <= u; k++) {
            int boundary = k == u ? n : unitStart[k];
            Unit left = units.get(k - 1);
            Unit right = k < u ? units.get(k) : null;
            riRun = left.cls() == LineBreakClass.RI ? riRun + 1 : 0;
            result[boundary] = decide(units, k, left, right, riRun);
        }
        return result;
    }

    private static boolean in(LineBreakClass c, LineBreakClass... set) {
        for (LineBreakClass s : set) {
            if (c == s) {
                return true;
            }
        }
        return false;
    }

    private static BreakKind decide(List<Unit> units, int k, Unit left, Unit right, int riRun) {
        LineBreakClass l = left.cls();
        // LB3
        if (right == null) {
            return BreakKind.MANDATORY;
        }
        LineBreakClass r = right.cls();
        // LB4, LB5
        if (l == LineBreakClass.BK) {
            return BreakKind.MANDATORY;
        }
        if (l == LineBreakClass.CR) {
            return r == LineBreakClass.LF ? BreakKind.PROHIBITED : BreakKind.MANDATORY;
        }
        if (l == LineBreakClass.LF || l == LineBreakClass.NL) {
            return BreakKind.MANDATORY;
        }
        // LB6, LB7
        if (in(r, LineBreakClass.BK, LineBreakClass.CR, LineBreakClass.LF, LineBreakClass.NL, LineBreakClass.SP,
                LineBreakClass.ZW)) {
            return BreakKind.PROHIBITED;
        }
        // P = Klasse des letzten Nicht-SP-Bausteins vor der Grenze (für "X SP* ÷/×").
        int pIdx = k - 1;
        while (pIdx > 0 && units.get(pIdx).cls() == LineBreakClass.SP) {
            pIdx--;
        }
        Unit p = units.get(pIdx);
        LineBreakClass pc = p.cls();
        // LB8
        if (pc == LineBreakClass.ZW) {
            return BreakKind.ALLOWED;
        }
        // LB8a
        if (left.endsWithZwj()) {
            return BreakKind.PROHIBITED;
        }
        // LB11, LB12, LB12a
        if (l == LineBreakClass.WJ || r == LineBreakClass.WJ || l == LineBreakClass.GL) {
            return BreakKind.PROHIBITED;
        }
        if (r == LineBreakClass.GL && !in(l, LineBreakClass.SP, LineBreakClass.BA, LineBreakClass.HY)) {
            return BreakKind.PROHIBITED;
        }
        // LB13
        if (in(r, LineBreakClass.CL, LineBreakClass.CP, LineBreakClass.EX, LineBreakClass.SY)) {
            return BreakKind.PROHIBITED;
        }
        // LB14
        if (pc == LineBreakClass.OP) {
            return BreakKind.PROHIBITED;
        }
        // LB15a: (sot|BK|CR|LF|NL|OP|QU|GL|SP|ZW) [Pi & QU] SP* ×
        if (pc == LineBreakClass.QU && isInitialQuote(p.baseCp())) {
            if (pIdx == 0 || in(units.get(pIdx - 1).cls(), LineBreakClass.BK, LineBreakClass.CR, LineBreakClass.LF,
                    LineBreakClass.NL, LineBreakClass.OP, LineBreakClass.QU, LineBreakClass.GL, LineBreakClass.SP,
                    LineBreakClass.ZW)) {
                return BreakKind.PROHIBITED;
            }
        }
        // LB15b: × [Pf & QU] (SP|GL|WJ|CL|QU|CP|EX|IS|SY|BK|CR|LF|NL|ZW|eot)
        if (r == LineBreakClass.QU && isFinalQuote(right.baseCp())) {
            if (k + 1 >= units.size() || in(units.get(k + 1).cls(), LineBreakClass.SP, LineBreakClass.GL,
                    LineBreakClass.WJ, LineBreakClass.CL, LineBreakClass.QU, LineBreakClass.CP, LineBreakClass.EX,
                    LineBreakClass.IS, LineBreakClass.SY, LineBreakClass.BK, LineBreakClass.CR, LineBreakClass.LF,
                    LineBreakClass.NL, LineBreakClass.ZW)) {
                return BreakKind.PROHIBITED;
            }
        }
        // LB15c: SP ÷ IS NU
        if (l == LineBreakClass.SP && r == LineBreakClass.IS && k + 1 < units.size()
                && units.get(k + 1).cls() == LineBreakClass.NU) {
            return BreakKind.ALLOWED;
        }
        // LB15d
        if (r == LineBreakClass.IS) {
            return BreakKind.PROHIBITED;
        }
        // LB16
        if ((pc == LineBreakClass.CL || pc == LineBreakClass.CP) && r == LineBreakClass.NS) {
            return BreakKind.PROHIBITED;
        }
        // LB17
        if (pc == LineBreakClass.B2 && r == LineBreakClass.B2) {
            return BreakKind.PROHIBITED;
        }
        // LB18
        if (l == LineBreakClass.SP) {
            return BreakKind.ALLOWED;
        }
        // LB19: × [QU - Pi]; [QU - Pf] ×
        if (r == LineBreakClass.QU && !isInitialQuote(right.baseCp())) {
            return BreakKind.PROHIBITED;
        }
        if (l == LineBreakClass.QU && !isFinalQuote(left.baseCp())) {
            return BreakKind.PROHIBITED;
        }
        // LB19a: Anführungszeichen trennen nur gegenüber ostasiatischen Zeichen.
        if (r == LineBreakClass.QU && (!left.wide()
                || k + 1 >= units.size() || !units.get(k + 1).wide())) {
            return BreakKind.PROHIBITED;
        }
        if (l == LineBreakClass.QU && (!right.wide() || k - 1 == 0 || !units.get(k - 2).wide())) {
            return BreakKind.PROHIBITED;
        }
        // LB20
        if (l == LineBreakClass.CB || r == LineBreakClass.CB) {
            return BreakKind.ALLOWED;
        }
        // LB20a: (sot|BK|CR|LF|NL|SP|ZW|CB|GL) (HY | U+2010) × AL
        if ((l == LineBreakClass.HY || left.baseCp() == HYPHEN_2010) && r == LineBreakClass.AL
                && (k - 1 == 0 || in(units.get(k - 2).cls(), LineBreakClass.BK, LineBreakClass.CR,
                        LineBreakClass.LF, LineBreakClass.NL, LineBreakClass.SP, LineBreakClass.ZW,
                        LineBreakClass.CB, LineBreakClass.GL))) {
            return BreakKind.PROHIBITED;
        }
        // LB21
        if (in(r, LineBreakClass.BA, LineBreakClass.HY, LineBreakClass.NS) || l == LineBreakClass.BB) {
            return BreakKind.PROHIBITED;
        }
        // LB21a: HL (HY | [BA - EastAsian]) × [^HL]
        if ((l == LineBreakClass.HY || (l == LineBreakClass.BA && !left.wide())) && r != LineBreakClass.HL
                && k - 1 > 0 && units.get(k - 2).cls() == LineBreakClass.HL) {
            return BreakKind.PROHIBITED;
        }
        // LB21b
        if (l == LineBreakClass.SY && r == LineBreakClass.HL) {
            return BreakKind.PROHIBITED;
        }
        // LB22
        if (r == LineBreakClass.IN) {
            return BreakKind.PROHIBITED;
        }
        boolean lLetter = l == LineBreakClass.AL || l == LineBreakClass.HL;
        boolean rLetter = r == LineBreakClass.AL || r == LineBreakClass.HL;
        // LB23
        if ((lLetter && r == LineBreakClass.NU) || (l == LineBreakClass.NU && rLetter)) {
            return BreakKind.PROHIBITED;
        }
        // LB23a
        if (l == LineBreakClass.PR && in(r, LineBreakClass.ID, LineBreakClass.EB, LineBreakClass.EM)) {
            return BreakKind.PROHIBITED;
        }
        if (in(l, LineBreakClass.ID, LineBreakClass.EB, LineBreakClass.EM) && r == LineBreakClass.PO) {
            return BreakKind.PROHIBITED;
        }
        // LB24
        boolean lPrPo = l == LineBreakClass.PR || l == LineBreakClass.PO;
        boolean rPrPo = r == LineBreakClass.PR || r == LineBreakClass.PO;
        if ((lPrPo && rLetter) || (lLetter && rPrPo)) {
            return BreakKind.PROHIBITED;
        }
        // LB25: Zahlen samt Vorzeichen, Trennern, Klammern und Währungs-/Prozentzeichen bleiben zusammen.
        if ((rPrPo && endsNumber(units, in(l, LineBreakClass.CL, LineBreakClass.CP) ? k - 2 : k - 1))
                || (lPrPo && r == LineBreakClass.NU)
                || (lPrPo && r == LineBreakClass.OP && opensNumber(units, k + 1))
                || (in(l, LineBreakClass.HY, LineBreakClass.IS) && r == LineBreakClass.NU)
                || (r == LineBreakClass.NU && endsNumber(units, k - 1))) {
            return BreakKind.PROHIBITED;
        }
        // LB26, LB27
        if (l == LineBreakClass.JL && in(r, LineBreakClass.JL, LineBreakClass.JV, LineBreakClass.H2,
                LineBreakClass.H3)) {
            return BreakKind.PROHIBITED;
        }
        if (in(l, LineBreakClass.JV, LineBreakClass.H2) && (r == LineBreakClass.JV || r == LineBreakClass.JT)) {
            return BreakKind.PROHIBITED;
        }
        if (in(l, LineBreakClass.JT, LineBreakClass.H3) && r == LineBreakClass.JT) {
            return BreakKind.PROHIBITED;
        }
        boolean lHangul = in(l, LineBreakClass.JL, LineBreakClass.JV, LineBreakClass.JT, LineBreakClass.H2,
                LineBreakClass.H3);
        boolean rHangul = in(r, LineBreakClass.JL, LineBreakClass.JV, LineBreakClass.JT, LineBreakClass.H2,
                LineBreakClass.H3);
        if ((lHangul && r == LineBreakClass.PO) || (l == LineBreakClass.PR && rHangul)) {
            return BreakKind.PROHIBITED;
        }
        // LB28
        if (lLetter && rLetter) {
            return BreakKind.PROHIBITED;
        }
        // LB28a
        if (isAksaraRule(units, k, left, right)) {
            return BreakKind.PROHIBITED;
        }
        // LB29
        if (l == LineBreakClass.IS && rLetter) {
            return BreakKind.PROHIBITED;
        }
        // LB30
        if ((lLetter || l == LineBreakClass.NU) && r == LineBreakClass.OP && !right.wide()) {
            return BreakKind.PROHIBITED;
        }
        if (l == LineBreakClass.CP && !left.wide() && (rLetter || r == LineBreakClass.NU)) {
            return BreakKind.PROHIBITED;
        }
        // LB30a
        if (l == LineBreakClass.RI && r == LineBreakClass.RI && (riRun & 1) == 1) {
            return BreakKind.PROHIBITED;
        }
        // LB30b
        if (r == LineBreakClass.EM && (l == LineBreakClass.EB || left.extPictUnassigned())) {
            return BreakKind.PROHIBITED;
        }
        // LB31
        return BreakKind.ALLOWED;
    }

    /** {@code NU (SY | IS)*} endet an Position {@code i}. */
    private static boolean endsNumber(List<Unit> units, int i) {
        int at = i;
        while (at >= 0 && in(units.get(at).cls(), LineBreakClass.SY, LineBreakClass.IS)) {
            at--;
        }
        return at >= 0 && units.get(at).cls() == LineBreakClass.NU;
    }

    /** Ab Position {@code i} folgt {@code NU} oder {@code IS NU}. */
    private static boolean opensNumber(List<Unit> units, int i) {
        int at = i < units.size() && units.get(i).cls() == LineBreakClass.IS ? i + 1 : i;
        return at < units.size() && units.get(at).cls() == LineBreakClass.NU;
    }

    private static boolean isAksaraRule(List<Unit> units, int k, Unit left, Unit right) {
        LineBreakClass l = left.cls();
        LineBreakClass r = right.cls();
        boolean lAksara = l == LineBreakClass.AK || l == LineBreakClass.AS || left.baseCp() == DOTTED_CIRCLE;
        boolean rAksara = r == LineBreakClass.AK || r == LineBreakClass.AS || right.baseCp() == DOTTED_CIRCLE;
        boolean rAkOrCircle = r == LineBreakClass.AK || right.baseCp() == DOTTED_CIRCLE;
        if (l == LineBreakClass.AP && rAksara) {
            return true;
        }
        if (lAksara && (r == LineBreakClass.VF || r == LineBreakClass.VI)) {
            return true;
        }
        if (l == LineBreakClass.VI && rAkOrCircle && k - 1 > 0) {
            Unit before = units.get(k - 2);
            if (before.cls() == LineBreakClass.AK || before.cls() == LineBreakClass.AS
                    || before.baseCp() == DOTTED_CIRCLE) {
                return true;
            }
        }
        if (lAksara && rAksara && k + 1 < units.size() && units.get(k + 1).cls() == LineBreakClass.VF) {
            return true;
        }
        return false;
    }

    /**
     * Liefert alle Umbruchmöglichkeiten als UTF-16-Offsets (ohne {@code 0}, inklusive Textende).
     *
     * @param text Eingabetext
     * @return aufsteigende Offsets, an denen vor dem Zeichen umgebrochen werden darf (oder muss)
     */
    public static List<Integer> breakOpportunities(String text) {
        Objects.requireNonNull(text, "text");
        int[] cps = text.codePoints().toArray();
        BreakKind[] kinds = classify(cps);
        List<Integer> out = new ArrayList<>();
        int offset = 0;
        for (int i = 0; i <= cps.length; i++) {
            if (i > 0 && kinds[i] != BreakKind.PROHIBITED) {
                out.add(offset);
            }
            if (i < cps.length) {
                offset += Character.charCount(cps[i]);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Teilt den Text an allen Umbruchmöglichkeiten in unteilbare Segmente.
     *
     * @param text Eingabetext
     * @return Segmente, deren Verkettung {@code text} ergibt
     */
    public static List<String> segments(String text) {
        List<String> out = new ArrayList<>();
        int prev = 0;
        for (int offset : breakOpportunities(text)) {
            out.add(text.substring(prev, offset));
            prev = offset;
        }
        return List.copyOf(out);
    }

    /**
     * Bricht Text gierig an UAX-#14-Möglichkeiten um; nachlaufende Leerzeichen zählen nicht zur Breite
     * (Hanging Space) und zwingende Umbrüche beenden die Zeile.
     *
     * @param text     Eingabetext
     * @param maxWidth maximale Zeilenbreite (&gt; 0)
     * @param measure  Breite eines Textstücks
     * @return Zeilen (ohne die zwingenden Zeilenendezeichen am Ende jeder Zeile abzuschneiden)
     */
    public static List<String> wrap(String text, double maxWidth, ToDoubleFunction<String> measure) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(measure, "measure");
        int[] cps = text.codePoints().toArray();
        BreakKind[] kinds = classify(cps);
        List<String> lines = new ArrayList<>();
        int lineStart = 0;
        int lastFit = -1;
        int offset = 0;
        int[] offsets = new int[cps.length + 1];
        for (int i = 0; i < cps.length; i++) {
            offsets[i + 1] = offsets[i] + Character.charCount(cps[i]);
        }
        for (int i = 1; i <= cps.length; i++) {
            offset = offsets[i];
            if (kinds[i] == BreakKind.PROHIBITED) {
                continue;
            }
            String candidate = text.substring(lineStart, offset);
            double width = measure.applyAsDouble(stripTrailingSpaces(candidate));
            if (width <= maxWidth || lastFit < 0) {
                if (kinds[i] == BreakKind.MANDATORY && offset < text.length()) {
                    lines.add(text.substring(lineStart, offset));
                    lineStart = offset;
                    lastFit = -1;
                } else {
                    lastFit = offset;
                }
            } else {
                lines.add(text.substring(lineStart, lastFit));
                lineStart = lastFit;
                lastFit = -1;
                i--;
            }
        }
        if (lineStart < text.length()) {
            lines.add(text.substring(lineStart));
        }
        return List.copyOf(lines);
    }

    private static String stripTrailingSpaces(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\n' || s.charAt(end - 1) == '\r')) {
            end--;
        }
        return s.substring(0, end);
    }
}
