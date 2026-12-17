package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TranslationDraftAssistant} ({@code #6039}). */
class TranslationDraftAssistantTest {

    private final TranslationGlossary glossary = new TranslationGlossary(Map.of("Zauberspiegel", "Magic Mirror",
            "Spiegel", "looking glass", "Zwergenmine", "Dwarf Delve", "Jäger", "Huntsman"))
            .withCharacterNames("define s = Character(\"Schneewittchen\")\ndefine e = Character(None)");

    @Test
    void everyGlossaryTermAppearsInTheDraftWithGivenTranslation() throws IOException {
        // Das „Modell“ verfremdet alles außer den Platzhaltern.
        TranslationDraftAssistant assistant = new TranslationDraftAssistant(TextAssistantTestSupport.registry(
                r -> r.input().replaceAll("[\\p{L}]+", "word")));
        List<String> sources = List.of("Der Zauberspiegel kennt Schneewittchen.",
                "Die Spiegel des Jägers hängen in der Zwergenmine.");

        TranslationDraft first = assistant.draft(sources.get(0), "en", glossary);
        TranslationDraft second = assistant.draft(sources.get(1), "en", glossary);

        assertTrue(first.translation().contains("Magic Mirror"));
        assertFalse(first.translation().contains("looking glass"));
        assertTrue(first.translation().contains("Schneewittchen"));
        for (String term : List.of("looking glass", "Huntsman", "Dwarf Delve")) {
            assertTrue(second.translation().contains(term), second.translation());
        }
        assertTrue(first.marked().startsWith(TranslationDraft.MARKER));
        assertEquals("scripted", second.providerId());
    }

    @Test
    void draftLosingGlossaryTermsIsNeverReturned() {
        int[] calls = {0};
        TranslationDraftAssistant assistant = new TranslationDraftAssistant(TextAssistantTestSupport.registry(r -> {
            calls[0]++;
            return "The mirror.";
        }));

        assertThrows(IOException.class, () -> assistant.draft("Der Zauberspiegel.", "en", glossary));
        assertEquals(2, calls[0]);
    }
}
