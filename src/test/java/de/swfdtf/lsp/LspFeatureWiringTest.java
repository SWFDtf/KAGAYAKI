package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Verdrahtung der Sprachfunktionen im Server über das Protokoll: Capabilities, Vervollständigung, Hover,
 * Navigation, semantische Token mit Delta, Pull-Diagnosen und inkrementelles {@code didChange}.
 */
@Timeout(60)
class LspFeatureWiringTest {

    private static final String URI = "file:///proj/main.vjava";
    private static final List<String> CAPABILITIES = List.of("completionProvider", "hoverProvider",
            "definitionProvider", "declarationProvider", "typeDefinitionProvider", "implementationProvider",
            "referencesProvider", "semanticTokensProvider", "diagnosticProvider");
    private static final String TEXT = """
            define sofie = Character("Sofie")
            image sofie happy = "assets/images/sofie_happy.png"
            /// Startet die Szene.
            label start:
                show sofie happy at center
                jump ziel
            label ziel:
                call start(1)
            """;

    @Test
    void featuresAreWiredThroughTheProtocol() throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            exec.submit(() -> server.run(de.swfdtf.lsp.LspTransport.of(serverIn, toClient)));
            Client c = new Client(new JsonRpcConnection(clientIn, toServer));

            JsonObject init = c.request(1, "initialize", "{\"capabilities\": {}}");
            JsonObject caps = init.getAsJsonObject("result").getAsJsonObject("capabilities");
            for (String key : CAPABILITIES) {
                assertTrue(caps.has(key), "Capability fehlt: " + key);
            }
            assertEquals(10, caps.getAsJsonObject("semanticTokensProvider").getAsJsonObject("legend")
                    .getAsJsonArray("tokenTypes").size());
            c.notify("initialized", null);
            c.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": " + q(URI)
                    + ", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + q(TEXT) + "}}");

            JsonArray items = c.request(2, "textDocument/completion", pos(URI, 4, 9)).getAsJsonArray("result");
            boolean sofie = false;
            for (JsonElement e : items) {
                JsonObject item = e.getAsJsonObject();
                assertFalse(item.get("detail").getAsString().equals("label"), "Labels nicht nach show: " + item);
                sofie |= item.get("label").getAsString().equals("sofie");
            }
            assertTrue(sofie, "Charakter nach show vorgeschlagen");

            JsonObject hover = c.request(3, "textDocument/hover", pos(URI, 5, 10)).getAsJsonObject("result");
            assertTrue(hover.getAsJsonObject("contents").get("value").getAsString().contains("label ziel:"));

            JsonArray defs = c.request(4, "textDocument/definition", pos(URI, 5, 10)).getAsJsonArray("result");
            assertEquals(6, defs.get(0).getAsJsonObject().getAsJsonObject("range").getAsJsonObject("start")
                    .get("line").getAsInt());

            JsonArray refs = c.request(5, "textDocument/references", refsParams(URI, 5, 10, true))
                    .getAsJsonArray("result");
            assertEquals(2, refs.size(), "Deklaration und jump-Stelle");

            JsonObject full = c.request(6, "textDocument/semanticTokens/full", "{\"textDocument\": {\"uri\": "
                    + q(URI) + "}}").getAsJsonObject("result");
            assertTrue(full.getAsJsonArray("data").size() > 0);

            String range = "{\"start\": {\"line\": 7, \"character\": 10}, \"end\": {\"line\": 7, \"character\": 10}}";
            c.notify("textDocument/didChange", "{\"textDocument\": {\"uri\": " + q(URI)
                    + ", \"version\": 2}, \"contentChanges\": [{\"range\": " + range + ", \"text\": \"x\"}]}");
            JsonObject delta = c.request(7, "textDocument/semanticTokens/full/delta",
                    "{\"textDocument\": {\"uri\": " + q(URI) + "}, \"previousResultId\": "
                    + q(full.get("resultId").getAsString()) + "}").getAsJsonObject("result");
            assertEquals(1, delta.getAsJsonArray("edits").size(), "genau ein Edit nach Einzelzeichen-Änderung");

            JsonObject d1 = c.request(8, "textDocument/diagnostic", "{\"textDocument\": {\"uri\": " + q(URI) + "}}")
                    .getAsJsonObject("result");
            assertEquals("full", d1.get("kind").getAsString());
            JsonObject d2 = c.request(9, "textDocument/diagnostic", "{\"textDocument\": {\"uri\": " + q(URI)
                    + "}, \"previousResultId\": " + q(d1.get("resultId").getAsString()) + "}")
                    .getAsJsonObject("result");
            assertEquals("unchanged", d2.get("kind").getAsString());

            c.request(10, "shutdown", null);
            c.notify("exit", null);
        } finally {
            exec.shutdownNow();
        }
    }

    private static String q(String s) {
        return new Gson().toJson(s);
    }

    private static String pos(String uri, int line, int character) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + "}, \"position\": {\"line\": " + line
                + ", \"character\": " + character + "}}";
    }

    private static String refsParams(String uri, int line, int character, boolean decl) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + "}, \"position\": {\"line\": " + line
                + ", \"character\": " + character + "}, \"context\": {\"includeDeclaration\": " + decl + "}}";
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
