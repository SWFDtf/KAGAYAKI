package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests für den {@code ///}-Dokumentationsparser ({@code #5301}).
 */
class DocCommentParserTest {

    @Test
    void splitsBodyParamsReturnsAndCollectsReferencesInOrder() {
        DocCommentParser.DocComment c = DocCommentParser.parse(List.of(
                "Startet den Ablauf.",
                "Weiter bei [[kapitel2]].",
                "@param n Anzahl der Schritte,",
                "    siehe [[kapitel3]].",
                "@returns Ergebnis, Fallback [[kapitel2]]."));
        assertEquals(List.of("Startet den Ablauf.", "Weiter bei [[kapitel2]]."), c.body());
        assertEquals("Anzahl der Schritte, siehe [[kapitel3]].", c.params().get("n"));
        assertEquals("Ergebnis, Fallback [[kapitel2]].", c.returns());
        assertEquals(List.of("kapitel2", "kapitel3"), c.references());
    }

    @Test
    void rendersResolvedReferencesAsLinksAndUnresolvedAsPlainText() {
        DocCommentParser.DocComment c = DocCommentParser.parse(List.of(
                "Siehe [[kapitel2]] und [[unbekannt]].",
                "@returns Wert."));
        String md = c.toMarkdown(name -> "kapitel2".equals(name) ? "file:///proj/a.vjava#L7" : null);
        assertEquals("Siehe [kapitel2](file:///proj/a.vjava#L7) und unbekannt.\n\n**Rückgabe:** Wert.", md);
    }

    @Test
    void plainCommentWithoutTagsRendersUnchanged() {
        DocCommentParser.DocComment c = DocCommentParser.parse(List.of("Zeile eins.", "Zeile zwei."));
        assertEquals("Zeile eins.\nZeile zwei.", c.toMarkdown(name -> null));
        assertNull(c.returns());
    }
}
