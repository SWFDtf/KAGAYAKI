package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2743}: Delta-Schrift für Patches. */
class Chapter9DeltaSubsetTest {

    @Test
    void oneHundredTwentyNewLatinGlyphsStayBelowEighteenKib() throws IOException {
        byte[] font = Files.readAllBytes(Path.of("src/test/resources/fonts/arabic/Cairo.ttf"));
        Set<Integer> base = IntStream.range(0x20, 0x100).boxed().collect(Collectors.toSet());
        Set<Integer> wanted = IntStream.range(0x20, 0x180).boxed().collect(Collectors.toSet());

        var delta = new FontSubsetterService().subsetDelta(font, base, wanted);

        assertTrue(delta.result().covered().size() >= 120, delta.result().missing().toString());
        assertTrue(delta.fontBytes().length < 18 * 1024, delta.fontBytes().length + " bytes");
    }
}
