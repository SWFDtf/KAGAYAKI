package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@link StableDiffFormatting} ({@code #5401}): Hinzufügen eines Listenelements ändert im Diff
 * genau eine Zeile.
 */
class StableDiffFormattingTest {

    @Test
    void addingListElementChangesExactlyOneDiffLine() {
        String before = StableDiffFormatting.format("items = [a, b, c]\n");
        String after = StableDiffFormatting.format("items = [a, b, c, d]\n");

        assertEquals(1, changedLines(before, after));
    }

    @Test
    void addingLineToAlreadyExpandedListChangesExactlyOneDiffLine() {
        String before = "items = [\n    a,\n    b,\n    c,\n]\n";
        String after = "items = [\n    a,\n    b,\n    c,\n    d,\n]\n";

        assertEquals(before, StableDiffFormatting.format(before));
        assertEquals(1, changedLines(StableDiffFormatting.format(before), StableDiffFormatting.format(after)));
    }

    @Test
    void expandedListIsIdempotent() {
        String once = StableDiffFormatting.format("items = [a, \"x, y\", [1, 2]]\n");

        assertEquals("items = [\n    a,\n    \"x, y\",\n    [1, 2],\n]\n", once);
        assertEquals(once, StableDiffFormatting.format(once));
    }

    @Test
    void indexAccessIsNotExpanded() {
        String source = "x = arr[0]\n";

        assertEquals(source, StableDiffFormatting.format(source));
    }

    @Test
    void commentsAndJavaBlocksStayUnchanged() {
        String source = "# Liste [a, b]\n@->{ int[] v = new int[]{1, 2}; }<<\n";

        assertEquals(source, StableDiffFormatting.format(source));
    }

    /** Anzahl der Zeilen, die im Diff hinzukommen oder wegfallen (LCS-basiert). */
    private static int changedLines(String before, String after) {
        List<String> a = List.of(before.split("\n", -1));
        List<String> b = List.of(after.split("\n", -1));
        int[][] lcs = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) {
            for (int j = b.size() - 1; j >= 0; j--) {
                lcs[i][j] = a.get(i).equals(b.get(j))
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        int common = lcs[0][0];
        return (a.size() - common) + (b.size() - common);
    }
}
