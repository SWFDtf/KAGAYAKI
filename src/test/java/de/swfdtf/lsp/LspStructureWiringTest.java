package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Verdrahtung der Welle K-5 ({@code #5255}–{@code #5260}) über das Protokoll: Capabilities und die Anfragen
 * Typhierarchie, Falten, Auswahl, Hervorhebung, gekoppeltes Editieren, Dokument-Links, Farbwähler, Asset-Warnung und
 * {@code workspace/willRenameFiles} gegen ein echtes Arbeitsverzeichnis.
 */
@Timeout(60)
class LspStructureWiringTest {

    private static final String TYPES_TEXT = """
            module types
            trait Shape:
                def area() -> Float
            record Circle(r: Float)
            impl Shape for Circle:
                def area() -> Float = self.r
            def count(n: Int) -> Int:
                let total = 0
                total = total + n
                return total
            """;

    private static final String SCENE_TEXT = """
            label start:
                "Das ist {b}fett{/b}"
                $ bg = "bg/park.png"
                $ gone = "bg/gone.png"
                $ tint = "#ff8800"
            """;

    @TempDir
    Path workspace;

    @Test
    void k5FeaturesAreWiredThroughTheProtocol() throws Exception {
        Files.createDirectories(workspace.resolve("bg"));
        Files.writeString(workspace.resolve("bg/park.png"), "png");
        String types = workspace.resolve("types.vjava").toUri().toString();
        String scene = workspace.resolve("scene.vjava").toUri().toString();
        String park = workspace.resolve("bg/park.png").toUri().toString();
        String moved = workspace.resolve("bg2/park.png").toUri().toString();

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            Client c = new Client(new JsonRpcConnection(clientIn, toServer));

            String clientCaps = "{\"workspace\": {\"workspaceFolders\": true, "
                    + "\"fileOperations\": {\"willRename\": true}}}";
            String init = "{\"capabilities\": " + clientCaps + ", \"workspaceFolders\": "
                    + "[{\"uri\": " + q(workspace.toUri().toString()) + ", \"name\": \"ws\"}]}";
            JsonObject caps = c.request(1, "initialize", init).getAsJsonObject("result")
                    .getAsJsonObject("capabilities");
            for (String key : new String[]{"typeHierarchyProvider", "foldingRangeProvider", "selectionRangeProvider",
                "documentHighlightProvider", "linkedEditingRangeProvider", "documentLinkProvider", "colorProvider"}) {
                assertTrue(caps.has(key), "Capability fehlt: " + key);
            }
            assertTrue(caps.getAsJsonObject("workspace").getAsJsonObject("fileOperations")
                    .has("willRename"), "willRename angekündigt");
            assertTrue(caps.getAsJsonObject("workspace").has("workspaceFolders"), "bestehende Capability bleibt");
            c.notify("initialized", null);
            c.notify("textDocument/didOpen", open(types, TYPES_TEXT));
            c.notify("textDocument/didOpen", open(scene, SCENE_TEXT));

            JsonArray prepared = c.request(2, "textDocument/prepareTypeHierarchy", pos(types, 1, 8))
                    .getAsJsonArray("result");
            assertEquals("Shape", prepared.get(0).getAsJsonObject().get("name").getAsString());
            JsonArray subs = c.request(3, "typeHierarchy/subtypes", "{\"item\": " + prepared.get(0) + "}")
                    .getAsJsonArray("result");
            assertEquals("Circle", subs.get(0).getAsJsonObject().get("name").getAsString());
            JsonArray supers = c.request(4, "typeHierarchy/supertypes", "{\"item\": " + subs.get(0) + "}")
                    .getAsJsonArray("result");
            assertEquals("Shape", supers.get(0).getAsJsonObject().get("name").getAsString());

            JsonArray folds = c.request(5, "textDocument/foldingRange", doc(types)).getAsJsonArray("result");
            assertTrue(folds.size() >= 3, folds.toString());

            JsonArray selections = c.request(6, "textDocument/selectionRange", "{\"textDocument\": {\"uri\": "
                    + q(types) + "}, \"positions\": [{\"line\": 8, \"character\": 5}]}").getAsJsonArray("result");
            JsonObject innermost = selections.get(0).getAsJsonObject();
            assertTrue(innermost.has("parent"), "Auswahl lässt sich erweitern");

            JsonArray highlights = c.request(7, "textDocument/documentHighlight", pos(types, 7, 9))
                    .getAsJsonArray("result");
            assertEquals(4, highlights.size());
            assertEquals(3, highlights.get(0).getAsJsonObject().get("kind").getAsInt(), "let ist Write");
            assertEquals(2, highlights.get(2).getAsJsonObject().get("kind").getAsInt(), "Verwendung ist Read");

            JsonObject linked = c.request(8, "textDocument/linkedEditingRange", pos(scene, 1, 14))
                    .getAsJsonObject("result");
            assertEquals(2, linked.getAsJsonArray("ranges").size());

            JsonArray links = c.request(9, "textDocument/documentLink", doc(scene)).getAsJsonArray("result");
            assertEquals(2, links.size());
            assertEquals(park, links.get(0).getAsJsonObject().get("target").getAsString(), "Klick öffnet die Datei");
            assertFalse(links.get(1).getAsJsonObject().has("target"), "fehlende Datei ohne Ziel");

            JsonObject report = c.request(10, "textDocument/diagnostic", doc(scene)).getAsJsonObject("result");
            boolean warned = false;
            for (JsonElement d : report.getAsJsonArray("items")) {
                warned |= "ASSET_LINK_MISSING".equals(d.getAsJsonObject().get("code").getAsString())
                        && d.getAsJsonObject().get("severity").getAsInt() == 2;
            }
            assertTrue(warned, "Warnung für bg/gone.png: " + report);

            JsonArray colors = c.request(11, "textDocument/documentColor", doc(scene)).getAsJsonArray("result");
            assertEquals(1, colors.size());
            JsonObject pick = JsonParser.parseString("{\"red\": 0, \"green\": 0, \"blue\": 1, \"alpha\": 1}")
                    .getAsJsonObject();
            JsonArray presentations = c.request(12, "textDocument/colorPresentation",
                    "{\"textDocument\": {\"uri\": " + q(scene) + "}, \"color\": " + pick + ", \"range\": "
                            + colors.get(0).getAsJsonObject().get("range") + "}").getAsJsonArray("result");
            assertEquals("#0000ff", presentations.get(0).getAsJsonObject().get("label").getAsString());

            JsonObject edit = c.request(13, "workspace/willRenameFiles", "{\"files\": [{\"oldUri\": " + q(park)
                    + ", \"newUri\": " + q(moved) + "}]}").getAsJsonObject("result");
            JsonArray sceneEdits = edit.getAsJsonObject("changes").getAsJsonArray(scene);
            assertEquals("bg2/park.png", sceneEdits.get(0).getAsJsonObject().get("newText").getAsString());
            assertTrue(c.request(14, "workspace/willRenameFiles", "{\"files\": [{\"oldUri\": "
                    + q(workspace.resolve("nichts.txt").toUri().toString()) + ", \"newUri\": "
                    + q(workspace.resolve("etwas.txt").toUri().toString()) + "}]}").get("result").isJsonNull());

            c.request(15, "shutdown", null);
            c.notify("exit", null);
        } finally {
            exec.shutdownNow();
        }
    }

    private static String q(String s) {
        return new Gson().toJson(s);
    }

    private static String open(String uri, String text) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + ", \"languageId\": \"vjava\", \"version\": 1, \"text\": "
                + q(text) + "}}";
    }

    private static String doc(String uri) {
        return "{\"textDocument\": {\"uri\": " + q(uri) + "}}";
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
