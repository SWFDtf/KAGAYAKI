package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5257}: Schreibzugriffe werden als {@code Write}, Lesezugriffe als {@code Read} gemeldet;
 * gepaarte Dialog-Tags lassen sich synchron editieren.
 */
class OccurrenceHighlighterTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final String TEXT = """
            def count(n: Int) -> Int:
                let total = 0
                total = total + n
                return total
            def other() -> Int:
                let total = 5
                return total
            label start:
                "Das ist {b}fett{/b} und {i}{b}beides{/b}{/i}."
            """;

    private AnalysisDatabase db;
    private OccurrenceHighlighter highlighter;
    private LspTextLines lines;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        highlighter = new OccurrenceHighlighter(db);
        db.setFileText(URI, TEXT);
        lines = new LspTextLines(TEXT);
    }

    /** Formatiert Treffer als {@code kind@zeile:spalte}, nach Position sortiert. */
    private List<String> shown(JsonArray highlights) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : highlights) {
            JsonObject h = e.getAsJsonObject();
            JsonObject start = h.getAsJsonObject("range").getAsJsonObject("start");
            out.add(h.get("kind").getAsInt() + "@" + start.get("line").getAsInt() + ":"
                    + start.get("character").getAsInt());
        }
        return out;
    }

    private JsonArray at(String needle, int occurrence) {
        int index = -1;
        for (int i = 0; i <= occurrence; i++) {
            index = TEXT.indexOf(needle, index + 1);
        }
        return highlighter.highlights(URI, lines.lineOf(index), lines.columnOf(index));
    }

    @Test
    void writesAreReportedAsWriteAndReadsAsRead() {
        // Zeile 1: let total = 0 (Write), Zeile 2: total = ... (Write) und ... + n (Read), Zeile 3: return total (Read)
        assertEquals(List.of("3@1:8", "3@2:4", "2@2:12", "2@3:11"), shown(at("total", 0)));
    }

    @Test
    void sameResultFromEveryOccurrenceOfTheVariable() {
        List<String> expected = shown(at("total", 0));
        assertEquals(expected, shown(at("total", 1)));
        assertEquals(expected, shown(at("total", 2)));
        assertEquals(expected, shown(at("total", 3)));
    }

    @Test
    void parametersAreWrittenOnDeclarationAndReadOnUse() {
        assertEquals(List.of("3@0:10", "2@2:20"), shown(at("n: Int", 0)));
    }

    @Test
    void sameNameInAnotherFunctionIsNotMixedIn() {
        List<String> other = shown(at("total = 5", 0));
        assertEquals(List.of("3@5:8", "2@6:11"), other);
    }

    @Test
    void functionDeclarationIsTextAndCallsAreRead() {
        db.setFileText(URI, "def f() -> Int = 1\ndef g() -> Int = f()\n");
        lines = new LspTextLines(db.fileText(URI));
        JsonArray h = highlighter.highlights(URI, 0, 5);
        assertEquals(List.of("1@0:4", "2@1:17"), shown(h));
    }

    @Test
    void nothingIsHighlightedOnKeywordsAndWhitespace() {
        assertTrue(highlighter.highlights(URI, 0, 1).isEmpty(), "def");
        assertTrue(highlighter.highlights(URI, 1, 1).isEmpty(), "Einrückung");
    }

    @Test
    void linkedEditingPairsOpeningAndClosingTag() {
        int open = TEXT.indexOf("{b}fett") + 1;
        JsonObject r = highlighter.linkedEditingRanges(URI, lines.lineOf(open), lines.columnOf(open))
                .getAsJsonObject();
        assertEquals("[A-Za-z_][A-Za-z0-9_]*", r.get("wordPattern").getAsString());
        JsonArray ranges = r.getAsJsonArray("ranges");
        assertEquals(2, ranges.size());
        assertEquals("b", text(ranges.get(0).getAsJsonObject()));
        assertEquals("b", text(ranges.get(1).getAsJsonObject()));
        assertEquals(TEXT.indexOf("{b}fett") + 1, offset(ranges.get(0).getAsJsonObject().getAsJsonObject("start")));
        assertEquals(TEXT.indexOf("{/b} und") + 2, offset(ranges.get(1).getAsJsonObject().getAsJsonObject("start")));
        // vom schließenden Tag aus entsteht dasselbe Paar
        int close = TEXT.indexOf("{/b} und") + 2;
        JsonObject back = highlighter.linkedEditingRanges(URI, lines.lineOf(close), lines.columnOf(close + 1))
                .getAsJsonObject();
        assertEquals(ranges, back.getAsJsonArray("ranges"));
    }

    @Test
    void nestedTagsOfTheSameNameArePairedCorrectly() {
        int inner = TEXT.indexOf("{i}{b}") + 4;
        JsonArray ranges = highlighter.linkedEditingRanges(URI, lines.lineOf(inner), lines.columnOf(inner))
                .getAsJsonObject().getAsJsonArray("ranges");
        assertEquals(inner, offset(ranges.get(0).getAsJsonObject().getAsJsonObject("start")));
        assertEquals(TEXT.indexOf("{/b}{/i}") + 2,
                offset(ranges.get(1).getAsJsonObject().getAsJsonObject("start")));
        // das äußere {i} gehört zu {/i}
        int outer = TEXT.indexOf("{i}") + 1;
        JsonArray outerRanges = highlighter.linkedEditingRanges(URI, lines.lineOf(outer), lines.columnOf(outer))
                .getAsJsonObject().getAsJsonArray("ranges");
        assertEquals("i", text(outerRanges.get(1).getAsJsonObject()));
        assertEquals(TEXT.indexOf("{/i}") + 2,
                offset(outerRanges.get(1).getAsJsonObject().getAsJsonObject("start")));
    }

    @Test
    void linkedEditingIsNullOutsideTagNamesAndForUnclosedTags() {
        int text = TEXT.indexOf("fett");
        assertTrue(highlighter.linkedEditingRanges(URI, lines.lineOf(text), lines.columnOf(text)).isJsonNull());
        db.setFileText(URI, "label a:\n    \"offen {b}nie zu\"\n");
        assertTrue(highlighter.linkedEditingRanges(URI, 1, 12).isJsonNull());
    }

    private String text(JsonObject range) {
        return TEXT.substring(offset(range.getAsJsonObject("start")), offset(range.getAsJsonObject("end")));
    }

    private int offset(JsonObject position) {
        return lines.lineStart(position.get("line").getAsInt()) + position.get("character").getAsInt();
    }
}
