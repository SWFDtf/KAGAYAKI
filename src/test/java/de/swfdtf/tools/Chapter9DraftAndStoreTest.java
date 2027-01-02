package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.audio.ForcedAlignment;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2733}, {@code #2740}, {@code #2790}. */
class Chapter9DraftAndStoreTest {

    @TempDir
    Path dir;

    @Test
    void glossaryTermsTravelWithTheRequestAndAnswersStayUnreviewed() throws IOException {
        TbxGlossary glossary = TbxGlossary.parse(new ByteArrayInputStream(("<martif><text><body><termEntry id=\"1\">"
                + "<langSet xml:lang=\"de\"><tig><term>Glutkern</term></tig></langSet>"
                + "<langSet xml:lang=\"en\"><tig><term>ember core</term></tig></langSet>"
                + "</termEntry></body></text></martif>").getBytes(StandardCharsets.UTF_8)));
        List<String> payloads = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1", exchange -> {
            payloads.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"choices\": [{\"message\": {\"content\": \"The {b}ember core{/b} glows.\"}}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        MtDraftAdapter.Draft draft;
        try {
            URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
            draft = new MtDraftAdapter(uri, "mock", null, glossary)
                    .draft("Der {b}Glutkern{/b} glüht, [name].", "de", "en");
        } finally {
            server.stop(0);
        }

        assertTrue(payloads.get(0).contains("Use \\\"ember core\\\" for \\\"Glutkern\\\""), payloads.get(0));
        assertEquals("unreviewed", draft.status());
        assertEquals(List.of("Tag fehlt: [name]"), draft.problems());
        String source = MtDraftAdapter.toVjava("english", List.of(draft));
        assertTrue(source.contains("# mt-draft unreviewed: Tag fehlt"));
        Files.writeString(dir.resolve("tl.vjava"), source);
        assertEquals("The {b}ember core{/b} glows.",
                ProjectScanner.scan(dir).translations().get(0).entries().get(0).translatedText());
    }

    @Test
    void storeJsonForTenLanguagesKeepsProperNames() throws IOException {
        List<String> languages = List.of("german", "french", "spanish", "italian", "polish", "russian",
                "japanese", "korean", "chinese", "turkish");
        StringBuilder script = new StringBuilder("define e = Character(\"Eva\")\n\n");
        List<String> all = new ArrayList<>(languages);
        all.add("english");
        for (String language : all) {
            script.append("translate ").append(language).append(" strings:\n    old \"store.short\"\n    new \"")
                    .append(language.equals("french") ? "Ève voyage." : "Eva travels. " + language)
                    .append("\"\n    old \"menu.start\"\n    new \"Start\"\n\n");
        }
        Files.writeString(dir.resolve("store.vjava"), script);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);

        StoreTextExporter.Result result = StoreTextExporter.export(project, "english", languages, List.of());

        assertEquals(11, result.json().size());
        result.json().values().forEach(json -> {
            var object = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            assertEquals(1, object.getAsJsonObject("tokens").size());
        });
        assertEquals(List.of("french: store.short ohne Eigennamen Eva"), result.findings());
    }

    @Test
    void visemeCurveIsDeterministicAndDoesNotDrift() {
        StringBuilder text = new StringBuilder();
        List<ForcedAlignment.Word> words = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            text.append("Mama ");
            words.add(new ForcedAlignment.Word("Mama", i * 0.6));
        }

        List<VisemeMapper.Keyframe> frames = VisemeMapper.map(text.toString().strip(), words, "de");

        assertEquals(frames, VisemeMapper.map(text.toString().strip(), words, "de"));
        assertTrue(frames.stream().anyMatch(f -> f.viseme() == VisemeMapper.Viseme.M
                && Math.abs(f.seconds() - 99 * 0.6) < 0.01), "Wort 100 beginnt bei 59,4 s");
        assertEquals(VisemeMapper.Viseme.A, VisemeMapper.map("カ", List.of(new ForcedAlignment.Word("カ", 0)), "ja")
                .get(0).viseme());
        assertTrue(VisemeMapper.toJson(frames).startsWith("[{\"t\": 0.000, \"viseme\": \"M\"}"));
    }
}
