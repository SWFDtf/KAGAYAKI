package de.swfdtf.lsp;

import com.google.gson.JsonArray;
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
 * Prüft {@link TestDiscoveryProvider} ({@code #5280}): Tests erscheinen im Test-Explorer-Baum und lassen sich einzeln
 * ausführen, auch über den Sprachserver.
 */
@Timeout(60)
class TestDiscoveryProviderTest {

    private static final String URI_A = "file:///proj/main.vjava";
    private static final String URI_B = "file:///proj/extra.vjava";

    private static final String MAIN = """
            label start:
                "Hallo"
                jump rest

            label rest:
                "Ende"

            label test_gruss:
                $x = 1
                "Test läuft"
                return

            label playthrough_kapitel:
                "Kapitel"
                menu:
                    "Weiter":
                        jump rest
                    "Zurück":
                        jump rest

            label test_kaputt:
                jump gibt_es_nicht
            """;

    private static final String EXTRA = """
            label test_zweite_datei:
                "Zweite"
                return
            """;

    private static ProjectIndex index(String... uriAndText) {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        for (int i = 0; i < uriAndText.length; i += 2) {
            db.setFileText(uriAndText[i], uriAndText[i + 1]);
        }
        return index;
    }

    @Test
    void discoversTestAndPlaythroughLabelsWithPositions() {
        TestDiscoveryProvider p = new TestDiscoveryProvider(index(URI_A, MAIN, URI_B, EXTRA));
        List<TestDiscoveryProvider.TestItem> tests = p.discover();
        assertEquals(List.of(URI_B + "#test_zweite_datei", URI_A + "#test_gruss", URI_A + "#playthrough_kapitel",
                URI_A + "#test_kaputt"), tests.stream().map(TestDiscoveryProvider.TestItem::id).toList());
        TestDiscoveryProvider.TestItem gruss = tests.get(1);
        assertEquals("gruss", gruss.name());
        assertEquals(TestDiscoveryProvider.Kind.TEST, gruss.kind());
        assertEquals(TestDiscoveryProvider.Kind.PLAYTHROUGH, tests.get(2).kind());
        assertEquals(7, gruss.line());
        assertEquals(1, p.discover(URI_B).size());
    }

    @Test
    void producesVsCodeTestTreeAndIntelliJRunConfigurations() {
        TestDiscoveryProvider p = new TestDiscoveryProvider(index(URI_A, MAIN, URI_B, EXTRA));
        JsonObject out = p.discoverRequest(new JsonObject());
        JsonArray tree = out.getAsJsonArray("tree");
        assertEquals(2, tree.size(), "ein Knoten je Datei");
        JsonObject file = tree.get(1).getAsJsonObject();
        assertEquals("main.vjava", file.get("label").getAsString());
        JsonArray children = file.getAsJsonArray("children");
        assertEquals(3, children.size());
        JsonObject first = children.get(0).getAsJsonObject();
        assertEquals(URI_A + "#test_gruss", first.get("id").getAsString());
        assertTrue(first.has("range"));
        assertEquals("test", first.getAsJsonArray("tags").get(0).getAsString());
        JsonObject config = out.getAsJsonArray("runConfigurations").get(1).getAsJsonObject();
        assertEquals("kagayaki.runTest", config.get("command").getAsString());
        assertEquals("test_gruss", config.getAsJsonArray("arguments").get(1).getAsString());
        assertEquals(4, out.getAsJsonArray("tests").size());
    }

    @Test
    void runsEachTestIndividuallyWithItsOwnResult() {
        TestDiscoveryProvider p = new TestDiscoveryProvider(index(URI_A, MAIN, URI_B, EXTRA));
        TestDiscoveryProvider.TestResult ok = p.run(URI_A + "#test_gruss");
        assertEquals(TestDiscoveryProvider.Status.PASSED, ok.status(), ok.message());
        assertTrue(ok.steps() >= 1);

        TestDiscoveryProvider.TestResult broken = p.run(URI_A + "#test_kaputt");
        assertEquals(TestDiscoveryProvider.Status.FAILED, broken.status());
        assertFalse(broken.message().isBlank());

        TestDiscoveryProvider.TestResult play = p.run(URI_A + "#playthrough_kapitel");
        assertEquals(TestDiscoveryProvider.Status.PASSED, play.status(), play.message());
        assertTrue(play.message().contains("Labels besucht"), play.message());

        assertEquals(TestDiscoveryProvider.Status.PASSED, p.run(URI_B + "#test_zweite_datei").status());
        assertEquals(TestDiscoveryProvider.Status.FAILED, p.run(URI_A + "#gibt_es_nicht").status());
    }

    @Test
    void languageServerAnswersDiscoverRunAndExecuteCommand() throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);
            request(conn, 1, "initialize", "{\"capabilities\": {}}");
            conn.notify("initialized", null);
            for (String[] doc : new String[][]{{URI_A, MAIN}, {URI_B, EXTRA}}) {
                JsonObject td = new JsonObject();
                td.addProperty("uri", doc[0]);
                td.addProperty("languageId", "vjava");
                td.addProperty("version", 1);
                td.addProperty("text", doc[1]);
                JsonObject params = new JsonObject();
                params.add("textDocument", td);
                conn.notify("textDocument/didOpen", params);
            }

            JsonObject discovered = request(conn, 2, "kagayaki/test/discover", "{}").getAsJsonObject("result");
            assertEquals(4, discovered.getAsJsonArray("tests").size());
            assertEquals(2, discovered.getAsJsonArray("tree").size());

            JsonObject run = request(conn, 3, "kagayaki/test/run",
                    "{\"ids\": [\"" + URI_A + "#test_gruss\", \"" + URI_A + "#test_kaputt\"]}")
                    .getAsJsonObject("result");
            JsonArray results = run.getAsJsonArray("results");
            assertEquals("passed", results.get(0).getAsJsonObject().get("status").getAsString());
            assertEquals("failed", results.get(1).getAsJsonObject().get("status").getAsString());

            JsonObject viaCommand = request(conn, 4, "workspace/executeCommand",
                    "{\"command\": \"kagayaki.runTest\", \"arguments\": [\"" + URI_B
                            + "\", \"test_zweite_datei\"]}").getAsJsonObject("result");
            assertEquals("passed", viaCommand.get("status").getAsString());

            request(conn, 5, "shutdown", null);
            conn.notify("exit", null);
        } finally {
            exec.shutdownNow();
        }
    }

    private static JsonObject request(JsonRpcConnection conn, int id, String method, String params)
            throws IOException {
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
}
