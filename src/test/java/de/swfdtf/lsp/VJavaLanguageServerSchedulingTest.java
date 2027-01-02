package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5261}: Verdrahtung des {@link RequestScheduler} im {@link VJavaLanguageServer} mit
 * {@code $/cancelRequest} und interaktiver Vervollständigung unter 100 ms während laufender Hintergrundindexierung.
 */
@Timeout(30)
class VJavaLanguageServerSchedulingTest {

    private static final int BACKGROUND_FILES = 400;

    @Test
    void completionStaysUnder100MsDuringBackgroundIndexing(@TempDir Path dir) throws Exception {
        Path activeWorkspace = Files.createDirectories(dir.resolve("active"));
        Path backgroundDir = Files.createDirectories(dir.resolve("background"));
        for (int i = 0; i < BACKGROUND_FILES; i++) {
            Files.writeString(backgroundDir.resolve("bg_" + i + ".vjava"),
                    ProjectFixtures.scriptFile(i), StandardCharsets.UTF_8);
        }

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
                    "{\"processId\": null, \"rootUri\": \"" + activeWorkspace.toUri() + "\", \"capabilities\": {}}");
            conn.notify("initialized", new JsonObject());

            String uri = activeWorkspace.resolve("scene.vjava").toUri().toString();
            String text = "define lena = Character(\"Lena\")\nimage bg_park = \"bg/park.png\"\n"
                    + "label start:\n    show \n";
            conn.notify("textDocument/didOpen", JsonParser.parseString(
                    "{\"textDocument\": {\"uri\": \"" + uri + "\", \"languageId\": \"vjava\", "
                            + "\"version\": 1, \"text\": " + quote(text) + "}}"));
            // Aufwärm-Anfrage, damit JIT-Effekte das Zeitfenster nicht verzerren.
            JsonObject warm = request(conn, 2, "textDocument/completion",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}, \"position\": {\"line\": 3, \"character\": 9}}");
            assertTrue(warm.getAsJsonArray("result").size() >= 1);

            CompletableFuture<Integer> indexing = server.scheduleBackgroundIndexing(backgroundDir);
            long startNanos = System.nanoTime();
            JsonObject comp = request(conn, 3, "textDocument/completion",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}, \"position\": {\"line\": 3, \"character\": 9}}");
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

            assertFalse(comp.has("error"), comp.toString());
            JsonArray items = comp.getAsJsonArray("result");
            assertTrue(items.size() >= 1, "Vervollständigung nach 'show ' muss Treffer liefern");
            assertTrue(elapsedMillis < 100,
                    "Vervollständigung während Indexierung dauerte " + elapsedMillis + " ms");

            assertEquals(BACKGROUND_FILES, indexing.get(15, TimeUnit.SECONDS));

            request(conn, 4, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    @Test
    void cancelRequestAbortsInFlightWorkspaceDiagnosticWithRequestCancelled(@TempDir Path dir) throws Exception {
        for (int i = 0; i < 120; i++) {
            Files.writeString(dir.resolve("f_" + i + ".vjava"),
                    ProjectFixtures.scriptFile(i), StandardCharsets.UTF_8);
        }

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
                    "{\"processId\": null, \"rootUri\": \"" + dir.toUri() + "\", \"capabilities\": {}}");
            conn.notify("initialized", new JsonObject());

            // Zwei aufwendige Workspace-Diagnosen nacheinander einreihen und die zweite sofort abbrechen.
            conn.request(10, "workspace/diagnostic", new JsonObject());
            conn.request(11, "workspace/diagnostic", new JsonObject());
            conn.notify("$/cancelRequest", JsonParser.parseString("{\"id\": 11}"));

            JsonObject resp10 = null;
            JsonObject resp11 = null;
            while (resp10 == null || resp11 == null) {
                JsonRpcConnection.Message msg = conn.read();
                if (msg == null) {
                    throw new IOException("Server beendet");
                }
                JsonObject obj = msg.json();
                if (obj != null && obj.has("id") && !obj.has("method") && !obj.get("id").isJsonNull()) {
                    int id = obj.get("id").getAsInt();
                    if (id == 10) {
                        resp10 = obj;
                    } else if (id == 11) {
                        resp11 = obj;
                    }
                }
            }
            assertTrue(resp11.has("error"), "Abgebrochene Anfrage 11 muss Fehler -32800 liefern: " + resp11);
            assertEquals(JsonRpcConnection.REQUEST_CANCELLED,
                    resp11.getAsJsonObject("error").get("code").getAsInt());

            request(conn, 12, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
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
