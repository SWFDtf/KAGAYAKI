package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Figurenzusammenfassung über mehrere Dateien und Szenen ({@code #6045}).
 */
class StorySummarizerTest {

    private static final String FILE_ONE = """
            define schneewittchen = Character("Schneewittchen", color="#f0f6fc")
            define zwerg = Character("Ältester Zwerg", color="#d29922")
            define erzaehler = Character(None)
            """;

    private static final String FILE_TWO = """
            define prinz = Character("Der Königssohn", color="#58a6ff")
            define spiegel = Character("Zauberspiegel", color="#a371f7")
            """;

    private static final String CHAPTER = """
            label scene1:
                show schneewittchen happy at left with dissolve
                schneewittchen "Hallo"
                "Es war einmal."
                erzaehler "Ein Erzähler spricht."
                show glassarg
                zwerg "Willkommen"
                hide schneewittchen
            label scene2:
                prinz "Hallo"
                show spiegel
            """;

    @Test
    void summaryNamesEveryCharacterThatAppearsInTheScene() {
        StorySummarizer summarizer = new StorySummarizer(
                StorySummarizer.characterDefinitions(List.of(FILE_ONE, FILE_TWO)));

        StorySummarizer.Summary summary = summarizer.summarize("Kapitel 1", CHAPTER);

        assertEquals(List.of("Schneewittchen", "Ältester Zwerg"), summary.scenes().get(0).characters());
        assertEquals(List.of("Der Königssohn", "Zauberspiegel"), summary.scenes().get(1).characters());
        assertEquals(List.of("Der Königssohn", "Schneewittchen", "Zauberspiegel", "Ältester Zwerg"),
                summary.characters());
        for (String name : List.of("Schneewittchen", "Ältester Zwerg", "Der Königssohn", "Zauberspiegel")) {
            assertTrue(summary.text().contains(name), name);
        }
        assertFalse(summary.text().contains("glassarg"));
        assertFalse(summary.text().contains("erzaehler"));
    }

    @Test
    void scriptWithoutLabelsIsOneScene() {
        StorySummarizer summarizer = new StorySummarizer(
                StorySummarizer.characterDefinitions(List.of(FILE_ONE)));

        StorySummarizer.Summary summary = summarizer.summarize("Zweig A",
                "schneewittchen \"Hi\"\nzwerg \"Ho\"\n");

        assertEquals(1, summary.scenes().size());
        assertEquals(List.of("Schneewittchen", "Ältester Zwerg"), summary.characters());
        assertEquals(2, summary.scenes().get(0).lineCount());
    }

    @Test
    void undeclaredSpeakerIsNamedByIdWhileUndeclaredShownPropIsIgnored() {
        StorySummarizer summarizer = new StorySummarizer(Map.of());

        StorySummarizer.Summary summary = summarizer.summarize("K", """
                label start:
                    bote "Post da."
                    show brief
                """);

        assertEquals(List.of("bote"), summary.characters());
    }
}
