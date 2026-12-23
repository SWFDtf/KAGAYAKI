package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link LineIdAssigner} ({@code #5398}): Nach Formatierung und Verschieben eines Blocks bleiben
 * 100 % der Zeilen-IDs unverändert.
 */
class LineIdAssignerTest {

    /* Der Formatter bricht Dialogzeilen nur außerhalb von Zeichenketten, also an Kommas zwischen Literalen. */
    private static final String BLOCK_1 =
            "    say \"Erste\", \"Zweite Zeile mit Text\", \"Dritte Zeile\", \"Vierte Zeile\", \"Fuenfte\"";
    private static final String BLOCK_2 = "    say \"Kurz\"";
    private static final String BLOCK_3 =
            "    say \"Alpha\", \"Beta\", \"Gamma Gamma Gamma\", \"Delta\", \"Epsilon Zeta Eta\", \"Theta\"";

    @Test
    void idsSurviveFormattingAndBlockMove() {
        String source = String.join("\n\n", BLOCK_1, BLOCK_2, BLOCK_3) + "\n";
        String assigned = LineIdAssigner.assign(source);
        Map<String, String> before = LineIdAssigner.idToContent(assigned);
        assertEquals(3, before.size());

        FormatterConfig cfg = new FormatterConfig(40, 4, FormatterConfig.BRACE_SAME_LINE, true, 2);
        String formatted = VJavaFormatter.format(assigned, cfg);
        assertTrue(formatted.lines().count() > assigned.lines().count(), "Formatter muss Zeilen umbrechen");

        String[] blocks = formatted.split("\n\n");
        String moved = String.join("\n\n", blocks[2], blocks[0], blocks[1]) + "\n";
        assertNotEquals(assigned, moved);

        Map<String, String> after = LineIdAssigner.idToContent(moved);
        assertEquals(before.keySet(), after.keySet());
        for (Map.Entry<String, String> entry : before.entrySet()) {
            assertEquals(entry.getValue(), after.get(entry.getKey()), "Inhalt geändert für ID " + entry.getKey());
        }
    }

    @Test
    void assignIsIdempotent() {
        String once = LineIdAssigner.assign("    \"Hallo.\"\n");

        assertEquals(once, LineIdAssigner.assign(once));
    }

    @Test
    void linesWithoutStringLiteralGetNoId() {
        String source = "    x = 1\n";

        assertEquals(source, LineIdAssigner.assign(source));
    }
}
