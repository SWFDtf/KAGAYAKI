package de.swfdtf.tools;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lokaler Web-Vorschauserver ({@code #5490}) mit Cross-Origin-Isolation-Headern.
 *
 * <p>Liefert ein Verzeichnis nur auf {@code 127.0.0.1} aus und setzt bei jeder Antwort
 * {@code Cross-Origin-Opener-Policy: same-origin} und {@code Cross-Origin-Embedder-Policy: require-corp}.
 * Damit kann der Browser {@code crossOriginIsolated} setzen und {@code SharedArrayBuffer} sowie Threads
 * freigeben. Pfade außerhalb des Wurzelverzeichnisses werden mit 403 abgewiesen.</p>
 *
 * <p>Ein einzelner {@code Range: bytes=a-b}-Bereich wird mit {@code 206} und {@code Content-Range} beantwortet und
 * streamend gelesen, damit der Browser Teile großer {@code .vpak}-Archive gezielt lädt ({@code #5439}).</p>
 *
 * <p>Ob ein echter Web-Build im Browser {@code crossOriginIsolated === true} meldet, prüft dieser Server nicht;
 * das verlangt einen Browserlauf.</p>
 */
public final class WebPreviewServer implements AutoCloseable {

    /** Header für Cross-Origin-Opener-Policy. */
    public static final String HEADER_OPENER_POLICY = "Cross-Origin-Opener-Policy";
    /** Header für Cross-Origin-Embedder-Policy. */
    public static final String HEADER_EMBEDDER_POLICY = "Cross-Origin-Embedder-Policy";

    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"),
            Map.entry("mjs", "text/javascript; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("json", "application/json"),
            Map.entry("wasm", "application/wasm"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("ogg", "audio/ogg"),
            Map.entry("wav", "audio/wav"),
            Map.entry("txt", "text/plain; charset=utf-8"));

    private static final Pattern RANGE = Pattern.compile("bytes=(\\d*)-(\\d*)");

    private final Path root;
    private final HttpServer server;

    private WebPreviewServer(Path root, HttpServer server) {
        this.root = root;
        this.server = server;
    }

    /**
     * Startet den Server auf {@code 127.0.0.1}.
     *
     * @param root Verzeichnis mit dem Web-Build
     * @param port Port; {@code 0} wählt einen freien Port
     * @return laufender Server; mit {@link #close()} beenden
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public static WebPreviewServer start(Path root, int port) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        HttpServer http = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        WebPreviewServer preview = new WebPreviewServer(base, http);
        http.createContext("/", preview::handle);
        http.start();
        return preview;
    }

    /**
     * Liefert den tatsächlich gebundenen Port.
     *
     * @return Port
     */
    public int port() {
        return server.getAddress().getPort();
    }

    /**
     * Beendet den Server sofort.
     */
    @Override
    public void close() {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set(HEADER_OPENER_POLICY, "same-origin");
            exchange.getResponseHeaders().set(HEADER_EMBEDDER_POLICY, "require-corp");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            if (!"GET".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "text/plain; charset=utf-8", new byte[0]);
                return;
            }
            Path file = resolve(exchange.getRequestURI().getPath());
            if (file == null) {
                respond(exchange, 403, "text/plain; charset=utf-8", new byte[0]);
                return;
            }
            if (!Files.isRegularFile(file)) {
                respond(exchange, 404, "text/plain; charset=utf-8", new byte[0]);
                return;
            }
            exchange.getResponseHeaders().set("Accept-Ranges", "bytes");
            String range = exchange.getRequestHeaders().getFirst("Range");
            Matcher bounds = range == null ? null : RANGE.matcher(range.trim());
            if (bounds != null && bounds.matches()) {
                serveRange(exchange, file, bounds);
                return;
            }
            respond(exchange, 200, contentType(file), Files.readAllBytes(file));
        }
    }

    /**
     * Antwortet auf einen einzelnen Byte-Bereich; unerfüllbare Bereiche mit {@code 416}.
     *
     * @param exchange Anfrage
     * @param file     angeforderte Datei
     * @param bounds   Treffer des Range-Musters ({@code bytes=a-b}, offene Enden erlaubt)
     * @throws IOException bei Lesefehlern
     */
    private static void serveRange(HttpExchange exchange, Path file, Matcher bounds) throws IOException {
        long length = Files.size(file);
        String fromText = bounds.group(1);
        String toText = bounds.group(2);
        long start;
        long end;
        if (fromText.isEmpty() && toText.isEmpty()) {
            respond(exchange, 416, "text/plain; charset=utf-8", new byte[0]);
            return;
        }
        if (fromText.isEmpty()) {
            long suffix = Long.parseLong(toText);
            start = Math.max(0, length - suffix);
            end = length - 1;
        } else {
            start = Long.parseLong(fromText);
            end = toText.isEmpty() ? length - 1 : Math.min(Long.parseLong(toText), length - 1);
        }
        if (start >= length || end < start) {
            exchange.getResponseHeaders().set("Content-Range", "bytes */" + length);
            respond(exchange, 416, "text/plain; charset=utf-8", new byte[0]);
            return;
        }
        long count = end - start + 1;
        exchange.getResponseHeaders().set("Content-Type", contentType(file));
        exchange.getResponseHeaders().set("Content-Range", "bytes " + start + "-" + end + "/" + length);
        exchange.sendResponseHeaders(206, count);
        try (OutputStream out = exchange.getResponseBody();
             RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            raf.seek(start);
            byte[] buffer = new byte[64 * 1024];
            long remaining = count;
            while (remaining > 0) {
                int read = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read < 0) {
                    break;
                }
                out.write(buffer, 0, read);
                remaining -= read;
            }
        }
    }

    /**
     * Bildet einen Request-Pfad auf eine Datei ab.
     *
     * @param requestPath Pfad aus der Anfrage, z. B. {@code /app.js}
     * @return Datei innerhalb der Wurzel, oder {@code null} bei Verlassen der Wurzel
     */
    private Path resolve(String requestPath) {
        String relative = requestPath == null || "/".equals(requestPath) || requestPath.isEmpty()
                ? "index.html"
                : requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        Path file = root.resolve(relative).normalize();
        return file.startsWith(root) ? file : null;
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
    }

    private static void respond(HttpExchange exchange, int status, String contentType, byte[] body)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        if (body.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        }
    }
}
