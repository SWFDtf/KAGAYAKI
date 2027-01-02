package de.swfdtf.liveops;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Selbst hostbarer Referenz-Ingest-Server ({@code #5835}) für Ereignisse, Frame-Aggregate und das Dashboard.
 *
 * <p>Lauscht ausschließlich auf dem Loopback-Interface ({@code 127.0.0.1}). Alle Anfragen werden von einem einzigen
 * Arbeitsthread verarbeitet; Anfragekörper sind auf {@link #MAX_BODY_BYTES} begrenzt. Ungültige Eingaben werden
 * abgewiesen, nie verarbeitet.
 *
 * <p>Endpunkte: {@code POST /v1/events} (NDJSON), {@code POST /v1/histograms} (Frame-Aggregat),
 * {@code GET /v1/dashboard} (JSON).
 */
public final class IngestServer implements AutoCloseable {

    /** Obergrenze eines Anfragekörpers in Bytes. */
    public static final int MAX_BODY_BYTES = 64 * 1024;

    /** Pfad für Dashboard-Abfragen. */
    public static final String DASHBOARD_PATH = "/v1/dashboard";

    /** Pfad für Frame-Aggregate. */
    public static final String HISTOGRAMS_PATH = "/v1/histograms";

    private final IngestPipeline pipeline;
    private final HttpServer server;
    private final ExecutorService executor;

    /**
     * Startet den Server auf dem Loopback-Interface.
     *
     * @param pipeline Verarbeitung der Anfragen
     * @param port Port, {@code 0} für einen freien Port
     * @throws IOException wenn der Port nicht geöffnet werden kann
     */
    public IngestServer(IngestPipeline pipeline, int port) throws IOException {
        this.pipeline = pipeline;
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "kagayaki-ingest");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(executor);
        server.createContext(TelemetryRecorder.EVENTS_PATH, exchange -> handlePost(exchange,
                body -> {
                    IngestPipeline.Result result = pipeline.ingestEvents(body);
                    return new Reply(202, "{\"accepted\":" + result.accepted() + ",\"rejected\":"
                            + result.rejected() + "}");
                }));
        server.createContext(HISTOGRAMS_PATH, exchange -> handlePost(exchange,
                body -> new Reply(pipeline.ingestHistogram(body) ? 202 : 400, "{}")));
        server.createContext("/" + PrivacyRequests.EXPORT_PATH, exchange -> handlePost(exchange,
                this::handlePrivacyExport));
        server.createContext("/" + PrivacyRequests.DELETION_PATH, exchange -> handlePost(exchange,
                this::handlePrivacyDelete));
        server.createContext(DASHBOARD_PATH, this::handleDashboard);
        server.start();
    }

    /**
     * Tatsächlich gebundener Port.
     *
     * @return Port
     */
    public int port() {
        return server.getAddress().getPort();
    }

    /**
     * Stoppt den Server und seinen Arbeitsthread.
     */
    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }

    /**
     * Startet den Server eigenständig: {@code <port> <datei.ndjson>}.
     *
     * @param args Port (Standard 8080) und Speicherdatei (Standard {@code ingest-events.ndjson})
     * @throws IOException bei Start- oder Schreibfehlern
     * @throws InterruptedException wenn der Haltepunkt unterbrochen wird
     */
    public static void main(String[] args) throws IOException, InterruptedException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path file = Path.of(args.length > 1 ? args[1] : "ingest-events.ndjson");
        EventStore store = new EventStore.FileStore(file);
        IngestServer ingest = new IngestServer(new IngestPipeline(store), port);
        System.out.println("kagayaki-ingest auf 127.0.0.1:" + ingest.port() + ", Speicher " + file);
        new CountDownLatch(1).await();
    }

    private Reply handlePrivacyExport(String body) throws IOException {
        String id = parseInstallationId(body);
        if (id == null) {
            return new Reply(400, "{\"error\":\"invalid_installation_id\"}");
        }
        return new Reply(200, pipeline.exportByInstallationId(id));
    }

    private Reply handlePrivacyDelete(String body) throws IOException {
        String id = parseInstallationId(body);
        if (id == null) {
            return new Reply(400, "{\"error\":\"invalid_installation_id\"}");
        }
        long deleted = pipeline.deleteByInstallationId(id);
        return new Reply(200, "{\"installationId\":\"" + id + "\",\"deleted\":" + deleted + "}");
    }

    private static String parseInstallationId(String body) {
        try {
            JsonElement el = JsonParser.parseString(body);
            if (!el.isJsonObject()) {
                return null;
            }
            JsonObject obj = el.getAsJsonObject();
            JsonElement id = obj.get("installationId");
            if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) {
                return null;
            }
            String value = id.getAsString().strip();
            if (value.isEmpty() || value.length() > 64 || value.indexOf('"') >= 0 || value.indexOf('\\') >= 0) {
                return null;
            }
            return value;
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    private void handleDashboard(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, new Reply(405, "{\"error\":\"method\"}"));
            return;
        }
        respond(exchange, new Reply(200, pipeline.dashboardJson()));
    }

    private void handlePost(HttpExchange exchange, Route route) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, new Reply(405, "{\"error\":\"method\"}"));
            return;
        }
        byte[] raw = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (raw.length > MAX_BODY_BYTES) {
            respond(exchange, new Reply(413, "{\"error\":\"too_large\"}"));
            return;
        }
        respond(exchange, route.apply(new String(raw, StandardCharsets.UTF_8)));
    }

    private static void respond(HttpExchange exchange, Reply reply) throws IOException {
        byte[] bytes = reply.json().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(reply.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** Verarbeitung eines POST-Körpers. */
    @FunctionalInterface
    private interface Route {
        /**
         * Verarbeitet den Körper.
         *
         * @param body Körper als UTF-8-Text
         * @return Antwort
         * @throws IOException bei Speicherfehlern
         */
        Reply apply(String body) throws IOException;
    }

    /**
     * Antwort mit HTTP-Status und JSON-Körper.
     *
     * @param status HTTP-Status
     * @param json JSON-Körper
     */
    private record Reply(int status, String json) {
    }
}
