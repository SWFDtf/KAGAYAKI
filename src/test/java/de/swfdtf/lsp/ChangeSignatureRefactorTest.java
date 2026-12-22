package de.swfdtf.lsp;

import de.swfdtf.lsp.ChangeSignatureRefactor.ParamSpec;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaCoreInterpreter;
import de.swfdtf.parser.VJavaCoreParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ChangeSignatureRefactor} ({@code #5277}): Nach der Änderung kompilieren alle Aufrufe (keine neuen
 * Fehler in Syntax und Typprüfung) und behalten ihre Semantik (Kerninterpreter bzw. Story-Playthrough).
 */
class ChangeSignatureRefactorTest {

    private static final String LIB_FILE = "/p/lib.vjava";
    private static final String MAIN_FILE = "/p/main.vjava";

    private static final String LIB = """
            module lib

            pub def area(w: Int, h: Int) -> Int:
                return w * h + bonus(w) + (if h > 100 then area(h, w) else 0)

            pub def bonus(w: Int) -> Int = w + 1

            pub def fact(n: Int) -> Int = if n <= 1 then 1 else n * fact(n - 1)
            """;

    private static final String MAIN = """
            module main

            import lib
            from lib import area as flaeche
            from lib import fact

            def run(k: Int) -> Int:
                return lib.area(k, 2) + flaeche(3, k) + fact(k) + lib.area(fact(2), 1)

            def local(k: Int) -> Int = lib.bonus(k) + lib.bonus(lib.bonus(k))
            """;

    private static AnalysisDatabase workspace() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(LIB_FILE, LIB);
        db.setFileText(MAIN_FILE, MAIN);
        assertEquals(List.of(), db.diagnostics(LIB_FILE));
        assertEquals(List.of(), db.diagnostics(MAIN_FILE));
        return db;
    }

    private static Map<String, String> applied(AnalysisDatabase db, RefactoringResult r) {
        assertTrue(r.isApplied(), r.warnings().toString());
        Map<String, String> out = new LinkedHashMap<>();
        for (String f : db.files()) {
            out.put(f, r.applyTo(f, db.fileText(f)));
        }
        AnalysisDatabase check = new AnalysisDatabase();
        out.forEach(check::setFileText);
        for (String f : out.keySet()) {
            assertEquals(List.of(), check.diagnostics(f), f + ":\n" + out.get(f));
        }
        return out;
    }

    private static Object run(String lib, String main, String function, Object... args) {
        return VJavaCoreInterpreter.fromUnits(List.of(VJavaCoreParser.parse("lib.vjava", lib),
                VJavaCoreParser.parse("main.vjava", main))).call("main", function, args);
    }

    @Test
    void reorderingAndRenamingUpdatesDefinitionBodyAndAllCallSitesAcrossFiles() {
        AnalysisDatabase db = workspace();
        RefactoringResult r = new ChangeSignatureRefactor(db).change(LIB_FILE, LIB.indexOf("area"),
                List.of(ParamSpec.rename("h", "height"), ParamSpec.keep("w")));
        Map<String, String> after = applied(db, r);
        assertTrue(after.get(LIB_FILE).contains("pub def area(height: Int, w: Int) -> Int:"), after.get(LIB_FILE));
        assertTrue(after.get(LIB_FILE).contains("return w * height + bonus(w) + (if height > 100 then "
                + "area(w, height) else 0)"), after.get(LIB_FILE));
        String main = after.get(MAIN_FILE);
        assertTrue(main.contains("lib.area(2, k) + flaeche(k, 3) + fact(k) + lib.area(1, fact(2))"), main);
        for (long k = -2; k <= 7; k++) {
            assertEquals(run(LIB, MAIN, "run", k), run(after.get(LIB_FILE), main, "run", k), "k=" + k);
        }
    }

    @Test
    void addingAParameterFillsEveryCallSiteWithTheDefaultAndNestedCallsAreHandled() {
        AnalysisDatabase db = workspace();
        RefactoringResult r = new ChangeSignatureRefactor(db).change(MAIN_FILE, MAIN.indexOf("lib.bonus(k)") + 4,
                List.of(ParamSpec.keep("w"), ParamSpec.added("scale", "1")));
        Map<String, String> after = applied(db, r);
        assertTrue(after.get(LIB_FILE).contains("pub def bonus(w: Int, scale) -> Int = w + 1")
                || after.get(LIB_FILE).contains("pub def bonus(w: Int, scale)"), after.get(LIB_FILE));
        assertTrue(after.get(MAIN_FILE).contains("lib.bonus(k, 1) + lib.bonus(lib.bonus(k, 1), 1)"),
                after.get(MAIN_FILE));
        assertTrue(after.get(LIB_FILE).contains("bonus(w, 1)"), after.get(LIB_FILE));
        for (long k = -2; k <= 7; k++) {
            assertEquals(run(LIB, MAIN, "local", k), run(after.get(LIB_FILE), after.get(MAIN_FILE), "local", k));
            assertEquals(run(LIB, MAIN, "run", k), run(after.get(LIB_FILE), after.get(MAIN_FILE), "run", k));
        }
    }

    @Test
    void removingAParameterWithAPureArgumentWorksAndWithAnImpureOneIsRefused() {
        String lib = "module lib\npub def pick(a: Int, b: Int) -> Int = a * 10\npub def noisy() -> Int:\n"
                + "    print(\"x\")\n    return 1\n";
        String main = "module main\nimport lib\ndef pure(k: Int) -> Int = lib.pick(k, k + 1)\n"
                + "def impure() -> Int = lib.pick(2, lib.noisy())\n";
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(LIB_FILE, lib);
        db.setFileText(MAIN_FILE, main);
        RefactoringResult refused = new ChangeSignatureRefactor(db).change(LIB_FILE, lib.indexOf("pick"),
                List.of(ParamSpec.keep("a")));
        assertFalse(refused.isApplied());
        assertTrue(refused.warnings().get(0).contains("Seiteneffekt"), refused.warnings().toString());

        db.setFileText(MAIN_FILE, "module main\nimport lib\ndef pure(k: Int) -> Int = lib.pick(k, k + 1)\n");
        RefactoringResult ok = new ChangeSignatureRefactor(db).change(LIB_FILE, lib.indexOf("pick"),
                List.of(ParamSpec.keep("a")));
        Map<String, String> after = applied(db, ok);
        assertTrue(after.get(MAIN_FILE).contains("lib.pick(k)"), after.get(MAIN_FILE));
    }

    @Test
    void labelSignaturesWithDefaultsKeepTheStoryIdentical(@TempDir Path dir) throws IOException {
        String story = """
                define eva = Character("Eva", color="#ffffff")

                label kampf(gegner, hp = 10):
                    eva "Kampf"

                label start:
                    call kampf("Ork")
                    call kampf("Elf", 5)
                    eva "Ende"
                """;
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/story.vjava", story);
        RefactoringResult r = new ChangeSignatureRefactor(db).change("/p/story.vjava", story.indexOf("kampf"),
                List.of(ParamSpec.rename("gegner", "feind"), ParamSpec.keep("hp"), ParamSpec.added("mut", "0")));
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo("/p/story.vjava", story);
        assertTrue(after.contains("label kampf(feind, hp = 10, mut = 0):"), after);
        assertTrue(after.contains("call kampf(\"Ork\", 10, 0)") && after.contains("call kampf(\"Elf\", 5, 0)"),
                after);
        assertEquals(List.of("Kampf", "Kampf", "Ende"), dialogue(dir.resolve("a"), story));
        assertEquals(dialogue(dir.resolve("a2"), story), dialogue(dir.resolve("b"), after));
    }

    @Test
    void renamedLabelParametersReachInterpolationsInTheBody() {
        String story = "define eva = Character(\"Eva\", color=\"#ffffff\")\nlabel kampf(gegner, hp = 10):\n"
                + "    eva \"[gegner] hat [hp] HP\"\n    $ rest = hp - 1\nlabel start:\n    call kampf(\"Ork\")\n";
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/story.vjava", story);
        RefactoringResult r = new ChangeSignatureRefactor(db).change("/p/story.vjava", story.indexOf("kampf"),
                List.of(ParamSpec.rename("gegner", "feind"), ParamSpec.rename("hp", "leben")));
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo("/p/story.vjava", story);
        assertTrue(after.contains("label kampf(feind, leben = 10):"), after);
        assertTrue(after.contains("\"[feind] hat [leben] HP\""), after);
        assertTrue(after.contains("$ rest = leben - 1"), after);
        assertTrue(after.contains("call kampf(\"Ork\", 10)"), after);
    }

    private static List<String> dialogue(Path dir, String source) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("main.vjava"), source);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        runtime.start();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 100 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
            lines.add(runtime.getActiveDialogue().interpolatedText());
            runtime.advance();
        }
        return lines;
    }

    @Test
    void invalidRequestsAreRefusedWithoutChangingAnything() {
        AnalysisDatabase db = workspace();
        ChangeSignatureRefactor cs = new ChangeSignatureRefactor(db);
        int at = LIB.indexOf("area");
        assertFalse(cs.change(LIB_FILE, at, List.of(ParamSpec.keep("w"), ParamSpec.keep("zzz"))).isApplied());
        assertFalse(cs.change(LIB_FILE, at, List.of(ParamSpec.keep("w"), ParamSpec.keep("w"))).isApplied());
        assertFalse(cs.change(LIB_FILE, at, List.of(ParamSpec.keep("w"), ParamSpec.rename("h", "w"))).isApplied());
        RefactoringResult noDefault = cs.change(LIB_FILE, at, List.of(ParamSpec.keep("w"), ParamSpec.keep("h"),
                new ParamSpec(null, "extra", null, null)));
        assertFalse(noDefault.isApplied());
        assertTrue(noDefault.warnings().get(0).contains("Default"), noDefault.warnings().toString());
        assertFalse(cs.change(LIB_FILE, at, List.of(ParamSpec.keep("w"), ParamSpec.keep("not valid"))).isApplied());
        assertFalse(cs.change(LIB_FILE, 0, List.of()).isApplied());

        String story = "label k(a, b = 1):\n    return\nlabel start:\n    call k(1)\n";
        AnalysisDatabase labels = new AnalysisDatabase();
        labels.setFileText("/p/s.vjava", story);
        RefactoringResult order = new ChangeSignatureRefactor(labels).change("/p/s.vjava", story.indexOf("k("),
                List.of(ParamSpec.keep("b"), ParamSpec.keep("a")));
        assertFalse(order.isApplied());
        assertTrue(order.warnings().get(0).contains("Default"), order.warnings().toString());
    }
}
