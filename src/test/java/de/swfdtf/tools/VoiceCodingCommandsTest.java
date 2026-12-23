package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt das Akzeptanzkriterium aus {@code #5420}: der Befehl „gehe zu Label Finale“ springt korrekt zur
 * Definition des Labels.
 */
class VoiceCodingCommandsTest {

    private static final Path FILE = Path.of("main.vjava");

    private static final String SOURCE = String.join("\n",
            "label start:",
            "    pause 0.1",
            "",
            "label Finale:",
            "    pause 0.1",
            "") + "\n";

    @Test
    void goToLabelFinaleJumpsToDefinitionLine() {
        VoiceCodingCommands.Result result = VoiceCodingCommands.execute("gehe zu Label Finale", FILE, SOURCE);

        assertEquals(VoiceCodingCommands.Status.JUMPED, result.status());
        assertEquals("Finale", result.label());
        assertEquals(4, result.line());
    }

    @Test
    void commandAcceptsTrailingPunctuationAndExtraSpaces() {
        assertEquals(Optional.of("Finale"), VoiceCodingCommands.parseGoToLabel("  gehe  zu label Finale. "));
    }

    @Test
    void unknownLabelReportsNotFound() {
        VoiceCodingCommands.Result result = VoiceCodingCommands.execute("gehe zu Label Abspann", FILE, SOURCE);

        assertEquals(VoiceCodingCommands.Status.LABEL_NOT_FOUND, result.status());
        assertEquals(0, result.line());
        assertTrue(result.message().contains("Abspann"), result.message());
    }

    @Test
    void unsupportedUtteranceIsNotRecognized() {
        VoiceCodingCommands.Result result = VoiceCodingCommands.execute("schreibe Hallo", FILE, SOURCE);

        assertEquals(VoiceCodingCommands.Status.NOT_RECOGNIZED, result.status());
        assertFalse(result.message().isEmpty());
    }

    @Test
    void unparsableSourceReportsParseFailedWithoutJump() {
        VoiceCodingCommands.Result result =
                VoiceCodingCommands.execute("gehe zu Label Finale", FILE, "label Finale:\n    ???\n");

        assertEquals(VoiceCodingCommands.Status.PARSE_FAILED, result.status());
        assertEquals(0, result.line());
    }
}
