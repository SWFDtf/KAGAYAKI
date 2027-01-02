package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2792}: Flesch je Kapitel für Deutsch und Englisch. */
class Chapter9ReadabilityTest {

    @Test
    void chaptersGetAScoreAndTheirFiveHardestLines(@TempDir Path dir) throws IOException {
        String hard = "Die Donaudampfschifffahrtsgesellschaft verabschiedete außerordentliche Bestimmungen.";
        Files.writeString(dir.resolve("main.vjava"), "label start:\n"
                + "    \"Der Hund ist da.\"\n    \"Er ist gut.\"\n    \"Wir gehen los.\"\n"
                + "    \"Das Haus ist alt.\"\n    \"Sie lacht laut.\"\n    \"" + hard + "\"\n"
                + "translate english strings:\n    old \"Er ist gut.\"\n    new \"He is good.\"\n");
        var project = ProjectScanner.scan(dir);

        var german = ReadabilityReport.analyze(project, true, "");
        assertEquals("start", german.get(0).label());
        assertEquals(5, german.get(0).hardest().size());
        assertEquals(hard, german.get(0).hardest().get(0).text());
        assertTrue(german.get(0).hardest().get(0).score() < german.get(0).score());

        var english = ReadabilityReport.analyze(project, false, "english");
        // 3 Wörter, 1 Satz, 3 Silben.
        assertEquals(206.835 - 1.015 * 3 - 84.6, english.get(0).score(), 1e-9);
    }
}
