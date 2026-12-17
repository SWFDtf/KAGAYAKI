package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RenameProvider} ({@code #5234}). */
class RenameProviderTest {

    private static final String MAIN = """
            define eva = Character("Eva", color="#ffffff")
            default punkte = 0
            def doppelt(wert, mal):
                return wert * mal
            label start:
                eva "Das Wort kapitel bleibt, [punkte] Punkte"
                show punkte
                $ punkte = doppelt(punkte, 3)
                menu:
                    "a" -> jump kapitel
                    "b" -> kapitel
                    "c":
                        call kapitel
                jump kapitel
                jump start_2
            label start_2:
                return
            """;

    private static final String OTHER = """
            label kapitel:
                if punkte > 1:
                    if punkte > 2:
                        jump kapitel
                on_collide a b jump kapitel
                on_overlap a b enter kapitel
                spawn_cutscene kapitel
                preload chapter "kapitel"
                after 2.0 call kapitel
                return
            screen nav():
                textbutton "Los" action Jump("kapitel")
            """;

    private static AnalysisDatabase workspace() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/main.vjava", MAIN);
        db.setFileText("/p/kapitel.vjava", OTHER);
        return db;
    }

    private static Map<String, String> apply(AnalysisDatabase db, LspWorkspaceEdit edit) {
        Map<String, String> out = new HashMap<>();
        for (String f : db.files()) {
            String text = LspWorkspaceEdit.apply(db.fileText(f), edit.changes().getOrDefault(f, List.of()));
            out.put(edit.renames().getOrDefault(f, f), text);
        }
        return out;
    }

    @Test
    void renamingALabelChangesEveryReference() {
        AnalysisDatabase db = workspace();
        RenameProvider provider = new RenameProvider(db);
        int at = MAIN.indexOf("jump kapitel") + "jump ".length();
        assertEquals("kapitel", provider.prepareRename("/p/main.vjava", at).orElseThrow().name());
        Map<String, String> project = Map.of("/p/project.vjava.json", "{\"entryLabel\": \"kapitel\"}");

        assertTrue(VJavaParser.parse(Path.of("/p/main.vjava"), MAIN).toString().contains("targetLabel=kapitel"));

        LspWorkspaceEdit edit = provider.rename("/p/main.vjava", at, "epilog", project);
        Map<String, String> result = apply(db, edit);

        assertEquals(Map.of("/p/kapitel.vjava", "/p/epilog.vjava"), edit.renames());
        String main = result.get("/p/main.vjava");
        String other = result.get("/p/epilog.vjava");
        assertEquals(MAIN.replace("jump kapitel", "jump epilog").replace("-> kapitel", "-> epilog")
                .replace("call kapitel", "call epilog"), main);
        assertEquals(OTHER.replace("kapitel", "epilog"), other);
        assertTrue(main.contains("Das Wort kapitel bleibt"));
        assertTrue(main.contains("jump start_2"));
        assertEquals(1, edit.changes().get("/p/project.vjava.json").size());
        for (Map.Entry<String, String> file : result.entrySet()) {
            VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of(file.getKey()), file.getValue());
            assertFalse(ast.toString().contains("targetLabel=kapitel"), file.getKey());
            assertFalse(ast.toString().contains("JumpLabel=kapitel"), file.getKey());
        }
    }

    @Test
    void conflictingNamesAreRejected() {
        RenameProvider provider = new RenameProvider(workspace());
        int label = MAIN.indexOf("label start:") + "label ".length();
        for (String taken : List.of("kapitel", "start_2")) {
            assertThrows(RenameProvider.RenameRejectedException.class,
                    () -> provider.rename("/p/main.vjava", label, taken));
        }
        int variable = MAIN.indexOf("punkte");
        assertThrows(RenameProvider.RenameRejectedException.class,
                () -> provider.rename("/p/main.vjava", variable, "eva"));
        assertThrows(RenameProvider.RenameRejectedException.class,
                () -> provider.rename("/p/main.vjava", variable, "jump"));
        assertTrue(provider.prepareRename("/p/main.vjava", MAIN.indexOf("Das Wort")).isEmpty());
    }

    @Test
    void renamesVariablesFunctionsCharactersAndParameters() {
        AnalysisDatabase db = workspace();
        RenameProvider provider = new RenameProvider(db);

        Map<String, String> v = apply(db, provider.rename("/p/main.vjava", MAIN.indexOf("punkte"), "score"));
        assertTrue(v.get("/p/main.vjava").contains("$ score = doppelt(score, 3)"));
        assertTrue(v.get("/p/main.vjava").contains("[score] Punkte"));
        assertTrue(v.get("/p/main.vjava").contains("show punkte"), "Bild-Tag ist keine Variable");
        assertTrue(v.get("/p/kapitel.vjava").contains("if score > 2:"));

        String f = apply(db, provider.rename("/p/main.vjava", MAIN.indexOf("doppelt"), "mehrfach"))
                .get("/p/main.vjava");
        assertEquals(MAIN.replace("doppelt", "mehrfach"), f);

        String c = apply(db, provider.rename("/p/main.vjava", MAIN.indexOf("eva "), "mia")).get("/p/main.vjava");
        assertEquals(MAIN.replace("define eva", "define mia").replace("eva \"", "mia \""), c);

    }

    @Test
    void renamesAParameterIncludingNamedArgumentsOnly() {
        String source = "def f(wert, mal = 2):\n    return wert * mal\nlabel a:\n    $ x = f(1, mal=3)\n"
                + "    $ mal = 7\n";
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText("/p/a.vjava", source);
        LspWorkspaceEdit edit = new RenameProvider(db).rename("/p/a.vjava", source.indexOf("mal"), "faktor");
        assertEquals(source.replace("mal = 2", "faktor = 2").replace("wert * mal", "wert * faktor")
                .replace("mal=3", "faktor=3"), apply(db, edit).get("/p/a.vjava"));
    }

    @Test
    void renamingEveryDemoProjectLabelKeepsTheScriptsConsistent() throws IOException {
        AnalysisDatabase db = new AnalysisDatabase();
        try (Stream<Path> files = Files.walk(Path.of("demo/project"))) {
            for (Path p : files.filter(x -> x.toString().endsWith(".vjava")).toList()) {
                db.setFileText(p.toString(), Files.readString(p));
            }
        }
        Pattern label = Pattern.compile("(?m)^label\\s+([A-Za-z_]\\w*)");
        RenameProvider provider = new RenameProvider(db);
        int renamed = 0;
        for (String file : db.files()) {
            Matcher m = label.matcher(db.fileText(file));
            while (m.find()) {
                String name = m.group(1);
                Map<String, String> result = apply(db, provider.rename(file, m.start(1), name + "_neu"));
                for (Map.Entry<String, String> e : result.entrySet()) {
                    String ast = VJavaParser.parse(Path.of(e.getKey()), e.getValue()).toString();
                    for (String field : List.of("targetLabel=", "JumpLabel=")) {
                        assertFalse(Pattern.compile(field + name + "\\b").matcher(ast).find(),
                                name + " in " + e.getKey());
                    }
                }
                renamed++;
            }
        }
        assertTrue(renamed > 5, "Labels im Demo-Projekt: " + renamed);
    }
}
