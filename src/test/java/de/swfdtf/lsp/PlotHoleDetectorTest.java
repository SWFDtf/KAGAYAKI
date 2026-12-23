package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belege für {@code #5414}. Das Testprojekt enthält elf mit {@code #FEHLER} markierte Widersprüche, darunter zwei
 * absichtlich umschriebene, die ein Regelwerk nicht erkennt, sowie unkritische Gegenbeispiele.
 */
class PlotHoleDetectorTest {

    private static final String STORY = """
            define karl = Character("Karl")
            define mara = Character("Mara")
            define ben = Character("Ben")
            define otto = Character("Otto")
            define ida = Character("Ida")
            define paul = Character("Paul")
            define lea = Character("Lea")
            define tom = Character("Tom")
            define nora = Character("Nora")
            define emil = Character("Emil")

            label start:
                "Karl stirbt in den Armen seiner Schwester."
                karl "Guten Morgen."  #FEHLER
                "Ben tötet Tom ohne Zögern."
                jump kapitel2

            label kapitel2:
                tom "Ich bin noch da."  #FEHLER
                show karl  #FEHLER
                $ mara_alive = False
                mara "Hallo?"  #FEHLER
                "Ida verlässt die Stadt."
                menu:
                    "Paul retten":
                        "Lea ist tot."
                    "Paul zurücklassen":
                        "Paul wird erschossen."
                ida "Schön, euch zu sehen."  #FEHLER
                lea "Ich habe alles gehört."  #FEHLER
                paul "Das war knapp."  #FEHLER
                call ungluck
                nora "Mir geht es gut."  #FEHLER
                $ tot_emil = True
                if mut > 0:
                    emil "Vorwärts!"  #FEHLER
                jump kapitel3

            label ungluck:
                "Nora ist gestorben."
                return

            label kapitel3:
                "Von Otto blieb nur ein kaltes Grab."
                otto "Ich erinnere mich."  #FEHLER
                "Ben atmet ein letztes Mal aus."
                ben "Noch eine Frage."  #FEHLER
                jump harmlos

            label harmlos:
                "Ida kehrt zurück."
                ida "Da bin ich wieder."
                jump flashback_karl

            label flashback_karl:
                karl "Damals, als Kind."
            """;

    private static final String HARMLESS = """
            define anna = Character("Anna")

            label start:
                "Anna ist fast tot."
                "Stirbt Anna?"
                anna "Nein."
                menu:
                    "Tragödie":
                        "Anna stirbt."
                        jump ende
                    "Rettung":
                        jump weiter

            label weiter:
                anna "Ich lebe."

            label ende:
                "Stille."
            """;

    @Test
    void atLeastEightyPercentOfPlantedContradictionsAreFound(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), STORY, StandardCharsets.UTF_8);
        List<Integer> planted = new ArrayList<>();
        String[] lines = STORY.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].endsWith("#FEHLER")) {
                planted.add(i + 1);
            }
        }
        assertEquals(11, planted.size());

        List<PlotHoleDetector.Finding> findings = PlotHoleDetector.analyze(dir);

        long found = planted.stream().filter(l -> findings.stream().anyMatch(f -> f.line() == l)).count();
        assertTrue(found * 100 >= planted.size() * 80, found + " von " + planted.size() + ": " + findings);
        assertTrue(findings.stream().allMatch(f -> planted.contains(f.line())), "Fehlalarme: " + findings);
        System.out.println("#5414 gefunden: " + found + "/" + planted.size());
    }

    @Test
    void uncertainSentencesAndSeparateBranchesRaiseNoAlarm(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), HARMLESS, StandardCharsets.UTF_8);

        assertEquals(List.of(), PlotHoleDetector.analyze(dir));
    }
}
