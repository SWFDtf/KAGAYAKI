package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5381} (Diagnosen-Teil): Ein Client mit {@code locale=ja} erhält die Asset-Diagnose
 * auf Japanisch, ein Client ohne Locale auf Deutsch. Der Ablauf läuft über den echten Server und seine
 * JSON-RPC-Schnittstelle.
 */
@Timeout(30)
class LspLocaleDiagnosticsTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final String SCRIPT =
            "image bg_fehlt = \"assets/images/fehlt.png\"\nlabel start:\n    say \"hallo\"\n";

    @Test
    void japaneseClientReceivesJapaneseAssetDiagnostic(@TempDir Path workspace) throws Exception {
        String items = pullDiagnostics(workspace, "\"locale\": \"ja-JP\", ");

        assertTrue(items.contains("\u30a2\u30bb\u30c3\u30c8\u304c\u898b\u3064\u304b\u308a\u307e\u305b\u3093"
                + ": assets/images/fehlt.png"), items);
    }

    @Test
    void clientWithoutLocaleReceivesGermanDiagnostic(@TempDir Path workspace) throws Exception {
        String items = pullDiagnostics(workspace, "");

        assertTrue(items.contains("Asset nicht gefunden: assets/images/fehlt.png"), items);
    }

    private static String pullDiagnostics(Path workspace, String localeField) throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);
            String rootUri = workspace.toUri().toString();

            call(conn, 1, "initialize", "{" + localeField + "\"processId\": null, \"capabilities\": {}, "
                    + "\"rootUri\": \"" + rootUri + "\"}");
            conn.notify("initialized", JsonParser.parseString("{}"));
            conn.notify("textDocument/didOpen", JsonParser.parseString("{\"textDocument\": {\"uri\": \"" + URI
                    + "\", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + new Gson().toJson(SCRIPT) + "}}"));
            JsonObject report = call(conn, 2, "textDocument/diagnostic",
                    "{\"textDocument\": {\"uri\": \"" + URI + "\"}}").getAsJsonObject("result");

            call(conn, 3, "shutdown", null);
            conn.notify("exit", null);
            exit.get(10, TimeUnit.SECONDS);
            return report.getAsJsonArray("items").toString();
        } finally {
            exec.shutdownNow();
        }
    }

    private static JsonObject call(JsonRpcConnection conn, int id, String method, String params) throws IOException {
        conn.request(id, method, params == null ? null : JsonParser.parseString(params));
        while (true) {
            JsonRpcConnection.Message message = conn.read();
            if (message == null) {
                throw new IOException("Server hat die Verbindung beendet");
            }
            JsonObject json = message.json();
            if (json.has("id") && !json.has("method") && !json.get("id").isJsonNull()
                    && json.get("id").getAsInt() == id) {
                return json;
            }
        }
    }
}
