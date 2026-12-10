package de.swfdtf.graphics;

import de.swfdtf.graphics.GraphemeClusterCursor.EditResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2630}: Der Typewriter schneidet weder {@code 👨‍👩‍👧‍👦} noch {@code क्ष} jemals mitten im Cluster auf —
 * geprüft für den Cursor selbst, für
 * {@link TypographyAndLayoutServices.TextFitAndBoundsService#sliceStableTypewriterLines} und für
 * {@link TypographyAndLayoutServices.RichTextTypographyHelpers#sliceVisiblePreservingActiveTags}.
 */
class GraphemeClusterCursorTest {

    private static final String FAMILY = "👨‍👩‍👧‍👦";
    private static final String KSSA = "क्ष";

    @Test
    void segmentsEmojiZwjDevanagariConjunctsAndOtherClusters() {
        assertEquals(List.of(FAMILY), GraphemeClusterCursor.clusters(FAMILY));
        assertEquals(List.of(KSSA), GraphemeClusterCursor.clusters(KSSA));
        // क्ष्म: Konsonant + Virama + Konsonant + Virama + Konsonant bleibt ein Cluster (GB9c)
        assertEquals(1, new GraphemeClusterCursor("क्ष्म").clusterCount());
        // Konsonant + Vokalzeichen, Flaggen, Hautton, e + Akzent, CRLF, Hangul-Jamo
        assertEquals(1, new GraphemeClusterCursor("कि").clusterCount());
        assertEquals(List.of("🇩🇪", "🇫🇷"),
                GraphemeClusterCursor.clusters("🇩🇪🇫🇷"));
        assertEquals(1, new GraphemeClusterCursor("👍🏽").clusterCount());
        assertEquals(1, new GraphemeClusterCursor("é").clusterCount());
        assertEquals(1, new GraphemeClusterCursor("\r\n").clusterCount());
        assertEquals(1, new GraphemeClusterCursor("각").clusterCount());
        // Zwei getrennte Konsonanten ohne Virama sind zwei Cluster
        assertEquals(2, new GraphemeClusterCursor("कष").clusterCount());
        assertEquals(0, new GraphemeClusterCursor("").clusterCount());
        assertEquals("", new GraphemeClusterCursor("").typewriterPrefix(3));
    }

    @Test
    void typewriterNeverCutsInsideAClusterForAnyRevealCount() {
        String text = "A" + FAMILY + "B" + KSSA + "ि" + "C🇩🇪!";
        GraphemeClusterCursor cursor = new GraphemeClusterCursor(text);
        // Cluster-Zählung: jeder Zwischenstand ist ein Präfix aus ganzen Clustern
        for (int k = 0; k <= cursor.clusterCount() + 2; k++) {
            String prefix = cursor.typewriterPrefix(k);
            assertTrue(cursor.isBoundary(prefix.length()), "Cluster-Präfix " + k);
            assertTrue(text.startsWith(prefix));
        }
        // Codeunit-Zählung: sichtbar wird ein Cluster erst, wenn alle seine Codeunits aufgedeckt sind
        int previousLength = 0;
        for (int units = 0; units <= text.length() + 2; units++) {
            String prefix = cursor.typewriterPrefixForCodeUnits(units);
            assertTrue(cursor.isBoundary(prefix.length()), "Codeunits " + units);
            assertTrue(prefix.length() <= Math.min(units, text.length()));
            assertTrue(prefix.length() >= previousLength, "monoton");
            previousLength = prefix.length();
            // Weder die Familie noch das Konjunkt erscheint jemals teilweise
            assertFalse(prefix.contains("👨") && !prefix.contains(FAMILY), "Familie angeschnitten");
            assertFalse(prefix.contains("क") && !prefix.contains(KSSA), "क्ष angeschnitten");
        }
        assertEquals(text, cursor.typewriterPrefixForCodeUnits(text.length()));
    }

    @Test
    void typewriterLineSlicingAndRichTextSlicingKeepClustersWhole() {
        String text = "x " + FAMILY + " " + KSSA + " y";
        for (int visible = 0; visible <= text.length() + 1; visible++) {
            List<String> lines = TypographyAndLayoutServices.TextFitAndBoundsService
                    .sliceStableTypewriterLines(text, visible, 400.0f, 10.0f);
            for (String line : lines) {
                GraphemeClusterCursor c = new GraphemeClusterCursor(text);
                int idx = text.indexOf(line);
                assertTrue(idx >= 0);
                assertTrue(c.isBoundary(idx + line.length()), "Zeile zerschneidet Cluster bei " + visible);
            }
            String rich = TypographyAndLayoutServices.RichTextTypographyHelpers
                    .sliceVisiblePreservingActiveTags("{b}" + text + "{/b}", visible);
            String plainPrefix = rich.replace("{b}", "").replace("{/b}", "");
            assertTrue(new GraphemeClusterCursor(text).isBoundary(plainPrefix.length()),
                    "Rich-Text zerschneidet Cluster bei " + visible + ": " + plainPrefix);
            assertTrue(text.startsWith(plainPrefix));
        }
    }

    @Test
    void cursorMovementSelectionAndDeletionAreClusterWise() {
        String text = "a" + FAMILY + KSSA;
        GraphemeClusterCursor cursor = new GraphemeClusterCursor(text);
        assertEquals(3, cursor.clusterCount());
        assertEquals(1, cursor.next(0));
        assertEquals(1 + FAMILY.length(), cursor.next(1));
        assertEquals(text.length(), cursor.next(1 + FAMILY.length()));
        assertEquals(text.length(), cursor.next(text.length()));
        assertEquals(1 + FAMILY.length(), cursor.previous(text.length()));
        assertEquals(0, cursor.previous(1));
        assertEquals(0, cursor.previous(0));
        // Mitten im Cluster liegende Offsets rasten ein
        assertEquals(1, cursor.snapDown(4));
        assertEquals(1 + FAMILY.length(), cursor.snapUp(4));
        assertArrayEquals(new int[] {1, 1 + FAMILY.length()}, cursor.expandSelection(3, 5));
        assertArrayEquals(new int[] {1, 1 + FAMILY.length()}, cursor.expandSelection(5, 3));

        EditResult back = cursor.deleteBackward(text.length());
        assertEquals("a" + FAMILY, back.text());
        assertEquals(1 + FAMILY.length(), back.caret());
        EditResult forward = cursor.deleteForward(1);
        assertEquals("a" + KSSA, forward.text());
        assertEquals(1, forward.caret());
        EditResult selection = cursor.deleteSelection(2, 3);
        assertEquals("a" + KSSA, selection.text());
        assertEquals("a" + FAMILY + KSSA, cursor.deleteBackward(0).text());
        assertEquals(text, cursor.deleteForward(text.length()).text());
    }

    @Test
    void cjkWrapKeepsSurrogatePairsAndClustersWhole() {
        String text = "😀😀" + FAMILY + KSSA + "日本";
        for (int width = 1; width <= 60; width += 7) {
            var bounds = TypographyAndLayoutServices.TextFitAndBoundsService
                    .measureWrappedText(text, width, 20.0f, 1.4f, 1.0f);
            assertEquals(text, String.join("", bounds.lines()));
            int offset = 0;
            GraphemeClusterCursor cursor = new GraphemeClusterCursor(text);
            for (String line : bounds.lines()) {
                offset += line.length();
                assertTrue(cursor.isBoundary(offset), "Zeilenumbruch mitten im Cluster bei Breite " + width);
            }
        }
    }

    @Test
    void randomComponentTextsKeepAllInvariants() {
        String[] parts = {"a", "é", FAMILY, KSSA, "क", "्", "ष", "🇩", "🇪",
            "‍", "👍", "🏽", "\r", "\n", "ᄀ", "ᅡ", "ᆨ", "́", "x"};
        SplittableRandom rnd = new SplittableRandom(2630);
        for (int iteration = 0; iteration < 3_000; iteration++) {
            StringBuilder sb = new StringBuilder();
            int n = rnd.nextInt(8);
            for (int i = 0; i < n; i++) {
                sb.append(parts[rnd.nextInt(parts.length)]);
            }
            String text = sb.toString();
            GraphemeClusterCursor cursor = new GraphemeClusterCursor(text);
            assertEquals(text, String.join("", cursor.clusters()));
            assertTrue(cursor.isBoundary(0) && cursor.isBoundary(text.length()));
            for (int units = 0; units <= text.length(); units++) {
                int snapped = cursor.snapDown(units);
                assertTrue(snapped <= units && cursor.isBoundary(snapped));
                assertTrue(cursor.snapUp(units) >= units && cursor.isBoundary(cursor.snapUp(units)));
                assertFalse(Character.isLowSurrogate(snapped < text.length() ? text.charAt(snapped) : 'a'));
            }
        }
    }
}
