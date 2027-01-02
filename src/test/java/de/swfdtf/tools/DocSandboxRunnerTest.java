package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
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
import java.util.Arrays;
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

    @Test
    void interactiveHtmlPageSnippetsAndDeterministicPngPreviewWork() throws IOException, InterruptedException {
        Path docs = docsDir();
        HttpServer server = DocSandboxRunner.startWorker(docs, 0);
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build();
            int port = server.getAddress().getPort();

            HttpResponse<String> htmlResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/"))
                            .timeout(HTTP_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, htmlResp.statusCode());
            assertTrue(htmlResp.headers().firstValue("Content-Type").orElse("").contains("text/html"));
            assertTrue(htmlResp.body().contains("vJava Live-Sandbox-Handbuch"));
            assertTrue(htmlResp.body().contains("/preview"));

            HttpResponse<String> snippetsResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/snippets"))
                            .timeout(HTTP_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, snippetsResp.statusCode());
            JsonArray arr = JsonParser.parseString(snippetsResp.body()).getAsJsonArray();
            assertTrue(arr.size() >= REQUIRED_MIN_SNIPPETS, "zu wenige Snippets: " + arr.size());

            URI previewUri = URI.create("http://127.0.0.1:" + port + "/preview");
            String sample = "define hero = Character(\"Lena\", color=\"#58a6ff\")\n"
                    + "label start:\n"
                    + "    scene bg_night\n"
                    + "    show hero\n"
                    + "    hero \"Hallo!\"\n"
                    + "    return\n";
            byte[] png1 = client.send(
                    HttpRequest.newBuilder(previewUri).timeout(HTTP_TIMEOUT)
                            .POST(HttpRequest.BodyPublishers.ofString(sample, StandardCharsets.UTF_8)).build(),
                    HttpResponse.BodyHandlers.ofByteArray()).body();
            byte[] png2 = client.send(
                    HttpRequest.newBuilder(previewUri).timeout(HTTP_TIMEOUT)
                            .POST(HttpRequest.BodyPublishers.ofString(sample, StandardCharsets.UTF_8)).build(),
                    HttpResponse.BodyHandlers.ofByteArray()).body();
            assertTrue(png1.length > 8);
            assertEquals((byte) 0x89, png1[0]);
            assertEquals((byte) 'P', png1[1]);
            assertEquals((byte) 'N', png1[2]);
            assertEquals((byte) 'G', png1[3]);
            assertTrue(Arrays.equals(png1, png2), "PNG-Vorschau muss deterministisch sein");

            // Prüft PNG-Determinismus für alle eingebetteten Snippets
            for (DocSandboxRunner.Block block : DocSandboxRunner.vjavaBlocks(docs)) {
                byte[] a = DocSandboxRunner.previewPng(block.source());
                byte[] b = DocSandboxRunner.previewPng(block.source());
                assertTrue(Arrays.equals(a, b), "Vorschau weicht ab bei " + block.location());
            }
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
