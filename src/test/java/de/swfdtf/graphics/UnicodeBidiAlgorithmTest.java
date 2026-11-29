package de.swfdtf.graphics;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Bidi;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2624}: UAX-#9-BiDi-Engine. Konformität wird (a) über Vektoren im Originalformat von
 * {@code BidiTest.txt}/{@code BidiCharacterTest.txt}, (b) differenziell gegen {@link java.text.Bidi} (ICU-basierte
 * JDK-Referenz) über zufällige Zeichenfolgen mit allen Bidi-Klassen, Isolaten und Klammern und (c) — falls die
 * offiziellen Unicode-Dateien unter {@code src/test/resources/unicode/} abgelegt sind — gegen diese geprüft.
 */
class UnicodeBidiAlgorithmTest {

    private static final double REQUIRED_PASS_RATE = 0.995;

    private static final String[] ALPHABET = {
        "a", "b", "Z", "א", "ב", "ا", "ب", "1", "2", "+", "-", "$", "%", "١", "٢",
        ",", ".", ":", "̀", "­", "\t", " ", " ", "!", "\"", "(", ")", "[", "]", "{", "}", "〈",
        "〉", "‪", "‫", "‬", "‭", "‮", "⁦", "⁧", "⁨", "⁩"
    };

    @Test
    void resolvesHandCheckedVectorsInBidiTestFormat() {
        List<String> lines = List.of(
                "@Levels: 0", "@Reorder: 0", "L; 3", "EN; 3", "ON; 3",
                "@Levels: 2", "@Reorder: 0", "L; 4", "EN; 4",
                "@Levels: 1", "@Reorder: 0", "R; 7", "AL; 7", "ON; 4",
                "@Levels: x", "@Reorder: ", "LRE; 7", "BN; 7", "PDF; 7",
                "@Levels: 1 1", "@Reorder: 1 0", "R R; 7", "AL R; 7",
                "@Levels: 0 1 1 0", "@Reorder: 0 2 1 3", "L R R L; 3",
                "@Levels: 1 2 1", "@Reorder: 2 1 0", "R EN R; 7",
                "@Levels: 1 2 2 2 1", "@Reorder: 4 1 2 3 0", "R EN CS EN R; 7",
                "@Levels: 0 0 1 0", "@Reorder: 0 1 2 3", "L RLI R PDI; 3",
                "@Levels: 0 x 2 x 0", "@Reorder: 0 2 4", "L RLE L PDF L; 3"
        );
        UnicodeBidiAlgorithm.ConformanceReport report = UnicodeBidiAlgorithm.runBidiTestLines(lines);
        assertEquals(42, report.total());
        assertEquals(report.total(), report.passed(), () -> String.join("\n", report.failures()));
    }

    @Test
    void resolvesIsolatesBracketsAndNumbersInBidiCharacterTestFormat() {
        List<String> lines = List.of(
                // abc RLI א ב space 1 2 3 PDI def — Isolat in LTR-Absatz
                "0061 0062 0063 0020 2067 05D0 05D1 0020 0031 0032 0033 2069 0020 0064 0065 0066;0;0;"
                        + "0 0 0 0 0 1 1 1 2 2 2 0 0 0 0 0;0 1 2 3 4 8 9 10 7 6 5 11 12 13 14 15",
                // א ( a b c ) ב in RTL: Klammern übernehmen den Kontext R (N0)
                "05D0 0020 0028 0061 0062 0063 0029 0020 05D1;2;1;1 1 1 2 2 2 1 1 1;8 7 6 3 4 5 2 1 0",
                // a ( א ) b in LTR: Klammern übernehmen L
                "0061 0020 0028 05D0 0029 0020 0062;0;0;0 0 0 1 0 0 0;0 1 2 3 4 5 6",
                // FSI erkennt RTL-Inhalt
                "0061 2068 05D0 2069;0;0;0 0 1 0;0 1 2 3"
        );
        UnicodeBidiAlgorithm.ConformanceReport report = UnicodeBidiAlgorithm.runBidiCharacterTestLines(lines);
        assertEquals(4, report.total());
        assertEquals(4, report.passed(), () -> String.join("\n", report.failures()));
    }

    @Test
    void visualReorderingOfMixedText() {
        assertEquals("abc גבא def",
                UnicodeBidiAlgorithm.toVisual("abc אבג def", UnicodeBidiAlgorithm.DIRECTION_LTR));
        assertEquals("123 בא",
                UnicodeBidiAlgorithm.toVisual("אב 123", UnicodeBidiAlgorithm.DIRECTION_AUTO));
        assertArrayEquals(new int[] {2, 1, 0}, UnicodeBidiAlgorithm.reorderLine(new int[] {1, 1, 1}));
    }

    @Test
    void deepNestingOverflowsBeyondMaxDepthWithoutCrashing() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 140; i++) {
            sb.append('⁧');
        }
        sb.append('a');
        UnicodeBidiAlgorithm.Result result = UnicodeBidiAlgorithm.resolve(sb.toString(),
                UnicodeBidiAlgorithm.DIRECTION_LTR);
        int[] levels = result.levels();
        assertTrue(levels[levels.length - 1] <= UnicodeBidiAlgorithm.MAX_DEPTH + 1);
    }

    @Test
    void differentialConformanceAgainstJdkBidiExceedsRequiredRate() {
        SplittableRandom random = new SplittableRandom(2624);
        int total = 0;
        int passed = 0;
        List<String> failures = new ArrayList<>();
        int[][] modes = {
            {UnicodeBidiAlgorithm.DIRECTION_AUTO, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT},
            {UnicodeBidiAlgorithm.DIRECTION_LTR, Bidi.DIRECTION_LEFT_TO_RIGHT},
            {UnicodeBidiAlgorithm.DIRECTION_RTL, Bidi.DIRECTION_RIGHT_TO_LEFT}
        };
        for (int c = 0; c < 30_000; c++) {
            int length = 1 + random.nextInt(20);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < length; i++) {
                sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
            }
            String text = sb.toString();
            int[] mode = modes[c % modes.length];
            total++;
            if (agreesWithJdk(text, mode[0], mode[1])) {
                passed++;
            } else if (failures.size() < 10) {
                failures.add(escape(text) + " mode=" + mode[0]);
            }
        }
        double rate = passed / (double) total;
        assertTrue(rate >= REQUIRED_PASS_RATE, "Quote " + rate + " Fehlbeispiele:\n" + String.join("\n", failures));
    }

    /**
     * Vergleicht Absatzebene und visuelle Reihenfolge (L2) der nicht entfernten Zeichen. Ebenen werden nicht direkt
     * verglichen, weil die ICU-Basis von {@link Bidi} bei einheitlich gerichteten Absätzen alle Ebenen auf die
     * Absatzebene optimiert (gleiche Darstellung, aber abweichende Ebenenwerte).
     */
    private static boolean agreesWithJdk(String text, int ourDirection, int jdkFlags) {
        UnicodeBidiAlgorithm.Result ours = UnicodeBidiAlgorithm.resolve(text, ourDirection);
        Bidi jdk = new Bidi(text, jdkFlags);
        if (ours.paragraphLevel() != jdk.getBaseLevel()) {
            return false;
        }
        int[] levels = ours.levels();
        int[] jdkLevels = new int[text.length()];
        for (int i = 0; i < text.length(); i++) {
            jdkLevels[i] = levels[i] == UnicodeBidiAlgorithm.REMOVED ? UnicodeBidiAlgorithm.REMOVED : jdk.getLevelAt(i);
            if (jdk.isMixed() && levels[i] != UnicodeBidiAlgorithm.REMOVED && levels[i] != jdkLevels[i]) {
                return false;
            }
        }
        return Arrays.equals(ours.visualOrder(), UnicodeBidiAlgorithm.reorderLine(jdkLevels));
    }

    private static String escape(String text) {
        StringBuilder sb = new StringBuilder();
        text.chars().forEach(ch -> sb.append(String.format("%04X ", ch)));
        return sb.toString().trim();
    }

    @Test
    void officialUnicodeConformanceFilesWhenPresent() throws IOException {
        Path dir = Path.of("src/test/resources/unicode");
        Path bidiTest = dir.resolve("BidiTest.txt");
        Path bidiCharacterTest = dir.resolve("BidiCharacterTest.txt");
        Assumptions.assumeTrue(Files.isRegularFile(bidiTest) || Files.isRegularFile(bidiCharacterTest),
                "Offizielle Unicode-Konformitätsdateien nicht im Repository");
        if (Files.isRegularFile(bidiTest)) {
            UnicodeBidiAlgorithm.ConformanceReport report = UnicodeBidiAlgorithm.runBidiTestFile(bidiTest);
            System.out.printf("[#2624] BidiTest.txt %d/%d = %.4f%%%n",
                    report.passed(), report.total(), report.passRate() * 100.0);
            assertTrue(report.passRate() >= REQUIRED_PASS_RATE, () -> String.join("\n", report.failures()));
        }
        if (Files.isRegularFile(bidiCharacterTest)) {
            UnicodeBidiAlgorithm.ConformanceReport report =
                    UnicodeBidiAlgorithm.runBidiCharacterTestFile(bidiCharacterTest);
            System.out.printf("[#2624] BidiCharacterTest.txt %d/%d = %.4f%%%n",
                    report.passed(), report.total(), report.passRate() * 100.0);
            assertTrue(report.passRate() >= REQUIRED_PASS_RATE, () -> String.join("\n", report.failures()));
        }
    }
}
