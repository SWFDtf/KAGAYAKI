package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5386}: Die Ausgabe respektiert {@code NO_COLOR} und Terminalfähigkeiten; ohne Farbe
 * bleibt der Quelltext unverändert, mit Farbe bleibt der Text nach dem Entfernen der Escapes identisch.
 */
class AnsiHighlighterTest {

    private static final String SOURCE = "label start:\n    say \"hallo\"  # Kommentar\n";
    private static final Pattern ANSI_ESCAPE = Pattern.compile("\u001B\\[[0-9;]*m");

    @Test
    void noColorDisablesColorEvenOnATerminal() {
        assertFalse(AnsiHighlighter.colorAllowed(Map.of("NO_COLOR", "1"), true));
    }

    @Test
    void emptyNoColorDoesNotDisableColor() {
        assertTrue(AnsiHighlighter.colorAllowed(Map.of("NO_COLOR", ""), true));
    }

    @Test
    void dumbTerminalAndNonTerminalOutputDisableColor() {
        assertFalse(AnsiHighlighter.colorAllowed(Map.of("TERM", "dumb"), true));
        assertFalse(AnsiHighlighter.colorAllowed(Map.of(), false));
        assertTrue(AnsiHighlighter.colorAllowed(Map.of("TERM", "xterm-256color"), true));
    }

    @Test
    void withoutColorTheSourceIsReturnedUnchanged() {
        assertEquals(SOURCE, AnsiHighlighter.highlight(SOURCE, false));
    }

    @Test
    void withColorTheTextStaysIdenticalAfterRemovingEscapes() {
        String colored = AnsiHighlighter.highlight(SOURCE, true);

        assertTrue(colored.contains("\u001B["), "Farbcodes müssen vorhanden sein");
        assertEquals(SOURCE, ANSI_ESCAPE.matcher(colored).replaceAll(""));
    }

    @Test
    void keywordsStringsAndCommentsGetDistinctStyles() {
        String colored = AnsiHighlighter.highlight(SOURCE, true);

        assertTrue(colored.contains("\u001B[1;35mlabel\u001B[0m"), colored);
        assertTrue(colored.contains("\u001B[32m\"hallo\"\u001B[0m"), colored);
        assertTrue(colored.contains("\u001B[90m# Kommentar\u001B[0m"), colored);
    }
}
