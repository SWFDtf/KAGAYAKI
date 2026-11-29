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
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5222}: Initialize, DidOpen, Shutdown und Exit gegen den vJava-Language-Server liefern
 * spezifikationskonforme Antworten (stdio-artige Streams und Socket-Transport).
 */
@Timeout(30)
class LspLifecycleTest {

    /** Testclient: schreibt Anfragen, sammelt Antworten und Benachrichtigungen. */
    private static final class Client {
        private final JsonRpcConnection conn;
        private final List<JsonObject> notifications = new ArrayList<>();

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
                if (o.has("id") && !o.has("method") && !o.get("id").isJsonNull() && o.get("id").getAsInt() == id) {
                    return o;
                }
                notifications.add(o);
            }
        }

        void notify(String method, String params) throws IOException {
            conn.notify(method, params == null ? null : JsonParser.parseString(params));
        }

        JsonObject awaitNotification(String method) throws IOException {
            for (int i = 0; i < notifications.size(); i++) {
                if (notifications.get(i).get("method").getAsString().equals(method)) {
                    return notifications.remove(i);
                }
            }
            while (true) {
                JsonRpcConnection.Message m = conn.read();
                if (m == null) {
                    throw new IOException("Server hat die Verbindung beendet");
                }
                if (m.json().has("method") && m.json().get("method").getAsString().equals(method)) {
                    return m.json();
                }
                notifications.add(m.json());
            }
        }
    }

    private static final String CLIENT_CAPS = """
            {"general": {"positionEncodings": ["utf-16"]},
             "workspace": {"workspaceFolders": true},
             "textDocument": {"documentSymbol": {"hierarchicalDocumentSymbolSupport": true},
                              "publishDiagnostics": {"versionSupport": true},
                              "synchronization": {"dynamicRegistration": false}}}""";

    private static String initParams(Path folder, String caps) {
        String uri = folder.toUri().toString();
        return "{\"processId\": null, \"clientInfo\": {\"name\": \"junit\"}, \"rootUri\": \"" + uri + "\", "
                + "\"capabilities\": " + caps + ", \"workspaceFolders\": [{\"uri\": \"" + uri
                + "\", \"name\": \"spiel\"}]}";
    }

    private static String quote(String s) {
        return new Gson().toJson(s);
    }

    @Test
    void initializeDidOpenShutdownExitFollowTheSpecification(@TempDir Path workspace) throws Exception {
        Files.writeString(workspace.resolve("math.vjava"), """
                module game.math
                pub def clamp(v: Float, lo: Float, hi: Float) -> Float:
                    if v < lo:
                        return lo
                    return v
                """, StandardCharsets.UTF_8);
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            Client client = new Client(new JsonRpcConnection(clientIn, toServer));

            // Vor initialize: Anfragen → ServerNotInitialized, Benachrichtigungen werden verworfen.
            client.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": \"file:///x.vjava\", "
                    + "\"languageId\": \"vjava\", \"version\": 1, \"text\": \"label a:\"}}");
            JsonObject early = client.request(0, "textDocument/documentSymbol",
                    "{\"textDocument\": {\"uri\": \"file:///x.vjava\"}}");
            assertEquals(JsonRpcConnection.SERVER_NOT_INITIALIZED,
                    early.getAsJsonObject("error").get("code").getAsInt());
            assertFalse(server.database().files().contains("file:///x.vjava"));

            // initialize
            JsonObject init = client.request(1, "initialize", initParams(workspace, CLIENT_CAPS));
            assertEquals("2.0", init.get("jsonrpc").getAsString());
            assertFalse(init.has("error"));
            JsonObject caps = init.getAsJsonObject("result").getAsJsonObject("capabilities");
            assertEquals("utf-16", caps.get("positionEncoding").getAsString());
            assertEquals(2, caps.getAsJsonObject("textDocumentSync").get("change").getAsInt());
            assertTrue(caps.getAsJsonObject("textDocumentSync").get("openClose").getAsBoolean());
            assertTrue(caps.get("documentSymbolProvider").getAsBoolean());
            JsonObject wf = caps.getAsJsonObject("workspace").getAsJsonObject("workspaceFolders");
            assertTrue(wf.get("supported").getAsBoolean());
            assertTrue(wf.get("changeNotifications").getAsBoolean());
            JsonObject info = init.getAsJsonObject("result").getAsJsonObject("serverInfo");
            assertEquals(VJavaLanguageServer.NAME, info.get("name").getAsString());
            assertEquals(VJavaLanguageServer.State.RUNNING, server.state());
            assertEquals(List.of(new VJavaLanguageServer.WorkspaceFolder(workspace.toUri().toString(), "spiel")),
                    server.workspaceFolders());
            String mathUri = workspace.resolve("math.vjava").toUri().toString();
            assertTrue(server.database().files().contains(mathUri), "Workspace-Folder wird indiziert");

            JsonObject second = client.request(2, "initialize", initParams(workspace, CLIENT_CAPS));
            assertEquals(JsonRpcConnection.INVALID_REQUEST, second.getAsJsonObject("error").get("code").getAsInt());
            client.notify("initialized", "{}");

            // didOpen mit Typfehler gegen das indizierte Modul → publishDiagnostics (versioniert)
            String uri = workspace.resolve("combat.vjava").toUri().toString();
            String text = "module game.combat\nfrom game.math import clamp\npub def hit(x: Float) -> Int = "
                    + "clamp(x, 0.0, 1.0)\nlabel start:\n    \"Kampf\"\n";
            client.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": \"" + uri + "\", "
                    + "\"languageId\": \"vjava\", \"version\": 1, \"text\": " + quote(text) + "}}");
            JsonObject published = client.awaitNotification("textDocument/publishDiagnostics");
            JsonObject pp = published.getAsJsonObject("params");
            assertEquals(uri, pp.get("uri").getAsString());
            assertEquals(1, pp.get("version").getAsInt());
            JsonArray diags = pp.getAsJsonArray("diagnostics");
            assertEquals(1, diags.size(), diags.toString());
            JsonObject d = diags.get(0).getAsJsonObject();
            assertEquals("TYPE_MISMATCH", d.get("code").getAsString());
            assertEquals(1, d.get("severity").getAsInt());
            assertEquals(2, d.getAsJsonObject("range").getAsJsonObject("start").get("line").getAsInt());
            assertTrue(server.initializedNotified());

            // Hierarchische Dokumentsymbole (ausgehandelt)
            JsonObject symbols = client.request(3, "textDocument/documentSymbol",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}}");
            List<String> names = new ArrayList<>();
            for (JsonElement s : symbols.getAsJsonArray("result")) {
                names.add(s.getAsJsonObject().get("name").getAsString());
                assertTrue(s.getAsJsonObject().has("selectionRange"));
            }
            assertEquals(List.of("game.combat", "hit", "start"), names);

            // Inkrementelle Änderung behebt den Fehler: "-> Int" → "-> Float"
            client.notify("textDocument/didChange", "{\"textDocument\": {\"uri\": \"" + uri + "\", \"version\": 2},"
                    + "\"contentChanges\": [{\"range\": {\"start\": {\"line\": 2, \"character\": 25}, "
                    + "\"end\": {\"line\": 2, \"character\": 28}}, \"text\": \"Float\"}]}");
            JsonObject fixed = client.awaitNotification("textDocument/publishDiagnostics").getAsJsonObject("params");
            assertEquals(2, fixed.get("version").getAsInt());
            assertEquals(0, fixed.getAsJsonArray("diagnostics").size(), fixed.toString());
            assertTrue(server.database().fileText(uri).contains("-> Float = clamp"));

            // Workspace-Folder-Verwaltung
            client.notify("workspace/didChangeWorkspaceFolders", "{\"event\": {\"added\": [{\"uri\": "
                    + "\"file:///tmp/kagayaki-extra\", \"name\": \"extra\"}], \"removed\": [{\"uri\": \""
                    + workspace.toUri() + "\", \"name\": \"spiel\"}]}}");
            JsonObject unknown = client.request(4, "textDocument/frobnicate", "{}");
            assertEquals(JsonRpcConnection.METHOD_NOT_FOUND, unknown.getAsJsonObject("error").get("code").getAsInt());
            assertEquals(List.of(new VJavaLanguageServer.WorkspaceFolder("file:///tmp/kagayaki-extra", "extra")),
                    server.workspaceFolders());

            // shutdown → result null; danach InvalidRequest; exit → Exit-Code 0
            JsonObject shutdown = client.request(5, "shutdown", null);
            assertTrue(shutdown.has("result"), shutdown.toString());
            assertTrue(shutdown.get("result").isJsonNull());
            assertFalse(shutdown.has("error"));
            assertEquals(VJavaLanguageServer.State.SHUTDOWN, server.state());
            JsonObject afterShutdown = client.request(6, "textDocument/documentSymbol",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}}");
            assertEquals(JsonRpcConnection.INVALID_REQUEST,
                    afterShutdown.getAsJsonObject("error").get("code").getAsInt());
            client.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
            assertEquals(VJavaLanguageServer.State.EXITED, server.state());
        } finally {
            exec.shutdownNow();
        }
    }

    @Test
    void exitWithoutShutdownYieldsExitCodeOneAndCapabilitiesFollowClient() throws Exception {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            Client client = new Client(new JsonRpcConnection(clientIn, toServer));
            JsonObject init = client.request(1, "initialize", "{\"processId\": 1, \"rootUri\": null, "
                    + "\"capabilities\": {}}");
            JsonObject caps = init.getAsJsonObject("result").getAsJsonObject("capabilities");
            assertFalse(caps.has("workspace"), "Ohne Client-Unterstützung keine Workspace-Folder-Capability");

            client.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": \"file:///a.vjava\", "
                    + "\"languageId\": \"vjava\", \"version\": 7, \"text\": \"label a:\\n    jump b\\n\"}}");
            JsonObject pd = client.awaitNotification("textDocument/publishDiagnostics").getAsJsonObject("params");
            assertFalse(pd.has("version"), "Version nur bei versionSupport");
            JsonObject symbols = client.request(2, "textDocument/documentSymbol",
                    "{\"textDocument\": {\"uri\": \"file:///a.vjava\"}}");
            assertTrue(symbols.getAsJsonArray("result").get(0).getAsJsonObject().has("location"),
                    "Ohne hierarchische Unterstützung: SymbolInformation");

            toServer.write("Content-Length: 5\r\n\r\n{oops".getBytes(StandardCharsets.UTF_8));
            toServer.flush();
            JsonRpcConnection.Message parseError = client.conn.read();
            assertEquals(JsonRpcConnection.PARSE_ERROR,
                    parseError.json().getAsJsonObject("error").get("code").getAsInt());

            client.notify("exit", null);
            assertEquals(1, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    @Test
    void socketTransportRunsTheSameLifecycle() throws Exception {
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            VJavaLanguageServer server = new VJavaLanguageServer();
            Future<Integer> exit = exec.submit(() -> {
                try (LspTransport t = LspTransport.accept(listener)) {
                    return server.run(t);
                }
            });
            try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), listener.getLocalPort())) {
                Client client = new Client(new JsonRpcConnection(socket.getInputStream(), socket.getOutputStream()));
                JsonObject init = client.request(1, "initialize", "{\"processId\": null, \"capabilities\": "
                        + CLIENT_CAPS + "}");
                assertTrue(init.getAsJsonObject("result").has("capabilities"));
                client.notify("initialized", "{}");
                client.notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": \"file:///s.vjava\", "
                        + "\"languageId\": \"vjava\", \"version\": 1, \"text\": \"def f() -> Int = true\\n\"}}");
                JsonObject pd = client.awaitNotification("textDocument/publishDiagnostics")
                        .getAsJsonObject("params");
                assertEquals("TYPE_MISMATCH", pd.getAsJsonArray("diagnostics").get(0).getAsJsonObject()
                        .get("code").getAsString());
                JsonObject shutdown = client.request(2, "shutdown", null);
                assertTrue(shutdown.get("result").isJsonNull());
                client.notify("exit", null);
                assertEquals(0, exit.get(10, TimeUnit.SECONDS));
            }
        } finally {
            exec.shutdownNow();
        }
    }
}
