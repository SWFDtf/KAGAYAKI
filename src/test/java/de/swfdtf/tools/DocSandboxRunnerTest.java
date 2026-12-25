package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3239: Jedes eingebettete vJava-Snippet aus den Markdown-Dateien unter {@code docs} läuft ohne Fehler im
 * {@link DocSandboxRunner}, liefert in zwei frischen Sitzungen identische Ausgaben und ist über den lokalen
 * Loopback-Worker mit denselben Digests abrufbar.
 */
class DocSandboxRunnerTest {

    private static final int REQUIRED_MIN_SNIPPETS = 45;
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(10);

    @Test
    void everyVjavaSnippetRunsWithoutErrorAndIdenticallyInFreshSessions() throws IOException {
        Path docs = docsDir();
        List<DocSandboxRunner.Outcome> first = DocSandboxRunner.runAll(docs);
        List<DocSandboxRunner.Outcome> second = DocSandboxRunner.runAll(docs);
        List<DocSandboxRunner.Outcome> failed = first.stream().filter(o -> o.error() != null).toList();
        System.out.println("DocSandboxRunnerTest: vJava-Snippets = " + first.size()
                + ", mit Fehler = " + failed.size());
        assertTrue(first.size() >= REQUIRED_MIN_SNIPPETS,
                "erwartet mind. " + REQUIRED_MIN_SNIPPETS + " vJava-Snippets, gefunden: " + first.size());
        assertEquals(List.of(), failed, "Snippets mit Fehler");
        assertEquals(first, second, "Ausgaben unterscheiden sich zwischen zwei frischen Sitzungen");
    }

    @Test
    void loopbackWorkerAnswersTheSameDigestForEverySnippet() throws IOException, InterruptedException {
        Path docs = docsDir();
        List<DocSandboxRunner.Outcome> expected = DocSandboxRunner.runAll(docs);
        List<String> sources = vjavaSources(docs);
        assertEquals(expected.size(), sources.size());
        HttpServer server = DocSandboxRunner.startWorker();
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build();
            URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/run");
            for (int i = 0; i < sources.size(); i++) {
                DocSandboxRunner.Outcome outcome = expected.get(i);
                String first = post(client, uri, sources.get(i));
                String second = post(client, uri, sources.get(i));
                assertEquals(first, second, "Worker-Antwort unterscheidet sich bei " + outcome.location());
                if (outcome.error() == null) {
                    assertEquals("OK " + outcome.digest(), first, outcome.location());
                } else {
                    assertTrue(first.startsWith("ERROR "), outcome.location());
                }
            }
        } finally {
            server.stop(0);
        }
    }

    @Test
    void oversizedBodyIsRejectedBeforeParsing() throws IOException, InterruptedException {
        HttpServer server = DocSandboxRunner.startWorker();
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build();
            URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/run");
            String body = "a".repeat(DocSandboxRunner.MAX_BODY_BYTES + 1);
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(HTTP_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(413, response.statusCode());
        } finally {
            server.stop(0);
        }
    }

    private static String post(HttpClient client, URI uri, String source) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(HTTP_TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofString(source, StandardCharsets.UTF_8)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 200 || response.statusCode() == 422,
                "unerwarteter Status " + response.statusCode());
        return response.body();
    }

    private static List<String> vjavaSources(Path docs) throws IOException {
        List<String> sources = new ArrayList<>();
        for (DocSandboxRunner.Block block : DocSandboxRunner.vjavaBlocks(docs)) {
            sources.add(block.source());
        }
        return sources;
    }

    private static Path docsDir() {
        return Path.of("").toAbsolutePath().normalize().resolve("docs");
    }
}
