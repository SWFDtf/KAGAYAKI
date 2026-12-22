package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxTree;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5256}: Wiederholtes Erweitern der Auswahl folgt exakt der CST-Elternkette; dazu
 * Faltbereiche für Blöcke, Kommentare und Imports.
 */
class StructureRangeProviderTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final String TEXT = """
            import a
            from b import c
            import d

            # eins
            # zwei
            # drei
            label start:
                "Hallo {b}Welt{/b}"
                if x > 1:
                    jump ende
                else:
                    jump start
            def count(n: Int) -> Int:
                let total = 0
                total = total + n
                return total
            """;

    private AnalysisDatabase db;
    private StructureRangeProvider provider;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        provider = new StructureRangeProvider(db);
        db.setFileText(URI, TEXT);
    }

    /** Liest die Kette einer SelectionRange von innen nach außen als Offset-Paare. */
    private static List<int[]> flatten(LspTextLines lines, JsonObject selection) {
        List<int[]> out = new ArrayList<>();
        for (JsonObject s = selection; s != null; s = s.has("parent") ? s.getAsJsonObject("parent") : null) {
            JsonObject r = s.getAsJsonObject("range");
            out.add(new int[]{offset(lines, r.getAsJsonObject("start")), offset(lines, r.getAsJsonObject("end"))});
        }
        return out;
    }

    private static int offset(LspTextLines lines, JsonObject position) {
        return lines.lineStart(position.get("line").getAsInt()) + position.get("character").getAsInt();
    }

    private JsonObject selectionAt(int offset) {
        LspTextLines lines = new LspTextLines(TEXT);
        JsonArray positions = new JsonArray();
        positions.add(NavigationService.position(lines.lineOf(offset), lines.columnOf(offset)));
        return provider.selectionRanges(URI, positions).get(0).getAsJsonObject();
    }

    @Test
    void repeatedExpansionFollowsTheCstParentChainExactly() {
        LspTextLines lines = new LspTextLines(TEXT);
        VJavaSyntaxTree tree = db.parse(URI).syntax();
        int checked = 0;
        for (int offset = 0; offset < TEXT.length(); offset++) {
            SyntaxToken token = tree.root().tokenAt(offset);
            if (token == null || token.kind().isTrivia()) {
                continue;
            }
            List<int[]> chain = flatten(lines, selectionAt(offset));
            // Erwartung unabhängig aus der Elternkette: Token, dann jeder Vorfahre mit neuem, getrimmtem Bereich.
            List<int[]> expected = new ArrayList<>();
            expected.add(new int[]{token.offset(), token.endOffset()});
            for (SyntaxNode a : withSelf(token.parent())) {
                int[] span = significant(a);
                int[] last = expected.get(expected.size() - 1);
                if (span != null && (span[0] != last[0] || span[1] != last[1])) {
                    expected.add(span);
                }
            }
            assertEquals(show(expected), show(chain), "Offset " + offset);
            for (int i = 1; i < chain.size(); i++) {
                assertTrue(chain.get(i)[0] <= chain.get(i - 1)[0] && chain.get(i)[1] >= chain.get(i - 1)[1],
                        "umschließt den vorigen Schritt");
                assertFalse(chain.get(i)[0] == chain.get(i - 1)[0] && chain.get(i)[1] == chain.get(i - 1)[1],
                        "keine Wiederholung desselben Bereichs");
            }
            assertEquals(0, chain.get(chain.size() - 1)[0], "letzter Schritt ist die ganze Datei");
            checked++;
        }
        assertTrue(checked > 100, "viele Positionen geprüft: " + checked);
    }

    @Test
    void expansionStepsOfAJumpTargetAreTokenStatementIfBlockDeclarationFile() {
        int offset = TEXT.indexOf("ende");
        List<int[]> chain = flatten(new LspTextLines(TEXT), selectionAt(offset + 1));
        List<String> texts = new ArrayList<>();
        for (int[] r : chain) {
            texts.add(TEXT.substring(r[0], r[1]));
        }
        assertEquals(6, texts.size(), texts.toString());
        assertEquals("ende", texts.get(0));
        assertEquals("jump ende", texts.get(1));
        assertTrue(texts.get(2).startsWith("if x > 1:") && texts.get(2).endsWith("jump start"), texts.get(2));
        assertTrue(texts.get(3).startsWith("\"Hallo") && texts.get(3).contains("else:"), texts.get(3));
        assertTrue(texts.get(4).startsWith("label start:"), texts.get(4));
        assertEquals(TEXT.strip(), texts.get(5));
    }

    @Test
    void cursorAtTheEndOfAWordSelectsThatWord() {
        int end = TEXT.indexOf("total = total") + "total".length();
        List<int[]> chain = flatten(new LspTextLines(TEXT), selectionAt(end));
        assertEquals("total", TEXT.substring(chain.get(0)[0], chain.get(0)[1]));
    }

    @Test
    void foldingCoversBlocksCommentsAndImports() {
        JsonArray ranges = provider.foldingRanges(URI);
        assertNotNull(find(ranges, 0, 2, "imports"), "Imports Zeilen 0 bis 2: " + ranges);
        assertNotNull(find(ranges, 4, 6, "comment"), "Kommentare Zeilen 4 bis 6: " + ranges);
        assertNotNull(find(ranges, 7, 12, null), "label-Block: " + ranges);
        assertNotNull(find(ranges, 9, 10, null), "if-Block: " + ranges);
        assertNotNull(find(ranges, 11, 12, null), "else-Block: " + ranges);
        assertNotNull(find(ranges, 13, 16, null), "Funktionsrumpf: " + ranges);
        for (int i = 0; i < ranges.size(); i++) {
            JsonObject r = ranges.get(i).getAsJsonObject();
            assertTrue(r.get("endLine").getAsInt() > r.get("startLine").getAsInt(), "nur mehrzeilige Bereiche");
        }
    }

    @Test
    void singleCommentLineAndSingleImportAreNotFolded() {
        db.setFileText(URI, "import a\n\n# nur eine\nlabel x:\n    jump y\n");
        JsonArray ranges = provider.foldingRanges(URI);
        for (int i = 0; i < ranges.size(); i++) {
            assertFalse(ranges.get(i).getAsJsonObject().has("kind"), ranges.toString());
        }
    }

    private static JsonObject find(JsonArray ranges, int start, int end, String kind) {
        for (int i = 0; i < ranges.size(); i++) {
            JsonObject r = ranges.get(i).getAsJsonObject();
            String k = r.has("kind") ? r.get("kind").getAsString() : null;
            if (r.get("startLine").getAsInt() == start && r.get("endLine").getAsInt() == end
                    && (kind == null ? k == null : kind.equals(k))) {
                return r;
            }
        }
        return null;
    }

    private static List<SyntaxNode> withSelf(SyntaxNode node) {
        List<SyntaxNode> out = new ArrayList<>();
        out.add(node);
        out.addAll(node.ancestors());
        return out;
    }

    /** Bereich vom ersten bis zum letzten nicht-trivialen Token. */
    private static int[] significant(SyntaxNode n) {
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

    private static String show(List<int[]> ranges) {
        StringBuilder sb = new StringBuilder();
        for (int[] r : ranges) {
            sb.append('[').append(r[0]).append(',').append(r[1]).append(')');
        }
        return sb.toString();
    }
}
