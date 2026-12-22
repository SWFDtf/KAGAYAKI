package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Faltbereiche und Auswahlbereiche ({@code #5256}): {@code textDocument/foldingRange} und
 * {@code textDocument/selectionRange} über dem verlustfreien CST.
 *
 * <p>Faltbereiche entstehen aus jedem mehrzeiligen {@code Block}-Knoten (von der Kopfzeile bis zur letzten Zeile des
 * Blocks), aus mehrzeiligen Java-Blöcken und Strings, aus aufeinanderfolgenden Kommentarzeilen ({@code comment})
 * und aus zusammenhängenden {@code import}-/{@code from … import}-Folgen ({@code imports}).</p>
 *
 * <p>Auswahlbereiche folgen exakt der CST-Elternkette: Der innerste Bereich ist das Token am Cursor, jeder weitere
 * Bereich der nächste Vorfahre bis zur Wurzel. Führende und folgende Leerzeichen und Zeilenumbrüche eines Knotens
 * zählen nicht zum Bereich; Vorfahren mit identischem Bereich werden zu einem Schritt zusammengefasst.</p>
 */
final class StructureRangeProvider {

    /** Art-Bezeichner für Kommentar-Faltung. */
    static final String KIND_COMMENT = "comment";
    /** Art-Bezeichner für Import-Faltung. */
    static final String KIND_IMPORTS = "imports";
    /** Art-Bezeichner für sonstige Bereiche (Blöcke, Java-Blöcke). */
    static final String KIND_REGION = "region";

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analysedatenbank
     */
    StructureRangeProvider(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert die Faltbereiche eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return Array von {@code FoldingRange} (nach Startzeile sortiert)
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonArray foldingRanges(String uri) {
        String text = textOf(uri);
        VJavaSyntaxTree tree = db.parse(uri).syntax();
        LspTextLines lines = new LspTextLines(text);
        List<SyntaxToken> sig = VJavaReferences.significant(tree);
        Set<String> seen = new LinkedHashSet<>();
        List<int[]> ranges = new ArrayList<>();
        List<String> kinds = new ArrayList<>();

        for (SyntaxNode n : tree.root().descendants()) {
            if (n.kind() == VJavaSyntaxKind.BLOCK) {
                int[] span = significantSpan(n);
                if (span == null) {
                    continue;
                }
                int index = indexAtOrAfter(sig, span[0]);
                int header = index > 0 ? lines.lineOf(sig.get(index - 1).offset()) : lines.lineOf(span[0]);
                add(ranges, kinds, seen, header, lines.lineOf(span[1] - 1), KIND_REGION);
            }
        }
        for (SyntaxToken t : sig) {
            if (t.kind() == VJavaSyntaxKind.JAVA_BLOCK || t.kind() == VJavaSyntaxKind.STRING) {
                add(ranges, kinds, seen, lines.lineOf(t.offset()), lines.lineOf(t.endOffset() - 1), KIND_REGION);
            }
        }
        collectComments(tree, lines, ranges, kinds, seen);
        collectImports(tree, lines, ranges, kinds, seen);

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ranges.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> ranges.get(a)[0] != ranges.get(b)[0]
                ? Integer.compare(ranges.get(a)[0], ranges.get(b)[0])
                : Integer.compare(ranges.get(b)[1], ranges.get(a)[1]));
        JsonArray out = new JsonArray();
        for (int i : order) {
            JsonObject o = new JsonObject();
            o.addProperty("startLine", ranges.get(i)[0]);
            o.addProperty("endLine", ranges.get(i)[1]);
            if (!KIND_REGION.equals(kinds.get(i))) {
                o.addProperty("kind", kinds.get(i));
            }
            out.add(o);
        }
        return out;
    }

    /**
     * Liefert für jede Position die verschachtelten Auswahlbereiche.
     *
     * @param uri       Dokument-URI
     * @param positions Array von LSP-Positionen
     * @return Array von {@code SelectionRange}, parallel zu {@code positions}
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonArray selectionRanges(String uri, JsonArray positions) {
        String text = textOf(uri);
        VJavaSyntaxTree tree = db.parse(uri).syntax();
        LspTextLines lines = new LspTextLines(text);
        JsonArray out = new JsonArray();
        for (int i = 0; i < positions.size(); i++) {
            JsonObject p = positions.get(i).getAsJsonObject();
            int offset = LspPositions.offset(text, p.get("line").getAsInt(), p.get("character").getAsInt());
            out.add(selectionAt(tree, lines, offset));
        }
        return out;
    }

    /**
     * Liefert die Kette der Auswahlbereiche (innen nach außen) als Offset-Paare. Dient auch Tests als Vergleich.
     *
     * @param tree   CST
     * @param offset Cursor-Offset
     * @return Bereiche {@code [start, end)}, jeder umschließt den vorigen echt
     */
    static List<int[]> chain(VJavaSyntaxTree tree, int offset) {
        List<int[]> out = new ArrayList<>();
        SyntaxToken token = tokenFor(tree, offset);
        SyntaxNode start = tree.root();
        if (token != null) {
            if (!token.kind().isTrivia() && token.endOffset() > token.offset()) {
                out.add(new int[]{token.offset(), token.endOffset()});
            }
            start = token.parent();
        }
        for (SyntaxNode n = start; n != null; n = n.parent()) {
            int[] span = significantSpan(n);
            if (span == null) {
                continue;
            }
            int[] last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last == null || span[0] != last[0] || span[1] != last[1]) {
                out.add(span);
            }
        }
        return out;
    }

    // =================================================================================================================
    // Auswahl
    // =================================================================================================================

    private static JsonObject selectionAt(VJavaSyntaxTree tree, LspTextLines lines, int offset) {
        List<int[]> chain = chain(tree, offset);
        if (chain.isEmpty()) {
            JsonObject empty = new JsonObject();
            empty.add("range", lines.range(offset, offset));
            return empty;
        }
        JsonObject parent = null;
        for (int i = chain.size() - 1; i >= 0; i--) {
            JsonObject sel = new JsonObject();
            sel.add("range", lines.range(chain.get(i)[0], chain.get(i)[1]));
            if (parent != null) {
                sel.add("parent", parent);
            }
            parent = sel;
        }
        return parent;
    }

    private static SyntaxToken tokenFor(VJavaSyntaxTree tree, int offset) {
        SyntaxToken t = tree.root().tokenAt(offset);
        if ((t == null || t.kind().isTrivia() || !isWord(t, offset)) && offset > 0) {
            SyntaxToken before = tree.root().tokenAt(offset - 1);
            if (before != null && !before.kind().isTrivia() && before.endOffset() == offset
                    && (t == null || t.kind().isTrivia())) {
                return before;
            }
        }
        return t;
    }

    private static boolean isWord(SyntaxToken t, int offset) {
        return offset >= t.offset() && offset < t.endOffset();
    }

    /** Bereich vom ersten bis zum letzten nicht-trivialen Token eines Knotens, {@code null} wenn leer. */
    private static int[] significantSpan(SyntaxNode n) {
        int start = -1;
        int end = -1;
        for (SyntaxToken t : n.tokens()) {
            if (t.kind().isTrivia() || t.text().isEmpty()) {
                continue;
            }
            if (start < 0) {
                start = t.offset();
            }
            end = t.endOffset();
        }
        return start < 0 ? null : new int[]{start, end};
    }

    // =================================================================================================================
    // Falten
    // =================================================================================================================

    private static void add(List<int[]> ranges, List<String> kinds, Set<String> seen, int start, int end,
                            String kind) {
        if (end > start && seen.add(start + ":" + end + ":" + kind)) {
            ranges.add(new int[]{start, end});
            kinds.add(kind);
        }
    }

    /** Aufeinanderfolgende Zeilen, die nur aus einem Kommentar bestehen, werden ab zwei Zeilen faltbar. */
    private static void collectComments(VJavaSyntaxTree tree, LspTextLines lines, List<int[]> ranges,
                                        List<String> kinds, Set<String> seen) {
        int runStart = -1;
        int runEnd = -1;
        for (SyntaxToken t : tree.root().tokens()) {
            if (t.kind() != VJavaSyntaxKind.COMMENT) {
                continue;
            }
            int line = lines.lineOf(t.offset());
            boolean ownLine = lines.lineText(line).substring(0, lines.columnOf(t.offset())).isBlank();
            if (!ownLine) {
                continue;
            }
            if (runStart >= 0 && line == runEnd + 1) {
                runEnd = line;
            } else {
                add(ranges, kinds, seen, runStart, runEnd, KIND_COMMENT);
                runStart = line;
                runEnd = line;
            }
        }
        if (runStart >= 0) {
            add(ranges, kinds, seen, runStart, runEnd, KIND_COMMENT);
        }
    }

    /** Zusammenhängende Import-Anweisungen (nur durch Leerzeilen und Kommentare getrennt) ab zwei Zeilen. */
    private static void collectImports(VJavaSyntaxTree tree, LspTextLines lines, List<int[]> ranges,
                                       List<String> kinds, Set<String> seen) {
        int runStart = -1;
        int runEnd = -1;
        for (SyntaxNode n : tree.root().childNodes()) {
            boolean imp = n.kind() == VJavaSyntaxKind.IMPORT_DECL || n.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL;
            int[] span = significantSpan(n);
            if (span == null) {
                continue;
            }
            if (imp) {
                int first = lines.lineOf(span[0]);
                if (runStart < 0) {
                    runStart = first;
                }
                runEnd = lines.lineOf(span[1] - 1);
            } else {
                add(ranges, kinds, seen, runStart, runEnd, KIND_IMPORTS);
                runStart = -1;
                runEnd = -1;
            }
        }
        add(ranges, kinds, seen, runStart, runEnd, KIND_IMPORTS);
    }

    private static int indexAtOrAfter(List<SyntaxToken> sig, int offset) {
        int lo = 0;
        int hi = sig.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (sig.get(mid).offset() < offset) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private String textOf(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        return text;
    }
}
