package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Eigenständiger vJava-Language-Server nach LSP 3.17 über JSON-RPC ({@code #5222}).
 *
 * <p>Reines Java plus Gson (kein LSP4J — keine neuen Abhängigkeiten); Transport über {@link LspTransport}
 * (stdio oder Socket). Lebenszyklus nach Spezifikation: vor {@code initialize} werden Anfragen mit
 * {@code -32002 ServerNotInitialized} beantwortet und Benachrichtigungen verworfen; nach {@code shutdown} werden
 * Anfragen mit {@code -32600 InvalidRequest} abgelehnt; {@code exit} beendet die Schleife mit Exit-Code 0 (nach
 * {@code shutdown}) bzw. 1. Capabilities werden gegen die Client-Fähigkeiten ausgehandelt (Positionskodierung,
 * Workspace-Folder, hierarchische Dokumentsymbole, versionierte Diagnosen). Dokumente werden inkrementell
 * synchronisiert ({@code TextDocumentSyncKind.Incremental}) und in der {@link AnalysisDatabase} analysiert;
 * Diagnosen gehen per {@code textDocument/publishDiagnostics} an den Client.</p>
 */
public final class VJavaLanguageServer {

    /** Servername in {@code serverInfo}. */
    public static final String NAME = "kagayaki-vjava-language-server";
    /** Serverversion in {@code serverInfo}. */
    public static final String VERSION = "1.0.0";

    /** Lebenszyklus-Zustand. */
    public enum State {
        /** Vor {@code initialize}. */
        UNINITIALIZED,
        /** Nach {@code initialize}, Anfragen werden bearbeitet. */
        RUNNING,
        /** Nach {@code shutdown}. */
        SHUTDOWN,
        /** Nach {@code exit}. */
        EXITED
    }

    /**
     * Workspace-Folder.
     *
     * @param uri  URI
     * @param name Anzeigename
     */
    public record WorkspaceFolder(String uri, String name) {
    }

    private final AnalysisDatabase db;
    private final Map<String, Integer> openDocuments = new LinkedHashMap<>();
    private final List<WorkspaceFolder> folders = new ArrayList<>();
    private State state = State.UNINITIALIZED;
    private boolean shutdownRequested;
    private boolean initializedNotified;
    private boolean hierarchicalSymbols;
    private boolean diagnosticVersions;
    private JsonObject serverCapabilities;
    private JsonRpcConnection connection;

    /** Erzeugt einen Server mit eigener Analyse-Datenbank. */
    public VJavaLanguageServer() {
        this(new AnalysisDatabase());
    }

    /**
     * Erzeugt einen Server über einer gegebenen Analyse-Datenbank.
     *
     * @param db Analyse-Datenbank
     */
    public VJavaLanguageServer(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Startpunkt: {@code --stdio} (Standard), {@code --socket <port>} (lauscht auf Loopback und bedient einen
     * Client) oder {@code --connect <host>:<port>}.
     *
     * @param args Argumente
     * @throws IOException bei Transportfehlern
     */
    public static void main(String[] args) throws IOException {
        VJavaLanguageServer server = new VJavaLanguageServer();
        int code;
        if (args.length >= 2 && args[0].equals("--socket")) {
            try (ServerSocket ss = new ServerSocket(Integer.parseInt(args[1]), 1, InetAddress.getLoopbackAddress());
                 LspTransport t = LspTransport.accept(ss)) {
                code = server.run(t);
            }
        } else if (args.length >= 2 && args[0].equals("--connect")) {
            int colon = args[1].lastIndexOf(':');
            try (LspTransport t = LspTransport.connect(args[1].substring(0, colon),
                    Integer.parseInt(args[1].substring(colon + 1)))) {
                code = server.run(t);
            }
        } else {
            try (LspTransport t = LspTransport.stdio()) {
                code = server.run(t);
            }
        }
        System.exit(code);
    }

    /**
     * Liefert die Analyse-Datenbank.
     *
     * @return Datenbank
     */
    public AnalysisDatabase database() {
        return db;
    }

    /**
     * Liefert den Lebenszyklus-Zustand.
     *
     * @return Zustand
     */
    public synchronized State state() {
        return state;
    }

    /**
     * Liefert die aktuellen Workspace-Folder.
     *
     * @return Folder
     */
    public synchronized List<WorkspaceFolder> workspaceFolders() {
        return List.copyOf(folders);
    }

    /**
     * Prüft, ob der Client {@code initialized} gemeldet hat.
     *
     * @return {@code true} nach {@code initialized}
     */
    public synchronized boolean initializedNotified() {
        return initializedNotified;
    }

    /**
     * Liefert die ausgehandelten Server-Capabilities.
     *
     * @return Kopie der Capabilities oder {@code null} vor {@code initialize}
     */
    public synchronized JsonObject serverCapabilities() {
        return serverCapabilities == null ? null : serverCapabilities.deepCopy();
    }

    /**
     * Bedient einen Client bis {@code exit} oder Stromende.
     *
     * @param transport Transport
     * @return Exit-Code: 0 bei {@code exit} nach {@code shutdown}, sonst 1
     * @throws IOException bei Transportfehlern
     */
    public int run(LspTransport transport) throws IOException {
        connection = new JsonRpcConnection(transport.input(), transport.output());
        while (true) {
            JsonRpcConnection.Message m = connection.read();
            if (m == null) {
                return 1;
            }
            if (m.json() == null) {
                connection.error(null, JsonRpcConnection.PARSE_ERROR, "Parse error: " + m.parseError());
                continue;
            }
            handle(m.json());
            synchronized (this) {
                if (state == State.EXITED) {
                    return shutdownRequested ? 0 : 1;
                }
            }
        }
    }

    // =================================================================================================================
    // Dispatch
    // =================================================================================================================

    private synchronized void handle(JsonObject msg) throws IOException {
        if (!msg.has("method")) {
            return;
        }
        String method = msg.get("method").getAsString();
        JsonElement id = msg.get("id");
        boolean request = id != null && !id.isJsonNull();
        JsonObject params = msg.has("params") && msg.get("params").isJsonObject()
                ? msg.getAsJsonObject("params") : new JsonObject();
        if (method.equals("exit")) {
            state = State.EXITED;
            return;
        }
        if (state == State.UNINITIALIZED) {
            if (method.equals("initialize") && request) {
                connection.respond(id, initialize(params));
                state = State.RUNNING;
            } else if (request) {
                connection.error(id, JsonRpcConnection.SERVER_NOT_INITIALIZED, "Server not initialized");
            }
            return;
        }
        if (state == State.SHUTDOWN) {
            if (request) {
                connection.error(id, JsonRpcConnection.INVALID_REQUEST, "Server is shutting down");
            }
            return;
        }
        try {
            if (request) {
                handleRequest(id, method, params);
            } else {
                handleNotification(method, params);
            }
        } catch (RuntimeException e) {
            if (request) {
                connection.error(id, JsonRpcConnection.INTERNAL_ERROR, String.valueOf(e.getMessage()));
            }
        }
    }

    private void handleRequest(JsonElement id, String method, JsonObject params) throws IOException {
        switch (method) {
            case "initialize" -> connection.error(id, JsonRpcConnection.INVALID_REQUEST,
                    "initialize darf nur einmal gesendet werden");
            case "shutdown" -> {
                state = State.SHUTDOWN;
                shutdownRequested = true;
                connection.respond(id, JsonNull.INSTANCE);
            }
            case "textDocument/documentSymbol" -> connection.respond(id, documentSymbols(params));
            default -> connection.error(id, JsonRpcConnection.METHOD_NOT_FOUND, "Unbekannte Methode: " + method);
        }
    }

    private void handleNotification(String method, JsonObject params) throws IOException {
        switch (method) {
            case "initialized" -> initializedNotified = true;
            case "textDocument/didOpen" -> {
                JsonObject doc = params.getAsJsonObject("textDocument");
                String uri = doc.get("uri").getAsString();
                openDocuments.put(uri, doc.has("version") ? doc.get("version").getAsInt() : 0);
                db.setFileText(uri, doc.get("text").getAsString());
                publishAll();
            }
            case "textDocument/didChange" -> {
                JsonObject doc = params.getAsJsonObject("textDocument");
                String uri = doc.get("uri").getAsString();
                if (doc.has("version") && !doc.get("version").isJsonNull()) {
                    openDocuments.put(uri, doc.get("version").getAsInt());
                }
                for (JsonElement ce : params.getAsJsonArray("contentChanges")) {
                    applyChange(uri, ce.getAsJsonObject());
                }
                publishAll();
            }
            case "textDocument/didClose" -> {
                String uri = params.getAsJsonObject("textDocument").get("uri").getAsString();
                openDocuments.remove(uri);
                publish(uri, List.of(), null);
                publishAll();
            }
            case "workspace/didChangeWorkspaceFolders" -> {
                JsonObject event = params.getAsJsonObject("event");
                for (JsonElement r : event.getAsJsonArray("removed")) {
                    String uri = r.getAsJsonObject().get("uri").getAsString();
                    folders.removeIf(f -> f.uri().equals(uri));
                }
                for (JsonElement a : event.getAsJsonArray("added")) {
                    addFolder(a.getAsJsonObject());
                }
                publishAll();
            }
            default -> {
                // Unbekannte Benachrichtigungen (inkl. $/…) werden laut Spezifikation ignoriert.
            }
        }
    }

    // =================================================================================================================
    // initialize & Capability-Aushandlung
    // =================================================================================================================

    private JsonObject initialize(JsonObject params) throws IOException {
        JsonObject client = params.has("capabilities") && params.get("capabilities").isJsonObject()
                ? params.getAsJsonObject("capabilities") : new JsonObject();
        boolean clientFolders = bool(client, "workspace", "workspaceFolders");
        hierarchicalSymbols = bool(client, "textDocument", "documentSymbol", "hierarchicalDocumentSymbolSupport");
        diagnosticVersions = bool(client, "textDocument", "publishDiagnostics", "versionSupport");

        JsonObject caps = new JsonObject();
        caps.addProperty("positionEncoding", "utf-16");
        JsonObject sync = new JsonObject();
        sync.addProperty("openClose", true);
        sync.addProperty("change", 2);
        caps.add("textDocumentSync", sync);
        caps.addProperty("documentSymbolProvider", true);
        if (clientFolders) {
            JsonObject wf = new JsonObject();
            wf.addProperty("supported", true);
            wf.addProperty("changeNotifications", true);
            JsonObject ws = new JsonObject();
            ws.add("workspaceFolders", wf);
            caps.add("workspace", ws);
        }
        serverCapabilities = caps;

        if (params.has("workspaceFolders") && params.get("workspaceFolders").isJsonArray()) {
            for (JsonElement f : params.getAsJsonArray("workspaceFolders")) {
                addFolder(f.getAsJsonObject());
            }
        } else if (params.has("rootUri") && !params.get("rootUri").isJsonNull()) {
            JsonObject f = new JsonObject();
            String root = params.get("rootUri").getAsString();
            f.addProperty("uri", root);
            f.addProperty("name", root.substring(root.lastIndexOf('/') + 1));
            addFolder(f);
        }

        JsonObject result = new JsonObject();
        result.add("capabilities", caps.deepCopy());
        JsonObject info = new JsonObject();
        info.addProperty("name", NAME);
        info.addProperty("version", VERSION);
        result.add("serverInfo", info);
        return result;
    }

    private static boolean bool(JsonObject root, String... path) {
        JsonElement cur = root;
        for (String p : path) {
            if (cur == null || !cur.isJsonObject() || !cur.getAsJsonObject().has(p)) {
                return false;
            }
            cur = cur.getAsJsonObject().get(p);
        }
        return cur != null && cur.isJsonPrimitive() && cur.getAsBoolean();
    }

    private void addFolder(JsonObject f) {
        String uri = f.get("uri").getAsString();
        String name = f.has("name") ? f.get("name").getAsString() : uri;
        folders.removeIf(existing -> existing.uri().equals(uri));
        folders.add(new WorkspaceFolder(uri, name));
        indexFolder(uri);
    }

    /** Lädt alle {@code .vjava}-Dateien eines {@code file:}-Folders, die nicht geöffnet sind, in die Datenbank. */
    private void indexFolder(String uri) {
        Path dir;
        try {
            dir = Path.of(URI.create(uri));
        } catch (RuntimeException e) {
            return;
        }
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.filter(x -> x.toString().endsWith(".vjava")).sorted().toList()) {
                String fileUri = p.toUri().toString();
                if (!openDocuments.containsKey(fileUri)) {
                    db.setFileText(fileUri, Files.readString(p, StandardCharsets.UTF_8));
                }
            }
        } catch (IOException e) {
            // Nicht lesbare Folder werden übersprungen; geöffnete Dokumente bleiben maßgeblich.
        }
    }

    // =================================================================================================================
    // Dokumente & Diagnosen
    // =================================================================================================================

    private void applyChange(String uri, JsonObject change) {
        String text = db.fileText(uri);
        if (!change.has("range") || change.get("range").isJsonNull() || text == null) {
            db.setFileText(uri, change.get("text").getAsString());
            return;
        }
        JsonObject range = change.getAsJsonObject("range");
        int start = offset(text, range.getAsJsonObject("start"));
        int end = offset(text, range.getAsJsonObject("end"));
        db.applyEdit(uri, new VJavaSyntaxTree.Edit(start, Math.max(0, end - start), change.get("text").getAsString()));
    }

    /** Wandelt eine LSP-Position (0-basiert, UTF-16-Code-Units) in einen String-Offset um. */
    static int offset(String text, JsonObject position) {
        int line = position.get("line").getAsInt();
        int character = position.get("character").getAsInt();
        int off = 0;
        for (int l = 0; l < line && off < text.length(); l++) {
            int nl = text.indexOf('\n', off);
            if (nl < 0) {
                return text.length();
            }
            off = nl + 1;
        }
        int lineEnd = text.indexOf('\n', off);
        if (lineEnd < 0) {
            lineEnd = text.length();
        }
        return Math.min(off + character, lineEnd);
    }

    private void publishAll() throws IOException {
        for (Map.Entry<String, Integer> e : openDocuments.entrySet()) {
            publish(e.getKey(), db.diagnostics(e.getKey()), e.getValue());
        }
    }

    private void publish(String uri, List<AnalysisDatabase.Diagnostic> diagnostics, Integer version)
            throws IOException {
        String text = db.fileText(uri);
        JsonArray arr = new JsonArray();
        for (AnalysisDatabase.Diagnostic d : diagnostics) {
            JsonObject o = new JsonObject();
            int line = Math.max(0, d.line() - 1);
            int col = Math.max(0, d.column() - 1);
            int lineLength = lineLength(text, line);
            o.add("range", range(line, Math.min(col, lineLength), line, Math.max(lineLength, col)));
            o.addProperty("severity", d.severity() == AnalysisDatabase.Severity.ERROR ? 1 : 2);
            o.addProperty("code", d.code());
            o.addProperty("source", "vjava");
            o.addProperty("message", d.message());
            arr.add(o);
        }
        JsonObject params = new JsonObject();
        params.addProperty("uri", uri);
        if (diagnosticVersions && version != null) {
            params.addProperty("version", version);
        }
        params.add("diagnostics", arr);
        connection.notify("textDocument/publishDiagnostics", params);
    }

    private static int lineLength(String text, int line) {
        if (text == null) {
            return 0;
        }
        String[] lines = text.split("\n", -1);
        return line < lines.length ? lines[line].replace("\r", "").length() : 0;
    }

    private static JsonObject range(int l1, int c1, int l2, int c2) {
        JsonObject r = new JsonObject();
        r.add("start", position(l1, c1));
        r.add("end", position(l2, c2));
        return r;
    }

    private static JsonObject position(int line, int character) {
        JsonObject p = new JsonObject();
        p.addProperty("line", line);
        p.addProperty("character", character);
        return p;
    }

    private JsonArray documentSymbols(JsonObject params) {
        String uri = params.getAsJsonObject("textDocument").get("uri").getAsString();
        JsonArray arr = new JsonArray();
        if (db.fileText(uri) == null) {
            return arr;
        }
        for (AnalysisDatabase.Symbol s : db.symbols(uri)) {
            int line = s.line() - 1;
            int col = s.column() - 1;
            JsonObject range = range(line, col, line, col + s.name().length());
            JsonObject o = new JsonObject();
            o.addProperty("name", s.name());
            o.addProperty("kind", symbolKind(s.kind()));
            if (hierarchicalSymbols) {
                o.add("range", range);
                o.add("selectionRange", range.deepCopy());
            } else {
                JsonObject loc = new JsonObject();
                loc.addProperty("uri", uri);
                loc.add("range", range);
                o.add("location", loc);
            }
            arr.add(o);
        }
        return arr;
    }

    private static int symbolKind(String kind) {
        return switch (kind) {
            case "module" -> 2;
            case "record" -> 23;
            case "enum" -> 10;
            case "variable", "define" -> 13;
            case "label" -> 6;
            default -> 12;
        };
    }
}
