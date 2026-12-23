package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #5402} und {@code #5403} über das Protokoll des echten Servers. */
class LspNarrativeFeaturesWiringTest {

    private static final String URI = "file:///proj/anna.vjava";

    @Test
    @Timeout(60)
    void inlineCompletionAndSemanticSearchAreServed() throws Exception {
        String text = EmbeddingCodeSearchTest.ANNA + "\nlabel neu:\n    anna \"Bit\n";
        int line = text.substring(0, text.indexOf("    anna \"Bit\n")).split("\n", -1).length - 1;

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection connection = new JsonRpcConnection(clientIn, toServer);
            request(connection, 1, "initialize", "{\"capabilities\": {}}");
            connection.notify("initialized", new JsonObject());
            JsonObject document = new JsonObject();
            document.addProperty("uri", URI);
            document.addProperty("languageId", "vjava");
            document.addProperty("version", 1);
            document.addProperty("text", text);
            JsonObject open = new JsonObject();
            open.add("textDocument", document);
            connection.notify("textDocument/didOpen", open);

            JsonArray items = request(connection, 2, NarrativeCopilot.METHOD, "{\"textDocument\": {\"uri\": \""
                    + URI + "\"}, \"position\": {\"line\": " + line + ", \"character\": 13}}")
                    .getAsJsonObject("result").getAsJsonArray("items");
            assertTrue(items.toString().contains("te bleib.\\\""), items.toString());

            JsonArray hits = request(connection, 3, EmbeddingCodeSearch.METHOD,
                    "{\"query\": \"" + EmbeddingCodeSearchTest.QUERY + "\"}").getAsJsonArray("result");
            assertTrue(hits.size() > 0 && hits.size() <= 3, hits.toString());
        } finally {
            exec.shutdownNow();
        }
    }

    private static JsonObject request(JsonRpcConnection connection, int id, String method, String params)
            throws IOException {
        connection.request(id, method, JsonParser.parseString(params));
        while (true) {
            JsonRpcConnection.Message message = connection.read();
            if (message == null) {
                throw new IOException("Server hat die Verbindung beendet");
            }
            JsonObject json = message.json();
            if (json.has("id") && !json.has("method") && json.get("id").getAsInt() == id) {
                assertFalse(json.has("error"), json.toString());
                return json;
            }
        }
    }
}
