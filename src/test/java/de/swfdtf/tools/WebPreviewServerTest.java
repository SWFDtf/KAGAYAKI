package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link WebPreviewServer} für {@code #5490}: Isolations-Header und Pfadschutz. */
class WebPreviewServerTest {

    @TempDir
    Path tempDir;

    @Test
    void everyResponseCarriesCrossOriginIsolationHeaders() throws Exception {
        Path site = tempDir.resolve("site");
        Files.createDirectories(site);
        Files.writeString(site.resolve("index.html"), "<html><body>KAGAYAKI</body></html>");
        Files.writeString(site.resolve("app.js"), "console.log('ok');");

        try (WebPreviewServer server = WebPreviewServer.start(site, 0)) {
            HttpResponse<String> index = get(server, "/");
            assertEquals(200, index.statusCode());
            assertEquals("same-origin", index.headers().firstValue(WebPreviewServer.HEADER_OPENER_POLICY).orElse(""));
            assertEquals("require-corp", index.headers().firstValue(WebPreviewServer.HEADER_EMBEDDER_POLICY)
                    .orElse(""));
            assertTrue(index.body().contains("KAGAYAKI"));

            HttpResponse<String> script = get(server, "/app.js");
            assertEquals(200, script.statusCode());
            assertTrue(script.headers().firstValue("Content-Type").orElse("").startsWith("text/javascript"));
            assertEquals("require-corp", script.headers().firstValue(WebPreviewServer.HEADER_EMBEDDER_POLICY)
                    .orElse(""));
        }
    }

    @Test
    void rangeRequestsReturnOnlyTheRequestedBytes() throws Exception {
        Path site = tempDir.resolve("site");
        Files.createDirectories(site);
        Files.write(site.resolve("game.vpak"), "0123456789".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        try (WebPreviewServer server = WebPreviewServer.start(site, 0)) {
            HttpResponse<String> middle = getWithRange(server, "/game.vpak", "bytes=2-4");
            assertEquals(206, middle.statusCode());
            assertEquals("234", middle.body());
            assertEquals("bytes 2-4/10", middle.headers().firstValue("Content-Range").orElse(""));
            assertEquals("bytes", middle.headers().firstValue("Accept-Ranges").orElse(""));

            HttpResponse<String> suffix = getWithRange(server, "/game.vpak", "bytes=-3");
            assertEquals("789", suffix.body());

            HttpResponse<String> unsatisfiable = getWithRange(server, "/game.vpak", "bytes=20-30");
            assertEquals(416, unsatisfiable.statusCode());
            assertEquals("bytes */10", unsatisfiable.headers().firstValue("Content-Range").orElse(""));
        }
    }

    @Test
    void pathsOutsideRootAndMissingFilesAreRejected() throws Exception {
        Path site = tempDir.resolve("site");
        Files.createDirectories(site);
        Files.writeString(site.resolve("index.html"), "ok");
        Files.writeString(tempDir.resolve("secret.txt"), "TOPSECRET");

        try (WebPreviewServer server = WebPreviewServer.start(site, 0)) {
            HttpResponse<String> traversal = get(server, "/%2e%2e/secret.txt");
            assertEquals(403, traversal.statusCode());
            assertFalse(traversal.body().contains("TOPSECRET"));

            assertEquals(404, get(server, "/missing.txt").statusCode());
        }
    }

    private static HttpResponse<String> getWithRange(WebPreviewServer server, String path, String range)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path))
                .header("Range", range)
                .GET()
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> get(WebPreviewServer server, String path) throws IOException,
            InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path))
                .GET()
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
