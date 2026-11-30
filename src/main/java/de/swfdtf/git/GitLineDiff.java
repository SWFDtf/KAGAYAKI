package de.swfdtf.git;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Zeilenbasierter Myers-Diff (O(ND)) und diff3-Drei-Wege-Merge für Blob-Inhalte des Pure-Java-Git-Kerns
 * ({@code #1226}).
 *
 * <p>Zeilen werden inklusive Zeilenende geführt und byteerhaltend über ISO-8859-1 dekodiert, so dass
 * {@link #join(List)} den Originalinhalt bytegenau wiederherstellt.</p>
 */
public final class GitLineDiff {

    /** Standard-Konfliktmarker-Beschriftung der eigenen Seite. */
    public static final String OURS_LABEL = "ours";
    /** Standard-Konfliktmarker-Beschriftung der fremden Seite. */
    public static final String THEIRS_LABEL = "theirs";

    /**
     * Ein zusammenhängender Änderungsbereich {@code a[aStart, aEnd) → b[bStart, bEnd)}.
     *
     * @param aStart erster betroffener Index in der alten Folge
     * @param aEnd   exklusives Ende in der alten Folge
     * @param bStart erster betroffener Index in der neuen Folge
     * @param bEnd   exklusives Ende in der neuen Folge
     */
    public record Edit(int aStart, int aEnd, int bStart, int bEnd) {
    }

    /**
     * Ergebnis eines Drei-Wege-Merges.
     *
     * @param lines     zusammengeführte Zeilen (bei Konflikten inklusive Konfliktmarkern)
     * @param conflicts Anzahl der Konfliktbereiche
     */
    public record MergeText(List<String> lines, int conflicts) {

        /**
         * Kopiert die Zeilenliste unveränderlich.
         */
        public MergeText {
            lines = List.copyOf(lines);
        }

        /**
         * Liefert das zusammengeführte Ergebnis als Bytes.
         *
         * @return zusammengeführter Inhalt
         */
        public byte[] toBytes() {
            return join(lines);
        }
    }

    private GitLineDiff() {
    }

    /**
     * Zerlegt Bytes in Zeilen inklusive {@code '\n'}-Terminator (letzte Zeile ggf. ohne).
     *
     * @param data Bytes
     * @return Zeilenliste
     */
    public static List<String> splitLines(byte[] data) {
        Objects.requireNonNull(data, "data");
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < data.length; i++) {
            if (data[i] == '\n') {
                lines.add(new String(data, start, i + 1 - start, StandardCharsets.ISO_8859_1));
                start = i + 1;
            }
        }
        if (start < data.length) {
            lines.add(new String(data, start, data.length - start, StandardCharsets.ISO_8859_1));
        }
        return lines;
    }

    /**
     * Fügt Zeilen bytegenau wieder zusammen.
     *
     * @param lines Zeilen aus {@link #splitLines(byte[])}
     * @return Bytes
     */
    public static byte[] join(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line);
        }
        return sb.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    /**
     * Berechnet ein minimales Edit-Skript nach Myers.
     *
     * @param a alte Zeilen
     * @param b neue Zeilen
     * @return Änderungsbereiche in aufsteigender Reihenfolge
     */
    public static List<Edit> diff(List<String> a, List<String> b) {
        int[] matchA = matchLines(a, b);
        List<Edit> edits = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.size() || j < b.size()) {
            if (i < a.size() && matchA[i] == j) {
                i++;
                j++;
                continue;
            }
            int i2 = i;
            while (i2 < a.size() && matchA[i2] < 0) {
                i2++;
            }
            int j2 = i2 < a.size() ? matchA[i2] : b.size();
            edits.add(new Edit(i, i2, j, j2));
            i = i2;
            j = j2;
        }
        return edits;
    }

    /**
     * Formatiert einen Unified-Diff (3 Kontextzeilen) ohne Dateikopf.
     *
     * @param a alte Zeilen
     * @param b neue Zeilen
     * @return Unified-Diff-Hunks
     */
    public static String unified(List<String> a, List<String> b) {
        List<Edit> edits = diff(a, b);
        StringBuilder sb = new StringBuilder();
        int context = 3;
        int idx = 0;
        while (idx < edits.size()) {
            int last = idx;
            while (last + 1 < edits.size() && edits.get(last + 1).aStart() - edits.get(last).aEnd() <= 2 * context) {
                last++;
            }
            Edit first = edits.get(idx);
            Edit end = edits.get(last);
            int aFrom = Math.max(0, first.aStart() - context);
            int bFrom = Math.max(0, first.bStart() - context);
            int aTo = Math.min(a.size(), end.aEnd() + context);
            int bTo = Math.min(b.size(), end.bEnd() + context);
            sb.append("@@ -").append(aFrom + 1).append(',').append(aTo - aFrom)
                    .append(" +").append(bFrom + 1).append(',').append(bTo - bFrom).append(" @@\n");
            int ai = aFrom;
            for (int e = idx; e <= last; e++) {
                Edit edit = edits.get(e);
                while (ai < edit.aStart()) {
                    appendLine(sb, ' ', a.get(ai++));
                }
                for (int k = edit.aStart(); k < edit.aEnd(); k++) {
                    appendLine(sb, '-', a.get(k));
                }
                for (int k = edit.bStart(); k < edit.bEnd(); k++) {
                    appendLine(sb, '+', b.get(k));
                }
                ai = edit.aEnd();
            }
            while (ai < aTo) {
                appendLine(sb, ' ', a.get(ai++));
            }
            idx = last + 1;
        }
        return sb.toString();
    }

    /**
     * Drei-Wege-Merge nach dem diff3-Verfahren mit Standard-Beschriftungen.
     *
     * @param base   gemeinsame Basis
     * @param ours   eigene Seite
     * @param theirs fremde Seite
     * @return Merge-Ergebnis
     */
    public static MergeText merge3(List<String> base, List<String> ours, List<String> theirs) {
        return merge3(base, ours, theirs, OURS_LABEL, THEIRS_LABEL);
    }

    /**
     * Drei-Wege-Merge nach dem diff3-Verfahren: unverändert-stabile Zeilen werden übernommen, einseitige
     * Änderungen gewinnen, beidseitig unterschiedliche Änderungen erzeugen Konfliktmarker.
     *
     * @param base        gemeinsame Basis
     * @param ours        eigene Seite
     * @param theirs      fremde Seite
     * @param oursLabel   Beschriftung hinter {@code <<<<<<<}
     * @param theirsLabel Beschriftung hinter {@code >>>>>>>}
     * @return Merge-Ergebnis
     */
    public static MergeText merge3(List<String> base, List<String> ours, List<String> theirs,
                                   String oursLabel, String theirsLabel) {
        int[] mo = matchLines(base, ours);
        int[] mt = matchLines(base, theirs);
        List<String> out = new ArrayList<>();
        int conflicts = 0;
        int i = 0;
        int j = 0;
        int k = 0;
        int nb = base.size();
        while (i < nb || j < ours.size() || k < theirs.size()) {
            if (i < nb && mo[i] == j && mt[i] == k) {
                out.add(base.get(i));
                i++;
                j++;
                k++;
                continue;
            }
            int i2 = i;
            while (i2 < nb && (mo[i2] < 0 || mt[i2] < 0)) {
                i2++;
            }
            int j2 = i2 < nb ? mo[i2] : ours.size();
            int k2 = i2 < nb ? mt[i2] : theirs.size();
            List<String> b = base.subList(i, i2);
            List<String> o = ours.subList(j, j2);
            List<String> t = theirs.subList(k, k2);
            if (o.equals(b)) {
                out.addAll(t);
            } else if (t.equals(b) || o.equals(t)) {
                out.addAll(o);
            } else {
                conflicts++;
                out.add("<<<<<<< " + oursLabel + "\n");
                addTerminated(out, o);
                out.add("=======\n");
                addTerminated(out, t);
                out.add(">>>>>>> " + theirsLabel + "\n");
            }
            i = i2;
            j = j2;
            k = k2;
        }
        return new MergeText(out, conflicts);
    }

    private static void addTerminated(List<String> out, List<String> lines) {
        for (String line : lines) {
            out.add(line.endsWith("\n") ? line : line + "\n");
        }
    }

    private static void appendLine(StringBuilder sb, char prefix, String line) {
        sb.append(prefix).append(line);
        if (!line.endsWith("\n")) {
            sb.append("\n\\ No newline at end of file\n");
        }
    }

    /**
     * Liefert für jede Zeile aus {@code a} den Index der zugeordneten Zeile in {@code b} oder {@code -1}
     * (Myers-LCS, monoton steigend).
     */
    private static int[] matchLines(List<String> a, List<String> b) {
        Map<String, Integer> ids = new HashMap<>();
        int[] x = new int[a.size()];
        int[] y = new int[b.size()];
        for (int i = 0; i < x.length; i++) {
            x[i] = ids.computeIfAbsent(a.get(i), s -> ids.size());
        }
        for (int i = 0; i < y.length; i++) {
            y[i] = ids.computeIfAbsent(b.get(i), s -> ids.size());
        }
        int[] match = new int[x.length];
        Arrays.fill(match, -1);
        int n = x.length;
        int m = y.length;
        int max = n + m;
        int offset = max + 1;
        int[] v = new int[2 * max + 3];
        List<int[]> trace = new ArrayList<>();
        int finalD = -1;
        outer:
        for (int d = 0; d <= max; d++) {
            trace.add(v.clone());
            for (int kk = -d; kk <= d; kk += 2) {
                int xi;
                if (kk == -d || (kk != d && v[offset + kk - 1] < v[offset + kk + 1])) {
                    xi = v[offset + kk + 1];
                } else {
                    xi = v[offset + kk - 1] + 1;
                }
                int yi = xi - kk;
                while (xi < n && yi < m && x[xi] == y[yi]) {
                    xi++;
                    yi++;
                }
                v[offset + kk] = xi;
                if (xi >= n && yi >= m) {
                    finalD = d;
                    break outer;
                }
            }
        }
        int xi = n;
        int yi = m;
        for (int d = finalD; d >= 0; d--) {
            int[] vd = trace.get(d);
            int kk = xi - yi;
            int prevK;
            if (d == 0) {
                prevK = kk;
            } else if (kk == -d || (kk != d && vd[offset + kk - 1] < vd[offset + kk + 1])) {
                prevK = kk + 1;
            } else {
                prevK = kk - 1;
            }
            int prevX = d == 0 ? 0 : vd[offset + prevK];
            int prevY = prevX - prevK;
            while (xi > prevX && yi > prevY) {
                xi--;
                yi--;
                match[xi] = yi;
            }
            xi = prevX;
            yi = prevY;
        }
        return match;
    }
}
