package de.swfdtf.graphics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2669}: reproduzierbare Pausen nach Satzzeichen. */
class Chapter9TypewriterPauseTest {

    @AfterEach
    void reset() {
        StyledTextLayout.TypewriterController.setPauseSource(null);
    }

    /** Millisekunde, zu der das Zeichen an {@code index} erscheint. */
    private static int appearsAt(String text, int index) {
        var writer = new StyledTextLayout.TypewriterController(TextTagParser.parse(text), 40);
        int ms = 0;
        while (writer.getVisibleCharCount() <= index) {
            writer.advance(0.001);
            ms++;
        }
        return ms;
    }

    @Test
    void pausesFollowPunctuationWithinFiveMilliseconds() {
        StyledTextLayout.TypewriterController.setPauseSource(() -> StyledTextLayout.PunctuationPauses.parse("true"));
        assertEquals(25 + 220, appearsAt("a. b", 2) - appearsAt("a. b", 1), 5);
        assertEquals(25 + 220, appearsAt("あ。い", 2) - appearsAt("あ。い", 1), 5);
        assertEquals(25 + 90, appearsAt("a, b", 2) - appearsAt("a, b", 1), 5);
        assertEquals(25 + 350, appearsAt("a... b", 4) - appearsAt("a... b", 3), 5);
        assertEquals(25, appearsAt("a... b", 2) - appearsAt("a... b", 1), 5);
        assertEquals(25, appearsAt("3.5", 2) - appearsAt("3.5", 1), 5);
    }

    @Test
    void profileIsConfigurableAndOffByDefault() {
        assertEquals(25, appearsAt("a. b", 2) - appearsAt("a. b", 1), 5);
        StyledTextLayout.TypewriterController.setPauseSource(
                () -> StyledTextLayout.PunctuationPauses.parse("10,50,60"));
        assertEquals(25 + 50, appearsAt("a. b", 2) - appearsAt("a. b", 1), 5);
        assertEquals(StyledTextLayout.PunctuationPauses.NONE, StyledTextLayout.PunctuationPauses.parse("nein"));
    }
}
