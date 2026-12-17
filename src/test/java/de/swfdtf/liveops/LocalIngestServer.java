package de.swfdtf.liveops;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lokales Gegenstück der Ingest-API für Tests ({@code #5828}, {@code #5829}). Lauscht nur auf dem Loopback-Interface
 * und speichert Telemetrie-Ereignisse je Installations-ID. Keine echte Serverinfrastruktur.
 */
final class LocalIngestServer implements AutoCloseable {

    private static final Pattern ID_FIELD = Pattern.compile("\"installationId\"\\s*:\\s*\"([^\"]+)\"");

    private final HttpServer server;
    private final Object lock = new Object();
    private final Map<String, List<String>> eventsById = new HashMap<>();
    private final List<String> received = new ArrayList<>();

    /**
     * Startet den Server auf einem freien Loopback-Port.
     *
     * @throws IOException wenn der Port nicht geöffnet werden kann
     */
    LocalIngestServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/telemetry", exchange -> {
            String body = read(exchange);
            synchronized (lock) {
                received.add(body);
                eventsById.computeIfAbsent(idOf(body), k -> new ArrayList<>()).add(body);
            }
            respond(exchange, 202, "{}");
        });
        server.createContext("/privacy/export", exchange -> {
            String id = idOf(read(exchange));
            respond(exchange, 200, "{\"installationId\":\"" + id + "\",\"events\":[" + joinedEvents(id) + "]}");
        });
        server.createContext("/privacy/delete", exchange -> {
            String id = idOf(read(exchange));
            int count;
            synchronized (lock) {
                List<String> removed = eventsById.remove(id);
                count = removed == null ? 0 : removed.size();
            }
            respond(exchange, 200, "{\"deleted\":" + count + "}");
        });
        server.start();
    }

    /**
     * Basis-URI für den {@link HttpLiveOpsTransport}.
     *
     * @return Loopback-URI mit abschließendem Schrägstrich
     */
    URI baseUri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    /**
     * Anzahl gespeicherter Ereignisse einer Installations-ID.
     *
     * @param id Installations-ID
     * @return Anzahl
     */
    int eventsFor(String id) {
        synchronized (lock) {
            List<String> events = eventsById.get(id);
            return events == null ? 0 : events.size();
        }
    }

    /**
     * Anzahl aller empfangenen Telemetrie-Anfragen seit dem Start.
     *
     * @return Anzahl
     */
    int receivedCount() {
        synchronized (lock) {
            return received.size();
        }
    }

    /**
     * Empfangene Anfragen ab einer Position.
     *
     * @param from Index der ersten Anfrage
     * @return Anfragekörper in Empfangsreihenfolge
     */
    List<String> receivedSince(int from) {
        synchronized (lock) {
            return new ArrayList<>(received.subList(from, received.size()));
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private String joinedEvents(String id) {
        synchronized (lock) {
            List<String> events = eventsById.get(id);
            return events == null ? "" : String.join(",", events);
        }
    }

    private static String idOf(String body) {
        Matcher m = ID_FIELD.matcher(body);
        return m.find() ? m.group(1) : "";
    }

    private static String read(HttpExchange exchange) throws IOException {
        try (var in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void respond(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
