package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für die Speicherstand-Kompatibilitätsprüfung ({@code #5317}): prüft Umbenennen von Labels mit
 * gespeichertem Rücksprungpunkt und entfernte Variablen gegen echte {@code .ksav}-Spielstände sowie im
 * {@link VJavaLanguageServer}.
 */
@Timeout(30)
class SaveCompatCheckerTest {

    private static final Map<String, String> OLD = Map.of("story.vjava",
            "default gold = 10\nlabel kapitel_2:\n    \"Hallo\"\nlabel kapitel_3:\n    \"Ende\"\n");

    @Test
    void renamingLabelWithSavedReturnPointWarnsWithMigrationSuggestion() {
        Map<String, String> renamed = Map.of("story.vjava",
                "default gold = 10\nlabel kapitel_zwei:\n    \"Hallo\"\nlabel kapitel_3:\n    \"Ende\"\n");

        List<SaveCompatChecker.Warning> warnings =
                SaveCompatChecker.check(OLD, renamed, Set.of("kapitel_2"));

        assertEquals(1, warnings.size());
        SaveCompatChecker.Warning warning = warnings.get(0);
        assertEquals(SaveCompatChecker.CODE_LABEL_REMOVED, warning.code());
        assertEquals("kapitel_2", warning.label());
        assertTrue(warning.suggestion().contains("label kapitel_2:"), warning.suggestion());
        assertTrue(warning.suggestion().contains("jump kapitel_zwei"), warning.suggestion());
    }

    @Test
    void renamingWithoutSavedReferenceStaysSilent() {
        Map<String, String> renamed = Map.of("story.vjava", "label kapitel_zwei:\n    \"Hallo\"\n");

        assertTrue(SaveCompatChecker.check(OLD, renamed, Set.of()).isEmpty());
        assertTrue(SaveCompatChecker.check(OLD, renamed, Set.of("unbekannt")).isEmpty(),
                "Nur tatsächlich entfernte, gespeicherte Labels melden");
    }

    @Test
    void keptLabelNeverWarns() {
        assertTrue(SaveCompatChecker.check(OLD, OLD, Set.of("kapitel_2", "kapitel_3")).isEmpty());
    }

    @Test
    void labelsAreCollectedAcrossFilesWithoutDuplicates() {
        Map<String, String> files = Map.of(
                "a.vjava", "label x:\n    \"1\"\n",
                "b.vjava", "label x:\n    \"2\"\nlabel y:\n    \"3\"\n");

        assertEquals(Set.of("x", "y"), SaveCompatChecker.labelsOf(files));
    }

    @Test
    void readsRealKsavFileAndWarnsOnRenamedReturnPointAndRemovedVariable(@TempDir Path dir) throws IOException {
        Path savesDir = dir.resolve("saves");
        writeRealSave(savesDir, "kapitel_3", List.of("kapitel_2"), Map.of("gold", 42));

        SaveCompatChecker.SaveReferences refs = SaveCompatChecker.readSaveDirectory(savesDir);
        assertEquals(Set.of("kapitel_2", "kapitel_3"), refs.labels());
        assertEquals(Set.of("gold"), refs.variables());

        Map<String, String> updated = Map.of("story.vjava",
                "default gold_neu = 10\nlabel kapitel_zwei:\n    \"Hallo\"\nlabel kapitel_3:\n    \"Ende\"\n");

        List<SaveCompatChecker.Warning> warnings = SaveCompatChecker.checkWithSaves(OLD, updated, refs);
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> SaveCompatChecker.CODE_LABEL_REMOVED.equals(w.code())
                && "kapitel_2".equals(w.label())
                && w.suggestion().contains("jump kapitel_zwei")));
        assertTrue(warnings.stream().anyMatch(w -> SaveCompatChecker.CODE_VARIABLE_REMOVED.equals(w.code())
                && "gold".equals(w.label())
                && w.suggestion().contains("gold_neu = gold")));
    }

    @Test
    void languageServerEmitsSaveCompatDiagnosticForWorkspaceKsav(@TempDir Path workspace) throws Exception {
        Path script = workspace.resolve("main.vjava");
        Files.writeString(script, "label kapitel_zwei:\n    \"Hallo\"\n    return\n", StandardCharsets.UTF_8);
        writeRealSave(workspace.resolve("saves"), "kapitel_zwei", List.of("kapitel_2"), Map.of());

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);

            request(conn, 1, "initialize",
                    "{\"processId\": null, \"rootUri\": \"" + workspace.toUri() + "\", \"capabilities\": {}}");
            conn.notify("initialized", new JsonObject());

            JsonObject diag = request(conn, 2, "textDocument/diagnostic",
                    "{\"textDocument\": {\"uri\": \"" + script.toUri() + "\"}}");
            JsonArray items = diag.getAsJsonObject("result").getAsJsonArray("items");
            boolean sawWarning = false;
            for (int i = 0; i < items.size(); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                if (SaveCompatChecker.CODE_LABEL_REMOVED.equals(item.get("code").getAsString())) {
                    assertTrue(item.get("message").getAsString().contains("jump kapitel_zwei"), item.toString());
                    sawWarning = true;
                }
            }
            assertTrue(sawWarning, "Server muss SAVE_LABEL_REMOVED mit Migrationsvorschlag melden: " + items);

            request(conn, 3, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    private static void writeRealSave(Path savesDir, String currentLabel, List<String> callStackLabels,
                                      Map<String, Object> variables) throws IOException {
        SaveManager manager = new SaveManager(savesDir);
        List<SaveSlotData.SavedStackFrame> frames = callStackLabels.stream()
                .map(name -> new SaveSlotData.SavedStackFrame(name, 1, true))
                .toList();
        SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(
                "slot_1", "Test", Instant.now(), currentLabel, "Vorschau", 10.0, "1.0.0", 0, 0, null);
        SaveSlotData.SavedScriptPosition pos = new SaveSlotData.SavedScriptPosition(
                currentLabel, 0, frames, "WAITING_DIALOGUE", null, null, "Hallo",
                false, List.of(), null, null);
        SaveSlotData data = new SaveSlotData(meta, variables, pos, List.of());
        manager.saveSlot("slot_1", data);
    }

    private static JsonObject request(JsonRpcConnection conn, int id, String method, String params)
            throws IOException {
        conn.request(id, method, params == null ? null : JsonParser.parseString(params));
        while (true) {
            JsonRpcConnection.Message msg = conn.read();
            if (msg == null) {
                throw new IOException("Server beendet");
            }
            JsonObject obj = msg.json();
            if (obj != null && obj.has("id") && !obj.has("method") && !obj.get("id").isJsonNull()
                    && obj.get("id").getAsInt() == id) {
                return obj;
            }
        }
    }
}
