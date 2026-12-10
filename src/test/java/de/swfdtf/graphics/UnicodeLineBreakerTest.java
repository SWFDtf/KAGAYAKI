package de.swfdtf.graphics;

import de.swfdtf.graphics.UnicodeLineBreaker.BreakKind;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2629}: UAX-#14-Zeilenumbruch. Geprüft wird (a) mit Vektoren im Originalformat von
 * {@code LineBreakTest.txt} für Latein, CJK, Thai, Hangul, Emoji, Non-Breaking-Space ({@code U+00A0}) und
 * Word-Joiner ({@code U+2060}), (b) per Eigenschaftstest über Zufallstexte (nie ein verbotener Umbruch an
 * {@code U+00A0}/{@code U+2060}/{@code ZWJ}/{@code CR LF}), (c) für den Greedy-Umbruch und (d) — falls die offizielle
 * Datei unter {@code src/test/resources/unicode/LineBreakTest.txt} liegt — gegen diese.
 */
class UnicodeLineBreakerTest {

    private static final int[] ALPHABET = {
        0x41, 0x61, 0x20, 0x2D, 0x2010, 0x0A, 0x0D, 0x85, 0x200B, 0x200D, 0x2060, 0x00A0, 0x0300, 0x28, 0x29, 0x5B,
        0x5D, 0x21, 0x3F, 0x2C, 0x2E, 0x3A, 0x2F, 0x22, 0x201C, 0x201D, 0x3042, 0x4E00, 0x300C, 0x300D, 0x3001,
        0x30FC, 0x3041, 0x1F468, 0x1F3FB, 0x1F1E6, 0x1F1E7, 0x05D0, 0x1100, 0x1161, 0x11A8, 0xAC00, 0xAC01, 0x0E01,
        0x0E31, 0x0915, 0x094D, 0x25CC, 0x2014, 0xFF08, 0xFF09, 0x1F600, 0x3000
    };

    /** Wandelt eine Zeile im {@code LineBreakTest}-Format in Code Points und erwartete Grenzen um. */
    private static void assertVector(String vector) {
        String[] tokens = vector.trim().split("\\s+");
        List<Integer> cps = new ArrayList<>();
        List<Boolean> expectedBreak = new ArrayList<>();
        for (String token : tokens) {
            if (token.equals("×") || token.equals("÷")) {
                expectedBreak.add(token.equals("÷"));
            } else {
                cps.add(Integer.parseInt(token, 16));
            }
        }
        assertEquals(cps.size() + 1, expectedBreak.size(), vector);
        BreakKind[] kinds = UnicodeLineBreaker.classify(cps.stream().mapToInt(Integer::intValue).toArray());
        for (int i = 0; i <= cps.size(); i++) {
            assertEquals(expectedBreak.get(i), kinds[i] != BreakKind.PROHIBITED,
                    "Grenze " + i + " in: " + vector);
        }
    }

    @Test
    void handCheckedVectorsInLineBreakTestFormat() {
        List<String> vectors = List.of(
                // Latein: Umbruch nach dem Leerzeichen, nie davor (LB7, LB18)
                "× 0041 × 0020 ÷ 0042 ÷",
                // Non-Breaking-Space U+00A0 (LB12, LB12a): weder davor noch danach
                "× 0041 × 00A0 × 0042 ÷",
                "× 0041 × 0020 ÷ 00A0 × 0042 ÷",
                // Word-Joiner U+2060 (LB11): weder davor noch danach, auch nicht nach Leerzeichen
                "× 0041 × 2060 × 0042 ÷",
                "× 0041 × 0020 × 2060 × 0042 ÷",
                // Zero-Width-Space (LB8) und Bindestrich
                "× 0041 × 200B ÷ 0042 ÷",
                "× 0061 × 0062 × 002D ÷ 0063 × 0064 ÷",
                // Zwingende Umbrüche (LB4, LB5, LB6)
                "× 0041 × 000A ÷ 0042 ÷",
                "× 0041 × 000D × 000A ÷ 0042 ÷",
                "× 0041 × 000D ÷ 0042 ÷",
                // Kombinierende Zeichen (LB9, LB10)
                "× 0041 × 0301 ÷",
                "× 0041 × 0020 ÷ 0301 ÷",
                // CJK: zwischen Ideogrammen erlaubt, nicht vor schließender Interpunktion/Kleinkana (LB13, LB21)
                "× 65E5 ÷ 672C ÷ 8A9E ÷",
                "× 65E5 × 3002 ÷ 672C ÷",
                "× 300C × 65E5 ÷ 672C × 300D ÷",
                "× 65E5 × 3041 ÷",
                "× 0048 × 0065 × 006C × 006C × 006F ÷ 4E16 ÷ 754C ÷",
                // Thai (SA → AL): kein Umbruch innerhalb eines Laufs
                "× 0E01 × 0E47 × 0E01 ÷",
                // Hangul-Jamo und Silben (LB26)
                "× 1100 × 1161 × 11A8 ÷",
                "× AC00 ÷ AC01 ÷",
                // Emoji: ZWJ-Sequenz unteilbar (LB8a), Modifier (LB30b), Flaggen paarweise (LB30a)
                "× 1F468 × 200D × 1F469 × 200D × 1F467 × 200D × 1F466 ÷",
                "× 1F44D × 1F3FD ÷",
                "× 1F1E9 × 1F1EA ÷ 1F1EB × 1F1F7 ÷",
                // Zahlen (LB25) und Klammern (LB14, LB16, LB30)
                "× 0024 × 0031 × 002C × 0030 × 0030 × 0030 × 002E × 0035 × 0030 × 0025 ÷",
                "× 0028 × 0020 × 0041 × 0029 ÷",
                // LB30: AL × OP (nicht ostasiatisch); am Textende folgt der zwingende Umbruch (LB3)
                "× 0041 × 0028 ÷");
        for (String v : vectors) {
            assertVector(v);
        }
    }

    @Test
    void breakOpportunitiesAndSegmentsUseUtf16Offsets() {
        String text = "A 日本👨‍👩";
        List<Integer> breaks = UnicodeLineBreaker.breakOpportunities(text);
        // "A " | "日" | "本" + Emoji-Sequenz bleibt zusammen, "日" ÷ "本" ÷ Emoji
        assertEquals(List.of(2, 3, 4, text.length()), breaks);
        assertEquals(List.of("A ", "日", "本", "👨‍👩"), UnicodeLineBreaker.segments(text));
        assertEquals(text, String.join("", UnicodeLineBreaker.segments(text)));
        assertEquals(List.of(), UnicodeLineBreaker.breakOpportunities(""));
    }

    @Test
    void classifyEdgeBoundariesFollowLb2AndLb3() {
        BreakKind[] kinds = UnicodeLineBreaker.classify(new int[] {0x41});
        assertEquals(BreakKind.PROHIBITED, kinds[0]);
        assertEquals(BreakKind.MANDATORY, kinds[1]);
        assertEquals(1, UnicodeLineBreaker.classify(new int[0]).length);
        assertEquals(UnicodeLineBreaker.LineBreakClass.GL, UnicodeLineBreaker.lineBreakClassOf(0x00A0));
        assertEquals(UnicodeLineBreaker.LineBreakClass.WJ, UnicodeLineBreaker.lineBreakClassOf(0x2060));
        assertEquals(UnicodeLineBreaker.LineBreakClass.ID, UnicodeLineBreaker.lineBreakClassOf(0x65E5));
    }

    @Test
    void randomTextsNeverBreakAtForbiddenPositions() {
        SplittableRandom rnd = new SplittableRandom(2629);
        for (int iteration = 0; iteration < 20_000; iteration++) {
            int len = 1 + rnd.nextInt(8);
            int[] cps = new int[len];
            for (int i = 0; i < len; i++) {
                cps[i] = ALPHABET[rnd.nextInt(ALPHABET.length)];
            }
            BreakKind[] kinds = UnicodeLineBreaker.classify(cps);
            assertEquals(len + 1, kinds.length);
            assertEquals(BreakKind.PROHIBITED, kinds[0]);
            assertEquals(BreakKind.MANDATORY, kinds[len]);
            for (int i = 1; i < len; i++) {
                int before = cps[i - 1];
                int after = cps[i];
                boolean mandatoryBefore = before == 0x0A || before == 0x0D || before == 0x85;
                if (before == 0x0D && after == 0x0A) {
                    assertEquals(BreakKind.PROHIBITED, kinds[i], "CR LF unteilbar");
                } else if (!mandatoryBefore && after != 0x0A && after != 0x0D && after != 0x85
                        && !followsZeroWidthSpace(cps, i)) {
                    if (before == 0x2060 || after == 0x2060) {
                        assertEquals(BreakKind.PROHIBITED, kinds[i], "an U+2060 kein Umbruch");
                    }
                    if (before == 0x00A0) {
                        assertEquals(BreakKind.PROHIBITED, kinds[i], "nach U+00A0 kein Umbruch");
                    }
                    if (before == 0x200D) {
                        assertEquals(BreakKind.PROHIBITED, kinds[i], "nach ZWJ kein Umbruch");
                    }
                }
            }
        }
    }

    /** LB8 ({@code ZW SP* ÷}) hat Vorrang vor LB11/LB12: dort ist ein Umbruch immer erlaubt. */
    private static boolean followsZeroWidthSpace(int[] cps, int boundary) {
        int j = boundary - 1;
        while (j >= 0 && cps[j] == 0x20) {
            j--;
        }
        return j >= 0 && cps[j] == 0x200B;
    }

    @Test
    void wrapBreaksOnlyAtOpportunitiesForMixedScripts() {
        String text = "Hello wide world 日本語のテキスト 👨‍👩‍👧‍👦 emoji ก็ไทย nonbreaking";
        Set<Integer> allowed = Set.copyOf(UnicodeLineBreaker.breakOpportunities(text));
        for (int width = 3; width <= 30; width++) {
            List<String> lines = UnicodeLineBreaker.wrap(text, width, s -> s.codePointCount(0, s.length()));
            assertEquals(text, String.join("", lines));
            int offset = 0;
            for (String line : lines) {
                offset += line.length();
                assertTrue(offset == text.length() || allowed.contains(offset),
                        "Umbruch bei " + offset + " (Breite " + width + ") ist verboten");
                assertTrue(!line.isEmpty());
            }
        }
        List<String> narrow = UnicodeLineBreaker.wrap("日本語", 1, s -> s.codePointCount(0, s.length()));
        assertEquals(List.of("日", "本", "語"), narrow);
        List<String> hanging = UnicodeLineBreaker.wrap("ab cd", 2, s -> s.length());
        assertEquals(List.of("ab ", "cd"), hanging);
    }

    @Test
    void officialLineBreakTestFileWhenPresent() throws IOException {
        Path file = Path.of("src/test/resources/unicode/LineBreakTest.txt");
        Assumptions.assumeTrue(Files.isRegularFile(file),
                "Offizielle LineBreakTest.txt nicht im Repository (src/test/resources/unicode/)");
        int total = 0;
        List<String> failures = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            int hash = line.indexOf('#');
            String data = (hash >= 0 ? line.substring(0, hash) : line).trim();
            if (data.isEmpty()) {
                continue;
            }
            total++;
            try {
                assertVector(data);
            } catch (AssertionError e) {
                failures.add(e.getMessage());
            }
        }
        System.out.printf("[#2629] LineBreakTest.txt %d Zeilen, %d Fehler%n", total, failures.size());
        assertTrue(failures.isEmpty(), () -> String.join("\n", failures.subList(0, Math.min(20, failures.size()))));
    }
}
