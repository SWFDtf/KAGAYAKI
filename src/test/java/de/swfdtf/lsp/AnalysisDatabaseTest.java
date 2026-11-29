package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaSyntaxTree;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5225}: Salsa-artige Analyse-Datenbank — die Änderung eines Funktionsrumpfs invalidiert
 * laut Query-Trace keine Typabfragen anderer Dateien.
 */
class AnalysisDatabaseTest {

    private static final String MATH = """
            module game.math
            pub def clamp(v: Float, lo: Float, hi: Float) -> Float:
                if v < lo:
                    return lo
                return v
            pub record Vec(x: Float, y: Float)
            """;

    private static final String MATH_NEW_BODY = """
            module game.math
            pub def clamp(v: Float, lo: Float, hi: Float) -> Float:
                if v < lo:
                    return lo
                elif v > hi:
                    return hi + 0.0
                return v

            pub record Vec(x: Float, y: Float)
            """;

    private static final String MATH_NEW_SIGNATURE = """
            module game.math
            pub def clamp(v: Int, lo: Int, hi: Int) -> Int:
                return v
            pub record Vec(x: Float, y: Float)
            """;

    private static final String COMBAT = """
            module game.combat
            from game.math import clamp, Vec
            pub def hit(x: Float) -> Float = clamp(x, 0.0, 1.0)
            def push(v: Vec) -> Vec = Vec(hit(v.x), v.y)
            """;

    private static final String UI = """
            module game.ui
            import game.combat as c
            def show(x: Float) -> Float = c.hit(x) * 100.0
            label start:
                "Trefferanzeige"
            """;

    private static AnalysisDatabase loaded() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("math.vjava", MATH);
        db.setFileText("combat.vjava", COMBAT);
        db.setFileText("ui.vjava", UI);
        for (String f : db.files()) {
            assertEquals(List.of(), db.diagnostics(f), f);
        }
        return db;
    }

    private static List<AnalysisDatabase.QueryEvent> events(AnalysisDatabase db, int mark,
                                                            AnalysisDatabase.QueryKind kind, String file) {
        return db.traceSince(mark).stream()
                .filter(e -> e.key().kind() == kind && file.equals(e.key().file())).toList();
    }

    private static boolean executed(List<AnalysisDatabase.QueryEvent> events) {
        return events.stream().anyMatch(e -> e.kind() == AnalysisDatabase.EventKind.EXECUTED
                || e.kind() == AnalysisDatabase.EventKind.BACKDATED);
    }

    @Test
    void changingAFunctionBodyDoesNotInvalidateTypeQueriesOfOtherFiles() {
        AnalysisDatabase db = loaded();
        assertEquals("(Float) -> Float", db.types("combat.vjava").types().get("hit"));
        int mark = db.trace().size();

        assertTrue(db.setFileText("math.vjava", MATH_NEW_BODY));
        for (String f : db.files()) {
            assertEquals(List.of(), db.diagnostics(f), f);
        }

        assertTrue(executed(events(db, mark, AnalysisDatabase.QueryKind.PARSE, "math.vjava")));
        assertTrue(executed(events(db, mark, AnalysisDatabase.QueryKind.TYPES, "math.vjava")),
                "Die geänderte Datei selbst wird neu typgeprüft");
        List<AnalysisDatabase.QueryEvent> iface =
                events(db, mark, AnalysisDatabase.QueryKind.MODULE_INTERFACE, "math.vjava");
        assertTrue(iface.stream().anyMatch(e -> e.kind() == AnalysisDatabase.EventKind.BACKDATED),
                "Schnittstelle neu berechnet, aber unverändert: " + iface);

        for (String other : List.of("combat.vjava", "ui.vjava")) {
            List<AnalysisDatabase.QueryEvent> types = events(db, mark, AnalysisDatabase.QueryKind.TYPES, other);
            assertFalse(types.isEmpty(), "Typabfrage von " + other + " wurde angefragt");
            assertFalse(executed(types), "Typabfrage von " + other + " wurde invalidiert: " + types);
            assertTrue(types.stream().anyMatch(e -> e.kind() == AnalysisDatabase.EventKind.VALIDATED), other);
            assertFalse(executed(events(db, mark, AnalysisDatabase.QueryKind.PARSE, other)));
        }
    }

    @Test
    void changingASignatureInvalidatesDependentTypeQueries() {
        AnalysisDatabase db = loaded();
        int mark = db.trace().size();
        db.setFileText("math.vjava", MATH_NEW_SIGNATURE);
        List<AnalysisDatabase.Diagnostic> combat = db.diagnostics("combat.vjava");
        assertTrue(executed(events(db, mark, AnalysisDatabase.QueryKind.TYPES, "combat.vjava")));
        assertTrue(combat.stream().anyMatch(d -> d.code().equals("TYPE_MISMATCH")), combat.toString());
        assertTrue(combat.get(0).line() >= 3, combat.toString());

        db.setFileText("math.vjava", MATH);
        assertEquals(List.of(), db.diagnostics("combat.vjava"));
    }

    @Test
    void queriesAreMemoizedPerRevisionAndRemovalInvalidates() {
        AnalysisDatabase db = loaded();
        long rev = db.revision();
        int mark = db.trace().size();
        db.diagnostics("ui.vjava");
        db.types("combat.vjava");
        assertTrue(db.traceSince(mark).stream().allMatch(e -> e.kind() == AnalysisDatabase.EventKind.CACHED),
                db.traceSince(mark).toString());
        assertFalse(db.setFileText("ui.vjava", UI), "Gleicher Text ist keine Änderung");
        assertEquals(rev, db.revision());

        List<AnalysisDatabase.Symbol> symbols = db.symbols("ui.vjava");
        assertEquals(List.of(new AnalysisDatabase.Symbol("game.ui", "module", 1, 8),
                new AnalysisDatabase.Symbol("show", "function", 3, 5),
                new AnalysisDatabase.Symbol("start", "label", 4, 7)), symbols);

        db.removeFile("math.vjava");
        List<AnalysisDatabase.Diagnostic> combat = db.diagnostics("combat.vjava");
        assertTrue(combat.stream().anyMatch(d -> d.code().equals("UNKNOWN_MODULE")), combat.toString());
    }

    @Test
    void syntaxErrorsAndIncrementalEditsFlowThroughTheDatabase() {
        AnalysisDatabase db = loaded();
        int at = UI.indexOf("* 100.0");
        db.applyEdit("ui.vjava", new VJavaSyntaxTree.Edit(at, 7, "* \"x\""));
        assertTrue(db.parse("ui.vjava").syntax().reparse().incremental());
        assertEquals(db.fileText("ui.vjava"), db.parse("ui.vjava").syntax().print());
        assertTrue(db.diagnostics("ui.vjava").stream().anyMatch(d -> d.code().equals("TYPE_MISMATCH")));

        db.setFileText("broken.vjava", "label start:\n    @->{ int x = 1;\n");
        List<AnalysisDatabase.Diagnostic> broken = db.diagnostics("broken.vjava");
        assertEquals(1, broken.size(), broken.toString());
        assertEquals("SYNTAX", broken.get(0).code());
        assertFalse(db.parse("broken.vjava").syntax().errors().isEmpty(), "CST bleibt analysierbar");
    }
}
