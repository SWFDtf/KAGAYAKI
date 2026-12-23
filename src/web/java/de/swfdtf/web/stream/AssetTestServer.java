package de.swfdtf.web.stream;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Testserver nur auf {@code 127.0.0.1} mit Isolations-Headern, erzeugten Dateien, gemeinsamer Bandbreitengrenze und
 * Anfrageprotokoll ({@code #5520}, {@code #5521}).
 */
public final class AssetTestServer implements AutoCloseable {

    private static final int CHUNK = 16 * 1024;

    private final Path root;
    private final Function<String, byte[]> generated;
    private final long bytesPerSecond;
    private final HttpServer server;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private long linkFreeAt;

    /**
     * Startet den Server.
     *
     * @param root           Ordner mit statischen Dateien
     * @param generated      Inhalt zu einem Pfad ohne führenden Schrägstrich oder {@code null}
     * @param bytesPerSecond Bandbreite aller Verbindungen zusammen; 0 = unbegrenzt
     * @throws IOException wenn kein Port gebunden werden kann
     */
    public AssetTestServer(Path root, Function<String, byte[]> generated, long bytesPerSecond) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        this.generated = generated;
        this.bytesPerSecond = bytesPerSecond;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
        server.start();
    }

    /**
     * Adresse einer Datei.
     *
     * @param path relativer Pfad
     * @return URL
     */
    public String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/" + path;
    }

    /**
     * Protokoll der angefragten Pfade; darf geleert werden.
     *
     * @return veränderliche Liste
     */
    public List<String> requests() {
        return requests;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath().substring(1);
            requests.add(path);
            byte[] body = generated.apply(path);
            if (body == null) {
                Path file = root.resolve(path).normalize();
                body = file.startsWith(root) && Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
            }
            exchange.getResponseHeaders().set("Cross-Origin-Opener-Policy", "same-origin");
            exchange.getResponseHeaders().set("Cross-Origin-Embedder-Policy", "require-corp");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            if (body == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            String type = path.endsWith(".html") ? "text/html; charset=utf-8" : path.endsWith(".js")
                    ? "text/javascript" : path.endsWith(".wasm") ? "application/wasm" : "application/octet-stream";
            exchange.getResponseHeaders().set("Content-Type", type);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                for (int offset = 0; offset < body.length; offset += CHUNK) {
                    int length = Math.min(CHUNK, body.length - offset);
                    pace(length);
                    out.write(body, offset, length);
                    if (bytesPerSecond > 0) {
                        out.flush();
                    }
                }
            }
        }
    }

    // Reserviert Übertragungszeit auf der gemeinsamen Leitung und wartet bis zu ihrem Ende.
    private void pace(int length) throws IOException {
        if (bytesPerSecond <= 0) {
            return;
        }
        long until;
        synchronized (this) {
            linkFreeAt = Math.max(linkFreeAt, System.nanoTime()) + length * 1_000_000_000L / bytesPerSecond;
            until = linkFreeAt;
        }
        try {
            TimeUnit.NANOSECONDS.sleep(until - System.nanoTime());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException(ex);
        }
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
