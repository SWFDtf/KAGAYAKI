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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verdrahtungstest über das Protokoll für {@code #5267}–{@code #5272}: Snippets nur mit Client-Unterstützung,
 * Auto-Import als Vorschlag mit Zusatzedit, Engine-API-Methoden in {@code @->{ … }<<}, Asset-Typfehler und
 * Übersetzungsbefunde als Pull-Diagnosen.
 */
@Timeout(60)
class LspK6WiringTest {

    private static final String LIB_URI = "file:///ws/lib.vjava";
    private static final String MAIN_URI = "file:///ws/main.vjava";
    private static final String JAVA_URI = "file:///ws/java.vjava";
    private static final String ASSET_URI = "file:///ws/assets.vjava";
    private static final String TL_URI = "file:///ws/tl/english.vjava";
    private static final String LIB = "module lib\nexport def heilen(x):\n    return x\n";
    private static final String MAIN = "module a\nfrom zzz import y\nlabel start:\n    menu:\n"
            + "    $ hp = heil\n    me\n";
    private static final String JAVA = "label start:\n    @->{ pl }<<\n";
    private static final String ASSETS = "image bg = \"audio/theme.ogg\"\n";
    private static final String TL = "translate english strings:\n    old \"Hallo {name}\"\n    new \"Hello\"\n";
    private static final String CODE_WITH_KEY = "label start:\n    \"Hallo {name}\"\n";
    private static final String[][] DOCS = {
            {LIB_URI, LIB},
            {MAIN_URI, MAIN},
            {JAVA_URI, JAVA},
            {ASSET_URI, ASSETS},
            {TL_URI, TL + CODE_WITH_KEY},
    };

    @Test
    void k6FeaturesAreWiredThroughTheProtocol() throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        server.engineApi(EmbeddedJavaDelegateTest.FakeEngineApi.class);
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            Client c = new Client(new JsonRpcConnection(clientIn, toServer));
            c.request(1, "initialize", "{\"capabilities\": {\"textDocument\": {\"completion\": {\"completionItem\": "
                    + "{\"snippetSupport\": true}}}}}");
            c.notify("initialized", null);
            for (String[] doc : DOCS) {
                c.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": " + q(doc[0])
                        + ", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + q(doc[1]) + "}}");
            }

            JsonArray main = c.request(2, "textDocument/completion", pos(MAIN_URI, 4, 15))
                    .getAsJsonArray("result");
            JsonObject heilen = byLabel(main, "heilen");
            assertEquals(1, heilen.getAsJsonArray("additionalTextEdits").size(), "genau eine Importzeile");

            JsonArray snippets = c.request(3, "textDocument/completion", pos(MAIN_URI, 5, 6))
                    .getAsJsonArray("result");
            assertEquals(15, byLabel(snippets, "menu").get("kind").getAsInt());

            JsonArray java = c.request(4, "textDocument/completion", pos(JAVA_URI, 1, 11))
                    .getAsJsonArray("result");
            assertEquals(1, java.size(), "nur Engine-API-Methoden im Java-Block: " + java);
            assertEquals("playSound", java.get(0).getAsJsonObject().get("label").getAsString());

            JsonArray assetDiags = c.request(5, "textDocument/diagnostic", "{\"textDocument\": {\"uri\": "
                    + q(ASSET_URI) + "}}").getAsJsonObject("result").getAsJsonArray("items");
            assertTrue(hasCode(assetDiags, AssetReferenceChecker.TYPE_MISMATCH), assetDiags.toString());

            JsonArray tlDiags = c.request(6, "textDocument/diagnostic", "{\"textDocument\": {\"uri\": "
                    + q(TL_URI) + "}}").getAsJsonObject("result").getAsJsonArray("items");
            assertTrue(hasCode(tlDiags, LocalizationLinter.PLACEHOLDER), tlDiags.toString());

            c.request(7, "shutdown", null);
            c.notify("exit", null);
        } finally {
            exec.shutdownNow();
        }
    }

    private static boolean hasCode(JsonArray diagnostics, String code) {
        for (JsonElement e : diagnostics) {
            if (e.getAsJsonObject().get("code").getAsString().equals(code)) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject byLabel(JsonArray items, String label) {
        for (JsonElement e : items) {
            if (e.getAsJsonObject().get("label").getAsString().equals(label)) {
                return e.getAsJsonObject();
            }
        }
        throw new AssertionError("Vorschlag fehlt: " + label + " in " + items);
    }

    private static String q(String s) {
        return new Gson().toJson(s);
    }

    private static String pos(String uri, int line, int character) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + "}, \"position\": {\"line\": " + line
                + ", \"character\": " + character + "}}";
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
