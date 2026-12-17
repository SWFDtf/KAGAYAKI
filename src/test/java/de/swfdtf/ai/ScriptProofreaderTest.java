package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ScriptProofreader} ({@code #6038}). */
class ScriptProofreaderTest {

    /** Zeilen 2 bis 11 enthalten je genau einen eingebauten Fehler. */
    private static final String SCRIPT = String.join("\n",
            "label start:",
            "    anna \"Das ist hier der Standart.\"",
            "    anna \"Wir halten die {b}seperate{/b} Kammer frei.\"",
            "    anna \"Ich sah den den Spiegel.\"",
            "    anna \"Er wartet seid gestern am Tor.\"",
            "    anna \"Ich hoffe, das du kommst.\"",
            "    anna \"Sie ist schöner wie ich.\"",
            "    \"Wir ist längst zu spät.\"",
            "    anna \"Der Schnee  fiel leise.\"",
            "    anna \"Was willst du , Jäger?\"",
            "    anna \"Das war alles. danach ging sie.\"",
            "    anna \"Seit ich hier bin, weiß ich, dass die Zwerge, die die Mine kennen, gut sind.\"",
            "    play music \"audio/standart.ogg\"");

    private static final String FIXED = String.join("\n",
            "label start:",
            "    anna \"Das ist hier der Standard.\"",
            "    anna \"Wir halten die {b}separate{/b} Kammer frei.\"",
            "    anna \"Ich sah den Spiegel.\"",
            "    anna \"Er wartet seit gestern am Tor.\"",
            "    anna \"Ich hoffe, dass du kommst.\"",
            "    anna \"Sie ist schöner als ich.\"",
            "    \"Wir sind längst zu spät.\"",
            "    anna \"Der Schnee fiel leise.\"",
            "    anna \"Was willst du, Jäger?\"",
            "    anna \"Das war alles. Danach ging sie.\"",
            "    anna \"Seit ich hier bin, weiß ich, dass die Zwerge, die die Mine kennen, gut sind.\"",
            "    play music \"audio/standart.ogg\"");

    private final ScriptProofreader proofreader = new ScriptProofreader();

    @Test
    void tenInjectedErrorsYieldAtLeastNineHitsWithAcceptableSuggestions() {
        List<ProofreadFinding> findings = proofreader.check(SCRIPT);

        long hitLines = findings.stream().map(ProofreadFinding::line).filter(l -> l >= 2 && l <= 11).distinct().count();
        assertTrue(hitLines >= 9, "Treffer: " + findings);
        assertTrue(findings.stream().allMatch(f -> f.line() >= 2 && f.line() <= 11), "Fehlalarm: " + findings);

        String text = SCRIPT;
        for (int i = findings.size() - 1; i >= 0; i--) {
            text = proofreader.apply(text, findings.get(i));
        }
        assertEquals(FIXED, text);
    }

    @Test
    void repeatedContentWordInOneLineIsReported() {
        List<ProofreadFinding> findings = proofreader.check("\"Spiegel hier, Spiegel dort, Spiegel überall.\"");

        assertEquals(1, findings.size());
        assertEquals(ProofreadFinding.Category.REPETITION, findings.get(0).category());
    }

    @Test
    void demoScriptsProduceFewFindings() throws IOException {
        Path demo = Path.of("demo/project/kapitel");
        int lines = 0;
        int count = 0;
        try (Stream<Path> files = Files.list(demo)) {
            for (Path file : files.sorted().toList()) {
                String script = Files.readString(file);
                lines += DialogueLine.parse(script).size();
                for (ProofreadFinding finding : proofreader.check(script)) {
                    count++;
                    System.out.println("#6038 " + file.getFileName() + ":" + finding);
                }
            }
        }
        System.out.println("#6038 Demo: " + count + " Funde in " + lines + " Textzeilen");
        assertTrue(lines > 0);
        assertTrue(count <= lines / 10, "zu viele Fehlalarme: " + count);
    }
}
