package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5403}: „Szene, in der Anna weint“ findet die Stelle unter den Top-3, obwohl dort das
 * Wort „weint“ nicht vorkommt und das Projekt samt Demo-Skripten viele andere Szenen enthält.
 */
class EmbeddingCodeSearchTest {

    static final String ANNA = """
            define anna = Character("Anna")
            define ben = Character("Ben")

            label garten:
                scene bg_garten
                anna "Schau nur, wie die Rosen blühen!"
                "Anna lachte und drehte sich im Kreis."

            label abschied:
                scene bg_bahnhof
                ben "Ich muss heute noch fahren."
                anna "Bitte bleib."
                "Tränen liefen ihr über die Wangen, sie schluchzte leise."

            label streit:
                scene bg_kueche
                anna "Das ist nicht dein Ernst!"
                ben "Doch."
                "Wütend schlug Anna die Tür zu."

            label kino:
                scene bg_kino
                ben "Der Film war so traurig, ich habe geweint."
                "Er putzte sich die Nase."
            """;

    static final String QUERY = "Szene, in der Anna weint";

    @Test
    void cryingSceneIsAmongTopThree() throws IOException {
        Map<String, String> sources = new LinkedHashMap<>();
        try (Stream<Path> walk = Files.walk(Path.of("demo/project"))) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".vjava")).sorted().toList()) {
                sources.put(file.toString(), Files.readString(file, StandardCharsets.UTF_8));
            }
        }
        sources.put("anna.vjava", ANNA);
        int expected = ANNA.substring(0, ANNA.indexOf("    scene bg_bahnhof")).split("\n", -1).length - 1;

        List<EmbeddingCodeSearch.Hit> hits = EmbeddingCodeSearch.index(sources).search(QUERY, 3);

        System.out.println("#5403: " + hits);
        assertTrue(hits.stream().anyMatch(h -> "anna.vjava".equals(h.file()) && h.line() == expected), hits.toString());
    }
}
