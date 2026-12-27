package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Der Parser läuft auch im Browser; TeaVM kennt das Regex-Muster {@code \R} nicht.
 */
class ParserRegexPortabilityTest {

    @Test
    void parserSourcesUseNoLinebreakMatcher() throws IOException {
        try (Stream<Path> walk = Files.walk(Path.of("src/main/java/de/swfdtf/parser"))) {
            List<Path> offending = walk.filter(f -> f.toString().endsWith(".java"))
                    .filter(f -> read(f).contains("\"\\\\R\""))
                    .toList();
            assertEquals(List.of(), offending);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
    }
}
