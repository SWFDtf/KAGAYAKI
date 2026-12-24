package de.swfdtf.web.harness;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Statischer Testserver, ausschließlich auf {@code 127.0.0.1} ({@code #5435}). */
public final class WebTestServer implements AutoCloseable {

    private final HttpServer server;
    private final Path root;

    /**
     * Startet den Server auf einem freien Port.
     *
     * @param root Wurzelordner
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public WebTestServer(Path root) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    /**
     * Absolute URL zu einer Datei.
     *
     * @param path Pfad relativ zur Wurzel
     * @return URL
     */
    public String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/" + path;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            Path file = root.resolve(exchange.getRequestURI().getPath().substring(1)).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                byte[] missing = "404".getBytes(StandardCharsets.US_ASCII);
                exchange.sendResponseHeaders(404, missing.length);
                exchange.getResponseBody().write(missing);
                return;
            }
            exchange.getResponseHeaders().set("Content-Type", contentType(file.getFileName().toString()));
            byte[] body = Files.readAllBytes(file);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        }
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        }
        if (name.endsWith(".wasm")) {
            return "application/wasm";
        }
        if (name.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (name.endsWith(".webmanifest")) {
            return "application/manifest+json; charset=utf-8";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        return "text/plain; charset=utf-8";
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
