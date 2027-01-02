package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.swfdtf.core.StudioBridge;
import de.swfdtf.parser.MacroRegistry;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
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
    /** Standard-Heap-Budget des Servers in Byte (1 GiB, {@code #5264}). */
    public static final long DEFAULT_HEAP_BUDGET_BYTES = 1L << 30;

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
    private final DocumentStore docs = new DocumentStore();
    private final ProjectIndex index;
    private final DiagnosticsProvider diagnostics;
    private final NotebookDocumentSync notebooks = new NotebookDocumentSync();
    private final LspTraceRecorder trace = new LspTraceRecorder();
    private final CompletionEngine completion;
    private final AutoImportCompletion autoImport;
    private final EmbeddedJavaDelegate javaBlocks = new EmbeddedJavaDelegate();
    private final NavigationService navigation;
    private final CallHierarchyProvider callHierarchy;
    private final CodeLensProvider codeLens;
    private final TestDiscoveryProvider testDiscovery;
    private final InlayHintProvider inlayHints;
    private final HoverProvider hover;
    private final SemanticTokensProvider semantic;
    private final SymbolIndex symbolIndex = new SymbolIndex();
    private final SignatureHelpProvider signatures;
    private final CodeActionProvider codeActions;
    private final OrganizeImportsAction organizeImports;
    private final FormattingProvider formatter = new FormattingProvider();
    private final TypeHierarchyProvider typeHierarchy;
    private final StructureRangeProvider structure;
    private final OccurrenceHighlighter occurrences;
    private final AssetLinkProvider assetLinks;
    private final ColorPresentationProvider colors;
    private final FileOperationHandler fileOperations;
    private final Map<String, WorkspaceModel> models = new LinkedHashMap<>();
    private final Map<String, WorkspaceIndexSync> syncs = new LinkedHashMap<>();
    private long symbolRevision;
    private Path indexDirectory;
    private boolean resourceOperations;
    private boolean watchRegistration;
    private boolean inlayRefresh;
    private volatile LiveValueOverlay liveValues;
    private final AtomicInteger liveRequestId = new AtomicInteger(1_000_000);
    private final AtomicLong internalJobSeq = new AtomicLong();
    private final Set<String> backgroundJobIds = ConcurrentHashMap.newKeySet();
    private volatile RequestScheduler scheduler;
    private volatile ServerHealthMonitor healthMonitor;
    private volatile SharedLspRoom sharedRoom;
    private SpeculativeAnalysis speculation;
    private final Map<String, Integer> openDocuments = new LinkedHashMap<>();
    private final List<WorkspaceFolder> folders = new ArrayList<>();
    private State state = State.UNINITIALIZED;
    private boolean shutdownRequested;
    private boolean initializedNotified;
    private final LspSettings settings = new LspSettings();
    private final ServerStatusReport.ErrorLog errors = new ServerStatusReport.ErrorLog();
    private final VirtualDocumentProvider virtualDocuments;
    private boolean showDocumentSupport;
    private int serverRequestId = 1;
    private boolean hierarchicalSymbols;
    private boolean diagnosticVersions;
    private boolean snippetSupport;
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
        this.healthMonitor = new ServerHealthMonitor(db, DEFAULT_HEAP_BUDGET_BYTES);
        this.signatures = new SignatureHelpProvider(db);
        this.codeActions = new CodeActionProvider(db);
        this.organizeImports = new OrganizeImportsAction(db);
        this.index = new ProjectIndex(db);
        this.diagnostics = new DiagnosticsProvider(db, index, this::assetExists);
        this.completion = new CompletionEngine(db, index);
        this.autoImport = new AutoImportCompletion(db);
        this.navigation = new NavigationService(index);
        this.hover = new HoverProvider(index, navigation);
        this.semantic = new SemanticTokensProvider(index);
        this.callHierarchy = new CallHierarchyProvider(index, navigation);
        this.codeLens = new CodeLensProvider(index);
        this.testDiscovery = new TestDiscoveryProvider(index);
        this.inlayHints = new InlayHintProvider(index);
        this.typeHierarchy = new TypeHierarchyProvider(db);
        this.structure = new StructureRangeProvider(db);
        this.occurrences = new OccurrenceHighlighter(db);
        this.assetLinks = new AssetLinkProvider(db, this::resolveAsset);
        this.diagnostics.assetLinks(assetLinks);
        this.diagnostics.assetPathResolver(this::resolveAssetPath);
        this.diagnostics.saveCompatRoots(this::workspaceRoots);
        this.diagnostics.writing(new WritingAssistance(db, index, this::workspaceRoots));
        this.virtualDocuments = new VirtualDocumentProvider(db, index);
        this.colors = new ColorPresentationProvider(db);
        this.fileOperations = new FileOperationHandler(db, () -> folders.stream().map(WorkspaceFolder::uri).toList());
    }

    /**
     * Schaltet die vorausschauende Vorab-Analyse ein ({@code #5421}).
     *
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer enableSpeculativeAnalysis() {
        if (speculation == null) {
            speculation = new SpeculativeAnalysis(mirror -> {
                DiagnosticsProvider provider =
                        new DiagnosticsProvider(mirror, new ProjectIndex(mirror), this::assetExists);
                provider.assetLinks(new AssetLinkProvider(mirror, this::resolveAsset));
                provider.writing(new WritingAssistance(mirror, new ProjectIndex(mirror), this::workspaceRoots));
                return provider;
            });
        }
        return this;
    }

    SpeculativeAnalysis speculation() {
        return speculation;
    }

    /**
     * Zeigt die Werte eines laufenden Spiels als Inlay-Hints an ({@code #5418}). Nach jedem Durchlauf fordert der
     * Server den Editor per {@code workspace/inlayHint/refresh} zum Neuladen auf.
     *
     * @param overlay an die Laufzeit angeschlossenes Overlay
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer liveValues(LiveValueOverlay overlay) {
        this.liveValues = overlay;
        overlay.onUpdate(this::refreshInlayHints);
        return this;
    }

    private void refreshInlayHints() {
        JsonRpcConnection target = connection;
        if (target == null || !inlayRefresh) {
            return;
        }
        try {
            target.request(liveRequestId.incrementAndGet(), "workspace/inlayHint/refresh", null);
        } catch (IOException e) {
            errors.record("workspace/inlayHint/refresh: " + e.getMessage());
        }
    }

    private JsonArray inlayHintsWithLiveValues(String uri, JsonObject range) {
        JsonArray hints = inlayHints.hints(uri, range);
        if (liveValues != null) {
            hints.addAll(liveValues.hints(uri, db.fileText(uri), range));
        }
        return hints;
    }

    /**
     * Setzt den Host-Rückruf für den Befehl „Ab hier abspielen“ ({@code #5253}).
     *
     * @param handler Rückruf, der das Label in der laufenden Anwendung anspringt
     */
    synchronized void playFromLabel(CodeLensProvider.PlayFromLabel handler) {
        codeLens.playFromLabel(handler);
    }

    /**
     * Verbindet den Sprachserver mit einer {@link StudioBridge}, sodass der Code-Lens-Befehl „Ab hier abspielen“
     * ({@code kagayaki.playFromLabel}) die Spielvorschau über die Studio-Bridge direkt am Label startet
     * ({@code #5253}).
     *
     * @param bridge Studio-Bridge oder {@code null} zum Trennen
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer attachStudioBridge(StudioBridge bridge) {
        codeLens.playFromLabel(bridge == null ? null : (uri, label) -> bridge.playFromLabel(label));
        return this;
    }

    /**
     * Setzt das Heap-Budget des Servers für den {@link ServerHealthMonitor} ({@code #5264}).
     *
     * @param heapBudgetBytes Budget in Byte (mindestens 1)
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer withHeapBudget(long heapBudgetBytes) {
        this.healthMonitor = new ServerHealthMonitor(db, heapBudgetBytes);
        return this;
    }

    /**
     * Liefert den Gesundheits- und Speicher-Monitor des Servers ({@code #5264}).
     *
     * @return Monitor für Heap, Cache und Anfragezeiten
     */
    public ServerHealthMonitor healthMonitor() {
        return healthMonitor;
    }

    /**
     * Verbindet den Server mit einem gemeinsamen CRDT-Raum für kollaborative Sitzungen ({@code #5327}).
     *
     * @param room kollaborativer Raum oder {@code null} zum Trennen
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer attachSharedRoom(SharedLspRoom room) {
        this.sharedRoom = room;
        return this;
    }

    /**
     * Startet eine priorisierte Hintergrundindexierung eines Verzeichnisses über den {@link RequestScheduler}
     * ({@code #5261}). Interaktive Anfragen wie {@code textDocument/completion} unterbrechen die Indexierung am
     * nächsten Datei-Checkpoint.
     *
     * @param directory zu indexierendes Verzeichnis
     * @return Zukunft mit der Anzahl indexierter Dateien
     * @throws IllegalStateException wenn der Server nicht läuft
     */
    public CompletableFuture<Integer> scheduleBackgroundIndexing(Path directory) {
        RequestScheduler active = this.scheduler;
        if (active == null) {
            throw new IllegalStateException("Sprachserver läuft nicht");
        }
        String jobId = "bg-index-" + internalJobSeq.incrementAndGet();
        backgroundJobIds.add(jobId);
        return active.submit(jobId, RequestScheduler.Priority.BACKGROUND, ctx -> {
            try {
                return indexDirectoryWithCheckpoints(directory, ctx);
            } finally {
                backgroundJobIds.remove(jobId);
            }
        });
    }

    /**
     * Aktiviert die persistente Indexablage ({@code #5246}): Symbol- und Referenzindex der Arbeitsbereiche werden in
     * diesem Verzeichnis gehalten und beim nächsten Start per Hash-Vergleich nur für geänderte Dateien neu berechnet.
     * Ohne Aufruf arbeitet der Server rein im Speicher.
     *
     * @param directory Verzeichnis für die Indexdateien
     * @return dieser Server
     */
    public synchronized VJavaLanguageServer withIndexDirectory(Path directory) {
        this.indexDirectory = directory;
        diagnostics.cache(QueryCacheSnapshot.open(directory.resolve(QueryCacheSnapshot.FILE_NAME)));
        return this;
    }

    /**
     * Startpunkt: {@code --stdio} (Standard), {@code --socket <port>} (lauscht auf Loopback und bedient einen
     * Client) oder {@code --connect <host>:<port>}.
     *
     * @param args Argumente
     * @throws IOException bei Transportfehlern
     */
    public static void main(String[] args) throws IOException {
        VJavaLanguageServer server = new VJavaLanguageServer().withIndexDirectory(
                Path.of(System.getProperty("user.home", "."), ".kagayaki", "lsp-index"));
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals("--engine-api")) {
                server.engineApi(loadEngineApi(args[i + 1]));
            }
        }
        server.enableSpeculativeAnalysis();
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

    private static Class<?> loadEngineApi(String name) throws IOException {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new IOException("Engine-API nicht gefunden: " + name, e);
        }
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
     * Liefert die aktuellen Benutzereinstellungen ({@code workspace/didChangeConfiguration}).
     *
     * @return Einstellungen des Servers
     */
    public LspSettings settings() {
        return settings;
    }

    /**
     * Liefert den Telemetrie-Recorder des Servers ({@code #5328}); er ist standardmäßig ausgeschaltet.
     *
     * @return Recorder für Anfrage-Latenzen
     */
    public LspTraceRecorder trace() {
        return trace;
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
        RequestScheduler localScheduler = new RequestScheduler();
        this.scheduler = localScheduler;
        try {
            return serve(localScheduler);
        } finally {
            cancelBackgroundJobs(localScheduler);
            try {
                localScheduler.close();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            this.scheduler = null;
            synchronized (this) {
                syncs.values().forEach(WorkspaceIndexSync::close);
                syncs.clear();
            }
        }
    }

    private int serve(RequestScheduler localScheduler) throws IOException {
        while (true) {
            JsonRpcConnection.Message m = connection.read();
            if (m == null) {
                return 1;
            }
            if (m.json() == null) {
                connection.error(null, JsonRpcConnection.PARSE_ERROR, "Parse error: " + m.parseError());
                continue;
            }
            JsonObject msg = m.json();
            if (!msg.has("method")) {
                continue;
            }
            String method = msg.get("method").getAsString();
            JsonElement id = msg.get("id");
            boolean request = id != null && !id.isJsonNull();
            JsonObject params = msg.has("params") && msg.get("params").isJsonObject()
                    ? msg.getAsJsonObject("params") : new JsonObject();

            if ("exit".equals(method)) {
                cancelBackgroundJobs(localScheduler);
                synchronized (this) {
                    state = State.EXITED;
                    return shutdownRequested ? 0 : 1;
                }
            }
            if ("$/cancelRequest".equals(method)) {
                if (params.has("id") && !params.get("id").isJsonNull()) {
                    localScheduler.cancel(requestKey(params.get("id")));
                }
                continue;
            }
            State current = state();
            if (current == State.UNINITIALIZED) {
                if ("initialize".equals(method) && request) {
                    long started = System.nanoTime();
                    try (LspTraceRecorder.Span span = trace.begin(method)) {
                        JsonObject initResult = initialize(params);
                        connection.respond(id, initResult);
                        synchronized (this) {
                            state = State.RUNNING;
                        }
                    } finally {
                        healthMonitor.recordRequest(System.nanoTime() - started);
                        healthMonitor.enforceBudget();
                    }
                } else if (request) {
                    connection.error(id, JsonRpcConnection.SERVER_NOT_INITIALIZED, "Server not initialized");
                }
                continue;
            }
            if (current == State.SHUTDOWN) {
                if (request) {
                    connection.error(id, JsonRpcConnection.INVALID_REQUEST, "Server is shutting down");
                }
                continue;
            }
            if ("shutdown".equals(method) && request) {
                cancelBackgroundJobs(localScheduler);
                CompletableFuture<Void> done = localScheduler.submit(requestKey(id),
                        RequestScheduler.Priority.INTERACTIVE, ctx -> {
                            long started = System.nanoTime();
                            try (LspTraceRecorder.Span span = trace.begin(method)) {
                                synchronized (this) {
                                    state = State.SHUTDOWN;
                                    shutdownRequested = true;
                                }
                                diagnostics.saveCache();
                                connection.respond(id, JsonNull.INSTANCE);
                            } catch (IOException e) {
                                errors.record("shutdown: " + e.getMessage());
                            } finally {
                                healthMonitor.recordRequest(System.nanoTime() - started);
                            }
                            return null;
                        });
                try {
                    done.get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return 1;
                } catch (ExecutionException e) {
                    errors.record("shutdown: " + e.getMessage());
                }
                continue;
            }
            Object jobId = request ? requestKey(id) : "notif-" + internalJobSeq.incrementAndGet();
            CompletableFuture<Void> future = localScheduler.submit(jobId, RequestScheduler.Priority.INTERACTIVE,
                    ctx -> {
                        checkCancelled(ctx);
                        long started = System.nanoTime();
                        try (LspTraceRecorder.Span span = trace.begin(method)) {
                            if (request) {
                                handleRequest(id, method, params, ctx);
                            } else {
                                handleNotification(method, params);
                            }
                        } catch (CancellationException cancelled) {
                            throw cancelled;
                        } catch (IOException e) {
                            errors.record(method + ": " + e.getMessage());
                        } catch (RuntimeException e) {
                            if (request) {
                                sendErrorSafely(id, JsonRpcConnection.INTERNAL_ERROR, String.valueOf(e.getMessage()));
                            }
                        } finally {
                            healthMonitor.recordRequest(System.nanoTime() - started);
                            healthMonitor.enforceBudget();
                        }
                        return null;
                    });
            if (request) {
                future.whenComplete((ignored, err) -> {
                    if (isCancelledFailure(err)) {
                        sendErrorSafely(id, JsonRpcConnection.REQUEST_CANCELLED, "Request cancelled");
                    }
                });
            }
        }
    }

    private void cancelBackgroundJobs(RequestScheduler localScheduler) {
        for (String bgId : List.copyOf(backgroundJobIds)) {
            localScheduler.cancel(bgId);
        }
    }

    private static String requestKey(JsonElement id) {
        if (id.isJsonPrimitive() && id.getAsJsonPrimitive().isNumber()) {
            return "n:" + id.getAsLong();
        }
        return "s:" + id.getAsString();
    }

    private static void checkCancelled(RequestScheduler.Context ctx) {
        if (ctx.isCancelled()) {
            throw new CancellationException("Anfrage abgebrochen");
        }
    }

    private static boolean isCancelledFailure(Throwable err) {
        Throwable cur = err;
        while (cur instanceof CompletionException && cur.getCause() != null) {
            cur = cur.getCause();
        }
        return cur instanceof CancellationException;
    }

    private void sendErrorSafely(JsonElement id, int code, String message) {
        try {
            connection.error(id, code, message);
        } catch (IOException e) {
            errors.record("error-reply: " + e.getMessage());
        }
    }

    private int indexDirectoryWithCheckpoints(Path dir, RequestScheduler.Context ctx) {
        if (dir == null || !Files.isDirectory(dir)) {
            return 0;
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(dir)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".vjava"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            return 0;
        }
        int indexed = 0;
        for (Path p : files) {
            ctx.checkpoint();
            String fileUri = p.toUri().toString();
            if (!openDocuments.containsKey(fileUri)) {
                try {
                    db.setFileText(fileUri, Files.readString(p, StandardCharsets.UTF_8));
                    db.parse(fileUri);
                    indexed++;
                } catch (IOException ignored) {
                    // Nicht lesbare Dateien werden übersprungen.
                }
            }
            if ((indexed & 127) == 0) {
                healthMonitor.enforceBudget();
            }
        }
        healthMonitor.enforceBudget();
        return indexed;
    }

    // =================================================================================================================
    // Dispatch
    // =================================================================================================================

    private void handleRequest(JsonElement id, String method, JsonObject params,
                               RequestScheduler.Context ctx) throws IOException {
        switch (method) {
            case "initialize" -> connection.error(id, JsonRpcConnection.INVALID_REQUEST,
                    "initialize darf nur einmal gesendet werden");
            case "shutdown" -> {
                state = State.SHUTDOWN;
                shutdownRequested = true;
                diagnostics.saveCache();
                connection.respond(id, JsonNull.INSTANCE);
            }
            case "textDocument/documentSymbol" -> reply(id, () -> isVirtual(params)
                    ? virtualDocuments.symbols(uriOf(params)) : documentSymbols(params));
            case VirtualDocumentProvider.METHOD -> reply(id,
                    () -> virtualDocuments.content(params.get("uri").getAsString()));
            case "textDocument/completion" -> reply(id, () -> completionItems(params));
            case "textDocument/hover" -> reply(id, () -> {
                JsonObject h = MacroExpansionHover.hover(db.fileText(uriOf(params)), line(params), character(params));
                if (h == null) {
                    h = hover.hover(uriOf(params), line(params), character(params));
                }
                h = InferredTypeHover.enrich(db, uriOf(params), line(params), character(params), h);
                return h == null ? JsonNull.INSTANCE : h;
            });
            case "textDocument/definition" -> reply(id, () -> isVirtual(params)
                    ? virtualDocuments.definition(uriOf(params), line(params), character(params))
                    : MultiRootResolver.scope(uriOf(params),
                            navigation.definition(uriOf(params), line(params), character(params))));
            case "textDocument/declaration" -> reply(id, () -> MultiRootResolver.scope(uriOf(params),
                    navigation.declaration(uriOf(params), line(params), character(params))));
            case "textDocument/typeDefinition" -> reply(id, () -> MultiRootResolver.scope(uriOf(params),
                    navigation.typeDefinition(uriOf(params), line(params), character(params))));
            case "textDocument/implementation" -> reply(id, () -> MultiRootResolver.scope(uriOf(params),
                    navigation.implementation(uriOf(params), line(params), character(params))));
            case "textDocument/references" -> reply(id, () -> navigation.references(uriOf(params), line(params),
                    character(params), params.getAsJsonObject("context").get("includeDeclaration").getAsBoolean()));
            case "textDocument/prepareCallHierarchy" -> reply(id, () -> callHierarchy.prepare(uriOf(params),
                    line(params), character(params)));
            case "callHierarchy/incomingCalls" -> reply(id, () -> callHierarchy.incoming(
                    params.getAsJsonObject("item")));
            case "textDocument/codeLens" -> reply(id, () -> codeLens.lenses(uriOf(params)));
            case "textDocument/inlayHint" -> reply(id, () -> inlayHintsWithLiveValues(uriOf(params),
                    params.getAsJsonObject("range")));
            case "inlayHint/resolve" -> reply(id, () -> params.has("tooltip") ? params : inlayHints.resolve(params));
            case "kagayaki/test/discover" -> reply(id, () -> testDiscovery.discoverRequest(params));
            case "kagayaki/test/run" -> reply(id, () -> testDiscovery.runRequest(params));
            case StructuralSearchService.METHOD -> reply(id,
                    () -> StructuralSearchService.request(params, db, workspaceRoots()));
            case SharedLspRoom.METHOD_JOIN -> reply(id, () -> collabJoin(params));
            case SharedLspRoom.METHOD_EDIT -> reply(id, () -> collabEdit(params));
            case SharedLspRoom.METHOD_CURSOR -> reply(id, () -> collabCursor(params));
            case SharedLspRoom.METHOD_SYNC -> reply(id, () -> collabSync(params));
            case SharedLspRoom.METHOD_STATE -> reply(id, () -> collabState(params));
            case StoryGraphExport.METHOD -> reply(id, () -> StoryGraphExport.request(workspaceRoots()));
            case ServerStatusReport.METHOD -> reply(id, this::serverStatus);
            case ProblemsSummaryProvider.METHOD -> reply(id, this::problemsSummary);
            case NarrativeCopilot.METHOD -> reply(id, () -> inlineCompletion(params));
            case EmbeddingCodeSearch.METHOD -> reply(id, () -> semanticSearch(params));
            case "workspace/executeCommand" -> executeCommand(id, params);
            case "callHierarchy/outgoingCalls" -> reply(id, () -> callHierarchy.outgoing(
                    params.getAsJsonObject("item")));
            case "textDocument/prepareTypeHierarchy" -> reply(id, () -> typeHierarchy.prepare(uriOf(params),
                    line(params), character(params)));
            case "typeHierarchy/supertypes" -> reply(id, () -> typeHierarchy.supertypes(
                    params.getAsJsonObject("item")));
            case "typeHierarchy/subtypes" -> reply(id, () -> typeHierarchy.subtypes(params.getAsJsonObject("item")));
            case "textDocument/foldingRange" -> reply(id, () -> structure.foldingRanges(uriOf(params)));
            case "textDocument/selectionRange" -> reply(id, () -> structure.selectionRanges(uriOf(params),
                    params.getAsJsonArray("positions")));
            case "textDocument/documentHighlight" -> reply(id, () -> occurrences.highlights(uriOf(params),
                    line(params), character(params)));
            case "textDocument/linkedEditingRange" -> reply(id, () -> occurrences.linkedEditingRanges(uriOf(params),
                    line(params), character(params)));
            case "textDocument/documentLink" -> reply(id, () -> assetLinks.links(uriOf(params)));
            case "textDocument/documentColor" -> reply(id, () -> colors.documentColors(uriOf(params)));
            case "textDocument/colorPresentation" -> reply(id, () -> colors.colorPresentations(uriOf(params),
                    params.getAsJsonObject("color"), params.getAsJsonObject("range")));
            case "workspace/willRenameFiles" -> reply(id, () -> willRenameFiles(params));
            case "textDocument/semanticTokens/full" -> reply(id, () -> semantic.full(uriOf(params)));
            case "textDocument/semanticTokens/full/delta" -> reply(id, () -> semantic.delta(uriOf(params),
                    params.get("previousResultId").getAsString()));
            case "textDocument/diagnostic" -> reply(id, () -> diagnostics.pull(uriOf(params),
                    params.has("previousResultId") ? params.get("previousResultId").getAsString() : null));
            case "workspace/diagnostic" -> workspaceDiagnostic(id, params, ctx);
            case "textDocument/prepareRename" -> reply(id, () -> prepareRename(params));
            case "textDocument/rename" -> reply(id, () -> rename(params));
            case "workspace/symbol" -> reply(id, () -> workspaceSymbols(params));
            case "textDocument/signatureHelp" -> reply(id, () -> signatureHelp(params));
            case "textDocument/codeAction" -> reply(id, () -> codeActions(params));
            case "textDocument/formatting" -> reply(id, () -> textEdits(uriOf(params),
                    formatter.formatting(textOf(uriOf(params)))));
            case "textDocument/rangeFormatting" -> reply(id, () -> {
                String text = textOf(uriOf(params));
                JsonObject range = params.getAsJsonObject("range");
                return textEdits(uriOf(params), formatter.rangeFormatting(text,
                        offsetOf(text, range.getAsJsonObject("start")), offsetOf(text, range.getAsJsonObject("end"))));
            });
            case "textDocument/onTypeFormatting" -> reply(id, () -> {
                String text = textOf(uriOf(params));
                return textEdits(uriOf(params), formatter.onTypeFormatting(text,
                        offsetOf(text, params.getAsJsonObject("position"))));
            });
            default -> connection.error(id, JsonRpcConnection.METHOD_NOT_FOUND, "Unbekannte Methode: " + method);
        }
    }

    /** {@code workspace/executeCommand}; „Makro expandieren“ öffnet das Ergebnis beim Client ({@code #5322}). */
    private void executeCommand(JsonElement id, JsonObject params) throws IOException {
        JsonArray arguments = params.has("arguments") && params.get("arguments").isJsonArray()
                ? params.getAsJsonArray("arguments") : new JsonArray();
        String command = params.get("command").getAsString();
        if (!VirtualDocumentProvider.COMMAND.equals(command)) {
            reply(id, () -> CodeLensProvider.RUN_TEST.equals(command) ? testDiscovery.runCommand(arguments)
                    : codeLens.execute(command, arguments));
            return;
        }
        String uri;
        try {
            uri = virtualDocuments.expand(arguments.get(0).getAsString(), arguments.get(1).getAsInt());
        } catch (IllegalArgumentException | IllegalStateException e) {
            connection.error(id, JsonRpcConnection.INVALID_PARAMS, e.getMessage());
            return;
        }
        connection.respond(id, virtualDocuments.content(uri));
        if (showDocumentSupport) {
            JsonObject show = new JsonObject();
            show.addProperty("uri", uri);
            show.addProperty("takeFocus", true);
            connection.request(++serverRequestId, "window/showDocument", show);
        }
    }

    private static boolean isVirtual(JsonObject params) {
        return uriOf(params).startsWith(VirtualDocumentProvider.SCHEME);
    }

    private void handleNotification(String method, JsonObject params) throws IOException {
        if (speculation != null && !method.equals("textDocument/didChange")) {
            speculation.invalidate();
        }
        if (method.startsWith("textDocument/did") && params.has("textDocument") && isVirtual(params)) {
            return;
        }
        switch (method) {
            case "initialized" -> {
                initializedNotified = true;
                if (watchRegistration) {
                    registerWatchers();
                }
            }
            case "workspace/didChangeConfiguration" -> {
                if (params.has("settings") && params.get("settings").isJsonObject()
                        && params.getAsJsonObject("settings").has("vjava")
                        && params.getAsJsonObject("settings").get("vjava").isJsonObject()) {
                    settings.update(params.getAsJsonObject("settings").getAsJsonObject("vjava"));
                    publishAll();
                }
            }
            case "workspace/didChangeWatchedFiles" -> {
                reloadProjects();
                publishAll();
            }
            case "textDocument/didOpen" -> {
                JsonObject doc = params.getAsJsonObject("textDocument");
                String uri = doc.get("uri").getAsString();
                int version = doc.has("version") ? doc.get("version").getAsInt() : 0;
                String text = doc.get("text").getAsString();
                openDocuments.put(uri, version);
                docs.open(uri, version, text);
                db.setFileText(uri, text);
                publishAll();
            }
            case "textDocument/didChange" -> {
                JsonObject doc = params.getAsJsonObject("textDocument");
                String uri = doc.get("uri").getAsString();
                if (docs.version(uri) < 0) {
                    docs.open(uri, 0, db.fileText(uri));
                }
                int version = doc.has("version") && !doc.get("version").isJsonNull()
                        ? doc.get("version").getAsInt() : docs.version(uri) + 1;
                openDocuments.put(uri, version);
                List<DocumentStore.Change> changes = new ArrayList<>();
                for (JsonElement ce : params.getAsJsonArray("contentChanges")) {
                    changes.add(changeOf(ce.getAsJsonObject()));
                }
                int caret = -1;
                for (VJavaSyntaxTree.Edit edit : docs.change(uri, version, changes)) {
                    db.applyEdit(uri, edit);
                    caret = edit.offset() + edit.insertedText().length();
                }
                publishAll();
                if (speculation != null) {
                    speculation.speculate(uri, caret, db);
                }
            }
            case "textDocument/didClose" -> {
                String uri = params.getAsJsonObject("textDocument").get("uri").getAsString();
                openDocuments.remove(uri);
                docs.close(uri);
                publish(uri, List.of(), null);
                publishAll();
            }
            case "notebookDocument/didOpen" -> notebooks.open(params);
            case "notebookDocument/didChange" -> notebooks.change(params);
            case "notebookDocument/didClose" -> notebooks.close(params);
            case "workspace/didChangeWorkspaceFolders" -> {
                JsonObject event = params.getAsJsonObject("event");
                for (JsonElement r : event.getAsJsonArray("removed")) {
                    String uri = r.getAsJsonObject().get("uri").getAsString();
                    folders.removeIf(f -> f.uri().equals(uri));
                    models.remove(uri);
                    WorkspaceIndexSync removed = syncs.remove(uri);
                    if (removed != null) {
                        removed.close();
                    }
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
        snippetSupport = bool(client, "textDocument", "completion", "completionItem", "snippetSupport");
        showDocumentSupport = bool(client, "window", "showDocument", "support");

        resourceOperations = client.has("workspace") && client.getAsJsonObject("workspace").has("workspaceEdit")
                && client.getAsJsonObject("workspace").getAsJsonObject("workspaceEdit").has("resourceOperations");
        watchRegistration = bool(client, "workspace", "didChangeWatchedFiles", "dynamicRegistration");
        String clientLocale = params.has("locale") && params.get("locale").isJsonPrimitive()
                ? params.get("locale").getAsString() : null;
        diagnostics.setLocale(LspMessageBundle.negotiate(clientLocale));
        if (speculation != null) {
            speculation.setLocale(LspMessageBundle.negotiate(clientLocale));
        }
        inlayRefresh = bool(client, "workspace", "inlayHint", "refreshSupport");

        JsonObject caps = new JsonObject();
        caps.addProperty("positionEncoding", "utf-16");
        JsonObject sync = new JsonObject();
        sync.addProperty("openClose", true);
        sync.addProperty("change", 2);
        caps.add("textDocumentSync", sync);
        caps.addProperty("documentSymbolProvider", true);
        JsonObject completionCaps = new JsonObject();
        JsonArray triggers = new JsonArray();
        triggers.add(" ");
        completionCaps.add("triggerCharacters", triggers);
        caps.add("completionProvider", completionCaps);
        JsonObject notebookSync = new JsonObject();
        JsonArray notebookSelector = new JsonArray();
        JsonObject selector = new JsonObject();
        selector.addProperty("notebookType", "vjava-notebook");
        JsonObject selectorEntry = new JsonObject();
        selectorEntry.add("notebook", selector);
        notebookSelector.add(selectorEntry);
        notebookSync.add("notebookSelector", notebookSelector);
        caps.add("notebookDocumentSync", notebookSync);
        caps.addProperty("hoverProvider", true);
        caps.addProperty("definitionProvider", true);
        caps.addProperty("declarationProvider", true);
        caps.addProperty("typeDefinitionProvider", true);
        caps.addProperty("implementationProvider", true);
        caps.addProperty("referencesProvider", true);
        caps.addProperty("callHierarchyProvider", true);
        JsonObject lensCaps = new JsonObject();
        lensCaps.addProperty("resolveProvider", false);
        caps.add("codeLensProvider", lensCaps);
        JsonObject execCaps = new JsonObject();
        JsonArray commands = stringArray(CodeLensProvider.COMMANDS);
        commands.add(VirtualDocumentProvider.COMMAND);
        execCaps.add("commands", commands);
        caps.add("executeCommandProvider", execCaps);
        JsonObject inlayCaps = new JsonObject();
        inlayCaps.addProperty("resolveProvider", true);
        caps.add("inlayHintProvider", inlayCaps);
        JsonObject legend = new JsonObject();
        legend.add("tokenTypes", stringArray(SemanticTokensProvider.TOKEN_TYPES));
        legend.add("tokenModifiers", stringArray(SemanticTokensProvider.TOKEN_MODIFIERS));
        JsonObject semanticCaps = new JsonObject();
        semanticCaps.add("legend", legend);
        JsonObject semanticFull = new JsonObject();
        semanticFull.addProperty("delta", true);
        semanticCaps.add("full", semanticFull);
        caps.add("semanticTokensProvider", semanticCaps);
        JsonObject diagCaps = new JsonObject();
        diagCaps.addProperty("interFileDependencies", false);
        diagCaps.addProperty("workspaceDiagnostics", true);
        caps.add("diagnosticProvider", diagCaps);
        if (clientFolders) {
            JsonObject wf = new JsonObject();
            wf.addProperty("supported", true);
            wf.addProperty("changeNotifications", true);
            JsonObject ws = new JsonObject();
            ws.add("workspaceFolders", wf);
            caps.add("workspace", ws);
        }
        JsonObject renameCaps = new JsonObject();
        renameCaps.addProperty("prepareProvider", true);
        caps.add("renameProvider", renameCaps);
        caps.addProperty("workspaceSymbolProvider", true);
        addStructureCapabilities(caps, bool(client, "workspace", "fileOperations", "willRename"));
        JsonObject signatureCaps = new JsonObject();
        signatureCaps.add("triggerCharacters", stringArray(List.of("(", ",")));
        caps.add("signatureHelpProvider", signatureCaps);
        JsonObject codeActionCaps = new JsonObject();
        codeActionCaps.add("codeActionKinds", stringArray(List.of("quickfix", "refactor", OrganizeImportsAction.KIND)));
        caps.add("codeActionProvider", codeActionCaps);
        caps.addProperty("documentFormattingProvider", true);
        caps.addProperty("documentRangeFormattingProvider", true);
        JsonObject onType = new JsonObject();
        onType.addProperty("firstTriggerCharacter", "\n");
        caps.add("documentOnTypeFormattingProvider", onType);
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
        if (!loadProject(uri)) {
            indexFolder(uri);
        }
        startIndexSync(uri);
    }

    private void startIndexSync(String uri) {
        Path dir = folderPath(uri);
        if (dir == null || !Files.isDirectory(dir)) {
            return;
        }
        WorkspaceIndexSync old = syncs.remove(uri);
        if (old != null) {
            old.close();
        }
        WorkspaceIndexSync sync = new WorkspaceIndexSync(dir,
                indexDirectory == null ? null : IndexPersistence.indexFileFor(indexDirectory, dir), db, index);
        sync.warmStart();
        if (!watchRegistration) {
            sync.startWatching(changed -> onFilesChanged(uri, changed));
        }
        syncs.put(uri, sync);
    }

    /** Verarbeitet vom Server selbst beobachtete Dateiänderungen (nur ohne Client-seitige Beobachtung). */
    private synchronized void onFilesChanged(String folderUri, Set<Path> changed) {
        WorkspaceIndexSync sync = syncs.get(folderUri);
        if (sync == null || state != State.RUNNING) {
            return;
        }
        WorkspaceModel model = models.get(folderUri);
        if (model != null) {
            model.reload();
        } else if (changed.contains(sync.root())) {
            indexFolder(folderUri);
        } else {
            for (Path p : changed) {
                if (p.toString().endsWith(".vjava") && !openDocuments.containsKey(p.toUri().toString())) {
                    if (Files.isRegularFile(p)) {
                        try {
                            db.setFileText(p.toUri().toString(), Files.readString(p, StandardCharsets.UTF_8));
                        } catch (IOException e) {
                            db.removeFile(p.toUri().toString());
                        }
                    } else {
                        db.removeFile(p.toUri().toString());
                    }
                }
            }
        }
        sync.persist();
        try {
            publishAll();
        } catch (IOException e) {
            // Der Client ist weg; das Ende der Verbindung beendet die Schleife.
        }
    }

    private boolean loadProject(String uri) {
        Path dir = folderPath(uri);
        if (dir == null || !Files.isRegularFile(dir.resolve(WorkspaceModel.FILE_NAME))) {
            return false;
        }
        models.put(uri, new WorkspaceModel(dir, db, openDocuments::containsKey));
        return true;
    }

    private void reloadProjects() {
        for (WorkspaceFolder f : folders) {
            WorkspaceModel model = models.get(f.uri());
            if (model != null) {
                model.reload();
            } else {
                loadProject(f.uri());
            }
        }
    }

    private void registerWatchers() throws IOException {
        JsonObject watcher = new JsonObject();
        watcher.addProperty("globPattern", "**/{" + WorkspaceModel.FILE_NAME + ",*.vjava}");
        JsonArray watchers = new JsonArray();
        watchers.add(watcher);
        JsonObject options = new JsonObject();
        options.add("watchers", watchers);
        JsonObject registration = new JsonObject();
        registration.addProperty("id", "vjava-watch");
        registration.addProperty("method", "workspace/didChangeWatchedFiles");
        registration.add("registerOptions", options);
        JsonArray registrations = new JsonArray();
        registrations.add(registration);
        JsonObject params = new JsonObject();
        params.add("registrations", registrations);
        connection.request(1, "client/registerCapability", params);
    }

    private static Path folderPath(String uri) {
        try {
            return Path.of(URI.create(uri));
        } catch (RuntimeException e) {
            return null;
        }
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

    private static DocumentStore.Change changeOf(JsonObject change) {
        String text = change.get("text").getAsString();
        if (!change.has("range") || change.get("range").isJsonNull()) {
            return DocumentStore.Change.full(text);
        }
        JsonObject range = change.getAsJsonObject("range");
        JsonObject start = range.getAsJsonObject("start");
        JsonObject end = range.getAsJsonObject("end");
        return DocumentStore.Change.range(start.get("line").getAsInt(), start.get("character").getAsInt(),
                end.get("line").getAsInt(), end.get("character").getAsInt(), text);
    }

    /**
     * Trägt die Fähigkeiten der Welle K-5 ein: Typhierarchie, Falten, Auswahl, Hervorhebung, gekoppeltes Editieren,
     * Dokument-Links, Farbwähler und {@code willRename} für Dateien ({@code #5255}–{@code #5260}).
     *
     * @param caps       Server-Capabilities
     * @param willRename {@code true}, wenn der Client {@code workspace/willRenameFiles} unterstützt
     */
    private static void addStructureCapabilities(JsonObject caps, boolean willRename) {
        caps.addProperty("typeHierarchyProvider", true);
        caps.addProperty("foldingRangeProvider", true);
        caps.addProperty("selectionRangeProvider", true);
        caps.addProperty("documentHighlightProvider", true);
        caps.addProperty("linkedEditingRangeProvider", true);
        JsonObject linkCaps = new JsonObject();
        linkCaps.addProperty("resolveProvider", false);
        caps.add("documentLinkProvider", linkCaps);
        caps.addProperty("colorProvider", true);
        if (!willRename) {
            return;
        }
        JsonObject pattern = new JsonObject();
        pattern.addProperty("glob", "**/*");
        JsonObject filter = new JsonObject();
        filter.add("pattern", pattern);
        JsonArray filters = new JsonArray();
        filters.add(filter);
        JsonObject rename = new JsonObject();
        rename.add("filters", filters);
        JsonObject fileOps = new JsonObject();
        fileOps.add("willRename", rename);
        JsonObject ws = caps.has("workspace") ? caps.getAsJsonObject("workspace") : new JsonObject();
        ws.add("fileOperations", fileOps);
        caps.add("workspace", ws);
    }

    /**
     * Beantwortet {@code workspace/willRenameFiles}: zieht Importe, {@code include}-Pfade und Asset-Referenzen nach.
     *
     * @param params Anfrageparameter ({@code files}: Liste aus {@code oldUri}/{@code newUri})
     * @return {@code WorkspaceEdit} oder JSON-{@code null}, wenn nichts nachzuziehen ist
     */
    private JsonElement willRenameFiles(JsonObject params) {
        List<FileOperationHandler.Rename> renames = new ArrayList<>();
        for (JsonElement e : params.getAsJsonArray("files")) {
            JsonObject f = e.getAsJsonObject();
            renames.add(new FileOperationHandler.Rename(f.get("oldUri").getAsString(),
                    f.get("newUri").getAsString()));
        }
        LspWorkspaceEdit edit = fileOperations.willRename(renames);
        return edit.changes().isEmpty() ? JsonNull.INSTANCE : workspaceEdit(edit, Map.of());
    }

    /**
     * Löst einen Asset-Pfad gegen die Arbeitsbereichsordner auf ({@code #5258}).
     *
     * @param asset Asset-Pfad aus der Quelldatei
     * @return Fundort als Datei-URI, fehlend oder nicht prüfbar (ohne Arbeitsbereich)
     */
    private AssetLinkProvider.Resolution resolveAsset(String asset) {
        if (folders.isEmpty()) {
            return AssetLinkProvider.Resolution.unverifiable();
        }
        String relative = asset.startsWith("./") ? asset.substring(2) : asset;
        for (WorkspaceFolder f : folders) {
            try {
                Path candidate = Path.of(URI.create(f.uri())).resolve(relative).normalize();
                if (Files.exists(candidate)) {
                    return AssetLinkProvider.Resolution.found(candidate.toUri().toString());
                }
            } catch (IllegalArgumentException e) {
                // Ungültige URI oder Pfad: dieser Arbeitsbereich kommt als Fundort nicht in Frage.
            }
        }
        return AssetLinkProvider.Resolution.missing();
    }

    private Path resolveAssetPath(String asset) {
        if (folders.isEmpty()) {
            return null;
        }
        String relative = asset.startsWith("./") ? asset.substring(2) : asset;
        Path fallback = null;
        for (WorkspaceFolder f : folders) {
            try {
                Path candidate = Path.of(URI.create(f.uri())).resolve(relative).normalize();
                if (Files.exists(candidate)) {
                    return candidate;
                }
                if (fallback == null) {
                    fallback = candidate;
                }
            } catch (IllegalArgumentException e) {
                // Ungültige URI oder Pfad: dieser Arbeitsbereich kommt als Fundort nicht in Frage.
            }
        }
        return fallback;
    }

    /**
     * Prüft, ob ein Asset-Pfad relativ zu einem Arbeitsbereich existiert. Ohne Arbeitsbereich ist nichts prüfbar,
     * dann gilt jedes Asset als vorhanden.
     *
     * @param asset Asset-Pfad aus der Quelldatei
     * @return {@code true}, wenn gefunden oder nicht prüfbar
     */
    private boolean assetExists(String asset) {
        if (folders.isEmpty()) {
            return true;
        }
        for (WorkspaceFolder f : folders) {
            try {
                if (Files.exists(Path.of(URI.create(f.uri())).resolve(asset))) {
                    return true;
                }
            } catch (IllegalArgumentException e) {
                // Ungültige URI oder Pfad: dieser Arbeitsbereich kommt als Fundort nicht in Frage.
            }
        }
        return false;
    }

    /**
     * Vervollständigung: innerhalb eines Java-Blocks nur Engine-API-Methoden; sonst Symbole, Auto-Import und Snippets.
     * Ein fremdes Symbol erscheint dabei nur einmal, nämlich mit seinem Importvorschlag.
     *
     * @param params Parameter von {@code textDocument/completion}
     * @return CompletionItem-Array
     */
    private JsonArray completionItems(JsonObject params) {
        String uri = uriOf(params);
        int line = line(params);
        int ch = character(params);
        Optional<NotebookDocumentSync.VirtualDocument> cellDoc = notebooks.virtualDocument(uri);
        if (cellDoc.isPresent()) {
            db.setFileText(uri, cellDoc.get().text());
            return completion.complete(uri, line + cellDoc.get().lineOffset(), ch);
        }
        String text = db.fileText(uri);
        if (text == null) {
            return new JsonArray();
        }
        if (EmbeddedJavaDelegate.isInside(text, line, ch)) {
            return javaBlocks.items(text, line, ch);
        }
        JsonArray imports = autoImport.items(uri, line, ch);
        JsonArray snippets = SnippetCompletionSource.items(text, line, ch, snippetSupport);
        Set<String> replaced = new HashSet<>();
        for (JsonElement e : imports) {
            replaced.add(e.getAsJsonObject().get("label").getAsString());
        }
        for (JsonElement e : snippets) {
            replaced.add(e.getAsJsonObject().get("label").getAsString());
        }
        JsonArray out = new JsonArray();
        for (JsonElement e : completion.complete(uri, line, ch)) {
            if (!replaced.contains(e.getAsJsonObject().get("label").getAsString())) {
                out.add(e);
            }
        }
        for (JsonElement e : imports) {
            out.add(e);
        }
        for (JsonElement e : snippets) {
            out.add(e);
        }
        return out;
    }

    /**
     * Setzt die Engine-API, deren öffentliche Methoden in eingebetteten Java-Blöcken vorgeschlagen werden.
     *
     * @param api API-Klasse
     */
    void engineApi(Class<?> api) {
        javaBlocks.engineApi(api);
    }

    private JsonElement inlineCompletion(JsonObject params) {
        String[] lines = textOf(uriOf(params)).split("\n", -1);
        String line = line(params) < lines.length ? lines[line(params)] : "";
        String prefix = line.substring(0, Math.min(character(params), line.length()));
        JsonArray items = new JsonArray();
        new NarrativeCopilot().complete(sourcesByUri(), prefix, 3).forEach(completion -> {
            JsonObject item = new JsonObject();
            item.addProperty("insertText", completion.insertText());
            items.add(item);
        });
        JsonObject result = new JsonObject();
        result.add("items", items);
        return result;
    }

    private JsonElement semanticSearch(JsonObject params) {
        int limit = params.has("limit") ? params.get("limit").getAsInt() : 3;
        JsonArray result = new JsonArray();
        EmbeddingCodeSearch.index(sourcesByUri()).search(params.get("query").getAsString(), limit).forEach(hit -> {
            JsonObject item = new JsonObject();
            item.addProperty("uri", hit.file());
            item.addProperty("line", hit.line());
            item.addProperty("score", hit.score());
            result.add(item);
        });
        return result;
    }

    private Map<String, String> sourcesByUri() {
        Map<String, String> sources = new TreeMap<>();
        db.files().forEach(uri -> sources.put(uri, db.fileText(uri)));
        return sources;
    }

    private static String uriOf(JsonObject params) {
        return params.getAsJsonObject("textDocument").get("uri").getAsString();
    }

    private static int line(JsonObject params) {
        return params.getAsJsonObject("position").get("line").getAsInt();
    }

    private static int character(JsonObject params) {
        return params.getAsJsonObject("position").get("character").getAsInt();
    }

    private static JsonArray stringArray(List<String> values) {
        JsonArray arr = new JsonArray();
        values.forEach(arr::add);
        return arr;
    }

    /** Wurzelordner der Arbeitsbereiche als Dateipfade. */
    private List<Path> workspaceRoots() {
        return folders.stream().map(folder -> Path.of(URI.create(folder.uri()))).toList();
    }

    /** Antwortet mit dem Ergebnis; Analysefehler (z. B. unbekanntes Dokument) werden als Antwortfehler gemeldet. */
    private void reply(JsonElement id, Supplier<JsonElement> result) throws IOException {
        JsonElement value;
        try {
            value = result.get();
        } catch (IllegalArgumentException | IllegalStateException e) {
            errors.record(e.getMessage());
            connection.error(id, JsonRpcConnection.INVALID_PARAMS, e.getMessage());
            return;
        }
        connection.respond(id, value);
    }

    /** Selbstdiagnose für {@code vjava/serverStatus} ({@code #5383}). */
    private JsonObject serverStatus() {
        Runtime runtime = Runtime.getRuntime();
        List<String> roots = new ArrayList<>();
        for (WorkspaceModel model : models.values()) {
            roots.add(model.root().toString());
        }
        return ServerStatusReport.request(new ServerStatusReport.Snapshot(VERSION, state.name(), folders.size(),
                openDocuments.size(), roots, db.files().size(), indexDirectory != null, db.memoCount(),
                runtime.totalMemory() - runtime.freeMemory(), runtime.maxMemory(), errors.recent()));
    }

    /** Projektweite Diagnosezusammenfassung für {@code vjava/problemsSummary} ({@code #5399}). */
    private JsonObject problemsSummary() {
        Map<String, JsonArray> published = new LinkedHashMap<>();
        for (String uri : openDocuments.keySet()) {
            published.put(uri, DiagnosticsProvider.toJson(db.fileText(uri), diagnostics.compute(uri)));
        }
        return ProblemsSummaryProvider.summarize(openDocuments.keySet(), published);
    }

    /**
     * Workspace-Diagnosen ({@code #5361}): geöffnete Dokumente zuerst. Mit {@code partialResultToken} streamt der
     * Server je Datei ein {@code $/progress}-Teilergebnis, die Antwort bleibt dann leer; ohne Token enthält die
     * Antwort alle Dateien.
     */
    private void workspaceDiagnostic(JsonElement id, JsonObject params,
                                     RequestScheduler.Context ctx) throws IOException {
        boolean partial = params.has("partialResultToken") && !params.get("partialResultToken").isJsonNull();
        JsonArray all = new JsonArray();
        List<String> ordered = WorkspaceDiagnosticScheduler.order(db.files(), openDocuments.keySet());
        WorkspaceDiagnosticScheduler.run(ordered, uri -> {
            checkCancelled(ctx);
            return diagnostics.compute(uri);
        }, report -> {
            checkCancelled(ctx);
            JsonObject doc = workspaceReport(report);
            if (!partial) {
                all.add(doc);
                return;
            }
            JsonArray batch = new JsonArray();
            batch.add(doc);
            JsonObject value = new JsonObject();
            value.add("items", batch);
            JsonObject progress = new JsonObject();
            progress.add("token", params.get("partialResultToken"));
            progress.add("value", value);
            connection.notify("$/progress", progress);
        });
        JsonObject result = new JsonObject();
        result.add("items", all);
        connection.respond(id, result);
    }

    private SharedLspRoom requireSharedRoom() {
        SharedLspRoom room = sharedRoom;
        if (room == null) {
            room = new SharedLspRoom();
            sharedRoom = room;
        }
        return room;
    }

    private JsonObject collabJoin(JsonObject params) {
        String uri = params.get("uri").getAsString();
        String site = params.get("site").getAsString();
        String initial = params.has("text") && params.get("text").isJsonPrimitive()
                ? params.get("text").getAsString() : db.fileText(uri);
        return requireSharedRoom().join(uri, site, initial, text -> syncCollabText(uri, text));
    }

    private JsonObject collabEdit(JsonObject params) {
        String uri = params.get("uri").getAsString();
        String site = params.get("site").getAsString();
        String kind = params.get("kind").getAsString();
        int index = params.get("index").getAsInt();
        String text = params.has("text") && params.get("text").isJsonPrimitive()
                ? params.get("text").getAsString() : "";
        int length = params.has("length") && params.get("length").isJsonPrimitive()
                ? params.get("length").getAsInt() : 0;
        boolean deferSync = params.has("deferSync") && params.get("deferSync").isJsonPrimitive()
                && params.get("deferSync").getAsBoolean();
        return requireSharedRoom().edit(uri, site, kind, index, text, length, deferSync);
    }

    private JsonObject collabCursor(JsonObject params) {
        String uri = params.get("uri").getAsString();
        String site = params.get("site").getAsString();
        int index = params.get("index").getAsInt();
        boolean deferSync = params.has("deferSync") && params.get("deferSync").isJsonPrimitive()
                && params.get("deferSync").getAsBoolean();
        return requireSharedRoom().moveCursor(uri, site, index, deferSync);
    }

    private JsonObject collabSync(JsonObject params) {
        String uri = params.get("uri").getAsString();
        return requireSharedRoom().sync(uri);
    }

    private JsonObject collabState(JsonObject params) {
        String uri = params.get("uri").getAsString();
        String site = params.get("site").getAsString();
        return requireSharedRoom().state(uri, site);
    }

    private void syncCollabText(String uri, String text) {
        db.setFileText(uri, text);
        int version = openDocuments.getOrDefault(uri, 0) + 1;
        openDocuments.put(uri, version);
        docs.open(uri, version, text);
    }

    private JsonObject workspaceReport(WorkspaceDiagnosticScheduler.FileReport report) {
        String text = db.fileText(report.uri());
        JsonObject doc = new JsonObject();
        doc.addProperty("kind", "full");
        doc.addProperty("uri", report.uri());
        doc.add("version", openDocuments.containsKey(report.uri())
                ? new JsonPrimitive(openDocuments.get(report.uri())) : JsonNull.INSTANCE);
        doc.addProperty("resultId", DiagnosticsProvider.resultId(text));
        doc.add("items", DiagnosticsProvider.toJson(text, report.diagnostics()));
        return doc;
    }

    private void publishAll() throws IOException {
        for (Map.Entry<String, Integer> e : openDocuments.entrySet()) {
            publish(e.getKey(), speculation == null ? diagnostics.compute(e.getKey())
                    : speculation.diagnostics(e.getKey(), db, diagnostics), e.getValue());
        }
    }

    private void publish(String uri, List<AnalysisDatabase.Diagnostic> items, Integer version)
            throws IOException {
        String text = db.fileText(uri);
        JsonArray arr = DiagnosticsProvider.toJson(text, items);
        JsonObject params = new JsonObject();
        params.addProperty("uri", uri);
        if (diagnosticVersions && version != null) {
            params.addProperty("version", version);
        }
        params.add("diagnostics", arr);
        connection.notify("textDocument/publishDiagnostics", params);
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
        String uri = uriOf(params);
        String text = db.fileText(uri);
        if (text == null) {
            return new JsonArray();
        }
        List<SymbolIndex.DocSymbol> roots = SymbolIndex.documentSymbols(db.parse(uri).syntax());
        JsonArray arr = new JsonArray();
        appendSymbols(arr, uri, text, roots);
        return arr;
    }

    private void appendSymbols(JsonArray arr, String uri, String text, List<SymbolIndex.DocSymbol> symbols) {
        for (SymbolIndex.DocSymbol s : symbols) {
            JsonObject o = new JsonObject();
            o.addProperty("name", s.name());
            o.addProperty("kind", symbolKind(s.kind()));
            JsonObject selection = rangeOf(text, s.nameStart(), s.nameEnd());
            arr.add(o);
            if (hierarchicalSymbols) {
                o.add("range", rangeOf(text, s.start(), s.end()));
                o.add("selectionRange", selection);
                JsonArray children = new JsonArray();
                appendSymbols(children, uri, text, s.children());
                o.add("children", children);
            } else {
                o.add("location", location(uri, selection));
                appendSymbols(arr, uri, text, s.children());
            }
        }
    }

    private static int symbolKind(String kind) {
        return switch (kind) {
            case "module" -> 2;
            case "record" -> 23;
            case "enum" -> 10;
            case "variant" -> 22;
            case "field" -> 8;
            case "variable", "define" -> 13;
            case "label" -> 6;
            default -> 12;
        };
    }

    // =================================================================================================================
    // Rename, Symbole, Signaturhilfe, Code-Actions, Formatierung
    // =================================================================================================================

    private String textOf(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        return text;
    }

    private static int offsetOf(String text, JsonObject position) {
        return LspPositions.offset(text, position.get("line").getAsInt(), position.get("character").getAsInt());
    }

    private static JsonObject rangeOf(String text, int start, int end) {
        int l1 = LspPositions.lineOf(text, start);
        int l2 = LspPositions.lineOf(text, end);
        return range(l1, start - (text.lastIndexOf('\n', start - 1) + 1),
                l2, end - (text.lastIndexOf('\n', end - 1) + 1));
    }

    private static JsonObject location(String uri, JsonObject range) {
        JsonObject location = new JsonObject();
        location.addProperty("uri", uri);
        location.add("range", range);
        return location;
    }

    private JsonArray textEdits(String uri, List<LspWorkspaceEdit.TextEdit> edits) {
        String text = textOf(uri);
        JsonArray arr = new JsonArray();
        for (LspWorkspaceEdit.TextEdit e : edits) {
            JsonObject o = new JsonObject();
            o.add("range", rangeOf(text, e.offset(), e.offset() + e.length()));
            o.addProperty("newText", e.newText());
            arr.add(o);
        }
        return arr;
    }

    private JsonObject workspaceEdit(LspWorkspaceEdit edit, Map<String, String> extra) {
        JsonObject changes = new JsonObject();
        JsonArray documentChanges = new JsonArray();
        edit.changes().forEach((uri, edits) -> {
            String text = extra.containsKey(uri) ? extra.get(uri) : textOf(uri);
            JsonArray arr = new JsonArray();
            for (LspWorkspaceEdit.TextEdit e : edits) {
                JsonObject o = new JsonObject();
                o.add("range", rangeOf(text, e.offset(), e.offset() + e.length()));
                o.addProperty("newText", e.newText());
                arr.add(o);
            }
            changes.add(uri, arr);
            JsonObject document = new JsonObject();
            document.addProperty("uri", uri);
            document.add("version", openDocuments.containsKey(uri)
                    ? new JsonPrimitive(openDocuments.get(uri)) : JsonNull.INSTANCE);
            JsonObject change = new JsonObject();
            change.add("textDocument", document);
            change.add("edits", arr);
            documentChanges.add(change);
        });
        JsonObject result = new JsonObject();
        if (edit.renames().isEmpty()) {
            result.add("changes", changes);
            return result;
        }
        edit.renames().forEach((from, to) -> {
            JsonObject op = new JsonObject();
            op.addProperty("kind", "rename");
            op.addProperty("oldUri", from);
            op.addProperty("newUri", to);
            documentChanges.add(op);
        });
        result.add("documentChanges", documentChanges);
        return result;
    }

    private JsonElement prepareRename(JsonObject params) {
        String uri = uriOf(params);
        String text = textOf(uri);
        return new RenameProvider(db).prepareRename(uri, offsetOf(text, params.getAsJsonObject("position")))
                .<JsonElement>map(t -> {
                    JsonObject o = new JsonObject();
                    o.add("range", rangeOf(text, t.offset(), t.offset() + t.length()));
                    o.addProperty("placeholder", t.name());
                    return o;
                }).orElse(JsonNull.INSTANCE);
    }

    private JsonElement rename(JsonObject params) {
        String uri = uriOf(params);
        Map<String, String> projectFiles = new LinkedHashMap<>();
        for (WorkspaceFolder f : folders) {
            Path dir = folderPath(f.uri());
            Path descriptor = dir == null ? null : dir.resolve("project.vjava.json");
            if (descriptor != null && Files.isRegularFile(descriptor)) {
                try {
                    projectFiles.put(descriptor.toUri().toString(),
                            Files.readString(descriptor, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new IllegalStateException("Nicht lesbar: " + descriptor, e);
                }
            }
        }
        LspWorkspaceEdit edit = new RenameProvider(db, resourceOperations).rename(uri,
                offsetOf(textOf(uri), params.getAsJsonObject("position")), params.get("newName").getAsString(),
                projectFiles);
        return workspaceEdit(edit, projectFiles);
    }

    private JsonElement workspaceSymbols(JsonObject params) {
        if (symbolRevision != db.revision()) {
            symbolIndex.sync(db);
            symbolRevision = db.revision();
        }
        JsonArray arr = new JsonArray();
        for (SymbolIndex.WorkspaceSymbol s : symbolIndex.search(params.get("query").getAsString(), 200)) {
            JsonObject o = new JsonObject();
            o.addProperty("name", s.name());
            o.addProperty("kind", symbolKind(s.kind()));
            o.addProperty("containerName", s.container());
            o.add("location", location(s.file(),
                    rangeOf(textOf(s.file()), s.offset(), s.offset() + s.name().length())));
            arr.add(o);
        }
        return arr;
    }

    private JsonElement signatureHelp(JsonObject params) {
        String uri = uriOf(params);
        return signatures.signatureHelp(uri, offsetOf(textOf(uri), params.getAsJsonObject("position")))
                .<JsonElement>map(s -> {
                    JsonArray parameters = new JsonArray();
                    for (String p : s.parameters()) {
                        JsonObject o = new JsonObject();
                        o.addProperty("label", p);
                        parameters.add(o);
                    }
                    JsonObject signature = new JsonObject();
                    signature.addProperty("label", s.label());
                    signature.add("parameters", parameters);
                    JsonArray list = new JsonArray();
                    list.add(signature);
                    JsonObject help = new JsonObject();
                    help.add("signatures", list);
                    help.addProperty("activeSignature", 0);
                    help.addProperty("activeParameter", s.activeParameter());
                    return help;
                }).orElse(JsonNull.INSTANCE);
    }

    private JsonElement codeActions(JsonObject params) {
        String uri = uriOf(params);
        String text = textOf(uri);
        JsonObject range = params.getAsJsonObject("range");
        JsonArray arr = new JsonArray();
        for (CodeActionProvider.Action a : codeActions.codeActions(uri,
                offsetOf(text, range.getAsJsonObject("start")), offsetOf(text, range.getAsJsonObject("end")))) {
            JsonObject o = new JsonObject();
            o.addProperty("title", a.title());
            o.addProperty("kind", "quickfix");
            o.add("edit", workspaceEdit(a.edit(), Map.of()));
            arr.add(o);
        }
        addOrganizeImports(params, uri, arr);
        addExpandMacro(text, uri, range.getAsJsonObject("start").get("line").getAsInt(), arr);
        return arr;
    }

    /** Ergänzt „Makro expandieren“ auf der Zeile eines Makroaufrufs ({@code #5322}). */
    private static void addExpandMacro(String text, String uri, int line, JsonArray arr) {
        String[] lines = text.split("\n", -1);
        if (line >= lines.length || MacroRegistry.fromSource(text).calledMacro(lines[line]).isEmpty()) {
            return;
        }
        JsonArray arguments = new JsonArray();
        arguments.add(uri);
        arguments.add(line);
        JsonObject command = new JsonObject();
        command.addProperty("title", "Makro expandieren");
        command.addProperty("command", VirtualDocumentProvider.COMMAND);
        command.add("arguments", arguments);
        JsonObject action = new JsonObject();
        action.addProperty("title", "Makro expandieren");
        action.addProperty("kind", "refactor");
        action.add("command", command);
        arr.add(action);
    }

    /** Ergänzt die {@code source.organizeImports}-Action (Welle K-6, {@code #5273}), wenn sie etwas ändern würde. */
    private void addOrganizeImports(JsonObject params, String uri, JsonArray arr) {
        JsonObject context = params.has("context") && params.get("context").isJsonObject()
                ? params.getAsJsonObject("context") : null;
        if (context != null && context.has("only") && context.get("only").isJsonArray()
                && context.getAsJsonArray("only").size() > 0) {
            boolean wanted = false;
            for (JsonElement kind : context.getAsJsonArray("only")) {
                wanted |= kind.getAsString().equals("source") || kind.getAsString().equals(OrganizeImportsAction.KIND);
            }
            if (!wanted) {
                return;
            }
        }
        RefactoringResult organized = organizeImports.organize(uri);
        if (organized.isApplied() && !organized.edit().changes().isEmpty()) {
            JsonObject o = new JsonObject();
            o.addProperty("title", "Imports organisieren");
            o.addProperty("kind", OrganizeImportsAction.KIND);
            o.add("edit", workspaceEdit(organized.edit(), Map.of()));
            arr.add(o);
        }
    }
}
