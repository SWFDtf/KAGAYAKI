package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SafeDeleteAction} ({@code #5278}). */
class SafeDeleteActionTest {

    private static final String STORY = "/p/story.vjava";
    private static final String OTHER = "/p/other.vjava";

    private static final String STORY_TEXT = """
            define eva = Character("Eva", color="#ffffff")

            label start:
                eva "Hallo"
                menu:
                    "a" -> jump kapitel
                    "b":
                        call kapitel
                jump ende

            label kapitel:
                eva "Kapitel"
                return

            label ende:
                return

            label verwaist:
                eva "niemand kommt hierher"
                return
            """;

    private static final String OTHER_TEXT = """
            label extern:
                jump kapitel
                preload chapter "kapitel"

            screen nav():
                textbutton "Los" action Jump("kapitel")
            """;

    private static AnalysisDatabase workspace() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(STORY, STORY_TEXT);
        db.setFileText(OTHER, OTHER_TEXT);
        return db;
    }

    @Test
    void deletingAUsedLabelListsAllUsagesAndAborts() {
        AnalysisDatabase db = workspace();
        SafeDeleteAction.Result r = new SafeDeleteAction(db).safeDelete(STORY, STORY_TEXT.indexOf("label kapitel")
                + "label ".length());
        assertFalse(r.deleted());
        assertNull(r.edit());
        assertTrue(r.message().contains("kapitel"), r.message());
        List<String> found = r.usages().stream()
                .map(u -> u.file() + ":" + u.line() + ":" + u.preview()).toList();
        assertEquals(List.of(
                "/p/other.vjava:2:jump kapitel",
                "/p/other.vjava:3:preload chapter \"kapitel\"",
                "/p/other.vjava:6:textbutton \"Los\" action Jump(\"kapitel\")",
                "/p/story.vjava:6:\"a\" -> jump kapitel",
                "/p/story.vjava:8:call kapitel"), found.stream().sorted().toList());
        assertTrue(r.usages().stream().allMatch(u -> u.column() >= 1), r.usages().toString());
        // das Dokument bleibt unverändert, weil nichts angewendet wird
        assertEquals(STORY_TEXT, db.fileText(STORY));
    }

    @Test
    void usagesAreAlsoReportedWhenTheCursorIsOnAReference() {
        SafeDeleteAction.Result r = new SafeDeleteAction(workspace()).safeDelete(STORY,
                STORY_TEXT.indexOf("jump ende") + "jump ".length());
        assertFalse(r.deleted());
        assertEquals(1, r.usages().size(), r.usages().toString());
        assertEquals(9, r.usages().get(0).line());
    }

    @Test
    void deletingAnUnusedLabelRemovesItsWholeBlock() {
        AnalysisDatabase db = workspace();
        SafeDeleteAction.Result r = new SafeDeleteAction(db).safeDelete(STORY,
                STORY_TEXT.indexOf("label verwaist") + "label ".length());
        assertTrue(r.deleted(), r.message());
        assertTrue(r.usages().isEmpty());
        String after = LspWorkspaceEdit.apply(STORY_TEXT, r.edit().changes().get(STORY));
        assertFalse(after.contains("verwaist"), after);
        assertTrue(after.endsWith("label ende:\n    return\n"), after);
        db.setFileText(STORY, after);
        assertEquals(List.of(), db.diagnostics(STORY));
    }

    @Test
    void functionsRecordsAndImportedNamesAreCheckedAcrossFiles() {
        AnalysisDatabase db = new AnalysisDatabase();
        String lib = """
                module lib

                /// Wird nie benutzt.
                pub def unused(x: Int) -> Int = x + 1

                pub def used(x: Int) -> Int = x * 2

                pub record Vec(x: Int, y: Int)

                pub def recursive(n: Int) -> Int = if n <= 0 then 0 else recursive(n - 1)
                """;
        String main = """
                module main
                from lib import used, Vec
                export used

                def make(v: Vec) -> Int = 1
                """;
        db.setFileText("/p/lib.vjava", lib);
        db.setFileText("/p/main.vjava", main);
        SafeDeleteAction safe = new SafeDeleteAction(db);

        SafeDeleteAction.Result usedFn = safe.safeDelete("/p/lib.vjava", lib.indexOf("def used") + 4);
        assertFalse(usedFn.deleted());
        assertEquals(2, usedFn.usages().size(), usedFn.usages().toString()); // Import und export

        SafeDeleteAction.Result record = safe.safeDelete("/p/lib.vjava", lib.indexOf("record Vec") + 7);
        assertFalse(record.deleted());
        assertTrue(record.usages().stream().anyMatch(u -> u.preview().contains("v: Vec")), record.usages()
                .toString());

        SafeDeleteAction.Result unused = safe.safeDelete("/p/lib.vjava", lib.indexOf("def unused") + 4);
        assertTrue(unused.deleted(), unused.message());
        String after = LspWorkspaceEdit.apply(lib, unused.edit().changes().get("/p/lib.vjava"));
        assertFalse(after.contains("unused"), after);
        assertFalse(after.contains("Wird nie benutzt"), "Doku-Kommentar wandert mit: " + after);

        SafeDeleteAction.Result recursive = safe.safeDelete("/p/lib.vjava", lib.indexOf("def recursive") + 4);
        assertTrue(recursive.deleted(), "Rekursion zählt nicht als Verwendung: " + recursive.message());
    }

    @Test
    void localNamesWithTheSameNameAreNotUsages() {
        AnalysisDatabase db = new AnalysisDatabase();
        String text = "define bonus = 5\ndef other(bonus: Int) -> Int = bonus + 1\n";
        db.setFileText("/p/a.vjava", text);
        SafeDeleteAction.Result r = new SafeDeleteAction(db).safeDelete("/p/a.vjava", text.indexOf("bonus"));
        assertTrue(r.deleted(), r.message() + r.usages());
    }

    @Test
    void commandLinesAndInterpolationsCountAsUsagesOfCharactersAndVariables() {
        String text = "define eva = Character(\"Eva\", color=\"#ffffff\")\n"
                + "define bob = Character(\"Bob\", color=\"#000000\")\ndefault punkte = 0\n"
                + "label start:\n    show eva\n    bob \"Punkte: [punkte]\"\n";
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/a.vjava", text);
        SafeDeleteAction safe = new SafeDeleteAction(db);
        SafeDeleteAction.Result shown = safe.safeDelete("/p/a.vjava", text.indexOf("eva ="));
        assertFalse(shown.deleted());
        assertEquals("show eva", shown.usages().get(0).preview());
        assertFalse(safe.safeDelete("/p/a.vjava", text.indexOf("bob =")).deleted());
        assertFalse(safe.safeDelete("/p/a.vjava", text.indexOf("punkte =")).deleted());
    }

    @Test
    void cursorOutsideAnySymbolDoesNothing() {
        SafeDeleteAction.Result r = new SafeDeleteAction(workspace()).safeDelete(STORY, 1);
        assertFalse(r.deleted());
        assertNull(r.edit());
    }
}
