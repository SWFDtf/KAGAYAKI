package de.swfdtf.narrative;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztest für {@code #4246}: Live-Änderungen ohne Rücksprung zum Szenenstart. */
@Timeout(30)
class NarrativeHotReloadReconcilerTest {

    private static final String SCRIPT = """
            define lena = Character("Lena")

            label start:
                lena "Eins"
                menu:
                    "Weiter":
                        lena "Zwei"
                        lena "Drei"
                        lena "Vier"
                        lena "Fuenf"
                lena "Ende"
                return
            """;

    @TempDir
    Path dir;

    private void write(String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
    }

    private ScriptSession sessionAt(String line) throws IOException {
        write(SCRIPT);
        ScriptSession session = new ScriptSession(
                ProjectScanner.scan(dir), new EngineAPI(EngineConfig.builder().headless(true).build()));
        session.start();
        for (int i = 0; i < 10 && !line.equals(text(session)); i++) {
            if (session.getRuntime().getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                session.getRuntime().choose(0);
            } else {
                session.getRuntime().advance();
            }
        }
        assertEquals(line, text(session));
        return session;
    }

    private static String text(ScriptSession session) {
        ScriptRuntime.DialoguePrompt d = session.getRuntime().getActiveDialogue();
        return d == null ? null : d.interpolatedText();
    }

    private static String advance(ScriptSession session) {
        session.getRuntime().advance();
        return text(session);
    }

    private NarrativeHotReloadReconciler.Result reload(ScriptSession session, String script) throws IOException {
        write(script);
        return NarrativeHotReloadReconciler.reconcile(session, ProjectScanner.scan(dir));
    }

    @Test
    void renamingCurrentDialogueLineDoesNotJumpBackToSceneStart() throws IOException {
        ScriptSession session = sessionAt("Drei");
        RelationshipGraph graph = new RelationshipGraph();
        graph.apply(1, List.of(RelationDelta.ofPoints(
                CharacterId.of("lena"), CharacterId.of("ich"), RelationAxis.TRUST, 7)));
        RelationshipGraph.Snapshot relations = graph.snapshot();

        NarrativeHotReloadReconciler.Result result = reload(session, SCRIPT.replace("Drei", "Drei neu"));

        assertEquals("label:start", result.nodeKey());
        assertEquals(1, result.statementIndex());
        assertEquals("Drei neu", text(session));
        assertEquals("Vier", advance(session));
        assertEquals("Fuenf", advance(session));
        assertEquals("Ende", advance(session));
        assertEquals(relations, graph.snapshot());
    }

    @Test
    void insertedLinesAboveKeepTheCurrentLine() throws IOException {
        ScriptSession session = sessionAt("Drei");
        reload(session, SCRIPT
                .replace("    lena \"Eins\"", "    lena \"Null\"\n    lena \"Eins\"")
                .replace("lena \"Zwei\"", "lena \"Zwei\"\n            lena \"Zweieinhalb\""));
        assertEquals("Drei", text(session));
        assertEquals("Vier", advance(session));
        assertEquals("Fuenf", advance(session));
        assertEquals("Ende", advance(session));
    }

    @Test
    void deletedCurrentLineContinuesWithItsSuccessor() throws IOException {
        ScriptSession session = sessionAt("Drei");
        reload(session, SCRIPT.replace("            lena \"Drei\"\n", ""));
        assertEquals("Vier", advance(session));
    }

    @Test
    void renamedLabelKeepsPosition() throws IOException {
        ScriptSession session = sessionAt("Drei");
        NarrativeHotReloadReconciler.Result result =
                reload(session, SCRIPT.replace("label start:", "label auftakt:"));
        assertEquals("label:auftakt", result.nodeKey());
        assertEquals("Drei", text(session));
        assertEquals("Vier", advance(session));
    }

    @Test
    void removedLabelLeavesRunningStatementsIntact() throws IOException {
        ScriptSession session = sessionAt("Drei");
        reload(session, "label anderes:\n    return\n");
        assertEquals("Drei", text(session));
        assertEquals("Vier", advance(session));
    }

    @Test
    void openMenuShowsRenamedOptionAndRunsNewBody() throws IOException {
        ScriptSession session = sessionAt("Eins");
        session.getRuntime().advance();
        reload(session, SCRIPT.replace("\"Weiter\":", "\"Los\":").replace("\"Zwei\"", "\"Zwei neu\""));
        assertEquals("Los", session.getRuntime().getActiveMenu().options().get(0).text());
        session.getRuntime().choose(0);
        assertEquals("Zwei neu", text(session));
    }
}
