package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CodeActionProvider} ({@code #5237}). */
class CodeActionProviderTest {

    private static List<CodeActionProvider.Action> actionsAt(AnalysisDatabase db, String file, String needle) {
        int at = db.fileText(file).indexOf(needle);
        return new CodeActionProvider(db).codeActions(file, at, at);
    }

    private static String apply(AnalysisDatabase db, String file, CodeActionProvider.Action action) {
        return LspWorkspaceEdit.apply(db.fileText(file), action.edit().changes().get(file));
    }

    @Test
    void undefinedLabelQuickfixCreatesACompilableSkeleton(@TempDir Path dir) throws IOException {
        for (String source : List.of("label start:\n    jump waldrand", "label start:\n    jump waldrand\n",
                "label start:\n    menu:\n        \"a\" -> waldrand\n",
                "label start:\n    call waldrand(1, 2)\n")) {
            AnalysisDatabase db = new AnalysisDatabase();
            db.setFileText("/p/a.vjava", source);
            CodeActionProvider provider = new CodeActionProvider(db);
            assertEquals(1, provider.undefinedLabels("/p/a.vjava").size(), source);

            CodeActionProvider.Action fix = actionsAt(db, "/p/a.vjava", "waldrand").stream()
                    .filter(a -> a.title().equals("Label 'waldrand' anlegen")).findFirst().orElseThrow();
            db.setFileText("/p/a.vjava", apply(db, "/p/a.vjava", fix));

            VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("/p/a.vjava"), db.fileText("/p/a.vjava"));
            assertTrue(ast.toString().contains("name=waldrand"), ast.toString());
            assertEquals(List.of(), db.diagnostics("/p/a.vjava"), db.fileText("/p/a.vjava"));
            assertEquals(List.of(), provider.undefinedLabels("/p/a.vjava"));
            Files.writeString(dir.resolve("main.vjava"), db.fileText("/p/a.vjava"));
            VJavaLinter.LintReport lint = VJavaLinter.lint(dir);
            assertFalse(lint.hasErrors(), lint.toString());
        }
    }

    @Test
    void offersTypoCorrectionAndImport() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/lib.vjava", "module lib\nexport def heilen(x):\n    return x\n");
        db.setFileText("/p/a.vjava", "module a\nlabel kapitel:\n    jump kapitl\n    $ hp = heilen(1)\n"
                + "def rechne(x):\n    return rechen(x)\n");

        CodeActionProvider.Action typo = actionsAt(db, "/p/a.vjava", "kapitl").get(0);
        assertEquals("Tippfehler korrigieren: kapitel", typo.title());
        assertTrue(apply(db, "/p/a.vjava", typo).contains("jump kapitel\n"));

        CodeActionProvider.Action imp = actionsAt(db, "/p/a.vjava", "heilen(").get(0);
        assertTrue(apply(db, "/p/a.vjava", imp).startsWith("module a\nfrom lib import heilen\nlabel kapitel:"));
        VJavaParser.parse(Path.of("/p/a.vjava"), apply(db, "/p/a.vjava", imp));

        CodeActionProvider.Action fn = actionsAt(db, "/p/a.vjava", "rechen(").get(0);
        assertEquals("Tippfehler korrigieren: rechne", fn.title());
    }
}
