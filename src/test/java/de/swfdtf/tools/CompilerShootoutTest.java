package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den Vergleichsbericht ({@code #5390}). */
class CompilerShootoutTest {

    @Test
    void reportIsReproducibleApartFromTimings(@TempDir Path dir) throws IOException {
        String first = Files.readString(CompilerShootout.run(dir.resolve("a"), 5, 3, null, null));
        String second = Files.readString(CompilerShootout.run(dir.resolve("b"), 5, 3, null, null));

        int cut = first.indexOf(CompilerShootout.TIMINGS);
        assertTrue(cut > 0);
        assertEquals(first.substring(0, cut), second.substring(0, second.indexOf(CompilerShootout.TIMINGS)));
        assertTrue(first.contains("Dialoge je Durchlauf: 16"));
        assertTrue(first.contains("| Ren'Py | nicht verfügbar"), first);
        assertTrue(first.contains("| Ink (inklecate) | nicht verfügbar"), first);
    }

    @Test
    void corpusIsEquivalentInAllThreeLanguages() {
        CompilerShootout.Corpus corpus = CompilerShootout.corpus(3, 2);

        for (String source : new String[] {corpus.vjava(), corpus.renpy(), corpus.ink()}) {
            assertEquals(3, source.lines().filter(l -> l.contains("score += 2")).count());
            assertEquals(6, source.lines().filter(l -> l.contains("Scene ")).count());
        }
    }
}
