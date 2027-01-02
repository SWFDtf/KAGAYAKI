package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.tools.StudioWindowController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5253}: Code-Lenses über Labels und Start des Spiels am gewählten Label über
 * {@link de.swfdtf.core.StudioBridge#playFromLabel(String)} und {@code workspace/executeCommand}.
 */
@Timeout(30)
class CodeLensStudioBridgeTest {

    private static final String SCRIPT = """
            define anna = Character("Anna")
            label start:
                anna "Anfang"
                jump kapitel_zwei
            label kapitel_zwei:
                anna "Willkommen in Kapitel zwei!"
                return
            label test_smoke:
                anna "Testlauf"
                return
            """;

    @Test
    void playFromLabelCodeLensStartsGameAtTargetLabelViaStudioBridge(@TempDir Path projectDir) throws Exception {
        Path mainFile = projectDir.resolve("main.vjava");
        Files.writeString(mainFile, SCRIPT, StandardCharsets.UTF_8);

        EngineConfig config = EngineConfig.builder().projectDir(projectDir).headless(true).build();
        EngineAPI api = new EngineAPI(config);
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectDir);
        ScriptSession session = new ScriptSession(project, api);
        api.registerService(ScriptSession.class, session);
        session.start();
        assertEquals("start", session.getRuntime().getCurrentLabel());

        StudioWindowController studio = new StudioWindowController();
        studio.init(api, 0L, 0L);

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer().attachLabelPlayer(studio::playFromLabel);
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);

            JsonObject init = request(conn, 1, "initialize",
                    "{\"processId\": null, \"rootUri\": \"" + projectDir.toUri() + "\", \"capabilities\": {}}");
            assertFalse(init.has("error"), init.toString());
            conn.notify("initialized", new JsonObject());

            String uri = mainFile.toUri().toString();
            JsonObject lensesResp = request(conn, 2, "textDocument/codeLens",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}}");
            JsonArray lenses = lensesResp.getAsJsonArray("result");

            JsonObject playCommand = null;
            boolean sawRefCount = false;
            boolean sawRunTest = false;
            for (JsonElement el : lenses) {
                JsonObject cmd = el.getAsJsonObject().getAsJsonObject("command");
                String commandName = cmd.get("command").getAsString();
                JsonArray args = cmd.getAsJsonArray("arguments");
                if (CodeLensProvider.PLAY_FROM_LABEL.equals(commandName)
                        && "kapitel_zwei".equals(args.get(1).getAsString())) {
                    playCommand = cmd;
                } else if (CodeLensProvider.SHOW_REFERENCES.equals(commandName)
                        && "kapitel_zwei".equals(args.get(1).getAsString())) {
                    assertEquals("1 Verweis", cmd.get("title").getAsString());
                    sawRefCount = true;
                } else if (CodeLensProvider.RUN_TEST.equals(commandName)
                        && "test_smoke".equals(args.get(1).getAsString())) {
                    sawRunTest = true;
                }
            }
            assertNotNull(playCommand, "Code-Lens 'Ab hier abspielen' für kapitel_zwei erwartet");
            assertTrue(sawRefCount, "Referenzzähler-Lens erwartet");
            assertTrue(sawRunTest, "Test-Lens für test_smoke erwartet");

            JsonObject execParams = new JsonObject();
            execParams.addProperty("command", playCommand.get("command").getAsString());
            execParams.add("arguments", playCommand.getAsJsonArray("arguments"));
            JsonObject execResp = request(conn, 3, "workspace/executeCommand", execParams.toString());

            assertFalse(execResp.has("error"), execResp.toString());
            assertTrue(execResp.get("result").getAsBoolean());
            assertEquals("kapitel_zwei", session.getRuntime().getCurrentLabel());
            assertNotNull(session.getRuntime().getActiveDialogue());
            assertEquals("Willkommen in Kapitel zwei!", session.getRuntime().getActiveDialogue().interpolatedText());

            JsonObject missingResp = request(conn, 4, "workspace/executeCommand",
                    "{\"command\": \"kagayaki.playFromLabel\", \"arguments\": [\"" + uri + "\", \"gibts_nicht\"]}");
            assertFalse(missingResp.get("result").getAsBoolean());

            request(conn, 5, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            studio.dispose();
            exec.shutdownNow();
        }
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
