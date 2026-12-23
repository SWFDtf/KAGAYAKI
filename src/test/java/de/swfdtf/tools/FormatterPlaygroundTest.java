package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den Formatter-Playground über HTTP und gegen die echte CLI ({@code #5389}). */
class FormatterPlaygroundTest {

    private static final String SOURCE = "define a = Character(\"A\")\n\n\n\n\nlabel start:\n"
            + "\ta \"Ein sehr langer Satz, der mit kleiner Breite umbrochen werden muss, ja wirklich sehr lang.\"   \n"
            + "    menu:\n    # Kommentar\n        \"Ja\":\n            return\n";

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void exportedConfigurationGivesSameOutputInCli(@TempDir Path dir) throws Exception {
        List<Map<String, String>> variants = List.of(
                Map.of("width", "100", "indent", "4", "brace_style", "same_line", "max_blank_lines", "2"),
                Map.of("width", "40", "indent", "2", "brace_style", "next_line", "dialogue_wrap", "true",
                        "max_blank_lines", "0"));
        try (FormatterPlayground playground = FormatterPlayground.start(0)) {
            int n = 0;
            for (Map<String, String> options : variants) {
                Path project = Files.createDirectories(dir.resolve("p" + n++ + "/sub"));
                // Eine übergeordnete Konfiguration darf das Ergebnis nicht verändern.
                Files.writeString(project.getParent().resolve(FormatterConfig.FILE_NAME), "indent = 8\nwidth = 60\n");
                String live = post(playground, "/format", options, SOURCE).body();
                String toml = post(playground, "/export", options, "").body();
                Files.writeString(project.resolve(FormatterConfig.FILE_NAME), toml);
                Path file = Files.writeString(project.resolve("main.vjava"), SOURCE);
                ByteArrayOutputStream log = new ByteArrayOutputStream();
                PrintStream print = new PrintStream(log, true, StandardCharsets.UTF_8);

                int exit = FormatterCli.run(new String[] {"--root", dir.toString(), file.toString()},
                        new ByteArrayInputStream(new byte[0]), print, print);

                assertEquals(FormatterCli.EXIT_OK, exit, log.toString(StandardCharsets.UTF_8));
                assertEquals(live, Files.readString(file));
            }
        }
    }

    @Test
    void servesPagesAndTourAndRejectsBadInput() throws Exception {
        try (FormatterPlayground playground = FormatterPlayground.start(0)) {
            assertTrue(get(playground, "/").body().contains("Formatter-Playground"));
            assertTrue(get(playground, "/tour").body().contains("vJava-Tour"));
            assertTrue(get(playground, "/tour/lessons").body().contains("Der erste Satz"));
            assertTrue(post(playground, "/tour/check", Map.of("id", "1"),
                    VJavaTour.lessons().get(0).solution()).body().contains("\"solved\":true"));
            assertEquals(400, post(playground, "/format", Map.of("width", "1"), "x").statusCode());
            assertEquals(400, post(playground, "/tour/check", Map.of("id", "99"), "").statusCode());
            assertEquals(413, post(playground, "/format", Map.of(), "a".repeat(300_000)).statusCode());
        }
    }

    private HttpResponse<String> get(FormatterPlayground playground, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uri(playground, path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(FormatterPlayground playground, String path, Map<String, String> options,
            String source) throws IOException, InterruptedException {
        String body = options.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"))
                + "&source=" + URLEncoder.encode(source, StandardCharsets.UTF_8);
        return client.send(HttpRequest.newBuilder(uri(playground, path))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static URI uri(FormatterPlayground playground, String path) {
        return URI.create("http://127.0.0.1:" + playground.port() + path);
    }
}
