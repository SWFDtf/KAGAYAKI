package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaCoreInterpreter;
import de.swfdtf.parser.VJavaCoreParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link OrganizeImportsAction} ({@code #5273}). */
class OrganizeImportsActionTest {

    private static final String FILE = "/p/main.vjava";

    private static String organize(String source) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, source);
        RefactoringResult result = new OrganizeImportsAction(db).organize(FILE);
        assertTrue(result.isApplied(), result.warnings().toString());
        return result.applyTo(FILE, source);
    }

    @Test
    void removesUnusedImportsButKeepsUsedReExports() {
        String source = """
                module main
                // Kommentar zu math
                import game.math as gm
                import game.util
                from game.combat import knockback, hit as strike  // trailing
                from game.math import clamp
                export knockback

                def run() -> Int = gm.helper(1) + strike(2)
                """;
        String expected = """
                module main
                // Kommentar zu math
                import game.math as gm

                from game.combat import hit as strike, knockback  // trailing
                export knockback

                def run() -> Int = gm.helper(1) + strike(2)
                """;
        assertEquals(expected, organize(source));
    }

    @Test
    void aPureReExportWithoutAnyOtherUseSurvives() {
        String source = "module facade\nfrom lib import helper\nfrom lib import unused\nexport helper\n";
        assertEquals("module facade\nfrom lib import helper\nexport helper\n", organize(source));
    }

    @Test
    void sortsGroupsAndMergesDuplicates() {
        String source = """
                module main
                from zeta import b
                import zoo.cage
                from alpha import y
                from zeta import a, b
                import ant.hill
                from alpha import x

                def run() = a(1) + b(2) + x(3) + y(4) + cage.f() + hill.g()
                """;
        String expected = """
                module main
                import ant.hill
                import zoo.cage

                from alpha import x, y
                from zeta import a, b

                def run() = a(1) + b(2) + x(3) + y(4) + cage.f() + hill.g()
                """;
        assertEquals(expected, organize(source));
    }

    @Test
    void namesUsedInTypesAndInterpolationsCountAsUsed() {
        String source = """
                module main
                from geo import Vec
                from text import greeting
                from audio import jingle

                def f(v: Vec) -> Int = 1
                label start:
                    "Hallo [greeting]"
                """;
        assertEquals(source.replace("from audio import jingle\n", ""), organize(source));
    }

    @Test
    void removingEverythingLeavesNoStrayBlankLines() {
        String source = "module main\n\nimport a.b\nfrom c import d\n\ndef run() = 1\n";
        assertEquals("module main\n\ndef run() = 1\n", organize(source));
    }

    @Test
    void organizingIsIdempotentAndDoesNothingOnTidyFiles() {
        String source = "module main\nimport a.b\n\nfrom c import d\n\ndef run() = b.f() + d()\n";
        assertEquals(source, organize(source));
        String messy = "module main\nfrom c import d\nimport a.b\nimport unused.x\n\ndef run() = b.f() + d()\n";
        String once = organize(messy);
        assertEquals(once, organize(once));
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, source);
        assertTrue(new OrganizeImportsAction(db).organize(FILE).edit().changes().isEmpty());
    }

    @Test
    void theOrganizedModuleStillLinksAndRuns() {
        AnalysisDatabase db = new AnalysisDatabase();
        String lib = "module lib\npub def twice(x: Int) -> Int = x * 2\npub def unused() -> Int = 0\n";
        String main = "module main\nfrom lib import unused\nfrom lib import twice\n\ndef run() -> Int = twice(21)\n";
        db.setFileText("/p/lib.vjava", lib);
        db.setFileText(FILE, main);
        RefactoringResult result = new OrganizeImportsAction(db).organize(FILE);
        String organized = result.applyTo(FILE, main);
        assertEquals("module main\nfrom lib import twice\n\ndef run() -> Int = twice(21)\n", organized);
        db.setFileText(FILE, organized);
        assertEquals(List.of(), db.diagnostics(FILE));
        VJavaCoreInterpreter program = VJavaCoreInterpreter.fromUnits(List.of(
                VJavaCoreParser.parse("lib.vjava", lib), VJavaCoreParser.parse("main.vjava", organized)));
        assertEquals(42L, program.call("main", "run"));
    }
}
