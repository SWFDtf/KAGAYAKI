package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.SyntaxExtensionRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Hervorhebung von Plugin-Statements ({@code #5333}) und Einrückungsdiagnose ({@code #5332}) über den Server. */
@Timeout(60)
class LspSyntaxExtensionWiringTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final String TEXT = "label a:\n    quest start \"x\"\n\tpass\n";

    @Test
    void pluginKeywordsAreHighlightedAndMixedIndentationIsReported() throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        SyntaxExtensionRegistry.global().register("quest start {name:string}");
        try {
            exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            Client c = new Client(new JsonRpcConnection(clientIn, toServer));
            c.request(1, "initialize", "{\"capabilities\": {}}");
            c.notify("initialized", null);
            c.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": " + q(URI)
                    + ", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + q(TEXT) + "}}");
            String document = "{\"textDocument\": {\"uri\": " + q(URI) + "}}";

            JsonArray data = c.request(2, "textDocument/semanticTokens/full", document).getAsJsonObject("result")
                    .getAsJsonArray("data");
            int line = 0;
            int column = 0;
            int keywords = 0;
            for (int i = 0; i < data.size(); i += 5) {
                int deltaLine = data.get(i).getAsInt();
                column = deltaLine == 0 ? column + data.get(i + 1).getAsInt() : data.get(i + 1).getAsInt();
                line += deltaLine;
                if (line == 1 && (column == 4 || column == 10)) {
                    assertEquals(5, data.get(i + 3).getAsInt(), "keyword in Spalte " + column);
                    keywords++;
                }
            }
            assertEquals(2, keywords, "quest und start hervorgehoben");

            int mixed = 0;
            for (JsonElement e : c.request(3, "textDocument/diagnostic", document).getAsJsonObject("result")
                    .getAsJsonArray("items")) {
                if (e.getAsJsonObject().get("code").getAsString().equals("MIXED_INDENTATION")) {
                    mixed++;
                }
            }
            assertEquals(1, mixed);
        } finally {
            SyntaxExtensionRegistry.global().unregister("quest", "start");
            exec.shutdownNow();
        }
    }

    private static String q(String s) {
        return new Gson().toJson(s);
    }

    /** Minimaler Testclient: schickt Anfragen und liest, bis die passende Antwort eintrifft. */
    private static final class Client {
        private final JsonRpcConnection conn;

        Client(JsonRpcConnection conn) {
            this.conn = conn;
        }

        JsonObject request(int id, String method, String params) throws IOException {
            conn.request(id, method, params == null ? null : JsonParser.parseString(params));
            while (true) {
                JsonRpcConnection.Message m = conn.read();
                if (m == null) {
                    throw new IOException("Server hat die Verbindung beendet");
                }
                JsonObject o = m.json();
                if (o.has("id") && !o.has("method") && o.get("id").getAsInt() == id) {
                    assertFalse(o.has("error"), "Fehlerantwort auf " + method + ": " + o);
                    return o;
                }
            }
        }

        void notify(String method, String params) throws IOException {
            conn.notify(method, params == null ? null : JsonParser.parseString(params));
        }
    }
}
