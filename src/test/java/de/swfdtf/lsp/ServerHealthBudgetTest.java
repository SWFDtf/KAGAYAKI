package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5264}: Der {@link VJavaLanguageServer} überwacht Heap, Cache-Größe und Anfragezeiten
 * über {@link ServerHealthMonitor} und bleibt bei einem 10.000-Dateien-Projekt unter 1 GiB Heap.
 */
@Timeout(60)
class ServerHealthBudgetTest {

    private static final int FILE_COUNT = 10_000;
    private static final long ONE_GIB = 1L << 30;

    @Test
    void serverStaysBelowOneGiBHeapWithTenThousandFilesAndEvictsColdMemos() throws Exception {
        VJavaLanguageServer server = new VJavaLanguageServer();
        AnalysisDatabase db = server.database();
        for (int i = 0; i < FILE_COUNT; i++) {
            db.setFileText("file:///proj/ch" + (i / 100) + "/scene_" + i + ".vjava",
                    ProjectFixtures.scriptFile(i));
        }
        assertEquals(FILE_COUNT, db.files().size());

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);

            JsonObject init = request(conn, 1, "initialize", "{\"processId\": null, \"capabilities\": {}}");
            assertFalse(init.has("error"));
            conn.notify("initialized", new JsonObject());

            for (int i = 0; i < 50; i++) {
                String uri = "file:///proj/ch" + (i / 100) + "/scene_" + (i * 200) + ".vjava";
                JsonObject sym = request(conn, 10 + i, "textDocument/documentSymbol",
                        "{\"textDocument\": {\"uri\": \"" + uri + "\"}}");
                assertFalse(sym.has("error"), sym.toString());
            }

            ServerHealthMonitor.Sample sample = server.healthMonitor().sample();
            assertEquals(ONE_GIB, sample.heapBudgetBytes());
            assertTrue(sample.heapUsedBytes() < ONE_GIB,
                    "Heap überschreitet 1 GiB bei 10.000 Dateien: " + (sample.heapUsedBytes() / (1024 * 1024))
                            + " MiB");
            assertTrue(sample.slowestRequestNanos() > 0, "Anfragezeiten müssen erfasst werden");
            assertTrue(sample.cacheEntries() > 0, "Cache-Einträge müssen gemeldet werden");

            // Enges Budget erzwingt Verdrängung kalter Memos bei weiterer Änderung, ohne Eingaben zu verlieren.
            server.withHeapBudget(1L);
            db.setFileText("file:///proj/ch0/scene_0.vjava", ProjectFixtures.scriptFile(0) + "\n");
            JsonObject diag = request(conn, 200, "textDocument/diagnostic",
                    "{\"textDocument\": {\"uri\": \"file:///proj/ch0/scene_0.vjava\"}}");
            assertFalse(diag.has("error"), diag.toString());
            assertTrue(db.memoCount() < 50, "Kalte Memos müssen bei Budgetüberschreitung verdrängt werden");
            assertEquals(FILE_COUNT, db.files().size(), "Eingabedateien bleiben erhalten");

            request(conn, 201, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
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
