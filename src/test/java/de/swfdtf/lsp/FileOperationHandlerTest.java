package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaModuleSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5260}: Das Verschieben bzw. Umbenennen einer Skriptdatei aktualisiert alle Importpfade
 * ({@code import}, {@code from … import}, {@code include}); Asset-Referenzen in Strings ziehen mit.
 */
class FileOperationHandlerTest {

    private static final String ROOT = "file:///ws";
    private static final String COMBAT = ROOT + "/scripts/combat.vjava";
    private static final String BOSS = ROOT + "/scripts/boss.vjava";
    private static final String MAIN = ROOT + "/main.vjava";
    private static final String HELPER = ROOT + "/util/helper.vjava";
    private static final String CLIENT = ROOT + "/client.vjava";

    private static final Map<String, String> FILES = new LinkedHashMap<>();

    static {
        FILES.put(COMBAT, "def attack(x: Int) -> Int = x * 2\n");
        FILES.put(BOSS, "import combat\ninclude \"combat.vjava\"\ndef fight() -> Int = combat.attack(2)\n");
        FILES.put(MAIN, """
                import combat
                from combat import attack
                include "scripts/combat.vjava"
                define bg = "bg/park.png"
                define alt = "./bg/park.png"
                define other = "bgx/park.png"
                def go() -> Int = combat.attack(1)
                """);
        FILES.put(HELPER, "module game.util\ndef help() -> Int = 1\n");
        FILES.put(CLIENT, "import game.util\nfrom game.util import help\ndef use() -> Int = help()\n");
    }

    private AnalysisDatabase db;
    private FileOperationHandler handler;

    @BeforeEach
    void setUp() {
        db = new AnalysisDatabase();
        FILES.forEach(db::setFileText);
        handler = new FileOperationHandler(db, () -> List.of(ROOT));
    }

    /** Wendet die Änderungen an und liefert die neuen Texte aller Dateien unter ihren neuen URIs. */
    private Map<String, String> applied(LspWorkspaceEdit edit, Map<String, String> moves) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String file : db.files()) {
            String text = db.fileText(file);
            if (edit.changes().containsKey(file)) {
                text = LspWorkspaceEdit.apply(text, edit.changes().get(file));
            }
            out.put(moves.getOrDefault(file, file), text);
        }
        return out;
    }

    private static AnalysisDatabase databaseOf(Map<String, String> files) {
        AnalysisDatabase d = new AnalysisDatabase();
        files.forEach(d::setFileText);
        return d;
    }

    @Test
    void renamingAScriptRewritesImportsAndIncludes() {
        String target = ROOT + "/scripts/battle.vjava";
        LspWorkspaceEdit edit = handler.willRename(List.of(new FileOperationHandler.Rename(COMBAT, target)));
        Map<String, String> after = applied(edit, Map.of(COMBAT, target));

        assertEquals("""
                import battle as combat
                from battle import attack
                include "scripts/battle.vjava"
                define bg = "bg/park.png"
                define alt = "./bg/park.png"
                define other = "bgx/park.png"
                def go() -> Int = combat.attack(1)
                """, after.get(MAIN));
        assertEquals("import battle as combat\ninclude \"battle.vjava\"\ndef fight() -> Int = combat.attack(2)\n",
                after.get(BOSS), "relativer include zur eigenen Datei und qualifizierter Zugriff bleiben gültig");
        assertEquals(FILES.get(CLIENT), after.get(CLIENT), "unbeteiligte Dateien bleiben unverändert");
    }

    @Test
    void afterTheRenameEveryImportResolvesToAnExistingModule() {
        String target = ROOT + "/scripts/battle.vjava";
        LspWorkspaceEdit edit = handler.willRename(List.of(new FileOperationHandler.Rename(COMBAT, target)));
        AnalysisDatabase renamed = databaseOf(applied(edit, Map.of(COMBAT, target)));
        Map<String, String> modules = renamed.moduleIndex();
        assertTrue(modules.containsKey("battle"), modules.toString());
        assertFalse(modules.containsKey("combat"));
        for (String file : List.of(MAIN, BOSS, CLIENT)) {
            assertNotNull(renamed.parse(file).unit(), file);
            for (String dependency : VJavaModuleSystem.dependenciesOf(renamed.parse(file).unit())) {
                assertTrue(modules.containsKey(dependency), file + " importiert unbekanntes Modul " + dependency);
            }
        }
        // Gegenprobe: ohne die Änderungen zeigen die Importe ins Leere.
        AnalysisDatabase broken = databaseOf(applied(new LspWorkspaceEdit(Map.of(), Map.of()),
                Map.of(COMBAT, target)));
        assertFalse(broken.moduleIndex().containsKey("combat"));
        assertTrue(VJavaModuleSystem.dependenciesOf(broken.parse(MAIN).unit()).contains("combat"));
    }

    @Test
    void movingAScriptKeepsItsModuleNameButFixesIncludePaths() {
        String target = ROOT + "/game/combat.vjava";
        LspWorkspaceEdit edit = handler.willRename(List.of(new FileOperationHandler.Rename(COMBAT, target)));
        Map<String, String> after = applied(edit, Map.of(COMBAT, target));
        assertTrue(after.get(MAIN).startsWith("import combat\nfrom combat import attack\n"
                + "include \"game/combat.vjava\"\n"), after.get(MAIN));
        assertTrue(after.get(BOSS).contains("include \"../game/combat.vjava\""), after.get(BOSS));
        assertTrue(after.get(BOSS).startsWith("import combat\n"));
    }

    @Test
    void renamingAFolderMovesAllScriptsInIt() {
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(ROOT + "/scripts", ROOT + "/logic")));
        Map<String, String> after = applied(edit, Map.of());
        assertTrue(after.get(MAIN).contains("include \"logic/combat.vjava\""), after.get(MAIN));
        assertTrue(after.get(BOSS).contains("include \"combat.vjava\""), "beide Dateien wandern gemeinsam");
        assertTrue(after.get(MAIN).startsWith("import combat\n"), "Modulname unverändert");
    }

    @Test
    void movingTheIncludingScriptFixesItsRelativeIncludes() {
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(BOSS, ROOT + "/boss.vjava")));
        Map<String, String> after = applied(edit, Map.of(BOSS, ROOT + "/boss.vjava"));
        assertTrue(after.get(ROOT + "/boss.vjava").contains("include \"scripts/combat.vjava\""),
                after.get(ROOT + "/boss.vjava"));
        assertEquals(FILES.get(MAIN), after.get(MAIN));
    }

    @Test
    void scriptWithExplicitModuleDeclarationKeepsItsImports() {
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(HELPER, ROOT + "/util/tools.vjava")));
        assertTrue(edit.changes().isEmpty(), edit.changes().toString());
    }

    @Test
    void existingModuleOfTheNewNameBlocksTheImportRewrite() {
        db.setFileText(ROOT + "/battle.vjava", "def x() -> Int = 1\n");
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(COMBAT, ROOT + "/scripts/battle.vjava")));
        assertFalse(edit.changes().getOrDefault(MAIN, List.of()).stream()
                .anyMatch(e -> e.newText().startsWith("battle")), "keine Umlenkung auf ein anderes Modul");
    }

    @Test
    void renamingAnAssetUpdatesStringReferences() {
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(ROOT + "/bg/park.png", ROOT + "/backgrounds/park.png")));
        Map<String, String> after = applied(edit, Map.of());
        assertTrue(after.get(MAIN).contains("define bg = \"backgrounds/park.png\""), after.get(MAIN));
        assertTrue(after.get(MAIN).contains("define alt = \"./backgrounds/park.png\""), "./ bleibt erhalten");
        assertTrue(after.get(MAIN).contains("define other = \"bgx/park.png\""), "ähnlicher Pfad bleibt");
        assertEquals(FILES.get(COMBAT), after.get(COMBAT));
    }

    @Test
    void renamingAnAssetFolderReplacesThePrefix() {
        LspWorkspaceEdit edit = handler.willRename(List.of(
                new FileOperationHandler.Rename(ROOT + "/bg", ROOT + "/backgrounds")));
        Map<String, String> after = applied(edit, Map.of());
        assertTrue(after.get(MAIN).contains("\"backgrounds/park.png\""), after.get(MAIN));
        assertTrue(after.get(MAIN).contains("\"bgx/park.png\""));
    }

    @Test
    void movesOutsideTheWorkspaceAndUnknownFilesChangeNothing() {
        assertTrue(handler.willRename(List.of(
                new FileOperationHandler.Rename(ROOT + "/bg/park.png", "file:///elsewhere/park.png")))
                .changes().isEmpty());
        assertTrue(handler.willRename(List.of(
                new FileOperationHandler.Rename(ROOT + "/nichts.txt", ROOT + "/etwas.txt"))).changes().isEmpty());
    }
}
