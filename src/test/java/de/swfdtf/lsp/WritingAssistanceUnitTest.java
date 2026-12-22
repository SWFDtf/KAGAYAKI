package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Randfälle des Hunspell-Lesers, der Textextraktion und der Stil- und Stimmregeln. */
class WritingAssistanceUnitTest {

    @Test
    void hunspellReadsAffixesConditionsAndEncodings() {
        String aff = "SET ISO8859-1\nCOMPOUNDFLAG C\nPFX U Y 1\nPFX U 0 un .\nSFX E Y 1\nSFX E y ies [^aeiou]y\n"
                + "FORBIDDENWORD X\n";
        String dic = "6\ncity/E\nhappy/UE\nMünchen\nHaus/C\nTür/C\nfalsch/X\n";
        HunspellDictionary d = HunspellDictionary.parse(aff.getBytes(StandardCharsets.ISO_8859_1),
                dic.getBytes(StandardCharsets.ISO_8859_1));
        for (String ok : List.of("cities", "City", "CITIES", "unhappy", "unhappies", "München", "MÜNCHEN",
                "Haustür")) {
            assertTrue(d.contains(ok), ok);
        }
        for (String bad : List.of("münchen", "citys", "uncity", "falsch", "Hausx")) {
            assertFalse(d.contains(bad), bad);
        }
    }

    @Test
    void markupInterpolationAndTranslationsKeepPositions() {
        assertEquals("a        b         c    d", DialogueLines.clean("a [x[0]] b {w=0.5} c \\n d"));
        List<DialogueLines.Line> lines = DialogueLines.extract(new FileTokenIndex("""
                translate english strings:
                    old "Hallo"
                    new "Hello [name]"
                label start:
                    "Menü":
                        $ x = 1
                """), Set.of());
        assertEquals(2, lines.size());
        assertEquals("english", lines.get(0).language());
        assertEquals("Hello       ", lines.get(0).text());
        assertEquals("", lines.get(1).language());
    }

    @Test
    void styleAndVoiceRules() {
        FileTokenIndex idx = new FileTokenIndex("""
                # @voice duzt immer
                # @voice endet "nya"
                # @voice nie "okay"
                define mia = Character("Mia")
                label start:
                    mia "Sie ist da, nya. Kommen Sie, okay nya!"
                    mia "Hallo."
                """);
        List<String> codes = VoiceConsistencyHints.check(DialogueLines.extract(idx, Set.of("mia")),
                VoiceConsistencyHints.rules(idx)).stream().map(AnalysisDatabase.Diagnostic::code).sorted().toList();
        assertEquals(List.of("VOICE_ADDRESS", "VOICE_ENDING", "VOICE_FORBIDDEN"), codes);
        String longSentence = "Donaudampfschifffahrtsgesellschaftskapitänswitwenversorgungsanstalten ".repeat(31);
        List<String> style = ProseStyleAnalyzer.analyze(DialogueLines.extract(
                        new FileTokenIndex("\"" + longSentence + ".\"\n"), Set.of()), "de")
                .stream().map(AnalysisDatabase.Diagnostic::code).toList();
        assertTrue(style.contains(ProseStyleAnalyzer.LONG_SENTENCE) && style.contains(ProseStyleAnalyzer.READABILITY),
                style.toString());
    }
}
