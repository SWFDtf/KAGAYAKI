package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Meldungen mit Erwartungsmengen ({@code #5334}). */
class ExpectedTokenReporterTest {

    private static String parseError(String source) {
        return assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("s.vjava"), source))
                .getMessage();
    }

    @Test
    void missingColonAfterLabelSuggestsInsertion() {
        String message = parseError("label x\n    pass\n");
        assertTrue(message.startsWith("[s.vjava:1]"), message);
        assertTrue(message.contains("ein Doppelpunkt ':'"), message);
        assertTrue(message.contains("Vorschlag: ':' nach 'label x' einfügen: 'label x:'"), message);
        String fixed = ExpectedTokenReporter.missingAtEndOfLine("label x", ":").replacedLine();
        VJavaParser.parse(Path.of("s.vjava"), fixed + "\n    pass\n");
    }

    @Test
    void misspelledStatementSuggestsKeyword() {
        String message = parseError("label x:\n    jmup y\n");
        assertTrue(message.contains("Meinten Sie 'jump'?") && message.contains("'jump y'"), message);
        ExpectedTokenReporter.Report none = ExpectedTokenReporter.unknownStatement("zzzzz", List.of("jump", "call"));
        assertNull(none.replacedLine());
        assertEquals("Unknown statement: 'zzzzz' — erwartet wird 'jump' oder 'call'", none.message());
    }
}
